package com.family.kidview.pier

import kotlin.math.abs

/** The town streets retain their original coordinates. All other outdoor areas
 * are offsets from town, so crossing a boundary never changes the world point. */
internal class Land(val zone:Zone?,val x:Int,val y:Int,val width:Int=1800,val height:Int=1200) {
    fun global(p:Spot)=Spot(p.x+x,p.y+y)
    fun local(p:Spot)=Spot(p.x-x,p.y-y)
    fun contains(p:Spot)=p.x>=x && p.y>=y && p.x<x+width && p.y<y+height
}

internal class Waypost(val post:Spot,val title:String,val dx:Int,val dy:Int) {
    fun hit(p:Spot)=abs(p.x-post.x)<=95 && p.y-post.y in -109f..22f
}

internal val townExit=Waypost(Spot(540f,739f),"Town",0,1)
internal val pierFerry=Waypost(Spot(1030f,650f),"Pebble Pier",1,0)
internal val quayFerry=Waypost(Spot(164f,500f),"Quay",-1,0)

internal data class Parked(val zone:Zone,val point:Spot)

/** One sign on each side of the same junction. The unit normal points out. */
internal class RoadEnd(
    val land:Land,val next:Land,val edge:Spot,val dx:Int,val dy:Int,
    val sign:Thing?,val title:String
) {
    val board=sign?.pos ?: Spot(edge.x+122,160f)
    fun inside(distance:Float)=Spot(edge.x-distance*dx,edge.y-distance*dy)
    fun ahead(p:Spot)=(p.x-edge.x)*dx+(p.y-edge.y)*dy
    fun along(p:Spot)=abs((p.x-edge.x)*dy-(p.y-edge.y)*dx)
    fun touches(p:Spot)=abs(p.x-board.x)<=102 && p.y-board.y in -109f..22f
    fun across(p:Spot)=next.local(land.global(p))
}

internal data class Crossing(val to:Land,val edge:Spot,val start:Spot,val target:Spot)

internal object WorldRoads {
    val streets=Land(null,0,0,BayMap.WIDTH,BayMap.HEIGHT)
    val hollow=Land(Zone.PINES,0,-1200)
    val mill=Land(Zone.TOWN,1800,-1200)
    val fields=Land(Zone.MEADOW,3600,-1200)
    val peaks=Land(Zone.ALPINE,0,-2400)
    val island=Land(Zone.BAY,-1800,-1200)
    val wilds=Land(Zone.WILDS,5400,-Wilds.HEIGHT,Wilds.WIDTH,Wilds.HEIGHT)
    val lands=listOf(streets,hollow,mill,fields,peaks,island,wilds)
    private val byZone=lands.associateBy { it.zone }
    fun land(z:Zone?)=byZone[z]
    val ends=buildList<RoadEnd> {
        fun connect(a:Land,b:Land,x:Int,y:Int,first:Thing,second:Thing) {
            val dx=if(a.x+a.width==b.x) 1 else 0
            val dy=if(a.y+a.height==b.y) 1 else 0
            val edge=Spot(x.toFloat(),y.toFloat())
            check(dx+dy==1)
            add(RoadEnd(a,b,a.local(edge),dx,dy,first,first.label))
            add(RoadEnd(b,a,b.local(edge),-dx,-dy,second,second.label))
        }
        connect(island,hollow,0,-583,Thing.BAY_EXIT,Thing.BOAT)
        connect(hollow,mill,1800,-583,Thing.VILLAGE,Thing.FOREST)
        connect(mill,fields,3600,-583,Thing.FARM_ROAD,Thing.MILL_ROAD)
        connect(fields,wilds,5400,-583,Thing.WILDS_GATE,Thing.WILDS_EXIT)
        connect(peaks,hollow,843,-1200,Thing.PASS_EXIT,Thing.PEAK)
        fun toTown(land:Land,place:Place,sign:Thing,title:String) {
            val x=place.point.x.toInt()+344
            val edge=Spot(x.toFloat(),0f)
            add(RoadEnd(land,streets,land.local(edge),0,1,sign,sign.label))
            add(RoadEnd(streets,land,edge,0,-1,null,title))
        }
        toTown(hollow,Place.HOME,Thing.ROAD,"Cedar Hollow")
        toTown(mill,Place.RIDGE,Thing.RETURN,"Old Mill")
        toTown(fields,Place.STARS,Thing.MEADOW_EXIT,"Honeyfield")
        toTown(wilds,Place.BLOOM,Thing.BLOOM_ROAD,"The Wilds")
        toTown(wilds,Place.KITE,Thing.KITE_ROAD,"The Wilds")
    }
    // A shared edge can have multiple roads, as at the south end of the Wilds.
    val borders=ends.filter { it.dx==1 || it.dy==1 }.groupBy { it.land to it.next }.values
    private val signs=ends.filter { it.sign!=null }.associateBy { it.sign!! }
    private val byArea=ends.groupBy { it.land.zone }
    fun at(z:Zone?)=byArea[z].orEmpty()
    fun road(o:Thing)=signs[o]
    /** A tap on the ground beyond a border is a two-part walk. Keep it
     * on the visible road when possible, otherwise cross the grass directly. */
    fun crossing(z:Zone?,from:Spot,p:Spot):Crossing? {
        val a=land(z) ?: return null
        if(p.x in 0f..a.width.toFloat() && p.y in 0f..a.height.toFloat()) return null
        val b=adjacent(a,p) ?: return null
        val end=at(z).filter { it.next===b }.minByOrNull { it.along(p) } ?: return null
        val along=if(end.along(p)<96) end.edge else {
            val f=-end.ahead(from)/(end.ahead(p)-end.ahead(from)).coerceAtLeast(0.01f)
            val hit=a.global(from.toward(p,f.coerceIn(0f,1f)*from.distance(p)))
            val x=if(end.dx!=0) a.global(end.edge).x else
                hit.x.coerceIn(maxOf(a.x,b.x)+75f,minOf(a.x+a.width,b.x+b.width)-75f)
            val y=if(end.dy!=0) a.global(end.edge).y else
                hit.y.coerceIn(maxOf(a.y,b.y)+8f,minOf(a.y+a.height,b.y+b.height)-8f)
            a.local(Spot(x,y))
        }
        return Crossing(b,along,end.across(along),end.across(p))
    }
    fun adjacent(from:Land,p:Spot):Land? {
        val pt=from.global(p)
        return lands.firstOrNull { it!==from && it.contains(pt) }
    }
}
