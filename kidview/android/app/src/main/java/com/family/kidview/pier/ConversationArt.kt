package com.family.kidview.pier

import kotlin.math.*

internal fun PierArt.bundle(paint:Boolean,tint:Int) {
    if(paint) {
        ring(0,-11,24,5,INK)
        box(-24,-14,48,42,6,INK)
        box(-20,-8,40,29,3,tint)
        oval(0,-13,25,8,WHITE)
        oval(0,-13,20,5,tint)
        at(12,-13,angle=30f) {
            line(0,6,0,-25,8,0x875231)
            box(-9,-38,18,18,3,0xc86d33)
            box(-10,-30,20,9,2,0xaac3d9)
        }
        star(0,7,10,CREAM)
    } else {
        for(i in -1..1) at(i*6,i*16,angle=-12f) {
            box(-31,-8,62,16,3,0x884128)
            box(-30,-7,60,10,2,0xe79a54)
            line(-20,-2,6,-2,2,0xffd572)
        }
        line(-18,-21,-8,26,5,INK)
        line(7,-26,17,21,5,INK)
    }
}

/** Emblems share an outline so their silhouettes stay readable in reply buttons and on rooftops. */
internal fun PierArt.landmark(place:Place,tint:Int,t:Float) {
    val shade=if(tint==GOLD) 0xb66622 else 0x19749e
    dot(0,0,49,INK)
    dot(0,0,44,CREAM)
    when(place) {
        Place.HOME,Place.RIDGE,Place.BLOOM -> {
            val snow=place==Place.RIDGE
            repeat(if(snow) 6 else 10) { i ->
                at(0,0,angle=i*(if(snow) 60f else 36f)+26*t) {
                    if(snow) {
                        line(0,0,0,-37,6,shade)
                        for(s in listOf(-1,1)) line(0,-18,11*s,-29,5,tint)
                    } else oval(0,-23,9,17,tint)
                }
            }
            dot(0,0,16,if(place==Place.HOME) 0xa7502d else INK)
            if(place==Place.BLOOM) {
                line(0,0,0,-10,4,CREAM)
                line(0,0,9,3,4,CREAM)
            }
        }
        Place.STARS -> {
            dot(0,0,39,0x434784)
            dot(0,0,26,tint)
            dot(-8,-8,6,shade,90)
            dot(8,9,9,shade,95)
            star(27,-22,8+sin(t*4)*3,WHITE)
        }
        Place.WOODS,Place.CLOCK -> {
            ring(0,0,33,6,shade)
            repeat(8) { at(0,0,angle=it*45f) { line(0,-32,0,-25,4,INK) } }
            if(place==Place.WOODS) {
                poly(RED,-10,2,0,-27,10,2)
                poly(tint,-10,2,0,26,10,2)
            } else {
                dot(0,0,15,tint)
                poly(INK,-8,2,23,-23,8,10)
            }
        }
        Place.POST -> {
            box(-27,-18,54,37,6,tint)
            line(-25,-16,0,3,5,shade)
            line(0,3,25,-16,5,shade)
            at(0,5,0.8f) { heart(RED) }
        }
        Place.FARM -> {
            at(0,4,0.82f) { snack(Food.APPLE) }
            at(0,6,angle=t*75) { star(0,0,17,tint) }
        }
        Place.LAKE -> at(0,0,angle=8*sin(t*3)) { at(0,0,1.06f) { fish(tint) } }
        Place.FERRY -> {
            ring(0,-24,9,6,shade)
            line(0,-13,0,28,9,shade)
            line(-15,-7,15,-7,8,tint)
            for(s in listOf(-1,1)) {
                line(0,28,s*25,10,8,shade)
                poly(tint,s*28,0,s*12,13,s*30,21)
            }
        }
        Place.GARAGE -> {
            ring(0,0,28,15,INK)
            at(0,0,angle=t*54) { star(0,0,31,tint) }
            dot(0,0,7,shade)
        }
        Place.KITE -> {
            for(s in listOf(-1,1)) {
                oval(s*12,-13,10,23,shade)
                oval(s*12,-14,5,17,tint)
            }
            oval(0,11,27,21,shade)
            for(s in listOf(-1,1)) dot(s*10,8,4,WHITE)
            oval(0,15,5,3,tint)
        }
        Place.MOTH -> {
            for(s in listOf(-1,1)) {
                oval(s*18,-8,14+4*sin(t*6),18,tint)
                oval(s*14,15,11,13,shade)
                dot(s*19,-10,6,INK)
            }
            oval(0,0,6,23,INK)
        }
        Place.YARD -> {
            box(-29,-3,58,30,7,0x8d4739)
            line(-28,9,28,9,5,tint)
            at(0,-10+3*sin(t*4),angle=t*14) { star(0,0,25,shade); star(0,0,18,tint) }
        }
        Place.BEACON -> {
            dot(0,0,39,tint)
            at(-2,8,0.77f) { fairIcon(Happening.DUCKS,t) }
        }
    }
}

internal fun PierArt.planArt(bay:BayGame,s:Conversation) {
    val p=s.owner.place
    val t=bay.time
    if(p.point.distance(bay.player)>1900) return
    if(s.hosted) at(p.door.x,p.door.y-61) {
        for(side in listOf(-1,1)) {
            line(side*44,-8,side*145,-46,4,INK)
            for(i in 0..2) at((63+i*33)*side,-16-12*i) {
                poly(if(i==1) RED else s.tint,-14,-3,14,-3,4*sin(t*3+i),22)
            }
        }
    }
    if(s.built) at(p.door.x+102,p.door.y-181,0.92f) {
        landmark(p,s.tint,t)
        star(34,-34,9+3*sin(3*t),WHITE)
    }
    s.thankYou?.let { who ->
        at(p.door.x+99,p.door.y-112,0.9f) {
            val w=who.length*7+31
            for(side in listOf(-1,1)) at(side*w,6) {
                poly(0x8b334a,0,-16,side*26,-16,side*17,0,side*26,16,0,16)
            }
            box(-w,-19,w*2,38,6,0xb22e4d)
            at(-w+18,0,0.49f) { heart(CREAM) }
            text(who,12,7,21,WHITE)
        }
    }
    val q=bay.town.chats.supply(s) ?: return
    at(q.x,q.y) {
        shadow(44)
        at(0,-45+6*sin(3*t)) {
            dot(0,0,52,CREAM)
            ring(0,0,49,6,TEAL)
            bundle(s.beat==Beat.PAINT,s.tint)
            at(0,-80,0.9f) { plaque(s.material ?: "",false,TEAL) }
        }
    }
}
