package com.family.kidview.pier

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.core.graphics.createBitmap
import kotlin.math.*
import kotlin.random.Random

/** Four valley tiles suffice at the busiest junction. The Wilds are always
 * culled against the actual camera and never allocated as a single bitmap. */
internal class ValleyLandscape {
    private val grounds=android.util.LruCache<Int,Bitmap>(4)
    fun base(a:PierArt,w:Wilderness,z:Zone)=with(a) {
        if(z==Zone.WILDS) {
            wildTerrain(w)
        } else {
            val k=z.ordinal*100+w.season.ordinal*10+w.decor
            val ground=grounds.get(k) ?: createBitmap(1800,1200,Bitmap.Config.RGB_565).also {
                PierArt(Canvas(it)).land(w,z)
                grounds.put(k,it)
            }
            c.drawBitmap(ground,0f,0f,null)
        }
    }
    fun paint(a:PierArt,w:Wilderness)=with(a) {
        val z=w.zone ?: return@with
        if(!z.outside) {
            c.drawColor((if(z.water) 0x267f89 else z.top) or 0xff000000.toInt())
            base(a,w,z)
        }
        scenery(w,z)
    }
}

private fun PierArt.land(w:Wilderness,z:Zone) {
    val r=Random(395+z.ordinal)
    val snow=z==Zone.ALPINE || w.season==Season.FROST && !z.water && !z.indoors
    val fall=w.season==Season.LEAVES
    val base=if(snow) 0xdde9e6 else z.ground
    c.drawPaint(Paint().apply {
        shader=LinearGradient(0f,0f,1410f,1200f,intArrayOf(z.top,base,base,z.top).map { it or 0xff000000.toInt() }.toIntArray(),null,Shader.TileMode.CLAMP)
    })
    if(z==Zone.FLAT) {
        for(i in 0..18) for(j in -1..6) box(j*300+i%2*150,i*68,298,66,3,if((i+j)%3==0) 0xc48a58 else 0xd79b68)
        box(0,0,1800,274,0,0x639782)
        for(i in 0..30) line(i*60,0,i*60,271,5,0x477d6b)
        for(i in 0..3) {
            val x=225+i*446
            box(x-98,34,196,192,6,CREAM);box(x-87,45,174,169,3,0x8fc8c9)
            poly(0x659269,x-87,174,x+7,113,x+87,163,x+87,214,x-87,214)
            line(x,45,x,214,8,CREAM);line(x-87,126,x+87,126,8,CREAM)
            box(x-112,210,224,20,5,0x76453a)
        }
        box(0,257,1800,20,1,0x684330)
        val col=roofColors[w.decor]
        at(909,678,1f,if(w.decor%2==0) 0f else -11f) {
            oval(0,0,434,231,CREAM);oval(0,0,414,216,col)
            oval(0,0,369,183,CREAM,90);star(0,0,120,CREAM,8)
        }
        at(if(w.decor<2) 421 else 1290,795,0.95f) {
            box(-68,-94,136,96,10,0x734538);box(-66,-90,132,65,6,CREAM)
            for(i in -2..2) box(i*23-8,-66,18,40,3,roofColors[i+2])
            oval(0,-96,45,7,0x4c3425)
        }
        return
    }
    repeat(320) {
        oval(r.nextInt(1800),r.nextInt(1200),r.nextInt(12,103),r.nextInt(7,54),
            if(it%3==0) 0x344a3e else 0xffeda6,r.nextInt(6,26))
    }
    fun route(width:Int,color:Int,vararg points:Int) {
        val path=android.graphics.Path()
        path.moveTo(points[0].toFloat(),points[1].toFloat())
        for(i in 2 until points.size-2 step 2) {
            path.quadTo(points[i].toFloat(),points[i+1].toFloat(),(points[i]+points[i+2])/2f,(points[i+1]+points[i+3])/2f)
        }
        path.lineTo(points[points.size-2].toFloat(),points.last().toFloat())
        c.drawPath(path,Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style=Paint.Style.STROKE; strokeWidth=width.toFloat(); strokeCap=Paint.Cap.ROUND
            this.color=color or 0xff000000.toInt()
        })
    }
    if(z==Zone.ALPINE) {
        for(d in listOf(22,0)) {
            val tint=if(snow) { if(d==0) 0xf5f6e9 else 0xc0d7d9 }
                else if(d==0) 0xe8c88b else 0xc2aa6c
            route(108+d,tint,-41,656,303,637,566,681,764,639,966,620,1160,729,1522,822,1830,922)
            route(79+d,tint,648,661,700,487,709,379,836,164,849,-22)
            route(81+d,tint,671,662,454,820,472,947,611,1137,600,1250)
            route(68+d,tint,1147,714,1246,500,1234,351,1330,198)
            route(73+d,tint,918,635,1000,877,1129,1058,1170,1270)
        }
    }
    if(z==Zone.MEADOW) for(i in 0..6) {
            val x=1040+i*93
            line(x,202,x+69,492,64,0xae7147)
            for(j in 0..5) oval(x+11*j,204+j*53,22,14,0x678740)
        }
    if(z==Zone.ALPINE) {
            oval(1102,705,466,298,WHITE)
            oval(1102,705,442,280,0x9acbd4)
            for(i in 0..11) line(870+i*34,530+i*29,981+i*34,483+i*29,6,WHITE,106)
        }
    if(z==Zone.TOWN) {
        for(i in 0..2) for(j in 0..1) {
            val x=40+i*590
            val y=110+j*590
            box(x,y,512,413,38,0x998769);box(x,y,512,405,37,0xdbcead)
            box(x+23,y+19,466,360,27,if(snow) WHITE else 0xb2bc7e)
        }
        for((width,tint) in listOf(157 to 0xe3d9b8,139 to 0x77746c)) {
            route(width,tint,-22,608,666,608,1137,621,1822,608)
            for(x in listOf(586,1179)) route(width,tint,x,-10,x,1210)
        }
        for(i in 0..19) for(x in listOf(586,1179)) line(x,i*63,x,i*63+31,5,CREAM)
        for(i in 0..20) line(i*90,611,i*90+32,611,5,CREAM)
        for(i in 0..5) box(730,549+i*22,41,12,2,CREAM,183)
    }
    if(z==Zone.BAY) {
        for((d,color) in listOf(-18 to CREAM,0 to 0x64cfc3,71 to 0x31a8ae,194 to 0x26849d)) {
            val path=android.graphics.Path()
            path.moveTo(0f,1200f)
            for(i in 0..361) path.lineTo(i*5f,w.shore(i*5f)+d)
            path.lineTo(1800f,1200f);path.close()
            c.drawPath(path,Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color=color or 0xff000000.toInt() })
        }
        for(i in 0..12) box(838,518+i*25,220,23,4,if(i%2==0) 0xaa7248 else 0xca915a)
        for(i in 0..2) for(x in listOf(838,1058)) dot(x,525+i*137,13,0x764737)
    }
    if(z==Zone.CANAL || z==Zone.GROTTO) {
        val city=z==Zone.CANAL
        for(i in -1..14) {
            val x=i*142
            val h=r.nextInt(156,269)
            box(x,0,158,h,39,if(city) 0x456165 else 0x413946)
            poly(if(city) 0x657d77 else 0x826362,x-31,0,x+42,h,x+117,0)
            if(!city) poly(0x554555,x,1200,x+53,1200-h,x+156,1200)
        }
        if(city) {
            for(x in listOf(650,966)) {
                line(x,0,x,1200,138,0x304446)
                line(x,0,x,1200,111,0x49827a)
                for(i in 0..11) line(x-62,i*110,x+62,i*110,16,0x415353)
            }
            for(i in 0..9) box(489,525+i*17,671,15,3,0xb29b77)
        }
    }
    repeat(1310) {
        val x=r.nextInt(1800)
        val y=r.nextInt(1200)
        if(z==Zone.TOWN && (abs(y-610)<90 || abs(x-586)<90 || abs(x-1179)<90)) return@repeat
        when {
            z==Zone.BAY && y>w.shore(x.toFloat()) || z==Zone.REEF -> oval(x,y,r.nextInt(3,28),2,WHITE,r.nextInt(12,66))
            z.indoors || snow -> oval(x,y,r.nextInt(1,9),3,WHITE,51)
            else -> {
                oval(x,y,r.nextInt(2,9),3,0x796332,46)
                if(it%4==0) {
                    line(x,y,x-6,y-10,4,0x568447,166);line(x,y,x+4,y-12,4,0x66813b,155)
                    if(it%12==0) { dot(x,y-10,5,if(it%24==0) CREAM else 0xffb132);dot(x,y-11,2,0xe8843a) }
                }
            }
        }
    }
    val clusters=listOf(84 to 374,314 to 214,516 to 165,1041 to 295,1578 to 224,1720 to 496,
        87 to 971,279 to 1168,821 to 1176,1417 to 1198,1762 to 1111,1171 to 121)
    for((x,y) in clusters) repeat(7) {
        val px=x+r.nextInt(-144,145)
        val py=y+r.nextInt(-88,93)
        // Border trees belong to both landscapes and are drawn after the tiles.
        if(z.outside && (px !in 112..1688 || py !in 225..1164)) return@repeat
        if(z.objects.any { abs(it.pos.x-px)<113 && py-it.pos.y in -28f..205f }) return@repeat
        at(px,py,r.nextInt(56,131)/100f) {
            when {
                z==Zone.REEF -> {
                    for(i in -2..2) {
                        line(0,0,i*18,-43,10,0xec875e);line(i*18,-43,i*21,-68-i%2*14,9,0xfaa466)
                    }
                }
                z.indoors -> {
                    for(i in -1..1) poly(if(i==0) 0x8fb5bd else 0x867fa1,i*18-19,0,i*23,-66+16*abs(i),i*18+13,0)
                }
                z==Zone.BAY && py>545 -> Unit
                it%3==0 && !snow -> {
                    shadow(64);line(0,0,0,-136,23,0x79503b)
                    for(i in -1..1) {
                        dot(i*38,-95-abs(i)*6,53,if(fall) 0xb66131 else 0x437342)
                        dot(i*38-7,-119-abs(i)*6,48,if(fall) 0xe39236 else 0x669440)
                    }
                    dot(-9,-162,49,if(fall) 0xf7b942 else 0x95b849)
                }
                else -> tree(snow)
            }
        }
    }
    if(z==Zone.PINES) {
        creek()
        for((x,y) in listOf(295 to 465,875 to 316,368 to 774,1182 to 959,1364 to 488,940 to 176)) {
            at(x,y) { fern() }
        }
        for((x,y) in listOf(527 to 318,798 to 322,922 to 397,195 to 488,1268 to 460,254 to 870,1036 to 873,1373 to 895)) {
            at(x,y,r.nextInt(81,132)/100f) {
                oval(7,3,107,27,0x203a28,48)
                at(56,-12,0.69f) { tree(snow) }
                tree(snow)
                for(i in 0..5) {
                    val a=i*26-71
                    oval(a,4+sin(i*1.3)*11,13,7,0x556642,170)
                    line(a-6,-1,a-12,-17,5,0x477342)
                    line(a,-1,a+8,-22,5,0x558238)
                }
            }
        }
        for(i in 0..10) {
            val x=586+i*15
            val y=559+sin(i*0.7f)*13
            oval(x,y,14,8,0x846442,130)
            oval(x-2,y-3,13,7,0xcebc90)
        }
        for(i in 0..5) {
            val x=844+i*69
            val y=545+i*12
            if(i!=3) { box(x-7,y-59,14,62,3,0x774b2b);box(x-6,y-57,10,51,3,0xc18449) }
            if(i==0 || i==1 || i==4) for(j in 0..1) line(x,y-43+j*18,x+69,y-31+j*18,9,0xe2b26e)
        }
        at(946,510,angle=8f) {
            box(-101,-48,202,96,4,0xb9442d)
            for(i in -3..3) box(i*29-6,-48,14,96,0,CREAM,148)
            for(i in -1..1) box(-101,i*31-8,202,15,0,CREAM,142)
        }
    }
    thruRoads(z)
}

