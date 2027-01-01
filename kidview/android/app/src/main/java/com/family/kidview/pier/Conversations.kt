package com.family.kidview.pier

import kotlin.math.hypot

internal enum class Idea { BUILD, PARTY }
internal enum class Beat {
    ASK, DETAIL, TEAM, INVITE, WOOD, PAINT, PLAY, REPORT, DONE;
    val active get()=this in INVITE..REPORT
}
internal enum class Answer { MORE, BUILD, PARTY, RETHINK, PAIR, INVITE, SUN, SEA, FINISH, SHARE, AGAIN }
internal enum class Credit { HOST, GUEST, BAY }
internal data class Reply(val id:Answer,val words:String,val hint:String?=null)

/** Only stable names and counters go in the save. The dialog itself can close at any turn. */
internal class Conversation(val owner:Neighbor,val guest:Neighbor,stored:String?) {
    val topic=chatTopics.getValue(owner.place)
    private val parts=stored.orEmpty().split(',')
    private fun part(i:Int)=parts.getOrNull(i)
    private fun count(i:Int)=part(i)?.toIntOrNull()?.coerceIn(0,999999) ?: 0
    var idea=Idea.entries.find { it.name==part(1) }
    var beat=Beat.entries.find { it.name==part(0) && (it<Beat.TEAM || idea!=null) } ?: Beat.ASK
    var invited=part(2)=="1"
    var gold=part(3)!="0"
    var built=count(4)>0
    var hosted=count(5)>0
    var finishedDay=count(6)
    var recoloredDay=count(7)
    var credit=Credit.entries.find { it.name==part(11) }
    val thankYou get()=when(credit) {
        Credit.HOST -> owner.name
        Credit.GUEST -> guest.name
        Credit.BAY -> "Everyone"
        null -> null
    }
    var fair:StreetFair?=null
    val title get()=if(idea==Idea.PARTY) topic.game.title else topic.landmark
    val total get()=(if(built) 1 else 0)+(if(hosted) 1 else 0)
    val nextSpeaker get()=when(beat) {
        Beat.INVITE -> guest
        Beat.REPORT -> owner
        else -> null
    }
    val material get()=when(beat) {
        Beat.WOOD -> "wood"
        Beat.PAINT -> "paint"
        else -> null
    }
    val tint get()=if(gold) GOLD else 0x37cddb
    val memory get()=when {
        beat==Beat.INVITE -> "We’re asking ${guest.name} to help with $title."
        beat.active -> "We’re working on $title${if(invited) " with ${guest.name}" else " together"}."
        beat==Beat.DONE -> "We finished the ${title.lowercase()} on day $finishedDay."+
            (thankYou?.let { " Our ribbon thanks $it." } ?: "")
        else -> null
    }
    val clue get()=when(beat) {
        Beat.INVITE -> "Invite ${guest.name} to join us."
        Beat.WOOD,Beat.PAINT -> "Find the $material at ${owner.place.title}."
        Beat.PLAY -> fair?.let { "Play at ${it.place.title}. ${it.kind.hint}" }
            ?: "Finish another party to free a spot."
        Beat.REPORT -> "Tell ${owner.name} the good news for 25 coins."
        else -> "Talk to ${owner.name}."
    }

    fun snapshot()=listOf(beat.name,idea?.name ?: "",if(invited) 1 else 0,if(gold) 1 else 0,
        if(built) 1 else 0,if(hosted) 1 else 0,finishedDay,recoloredDay,
        fair?.place?.name ?: "",fair?.count ?: 0,fair?.firstDuck ?: 0,credit?.name ?: "").joinToString(",")

    fun restoreFair():StreetFair? {
        val p=Place.entries.find { it.name==part(8) } ?: return null
        if(beat!=Beat.PLAY || idea!=Idea.PARTY) return null
        return newFair(p,count(9).coerceAtMost(topic.game.goal-1)).also {
            it.firstDuck=if(count(10)==2) 2 else 0
        }
    }
    fun newFair(place:Place,progress:Int=0)=StreetFair(topic.game,place,progress,211+owner.place.ordinal*7)

