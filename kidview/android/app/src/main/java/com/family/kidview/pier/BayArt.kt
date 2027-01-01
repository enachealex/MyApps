package com.family.kidview.pier

import kotlin.math.*

// Moss's body and animated poses live in WoodlandArt.

internal fun PierArt.car(ride: Ride, angle: Float, driver: Boolean, moss: Boolean, t: Float,passenger:Citizen?=null) {
    oval(0,8,62,39,0x152642,49)
    at(0,0,angle=angle) {
        val color = ride.color
        for (x in listOf(-39,36)) for (y in listOf(-34,34)) {
            box(x-15,y-8,30,16,5,INK)
            box(x-10,y-6,21,4,2,0x51657b)
        }
        box(-68,-36,137,72,20,0x1b344d)
        box(-65,-33,131,66,17,color)
        line(-49,-27,43,-27,3,WHITE,125)
        for (s in -1..1 step 2) {
            box(51,s*19-7,12,14,4,CREAM)
            box(-63,s*19-6,7,12,3,RED)
            box(17,s*36-4,12,8,4,color)
        }
        box(-32,-29,69,58,16,INK)
        box(-30,-26,65,52,13,0x5c9ba8)
        line(18,-21,29,-10,4,WHITE,135)
        if (ride == Ride.TRUCK) {
            box(-58,-28,52,56,6,0x913843)
            for (i in -2..2) line(-53,i*10,-12,i*10,4,0xc64a51)
        } else {
            box(-26,-26,31,52,8,color)
            if (ride == Ride.RACER) {
                box(-61,-37,11,74,4,INK)
                for (s in -1..1 step 2) line(-49,s*8,58,s*8,8,WHITE)
            }
        }
        if (driver) {
            if(passenger!=null) {
                box(-17,-35,55,70,15,INK)
                // Clip to the second window so the passenger's face stays clear of the driver.
                at(11,18,0.44f,-angle) {
                    c.clipRect(-40f,-39f,40f,39f)
                    at(0,82) { person(passenger,t,posed=true) }
                }
            }
            val y=if(passenger==null) 0 else -15
            dot(11,y,if(passenger==null) 22 else 15,INK)
            at(11,y,if(passenger==null) 0.48f else 0.38f,90f) {
                if (moss) {
                    dot(0,0,36,0x804326)
                    oval(3,7,29,21,0xe9ac72)
                    for (s in -1..1 step 2) dot(s*11,6,6,INK)
                    poly(0x9b542d,-19,-29,-12,-45,0,-35,14,-41,18,-26)
                    oval(1,14,7,4,0x382422)
                } else at(0,28,0.8f) { pip(t,0f,false,1f,null,false,false) }
            }
        } else {
            box(-19,-25,26,50,7,color)
            star(-6,0,10,CREAM)
        }
    }
}

internal fun PierArt.coin() {
    dot(0,2,15,0xbd6c13)
    dot(0,0,15,0xffd85a)
    ring(0,0,11,2,0xf19621)
    star(0,0,9,CREAM)
}

internal fun PierArt.friend(t: Float, color: Int, cap: Boolean) {
    shadow(26)
    for (s in -1..1 step 2) {
        oval(s*11,-6,10,6,0x8c543f)
        oval(s*12,-58,7,19,0xffefc5)
        oval(s*12,-58,4,14,0xffada1)
    }
    at(0,-23+sin(t*4)*2) {
        oval(0,6,20,15,color)
        oval(0,-15,25,21,0xffefce)
        for (s in -1..1 step 2) {
            dot(s*9,-15,4,INK)
            oval(s*15,-9,4,2,0xf89e91)
        }
        dot(0,-10,3,0x87495b)
        if (cap) {
            box(-22,-38,44,14,7,color)
            box(-24,-27,56,5,3,INK)
        }
    }
}

