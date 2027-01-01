package com.family.kidview.pier

import kotlin.math.*

private const val WALNUT=0x653e2d
private const val MARINE=0x224943
private const val HONEY=0xf4ba4f
private const val LEAF=0x658f51
private const val RUST=0xc94427

private fun PierArt.guideLine(a:Spot,b:Spot) {
    val n=(a.distance(b)/21).toInt().coerceAtLeast(2)
    for(i in 1 until n) {
        val p=a.toward(b,a.distance(b)*i/n)
        dot(p.x,p.y,5,INK,100);dot(p.x,p.y-2,4,CREAM)
    }
    at(b.x,b.y,angle=atan2(b.y-a.y,b.x-a.x)*180/PI.toFloat()) {
        poly(MARINE,-25,-19,9,0,-25,19,-16,0)
        poly(GOLD,-18,-11,3,0,-18,11,-11,0)
    }
}
private fun PierArt.glint(p:Spot,s:ShiftPlay,r:Int=56) {
    val radius=r+sin(s.clock*4)*4
    ring(p.x,p.y,radius,8,0x49351d,74)
    ring(p.x,p.y,radius,5,0xffdb65)
    star(p.x+radius*0.71f,p.y-radius*0.71f,12,CREAM,4)
}
private fun PierArt.meter(p:Spot,f:Float) {
    box(p.x-62,p.y-8,124,16,8,MARINE)
    box(p.x-58,p.y-4,116*f.coerceIn(0f,1f),8,4,if(f>=0.93f) 0x8bfa84 else GOLD)
}
private fun PierArt.parcel(n:Int) {
    shadow(48)
    box(-46,-40,92,78,8,WALNUT)
    box(-42,-37,84,68,5,listOf(0xbd6643,0x357d83,0xe3963b)[n])
    box(-9,-36,18,67,2,0xf4cb89)
    box(-21,-21,42,40,6,CREAM)
    text("${n+1}",0,10,29,MARINE)
}
private fun PierArt.fireScene(w:Wilderness,s:ShiftPlay)=with(s) {
    val hand=if(w.duty===s) site.here(Spot(w.pos.x+56,w.pos.y-88)) else Spot(422f,426f)
    for(i in fires.indices) if(heat[i]>0) {
        val p=fires[i]
        at(p.x,p.y+22,0.38f+heat[i]*0.66f) {
            for(j in 0..4) {
                val a=(clock*0.69f+j*0.2f)%1
                dot(a*37+sin(clock+j)*13,-95-137*a,12+22*a,0x503e35,((1-a)*118).toInt())
            }
            dot(0,-33,87,0xff792d,55)
            for(j in -2..2) {
                val tip=-88+23*cos(clock*8+j*3)
                poly(RED,j*19-26,0,j*22+11,tip,j*19+18,-2)
                oval(j*19,-17,23,27,0xff8a30)
                poly(GOLD,j*16-18,1,j*19+8,tip*0.71f,j*16+20,0)
            }
            oval(0,-7,41,19,0xffda73)
        }
        if(step==2) meter(Spot(p.x,p.y+53),1-heat[i])
    }
    val end=if(step>0) hydrant else if(grabbed>=0) pointer else coupling
    for(width in listOf(26,17)) {
        val tint=if(width==26) 0x744426 else 0xf7b953
        line(end.x,end.y,334,515,width,tint)
        line(334,515,531,516,width,tint)
        line(531,516,hand.x,hand.y,width,tint)
    }

    at(175,454) {
        shadow(63)
        box(-38,-144,76,144,19,RUST);box(-51,-25,102,22,8,0x903d29)
        box(-51,-86,102,23,5,RED);dot(0,-54,32,HONEY);dot(0,-54,22,INK)
    }
    if(step==0) {
        guideLine(end,hydrant)
        dot(end.x,end.y,32,WALNUT);ring(end.x,end.y,25,10,HONEY)
        glint(end,s,42)
    }
    if(step==1) at(valve.x,valve.y) {
        dot(0,0,88,0xffedbb,207)
        at(0,0,angle=fraction*275) {
            for(i in 0..4) at(0,0,angle=i*72f) { line(0,0,0,-60,12,RUST) }
            ring(0,0,64,15,RUST);dot(0,0,16,HONEY);dot(0,-64,13,GOLD)
        }
        poly(MARINE,61,-65,88,-24,48,-34)
        meter(Spot(0f,112f),fraction)
    }
    val nozzle=hand
    val aim=if(held && step==2) pointer else Spot(692f,291f)
    at(nozzle.x,nozzle.y,angle=atan2(aim.y-nozzle.y,aim.x-nozzle.x)*180/PI.toFloat()) {
        box(-27,-11,65,22,4,INK);box(21,-15,20,30,4,HONEY)
    }
    if(step==2 && held) {
        for(i in 0..36) {
            val a=(i/37f+clock*2.4f)%1
            val x=nozzle.x+(aim.x-nozzle.x)*a
            val y=nozzle.y+(aim.y-nozzle.y)*a-sin(a*PI)*49
            dot(x,y,10,0x66daf5,216);dot(x,y-5,4,WHITE,193)
        }
        for(i in 0..12) dot(aim.x+cos(i*3f+clock)*31,aim.y+sin(clock*8+i)*29,6,WHITE,203)
    }
}

