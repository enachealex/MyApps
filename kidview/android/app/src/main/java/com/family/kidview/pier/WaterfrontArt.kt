package com.family.kidview.pier

import kotlin.math.*

internal fun PierArt.vessel(b: Boat,t: Float,passenger: BayLife?=null) {
    val fast=b==Boat.CUTTER
    poly(0x1b6287,-94,-47,36,-48,112,0,36,50,-94,48)
    poly(CREAM,-93,-45,39,-45,112,-4,39,43,-93,44)
    poly(b.color,-89,-39,36,-39,96,-3,36,37,-89,37)
    box(-75,-32,111,63,14,0x803f31)
    for(i in -2..2) box(-69,i*11-5,100,10,3,0xe19c54)
    if(fast) {
        box(-9,-37,50,73,10,INK)
        box(-4,-32,41,64,9,0x99dcf2)
        line(13,-30,31,5,4,WHITE)
        box(-105,-19,32,38,6,INK)
    } else {
        line(-28,-57,18,56,8,0x894835)
        line(-25,53,22,-58,8,0x894835)
    }
    star(59,0,14,CREAM)
    if(passenger!=null) {
        at(-29,20,0.52f,90f) {
            if(passenger.bay.moss) moss(t,w=passenger.bay.wild) else pip(t,0f,false,1f,null,false,false,passenger.bay.look)
        }
        passenger.pet?.let { at(-62,14,0.61f,90f) { companion(it,t,passenger.hearts) } }
        passenger.bay.friends.pal?.let { at(-12,34,0.46f,-90f) { person(it.person,t,posed=true) } }
    }
}

internal fun PierArt.waves(t: Float,night: Boolean) {
    box(-650,-700,3700,3050,0,if(night) 0x214367 else 0x1ba8c1)
    for(i in 0..18) {
        val x=(i*593)%2810-300
        val y=(i*317)%1950-200
        oval(x,y,226+i*7,136,if(night) 0x243567 else 0x1fcfc2,87)
    }
    for(i in 0..196) {
        val x=(i*299)%3200-350+9*cos(t*1.5f+i)
        val y=(i*167)%2280-256
        line(x,y,x+18+i%43,y,5,WHITE,78)
    }
}

internal fun PierArt.seascape(l: BayLife) {
    val t=l.time
    val o=l.outing
    waves(t,l.bay.evening)
    for (i in 0..21) {
        val x=(i*317)%2250+75+39*sin(t*0.8f+i)
        val y=(i*467)%1440+85
        oval(x,y,24,9,INK,58)
        line(x-23,y,x-39,y-8,7,INK,56)
        line(x-23,y,x-39,y+8,7,INK,56)
    }
    for (i in 0..28) for(j in 0..1) {
        dot(80+i*80,89+j*1440,8,CREAM)
        if(i<18) dot(70+j*2260,127+i*80,8,CREAM)
    }
    for ((i,p) in Outing.islands.withIndex()) at(p.x,p.y) {
        oval(0,0,158,134,WHITE,72)
        oval(0,0,135,110,CREAM)
        oval(0,0,124,98,0xffd289)
        oval(0,-12,98,74,0x87be69)
        at(-39,0,0.75f) { tree(false) }
        at(37,21,0.96f) { tree(false,true) }
        if(i==1) {
            box(-20,-190,49,211,4,WHITE)
            for(j in 0..2) box(-20,j*64-170,49,32,1,RED)
            box(-31,-230,70,49,4,INK)
            box(-19,-221,46,32,4,GOLD)
            dot(4,-207,57+6*sin(t*4),GOLD,90)
            poly(RED,-41,-228,5,-267,50,-228)
        }
    }
    for(i in 0..9) box(-30+i*32,755,31,119,3,0xca8244)
    for(y in listOf(754,870)) dot(263,y,15,0x8b492d)
    at(210,700) { plaque("Jetty",l.cargo==3) }
    val b=l.buoy
    at(b.x,b.y) {
        ring(0,0,81+sin(t*5)*8,6,GOLD)
        dot(0,0,76,GOLD,74)
        if(l.cargo<3) at(0,sin(t*4)*6) {
            oval(0,5,52,22,RED)
            oval(0,-2,48,18,CREAM)
            lantern(t)
        } else plaque("Dock",true)
    }
    at(o.pos.x,o.pos.y,angle=o.heading) {
        if(o.moving) for(i in 0..17) {
            val u=(i/18f+t*1.1f)%1
            dot(-82-130*u, (if(i%2==0) 1 else -1)*(17+50*u),9+15*u,WHITE,(168*(1-u)).toInt())
        }
        vessel(l.boat,t,l)
    }
}

