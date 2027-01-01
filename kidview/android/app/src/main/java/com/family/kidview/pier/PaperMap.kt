package com.family.kidview.pier

import kotlin.math.*

internal enum class Sheet(val title:String) { TRAILS("Trails"), WEST("West Bay"), EAST("East Bay") }

/** The same folded map for a trail crossing, a door or a town route. */
internal class PaperMap(b:BayGame):PocketPlay(b,664f,472f) {
    var sheet=when {
        bay.wild.zone!=null -> Sheet.TRAILS
        bay.district.east -> Sheet.EAST
        else -> Sheet.WEST
    }
        private set
    private var fold=0f
    private val pin=Spot(-268f,-191f)
    private val w=bay.wild
    private val rooms=Room.entries.take(5)
    private val trails=mapOf(
        Zone.ALPINE to Spot(-210f,-86f), Zone.GROTTO to Spot(-2f,-99f),
        Zone.TOWN to Spot(208f,-83f), Zone.MEADOW to Spot(-220f,35f),
        Zone.PINES to Spot(-18f,17f), Zone.CANAL to Spot(215f,38f),
        Zone.BAY to Spot(-112f,148f), Zone.REEF to Spot(104f,152f)
    )
    val zones get()=if(w.owns and 4==0) trails else trails+(Zone.FLAT to Spot(180f,146f))
    private val places get()=Place.entries.filter { it.east==(sheet==Sheet.EAST) }
    fun tab(s:Sheet)=Spot(-126f+171*s.ordinal,-192f)
    fun room(i:Int)=Spot(-242f+121*i,166f)
    fun point(p:Place)=Spot(if(p.east) (p.col-3.5f)*280 else (p.col-1)*202f,-96f+p.row*100)
    private fun zonePoint(z:Zone)=if(z==Zone.REEF && w.owns and 4!=0) Spot(5f,152f)
        else if(z==Zone.BAY && w.owns and 4!=0) Spot(-204f,148f) else zones.getValue(z)
    private val holding get()=down?.distance(pin)?.let { it<48 }==true
    override val hint get()=when {
        holding -> "Drop the red pin where you want to go."
        sheet==Sheet.TRAILS -> "Pin a trail or unfold West Bay and East Bay for town."
        else -> "Tap a landmark or drag the red pin there. Swipe to unfold more."
    }
    private fun unfold(next:Sheet) {
        if(sheet==next) return
        sheet=next;fold=0f;click()
    }
    override fun tick(dt:Float) { super.tick(dt);fold=min(1f,fold+dt*4.6f) }
    override fun release(start:Spot,end:Spot) {
        val drop=start.distance(pin)<48
        if(!drop && abs(end.x-start.x)>94 && abs(end.y-start.y)<100) {
            val step=if(end.x<start.x) 1 else -1
            unfold(Sheet.entries[(sheet.ordinal+step+3)%3])
            return
        }
        if(!drop && start.distance(end)>40) return
        if(end.y< -152) {
            Sheet.entries.firstOrNull { abs(tab(it).x-end.x)<82 }?.let { unfold(it) }
            return
        }
        if(sheet==Sheet.TRAILS) {
            val z=zones.keys.minBy { end.distance(zonePoint(it)) }
            if(end.distance(zonePoint(z))>88) return
            leave { if(w.zone!=z) w.enter(z) }
        } else {
            if(end.y>=119) {
                val i=rooms.indices.minBy { room(it).distance(end) }
                if(room(i).distance(end)<70) leave {
                    w.leave()
                    bay.goInside(rooms[i])
                }
                return
            }
            val place=places.minBy { point(it).distance(end) }
            val p=point(place)
            if(abs(p.x-end.x)>101 || abs(p.y-end.y)>53) return
            leave {
                w.leave()
                when {
                    place.east -> bay.goInside(Room.main(place))
                    else -> {
                        if(bay.life.room!=null) bay.leaveRoom()
                        if(bay.near==place) bay.arrived?.invoke(place) else bay.travel(place)
                    }
                }
            }
        }
    }

    override fun draw(a:PierArt,t:Float)=with(a) {
        at(0,0,0.9f+opening*0.1f,angle=-8f*(1-opening)) {
            c.scale(0.38f+fold*0.62f,1f)
            box(-322,-220,644,457,16,INK,85)
            box(-326,-229,652,456,16,0xb57744)
            box(-326,-234,652,454,16,0xffeac0)
            box(-316,-153,632,364,9,0x66bac0)
            for(i in 0..64) {
                val x=i*171%596-305;val y=i*73%347-147
                line(x,y,x+17,y,3,CREAM,100)
            }
            if(sheet==Sheet.TRAILS) trailSheet(this,t) else baySheet(this,t)
            for(x in listOf(-104,105)) {
                box(x-6,-152,8,360,2,INK,25);line(x+3,-150,x+3,206,4,WHITE,86)
            }
            for(s in Sheet.entries) {
                val p=tab(s)
                pill(s.title,p.x,p.y,161,58,if(sheet==s) 0x215e57 else 0xe2c38d,if(sheet==s) CREAM else INK,25)
            }
            if(!holding) at(pin.x,pin.y) { mapPin() }
            else finger?.let { at(it.x,it.y-26,1.12f) { mapPin() } }
            thumb(-324,91,-1);thumb(324,91,1)
        }
    }
    private fun PierArt.mapPin() {
        oval(0,30,19,5,INK,71)
        poly(0xb53323,-20,1,0,32,20,1);dot(0,-7,23,RED);dot(0,-8,11,CREAM)
    }

