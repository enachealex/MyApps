package com.family.kidview.pier

import kotlin.math.*

internal fun PierArt.person(person: Citizen, t: Float, working: Boolean=false,posed:Boolean=false,strolling:Boolean=false,talking:Boolean=false) {
    val step=if(strolling) sin(t*8) else if(person.walking && !working && !posed) sin(person.gait) else 0f
    val skin=person.complexion
    val color=person.shirt
    val hair=person.hair
    val role=person.work.ordinal
    val excited=person.visiting || posed || talking
    shadow(32)
    at(0,-2-abs(step)*3) {
        c.scale(0.88f+(role*3%5)*0.074f,0.94f+(role*2%7)*0.047f)
        if(!working && !posed && !strolling) c.scale(person.face.toFloat(),1f)
        for(s in -1..1 step 2) {
            val foot=s*(12+step*9)
            line(s*11,-32,foot,-6,15,0x344365)
            oval(foot+2,-4,12,6,INK)
            line(foot-6,-2,foot+10,-2,3,CREAM)
            at(s*22,-52,angle=if(excited && s==1) -134f+18*sin(t*6) else -s*12+step*s*21) {
                line(0,0,0,24,14,skin)
                line(0,-2,0,11,17,color)
                dot(0,25,8,skin)
            }
        }
        box(-23,-65,46,46,11,color)
        when(role%5) {
            0 -> { box(-22,-53,44,33,5,0x3a5c68);for(s in listOf(-1,1)) line(s*13,-63,s*11,-45,7,0x3a5c68) }
            1 -> for(i in 0..2) line(-20,-33-i*10,20,-33-i*10,5,CREAM)
            2 -> { poly(CREAM,-14,-62,12,-62,0,-31);line(0,-59,0,-38,6,RED) }
            3 -> { line(-18,-60,18,-25,8,0x774632);box(3,-40,26,23,4,0xd58539) }
            else -> { line(-20,-29,20,-29,6,GOLD); star(10,-45,8,CREAM) }
        }
        at(0,-80+sin(t*3+person.style)*1.7f) {
            if(person.style==1) for(s in listOf(-1,1)) dot(s*21,-13,15,hair)
            if(person.style==2) box(-32,-30,64,58,21,hair)
            for(s in -1..1 step 2) dot(28*s,4,8,skin)
            box(-29,-26,58,51,24,skin)
            oval(-3,-20,31,14,hair)
            oval(-23,-11,10,16,hair)
            if(person.style==3) for(i in -2..2) dot(i*12,-25,11,hair)
            if(person.style==0) {
                oval(-1,-25,32,17,color)
                box(-33,-23,76,10,5,INK)
                star(-3,-30,9,GOLD)
            }
            when(role) {
                1,9 -> { oval(0,-29,34,19,color);box(-34,-27,68,14,6,CREAM);dot(2,-49,10,color) }
                2,7 -> { box(-32,-40,64,21,9,CREAM);box(-40,-25,80,8,4,INK) }
                5,10 -> { oval(0,-21,51,9,0xe49643);box(-24,-51,48,28,12,0xf6c75a);box(-24,-32,48,7,2,RED) }
                6,13 -> { box(-23,12,46,21,11,hair);dot(17,-33,16,hair) }
                14 -> for(i in 0..4) dot(-30+i*13,-32-i%2*6,15,0xdfdfd0)
            }
            for(s in -1..1 step 2) {
                val x=3+12*s
                if((t+person.style)%4.2f<0.14f) line(x-3,2,x+3,2,3,INK)
                else {
                    oval(x,2,4,6,INK)
                    dot(x-1,0,1.8f,WHITE)
                }
                if(person.style==2) ring(x,2,11,3,INK)
                oval(3+s*18,10,5,3,0xee8d76)
            }
            if(talking) {
                val jaw=2+abs(sin(t*11))*4
                oval(3,15,7,jaw,INK)
                if(jaw>4) oval(3,17,4,2,RED)
            } else if(excited) { oval(3,15,8,6,INK);oval(3,18,5,3,RED) }
            else if(person.walking) oval(4,15,4,4,INK)
            else { line(-3,13,3,16,3,INK); line(3,16,9,12,3,INK) }
        }
        if(working) {
            box(-16,-49,30,28,3,CREAM)
            line(-9,-42,9,-42,4,TEAL)
            line(-9,-34,6,-34,4,TEAL)
        }
    }
}