private fun PierArt.crossingScene(w:Wilderness,s:ShiftPlay)=with(s) {
    for(i in 0..7) box(420,203+i*27,160,16,2,CREAM)
    for(p in stops) line(p.x,p.y-49,p.x,p.y+49,11,WHITE)
    if(step!=1) guideLine(conePickup,coneDrop)
    for(i in cones.indices) {
        val onRoad=step==1 || step==0 && piece>i || step==2 && i<2-piece
        val p=if(step!=1 && grabbed>=0 && coneIndex==i) pointer else if(onRoad) stops[i] else cones[i]
        at(p.x,p.y) {
            shadow(34)
            box(-34,16,68,13,3,INK);poly(0xe86b24,-27,16,0,-57,27,16)
            box(-13,-18,26,13,2,CREAM)
        }
        if(step!=1 && i==coneIndex) glint(p,s,46)
    }
    val y=if(step==2) 134f else walkerY

    for(i in 0..1) at(476+i*72,y+21*i,0.9f) {
        person(w.bay.streets.residents[4+i],clock,strolling=step==1 && held)
    }
    if(step==1) { glint(walker,s,74);guideLine(walker,Spot(500f,142f)) }
}

private fun PierArt.clinicScene(w:Wilderness,s:ShiftPlay)=with(s) {
    box(38,64,284,173,18,0x416556);box(49,76,262,150,9,0x173c39)
    for(i in 0..21) {
        fun beat(a:Int)=150+if(a%7==1) 24f else if(a%7==2) -49f else sin(clock*3+a)*7
        line(60+i*11,beat(i),71+i*11,beat(i+1),4,0x84e4a6)
    }
    box(336,115,610,358,32,0x557878);box(331,101,620,354,32,CREAM)
    box(351,124,204,308,29,WHITE)
    val patient=w.bay.streets.residents[3]
    val skin=patient.complexion
    if(step==0) {
        at(762,277,3.15f,-90f) { person(patient,clock,posed=true) }
        box(659,137,273,281,17,0x669a9a)
        for(i in 0..6) line(681+i*37,152,681+i*37,401,5,0x81b9af)
        line(594,364,663,371,38,skin)
        line(631,364,649,370,45,CREAM)
    } else {
        box(345,115,586,325,27,0x659990)
        for(i in 0..10) line(361+i*55,147,361+i*55,402,5,0x81b9af)
        at(420,215,0.86f) { person(patient,clock,posed=true) }
        line(395,346,797,360,81,skin)
        line(389,346,487,351,105,patient.shirt)
        oval(821,355,48,47,skin)
        for(i in 0..3) line(836,327+i*19,896-abs(i-1)*9,327+i*19,15,skin)
        line(800,327,839,287,24,skin)
    }

    when(step) {
        0 -> {
            val p=if(grabbed>=0) pointer else clinicTool
            val tip=if(w.duty===s) site.here(Spot(w.pos.x+43,w.pos.y-68)) else Spot(215f,232f)
            line(tip.x,tip.y,p.x,p.y,9,MARINE)
            dot(p.x,p.y,39,INK);dot(p.x,p.y,30,0xadcccf);ring(p.x,p.y,27,5,WHITE)
            at(heart.x,heart.y,1f+sin(clock*7)*0.12f) { heart(RED) }
            glint(p,s,50);meter(Spot(heart.x,heart.y-78),fraction)
        }
        1 -> {
            val x=if(grabbed<0) 553f else scanX
            box(x-88,215,176,222,15,INK);box(x-75,228,150,195,12,0x346080)
            for(i in listOf(-1,1)) line(x-72,346+i*14,x+71,346+i*14,14,0xafe5e9)
            if(abs(x-crackX)<62) at(crackX,345) {
                poly(0x183545,-5,-33,-14,6,3,0,-8,33,14,-10,0,-7)
            }
            meter(Spot(x,173f),fraction)
            if(grabbed<0) guideLine(Spot(550f,266f),Spot(818f,266f))
        }
        else -> {
            val p=if(grabbed>=0) pointer else if(piece==0) clinicTool else Spot(wrap.x-38,726f-wrap.y)
            for(i in 0 until piece) {
                val x=641+i*38
                line(x-6,319,x+7,394,42,CREAM)
                line(x-9,333,x+3,378,4,0xd7c9a0)
            }
            guideLine(p,wrap)
            dot(p.x,p.y,36,CREAM);ring(p.x,p.y,21,9,0xc99b67)
            glint(wrap,s,27)
        }
    }
}

