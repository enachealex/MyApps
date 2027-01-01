package com.family.kidview.pier

import kotlin.math.*

internal fun PierArt.heart(color:Int) {
    dot(-8,-5,10,color)
    dot(8,-5,10,color)
    poly(color,-17,0,0,18,17,0,0,-6)
}

private fun PierArt.duck(t:Float,big:Boolean) {
    val tone=if(big) WHITE else 0xffd543
    oval(-3,13,35,7,0x218692,72)
    at(0,3*sin(t*4)) {
        poly(tone,-17,6,-36,-13,-32,4)
        oval(-3,0,30,18,tone)
        dot(13,-18,21,tone)
        oval(34,-12,13,6,0xff832b)
        dot(19,-20,4,INK)
        oval(-9,0,16,10,if(big) 0xafdce0 else 0xffab20)
        if(big) {
            box(-6,-43,38,8,4,TEAL)
            box(2,-55,22,16,5,TEAL)
            star(14,-47,6,GOLD)
        }
    }
}

internal fun PierArt.fairIcon(k:Happening,t:Float=0f) {
    when(k) {
        Happening.DUCKS -> duck(t,true)
        Happening.BUBBLES -> {
            dot(0,0,31,0x48d9ec,155)
            ring(0,0,31,5,WHITE)
            dot(-11,-12,8,WHITE)
            dot(4,-19,4,CREAM)
            oval(9,18,10,4,0xffa5e1)
        }
        Happening.KITES -> {
            line(0,35,9,51,4,INK)
            line(9,51,4,69,4,INK)
            poly(TEAL,-4,43,23,58,20,43,0,56)
            poly(RED,0,-41,-32,-11,0,41,33,-11)
            poly(GOLD,0,-41,33,-11,0,-11)
            poly(GOLD,0,-11,-32,-11,0,41)
            dot(0,-10,6,WHITE)
        }
        Happening.SHELLS -> {
            for(i in -2..2) at(0,18,angle=i*24f) {
                oval(0,-28,12,23,if(i%2==0) 0xff9370 else 0xffcca1)
                line(0,-6,0,-32,3,CREAM)
            }
            box(-16,9,32,12,5,0xb14456)
        }
        Happening.LIGHTS -> {
            dot(0,0,51,GOLD,78)
            line(0,24,0,46,6,RED)
            box(-23,-36,46,73,6,INK)
            oval(0,0,32,31,RED)
            oval(0,0,18,30,0xff9841)
            star(0,0,15,CREAM)
        }
        Happening.STARS -> {
            dot(0,0,46,0x65488c,120)
            star(0,0,40,0x8c57b5)
            star(0,0,32,GOLD)
            for(i in listOf(-1,1)) dot(8*i,-2,3,INK)
            oval(0,5,4,3,RED)
        }
    }
}

private fun PierArt.keepsake(place:Place,t:Float) {
    when(place) {
        Place.HOME -> {
            poly(0xdc4453,-18,-12,-27,-36,24,-36,16,-12)
            oval(0,7,33,31,0xe95356)
            line(-19,-17,20,-17,6,GOLD)
            line(0,18,0,3,4,WHITE)
            oval(-7,3,9,5,CREAM)
            oval(8,-3,9,6,CREAM)
        }
        Place.RIDGE,Place.POST,Place.KITE,Place.MOTH -> {
            box(-34,-25,68,51,6,INK)
            box(-30,-21,60,43,3,if(place==Place.POST) 0x72cff7 else CREAM)
            if(place==Place.KITE || place==Place.RIDGE) {
                poly(0x7355b6,-26,11,-10,-15,18,11)
                star(16,-8,9,GOLD)
            } else if(place==Place.MOTH) {
                for(i in -2..2) line(-15,i*7,17,i*7,2,TEAL)
                box(-32,-22,10,44,4,RED)
            } else {
                line(-30,-19,0,5,5,WHITE)
                line(30,-19,0,5,5,WHITE)
                dot(0,5,8,RED)
            }
        }
        Place.STARS -> { dot(0,0,29,0x53d9e1); ring(0,0,30,6,INK); star(-6,-5,17,WHITE) }
        Place.FARM -> { snack(Food.APPLE); oval(0,3,26,23,GOLD); star(-9,-6,10,WHITE) }
        Place.GARAGE -> { repeat(8) { at(0,0,angle=it*45f) { box(-6,18,12,18,2,0xbc7b32) } }; ring(0,0,22,14,GOLD) }
        Place.CLOCK -> { dot(0,0,30,GOLD); dot(0,0,23,WHITE); line(0,0,0,-16,5,INK); line(0,0,12,6,5,INK) }
        Place.YARD -> { ring(-15,-16,14,8,0xc47528); line(-6,-5,26,27,10,0xc47528); line(18,18,10,26,8,0xc47528) }
        Place.BLOOM -> { for(i in -1..1) at(i*20,-14,0.52f) { plant() }; box(-33,-6,66,30,8,0xa66338) }
        Place.BEACON -> { line(-20,-32,-20,36,6,INK); poly(RED,-20,-32,38,-15,-20,0) }
        Place.FERRY -> { box(-30,-21,60,42,6,0xe6b66b); for(i in listOf(-1,1)) line(i*25,-23,i*25,23,13,0xbe834b); star(0,0,13,RED) }
        else -> {
            box(-23,-22,46,57,11,0x5dc8b0)
            box(-16,-37,32,16,3,INK)
            star(0,4,16+sin(t*3)*3,GOLD)
        }
    }
}

