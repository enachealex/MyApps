package com.family.kidview.pier

import kotlin.math.*
import kotlin.random.Random

/** Persistent relationships and physical quest targets, independent of the story and paid jobs. */
internal class Town(private val bay:BayGame,read:(String)->String?) {
    val neighbors=bay.streets.residents.associate { it.work to Neighbor(it,read("pal${it.work.name}")) }
    operator fun get(place:Place)=neighbors.getValue(place)
    val day get()=bay.life.day
    val active get()=neighbors.values.filter { it.step.active }
    var tracked=neighbors.values.find { it.place.name==read("following") && it.step.active }
        private set
    val findSites=Place.entries.associateWith { it.favorSpot() }
    private val seed=read("townSeed")?.toIntOrNull()?.takeIf { it in 0..9999 } ?: Random.nextInt(10000)
    val fairs=mutableListOf<StreetFair>()
    val chats=Conversations(this,bay,read)
    val friends=Hangouts(this,bay,read)
    fun eventAt(place:Place)=fairs.firstOrNull { it.place==place } ?: chats.parties.firstOrNull { it.place==place }
    inline fun forEvents(block:(StreetFair)->Unit) {
        for(f in fairs) block(f)
        for(f in chats.parties) block(f)
    }
    fun notifyPlan() { news=true }
    private var lastDay=day
    var stamps=(read("stamps")?.toIntOrNull() ?: 0) and 63
        private set
    var news=false
        private set
    private var approach:(()->Unit)?=null
    var speaking:Neighbor?=null
        private set
    var hello=""
        private set
    private var chatter:Neighbor?=null
    private var chatterTime=0f
    private var chatterText=""
    private var nextReaction=0f
    private fun opens(slot:Int)=when(slot) {
        1 -> 88+(seed+day*13)%37
        2 -> 220+(seed+day*7)%16
        else -> 0
    }
    init {
        if(read("fairDay")?.toIntOrNull()==day) {
            for(record in read("fairs").orEmpty().split('|').take(3)) {
                val parts=record.split(',')
                val p=Place.entries.find { it.name==parts.first() } ?: break
                if(fairs.any { it.place==p }) break
                val kind=Happening.entries.firstOrNull { it.name==parts.getOrNull(3) && it.ordinal/2==fairs.size }
                val fair=makeFair(fairs.size,p,parts.getOrNull(1)?.toIntOrNull() ?: 0,kind)
                fair.firstDuck=if(parts.getOrNull(2)=="2") 2 else 0
                fairs+=fair
            }
        }
        chats.restore()
        refresh(false)
        news=read("townSeen")?.toIntOrNull()!=day*4+fairs.size
    }
    fun snapshot()=neighbors.values.joinToString(";") { "pal${it.place.name}=${it.snapshot()}" }+
        ";following=${tracked?.place?.name};townSeed=$seed;fairDay=$day;stamps=$stamps;townSeen=${if(news) -1 else day*4+fairs.size};fairs="+
        fairs.joinToString("|") { "${it.place.name},${it.count},${it.firstDuck},${it.kind.name}" }+chats.snapshot()+";"+friends.snapshot()
    fun readBoard() { news=false }
    private fun makeFair(slot:Int,p:Place,count:Int,kind:Happening?=null):StreetFair {
        // Each two-day block contains both games for this time of day. Shuffle each block.
        val order=if(day<=2) (if(slot==0) 0 else (1+seed+slot)%2)
            else Random(seed+((day-1)/2)*113+slot*17).nextInt(2)
        val pair=(day-1+order)%2
        return StreetFair(kind ?: Happening.entries[slot*2+pair],p,count,seed+day*19+slot*7)
    }
    fun refresh(announce:Boolean=true) {
        if(day!=lastDay) {
            lastDay=day
            fairs.clear()
            chatter=null
            nextReaction=0f
        }
        while(fairs.size<3 && bay.life.elapsed>=opens(fairs.size)) {
            val slot=fairs.size
            val options=Place.entries.filter { eventAt(it)==null }
            val index=when(slot) {
                0 -> ((day-1)*7)%options.size
                1 -> (day*3+seed)%options.size
                else -> (seed+day*5+3)%options.size
            }
            // One surprise tends to turn up on the player's own block.
            val place=if(slot==1 && bay.district in options && bay.life.room==null) bay.district else options[index]
            val fair=makeFair(slot,place,0)
            fairs+=fair
            news=true
            if(announce) bay.life.notice("${fair.kind.title} at ${place.title}! • Town")
        }
    }

