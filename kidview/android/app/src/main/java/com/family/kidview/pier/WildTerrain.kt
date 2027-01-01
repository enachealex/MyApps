package com.family.kidview.pier

import kotlin.math.*

/** Only visit visible ground and adjacent road segments. No world-sized bitmap. */
internal fun PierArt.wildTerrain(w:Wilderness) {
    val wilds=w.wilds
    val t=w.bay.time
    val bounds=c.clipBounds
    c.drawColor(0xff68b9c7.toInt())
    val col0=((bounds.left-240)/1800).coerceIn(0,7)
    val col1=((bounds.right+240)/1800).coerceIn(0,7)
    val row0=((bounds.top-240)/1200).coerceIn(0,7)
    val row1=((bounds.bottom+240)/1200).coerceIn(0,7)
    val winter=w.season==Season.FROST
    for(r in RangeLand.entries) {
        val x=r.ordinal%2*7200
        val y=r.ordinal/2*2400
        if(x>bounds.right+240 || x+7200<bounds.left-240 || y>bounds.bottom+240 || y+2400<bounds.top-240) continue
        val base=if(winter) 0xdbe8de else r.soil
        box(x,y,7201,2401,0,base)
        // Irregular borders carry each landscape into its neighbor.
        for(i in 0..30) {
            val u=x+i*240
            if(u<bounds.left-225 || u>bounds.right+225) continue
            oval(u,y+28,184,72+i*79%143,base)
            if(y==0 || y==7200) oval(u,if(y==0) 0 else 9600,189,53+i*53%78,0x60adc1)
        }
        for(i in 0..12) {
            val v=y+i*200
            if(v<bounds.top-230 || v>bounds.bottom+230) continue
            oval(x+57,v,91+i*117%133,158,base)
            oval(if(x==0) 0 else 14400,v,106+i*117%72,167,0x60adc1)
        }
    }
    for(row in row0..row1) for(col in col0..col1) {
        val s=Wilds.cell(col,row)
        val r=s.land
        val cold=winter || r==RangeLand.SNOW
        val tint=if(cold) 0xa6c5ca else r.shade
        for(j in 0..53) {
            val x=s.x+91+(j*633+s.id*517+j*j*7)%1620
            val y=s.y+68+(j*391+s.id*631+j*j*23)%1064
            if(!bounds.intersects(x-161,y-80,x+161,y+80)) continue
            if(j%3==0) oval(x,y,86+j,37+j%22,tint,97)
            if(j%4==0) {
                oval(x,y,10,6,tint)
                oval(x+16,y+9,7,4,tint)
            } else for(k in -1..1) line(x+6*k,y,x+10*k,y-10-j%9,4,tint,173)
        }
    }
    // A single network of dirt paths with staggered junctions.
    for(border in listOf(true,false)) {
        for(row in (row0-1).coerceAtLeast(0)..row1) for(col in (col0-1).coerceAtLeast(0)..col1) {
            val s=Wilds.cell(col,row)
            val a=s.fork
            val width=if(border) 125 else 107
            val ink=if(border) 0xba925f else 0xf6dca6
            if(col<7) scenicRoad(a,s.east,width,ink)
            if(row<7) scenicRoad(a,s.south,width-34,ink)
            line(a.x,a.y,s.post.x,s.post.y,if(border) 72 else 56,ink)
            if(s.row==7 && col==0) {
                for(end in WorldRoads.at(Zone.WILDS)) {
                    val p=end.inside(143f)
                    line(end.edge.x,end.edge.y,p.x,p.y,width,ink)
                    line(p.x,p.y,a.x,a.y,width,ink)
                }
            }
        }
    }
    for(row in row0..row1) for(col in col0..col1) {
        val s=Wilds.cell(col,row)
        val r=s.land
        val cold=winter || r==RangeLand.SNOW
        val x=s.pool.x
        val y=s.pool.y
        val size=s.radius
        if(bounds.intersects((x-size-99).toInt(),(y-225).toInt(),(x+size+99).toInt(),(y+225).toInt())) {
            at(x,y) {
                oval(0,0,size+24,size*0.63f+23,if(cold) WHITE else 0xffe8ae)
                oval(0,0,size+7,size*0.63f+6,0x448a91)
                oval(0,4,size,size*0.63f,if(r==RangeLand.NIGHT) 0x465695 else 0x50baca)
                oval(-14,9,size*0.77f,size*0.44f,0x286f9d,94)
                for(j in 0..12) {
                    val u=(j*109+t*18)%(size*1.48f)-size*0.74f
                    val v=(j*67)%115-54
                    line(u,v,u+17+j,v,4,WHITE,138)
                }
                if(r==RangeLand.STEAM) for(j in 0..6) {
                    val f=(t*0.55f+j*0.38f)%1f
                    dot(-87+j*31+sin(t*2+j)*14,-f*133,17+22*f,WHITE,(154*(1-f)).toInt())
                }
                if(r==RangeLand.MARSH) for(j in -2..2) {
                    oval(j*72,71-j*j*6,31,14,0x87ae4b)
                    dot(j*72,62-j*j*6,11,0xff93ae)
                }
                if(r==RangeLand.SHORE) at(55,17+sin(t)*8,0.87f) { gull(t,true,false) }
            }
        }
        // Feature clusters around the trail, leaving the crossing and the work area clear.
        for(j in 0..30) {
            val u=s.x+136+(j*633+s.id*211+j*j*7)%1528
            val v=s.y+99+(j*47+s.id*631+j*j*23)%1002
            if(!bounds.intersects(u-166,v-305,u+166,v+64)) continue
            if(abs(u-s.fork.x)<166 || abs(v-s.fork.y)<147 ||
                abs(u-s.post.x)<196 && abs(v-s.post.y)<258 ||
                hypot(u-x,(v-y)*1.55f)<size+71) continue
            at(u,v,0.69f+(j*57%75)*0.01f) {
                wildPlant(r,j,cold,t)
            }
        }
        if(s.land==RangeLand.NIGHT) for(j in 0..22) {
            val u=s.x+73+(j*617+s.id*131)%1620+19*sin(t+j)
            val v=s.y+53+(j*437+s.id*289)%1060+19*cos(t+j)
            dot(u,v,13,GOLD,75);dot(u,v,4,CREAM)
        }
        waypost(s.town)
        val stamped=wilds.done(s)
        at(s.post.x,s.post.y) {
            oval(0,-7,156,79,0x6f502e,62)
            oval(0,-12,144,71,0xffe7b8)
            landmark(s.task,t,stamped,r)
            if(stamped) {
                line(97,0,97,-116,6,INK)
                poly(r.ink,96,-116,165,-96+sin(t*4)*6,96,-77)
                star(115,-97,11,GOLD)
            }
            if(w.bay.play==null) {
                at(0,-205,0.92f) { plaque(s.title,s==wilds.goal,r.ink) }
                if(!stamped) star(-97,-129+sin(t*3)*7,25,GOLD)
            }
        }
    }
    if(w.zone!=Zone.WILDS) return
    if(w.swimming) ring(w.pos.x,w.pos.y,45+10*sin(t*6),4,WHITE,138)
    for(track in w.trails.tracks) if(track.age<2.4f)
        oval(track.at.x,track.at.y,7,4,INK,(56*(1-track.age/2.4f)).toInt())
}

