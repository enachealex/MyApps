package com.family.kidview.pier

import kotlin.math.*

internal fun PierArt.interior(l: BayLife) {
    val r=l.room ?: return
    val home=r==Room.CABIN
    val cafe=r==Room.CAFE
    val bay=l.bay
    val accent=l.outing.employee?.shirt ?: if(home) roofColors[bay.paint] else if(cafe) 0xb14145 else 0x0a8474
    val wall=if(home) 0xffd49b else if(cafe) 0xffdfab else if(r.workplace && r.district.row==0) 0xafdef0 else 0xc6e9c4
    // A cutaway with a raised back wall and a continuous floor, even on tall displays.
    box(-700,-650,2600,2100,0,0x18293e)
    box(-14,4,1228,800,38,0x884438)
    box(0,8,1200,762,27,0x9e5941)
    box(8,19,1184,334,21,wall)
    for(i in 0..23) box(i*49+15,39,23,241,2,WHITE,35)
    for(j in 0..7) for(i in 0..13) {
        val x=15+i*84
        val y=282+j*60
        val color=if(home || r.workplace && r.district.row!=1) {
            if((i*7+j*11)%3==0) 0xe5a368 else 0xf2b877
        } else if((i+j)%2==0) (if(cafe) 0xf6c9b1 else 0xffffe1) else (if(cafe) 0xffecce else 0xc5e4c4)
        box(x,y,83,59,1,color)
        if(home) line(x+9,y+11,x+61,y+11,3,0x99532f,45)
    }
    box(10,256,1180,24,6,0xa95f3e)
    box(8,24,1184,17,5,accent)
    for(i in 0..6) {
        val x=78+i*174
        line(x,40,x,69,5,0x5a403b)
        dot(x,88,41,GOLD,88)
        dot(x,85,16,0xfffbce)
        poly(accent,x-29,84,x-10,59,x+10,59,x+29,84)
    }
    if(r.workplace) return workroom(l)
    if(home) {
        box(284,381,632,194,92,0xb87959)
        box(282,375,632,194,92,accent)
        box(296,389,604,166,82,CREAM)
        box(305,397,586,149,75,accent)
        for(i in -3..3) star(600+i*73,469,if(i==0) 39 else 14,GOLD)
        for(x in listOf(70,274,893,1096)) at(x,699,0.88f) { plant() }
        if(l.chapter==Chapter.DONE) at(552,211) {
            box(-36,-34,72,77,5,0x773d32)
            box(-29,-27,58,63,3,INK)
            star(0,4,25,GOLD)
        }
    } else {
        for(i in -3..3) at(601+i*85,438,0.8f) {
            poly(if(cafe) 0xf8a092 else 0x7dc493,-19,0,0,-12,19,0,0,12)
        }
        if(cafe) for(x in listOf(70,1120)) at(x,675) { plant() }
    }
    val tableColor=if(cafe) 0xab573b else 0x9e623f
    for(s in r.stations) at(s.pos.x,s.pos.y) {
        oval(0,0,103,25,INK,38)
        when(s) {
            Station.BED -> {
                box(-104,-151,211,155,22,0x783b30)
                box(-93,-129,188,126,17,CREAM)
                box(-64,-117,128,42,18,WHITE)
                box(-96,-75,193,70,13,accent)
                line(-91,-62,89,-62,9,0xffd4ad)
                star(0,-36,21,CREAM)
                if(bay.level>=2) for(i in 0..4) {
                    val y=-149+27*i
                    line(-104,y,-55,y,8,0x9d5432)
                    for(x in listOf(-105,-53)) box(x,y,8,30,3,0xbd6c36)
                }
            }
            Station.CLOSET -> {
                box(-83,-154,166,157,9,0x814834)
                for(i in -1..1 step 2) {
                    box(i*37-34,-142,67,132,7,0xb76535)
                    box(i*37-27,-133,53,114,7,0xd98c4e)
                    dot(i*12,-68,6,GOLD)
                }
                at(0,-60,0.76f) { outfit(if(l.hat==0) 1 else l.hat,true) }
            }
            Station.KITCHEN,Station.OVEN -> {
                box(-103,-98,206,101,13,0x285562)
                box(-110,-126,220,54,9,0xe0f3f1)
                for(x in listOf(-53,53)) {
                    oval(x,-101,40,17,INK)
                    oval(x,-101,28,11,RED)
                    oval(x,-102,21,8,INK)
                }
                box(-71,-52,142,43,8,0x102943)
                box(-59,-44,118,27,5,0x458294)
                for(i in -2..2) dot(i*36,-62,8,CREAM)
                box(-89,-145,72,42,12,RED)
                oval(-53,-144,37,10,0xffc880)
                line(-50,-150,-28,-177,7,0x87492d)
            }
            Station.PANTRY -> {
                box(-68,-154,136,158,16,0x006772)
                box(-70,-161,135,154,16,0x7edacb)
                line(-68,-95,63,-95,5,TEAL)
                line(-51,-134,-51,-110,8,WHITE)
                line(-51,-75,-51,-37,8,WHITE)
                at(10,-113,0.58f) { snack(Food.APPLE) }
                if(bay.level>=3) at(91,8,0.81f) { plant() }
            }
            Station.PETS -> {
                oval(0,-25,99,51,0xb74f47)
                oval(0,-35,96,41,0xfe9474)
                oval(0,-32,78,30,0xffd6a6)
                if(l.pet==null) {
                    at(-37,-25,0.87f) { companion(Pet.PUP,l.time,0) }
                    at(36,-29,0.85f) { companion(Pet.CAT,l.time+1,0) }
                } else at(0,-24,0.89f) { companion(if(l.pet==Pet.PUP) Pet.CAT else Pet.PUP,l.time,0) }
                dot(87,4,18,RED)
                line(73,2,101,6,5,WHITE)
            }
            Station.APPLES,Station.BREAD,Station.BERRIES,Station.CHEESE -> {
                box(-109,-147,218,143,12,0x8b4c35)
                for(j in 0..1) {
                    for(i in -1..1) at(64*i,-114+j*65,0.86f) { snack(s.food!!) }
                    box(-114,-92+j*65,228,25,6,0xdf9451)
                    box(-111,-92+j*65,222,6,2,0xffca80)
                }
                box(-46,-36,92,42,9,CREAM)
                at(-23,-17,0.88f) { coin() }
                text(s.food!!.price.toString(),12,-8,25,INK)
            }
            Station.TILL -> {
                counter(tableColor)
                box(-66,-136,106,64,12,0x287a80)
                box(-56,-128,85,38,9,INK)
                text(l.total.toString(),-13,-99,28,0x87ffbe)
                at(58,-102,0.81f) { snack(Food.LOAF) }
            }
            Station.MENU -> {
                box(-101,-158,202,102,7,0x955127)
                box(-94,-150,188,87,5,0x19584e)
                text("MENU",0,-114,29,CREAM)
                for(i in -1..1) line(i*45-14,-90,i*45+14,-90,4,CREAM)
                counter(0xac5853)
                for(i in -1..1) at(i*68,-81,0.79f) { snack(Food.meals[i+1]) }
            }
            Station.TABLE -> {
                for(x in listOf(-93,93)) box(x-29,-80,58,79,16,0x9a492f)
                oval(0,-23,34,39,0x854730)
                oval(0,-53,110,66,0xbf5849)
                oval(0,-65,110,66,CREAM)
                at(0,-62) { snack(Food.MELT) }
                for(sgn in -1..1 step 2) line(sgn*59,-83,sgn*59,-40,6,0x783430)
            }
            Station.PACK -> {
                counter(tableColor)
                box(-47,-138,97,56,6,0xffd180)
                box(-42,-127,87,6,3,0xc68a4f)
                at(0,-93,0.65f) { snack(l.lunchFood) }
            }
            else -> if(s.friend!=null) {
                resident(s.friend,l.time)
                if(s==Station.BO) at(84,-94,0.9f) {
                    dot(0,0,51,WHITE)
                    snack(l.order)
                }
            }
        }
    }
    box(448,706,304,52,13,INK)
    text("EXIT",600,741,26,WHITE)
    for(s in listOf(-1,1)) poly(GOLD,600+s*105,744,600+s*105-13,723,600+s*105+13,723)
}

private fun PierArt.counter(color: Int) {
    box(-116,-83,232,86,13,color)
    for(i in -4..4) box(i*24-8,-62,16,53,4,0xffdf92,75)
    box(-122,-97,244,35,11,0xffc787)
    line(-116,-69,116,-69,5,0x9e5037)
}

internal fun PierArt.plant() {
    box(-22,-39,44,42,9,0xc9673c)
    box(-26,-46,52,15,6,0xf4a059)
    for(i in -1..1) at(i*16,-62,angle=i*42f) {
        oval(0,0,14,31,if(i==0) 0x28985b else 0x79b547)
        line(0,-12,0,15,3,0x19744a)
    }
}
