package com.family.kidview.pier

import kotlin.math.*

internal fun BayGame.openPack(tools:Boolean=false,recipient:Speech?=speaker) {
    if(atPier || wild.course!=null || wild.challenge) return
    begin(Backpack(this,recipient?.takeIf { it.neighbor!=null || it.walker!=null || it.request==Station.BO || it.request==Station.PACK },tools))
}

/** Ordinary pocket contents are never removed on pointer-down. The drop is
 * resolved against a live character, and only then changes the saved bag. */
internal class Backpack(
    private val bay:BayGame,val recipient:Speech?,toolsFirst:Boolean,
    private val below:Boolean=recipient!=null && recipient.center.y<bay.here.y-42
):LocalPlay(Spot(bay.here.x,bay.here.y+if(below) 47 else -284),542f,610f) {
    private val l=bay.life
    private val field=bay.field
    private val name=if(bay.moss) "Moss" else "Pip"
    private val y=if(below) 69f else -62f
    private val riding=l.room==Room.SEA || l.room==null && (bay.driving!=null || bay.wild.vehicle!=null)
    fun pouch(item:PocketItem)=Spot(-139f+134*item.ordinal,y+if(below) 175 else -168)
    private val pulling get()=PocketItem.entries.getOrNull(selected-9)
    val hero get()=local(Spot(bay.here.x,bay.here.y-if(bay.moss) 81 else 52))
    val guest=recipient?.let { local(Spot(it.center.x,it.center.y-61)) }
    private val favorite=when(recipient?.request) {
        Station.BO -> l.order
        Station.PACK -> l.lunchFood
        else -> recipient?.neighbor?.favorite ?: recipient?.walker?.favorite
    }
    val pet get()=if(l.pet==null || l.ball!=null) null else {
        val pos=if(bay.wild.zone==null) l.petPos else Spot(bay.here.x-96*bay.wild.face,bay.here.y+16)
        local(Spot(pos.x,pos.y-34))
    }
    val pocket get()=Spot(217f,y+35)
    val compass get()=Spot(217f,y-65)
    fun slot(i:Int)=Spot(-150f+(i%4)*99,y+if(i<4) -45 else 52)
    var tools=toolsFirst
        private set
    private var selected=-1
    private var note=""
    private var finger:Spot?=null
    private var age=0f
    private val ball get()=l.pet!=null && l.ball==null && bay.wild.zone==null
    override val hint get()=note.ifEmpty {
        when {
            pulling!=null -> "Pull the ${pulling!!.title.lowercase()} out to use it."
            bay.friends.invite!=null && !tools && favorite==null -> "${bay.friends.invite!!.from.name} is calling! Pull out the phone."
            riding -> "Pull out the map, journal or phone. Stop to use snacks and tools."
            tools -> "Drag a tool to $name to hold it, or to the compass to find its job."
            favorite!=null -> "Drag ${favorite.title.lowercase()} to ${recipient?.name}."
            Food.entries.none { l.count(it)>0 } -> if(ball) "Pull out the ball for fetch!" else "Drag the map, journal or phone out of your pack."
            else -> "Drag food to $name"+(if(pet!=null) " or ${l.pet?.title}" else "")+"."
        }
    }
    private fun occupied(i:Int)=when {
        tools -> Gear.entries.getOrNull(i)?.let(field::has)==true
        i==7 -> ball
        else -> l.count(Food.entries[i])>0
    }
    override fun tick(dt:Float) { age+=dt }
    override fun press(p:Spot):Boolean {
        if(bay.play!==this) return false
        cancel()
        note=""
        for(item in PocketItem.entries) if(abs(p.x-pouch(item).x)<65 && abs(p.y-pouch(item).y)<58) {
            selected=9+item.ordinal
            finger=p
            return true
        }
        if(riding && abs(p.x)<252 && abs(p.y-y)<150) return true
        if(p.distance(pocket)<53) { selected=8;return true }
        if(abs(p.x)>252 || abs(p.y-y)>145) return false
        val i=(0..7).minBy { p.distance(slot(it)) }
        if(p.distance(slot(i))>59) return true
        if(tools && i>=6) return true
        selected=i
        finger=p
        note=when {
            tools -> {
                val g=Gear.entries[i]
                when {
                    !field.has(g) -> "${g.title} • Drag to the compass to find it."
                    field.equipment==g -> "Drag to $name to pack away, or onto the ground to set down."
                    else -> "${g.title} • ${g.place.title} • ${field.count(g)}/3"
                }
            }
            !occupied(i) -> ""
            i==7 -> "Pull the ball out for fetch."
            else -> "${Food.entries[i].title} • Drag to $name"+(if(guest!=null) ", ${recipient?.name}" else "")+
                (if(pet!=null) " or ${l.pet?.title}" else "")+"."
        }
        return true
    }
    override fun move(p:Spot) { if(finger!=null) finger=p }
    override fun cancel() { selected=-1;finger=null }
    override fun lift(p:Spot) {
        val item=pulling
        val i=selected
        cancel()
        if(i<0 || bay.play!==this) return
        if(item!=null) {
            val src=pouch(item)
            if(p.distance(src)>75 && (abs(p.y-src.y)>59 || abs(p.x)>222)) bay.unpack(item)
            else note="Pull the ${item.title.lowercase()} out of its pocket."
            return
        }
        if(i==8) {
            if(p.distance(pocket)<60) { tools=!tools;age=0f }
            return
        }
        if(slot(i).distance(p)<53) return
        if(tools) {
            val g=Gear.entries[i]
            when {
                p.distance(compass)<66 -> {
                    bay.putAway()
                    bay.wild.leave()
                    if(!field.has(g) && l.room==Room.main(g.place)) field.take(g)
                    else if(!field.has(g) || field.next(g)!=null) field.guide(g)
                    else l.notice("All done for today!")
                }
                !field.has(g) -> return
                p.distance(hero)<91 -> { bay.putAway();field.equip(g) }
                field.equipment==g && abs(p.y-y)>151 && bay.wild.zone==null && l.room==null -> {
                    bay.putAway()
                    field.drop()
                }
            }
            return
        }
        if(!occupied(i)) return
        if(i==7) {
            if(abs(p.y-y)>142 || abs(p.x)>258) {
                bay.putAway()
                bay.wild.act(Motion.THROW)
                l.fetch()
            }
            return
        }
        val food=Food.entries[i]
        val self=hero.distance(p)
        val other=guest?.distance(p) ?: Float.MAX_VALUE
        val animal=pet?.distance(p) ?: Float.MAX_VALUE
        when {
            other<=82 && other<=self && other<=animal -> {
                if(favorite!=food) { note="${recipient?.name} likes ${favorite?.title?.lowercase()}.";return }
                val ok=when(recipient?.request) {
                    Station.BO -> food==l.order && l.serve()
                    Station.PACK -> l.packLunch(food)
                    else -> recipient?.neighbor?.let { bay.town.gift(it) } ?: recipient?.walker?.let { l.share(it) }
                }
                if(ok==true) {
                    bay.wild.act(Motion.REACH)
                    bay.putAway()
                } else note="We already shared a snack today!"
            }
            animal<68 && animal<self -> { bay.putAway();l.eat(food,true) }
            self<86 -> { bay.putAway();l.eat(food) }
        }
    }

    private fun PierArt.contents(i:Int) {
        if(tools) {
            val g=Gear.entries.getOrNull(i) ?: return
            if(field.has(g)) at(0,-2,0.85f) { tool(g) }
            else { at(0,-2,0.74f) { tool(g) }; dot(0,0,41,0x502e29,147);text("?",0,10,32,WHITE) }
            if(g==field.equipment) star(32,-30,14,GOLD)
        } else if(i==7) {
            if(ball) ball()
        } else {
            val food=Food.entries[i]
            if(l.count(food)>0) {
                at(-3,-4,1.04f) { snack(food) }
                dot(29,26,18,INK)
                text(l.count(food).toString(),29,33,19,WHITE)
            }
        }
    }
    override fun draw(a:PierArt,t:Float):Unit=with(a) {
        fun marker(p:Spot,hot:Boolean) {
            val r=if(hot) 55f else 49f
            ring(p.x,p.y,r+sin(t*5)*3,7,INK,111)
            ring(p.x,p.y,r+sin(t*5)*3,4,if(hot) GOLD else CREAM,229)
        }
        if(selected in 0..7 || guest!=null) {
            marker(hero,(finger?.distance(hero) ?: 100f)<68)
            if(!tools) {
                guest?.let { marker(it,true) }
                pet?.let { marker(it,false) }
            }
        }
        val open=(age*5).coerceIn(0f,1f)
        at(0,y,0.83f+0.17f*open) {
            oval(-7,117,218,28,INK,65)
            // Canvas straps, brass snaps, stitched leather pocket and a folding top flap.
            val row=if(below) 175 else -168
            box(-218,row-66,423,133,33,0x863e2f)
            box(-215,row-65,417,125,31,0xe97636)
            for(item in PocketItem.entries) {
                val x=pouch(item).x
                val call=item==PocketItem.PHONE && bay.friends.invite!=null
                box(x-62,row-55,125,114,19,0x683726)
                box(x-58,row-51,117,105,17,0xffd695)
                if(item!=pulling) at(x,row-12,0.87f,if(call) 11*sin(t*24) else -6f) { pocketIcon(item,call) }
                pill(item.title,x,row+32,117,34,if(call) 0xb64232 else 0x1e5f58,size=22)
            }
            for(side in -1..1 step 2) {
                box(side*182-40,-87,80,191,36,0x873e2b)
                box(side*182-40,-83,80,162,36,0xba512a)
            }
            box(-219,-116,424,254,44,0x803e2e)
            box(-219,-124,424,248,44,0xe97636)
            box(-207,-110,400,222,33,0xffb253)
            box(-200,-102,386,207,32,0x643930)
            for(i in 0..7) {
                val p=slot(i)
                at(p.x,p.y-y) {
                    box(-44,-43,88,85,23,0x432d2b)
                    if(!tools && i==favorite?.ordinal) ring(0,0,44,4,GOLD)
                    if(i!=selected || finger==null) contents(i)
                }
            }
            for(x in -181..176 step 17) line(x,115,x+8,115,3,0xffd584)
            box(-201,-123,388,19+202*(1-open),14,0xf28937)
            for(x in listOf(-125,110)) {
                box(x-17,-131,34,36,9,0x904934)
                dot(x,-113,9,GOLD)
            }
            at(216,35) {
                box(-40,-44,80,97,21,0x804632)
                box(-40,-49,80,93,21,0x17847d)
                if(tools) snack(Food.APPLE) else at(0,0,0.86f) { tool(Gear.WRENCH) }
            }
            if(tools) at(216,-65) {
                dot(0,0,40,INK)
                dot(0,0,34,CREAM)
                poly(RED,18,-28,11,8,-11,-8)
                poly(TEAL,-18,28,11,8,-11,-8)
            }
        }
        finger?.let { p ->
            pulling?.let { item ->
                at(p.x,p.y-18,1.3f,8f) { pocketIcon(item) }
            }
            if(selected in 0..7 && (tools || occupied(selected))) {
                val dest=when {
                    tools && !occupied(selected) -> compass
                    !tools && selected==favorite?.ordinal -> guest
                    else -> hero
                }
                if(dest!=null && p.distance(dest)>100) trailArrow(p,p.toward(dest,p.distance(dest)-51))
                at(p.x,p.y-14,1.24f) { contents(selected) }
            }
        }
    }
}
