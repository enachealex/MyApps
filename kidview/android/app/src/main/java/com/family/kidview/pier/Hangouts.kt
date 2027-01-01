package com.family.kidview.pier

import kotlin.math.abs
import kotlin.random.Random

internal enum class Hangout(val label:String,val suggestion:String,val invitation:String) {
    HOME("Come over","Play Snack Pairs at Cedar Cabin","Can I come over? I’ve got a new card game and a snack to share!"),
    RIDE("Go for a drive","Take a scenic ride together","Can we go for a drive? I want to see the bay from the passenger seat!"),
    FISH("Go fishing","Share a rod at Lily Lake","The fish are jumping at Lily Lake! Want to take turns with my rod?"),
    CAMP("Go camping","Make a fire at Whisper Camp","Want to camp under the stars? I’ll carry some firewood!")
}

internal data class Invitation(val from:Neighbor,val plan:Hangout)

/** One visitor at a time. No real contacts, clock or network is involved. */
internal class Hangouts(private val town:Town, private val bay:BayGame, read:(String)->String?) {
    private val life get()=bay.life
    private val data=read("together").orEmpty().split(',')
    private fun num(i:Int,max:Int=999999)=data.getOrNull(i)?.toIntOrNull()?.coerceIn(0,max) ?: 0
    private fun who(i:Int)=town.neighbors.values.find { it.place.name==data.getOrNull(i) && it.isFriend }
    private fun activity(i:Int)=Hangout.entries.find { it.name==data.getOrNull(i) }
    var plan=activity(1)
        private set
    var pal=who(0)?.takeIf { plan!=null }
        private set
    var complete=num(2)==1
        private set
    private var sequence=num(3)
    var distance=num(4,1200).toFloat()
        private set
    private var inviteDay=num(5)
    var invite=who(6)?.let { n -> activity(7)?.let { Invitation(n,it) } }?.takeIf { inviteDay==town.day }
        private set
    private var deckSeed=num(8)
    var pairs=num(9,7)
        private set
    init { pal?.person?.visiting=true }
    private var timer=0f
    private var lastRoom=life.room
    private var previousCar=bay.driving
    private val position get()=if(life.room==null) bay.player else life.outing.pos
    val traveling get()=life.room==null && bay.driving!=null
    val finishedLine get()=pal?.outingMemory()
    val progress get()=(distance/12f).toInt().coerceIn(0,100)
    val canPlay get()=pal!=null && plan==Hangout.HOME && !complete && life.room==Room.CABIN && !bay.atPier
    val canFish get()=pal!=null && plan==Hangout.FISH && (bay.near==Place.LAKE || bay.onBank) && !bay.atPier
    val camping get()=pal!=null && plan==Hangout.CAMP && life.room==Room.CAMP
    val nextLog get()=Room.CAMP.stations.firstOrNull { it.wood && !life.gathered(it) }
    val campStop get()=when {
        !life.tent -> Station.TENT
        !life.fire -> nextLog ?: Station.HEARTH
        else -> Station.HEARTH
    }
    val rideStop get()=when(bay.district) {
        Place.HOME, Place.WOODS, Place.LAKE -> Place.RIDGE
        Place.RIDGE, Place.STARS, Place.BLOOM, Place.KITE -> Place.FARM
        else -> Place.LAKE
    }
    val stepLabel get()=when(plan) {
        Hangout.HOME -> if(canPlay) "Play Snack Pairs" else "Go to Cedar Cabin"
        Hangout.RIDE -> "Drive to ${rideStop.title}"
        Hangout.FISH -> if(canFish) "Fish with ${pal?.name}" else "Go to Lily Lake"
        Hangout.CAMP -> if(camping) when(campStop) {
            Station.TENT -> "Go to the tent"
            Station.HEARTH -> "Go to the firepit"
            else -> "Find a log"
        } else "Go to Whisper Camp"
        null -> ""
    }

    fun snapshot()="together="+listOf(pal?.place?.name,plan?.name,if(complete) 1 else 0,sequence,
        distance.toInt(),inviteDay,invite?.from?.place?.name,invite?.plan?.name,deckSeed,pairs).joinToString(",")