internal fun PierArt.lantern(t: Float) {
    dot(0,-38,64+4*sin(t*4),GOLD,79)
    box(-19,-74,38,75,8,INK)
    box(-31,-64,62,54,22,RED)
    oval(0,-37,21,27,GOLD)
    star(0,-37,15,CREAM)
}

internal fun PierArt.camp(l: BayLife) {
    val t=l.time
    box(-680,-540,2600,2010,0,0x245e4c)
    oval(601,466,780,570,0x448956)
    oval(640,447,635,386,0x87b959)
    for(i in 0..28) {
        val x=(i*151)%1150
        val y=(i*263)%677+71
        oval(x,y,72,36,0xe5ea80,57)
        for(j in 0..2) dot(x+18*j,y-9*cos(i+j.toFloat()),5,CREAM)
    }
    for(i in -3..15) {
        at(i*100,143+32*sin(i.toFloat())) { tree(false) }
        if(i<1 || i>11) at(i*100,441) { tree(false) }
        at(i*100,942-98*cos(i.toFloat())) { tree(false) }
    }
    if(l.bay.evening) box(-680,-540,2600,2010,0,0x1b2046,132)
    for(i in 0..45) {
        val x=(i*397)%1230+9*cos(t+i)
        val y=(i*73)%800+17*sin(t+i)
        dot(x,y,12,GOLD,62)
        dot(x,y,4,0xfffb92)
    }
    for(s in Room.CAMP.stations) at(s.pos.x,s.pos.y) {
        when(s) {
            Station.TENT -> if(l.tent) {
                oval(0,0,151,40,INK,73)
                poly(0x14878c,-126,0,-37,-154,55,-154,149,0)
                poly(0xffab36,-54,0,55,-154,155,0)
                poly(0x632f37,0,0,55,-116,107,0)
                line(55,-149,55,-71,5,CREAM)
                at(-106,9,0.72f) { lantern(t) }
            } else {
                box(-83,-57,166,62,26,0xffb140)
                for(i in -1..1 step 2) box(i*43-8,-59,16,66,4,0x803f31)
                line(-62,-4,85,-74,8,CREAM)
            }
            Station.HEARTH -> {
                oval(0,0,99,56,0x723e34)
                for(i in 0..10) oval(85*cos(i*0.57f),45*sin(i*0.57f),19,13,0xa3998a)
                if(l.fire) {
                    dot(0,-40,134+4*cos(t*9),GOLD,74)
                    for(i in -2..2) {
                        val h=99-abs(i)*24+sin(t*8+i)*18
                        poly(RED,i*17-18,4,i*21,-h-22,i*17+20,4)
                        oval(i*17,-24,18,h/2,GOLD)
                    }
                    for(i in 0..6) dot(28*cos(i+t),-((i*15+t*35)%124)-43,4,GOLD)
                }
            }
            Station.KIT -> resident(Friend.KIT,t)
            else -> if(!l.gathered(s)) {
                shadow(55)
                for(i in 0..2) at(0,-12-i*23,angle=if(i==1) -12f else 12f) {
                    box(-47,-14,95,28,14,0x864429)
                    dot(34,0,13,0xffbf6d)
                    dot(34,0,7,0xa96236)
                }
            }
        }
    }
    if(l.tent && !l.fire && l.sticks!=7) at(l.outing.owl.x,l.outing.owl.y) {
        val awake=l.outing.awake
        val color=if(awake) RED else CREAM
        dot(0,0,271,color,if(awake) 72 else 30)
        ring(0,0,271,6,color,183)
        at(0,-39+sin(t*5)*8) {
            for(s in -1..1 step 2) at(s*48,-5,angle=s*33*sin(t*7)) { oval(0,0,46,16,0x713c2e) }
            oval(0,0,47,53,0x96503c)
            for(s in -1..1 step 2) {
                dot(s*19,-14,21,CREAM)
                if(awake) dot(s*19,-14,10,INK) else line(s*19-7,-14,s*19+7,-14,5,INK)
            }
            poly(GOLD,-8,-4,8,-4,0,13)
            text(if(awake) "!" else "zzz",0,-70,31,WHITE)
            if(l.outing.alert>0) box(-42,56,84*l.outing.alert,10,4,RED)
        }
    }
}