internal fun PierArt.streetTraffic(bay: BayGame,halfWidth: Float,halfHeight: Float) {
    val p=bay.player
    for(lane in bay.streets.vehicles) {
        val spot=lane.pos
        if(abs(spot.x-p.x)>halfWidth+450 || abs(spot.y-p.y)>halfHeight+380) continue
        at(spot.x,spot.y,angle=lane.angle) {
            val color=when(lane.style) {
                0->0x4c8adc
                1->0xea7542
                2->0xf7f2dc
                3->0xa26ed3
                4->0x48ab86
                5->0xe25466
                else->0xffbf3c
            }
            val size=if(lane.bus) 86 else 60
            if(bay.evening) for(y in listOf(-17,17)) oval(size+44,y,62,22,GOLD,51)
            box(-size, -27,2*size,67,18,INK,75)
            for(s in -1..1 step 2) for(k in -1..1 step 2)
                box(k*(size-25)-12,s*32-6,24,12,6,INK)
            box(-size,-33,2*size,66,18,INK)
            box(-size+3,-30,2*size-6,60,15,color)
            box(-size+19,-27,2*size-35,54,11,0x254765)
            box(size-36,-21,16,42,6,0x61abc2)
            line(size-33,-14,size-24,0,3,WHITE,145)
            if(lane.bus) {
                box(-size+18,-20,116,40,7,CREAM)
                for(i in -2..2) for(s in listOf(-1,1)) box(21*i-20,s*24-4,15,8,2,0x74aabd)
                for(i in -1..1) box(31*i-18,-12,16,24,3,0xe9b75e)
            } else {
                box(-29,-21,48,42,9,color)
                if(lane.style==1) box(-12,-14,9,28,4,CREAM)
            }
            for(s in listOf(-1,1)) {
                dot(size-9,17*s,6,CREAM)
                dot(-size+8,17*s,5,if(lane.braking) 0xff2121 else 0xbb4438)
                if(lane.braking) dot(-size+8,17*s,12,RED,72)
            }
        }
    }
    for(person in bay.streets.residents) {
        if(person.visiting || !person.outside || abs(person.pos.x-p.x)>halfWidth+420 || abs(person.pos.y-p.y)>halfHeight+380) continue
        at(person.pos.x,person.pos.y,0.91f) {
            val neighbor=bay.town[person.work]
            person(person,bay.time,talking=(bay.play as? Speech)?.neighbor===neighbor)
            val line=bay.town.bubble(neighbor)
            if(person.pos.distance(p)<470 && bay.speaker?.neighbor!==neighbor) at(0,-148) {
                plaque(line ?: person.name,line!=null,TEAL)
                if(line==null) at(0,-55+3*sin(bay.time*3)) { relationship(neighbor,bay.town) }
            }
        }
    }
}

internal fun PierArt.relationship(n:Neighbor,town:Town) {
    val ready=n.step==QuestStep.RETURN || n.step==QuestStep.THANKS || town.forRecipient(n)!=null ||
        town.chats[n].beat==Beat.REPORT || town.chats.invitation(n)!=null
    if(ready || n.step==QuestStep.OFFER || n.step==QuestStep.FOLLOW_UP) {
        dot(0,0,23,INK)
        dot(0,0,19,if(ready) 0x46e3b6 else GOLD)
        text(if(ready) "✓" else "!",0,11,31,INK)
    } else if(n.hearts>0) { dot(0,0,23,CREAM); heart(0xe1526e) }
}

internal fun PierArt.signal(place:Place,t:Float) {
    for(s in listOf(-1,1)) {
        val horizontal=s<0
        val go=Traffic.green(t,place.col,place.row,horizontal)
        at(344+115*s,if(horizontal) 114 else -112) {
            shadow(18)
            box(-5,-62,10,66,4,INK)
            box(-17,-104,34,64,10,0x203446)
            dot(0,-87,11,if(go) 0x723e44 else 0xff6356)
            dot(0,-58,11,if(go) 0x64fa96 else 0x365350)
            dot(0,if(go) -58 else -87,19,if(go) 0xaafe9c else RED,69)
        }
    }
}

internal fun PierArt.blockDetails(place: Place) {
    // Sidewalks connect the residential paths to the striped crossings.
    for(s in listOf(-1,1)) {
        val y=if(s>0) 110 else -161
        for(i in -9..9) {
            val x=i*80
            if(abs(x-344)<132 || x< -590 && place.col==0 || x>537 && place.col==4) continue
            box(x-39,y,76,47,6,0xfff0d3,155)
        }
    }
    if(!place.east) return
    val color=Gear.byDistrict.getValue(place).color
    for(x in listOf(-671,679)) {
        at(x,272) {
            box(-33,-59,66,81,13,0xc07d47)
            for(i in -1..1) {
                dot(13*i,-55+10*abs(i),29,0x278d61)
                dot(16*i,-51,8,if(i==0) GOLD else CREAM)
            }
        }
    }
    for(i in -2..2) {
        val x=i*48-468
        box(x,299,45,14,4,0xe8b781)
        box(x+18,292,9,43,3,0x9f5736)
    }
    if(place==Place.YARD) for(i in 0..3) {
        val x=-662+i*78
        box(x,-448,74,57,5,if(i%2==0) color else TEAL)
        for(j in 1..4) line(x+j*14,-439,x+j*14,-401,5,WHITE,100)
    }
    if(place==Place.CLOCK || place==Place.BLOOM) for(i in -5..5) at(i*48,-442+32*cos(i*0.31f)) {
        line(-26,-2,26,2,4,INK)
        poly(if(i%2==0) color else GOLD,-18,0,18,0,0,28)
    }
    if(place==Place.KITE) for(i in 0..2) {
        val x=-632+i*143
        line(x,-326,x+28,-426,3,INK)
        poly(if(i%2==0) RED else GOLD,x+8,-434,x+29,-466,x+52,-438,x+29,-412)
    }
}