    fun eligible(n:Neighbor)=n.isFriend && (n===pal || n.awake)
    fun skip():Boolean {
        if(invite==null) return false
        invite=null
        return true
    }
    fun accept(request:Invitation):Boolean {
        if(invite!=request || inviteDay!=town.day || pal!=null) return false
        return start(request.from,request.plan)
    }
    fun start(n:Neighbor,outing:Hangout):Boolean {
        if(bay.atPier || town[n.place]!==n || !eligible(n) || pal!=null && (pal!==n || !complete && plan==outing)) return false
        if(invite?.from===n) invite=null
        pal=n
        n.person.visiting=true
        plan=outing
        complete=false
        distance=0f
        pairs=0
        sequence=sequence%999999+1
        deckSeed=(sequence*173+town.day*43+n.place.ordinal)%1000000
        placeFriend(0f,true)
        town.speak(n,when(outing) {
            Hangout.HOME -> "Game time!"
            Hangout.RIDE -> "Let’s roll!"
            Hangout.FISH -> "I’ve got bait!"
            Hangout.CAMP -> "Let’s camp!"
        })
        if(camping) helpAtCamp()
        bay.life.notice("${n.name} joined you!",Cue.PICKUP)
        return true
    }

    fun goodbye() {
        val n=pal ?: return
        pal=null
        n.person.visiting=false
        plan=null
        complete=false
        n.person.schedule(life.elapsed)
        bay.life.notice("See you soon, ${n.name}!")
    }

    /** Start walking or driving. A round or the pairs board is opened by the UI when already there. */
    fun guide() {
        if(pal==null || complete || bay.atPier) return
        when(plan) {
            Hangout.HOME -> bay.goInside(Room.CABIN)
            Hangout.RIDE -> {
                if(life.room!=null) bay.leaveRoom()
                if(bay.driving==null) bay.drive(bay.carNearby ?: bay.selected)
                bay.say("Drag to drive together • Follow the roads")
                placeFriend(0f,true)
            }
            Hangout.FISH -> if(!canFish) bay.travel(Place.LAKE)
            Hangout.CAMP -> if(!camping) bay.goInside(Room.CAMP) else life.outing.approach(campStop)
            null -> Unit
        }
    }

    // Deal each snack once per row. Save the seed and which of the friend's cards have matches.
    val cards:List<Food> get() {
        val favorite=pal?.favorite ?: Food.APPLE
        val rng=Random(deckSeed)
        val treats=listOf(favorite)+Food.entries.filter { it!=favorite }.shuffled(rng).take(2)
        return treats.shuffled(rng)+treats.shuffled(rng)
    }
    fun matched(i:Int):Boolean {
        if(pairs==0) return false
        val row=cards
        val first=if(i<3) i else row.indexOf(row[i])
        return pairs and (1 shl first)!=0
    }
    val lead get()=(0..2).firstOrNull { !matched(it) }
    fun match(i:Int):Boolean {
        val first=lead ?: return false
        if(!canPlay || i !in 3..5 || matched(i)) return false
        val row=cards
        if(row[first]!=row[i]) return false
        pairs=pairs or (1 shl first)
        if(pairs==7) {
            val food=pal!!.favorite
            val packed=life.receive(food)
            finish(if(packed) "${food.title} in your bag!" else "All three pairs!")
        } else bay.cue?.invoke(Cue.PEARL)
        return true
    }

    fun drove(meters:Float) {
        val n=pal ?: return
        if(!traveling || plan!=Hangout.RIDE || complete || meters<=0) return
        val at=distance
        distance=(distance+meters).coerceAtMost(1200f)
        if(distance>=1200f) {
            n.driveSpot=bay.district
            finish("What a view!")
        } else if(at<550 && distance>=550) town.speak(n,if(bay.evening) "Look at the lights!" else "Windows down!")
    }
    fun caught(round:BayRound) {
        if(!canFish || complete || round.angler!==pal?.person || !round.paid || round.place!=Place.LAKE) return
        pal!!.catchIndex=round.species
        finish("We caught a ${fishNames[round.species]}!")
    }
    fun helpAtCamp() {
        if(!camping || complete || !life.tent || life.fire || life.sticks!=0) return
        life.collect(Station.LOG1)
        town.speak(pal!!,"Got a log!")
        bay.say("${pal!!.name} brought a log • 1/3")
    }
    fun campfire() {
        if(camping && life.fire && !complete) finish("Under the stars!")
    }