internal fun PierArt.fern() {
    oval(0,1,76,20,0x284630,78)
    for(i in -2..2) {
        dot(i*26,-22-13*(i%2),31,0x376440)
        dot(i*26-3,-34+i%2*11,24,0x598841)
        oval(i*26-12,-48+i%2*11,10,6,0x9eb747)
        dot(i*26+9,-28+i%2*11,5,0xe66731)
    }
}

private fun PierArt.scenery(w:Wilderness,z:Zone) {
    val t=w.bay.time
    val p=w.pos
    val game=w.course
    val job=w.localJob
    fun foreground(o:Thing)=(o.icon==Shape.HOUSE || o.icon==Shape.TENT) && p.y<o.pos.y &&
        (job==null || job.site.center.distance(o.pos)>344)
    if(z!=Zone.WILDS) groundLife(w,z)
    if(z.water) {
        for(i in 0..30) {
            val x=(i*127+t*22)%1840
            val y=if(z==Zone.REEF) (1220+i*83-t*41%1220)%1220 else 782+i*79%391+sin(t+i)*10
            if(z==Zone.REEF) {
                ring(x,y,6+i%12,3,WHITE,101)
                if(i%4==0) { oval(x,y+39,21,10,0xf4bb5a);poly(0xf7ac51,x-18,y+37,x-34,y+25,x-34,y+51);dot(x+11,y+37,3,INK) }
            } else line(x,y,x+39,y,5,CREAM,109)
        }
        if(z==Zone.REEF) at(912,685+sin(t)*14) {
            for(i in -2..2) line(i*18,0,i*20+sin(t*3+i)*9,69,8,0xf4857f)
            oval(0,0,57,42,0xffaeaa,215);dot(-12,-4,5,INK);dot(13,-4,5,INK)
        }
    }
    if(z==Zone.TOWN) {
        for(i in 0..2) {
            val east=i%2==0
            val stopped=job?.role==Shift.POLICE && (job.step>0 || job.piece>0)
            val x=if(stopped) 735f-i*94f else (t*(if(i==1) 186 else 197)+734*i)%2030-115
            at(if(east) x else 1800-x,if(east) 647 else 581,0.72f) {
                car(Ride.entries[i],if(east) 0f else 180f,false,false,t)
            }
        }
        for(i in 0..3) {
            val x=211+i*399
            val r=w.bay.streets.residents[i+2]
            at(x+sin(t*0.66f+i)*132,if(i%2==0) 709 else 518,0.77f) {
                c.scale(if(cos(t*0.66f+i)>0) 1f else -1f,1f)
                person(r,t,strolling=true)
            }
        }
    }
    if(z==Zone.PINES) {
        at(w.guard.x,w.guard.y,angle=if(w.look==1) 0f else 180f) {
            sightCone(if(w.bay.field.quiet) 149f else 307f,if(w.alarm>0) RED else 0xffe399)
        }
        at(w.guard.x,w.guard.y) {
            c.scale(w.look.toFloat(),1f)
            person(w.guide,t,strolling=true)
            oval(0,-111,47,9,0x4a563b);box(-26,-139,52,29,9,0x657748);star(0,-121,9,GOLD)
            if(w.alarm>0) {
                box(-46,-169,92,12,6,INK)
                box(-43,-166,86*w.alarm,6,3,if(w.chase) RED else GOLD)
                text(if(w.chase) "!" else "?",0,-178,37,CREAM)
            }
        }
    }
    run {
        z.objects.forEach { o ->
            if(foreground(o)) return@forEach
            if(WorldRoads.road(o)==null) at(o.pos.x,o.pos.y) { propAt(o.icon,o,w) }
        }
        roadSigns(w.bay,z)
        job?.let { j ->
            val a=j.site
            at(a.x,a.y,a.size) { shiftProps(w,j) }
            if(!w.challenge) at(a.stand.x,a.stand.y) {
                ring(0,0,48+sin(t*4)*6,6,GOLD)
                star(0,0,23,CREAM)
                at(0,-53) { plaque(j.role.actions[w.stage],true) }
            }
        }
        if(w.jobPos==null && w.bay.play==null && game==null) w.mark?.let {
            at(it.pos.x,it.pos.y-(if(it.icon==Shape.HOUSE) 252 else 129)+sin(t*3)*7) {
                dot(0,0,27,0x4a3625);star(0,0,21,GOLD)
            }
        }
        w.target?.let { ring(it.x,it.y,17+sin(t*7)*5,5,CREAM,204) }
    }
    if(game!=null) sport(w,game)
    if(w.bay.evening && z!=Zone.FLAT) {
        box(0,0,w.width,w.height,0,0x292244,90)
        for(i in 0..37) dot((i*183)%1800,(i*53)%1200+sin(t+i)*11,4,GOLD,160)
        dot(p.x,p.y,if(w.owns and 8!=0) 202 else 118,0xffdd87,41)
    }
    run {
        for(v in w.online) at(v.pos.x,v.pos.y) {
            ring(0,0,47,5,0x53f3e1)
            moss(t,face=-1f)
            box(-34,-101,68,13,5,0x0a9996)
            at(0,-199) { plaque(if(v.wave) "Hello!" else "Explorer",true) }
        }
        if(w.bay.driving==null) w.bay.life.pet?.let { at(p.x-96*w.face,p.y+16,0.83f) { companion(it,t,w.bay.life.hearts) } }
        if(w.bay.driving==null) w.bay.friends.pal?.person?.let { at(p.x+105,p.y-5,0.93f) { person(it,t,posed=true) } }
    }
    if(game!=null && game.height>0) oval(p.x,p.y+11,86,22,INK,94)
    if(!w.bay.skiing && w.duty?.driving!=true) at(p.x,p.y-(game?.height ?: 0f),angle=-(game?.height ?: 0f)*0.19f*w.face) {
        val ride=w.bay.driving
        if(ride!=null) {
            car(ride,w.heading,true,w.bay.moss,t,w.bay.friends.pal?.person)
            w.bay.life.pet?.let { at(0,0,angle=w.heading) {
                at(-39,0,0.48f,-w.heading) { companion(it,t,w.bay.life.hearts) }
            } }
        } else if(w.vehicle!=null) {
            c.scale(w.face,1f)
            transport(w,w.vehicle!!)
        } else {
            if(game?.sport==Sport.SURF) {
                oval(0,7,127,25,WHITE,167);oval(0,0,108,22,0xf6be4b)
                oval(3,0,99,18,0xdb6238);line(-87,0,87,0,6,CREAM)
            }
            if(game?.sport==Sport.GOLF) {
                line(29,-41,55,5,5,INK);line(54,5,66,3,10,INK)
            }
            if(game?.sport==Sport.SKI || game?.sport==Sport.SKATE) for(i in listOf(-1,1)) line(i*19-36,2,i*19+36,2,9,INK)
            if(w.bay.moss) moss(t,w.stride,w.face,w.moving,w.bay.field.quiet,w=w,heading=w.heading)
            else pip(t,w.stride,w.moving,w.face,null,false,false)
            if(w.hidden) at(0,6,1.28f) { fern() }
            if(w.wave>0) at(0,-212) { plaque("Hello!",true) }
        }
    }
    run {
        z.objects.forEach { o ->
            if(foreground(o))
                if(WorldRoads.road(o)==null) at(o.pos.x,o.pos.y) { propAt(o.icon,o,w) }
        }
        if(w.shift==null && game==null && w.bay.play==null) for(s in shiftSigns) {
            if(s.job.region==z) at(s.at.x,s.at.y) {
                line(0,6,0,41,10,0x73462c)
                dot(0,0,36,INK);dot(0,-2,32,GOLD);dot(0,-2,27,s.job.coat.color)
                s.badge(this)
                if(w.pos.distance(s.at)<157) at(0,-71,0.78f) { plaque(s.job.title,true) }
            }
        }
        if(z!=Zone.WILDS) overstory(w,z)
    }
    if(w.winter) for(i in 0..96) dot((p.x/1800).toInt()*1800+(i*127+t*27)%1810,(p.y/1200).toInt()*1200+(i*191+t*54)%1210,3+i%4,WHITE,160)
    if(z==Zone.PINES && w.season==Season.LEAVES) for(i in 0..23) at((i*941+t*26+sin(i+t)*32)%1800,
        (i*117+t*43)%1200,angle=sin(i+t)*90) { oval(0,0,9,4,if(i%2==0) 0xc87831 else 0xfdd570,186) }
}

internal fun Thing.title(w:Wilderness)=when {
    this==Thing.FLATS && w.owns and 4==0 -> "Rent loft • 32"
    this==Thing.CAMP && w.owns and 1==0 -> "Buy campsite • "+if(w.choice==1) 0 else 24
    this==Thing.MARKET && w.owns and 2==0 -> "Buy stand • 24"
    this==Thing.GEAR && w.owns and 8==0 -> "Buy kit • 8"
    this==Thing.AD || this==Thing.PC -> "Run an ad • 5"
    else -> label
}