private fun PierArt.trail(route:List<Spot>,width:Int,road:Boolean) {
    for(i in 0..1) for(j in 1..route.lastIndex) {
        val a=route[j-1];val b=route[j]
        line(a.x,a.y,b.x,b.y,width-14*i,if(i==0) 0xe8cca2 else if(road) 0x696865 else 0xb48b57)
        if(i==1) guideLine(a,b)
    }
}
private fun PierArt.rescueScene(w:Wilderness,s:ShiftPlay)=with(s) {
    if(step==2) trail(path,111,false)

    at(864,198) {
        shadow(113)
        box(-97,-107,194,115,17,CREAM);box(29,-83,59,57,8,TEAL)
        for(i in listOf(-1,1)) { dot(i*65,5,21,INK);dot(i*65,5,10,WHITE) }
        line(-61,-49,-15,-49,13,RED);line(-38,-72,-38,-27,13,RED)
        box(-53,-119,53,15,6,RED)
    }
    val p=if(step==0) { if(grabbed>=0) pointer else cot } else trolley
    at(p.x,p.y) {
        shadow(129)
        box(-122,-60,244,120,15,INK);box(-114,-53,228,106,10,HONEY)
        for(i in listOf(-1,1)) line(-135,i*60,135,i*60,10,CREAM)
    }
    val rider=if(step==0) hiker else p
    at(rider.x+77,rider.y,1.38f,-90f) { person(w.bay.streets.residents[4],clock,working=true) }
    if(step==0) { guideLine(p,hiker);glint(p,s,73) }
    else {
        for(i in 0 until if(step==2) 2 else piece) {
            val x=p.x-52+104*i
            line(x,p.y-58,x,p.y+58,16,TEAL);box(x-12,p.y-9,24,18,4,CREAM)
        }
        if(step==1) {
            val at=Spot(strapX,312f)
            val to=Spot(strapX,438f)
            val end=if(grabbed>=0) pointer else at
            guideLine(at,to);line(at.x,at.y,end.x,end.y,15,TEAL)
            dot(end.x,end.y,18,GOLD);ring(to.x,to.y,16,7,MARINE);glint(end,s,33)
        } else glint(p,s,74)
    }
}

internal fun PierArt.parkItem(i:Int,outline:Boolean=false) {
    val timber=if(outline) CREAM else WALNUT
    val tint=if(outline) WHITE else HONEY
    when(i) {
        0 -> {
            for(k in listOf(-1,1)) line(k*39,29,k*39,-22,11,timber)
            for(y in -2..0) box(-56,y*18,112,14,4,tint)
        }
        1 -> {
            box(-33,-17,66,54,9,timber)
            for(j in -1..1) {
                line(0,-12,j*28,-43+abs(j)*11,8,if(outline) WHITE else LEAF)
                dot(j*28,-43+abs(j)*11,14,if(outline) WHITE else RED);dot(j*28,-43+abs(j)*11,6,tint)
            }
        }
        else -> {
            line(0,40,0,-33,12,timber)
            box(-28,-65,56,53,11,tint);box(-19,-57,38,36,5,CREAM)
            poly(timber,-39,-62,0,-96,39,-62)
        }
    }
}