    fun line(visitor:Neighbor,day:Int):String {
        if(visitor===guest && beat==Beat.INVITE) return "You and ${owner.name} need help with the ${title.lowercase()}? I’m in! Which color should I bring?"
        return when(beat) {
            Beat.ASK -> if(total==0) topic.question else "I’m ready to try your other idea. What do you think?"
            Beat.DETAIL -> topic.detail
            Beat.TEAM -> (if(idea==Idea.BUILD) topic.makeReply else topic.hostReply)+" Who’s in?"
            Beat.INVITE -> "I’ll get started. Can you ask ${guest.name} to join us?"
            Beat.WOOD -> if(invited) "${guest.name} picked out the colors. Let’s find wood for our ${title.lowercase()}."
                else "Just the two of us! Let’s find wood for our ${title.lowercase()}."
            Beat.PAINT -> "We’ve got the wood. Now we need paint. Look for the brush!"
            Beat.PLAY -> fair?.let { "Our ${title.lowercase()} is ready at ${it.place.title}! Can you get the party started?" }
                ?: "The parks are full. Let’s finish another party first."
            Beat.REPORT -> (if(idea==Idea.PARTY) "What a party!" else "The ${title.lowercase()} is ready!")+
                " Who should we thank on our ribbon?"
            Beat.DONE -> when {
                total==2 && recoloredDay==day -> "I love the new color. Come back tomorrow if you want to change it."
                total==2 -> "We made a ${topic.landmark.lowercase()} and hosted a ${topic.game.title.lowercase()}! Want to paint our sign again?"
                day>finishedDay && built -> "Our ${title.lowercase()} is still making people smile. Ready for a ${topic.game.title.lowercase()}?"
                day>finishedDay -> "Remember our ${title.lowercase()}? Let’s make a ${topic.landmark.lowercase()} to remember it by."
                else -> when(credit) {
                    Credit.HOST -> "My name on a ribbon? You made my day!"
                    Credit.GUEST -> "${guest.name} will love seeing that ribbon!"
                    else -> "A ribbon for the whole bay. I love it!"
                }+" Look outside! Come back tomorrow for another idea."
            }
        }
    }
    fun options(visitor:Neighbor,day:Int):List<Reply> {
        if(visitor===guest && beat==Beat.INVITE || visitor===owner && beat==Beat.DONE && total==2 && recoloredDay!=day)
            return listOf(Reply(Answer.SUN,"Sunshine yellow, please!"),Reply(Answer.SEA,"Ocean blue, like the bay!"))
        if(visitor!==owner) return emptyList()
        return when(beat) {
            Beat.ASK,Beat.DETAIL -> buildList {
                if(!built) add(Reply(Answer.BUILD,topic.make,"Build • ${topic.landmark}"))
                if(!hosted) add(Reply(Answer.PARTY,topic.host,"Play • ${topic.game.title}"))
                if(beat==Beat.ASK && total==0) add(Reply(Answer.MORE,"Tell me more!"))
            }
            Beat.TEAM -> listOf(
                Reply(Answer.PAIR,"Just you and me!","Two hearts for ${owner.name}"),
                Reply(Answer.INVITE,"Let’s invite ${guest.name} too!","One heart each for ${owner.name} and ${guest.name}"),
                Reply(Answer.RETHINK,"Can we think it over?"))
            Beat.REPORT -> listOf(
                Reply(Answer.FINISH,"You, ${owner.name}! It was your idea.","Thank ${owner.name} • 25 coins"),
                if(invited) Reply(Answer.SHARE,"${guest.name} brought the colors!","Thank ${guest.name} • 25 coins")
                else Reply(Answer.SHARE,"Let’s thank the whole town!","Ribbon for everyone • 25 coins"))
            Beat.DONE -> if(total==1 && day>finishedDay) listOf(Reply(Answer.AGAIN,"Let’s try it!")) else emptyList()
            else -> emptyList()
        }
    }
}

