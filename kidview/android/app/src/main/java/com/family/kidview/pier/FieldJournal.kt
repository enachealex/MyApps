package com.family.kidview.pier

import androidx.core.graphics.withClip
import kotlin.math.*

/** A spread always has a stable index so the bookmark also works on a later day. */
internal class FieldJournal(b:BayGame):PocketPlay(b,662f,440f) {
    private val l=b.life
    private val w=b.wild
    private val town=b.town
    private val entries=8
    var page=b.bookmark.takeIf { it in 0 until entries } ?: if(w.zone==null) 1 else 0
        private set
    private var previous=page
    private var turn=1f
    val action=Spot(155f,115f)
    private val drag get()=((finger?.x ?: 0f)-(down?.x ?: 0f))
    private val next get()=when {
        drag< -10 && page+1<entries -> page+1
        drag>10 && page>0 -> page-1
        else -> page
    }
    override val hint get()=if(page==7) "Tap a region to unfold its map.   8 / 8"
        else if(page==3) "Tap a picnic pal to visit, or swipe to turn the page.   ${page+1} / $entries"
        else "Swipe the paper or tap a corner to turn the page.   ${page+1} / $entries"
    override fun tick(dt:Float) {
        super.tick(dt)
        turn=min(1f,turn+dt*3.8f)
    }
    override fun press(p:Spot):Boolean {
        if(!super.press(p)) return false
        turn=1f
        return true
    }
    override fun release(start:Spot,end:Spot) {
        val dx=end.x-start.x
        val step=when {
            abs(dx)>65 && abs(dx)>abs(end.y-start.y) -> if(dx<0) 1 else -1
            start.distance(end)>33 -> return
            abs(end.x)>238 && end.y>128 -> if(end.x<0) -1 else 1
            else -> 0
        }
        if(step!=0) {
            if(page+step !in 0 until entries) return
            previous=page; page+=step
            turn=(abs(dx)/600).coerceAtMost(0.85f)
            bay.bookmark=page
            bay.cue?.invoke(Cue.PICKUP)
        } else if(page==3) {
            val i=((end.y+127)/69).toInt()
            if(end.y in -127f..149f && i in Friend.entries.indices) leave {
                val friend=Friend.entries[i]
                w.leave()
                if(l.room!=null) bay.leaveRoom()
                bay.visit(friend.meeting)
            }
        } else if(page==7) {
            val district=RangeLand.entries.firstOrNull {
                val x=if(it.ordinal%2==0) -155 else 155
                abs(end.x-x)<135 && abs(end.y-(-85+it.ordinal/2*65))<31
            } ?: return
            leave {
                bay.unpack(PocketItem.MAP)
                (bay.play as? PaperMap)?.let { map ->
                    map.showRegion(district)
                }
            }
        } else if(abs(end.x-action.x)<128 && abs(end.y-action.y)<37) {
            when(page) {
                0 -> leave {
                    val goal=w.goal
                    if(goal==null) bay.unpack(PocketItem.MAP)
                    else {
                        if(w.zone==null) w.enter(goal.z)
                        w.follow()
                    }
                }
                1 -> leave { w.leave();bay.followStory() }
                2 -> {
                    val plan=town.chats.active.firstOrNull()
                    val job=town.tracked
                    leave {
                        w.leave()
                        when {
                            job!=null -> town.guide(job)
                            plan!=null -> town.chats.guide(plan)
                            else -> bay.findNeighbor(town[Place.HOME].person)
                        }
                    }
                }
                6 -> leave { bay.unpack(PocketItem.PHONE) }
            }
        }
    }