private fun PierArt.projectScene(w:Wilderness,s:ShiftPlay)=with(s) {
    if(step!=1) {
        box(217,75,754,480,30,WALNUT)
        for(i in 0..5) box(222,81+i*77,744,75,9,if(i%2==0) 0xc8905a else 0xd19c68)
    }
    when(step) {
        0 -> {
            box(255,121,220,219,18,CREAM)
            text("ORDER  ${piece+1} / 3",365,165,24,WALNUT)
            at(365,260) { parkItem(required) }
            at(708,236) {
                box(-119,-98,238,194,12,WALNUT);box(-101,-82,202,161,8,0x513329)
                for(j in 0..2) box(-120,5+j*31,240,28,5,0xe2a458)
                for(j in 0 until piece) star(j*54-55,48,23,CREAM)
            }
        }
        1 -> {
            oval(578,227,369,107,LEAF)
            line(259,291,884,193,45,0xe9cc93)
            for((i,p) in park.withIndex()) at(p.x,p.y) {
                parkItem(i,i>=piece)
                if(i==piece) glint(Spot(0f,0f),s,72)
            }
        }
        else -> {
            box(253,114,618,375,11,CREAM)
            text("OLD MILL PARK",558,183,33,MARINE)
            line(314,417,817,417,5,0x997d60)
            for(i in 1..signature.lastIndex) guideLine(signature[i-1],signature[i])
            if(grabbed<0) glint(signature.first(),s,28)
            for(i in 1 until ink.size) line(ink[i-1].x,ink[i-1].y,ink[i].x,ink[i].y,7,INK)
            if(grabbed>=0) at(pointer.x,pointer.y,angle=27f) {
                poly(WALNUT,0,0,-9,-25,9,-25);box(-9,-132,18,108,3,HONEY)
            }
        }
    }
    if(step<2) for((i,p) in supplies.withIndex()) {
        if(step==1 && material(i)<piece) continue
        val pt=if(grabbed==i) pointer else p
        at(pt.x,pt.y) { shadow(61);parkItem(material(i)) }
    }
}

private fun PierArt.deliveryScene(w:Wilderness,s:ShiftPlay)=with(s) {
    if(step==0) {
        box(197,376,642,142,14,WALNUT)
        for(i in 0..3) box(201,381+i*34,634,31,4,0xb78959)
        at(701,270) {
            shadow(181)
            box(-172,-123,344,149,20,HONEY);box(-156,-105,92,64,7,TEAL)
            box(-40,-106,197,121,5,WALNUT)
            for(i in listOf(-126,124)) { dot(i,21,33,INK);dot(i,21,17,CREAM) }
            text("${parcel+1}",58,-28,56,CREAM)
        }
        for((i,p) in supplies.withIndex()) {
            val pt=if(i==grabbed) pointer else p
            at(pt.x,pt.y) { parcel(i) }
        }
    } else {
        if(driving) {
            val dest=road[piece+1]
            guideLine(van,dest)
            glint(dest,s,37)
            if(piece+2<road.size) guideLine(dest,road[piece+2])
            at(van.x,van.y,0.99f) { car(Ride.TRUCK,steering,w.duty===s,w.bay.moss,clock) }
            glint(van,s,83)
        } else {
            at(dropOff.x,dropOff.y,1.5f) { car(Ride.TRUCK,180f,false,false,clock) }
            val box=if(grabbed<0) dropOff else pointer
            box(765,207,133,49,7,MARINE)
            text("${parcel+1}",832,244,38,CREAM)
            guideLine(box,doorstep)
            at(box.x,box.y,0.89f) { parcel(parcel) }
        }
    }
}

private fun PierArt.fieldBird(i:Int,t:Float) {
    val tone=listOf(0xffbc2c,0x2680aa,0x955135)[i]
    poly(WALNUT,-26,-5,-59,-28,-62,-8,-27,6)
    oval(0,0,37,24,tone);oval(3,10,26,12,CREAM)
    dot(25,-17,21,tone)
    poly(if(i==1) INK else 0xe57725,41,-20,if(i==1) 89 else 62,-12,41,-9)
    dot(28,-20,8,WHITE);dot(31,-21,5,INK)
    at(0,-4,angle=45*sin(t*8+i)) { oval(-21,-3,28,13,if(i==0) INK else if(i==1) 0x114f6f else WALNUT) }
}