/** Player-made plans run alongside the Night Market, local favors and the rotating daily events. */
internal class Conversations(private val town:Town,private val bay:BayGame,read:(String)->String?) {
    val stories=town.neighbors.mapValues { (p,n) -> Conversation(n,town[n.story.recipient],read("chat${p.name}")) }
    operator fun get(n:Neighbor)=stories.getValue(n.place)
    val active get()=stories.values.filter { it.beat.active }
    private val extras=mutableListOf<StreetFair>()
    val parties:List<StreetFair> get()=extras
    val supplySpots=Place.entries.associateWith { p ->
        val c=p.point
        val avoid=listOf(p.lantern,p.favorSpot(),Gear.canStart,Gear.planter)+
            Gear.byDistrict[p]?.points.orEmpty()+Room.doors.map { it.entrance }
        // Clear of the daily fair on the west side, the driving lanes and the waterfront.
        listOf(515 to -354,573 to 180,503 to -190,228 to -395,43 to -410,539 to 300)
            .map { (x,y) -> Spot(c.x+x,c.y+y) }.filter { spot ->
                BayMap.open(spot) && !BayMap.onRoad(spot) && avoid.none { it.distance(spot)<142 }
            }.take(2)
    }
    fun supply(s:Conversation):Spot?=when(s.beat) {
        Beat.WOOD -> supplySpots.getValue(s.owner.place).first()
        Beat.PAINT -> supplySpots.getValue(s.owner.place).last()
        else -> null
    }
    fun invitation(n:Neighbor)=stories.values.firstOrNull { it.guest===n && it.beat==Beat.INVITE }
    fun tribute(n:Neighbor)=stories.values.firstOrNull { it.guest===n && it.credit==Credit.GUEST }
    fun snapshot()=stories.values.filter { it.beat!=Beat.ASK || it.total>0 }
        .joinToString("") { ";chat${it.owner.place.name}=${it.snapshot()}" }
    fun restore() {
        for(s in stories.values) {
            val f=s.restoreFair() ?: continue
            if(town.eventAt(f.place)==null && extras.size<Place.entries.size-3) open(s,f)
        }
        allocate()
    }
    private fun open(s:Conversation,f:StreetFair) {
        s.fair=f
        extras+=f
    }
    private fun allocate() {
        for(s in stories.values) {
            if(s.beat!=Beat.PLAY || s.fair!=null) continue
            // Reserve space for the three daily events. Never evict an event already in play.
            if(extras.size>=Place.entries.size-3) return
            val home=s.owner.place
            val spot=when {
                town.eventAt(home)==null -> home
                town.eventAt(s.guest.place)==null -> s.guest.place
                else -> Place.entries.filter { town.eventAt(it)==null }.minBy { it.point.distance(home.point) }
            }
            open(s,s.newFair(spot))
        }
    }
    private fun start(s:Conversation) {
        s.beat=if(s.idea==Idea.BUILD) Beat.WOOD else Beat.PLAY
        allocate()
    }
    fun reply(s:Conversation,id:Answer):Boolean {
        val speaker=town.speaking ?: return false
        if(stories[s.owner.place]!==s || s.options(speaker,town.day).none { it.id==id }) return false
        when(id) {
            Answer.MORE -> s.beat=Beat.DETAIL
            Answer.BUILD, Answer.PARTY -> {
                s.idea=if(id==Answer.BUILD) Idea.BUILD else Idea.PARTY
                s.beat=Beat.TEAM
            }
            Answer.RETHINK, Answer.AGAIN -> { s.idea=null; s.beat=Beat.ASK }
            Answer.PAIR,Answer.INVITE -> {
                s.invited=id==Answer.INVITE
                s.owner.hearts=(s.owner.hearts+if(s.invited) 1 else 2).coerceAtMost(5)
                if(s.invited) s.beat=Beat.INVITE else start(s)
            }
            Answer.SUN,Answer.SEA -> {
                s.gold=id==Answer.SUN
                if(s.beat==Beat.INVITE) {
                    s.guest.hearts=(s.guest.hearts+1).coerceAtMost(5)
                    start(s)
                } else s.recoloredDay=town.day
            }
            Answer.FINISH, Answer.SHARE -> {
                s.credit=when {
                    id==Answer.FINISH -> Credit.HOST
                    s.invited -> Credit.GUEST
                    else -> Credit.BAY
                }
                val honoree=if(s.credit==Credit.HOST) s.owner else if(s.credit==Credit.GUEST) s.guest else null
                if(honoree!=null) honoree.hearts=(honoree.hearts+1).coerceAtMost(5)
                if(s.idea==Idea.BUILD) s.built=true else s.hosted=true
                s.finishedDay=town.day
                s.beat=Beat.DONE
                bay.addCoins(25)
            }
        }
        if(s.beat.active) town.notifyPlan()
        val reaction=when(id) {
            Answer.FINISH,Answer.SHARE -> "We did it!"
            Answer.INVITE -> "Great team!"
            Answer.PAIR -> "Count me in!"
            Answer.SEA,Answer.SUN -> "Good pick!"
            else -> null
        }
        if(reaction!=null) town.speak(speaker,reaction)
        return true
    }

    fun completed(f:StreetFair):Conversation? {
        val s=stories.values.find { it.fair===f } ?: return null
        if(!f.complete) return null
        s.beat=Beat.REPORT
        extras.remove(f)
        s.fair=null
        allocate()
        town.notifyPlan()
        return s
    }
    fun guide(s:Conversation) {
        when(s.beat) {
            Beat.INVITE,Beat.REPORT -> bay.findNeighbor(s.nextSpeaker!!.person)
            Beat.PLAY -> s.fair?.let(town::attend)
            Beat.WOOD,Beat.PAINT -> gather(s)
            else -> Unit
        }
    }
    fun tap(p:Spot):Boolean {
        val s=stories.getValue(BayMap.district(p))
        val target=supply(s) ?: return false
        if(hypot(p.x-target.x,p.y-target.y+42)>72) return false
        gather(s)
        return true
    }
    private fun gather(s:Conversation) {
        val p=supply(s) ?: return
        val beside=listOf(Spot(p.x-85,p.y+22),Spot(p.x+85,p.y+22),p).first(BayMap::open)
        town.walkTo(beside) {
            if(supply(s)==p && bay.player.distance(p)<105) {
                val wood=s.beat==Beat.WOOD
                val message=if(wood) "Place the three sign posts" else "Brush the paint back and forth"
                bay.errand(Spot(p.x,p.y-76),message,if(wood) Stroke.ROW else Stroke.RUB,
                    if(wood) Item.LOG else Item.PAINT) {
                    if(supply(s)==p) {
                        s.beat=if(wood) Beat.PAINT else Beat.REPORT
                        town.notifyPlan()
                        bay.life.notice(if(wood) "Posts set! Find the paint" else "Ready! Visit ${s.owner.name}",Cue.PICKUP)
                    }
                }
            }
        }
    }
}
