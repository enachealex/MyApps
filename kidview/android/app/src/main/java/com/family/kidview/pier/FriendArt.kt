package com.family.kidview.pier

import kotlin.math.sin

internal fun PierArt.visitor(bay:BayGame) {
    val friends=bay.friends
    val n=friends.pal ?: return
    val p=n.person.pos
    val l=bay.life
    val chat=bay.town.bubble(n)
    val byFire=friends.camping && l.fire && p.distance(Station.HEARTH.pos)<175
    at(p.x,p.y,0.97f) {
        val sneaky=bay.field.quiet && (l.room==null || l.room==Room.CAMP)
        at(0,0) {
            if(sneaky) c.scale(1f,0.73f)
            person(n.person,l.time,talking=(bay.play as? Speech)?.neighbor===n)
        }
        when {
            byFire -> {
                val y=-116+sin(l.time*3)*6
                line(24,-32,87,y,6,0x704021)
                at(82,y+6,angle=35f) {
                    box(-12,-14,25,29,7,CREAM)
                    box(-11,6,24,8,4,0xf2b165)
                }
            }
            friends.camping && l.tent && !l.fire -> at(4,-39,0.64f) { bundle(false,GOLD) }
            friends.plan==Hangout.HOME && l.room==Room.CABIN ->
                at(0,-37,0.71f) { snack(n.favorite) }
            friends.plan==Hangout.FISH && !friends.complete -> {
                line(-25,-33,-55,-158,5,INK)
                line(-55,-158,-69,-77,2,CREAM)
                dot(-69,-77,9,RED)
                dot(-69,-81,6,WHITE)
            }
        }
        if(bay.speaker?.neighbor!==n) at(0,if(sneaky) -121 else -157,0.86f) {
            plaque(chat ?: "♥ ${n.name}",chat!=null,TEAL)
        }
    }
}

internal fun PierArt.sticker(kind:Hangout,n:Neighbor,earned:Boolean) {
    dot(0,3,59,INK,45)
    dot(0,0,58,if(earned) GOLD else WHITE)
    dot(0,0,51,when(kind) {
        Hangout.HOME -> 0xffdda9
        Hangout.RIDE -> 0xb5df9c
        Hangout.FISH -> 0x9de6f1
        Hangout.CAMP -> 0x405e86
    })
    when(kind) {
        Hangout.HOME -> at(0,27,0.29f) { cabin(0,n.person.shirt,false,0) }
        Hangout.RIDE -> at(0,0,0.59f,-26f) { car(Ride.BUG,0f,false,true,0f) }
        Hangout.FISH -> at(0,0,1.21f,-15f) { fish(0xe97845) }
        Hangout.CAMP -> {
            star(17,-29,11,GOLD)
            star(-29,-19,6,WHITE)
            poly(0xe66a32,-42,23,-14,-24,3,-24,31,23)
            poly(0xffbe44,-26,23,3,-24,41,23)
            poly(INK,-13,23,4,-9,23,23)
            line(-36,24,38,24,5,0xb8e58f)
        }
    }
    if(earned) at(39,38) {
        dot(0,0,22,TEAL)
        line(-10,0,-3,8,6,WHITE)
        line(-3,8,11,-8,6,WHITE)
    }
}
