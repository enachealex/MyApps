package com.family.kidview.pier

import kotlin.math.*

internal enum class CallState { CONTACTS, INCOMING, DIALING, TALKING, PLAN, TOGETHER, UNAVAILABLE }

/** This is a toy phone. Its address book only contains the town's NPCs. */
internal class BayPhone(b:BayGame,focus:Neighbor?=null):PocketPlay(b,378f,550f) {
    private val h=b.friends
    private val contacts=b.town.neighbors.values.sortedWith(compareByDescending<Neighbor> { it.isFriend }
        .thenByDescending { it.outingDay }.thenBy { it.place.ordinal })
    private val request=h.invite
    private var dialTime=0f
    private var incoming=false
    private var page=0
    private var selected:Hangout?=null
    var person:Neighbor?=null
        private set
    var state=CallState.CONTACTS
        private set
    val right=Spot(87f,177f)
    val left=Spot(-87f,177f)
    val middle=Spot(0f,181f)
    fun row(i:Int)=Spot(0f,-116f+85*i)
    fun option(i:Int)=Spot(-75f+150*(i%2),-4f+99*(i/2))
    private val together get()=h.pal!=null && h.pal===person
    private val suggestion get()=when {
        incoming -> selected?.invitation.orEmpty()
        else -> selected?.suggestion.orEmpty()
    }
    private val cantCall get()=when {
        person?.isFriend!=true -> "Visit me and earn three hearts so we can make plans."
        person?.awake!=true -> "I’m asleep. Call me again in the morning!"
        h.pal!=null && !together -> "You’re with ${h.pal?.name}. Say goodbye before making a new plan."
        else -> "We missed each other. Try calling again."
    }
    override val hint get()=when(state) {
        CallState.CONTACTS -> "Tap a friend to call. Swipe to see more neighbors."
        CallState.INCOMING -> "${person?.name} is calling. Pick up to hear the plan."
        CallState.DIALING -> "Calling ${person?.name}…"
        CallState.TALKING -> "Choose an adventure together."
        CallState.PLAN -> "Make a plan with ${person?.name} or suggest something else."
        CallState.TOGETHER -> "Keep your plan, change it or say goodbye."
        CallState.UNAVAILABLE -> if(person?.isFriend==false) "Three hearts unlock calls." else "No answer."
    }

    init {
        when {
            focus!=null -> dial(focus)
            h.pal!=null -> { person=h.pal;state=CallState.TOGETHER }
            request!=null -> { person=request.from;state=CallState.INCOMING }
        }
    }
    private fun dial(n:Neighbor) {
        person=n
        incoming=false
        selected=null
        dialTime=0f
        state=when {
            together -> CallState.TOGETHER
            !n.isFriend -> CallState.UNAVAILABLE
            else -> CallState.DIALING
        }
    }
    private fun contacts() {
        person=null;state=CallState.CONTACTS;incoming=false;selected=null
    }
    override fun tick(dt:Float) {
        super.tick(dt)
        if(state==CallState.INCOMING && h.invite!=request) contacts()
        if(state!=CallState.DIALING) return
        val before=dialTime
        dialTime+=dt
        if(before<0.4f && dialTime>=0.4f) click()
        if(dialTime>=0.9f) {
            state=if(person?.let(h::eligible)==true && h.pal==null) CallState.TALKING else CallState.UNAVAILABLE
            bay.cue?.invoke(if(state==CallState.TALKING) Cue.PICKUP else Cue.BUMP)
        }
    }
    private fun startPlan() {
        val n=person ?: return
        val plan=selected ?: return
        val ok=when {
            incoming -> request!=null && request.from===n && request.plan==plan && h.accept(request)
            together && h.plan==plan && !h.complete -> true
            else -> h.start(n,plan)
        }
        if(!ok) { state=CallState.UNAVAILABLE;return }
        leave { bay.continueOuting() }
    }
    private fun pageBy(step:Int) {
        page=(page+step).coerceIn(0,contacts.lastIndex/4)
        click()
    }
    override fun release(start:Spot,end:Spot) {
        val dx=end.x-start.x
        if(state==CallState.CONTACTS && abs(dx)>60 && abs(dx)>abs(start.y-end.y)) {
            pageBy(if(dx<0) 1 else -1)
            return
        }
        if(start.distance(end)>40) return
        if(end.y< -169 && end.x< -83 && state!=CallState.CONTACTS) { contacts();return }
        val yes=end.distance(right)<63
        val no=end.distance(left)<63
        val n=person
        click()
        when(state) {
            CallState.CONTACTS -> {
                if(end.y>188) { pageBy(if(end.x<0) -1 else 1);return }
                val i=(0..3).firstOrNull { abs(row(it).y-end.y)<41 } ?: return
                contacts.getOrNull(page*4+i)?.let(::dial)
            }
            CallState.INCOMING -> if(request!=null && request==h.invite) {
                if(yes) {
                    incoming=true
                    selected=request.plan
                    state=if(request.from.awake) CallState.PLAN else CallState.UNAVAILABLE
                } else if(no) {
                    h.skip()
                    bay.life.notice("Maybe another day.")
                    contacts()
                }
            }
            CallState.DIALING -> if(end.distance(middle)<56) contacts()
            CallState.TALKING -> {
                if(end.distance(middle)<51) { contacts();return }
                val choice=Hangout.entries.firstOrNull {
                    val p=option(it.ordinal)
                    abs(end.x-p.x)<72 && abs(end.y-p.y)<48
                } ?: return
                incoming=false;selected=choice
                state=CallState.PLAN
            }
            CallState.PLAN -> if(yes) startPlan() else if(no) {
                incoming=false
                state=CallState.TALKING
            }
            CallState.UNAVAILABLE -> if(yes && n!=null && n.awake && !n.isFriend) {
                leave { bay.findNeighbor(n.person) }
            } else if(yes || no) contacts()
            CallState.TOGETHER -> when {
                !together -> contacts()
                end.y in 41f..113f -> state=CallState.TALKING
                yes -> leave {
                    if(h.complete && n!=null) bay.findNeighbor(n.person) else bay.continueOuting()
                }
                no -> leave { h.goodbye() }
            }
        }
    }

