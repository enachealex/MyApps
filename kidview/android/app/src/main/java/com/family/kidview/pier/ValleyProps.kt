package com.family.kidview.pier

import kotlin.math.*

internal fun PierArt.propAt(icon:Shape,o:Thing?,w:Wilderness) {
    val t=w.bay.time
    val brown=0x6d3e2a
    val wood=0xc37f43
    val pine=0x30584b
    val red=0xc44930
    val ink=0x392f2a
    val brass=0xf1b543
    shadow(44)
    when(icon) {
        Shape.HOUSE -> {
            if(o==Thing.CABIN || o==Thing.LODGE) {
                cabin(w.bay.level,if(o==Thing.CABIN) 0x9e3927 else pine,w.bay.evening,w.bay.lanterns)
                for(i in 0..3) {
                    val a=(i+t*1.6f)%4
                    dot(83+sin(a)*13,-217-19*a,9+a*5,CREAM,(102-a*22).toInt())
                }
            } else {
                val tint=if(o==Thing.BARN) red else 0xe2b578
                box(-130,-163,260,167,6,brown);box(-126,-153,252,149,4,tint)
                if(o==Thing.COUNCIL) for(i in -2..2) box(i*53-8,-137,16,134,3,CREAM)
                poly(if(o==Thing.FLATS) pine else 0x854232,-147,-143,-92,-212,94,-212,147,-143)
                for(i in -1..1) {
                    val x=i*77
                    val y=if(i==0) -82 else -110
                    box(x-27,y,54,if(i==0) 85 else 57,5,CREAM)
                    box(x-21,y+6,42,if(i==0) 77 else 45,3,if(i==0) brown else 0x70aeb1)
                    if(i==0) dot(12,-34,4,GOLD) else line(x,y,x,y+50,4,CREAM)
                }
                text(o?.label.orEmpty(),0,-164,23,CREAM)
            }
        }
        Shape.PATH,Shape.SIGN,Shape.BOOK -> {
            box(-9,-95,18,99,4,brown)
            val s=o?.label ?: "STOP"
            val a=s.length*6+26
            box(-a,-99,a*2,54,8,brown)
            box(-a+3,-96,a*2-6,46,6,if(icon==Shape.PATH) pine else red)
            text(s,0,-65,21,CREAM)
            if(icon==Shape.PATH) {
                line(-17,-26,17,-26,5,CREAM);poly(CREAM,10,-38,27,-26,10,-14)
            }
        }
        Shape.DOOR -> {
            for(i in 0..8) dot(74*cos(i*PI/8),-75*sin(i*PI/8)-15,37,if(i%2==0) 0x706455 else 0x8c7d6a)
            oval(0,-35,58,54,0x342d35);box(-58,-47,116,55,5,0x302733)
            for(i in listOf(-1,1)) box(i*57-7,-69,14,77,3,wood)
            box(-75,-83,150,16,4,brown);dot(-43,-42,11,GOLD)
        }
        Shape.BIN,Shape.BOX,Shape.CHEST -> {
            ring(0,-44,31,8,brown)
            box(-46,-49,92,53,10,brown);box(-41,-44,82,42,6,wood)
            for(i in 0..2) line(-40,i*13-36,40,i*13-36,4,brass)
            box(-49,-58,98,15,5,if(icon==Shape.CHEST) GOLD else brown)
            if(o==Thing.BASKET && (w.gathered!=w.bay.life.day || w.picked<3)) {
                at(13,-55,0.64f) { snack(Food.APPLE) }
                at(-14,-54,0.57f) { snack(Food.LOAF) }
            } else star(0,-33,14,CREAM)
        }
        Shape.STUMP,Shape.SEAT -> {
            if(o==Thing.SOFA) {
                box(-128,-85,256,81,21,0x804f46)
                for(i in -1..1) box(i*76-35,-78,70,72,13,roofColors[w.decor])
                box(-122,-29,244,34,16,0xf1c27d)
            } else {
                val d=if(o==Thing.CHAIR) 89 else 47
                box(-d,-46,d*2,51,14,brown)
                for(i in 0..3) line(-d+8,-7-i*10,d-9,-8-i*10,4,0x995d34)
                oval(0,-45,d,22,wood);oval(0,-45,d-8,15,0xffd594);oval(0,-45,d-19,9,brown)
            }
        }
        Shape.TREE -> at(0,0,1.3f) { fern() }
        Shape.PERSON -> {
            val people=w.bay.streets.residents
            person(people[(o?.ordinal ?: w.stage)%people.size],t,working=true)
            if(o==Thing.WORK) at(0,-162) { plaque("Jobs",true) }
        }
        Shape.CLOTHES -> {
            for(i in listOf(-1,1)) line(i*49,0,i*49,-108,9,brown)
            line(-63,-107,63,-107,11,wood)
            for(i in -1..1) {
                val x=i*29
                line(x,-108,x,-83,4,ink)
                box(x-19,-85,40,64,9,Coat.entries[i+2].color)
                line(x,-84,x,-29,4,CREAM)
            }
        }
        Shape.TABLE -> {
            for(i in listOf(-1,1)) box(i*68-7,-57,14,59,4,brown)
            box(-89,-69,178,44,9,wood)
            if(o!=Thing.FURNITURE) {
                for(i in -3..3) box(i*27-13,-132,28,37,6,if(i%2==0) CREAM else red)
                if(o==Thing.CLINIC) {
                    box(-25,-92,50,43,4,WHITE)
                    line(-13,-71,13,-71,10,RED);line(0,-84,0,-58,10,RED)
                } else for(i in -1..1) at(i*48,-58,0.6f) { snack(Food.TART) }
            } else { oval(0,-63,25,15,TEAL);star(0,-92,26,brass,7) }
        }
        Shape.TENT -> {
            poly(pine,-116,0,-43,-125,57,-135,129,-15)
            poly(0xda8a32,-116,0,-43,-125,36,0)
            poly(ink,-92,0,-44,-87,7,0)
            line(-43,-125,36,0,6,CREAM)
            if(w.owns and 1!=0) at(93,-14,0.72f) { person(w.guide,t,posed=true) }
        }
        Shape.BED -> {
            box(-86,-57,172,65,18,brown);box(-85,-68,170,65,19,0x49847b)
            box(-80,-62,43,52,15,CREAM);for(i in 0..5) line(i*18-25,-58,i*18-25,-11,4,0x679b86)
        }
        Shape.BIRD -> {
            at(0,-56+sin(t*4)*9) {
                val col=if(o==Thing.OWL) CREAM else 0x376065
                oval(0,0,34,22,col);dot(19,-18,19,col)
                poly(brass,33,-23,55,-16,33,-12)
                dot(22,-22,8,WHITE);dot(24,-22,5,ink)
                poly(if(o==Thing.WOODPECKER) RED else 0x77a1a3,-33,-26,-39,2,8,17,8,-8)
            }
        }
        Shape.MUSHROOM -> for(i in -1..1) {
            val k=if(i==0) 0 else 16
            box(i*32-8,-39+k,16,39-k,6,CREAM)
            oval(i*32,-42+k,24,16,if(o==Thing.CAP) 0x9d91dc else red)
            dot(i*32-6,-46+k,5,CREAM)
        }
        Shape.MACHINE,Shape.DRUM -> {
            val tone=if(o==Thing.GAS || o==Thing.LEAK && w.story<7) red else TEAL
            box(-41,-99,82,102,11,ink);box(-36,-94,72,96,9,tone)
            for(i in 0..1) box(-42,-75+i*48,84,9,4,CREAM)
            if(icon==Shape.MACHINE) { dot(0,-61,23,CREAM);line(0,-61,11,-70,5,ink) }
            else if(o==Thing.LEAK && w.story<7) oval(0,2,66,26,0x9ecc40,191)
        }
        Shape.TRUCK -> at(0,0,0.81f) { transport(w,when(o) {
            Thing.TRACTOR -> Vehicle.TRACTOR
            Thing.BIKE -> Vehicle.BIKE
            else -> Vehicle.entries[w.garage]
        },false) }
        Shape.CROPS -> for(i in -1..1) {
            box(-128,i*46-29,256,41,20,0x8e5b32)
            for(j in -2..2) {
                dot(j*50,i*46-8,9,0x603a23)
                if(w.patch>=2) oval(j*50,i*46-20,14,11,0x71b34a)
                if(w.patch==3) dot(j*50+8,i*46-15,8,0x994258)
            }
        }
        Shape.DEVICE -> {
            val phone=o==Thing.CALL
            val d=if(phone) 29 else 78
            box(-12,-59,24,61,5,brown);box(-d,-111,d*2,94,11,ink)
            box(-d+7,-104,d*2-14,78,6,if(o==Thing.TV && w.channel==0) 0x514a44 else 0x4b929e)
            if(phone) text("☎",0,-51,35,WHITE)
            else if(o==Thing.TV) when(w.channel) {
                1 -> { dot(-39,-74,19,GOLD);oval(9,-55,39,18,CREAM) }
                2 -> { oval(sin(t*3)*33,-58,29,16,brass);dot(sin(t*3)*33+18,-60,5,ink) }
                3 -> for(i in -1..1) star(i*39,-65+sin(i+t)*16,16,CREAM)
            } else text("AD",0,-51,33,CREAM)
        }
        Shape.FIRE -> for(i in -2..2) {
            poly(red,i*16-19,0,i*15,-63+sin(t*9+i)*34,i*16+21,0)
            dot(i*15,-14,16,brass)
        }
        Shape.BONE -> for(i in -1..1) {
            line(i*26-12,-62,i*26+7,-14,11,CREAM)
            dot(i*26-12,-62,10,WHITE);dot(i*26+7,-14,9,WHITE)
        }
        Shape.WAVE -> {
            oval(0,-18+sin(t*3)*6,75,25,CREAM);oval(0,-19+sin(t*3)*6,68,19,red)
            line(-46,-19,46,-19,7,brass)
        if(w.pos.distance(o!!.pos)>132) at(0,-87) { plaque(o.label) }
        }
        Shape.GIFT -> if(o==Thing.TREAT) {
            line(0,-60,9,-82,12,pine)
            for(i in -1..1) oval(i*23,-32,25,34,0xef8931)
            for(i in listOf(-1,1)) dot(i*15,-37,7,ink)
            line(-16,-18,16,-18,6,ink)
        } else {
            box(-42,-77,84,79,7,red)
            for(i in listOf(-1,1)) ring(i*13,-84,14,7,brass)
            box(-8,-80,16,82,3,brass);box(-44,-53,88,14,3,brass)
        }
        Shape.BALL -> {
            dot(0,-32,35,ink);dot(-3,-34,32,WHITE);star(0,-33,18,TEAL)
            at(0,-109) { plaque(o!!.label) }
        }
        Shape.FLOWER -> for(i in -2..2) { box(i*31-14,-54,29,59,6,roofColors[i+2]);oval(i*31,-51,15,7,CREAM) }
        Shape.STAR -> star(0,-21,24,GOLD)
    }
    if(o!=null && w.found(o)) { dot(36,-91,14,pine); text("✓",36,-84,19,CREAM) }
}

