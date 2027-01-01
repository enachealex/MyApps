package com.family.kidview.pier

import kotlin.math.*

/** Drawn into the static terrain cache, below signs, people and parked cars. */
internal fun PierArt.thruRoads(z:Zone) {
    fun road(vararg points:Int) {
        val paved=z==Zone.TOWN
        for(band in 0..2) {
            val color=if(paved) when(band) { 0->0xe4ce9f;1->0x665e57;else->0x817a71 }
                else when(band) { 0->0xae8c5f;1->0xf5d9a0;else->0xe8c68e }
            for(i in 2 until points.size step 2)
                line(points[i-2],points[i-1],points[i],points[i+1],156-band*16,color)
        }
        for(i in 2 until points.size step 2) {
            val a=Spot(points[i-2].toFloat(),points[i-1].toFloat())
            val b=Spot(points[i].toFloat(),points[i+1].toFloat())
            val angle=atan2(b.y-a.y,b.x-a.x)*180/PI.toFloat()
            for(j in 0 until (a.distance(b)/84).toInt()) {
                val p=a.toward(b,j*84f+36)
                at(p.x,p.y,angle=angle) {
                    if(paved) line(-17,0,17,0,5,CREAM)
                    else for(side in listOf(-1,1)) {
                        line(-36,side*29,36,side*29,10,0xf9dda7,161)
                        oval(16,side*47,6,3,0x906843,83)
                    }
                }
            }
        }
    }
    when(z) {
        Zone.PINES -> {
            road(0,617,362,617,667,653,1104,617,1800,617)
            road(843,0,843,304,999,456,1104,617,1104,1200)
            // Leave the creek visible on either side of a plank bridge.
            for(i in 0..8) {
                val y=698+i*19
                box(1014,y,180,18,4,if(i%2==0) 0xa7673d else 0xc58651)
                for(x in listOf(1026,1182)) dot(x,y+8,3,INK)
            }
            for(x in listOf(1017,1191)) {
                line(x,681,x,847,9,0x7e4830)
                for(y in listOf(691,767,844)) {
                    line(x,y+19,x,y-28,14,0x865135)
                    oval(x,y-29,9,6,0xf2bd78)
                }
            }
        }
        Zone.TOWN -> {
            road(824,1200,824,617)
            road(0,617,1800,617)
        }
        Zone.MEADOW -> {
            road(0,617,544,617,850,756,1128,617,1800,617)
            road(544,1200,544,617)
        }
        Zone.ALPINE -> road(843,1200,682,967,670,683,425,499)
        Zone.BAY -> {
            road(1800,617,1517,617,1180,565,933,559,555,543,0,500)
            for(i in 0..11) box(1511+24*i,542,22,150,3,if(i%2==0) 0xbb7644 else 0xd5955e)
            for(y in listOf(549,682)) for(i in 0..4) dot(1522+67*i,y,9,0x75462e)
        }
        else -> Unit
    }
}

internal fun PierArt.directionBoard(title:String,dx:Int,dy:Int) {
    shadow(35)
    box(-7,-81,14,81,3,0x7a4729)
    box(-6,-75,5,73,2,0xd8a05c)
    val w=(title.length*12+68).coerceIn(142,216)
    box(-w/2,-103,w,62,10,0x623b26)
    box(-w/2,-107,w,61,10,CREAM)
    box(-w/2+4,-103,w-8,53,8,0x1b5748)
    val side=if(dx>0) 1 else -1
    at(side*(w/2-28),-77,angle=atan2(dy.toFloat(),dx.toFloat())*180/PI.toFloat()) {
        line(-14,0,12,0,7,GOLD)
        line(0,-13,14,0,7,GOLD)
        line(0,13,14,0,7,GOLD)
    }
    text(title,-side*18,-69,fitText(title,22,w-55f),WHITE)
}

internal fun PierArt.waypost(sign:Waypost) {
    at(sign.post.x,sign.post.y) { directionBoard(sign.title,sign.dx,sign.dy) }
}

internal fun PierArt.roadSigns(b:BayGame,z:Zone?) {
    for(end in WorldRoads.at(z)) {
        at(end.board.x,end.board.y) { directionBoard(end.title,end.dx,end.dy) }
    }
    for((ride,at) in b.parked) if(at.zone==z) at(at.point.x,at.point.y) {
        car(ride,0f,false,b.moss,b.time)
        if(b.driving==null && b.wild.zone==z && b.wild.pos.distance(at.point)<188)
            at(0,-94,0.8f) { plaque("Drive") }
    }
}