    override fun draw(a:PierArt,t:Float)=with(a) {
        val ringing=state==CallState.INCOMING || state==CallState.DIALING
        at(0,0,0.78f+opening*0.22f,angle=if(ringing) sin(t*23)*1.5f else 0f) {
            box(-187,-249,374,525,49,INK,87)
            box(-178,-271,356,547,44,0x0b5059)
            box(-178,-275,356,541,44,0x26a698)
            box(-168,-265,336,522,39,0x152d3d)
            box(-156,-248,312,485,31,0xebf9ef)
            box(-151,-245,302,80,28,0xc7eadd)
            box(-49,-253,98,18,9,0x152d3d)
            line(-33,245,33,245,5,WHITE)
            for(i in 0..2) box(103+i*9,-224-i*4,6,10+i*4,2,0x1a5b56)
            text(if(state==CallState.CONTACTS) "Bay friends" else person?.name.orEmpty(),0,-188,27,INK)
            if(state!=CallState.CONTACTS) pageArrow(-121,-201,-1)
            if(state==CallState.CONTACTS) directory(a,t) else call(a,t,ringing)
            thumb(-173,131,-1);thumb(173,131,1)
        }
    }
    private fun directory(a:PierArt,t:Float)=with(a) {
        for(i in 0..3) {
            val n=contacts.getOrNull(page*4+i) ?: break
            at(0,row(i).y) {
                box(-145,-37,290,75,20,if(n.isFriend) 0xffe49a else WHITE)
                dot(-108,0,31,0xc9e3f3)
                at(-108,27,0.44f) { person(n.person,t,posed=true) }
                text(n.name,-3,-4,24,INK)
                for(j in 0..4) at(-46+j*21,17,0.46f) { heart(if(j<n.hearts) RED else 0xcdcfc7) }
                if(!n.awake) text("Zzz",108,6,18,INK)
                else if(n.isFriend) {
                    dot(108,0,27,0x188463)
                    at(108,0,0.74f) { handset(WHITE) }
                } else text("Meet",106,7,19,TEAL)
            }
        }
        if(page>0) pageArrow(-104,204,-1)
        if(page<contacts.lastIndex/4) pageArrow(104,204,1)
        text("${page+1} / ${contacts.lastIndex/4+1}",0,211,20,INK)
    }
    private fun call(a:PierArt,t:Float,ringing:Boolean) {
        val n=person ?: return
        with(a) {
            val small=state==CallState.TALKING
            val y=if(small) -108 else -97
            if(ringing) for(i in 0..1) ring(0,y,66+(t*36+i*18)%36,4,TEAL,110)
            dot(0,y,if(small) 46 else 58,0xffd781)
            at(0,y+if(small) 39 else 49,if(small) 0.64f else 0.82f) {
                person(n.person,t,posed=true,talking=!ringing)
            }
            fun button(p:Spot,label:String,ok:Boolean) {
                pill(label,p.x,p.y,128,64,if(ok) 0x147456 else 0xb84a40,WHITE,21)
            }
            fun hangUp() {
                dot(0,183,33,0xc44441)
                at(0,183,angle=130f) { handset(WHITE) }
            }
            when(state) {
                CallState.INCOMING -> {
                    text("Incoming call",0,50,28,INK)
                    button(left,"Decline",false);button(right,"Answer",true)
                }
                CallState.DIALING -> {
                    text("Calling"+".".repeat(1+(dialTime*5).toInt()%3),0,45,26,INK)
                    hangUp()
                }
                CallState.UNAVAILABLE -> {
                    paragraph(cantCall,0,-15,122,260f,22)
                    button(left,"Back",false)
                    button(right,if(!n.isFriend && n.awake) "Meet up" else "Contacts",true)
                }
                CallState.TALKING -> {
                    for(plan in Hangout.entries) {
                        val p=option(plan.ordinal)
                        at(p.x,p.y) {
                            box(-70,-47,140,94,16,WHITE)
                            at(0,-12,0.52f) { sticker(plan,n,n.hasSticker(plan)) }
                            text(plan.label,0,32,fitText(plan.label,19,132f),INK)
                        }
                    }
                    hangUp()
                }
                CallState.PLAN -> {
                    paragraph(suggestion,0,-26,61,272f,22)
                    at(0,99,0.59f) { sticker(selected!!,n,true) }
                    button(left,"Other idea",false)
                    button(right,"Let’s go!",true)
                }
                CallState.TOGETHER -> {
                    val title=if(h.complete) "Great day together!" else h.stepLabel
                    text(title,0,-4,fitText(title,22,270f),INK)
                    text("${n.stickers.countOneBits()} / 4 stickers",0,25,18,TEAL)
                    pill("Change plans",0,80,249,58,INK)
                    button(left,"Goodbye",false)
                    button(right,if(h.complete) "Talk" else "Continue",true)
                }
                else -> Unit
            }
        }
    }
}

internal fun BayGame.continueOuting() {
    wild.leave()
    when {
        friends.canPlay -> begin(CounterPlay(life,null))
        friends.canFish -> startRound(Place.LAKE)
        else -> friends.guide()
    }
}