    private fun trailSheet(a:PierArt,t:Float)=with(a) {
        for(offset in listOf(11,0)) {
            val color=if(offset>0) 0xffd994 else 0xaecb7c
            oval(-147,-53,160+offset,84+offset,color)
            oval(61,-58,228+offset,85+offset,color)
            oval(-138,25,155+offset,53+offset,color)
            oval(210,12,71+offset,48+offset,color)
            val isle=zonePoint(Zone.BAY)
            oval(isle.x,isle.y-10,78+offset,40+offset,color)
        }
        for(z in zones.keys) for(o in z.objects) {
            val next=o.destination ?: continue
            if(next.ordinal<z.ordinal || next !in zones) continue
            val p=zonePoint(z);val q=zonePoint(next)
            for(i in 1..(p.distance(q)/15).toInt()) {
                val pt=p.toward(q,i*15f)
                dot(pt.x,pt.y-12,3,0x6e5939,169)
            }
        }
        for(z in zones.keys) {
            val p=zonePoint(z)
            at(p.x,p.y-13,0.74f) { trailPicture(z) }
            val current=w.zone==z
            pill(if(z==Zone.FLAT) "Loft" else z.title,p.x,p.y+26,if(z==Zone.FLAT) 118 else 178,36,
                if(current) GOLD else 0x215754,if(current) INK else CREAM)
            if(z==w.goal?.z) star(p.x+49,p.y-26+4*sin(t*4),17,GOLD)
        }
    }
    private fun PierArt.trailPicture(z:Zone) {
        when(z) {
            Zone.PINES -> {
                at(-34,10,0.34f) { tree(false) }
                at(33,10,0.41f) { tree(false) }
                at(-3,10,0.25f) { cabin(0,RED,false,0) }
            }
            Zone.TOWN -> for(i in -1..1) {
                val y=if(i==0) -59 else -37
                box(i*34-16,y,33,12-y,3,if(i==0) 0xd6854e else 0x57767b)
                for(j in 0..1) box(i*34-10+j*13,y+7,8,13,1,CREAM)
            }
            Zone.GROTTO -> { oval(0,-2,46,34,0x624852);oval(0,7,23,23,0x342535) }
            Zone.MEADOW -> {
                for(i in -2..2) line(i*20,15,i*16,-28,14,0xbb803d)
                for(i in -1..1) { dot(i*26,-21,13,0x658c3f);dot(i*26,-14,7,RED) }
            }
            Zone.ALPINE -> for(i in listOf(1,-1)) {
                val x=24*i
                poly(0x758790,x-39,9,x,-59,x+42,9)
                poly(WHITE,x-21,-24,x,-60,x+23,-24,x+5,-34,x-5,-25)
            }
            Zone.CANAL -> { ring(0,-4,25,12,INK);for(i in -1..1) line(i*11,-25,i*11,18,6,INK) }
            Zone.BAY -> {
                line(0,-58,0,-4,4,INK);poly(CREAM,-5,-54,-33,-9,-5,-9)
                poly(RED,5,-48,31,-9,5,-9);poly(0x82462d,-45,-4,46,-4,27,13,-29,13)
            }
            Zone.REEF -> for(i in -2..2) {
                line(i*9,10,i*19,-24-abs(i)*7,9,0xec663d)
                dot(i*19,-26-abs(i)*7,7,0xffbd77)
            }
            else -> at(0,20,0.35f) { cabin(1,RED,false,0) }
        }
    }
    private fun baySheet(a:PierArt,t:Float)=with(a) {
        for(p in places) {
            val pos=point(p)
            at(pos.x,pos.y) {
                val hue=when(p.row) { 0 -> 0xcfe7d7;1 -> 0xb5d089;else -> 0xf5d28a }
                oval(0,-3,if(p.east) 128 else 96,51,hue)
                oval(0,6,71,11,INK,41)
                if(p==Place.HOME) at(0,8,0.165f) { cabin(bay.level,roofColors[bay.paint],false,0) }
                else at(0,9,0.15f) { shop(p) }
                if(bay.foundLantern(p)) at(-60,-18,0.45f) { lantern(t) }
                if(bay.badges and p.badge!=0) star(64,-21,12,GOLD)
                val here=w.zone==null && p==bay.district
                pill(p.title,0,27,176,35,if(here) GOLD else 0x265554,if(here) INK else CREAM,21)
            }
        }
        box(-316,117,632,95,8,0xf7d597)
        for((i,r) in rooms.withIndex()) at(room(i).x,room(i).y) {
            if(bay.life.goal.room==r) dot(0,-15,32,GOLD)
            at(0,-15,0.73f) {
                when(r) {
                    Room.CABIN -> at(0,31,0.26f) { cabin(bay.level,roofColors[bay.paint],false,0) }
                    Room.MARKET -> snack(Food.APPLE)
                    Room.CAFE -> snack(Food.TART)
                    Room.CAMP -> { poly(0xb26127,-38,28,0,-32,38,28);poly(INK,-14,28,0,-10,14,28) }
                    else -> at(0,0,0.4f,-22f) { vessel(Boat.SKIFF,t) }
                }
            }
            text(listOf("Home","Market","Café","Camp","Boats")[i],0,35,22,INK)
        }
    }
}