private fun PierArt.scenicRoad(start:Spot,road:List<Spot>,width:Int,tint:Int) {
    var from=start
    for(to in road) {
        line(from.x,from.y,to.x,to.y,width,tint)
        from=to
    }
}

private fun PierArt.wildPlant(r:RangeLand,j:Int,cold:Boolean,t:Float) {
    when(r) {
        RangeLand.FIR,RangeLand.SNOW -> tree(cold)
        RangeLand.STONE,RangeLand.STEAM -> {
            shadow(68)
            for(i in -1..1) {
                val x=i*38
                val height=79+((j+i+7)*41%76)
                val pigment=if(r==RangeLand.STEAM) 0xc86a3f else 0x88568f
                poly(pigment,x-28,0,x-32,-height+35,x,-height,x+28,-height+35,x+28,-5)
                poly(if(cold) WHITE else 0xffcf8c,x-32,-height+35,x,-height,x,-17,x-25,-38)
            }
        }
        RangeLand.MARSH -> for(i in -2..2) {
            val x=i*23+sin(t+i)*9
            line(i*20,0,x,-64-i*i*8,8,0x517340)
            line(x,-60-i*i*8,x,-87-i*i*8,13,0x894e39)
            oval(i*21,0,24,8,0x68964a)
        }
        RangeLand.FIELD -> if(j%3==0) tree(cold,!cold) else for(i in -2..2) {
            val x=i*28+sin(t+i)*7
            line(i*26,0,x,-74+i*9,7,0x4e8143)
            dot(x,-74+i*9,18,0xffed67);dot(x,-74+i*9,10,0x794324)
        }
        RangeLand.SHORE -> {
            shadow(39);line(0,0,21,-129,19,0x99472a)
            for(i in -2..2) {
                val v=-150+i*i*17
                poly(if(i%2==0) 0x286b4c else 0x67a645,22,-116,i*37,v-33,i*56,v+30)
            }
            dot(28,-112,16,0x7c4129)
        }
        RangeLand.NIGHT -> {
            shadow(53)
            line(0,0,0,-74,26,0xe7b799)
            oval(0,-87,65,42,0x583865);oval(0,-103,61,38,0xb86699)
            for(i in -2..2) dot(i*22,-104+i*i*3,8,0xffdfad)
        }
    }
}