internal fun PierArt.transport(w:Wilderness,v:Vehicle,driver:Boolean=true) {
    val col=if(driver) roofColors[w.paint] else v.color
    val bus=v==Vehicle.BUS
    val tractor=v==Vehicle.TRACTOR
    val size=if(bus) 113 else 71
    shadow(size+27)
    if(driver) at(if(bus) 58 else -9,-23,0.73f) { moss(w.bay.time,w=w) }
    if(bus) {
        box(-128,-135,258,119,18,col)
        for(i in -2..2) box(i*47-20,-121,41,50,6,0xaedbd4)
        if(driver) {
            at(86,-67,0.38f) { moss(w.bay.time) }
            w.bay.friends.pal?.person?.let { at(-45,-71,0.38f) { person(it,w.bay.time,posed=true) } }
        }
        box(-124,-58,245,9,3,CREAM)
    } else {
        line(-59,-28,54,-28,16,INK);line(55,-28,34,-78,10,INK)
        box(-39,-60,89,39,15,col)
        box(-25,-70,46,12,6,INK)
        if(tractor) {
            box(20,-91,75,59,10,col)
            line(66,-91,66,-138,12,INK);box(13,-73,73,9,3,CREAM)
        }
    }
    for(i in listOf(-1,1)) {
        val r=if(tractor && i==-1) 53 else 29
        val x=(size-17)*i
        dot(x,-r/2,r,0x372f2a);dot(x,-r/2,r*0.61,CREAM);dot(x,-r/2,r*0.31,col)
    }
    dot(size+5,-50,11,0xffe686)
}