    fun celebrate(fair:StreetFair) {
        val plan=chats.completed(fair)
        val host=plan?.owner ?: this[fair.place]
        host.lastEvent=fair.kind
        host.events++
        host.remember(Memory.PARTY,day,1)
        stamps=stamps or (1 shl fair.kind.ordinal)
        bay.addCoins(fair.pay)
        speak(host,"Hooray!")
        bay.life.notice(if(plan!=null) "+${fair.pay} coins • Tell ${host.name}!" else "${host.name} cheers! +${fair.pay} coins",Cue.DELIVERY)
    }

    fun work(place:Place) {
        val n=this[place]
        if(n.workDay!=day) {
            n.workDay=day
            n.remember(if(place==Place.HOME) Memory.FLOWERS else Memory.LOCAL_JOB,day,1)
        }
        if(n.step==QuestStep.WORK) {
            n.step=QuestStep.THANKS
            news=true
            speak(n,"Thank you!")
        }
    }
    private fun workDone(n:Neighbor)=n.workDay==day ||
        (n.place==Place.HOME && bay.field.done(Gear.CAN,-1)) ||
        Gear.byDistrict[n.place]?.let { bay.field.count(it)==3 }==true

    fun talk(person:Citizen) {
        val n=this[person.work]
        val hero=if(bay.moss) "Moss" else "Pip"
        val friend=this[n.story.recipient]
        val tribute=chats.tribute(n)
        val newsFromFriend=friend.lastEvent?.takeIf { friend.memory==Memory.PARTY && friend.memoryDay>=n.lastDay && n.lastDay<day }
        hello=when {
            tribute!=null && n.lastDay<=tribute.finishedDay -> "I saw my name on the ribbon at ${tribute.owner.place.title}. Thank you!"
            n.lastOuting!=null && n.lastDay<=n.outingDay -> n.outingMemory()!!
            newsFromFriend!=null -> "${friend.name} told me how you helped at the ${newsFromFriend.title.lowercase()}!"+
                if(n.firstDay==0) " I’m ${n.name}." else ""
            n.firstDay==0 -> "Hi, $hero! I’m ${n.name}, the ${person.job}."
            n.lastDay==day -> "Back so soon, $hero?"
            n.hearts>=5 -> "There’s my best friend! I was hoping you’d visit."
            n.lastDay==day-1 -> "It was fun seeing you yesterday, $hero!"
            else -> "Welcome back, $hero! We first met on day ${n.firstDay}."
        }
        if(n.firstDay==0) n.firstDay=day
        if(n.lastDay!=day) {
            n.lastDay=day
            n.metDays++
            n.hearts=min(5,n.hearts+1)
        }
        speaking=n
    }
    fun gift(n:Neighbor):Boolean {
        if(n!==speaking || n.giftDay==day || !bay.life.give(n.favorite)) return false
        n.giftDay=day
        n.remember(Memory.GIFT,day,1)
        hello="My favorite! Thanks, ${if(bay.moss) "Moss" else "Pip"}!"
        speak(n,"Yum!")
        bay.life.notice("${n.name} loved your gift",Cue.PICKUP)
        return true
    }
    fun snack(n:Neighbor):Boolean {
        if(n!==speaking || n.hearts<5 || n.treatDay==day || !bay.life.receive(Food.TART)) return false
        n.treatDay=day
        bay.life.notice("${n.name} packed a berry tart for you",Cue.PICKUP)
        return true
    }
    fun accept(n:Neighbor):Boolean {
        if(n!==speaking) return false
        n.step=when(n.step) {
            QuestStep.OFFER -> QuestStep.SEARCH
            QuestStep.FOLLOW_UP -> if(workDone(n)) QuestStep.THANKS else QuestStep.WORK
            else -> return false
        }
        tracked=n
        bay.life.notice("Quest • ${n.title}",Cue.PICKUP)
        return true
    }
    fun forRecipient(n:Neighbor)=neighbors.values.find {
        it.step==QuestStep.DELIVER && it.story.recipient==n.place
    }
    fun deliver(source:Neighbor):Boolean {
        val receiver=speaking ?: return false
        if(source.step!=QuestStep.DELIVER || receiver.place!=source.story.recipient) return false
        source.step=QuestStep.RETURN
        tracked=source
        receiver.deliveredFrom=source.place
        receiver.remember(Memory.DELIVERY,day,1)
        bay.life.notice("Go tell ${source.name}!",Cue.PICKUP)
        return true
    }
    fun claim(n:Neighbor):Boolean {
        if(n!==speaking || n.step!=QuestStep.RETURN && n.step!=QuestStep.THANKS) return false
        val first=n.step==QuestStep.RETURN
        val pay=n.step.reward
        n.step=if(first) QuestStep.FOLLOW_UP else QuestStep.COMPLETE
        n.remember(if(first) Memory.FIRST else Memory.SECOND,day,1)
        if(tracked==n) tracked=active.firstOrNull()
        bay.addCoins(pay)
        bay.life.notice("${n.name} • +$pay coins",Cue.DELIVERY)
        return true
    }