internal fun PierArt.tree(snow: Boolean, apple: Boolean = false) {
    shadow(43)
    box(-10,-78,20,80,4,0x764534)
    box(-9,-69,8,61,3,0xa66937)
    if (apple) {
        for (s in -1..1) dot(29*s,-74+14*abs(s),38,0x387b49)
        dot(0,-97,46,0x4b9e4b)
        dot(-24,-85,30,0x75bf50)
        for (i in -2..2) {
            val x = i*23
            val y = -72-((i+3)*23)%49
            dot(x,y,10,RED)
            dot(x-3,y-4,3,CREAM)
        }
    } else {
for(i in 0..3) {
            val w=76-i*14
            val y=-33-i*33
            val x=if(i%2==0) -4 else 4
            val light=when(i){0 -> 0x32684b;1 -> 0x428254;2 -> 0x559858;else -> 0x72a855}
            at(x,y) {
                poly(0x224e41,-w,0,-w*0.5f,-35,1,-80,w-8,-14,w,1,w*0.45f,-4,15,12,-7,3,-39,9,-31,-3)
                poly(if(snow) 0xd9ebe6 else light,-w,-6,1,-86,12,-44,w-13,-12,w*0.43f,-17,15,-6,-10,-15,-44,1,-31,-12)
                poly(if(snow) WHITE else 0x89b55b,-w+8,-13,1,-86,-11,-44,-34,-32,-23,-33)
            }
        }
    }
}

internal fun PierArt.cabin(level: Int, roof: Int, evening: Boolean, lanterns: Int) {
    val pane = if (evening) 0xffdf5b else 0xabe7e8
    oval(0,4,154,35,0x1d4936,57)
    box(-108,-155,216,160,9,0x85462e)
    for (i in 0..8) box(-110,-149+i*16,220,14,4,if (i%2==0) 0xc47a45 else 0xe39c57)
    box(63,-213,32,78,4,0x95534a)
    box(58,-217,42,15,4,0xffdbab)
    poly(0x533446,-139,-110,0,-230,139,-110)
    poly(roof,-133,-119,0,-233,133,-119)
    line(-131,-119,0,-233,9,CREAM)
    line(0,-233,131,-119,9,CREAM)
    for (s in -1..1 step 2) {
        box(s*69-23,-89,46,53,4,CREAM)
        box(s*69-19,-85,38,44,2,pane)
        line(s*69,-85,s*69,-38,4,WHITE)
        line(s*69-19,-62,s*69+19,-62,4,WHITE)
        box(s*69-26,-37,52,10,3,0x874431)
    }
    box(-29,-99,58,100,7,CREAM)
    box(-23,-94,46,95,3,0x147775)
    dot(13,-39,5,GOLD)
    if (level >= 1) {
        box(-131,0,262,27,5,0x8a4d32)
        for (i in 0..2) box(-127,1+i*8,254,6,2,0xf7c586)
        for (s in -1..1 step 2) {
            box(s*110-7,-91,14,100,4,CREAM)
            line(s*104,-10,s*49,-10,9,0xffe2a9)
            dot(s*110,-58,10,GOLD)
        }
        box(-132,-114,264,26,6,roof)
    }
    if (lanterns != 0) {
        for (i in -7..7) {
            val y = -99 - i*i/3
            val x = i*18
            if (i > -7) line(x-18,-99-(i-1)*(i-1)/3,x,y,3,INK)
            if (lanterns and (1 shl (i+7)) != 0) {
                if (evening) dot(x,y+9,23,GOLD,91)
                dot(x,y+9,10,RED)
                dot(x,y+9,7,GOLD)
                dot(x-2,y+7,3,WHITE)
            }
        }
    }
    if (level >= 2) {
        box(-39,-181,78,64,6,CREAM)
        box(-30,-178,60,52,4,pane)
        line(0,-181,0,-120,5,WHITE)
        poly(0x653d47,-54,-179,0,-220,54,-179)
        star(0,-193,12,GOLD)
    } else star(0,-160,24,CREAM)
    if (level >= 3) {
        box(107,-76,85,80,4,0x91e1d2)
        poly(0x51af9d,99,-76,147,-124,200,-76)
        for (i in 0..3) line(109+27*i,-71,109+27*i,0,5,CREAM)
        for (i in 0..2) {
            val x = 123+25*i
            line(x,-10,x,-35,5,0x428341)
            dot(x,-34,11,if(i==1) GOLD else RED)
            dot(x,-35,4,CREAM)
        }
        box(100,-8,99,16,3,0x9c4e40)
    }
}