// Course drawing shares the same world coordinates as steering.

internal fun PierArt.sport(w:Wilderness,g:Course) {
    val water=g.sport==Sport.SURF || g.sport==Sport.SKI
    if(water) {
        if(w.moving) at(w.pos.x,w.pos.y,angle=w.heading) {
            for(i in listOf(-1,1)) {
                line(-27,11*i,-147,48*i,11,WHITE,169)
                for(j in 1..6) dot(-45-j*20,i*(j*9+8),8+sin(g.clock*8+j)*4,WHITE,176)
            }
        }
    }
    if(g.sport==Sport.GOLF) {
        oval(1448,524,145,84,0xf3d593)
        dot(g.ball.x,g.ball.y,17,INK);dot(g.ball.x-1,g.ball.y-3,15,WHITE)
        text("${g.shots} strokes",892,254,42,CREAM)
    }
    if(g.sport==Sport.CROSS) for(p in Course.ramps) at(p.x,p.y) {
        poly(0x6c3920,-69,21,61,21,61,-38)
        poly(0xffbd62,-69,13,61,-46,61,-77,-69,-16)
        for(i in -2..2) line(i*24,-24-i*11,i*24,-5-i*11,5,0x9f5f2b)
    }
    if(g.sport==Sport.SKI) {
        val x=w.pos.x+g.wake.x*0.48f
        line(w.pos.x,w.pos.y-67,x,w.pos.y-148,6,CREAM)
        oval(x,w.pos.y-148,96,41,CREAM);oval(x,w.pos.y-148,77,32,RED)
    }
    at(g.target.x,g.target.y) {
        ring(0,0,82+5*sin(w.bay.time*5),8,GOLD)
        when(g.sport) {
            Sport.GOLF -> { oval(0,0,32,16,INK);line(0,0,0,-119,7,WHITE);poly(RED,0,-119,80,-86,0,-61) }
            Sport.SNOW -> {
                dot(0,24,51,WHITE);dot(0,-33,36,WHITE)
                for(i in listOf(-1,1)) dot(i*11,-41,6,INK)
                poly(0xe37f21,-5,-31,35,-24,0,-18)
            }
            Sport.SKATE -> star(0,0,49,CREAM)
            else -> for(i in listOf(-1,1)) {
                if(water) {
                    oval(i*83,3,41,9,CREAM,171)
                    box(i*83-21,-70,42,72,15,RED)
                    box(i*83-21,-47,42,16,3,CREAM)
                } else {
                    poly(RED,i*83-30,0,i*83,-85,i*83+30,0)
                    line(i*83-13,-31,i*83+13,-31,12,WHITE)
                }
            }
        }
    }
    if(g.pull!=null) {
        val from=g.origin
        val to=g.end
        for(i in 1..16) {
            val a=i/16f
            val b=if(g.sport==Sport.SNOW) 118*sin(a*PI.toFloat()) else 0f
            val x=from.x+(to.x-from.x)*a
            val y=from.y+(to.y-from.y)*a-b
            dot(x,y,7,INK,137);dot(x,y-2,5,CREAM)
        }
        ring(to.x,to.y,29,6,GOLD)
        box(753,191,294,19,9,INK)
        box(759,196,g.length*282/(if(g.sport==Sport.GOLF) 755 else 866),9,4,GOLD)
    }
    if(g.sport==Sport.SNOW && g.hit>0) {
        val a=1-g.hit/g.flight
        val p=g.origin.toward(g.ball,g.origin.distance(g.ball)*a)
        oval(p.x,p.y,27,9,INK,80)
        dot(p.x,p.y-118*sin(a*PI.toFloat()),26,WHITE)
    }
}