internal fun PierArt.townSites(bay:BayGame) {
    val town=bay.town
    val t=bay.time
    for(n in town.neighbors.values) {
        planArt(bay,town.chats[n])
        if(n.step==QuestStep.SEARCH) {
            val p=town.findSites.getValue(n.place)
            if(p.distance(bay.player)<1550) at(p.x,p.y) {
                shadow(42)
                at(0,-49+5*sin(t*3)) {
                    dot(0,0,51,CREAM)
                    ring(0,0,50,6,0xf15b78)
                    keepsake(n.place,t)
                    at(0,-78,0.86f) { plaque(n.story.item,false,0xb23455) }
                }
            }
        }
        if(n.step==QuestStep.COMPLETE && n.place.point.distance(bay.player)<1250) {
            at(n.place.point.x-123,n.place.door.y-149) {
                poly(0xe1526e,-23,-12,23,-12,23,42,0,30,-23,42)
                line(-27,-14,27,-14,7,INK)
                heart(CREAM)
            }
        }
    }
    town.forEvents { f ->
        val p=f.center
        if(p.distance(bay.player)>1600) return@forEvents
        val plan=town.chats.stories.values.firstOrNull { it.fair===f }
        for(q in f.followers) at(q.x,q.y-16,0.78f) { duck(t,false) }
        at(p.x,p.y) {
            oval(0,0,178,49,if(f.kind==Happening.DUCKS) 0x56ceda else f.kind.tint,154)
            oval(0,0,161,38,CREAM,103)
            for(s in listOf(-1,1)) {
                box(165*s-5,-134,10,145,5,0x9b633f)
                dot(165*s,-133,10,GOLD)
                line(165*s,-132,74*s,-111,4,INK)
                for(i in 0..2) at((149-i*28)*s,-129+i*6) {
                    poly(if(i==1) plan?.tint ?: GOLD else RED,-12,0,0,26,12,0)
                }
            }
            val label=when {
                f.complete -> "★  ${f.kind.title}"
                plan!=null -> "${plan.owner.name} • ${f.kind.title}"
                else -> f.kind.title
            }
            at(0,-130,0.86f) { plaque(label,f.complete,f.kind.tint) }
            if(f.complete) at(0,-42) {
                if(f.kind==Happening.DUCKS) for(s in listOf(-1,1)) at(s*63,14,0.69f) { duck(t,false) }
                fairIcon(f.kind,t)
            }
        }
        for(i in 0 until if(f.reflex) 5 else 3) {
            if(!f.visible(i)) continue
            val q=f.point(i,t)
            if(!f.reflex && f.inReach(bay) && (i==f.target || f.kind==Happening.DUCKS && i==2 && f.count==0 || f.kind==Happening.SHELLS)) {
                val to=when(f.kind) {
                    Happening.DUCKS -> if(i!=1) f.point(1,t) else Spot(q.x,q.y+85)
                    Happening.KITES -> Spot(q.x,q.y+89)
                    else -> Spot(q.x,q.y-86)
                }
                trailArrow(q,to)
            }
            at(q.x,q.y) {
                when(f.kind) {
                    Happening.SHELLS -> {
                        if(i==f.target && f.peek(t)) at(0,-43,0.49f) { pip(t,0f,false,1f,null,false,false) }
                        fairIcon(f.kind,t)
                    }
                    Happening.DUCKS -> {
                        if(i==f.target || i==2 && f.count==0) ring(0,-7,46+3*sin(t*5),5,GOLD)
                        at(0,0,if(i==1) 1f else 0.75f) { duck(t,i==1) }
                    }
                    Happening.LIGHTS -> {
                        if(i==f.target) ring(0,0,48+4*sin(t*5),7,GOLD)
                        fairIcon(f.kind,t)
                    }
                    Happening.KITES -> at(0,0,angle=13*sin(t*4)) { fairIcon(f.kind,t) }
                    else -> fairIcon(f.kind,t)
                }
            }
        }
        if(f.flash>0) at(f.last.x,f.last.y) {
            val u=1-(f.flash/if(f.complete) 2f else 0.85f)
            if(f.kind==Happening.LIGHTS) at(0,-u*365,1-0.5f*u) { fairIcon(f.kind,t) }
            repeat(if(f.complete) 28 else 10) {
                val a=it*2.4f
                val r=(if(f.complete) 235 else 86)*u
                star(cos(a)*r,sin(a)*r-92*u,13*(1-u),when(it%3) { 0->WHITE; 1->GOLD; else->RED })
            }
        }
    }
}