/** Work in world coordinates so the same plants straddle both landscapes
 * whichever side of a road the camera is following. */
internal fun PierArt.borders(w:Wilderness) {
    val bounds=c.clipBounds
    for(exits in WorldRoads.borders) {
        val end=exits.first()
        val a=end.land
        val b=end.next
        val vertical=end.dx==1
        val x=max(a.x,b.x)
        val y=max(a.y,b.y)
        val right=min(a.x+a.width,b.x+b.width)
        val bottom=min(a.y+a.height,b.y+b.height)
        if(!bounds.intersects(x-155,y-215,right+155,bottom+215)) continue
        val cold=w.season==Season.FROST || a.zone==Zone.ALPINE
        val coast=a.zone==Zone.WILDS || b.zone==Zone.WILDS || a.zone==Zone.BAY
        val length=if(vertical) bottom-y else right-x
        val roadAt=exits.map { if(vertical) it.edge.y+a.y-y else it.edge.x+a.x-x }
        val ink=when { cold->0xd5e5de;coast->0xe8c78e;else->0x94b664 }
        // Lay the entire bank first so a neighboring patch never cuts through a tree.
        for(layer in 0..1) for(i in 0..length/59) {
            val t=i*59
            val px=if(vertical) x else x+t
            val py=if(vertical) y+t else y
            if(!bounds.intersects(px-117,py-192,px+117,py+92)) continue
            if(roadAt.any { abs(it-t)<128 }) continue
            val k=(i*91+i*i*7+17)%81
            if(layer==0) {
                oval(px,py,if(vertical) 43+k else 71,if(vertical) 61 else 31+k/2,ink)
                continue
            }
            oval(px-10,py+3,32+k/4,22,0x596142,40)
            if(k%5==1 || i%4==0) {
                for(j in -1..1) {
                    val u=px+j*14
                    val v=py+j*3
                    line(u,v,u-4,v-12,4,0x768447)
                    dot(u-4,v-14,5,if(j==0) GOLD else CREAM)
                }
            } else if(i%3==0) {
                oval(px,py,27,16,0x777564)
                oval(px-6,py-7,22,13,if(cold) WHITE else 0xbdb291)
                oval(px+27,py+9,11,7,0x8f8467)
            } else {
                val conifer=!coast && i%3==1 && roadAt.none { abs(it-t)<264 }
                at(px+k-35,py+19,0.5f+k/213f) {
                    if(conifer) tree(cold)
                    else if(cold) { oval(0,-9,61,29,0xadcacc);oval(-5,-19,54,25,WHITE) }
                    else fern()
                }
            }
        }
        for(road in exits) {
            val p=a.global(road.edge)
            if(!bounds.intersects(p.x.toInt()-128,p.y.toInt()-128,p.x.toInt()+128,p.y.toInt()+128)) continue
            at(p.x,p.y,angle=if(vertical) 0f else 90f) {
                if(coast || cold) {
                    box(-100,-77,200,154,5,0x794425)
                    for(j in 0..9) {
                        val u=j*20-99
                        box(u,-75,19,150,2,if(j%2==0) 0xba7947 else 0xd59a60)
                        line(u+2,-59,u+2,57,3,0xf8cb85,170)
                        for(side in listOf(-66,66)) dot(u+9,side,3,INK)
                    }
                    for(side in listOf(-75,75)) {
                        line(-98,side,98,side,9,0x734126)
                        for(j in -1..1) { dot(j*94,side,10,0x744229);dot(j*94-2,side-3,7,0xf5c482) }
                    }
                } else {
                    // Rounded stone strips where a paved street becomes dirt.
                    box(-31,-76,62,152,5,0x806e59)
                    for(j in 0..2) for(i in 0..4)
                        box(-29+20*j,-74+30*i,18,28,4,if((j+i)%3==0) 0xbea887 else 0xd8c09e)
                }
            }
        }
    }
}

internal fun PierArt.previewRoads(b:BayGame,z:Zone) {
    for(o in z.objects) if(WorldRoads.road(o)==null)
        at(o.pos.x,o.pos.y) { propAt(o.icon,o,b.wild) }
    roadSigns(b,z)
    if(b.evening) box(0,0,WorldRoads.land(z)!!.width,WorldRoads.land(z)!!.height,0,0x292244,90)
}