    private fun finish(line:String) {
        val n=pal ?: return
        val activity=plan ?: return
        if(complete) return
        complete=true
        if(n.outingDay!=town.day) n.hearts=(n.hearts+1).coerceAtMost(5)
        n.outingDay=town.day
        n.lastOuting=activity
        n.stickers=n.stickers or (1 shl activity.ordinal)
        n.outingCount++
        town.speak(n,"Best day!")
        life.notice("$line • ♥ ${n.name}",Cue.DELIVERY)
    }

    fun invitationTick(dt:Float) {
        if(inviteDay!=town.day) invite=null
        if(pal!=null || inviteDay==town.day || life.elapsed>=296 || bay.atPier) return
        timer+=dt
        if(timer<4f) return
        timer=0f
        val friends=town.neighbors.values.filter(::eligible)
        if(friends.isEmpty()) return
        val n=friends[(town.day-1)%friends.size]
        val start=when(n.place) {
            Place.LAKE,Place.FERRY,Place.BEACON -> Hangout.FISH
            Place.WOODS,Place.MOTH,Place.STARS,Place.KITE -> Hangout.CAMP
            Place.GARAGE,Place.POST,Place.YARD,Place.RIDGE -> Hangout.RIDE
            else -> Hangout.HOME
        }
        val ideas=Hangout.entries
        val offset=start.ordinal+town.day-1
        val plan=ideas.indices.map { ideas[(offset+it)%ideas.size] }
            .minBy { (if(n.hasSticker(it)) 1 else 0)+(if(it==n.lastOuting) 2 else 0) }
        inviteDay=town.day
        invite=Invitation(n,plan)
        town.speak(n,"Want to play?")
        life.notice("${n.name} is calling • Pull out the phone",Cue.PICKUP)
    }

    fun placeFriend(dt:Float,reset:Boolean=false) {
        val c=pal?.person ?: return
        if(!reset && bay.speaker?.neighbor===pal) return
        val p=position
        val room=life.room
        val inSeat=traveling || room==Room.SEA
        val withPet=life.pet!=null && (p.x<245 || room==null && p.x<bay.district.point.x)
        val side=if(withPet || room!=null && p.x>965) -1 else 1
        val ideal=when {
            inSeat -> p
            camping && life.fire && p.distance(Station.HEARTH.pos)<218 -> Spot(305f,666f)
            room!=null -> Spot((p.x+side*118).coerceIn(65f,1135f),(p.y-11).coerceIn(if(room.outdoor) 151f else 371f,if(room.outdoor) 744f else 585f))
            else -> {
                val beside=Spot(p.x+side*115,p.y-12)
                val other=Spot(p.x-side*115,p.y-12)
                when {
                    BayMap.open(beside) -> beside
                    BayMap.open(other) -> other
                    else -> p
                }
            }
        }
        val old=c.pos
        val snap=reset || lastRoom!=room || previousCar!=bay.driving || inSeat || old.distance(ideal)>330
        val next=if(snap) ideal else old.toward(ideal,dt*368)
        c.pos=if(room!=null || BayMap.open(next)) next else ideal
        c.walking=!snap && old.distance(c.pos)>0.05f
        if(c.walking) c.gait+=old.distance(c.pos)*0.051f
        c.face=if(c.walking && abs(old.x-c.pos.x)>0.1f) (if(old.x<c.pos.x) 1 else -1) else if(c.pos.x>p.x) -1 else 1
        c.outside=room==null && !inSeat
        c.working=false
        c.activity=if(inSeat) "riding with you" else "hanging out with you"
        previousCar=bay.driving
        lastRoom=room
    }
}
