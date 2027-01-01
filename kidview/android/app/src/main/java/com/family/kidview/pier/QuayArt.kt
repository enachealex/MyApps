package com.family.kidview.pier

import kotlin.math.*

internal fun PierArt.quay(l: BayLife) {
    val t=l.time
    waves(t,l.bay.evening)
    if(l.fireworks) {
        for(i in 0..5) {
            val u=(t*0.64f+i*0.17f)%1
            val x=65+i*215
            val y=93+(i*79)%108
            val tone=when(i%3) { 0->GOLD; 1->0xff85a8; else->0x55ffd7 }
            for(j in 0..15) {
                val a=j*PI.toFloat()/8+t*0.1f
                val d=sqrt(u)*126
                dot(x+cos(a)*d,y+sin(a)*d+u*u*66,8*(1-u),tone)
                dot(x+cos(a)*d*0.8f,y+sin(a)*d*0.8f+u*u*66,4*(1-u),WHITE)
            }
        }
        for(i in 0..14) at((i*143+t*19)%1450-100,247-(i*71)%185+7*sin(t+i),0.57f) { lantern(t) }
    }
    for(i in 0..26) box(54+i*42,281,41,508,3,if(i%2==0) 0xc7814e else 0xd48e55)
    for(y in listOf(295,759)) for(i in 0..7) {
        val x=63+i*158
        box(x-12,y-45,24,61,5,0x744033)
        oval(x,y-45,15,9,0xffd584)
        if(i<7) line(x,y-33,x+158,y-33,6,0xffdb99)
        if(y==295 && i%2==0) at(x,y-42,0.67f) { lantern(t) }
    }
    at(680,344) {
        for(s in listOf(-1,1)) {
            box(125*s-11,-130,22,140,6,0x8e3e35)
            at(125*s,-60,0.75f) { lantern(t) }
        }
        box(-158,-132,316,54,19,0x8c384d)
        text("NIGHT MARKET",0,-94,31,CREAM)
    }
    at(975,368,1.08f,-10f) { vessel(l.boat,t) }
    at(342,401) { resident(Friend.NORI,t) }
    at(172,640) {
        box(-103,-98,206,120,9,0x9d4935)
        box(-113,-100,226,36,8,0xffdda2)
        for(i in -1..1) at(i*61,-109,0.75f) { snack(Food.meals[i+1]) }
    }
    if(l.fireworks) {
        for ((i,f) in listOf(Friend.BO,Friend.JUNE,Friend.KIT).withIndex()) {
            at(449+222*i,697-abs(sin(t*4+i))*17) { resident(f,t) }
        }
    }
}

internal fun PierArt.doorway(r: Room, t: Float, active: Boolean) {
    val accent = when(r) {
        Room.MARKET -> 0x148561
        Room.CAMP -> 0x1d615c
        Room.CAFE -> 0xc63c47
        else -> 0x165799
    }
    if(r==Room.DOCK) {
        at(-99,-6,0.85f,13f) { vessel(Boat.SKIFF,t) }
        at(97,13,0.73f,-7f) { vessel(Boat.CUTTER,t) }
    } else if(r==Room.CAMP) {
        oval(0,0,148,26,INK,50)
        poly(0xae5b29,-143,0,-52,-151,54,-151,147,0)
        poly(GOLD,-43,0,52,-149,147,0)
        poly(0x713342,5,0,52,-99,102,0)
        at(-90,0,0.65f) { lantern(t) }
    } else {
        oval(0,0,175,33,INK,52)
        box(-140,-164,280,166,9,0xf4c08b)
        box(-143,-19,286,19,3,0xb06237)
        box(-32,-85,64,89,5,accent)
        dot(21,-32,5,GOLD)
        for(x in listOf(-86,86)) {
            box(x-40,-82,80,59,4,CREAM)
            box(x-34,-77,68,48,4,0x68b4bc)
            at(x,-43,0.72f) { snack(if(r==Room.CAFE) Food.TART else Food.APPLE) }
        }
        for(i in -4..4) {
            val color=if(i%2==0) accent else CREAM
            box(i*34-17,-153,35,61,4,color)
            dot(i*34,-97,17,color)
        }
    }
    at(0,if(r==Room.DOCK) -104 else -193+sin(t*3)*4) { plaque(r.title,active,accent) }
}

internal fun PierArt.room(l: BayLife) {
    val r=l.room ?: return
    val o=l.outing
    when(r) {
        Room.SEA -> { seascape(l); return }
        Room.CAMP -> camp(l)
        Room.DOCK -> quay(l)
        else -> interior(l)
    }
    if(r==Room.CAMP || r==Room.DOCK) waypost(townExit)
    if(r==Room.DOCK) waypost(pierFerry)
    o.dest?.let {
        ring(it.x,it.y,22+4*sin(l.time*7),5,GOLD)
        dot(it.x,it.y,6,CREAM)
    }
    petAndBall(l)
    visitor(l.bay)
    at(o.pos.x,o.pos.y) {
        val bay=l.bay
        if(bay.moss) moss(l.time,o.stride,o.face,o.moving,r==Room.CAMP && bay.field.quiet,w=bay.wild)
        else pip(l.time,o.stride,o.moving,o.face,null,false,false)
        if(!bay.moss) outfit(l.hat,false)
        if(r.workplace) bay.field.equipment?.let { at(44,-37,0.62f) { tool(it) } }
    }
    if(l.bay.play!=null) return
    for(s in r.stations) if(o.available(s)) {
        val highlight=l.goal==s && l.chapter!=Chapter.DONE
        if(!highlight && s.pos.distance(o.pos)>264) continue
        val y=when {
            s.wood -> 120
            s==Station.HEARTH -> 143
            s==Station.BOAT -> 118
            s==Station.LIGHTS -> 192
            s==Station.TILL || s==Station.PETS || s==Station.TABLE -> 171
            s.pos.y>400 -> 185
            else -> 197
        }
        if(abs(s.pos.x-o.pos.x)<109 && o.pos.y-(s.pos.y-y) in -10f..157f) continue
        at(s.pos.x,s.pos.y-y+if(highlight) 4*sin(l.time*4) else 0f) {
            plaque(s.label,highlight)
        }
    }
}