    override fun draw(a:PierArt,t:Float)=with(a) {
        at(0,0,0.89f+0.11f*opening,angle=-7*(1-opening)) {
            c.scale(0.5f+opening*0.5f,1f)
            box(-326,-205,652,430,23,INK,94)
            box(-326,-215,652,431,22,0x145950)
            box(-321,-211,642,418,21,0x24827a)
            for(x in listOf(-309,0)) {
                box(x,-194,309,394,11,0xb68657)
                box(x,-198,309,392,13,0xecd5a4)
                box(x,-201,309,388,14,0xfff6d8)
            }
            val from=if(turn<1) previous else page
            val to=if(turn<1) page else next
            val amount=if(turn<1) turn else (abs(drag)/600).coerceIn(0f,0.92f)
            spread(a,from,t)
            if(from!=to) {
                val edge=(if(to>from) 1 else -1)*(308f-616*amount)
                c.withClip(if(to>from) edge else -309f,-201f,if(to>from) 309f else edge,186f) {
                    box(-310,-202,620,390,0,0xfff6d8)
                    spread(a,to,t)
                }
                val dir=if(to>from) -1 else 1
                val curl=sin(PI.toFloat()*amount)*65*dir
                box(edge-10,-196,21,380,7,INK,32)
                poly(0xedd9ab,edge,-200,edge+curl,-185,edge+curl,178,edge,186)
                line(edge,-197,edge,185,4,0xfffdee)
            }
            box(-10,-202,20,390,3,0x92613c,39)
            line(0,-196,0,186,3,0x92613c,80)
            for(i in -4..4) {
                dot(-12,i*39,5,0x86573f);dot(12,i*39,5,0x86573f)
                line(-12,i*39,12,i*39,5,0xc5934a)
            }
            poly(0xd8543b,-262,-209,-227,-209,-227,-165,-245,-176,-262,-165)
            if(page>0) pageArrow(-275,156,-1)
            if(page+1<entries) pageArrow(275,156,1)
            thumb(-320,84,-1);thumb(320,84,1)
        }
    }
    private fun spread(a:PierArt,i:Int,t:Float)=with(a) {
        for(x in listOf(-156,156)) {
            for(row in -4..4) line(x-128,row*31,x+128,row*31,2,0xc7cbab,103)
            text((2*i+if(x<0) 1 else 2).toString(),x,174,18,0x986440)
        }
        fun heading(s:String,x:Int=155) { text(s,x,-144,fitText(s,28,265f),0x135d57) }
        fun go(s:String) { pill(s,action.x,action.y,227,53,0x196c60) }
        fun lineAt(s:String,x:Int,y:Int) { text(s,x,y,fitText(s,22,256f),INK) }
        fun count(value:Int,label:String,y:Int) {
            lineAt(if(value==1) "1 $label" else "$value ${label}s",-155,y)
        }
        fun note(s:String,x:Int,top:Int,bottom:Int) { paragraph(s,x,top,bottom,254f,23) }
        when(i) {
            0 -> {
                heading("Trail notes",-155);heading(w.arc)
                at(-155,-47,1.26f,angle=-10f) { pocketIcon(PocketItem.MAP) }
                lineAt(l.clock,-155,42)
                lineAt(w.season.title+"   •   "+w.coat.title,-155,77)
                lineAt("Food ${w.hunger.toInt()}%    Hearts ${w.health}/3",-155,114)
                lineAt("${w.story} / 12 clues",155,-96)
                note(w.clue,155,-70,29)
                lineAt(w.goal?.z?.title ?: "Story complete!",155,62)
                go(if(w.goal==null) "Explore" else if(w.shift==null) "Follow clue" else "Back to work")
            }
            1 -> {
                val story=l.chapter
                heading("Night Market",-155);heading(story.title)
                at(-155,-27,0.58f) { resident(story.friend,t) }
                note(story.line,-155,-13,144)
                lineAt(if(story==Chapter.DONE) "Complete" else "Chapter ${story.ordinal+1} of 8",155,-95)
                note(story.guide,155,-70,72)
                go(if(l.room==Room.SEA) "Pilot" else if(l.room==l.goal.room) l.goal.label else l.goal.room.title)
            }
            2 -> {
                val n=town.tracked
                val plan=town.chats.active.firstOrNull()
                val who=n ?: plan?.owner ?: town[Place.HOME]
                heading("Town projects",-155);heading(who.name)
                at(-155,-7,0.95f) { person(who.person,t,posed=true) }
                count(town.active.size,"open favor",45)
                count(town.chats.active.size,"plan",79)
                lineAt("${town.stamps.countOneBits()} / 6 event stamps",-155,113)
                note(when {
                    n!=null -> "${n.title}. ${town.clue(n)}"
                    plan!=null -> "${plan.title}. ${plan.clue}"
                    else -> "Visit Maya at Cedar Cabin. Suggest a project or ask if you can help."
                },155,-110,71)
                go(if(n!=null || plan!=null) "Next step" else "Find Maya")
            }
            3 -> {
                heading("Picnic pals",-155);heading("Favorite food")
                for((j,f) in Friend.entries.withIndex()) {
                    val y=-94+69*j
                    at(-251,y+27,0.38f) { resident(f,t) }
                    lineAt(f.title,-125,y-2)
                    text(f.walk.title,-125,y+19,17,0x386858)
                    at(75,y,0.78f) { snack(f.favorite) }
                    if(l.met(f)) star(235,y,16,GOLD)
                    text(f.favorite.title,169,y+7,21,INK)
                }
            }
            4 -> {
                heading("Field finds",-155);heading("Medals")
                val finds=w.discoveries
                lineAt("${finds.size} / 13",-155,-99)
                note(finds.joinToString { it.label }.ifEmpty { "Look for fossils and mushrooms. Sneak up on birds to photograph them." },-155,-80,144)
                for(j in 0..6) {
                    val y=-104+j*39
                    val medal=w.medals.getOrNull(j)
                    star(54,y,15,if(medal==null) 0xdac89d else 0xf8b628)
                    text(medal ?: "?",168,y+7,21,INK)
                }
            }
            5 -> {
                heading("My adventures",-155);heading("My fish")
                val records=listOf("${w.trades.countOneBits()} / 8 careers","${w.wins.countOneBits()} / 7 courses",
                    "${bay.lanterns.countOneBits()} / 15 lanterns","Fuel  ${w.fuel.toInt()}%",
                    if(w.license) "Licensed driver" else "Try the road test")
                for((j,s) in records.withIndex()) lineAt(s,-155,-77+44*j)
                for((j,s) in fishNames.withIndex()) {
                    val caught=bay.fish and (1 shl j)!=0
                    val y=-94+j*43
                    val color=if(caught) TEAL else 0xdccfae
                    oval(64,y,18,11,color)
                    poly(color,49,y,37,y-11,37,y+11)
                    dot(73,y-2,2,INK)
                    text(if(caught) s else "?",180,y+7,21,INK)
                }
            }
            6 -> {
                heading("My friends",-155);heading("Hangouts")
                val pals=town.neighbors.values.filter { it.isFriend }.sortedByDescending { it.outingDay }
                val n=bay.friends.pal ?: pals.firstOrNull()
                if(n!=null) {
                    at(-155,-10) { person(n.person,t,posed=true) }
                    lineAt(n.name,-155,27)
                    count(n.outingCount,"outing",70)
                    lineAt("${pals.size} / 15 friends",-155,112)
                    for((j,plan) in Hangout.entries.withIndex())
                        at(93+(j%2)*122,-68+(j/2)*94,0.71f) { sticker(plan,n,n.hasSticker(plan)) }
                } else {
                    at(-155,-41,2.3f) { heart(RED) }
                    note("Make a plan with a neighbor to earn three hearts.",-155,24,144)
                    note("Call a friend for fishing, camping, a drive or a game at home.",155,-90,66)
                }
                go("Open phone")
            }
            7 -> {
                val survey=w.wilds
                heading("Wilds passport",-155);heading("${survey.count} / 64 stamps")
                for(r in RangeLand.entries) {
                    val x=if(r.ordinal%2==0) -155 else 155
                    val y=-85+r.ordinal/2*65
                    text(r.title,x,y-7,22,r.ink)
                    for((index,s) in survey.sitesIn(r).withIndex()) {
                        val sx=x-98+index*28
                        if(survey.done(s)) star(sx,y+15,12,0xe99413)
                        else {
                            ring(sx,y+15,9,2,r.ink)
                            if(survey.known(s)) dot(sx,y+15,5,r.ink)
                        }
                    }
                }
            }
        }
    }
}

internal fun PierArt.paragraph(s:String,x:Int,top:Int,bottom:Int,span:Float,size:Int) {
    var font=size
    val lines=mutableListOf<String>()
    val words=s.split(" ")
    while(true) {
        lines.clear()
        var row=""
        for(word in words) {
            val next=if(row.isEmpty()) word else "$row $word"
            if(row.isNotEmpty() && fitText(next,font,span)<font) { lines.add(row);row=word }
            else row=next
        }
        if(row.isNotEmpty()) lines.add(row)
        if(lines.size*(font+4)<=bottom-top || font<=14) break
        font--
    }
    val first=top+(bottom-top-lines.size*(font+4))/2+font
    for((i,line) in lines.withIndex()) text(line,x,first+i*(font+4),fitText(line,font,span),INK)
}
