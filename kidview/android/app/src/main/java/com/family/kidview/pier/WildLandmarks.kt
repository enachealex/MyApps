package com.family.kidview.pier

import kotlin.math.*

/** The paper map uses the actual landmarks at miniature scale. */
internal fun PierArt.landmark(task:Survey,t:Float,lit:Boolean,land:RangeLand) {
    val wood=0x844631
    val oak=0xd9914f
    val deep=land.ink
    val light=if(lit) GOLD else 0x82a8ad
    shadow(91)
    fun post(x:Int,h:Int) {
        box(x-9,-h,18,h,4,wood)
        box(x-7,-h,7,h-5,3,oak)
    }
    fun roof(y:Int,r:Int) {
        poly(wood,-r,y-3,0,y-48,r,y-3,r,y+8,-r,y+8)
        poly(deep,-r,y-3,0,y-48,r,y-3)
        line(-r,y-3,0,y-48,8,CREAM);line(0,y-48,r,y-3,8,CREAM)
    }
    fun glow(x:Int,y:Int) {
        if(lit) dot(x,y,35+sin(t*3)*4,GOLD,75)
        box(x-14,y-18,28,36,5,INK)
        box(x-10,y-13,20,26,3,light)
        if(lit) box(x-6,y-9,7,16,3,WHITE)
    }
    when(task) {
        Survey.MILL -> {
            poly(wood,-52,0,-32,-100,32,-100,52,0)
            poly(CREAM,-45,-3,-28,-101,28,-101,45,-3)
            box(-12,-32,24,32,9,wood)
            roof(-98,54)
            at(0,-89,angle=if(lit) t*82 else 28f) {
                for(i in 0..3) at(0,0,angle=i*90f) {
                    line(0,0,0,-84,6,wood)
                    poly(deep,1,-26,22,-34,22,-82,1,-82)
                    for(j in 0..2) line(4,-42-15*j,18,-42-15*j,4,CREAM)
                }
                dot(0,0,14,wood);dot(0,0,9,GOLD)
            }
        }
        Survey.BELLS -> {
            for(i in listOf(-47,47)) post(i,120)
            roof(-111,76)
            at(0,-103,angle=if(lit) 14*sin(t*4) else 0f) {
                line(0,0,0,76,6,wood)
                dot(0,65,11,wood)
                oval(0,39,26,29,0xea8a24)
                poly(GOLD,-25,32,22,32,37,59,-37,59)
                line(-35,59,35,59,7,0xb55a25)
                line(-15,30,-20,49,6,CREAM)
            }
        }
        Survey.LAMPS -> for(i in -1..1) {
            val h=if(i==0) 130 else 78
            post(62*i,h)
            glow(62*i,-h)
            poly(deep,62*i-26,-h-14,62*i,-h-40,62*i+26,-h-14)
        }
        Survey.DIG -> {
            oval(0,-31,98,50,0xad7051);oval(0,-35,84,40,0xf4be6c)
            for(i in -2..2) {
                at(i*28,-30-i*i*2,angle=i*16f) {
                    line(-5,-20,5,13,10,CREAM)
                    dot(-5,-20,8,WHITE);dot(5,13,8,WHITE)
                }
            }
            if(!lit) for(i in 1..8) oval((i*33)%128-64,-12-i*31%46,17,11,0xc4773f)
        }
        Survey.PIER -> {
            oval(0,-27,111,42,0x4ba9b8)
            for(i in -3..3) if(lit || i%2!=0) {
                box(i*25-11,-45,23,47,4,wood)
                box(i*25-11,-49,23,44,4,oak)
            }
            for(i in listOf(-86,86)) { post(i,85);oval(i,-85,13,7,CREAM) }
            if(lit) line(-86,-72,86,-72,7,wood)
        }
        Survey.BIRD -> {
            post(0,109)
            box(-38,-117,76,71,6,oak);roof(-110,53)
            dot(0,-83,16,wood)
            if(lit) at(0,-50,0.66f) { gull(t,false,true) }
            else at(65,-79+sin(t*4)*20,0.55f) { gull(t,true,true) }
        }
        Survey.BEES -> {
            for(i in 0..4) box(-53+i*6,-27-18*i,106-i*12,26,13,if(i%2==0) 0xffbd31 else 0xd9861e)
            dot(0,-28,14,wood)
            for(i in 0..2) at(74*sin(t*2+i*2),-92-25*cos(t*4+i)) {
                oval(0,-9,6,9,CREAM);oval(0,0,11,7,GOLD);line(0,-5,0,5,4,INK)
            }
        }
        Survey.BEACON -> {
            poly(CREAM,-47,0,-28,-115,28,-115,47,0)
            poly(RED,-42,-27,-37,-55,37,-55,42,-27)
            box(-12,-30,24,30,10,deep)
            box(-39,-97,78,11,4,deep);glow(0,-115);roof(-134,49)
        }
        Survey.GROVE,Survey.BERRY -> {
            box(-98,-39,196,39,7,wood)
            for(i in -1..1) {
                val x=i*62
                box(x-29,-34,58,29,4,oak)
                if(lit || task==Survey.BERRY) {
                    line(x,-34,x,-92,8,0x235d42)
                    for(side in listOf(-1,1)) oval(x+side*15,-64+side*8,16,10,0x589653)
                    if(task==Survey.BERRY) {
                        for(j in -1..1) dot(x+j*12,-91+j*j*11,12,0xa63f63)
                    } else {
                        for(j in 0..5) dot(x+17*cos(j*1.047f),-99+17*sin(j*1.047f),12,GOLD)
                        dot(x,-99,14,wood)
                    }
                } else oval(x,-40,19,8,0x513627)
            }
        }
        Survey.POST -> {
            post(0,79)
            box(-65,-109,130,67,15,deep)
            box(-42,-90,84,14,7,INK)
            box(-27,-68,54,17,4,CREAM)
            line(54,-57,54,-133,6,wood)
            poly(if(lit) GOLD else RED,54,-130,92,-117,54,-104)
        }
        Survey.WATER -> {
            oval(0,-26,84,39,deep);oval(0,-35,76,31,0x63c7d4)
            box(-19,-114,38,92,8,deep)
            oval(0,-115,49,18,deep);oval(0,-120,38,12,0x86eaf2)
            if(lit) for(i in -2..2) for(j in 0..4) {
                val f=(t*0.9f+j*0.2f)%1
                dot(i*34*f,-119+86*f-54*sin(f*PI).toFloat(),6,WHITE,190)
            }
        }
        Survey.PAINT,Survey.POLISH -> {
            for(i in listOf(-57,57)) post(i,108)
            box(-95,-121,190,96,13,wood)
            box(-89,-115,178,84,8,if(lit) deep else oak)
            for(i in -2..2) {
                val y=if(i%2==0) -55 else -89
                if(i<2) line(i*36,y,(i+1)*36,-144-y,7,CREAM)
                dot(i*36,y,8,if(lit) GOLD else deep)
            }
        }
    }
}