private fun PierArt.photoScene(w:Wilderness,s:ShiftPlay)=with(s) {
    for(i in 0..2) {
        val b=bird(i)
        oval(b.x,496,45,9,0x1d5458,107)
        at(b.x,b.y,1.03f,6*sin(clock*5+i)) { fieldBird(i,clock) }
    }
    val camera=if(w.duty===s) site.here(Spot(w.pos.x+48,w.pos.y-100)) else Spot(164f,347f)
    at(camera.x,camera.y) { box(-32,-23,68,45,9,INK);dot(18,0,21,0x314e55);dot(18,0,13,0x94d4cc) }
    box(39,59,184,153,13,CREAM)
    at(115,122,0.96f) { fieldBird(subject,0f) }
    text(birds[subject],132,188,22,MARINE)
    val center=if(held) frame else Spot(500f,334f)
    at(center.x,center.y) {
        val col=if(fraction>=0.95f) 0xa1ff81 else CREAM
        for(i in listOf(-1,1)) for(j in listOf(-1,1)) {
            line(i*117,j*85,i*79,j*85,8,col);line(i*117,j*85,i*117,j*49,8,col)
        }
        ring(0,0,35,3,col,193)
        meter(Spot(0f,-104f),fraction)
    }
    if(flash>0) ring(center.x,center.y,134-86*flash,6,WHITE)
}

private fun PierArt.portScene(w:Wilderness,s:ShiftPlay)=with(s) {
    box(104,465,423,58,6,WALNUT)
    for(i in 2..8) box(i*54,463,52,43,5,0xbf8155)
    poly(INK,630,442,1059,442,979,531,673,531)
    box(630,432,416,17,5,RED)
    for(i in 0..4) dot(704+i*67,481,13,CREAM)
    box(533,280,80,234,4,INK)
    for(i in 0..4) poly(HONEY,533,320+i*41,613,279+i*41,613,304+i*41,533,345+i*41)
    box(41,54,919,29,5,HONEY);box(51,76,28,348,6,HONEY)

    line(hook.x,71,hook.x,hook.y,6,INK)
    box(hook.x-40,56,80,37,7,WALNUT)
    ring(hook.x,hook.y,12,8,INK)
    for(i in 0..2) {
        val p=when {
            i<step -> Spot(708f+i*103,392f)
            i==step && loaded -> cargo
            else -> Spot(201f+i*118,421f)
        }
        at(p.x,p.y) { parcel(i) }
    }
    if(!loaded) {
        glint(crate,s,63)
        if(fraction>0f) meter(Spot(crate.x,crate.y-86),fraction)
    } else if(!clear) guideLine(hook,Spot(hook.x,135f))
    val signal=if(clear && cargo.distance(deck)<51) 0x7aff77 else CREAM
    at(deck.x,deck.y) {
        for(i in listOf(-1,1)) {
            line(i*45,-39,i*45,39,5,signal);line(-45,i*39,45,i*39,5,signal)
        }
        if(!loaded || cargo.distance(deck)>60) text("${step+1}",0,10,33,signal)
    }
}

internal fun PierArt.shiftProps(w:Wilderness,s:ShiftPlay) {
    if(s.complete) return
    when(s.role) {
        Shift.FIRE -> fireScene(w,s)
        Shift.POLICE -> crossingScene(w,s)
        Shift.DOCTOR -> clinicScene(w,s)
        Shift.MEDIC -> rescueScene(w,s)
        Shift.EXEC -> projectScene(w,s)
        Shift.COURIER -> deliveryScene(w,s)
        Shift.PHOTO -> photoScene(w,s)
        Shift.CRANE -> portScene(w,s)
    }
    if(!s.driving && s.flash>0) for(i in 0..6) {
        val a=i*0.8976f
        val radius=156-138*s.flash
        star(s.pointer.x+cos(a)*radius,s.pointer.y+sin(a)*radius,18*s.flash,CREAM,4)
    }
}
