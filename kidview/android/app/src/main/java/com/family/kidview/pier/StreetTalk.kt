package com.family.kidview.pier

/** A single turn of conversation. The Compose speech bubble uses the speaker's
 * projected head position. Touching the street still moves the player. */
internal class Speech(
    private val bay:BayGame, val name:String, val words:String, center:Spot,
    val neighbor:Neighbor?=null, val walker:Friend?=null, val request:Station?=null
):LocalPlay(center,220f,210f) {
    class Choice(val words:String,val icon:Food?,val choose:()->Unit)
    val replies=mutableListOf<Choice>()
    fun answer(words:String,icon:Food?=null,action:()->Unit) {
        replies.add(Choice(words,icon) {
            if(bay.play===this) {
                bay.putAway()
                action()
            }
        })
    }
    override val hint=""
    override fun press(p:Spot)=false
    override fun move(p:Spot) {}
    override fun lift(p:Spot) {}
    override fun cancel() {}
    override fun draw(a:PierArt,t:Float) {}
}

internal val BayGame.here get()=when {
    wild.zone!=null -> wild.pos
    life.room!=null -> life.outing.pos
    else -> player
}

internal val BayGame.speaker get()=when(val active=play) {
    is Speech -> active
    is Backpack -> active.recipient
    else -> null
}

private fun BayGame.sayTo(name:String,words:String,p:Spot,n:Neighbor?=null,f:Friend?=null,request:Station?=null,answers:Speech.()->Unit) {
    val side=if(here.x<p.x) 1f else -1f
    if(life.room==null) face=side else life.outing.face=side
    n?.person?.let { it.walking=false;it.face=-side.toInt() }
    begin(Speech(this,name,words,p,n,f,request).apply(answers))
    wild.act(Motion.REACH)
}

private fun BayGame.withNeighbor(n:Neighbor,line:String,answers:Speech.()->Unit) {
    val where=if(life.room!=null && !n.person.visiting) Spot(981f,302f) else n.person.pos
    sayTo(n.name,line,where,n,answers=answers)
}

internal fun BayGame.chatWith(n:Neighbor) {
    val invitation=town.chats.invitation(n)
    val own=town.chats[n]
    if(invitation!=null) discuss(n,invitation)
    else if(own.beat!=Beat.REPORT && (town.forRecipient(n)!=null || n.step==QuestStep.RETURN || n.step==QuestStep.THANKS))
        favor(n)
    else discuss(n,own,true)
}

private fun BayGame.discuss(n:Neighbor,s:Conversation,greet:Boolean=false) {
    val guest=s.owner!==n
    val words=when {
        guest && s.beat!=Beat.INVITE -> "Tell ${s.owner.name} I’m in! ${s.clue}"
        greet && s.beat==Beat.ASK -> town.hello+" "+s.line(n,town.day)
        else -> s.line(n,town.day)
    }
    withNeighbor(n,words) {
        for(reply in s.options(n,town.day)) answer(reply.words) {
            if(town.chats.reply(s,reply.id)) discuss(n,s)
        }
        if(s.beat.active && s.beat!=Beat.REPORT && !(guest && s.beat==Beat.INVITE)) {
            answer(when {
                s.nextSpeaker!=null -> "I’ll find ${s.nextSpeaker?.name}!"
                s.material!=null -> "I’ll get the ${s.material}!"
                else -> "Let’s go!"
            }) { town.chats.guide(s) }
        }
        if(guest) answer("What’s new with you?") { discuss(n,town.chats[n]) }
        else answer("Can I help?") { favor(n) }
        if(n.isFriend && (friends.pal==null || friends.pal===n))
            answer("Hang out?") { outingWith(n) }
    }
}

private fun BayGame.outingWith(n:Neighbor) {
    val current=friends.pal===n
    withNeighbor(n,if(current) "What should we do next?" else "I’d love to! Where should we go?") {
        for(a in Hangout.entries) answer(a.label) {
            if(current && a==friends.plan && !friends.complete || friends.start(n,a)) {
                continueOuting()
            }
        }
        if(current) answer("See you later!") { friends.goodbye() }
    }
}