    fun nextPerson(n:Neighbor)=when(n.step) {
        QuestStep.DELIVER -> this[n.story.recipient]
        QuestStep.SEARCH, QuestStep.WORK -> null
        else -> n
    }
    fun clue(n:Neighbor)=when(n.step) {
        QuestStep.SEARCH -> "Find the ${n.story.item} at ${n.story.lostAt.title}"
        QuestStep.DELIVER -> "Take the ${n.story.item} to ${this[n.story.recipient].name}"
        QuestStep.RETURN,QuestStep.THANKS -> "Talk to ${n.name} for ${n.step.reward} coins"
        QuestStep.WORK -> if(n.place==Place.HOME) "Water the cabin planter" else "Finish ${n.place.activity} at ${n.place.title}"
        QuestStep.COMPLETE -> "Both quests complete!"
        else -> "Ask ${n.name} about “${n.title}”"
    }
    fun guide(n:Neighbor) {
        if(n.step.active) tracked=n
        nextPerson(n)?.let { bay.findNeighbor(it.person); return }
        when(n.step) {
            QuestStep.SEARCH -> fetch(n)
            QuestStep.WORK -> when {
                n.place==Place.HOME -> if(!bay.field.has(Gear.CAN)) bay.field.guide(Gear.CAN) else {
                    if(bay.life.room!=null) bay.leaveRoom()
                    bay.field.tap(Gear.planter)
                }
                n.place.east -> bay.field.guide(Gear.byDistrict.getValue(n.place))
                bay.job==n.place -> {
                    if(bay.life.room!=null) bay.leaveRoom()
                    bay.target?.let { bay.visit(it) }
                }
                else -> bay.travel(n.place)
            }
            else -> Unit
        }
    }