private fun BayGame.favor(n:Neighbor) {
    val delivery=town.forRecipient(n)
    val line=when {
        delivery!=null -> "Is that the ${delivery.story.item} from ${delivery.name}?"
        n.step==QuestStep.OFFER -> n.story.opening
        n.step==QuestStep.FOLLOW_UP -> n.story.nextLine
        n.step==QuestStep.RETURN -> "You made it! Thanks for helping us both."
        n.step==QuestStep.THANKS -> n.story.ending
        n.step==QuestStep.COMPLETE -> n.recall() ?: "We did it! Have you seen our flag outside?"
        else -> town.clue(n)
    }
    withNeighbor(n,line) {
        when {
            delivery!=null -> answer("Here you go!") {
                errand(Spot(here.x,here.y-135),"Pass the ${delivery.story.item} to ${n.name}",Stroke.MOVE,Item.PARCEL) {
                    town.deliver(delivery)
                }
            }
            n.step==QuestStep.OFFER || n.step==QuestStep.FOLLOW_UP ->
                answer("I can do that!  +${n.step.reward}") { if(town.accept(n)) favor(n) }
            n.step==QuestStep.RETURN || n.step==QuestStep.THANKS ->
                answer("Happy to help!  +${n.step.reward}") { if(town.claim(n)) favor(n) }
            n.step.active -> answer("Show me where.") { town.guide(n) }
        }
        if(n.giftDay!=town.day) {
            val food=n.favorite
            if(life.count(food)>0) answer("I brought ${food.title.lowercase()}!",food) { openPack(recipient=this) }
            else answer("What’s your favorite snack?") {
                val room=if(food.cooked) Room.CAFE else Room.MARKET
                withNeighbor(n,"I love ${food.title.lowercase()}! You can find some at ${room.title}.") {
                    answer("I’ll get some!",food) { goInside(room) }
                    answer("Let’s talk.") { discuss(n,town.chats[n]) }
                }
            }
        }
        if(n.hearts>=5 && n.treatDay!=town.day && life.count(Food.TART)<99)
            answer("A tart for me?",Food.TART) { town.snack(n) }
        answer("Any other ideas?") { discuss(n,town.chats[n]) }
    }
}

internal fun BayGame.picnicWith(f:Friend) {
    if(driving!=null) park()
    val snack=f.favorite
    val petOnRight=life.pet!=null && (player.x<245 || player.x<district.point.x)
    val p=Spot(player.x+if(petOnRight) -119 else 119,player.y-10)
    sayTo(f.title,if(life.met(f)) "Thanks for our picnic! See you tomorrow."
        else "I’m taking a break. Could you share some ${snack.title.lowercase()} with me?",p,f=f) {
        if(!life.met(f)) {
            if(life.count(snack)>0) answer("I packed some!",snack) { openPack(recipient=this) }
            else answer("I’ll get some!",snack) { goInside(Room.MARKET) }
        }
        answer("See you later!") {}
    }
}

/** Room fixtures that don't already have a continuous gesture in Outing. */
internal fun BayGame.atStation(s:Station) {
    if(life.room!=s.room) return
    fun talk(words:String,action:Speech.()->Unit) =
        sayTo(s.friend?.title ?: s.label,words,s.pos,request=s,answers=action)
    when(s) {
        Station.TILL -> Register.market(life)
        Station.MENU,Station.GRILL,Station.OVEN,Station.KITCHEN -> begin(ServingBoard(life,s))
        Station.TABLE -> openPack()
        Station.BED -> life.sleep()
        Station.JUNE -> {
            val story=life.chapter
            talk(when(story) {
                Chapter.LETTER,Chapter.REUNION -> story.line
                Chapter.DONE -> "You lit up the whole bay! That gold star on the wall is yours."
                else -> story.guide
            }) {
                when(story) {
                    Chapter.LETTER -> answer("I’ll help!") {
                        life.meetJune()
                        talk("Here are 18 coins. Can you get an apple and bread at Clover Market?") {
                            answer("I’ll go now!",Food.APPLE) { goInside(Room.MARKET) }
                            answer("In a minute.") {}
                        }
                    }
                    Chapter.REUNION -> answer("I’ll mend the sails.") {
                        errand(Spot(881f,513f),"Trace the seam to mend the sail",Stroke.TRACE,Item.BAND) { life.meetJune() }
                    }
                    else -> answer("Show me where.") { followStory() }
                }
                answer("Can we fix up my cabin?") { counter?.invoke() }
            }
        }
        Station.STOCK -> talk("Could you help stock the shelves? I’ll pay 14 coins when all four are ready.") {
            answer("Let’s stock up!",life.requested) { begin(CounterPlay(life,s)) }
            if(life.items>0) answer("I’m ready to pay.") { life.outing.approach(Station.TILL) }
        }
        Station.BO -> {
            val meal=life.order
            if(life.count(meal)>0) talk("Is that ${meal.title.lowercase()} for my crew? I’ve got ${meal.price+10} coins for you!") {
                answer("Here you go!",meal) { openPack(recipient=this) }
            } else talk("Can you cook ${meal.title.lowercase()} for my crew? I’ll pay ${meal.price+10} coins.") {
                answer("I’ll make it!",meal) { life.outing.approach(Station.OVEN) }
                answer("I need groceries.") { goInside(Room.MARKET) }
            }
        }
        Station.PACK -> if(life.count(life.lunchFood)>0) {
            val basket=Speech(this,"the basket","",s.pos,request=s)
            openPack(recipient=basket)
        } else talk("Pack ${life.lunchFood.title.lowercase()} for a hungry hiker.") {
            answer("I’ll get some!",life.lunchFood) { goInside(Room.MARKET) }
        }
        Station.KIT -> talk(if(life.chapter==Chapter.CAMP) life.chapter.line else
            "Let’s camp! Pitch the tent and sneak past the owl for three logs.") {
            answer("Let’s check the tent.") { life.outing.approach(Station.TENT) }
        }
        Station.TENT -> if(life.fire) talk("Ready to sleep under the stars?") {
            answer("Goodnight!") { life.sleep() }
        } else life.notice("Light the fire first. You have ${life.sticks.countOneBits()} of 3 logs.")
        Station.HEARTH -> life.notice(if(life.tent) "Find three logs to light the fire." else "Pitch your tent first.")
        Station.BOAT -> life.outing.approach(Station.NORI)
        Station.NORI -> sayTo("Nori",if(life.chapter==Chapter.SAIL) life.chapter.line else
            "Bring three lanterns back to the jetty and earn 48 coins. Which boat do you want?",Station.NORI.pos,answers={
            for(boat in Boat.entries) answer(boat.title+if(boat==Boat.SKIFF) " • steady" else " • fast") { life.launch(boat) }
        })
        Station.LIGHTS -> talk("We’re getting ready for the Night Market. ${life.chapter.guide}") {
            answer("I’ll help!") { followStory() }
        }
        Station.PETS -> talk("Who’s coming with you today?") {
            for(animal in Pet.entries) if(life.pet!=animal) answer("${animal.title} the ${animal.kind}") { life.adopt(animal) }
            life.pet?.let {
                answer("Fetch, ${it.title}!") { life.prepareFetch() }
                answer("Snack time!") { openPack() }
            }
        }
        Station.PANTRY -> if(level>=3 && life.gardenDay!=life.day)
            errand(Spot(886f,205f),"Lift the greenhouse berries",Stroke.LIFT,Item.APPLE) { life.harvest() }
            else openPack()
        Station.CLOSET -> {
            life.hat=(life.hat+1)%4
            life.notice(listOf("No hat","Trail cap","Chef hat","Woolly hat")[life.hat]+" • Tap to change")
        }
        else -> Unit
    }
}