    fun cancel() { approach=null }
    fun onArrival(block:()->Unit) { approach=block }
    internal fun walkTo(end:Spot,curb:Spot=BayMap.district(end).point,after:()->Unit) {
        if(bay.life.room!=null) bay.leaveRoom()
        // Stop at the curb first. Parking directly on a target can push the player
        // onto the next block or leave the car over an interactive prop.
        val destination=if(bay.driving==null) end else curb
        bay.visit(destination)
        approach={
            if(bay.player.distance(destination)<35f) {
                if(bay.driving!=null) {
                    bay.park()
                    walkTo(end,after=after)
                } else after()
            }
        }
    }
    private fun fetch(n:Neighbor) {
        val p=findSites.getValue(n.story.lostAt)
        val beside=listOf(Spot(p.x-81,p.y+28),Spot(p.x+81,p.y+28),p).first(BayMap::open)
        walkTo(beside) {
            if(n.step==QuestStep.SEARCH && bay.player.distance(p)<205) {
                bay.errand(Spot(p.x,p.y-81),"Lift the ${n.story.item} out of the grass",Stroke.LIFT,Item.PARCEL) {
                    if(n.step==QuestStep.SEARCH) {
                        n.step=QuestStep.DELIVER
                        tracked=n
                        news=true
                        bay.life.notice(clue(n),Cue.PICKUP)
                    }
                }
            }
        }
    }
    fun attend(fair:StreetFair) {
        if(eventAt(fair.place)!==fair || fair.complete) return
        val block=fair.place.point
        val curb=if(fair.center.x>block.x-220) Spot(block.x-462,block.y) else block
        walkTo(fair.viewingSpot,curb) {
            if(eventAt(fair.place)===fair) bay.say(fair.kind.hint)
        }
    }
    fun festivalTouch(p:Spot):FairGesture? {
        if(bay.wild.zone!=null || bay.atPier || bay.play!=null || bay.field.throwing) return null
        val fair=eventAt(bay.district) ?: return null
        if(!fair.inReach(bay) || fair.complete) return null
        return FairGesture(bay,fair).takeIf { it.press(it.local(p)) }
    }
    fun tap(p:Spot):Boolean {
        if(chats.tap(p)) return true
        val place=BayMap.district(p)
        val n=this[place]
        if(n.step==QuestStep.SEARCH) {
            val spot=findSites.getValue(place)
            if(hypot(spot.x-p.x,spot.y-p.y-45)<66) { fetch(n); return true }
        }
        val fair=eventAt(place)?.takeUnless { it.complete } ?: return false
        val i=fair.hit(p,bay.time)
        if(i==null && hypot(p.x-fair.center.x,p.y-fair.center.y+61)>80) return false
        if(!fair.inReach(bay)) attend(fair)
        else bay.say(fair.kind.hint)
        return true
    }
    fun bubble(n:Neighbor)=if(chatter==n && chatterTime>0) chatterText else null
    internal fun speak(n:Neighbor,words:String) {
        chatter=n
        chatterText=words
        chatterTime=3f
        nextReaction=8f
    }

    fun step(dt:Float) {
        if(lastDay!=day || fairs.size<3 && bay.life.elapsed>=opens(fairs.size)) refresh()
        friends.invitationTick(dt)
        chatterTime-=dt
        nextReaction-=dt
        forEvents { it.tick(bay,dt) }
        if(bay.life.room!=null) return
        if(!bay.moving && bay.route.isEmpty()) {
            val arrived=approach
            approach=null
            arrived?.invoke()
        }
        if(nextReaction>0) return
        val n=this[bay.district]
        if(n===friends.pal || !n.person.outside || n.person.pos.distance(bay.player)>246) return
        val reaction=when {
            bay.driving!=null && bay.speed>319 -> Memory.SPEED
            bay.field.covered && bay.moving -> Memory.QUIET
            bay.life.pet!=null && bay.driving==null -> Memory.PET
            else -> null
        }
        if(reaction!=null && n.reactionDay!=day) {
            n.reactionDay=day
            if(n.memoryDay!=day || n.memory==Memory.NONE) n.remember(reaction,day)
            speak(n,when(reaction) {
                Memory.SPEED -> "Easy there!"
                Memory.QUIET -> "So quiet!"
                else -> "Hi, ${bay.life.pet?.title}!"
            })
        } else if(chatter!=n || n.lastDay!=day && chatterTime< -15) {
            speak(n,when {
                chats[n].beat==Beat.REPORT -> "How’d it go?"
                chats.invitation(n)!=null -> "Count me in!"
                chats.tribute(n)!=null -> "My ribbon!"
                chats[n].built -> "Love our sign!"
                chats[n].hosted -> "Great party!"
                n.step==QuestStep.THANKS || n.step==QuestStep.RETURN -> "Thank you!"
                forRecipient(n)!=null -> "For me?"
                n.hearts>=3 -> "Hey, friend!"
                n.firstDay!=0 -> "Hi again!"
                else -> "Psst! A quest!"
            })
        }
    }
}
