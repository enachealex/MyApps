package com.family.kidview.pier

import kotlin.math.*

internal fun PierArt.tool(g: Gear) {
    when(g) {
        Gear.CAN -> {
            ring(26,-7,19,8,0x127375)
            line(-20,6,-52,-24,12,TEAL)
            line(-60,-21,-48,-32,9,GOLD)
            box(-33,-21,63,54,12,TEAL)
            box(-32,-28,60,52,11,g.color)
            oval(-1,-25,30,7,0x1b6670)
            star(-4,2,14,CREAM)
        }
        Gear.CAMERA -> {
            box(-26,-35,45,20,6,INK)
            box(-39,-26,78,55,12,INK)
            box(-35,-21,70,45,9,g.color)
            box(-31,-17,13,9,3,WHITE)
            dot(3,2,25,CREAM)
            dot(3,2,20,INK)
            dot(3,2,14,0x3b9ec8)
            dot(8,-4,6,WHITE)
            dot(26,-15,4,RED)
        }
        Gear.WRENCH -> at(0,0,angle=38f) {
            line(0,-9,0,34,22,INK)
            line(0,-9,0,34,16,g.color)
            dot(0,-19,24,INK)
            dot(0,-20,21,0xa3c4d1)
            poly(INK,-12,-42,9,-42,10,-19,-10,-19)
            dot(0,30,5,WHITE)
        }
        Gear.NET -> at(0,0,angle=35f) {
            line(0,0,0,48,10,0xa5673b)
            dot(0,-18,30,WHITE,162)
            for(i in -1..1) {
                line(i*12,-43,i*12,7,3,WHITE)
                line(-25,-18+i*12,25,-18+i*12,3,WHITE)
            }
            ring(0,-18,31,7,g.color)
        }
        Gear.SPADE -> at(0,0,angle=35f) {
            ring(0,-35,14,8,0xdd5242)
            line(0,-20,0,24,11,0xa45f32)
            poly(INK,-24,8,24,8,21,35,0,55,-21,35)
            poly(0x9cbccc,-20,12,19,12,17,32,0,49,-17,32)
            line(0,14,0,29,5,WHITE)
        }
        Gear.TORCH -> {
            ring(0,-29,16,6,INK)
            box(-26,-24,52,62,9,INK)
            box(-18,-15,36,42,7,GOLD)
            oval(0,11,9,16,WHITE)
            poly(RED,-34,-19,0,-40,34,-19)
        }
    }
}

private fun PierArt.site(g:Gear,complete:Boolean,t:Float) {
    shadow(43)
    when(g) {
        Gear.CAN -> {
            box(-62,-27,124,36,8,0x894829)
            box(-63,-33,127,27,7,0xd08149)
            oval(0,-32,59,14,0x80432a)
            for(i in -1..1) at(i*32,-31,angle=i*8f) {
                val y=if(complete) -46 else -14
                line(0,0,0,y,6,0x217349)
                oval(9,y+6,11,6,0x7ebd48)
                if(complete) {
                    for(j in 0..4) dot(10*cos(j*1.257f),y+10*sin(j*1.257f),9,if(i==0) RED else WHITE)
                    dot(0,y,8,GOLD)
                }
            }
        }
        Gear.CAMERA -> at(0,-max(0f,13*sin(t*3))) {
            for(s in -1..1 step 2) {
                oval(12*s,-69,9,30,CREAM)
                oval(12*s,-69,4,23,0xf4b3a1)
                oval(16*s,-7,13,8,WHITE)
            }
            oval(0,-19,26,21,0xddd7c6)
            oval(0,-42,31,24,CREAM)
            for(i in listOf(-1,1)) dot(i*13,-43,5,INK)
            dot(0,-37,4,RED)
        }
        Gear.WRENCH -> {
            box(-7,-91,14,94,5,INK)
            box(-28,-15,56,17,6,INK)
            dot(0,-82,48,INK)
            dot(0,-82,39,if(complete) WHITE else 0xffc9a0)
            at(0,-82,angle=if(complete) t*68f else -62f) {
                line(0,0,0,-29,6,INK)
                line(0,0,19,0,6,INK)
            }
            dot(0,-82,6,RED)
        }
        Gear.NET -> {
            for(i in -1..1) at(i*26,-8,0.4f) { plant() }
            if(!complete) at(0,-68+8*sin(t*3)) {
                for(i in listOf(-1,1)) {
                    oval(15*i,-6,19+5*sin(t*11),17,0xf4acff)
                    oval(16*i,12,12,12,0x995eee)
                    dot(i*21,-7,7,GOLD)
                }
                oval(0,0,7,20,INK)
            }
        }
        Gear.SPADE -> {
            oval(0,-6,60,34,0xbc764b)
            oval(0,-11,52,28,if(complete) 0x744332 else 0xeeb76b)
            if(!complete) for(s in listOf(-1,1)) line(-22,-12+s*16,22,-12-s*16,9,0xa53a32)
            else {
                dot(0,-7,10,0xf79d20)
                oval(0,-31,28,26,GOLD)
                box(-33,-21,66,10,4,0xffd953)
            }
        }
        Gear.TORCH -> {
            box(-9,-71,18,74,5,0x763e2b)
            if(complete) dot(0,-81,105+4*sin(t*4),GOLD,105)
            at(0,-86) {
                tool(g)
                if(!complete) box(-19,-16,38,44,7,0x476278)
            }
        }
    }
    if(complete) at(38,-45) {
        dot(0,0,14,TEAL)
        line(-7,0,-2,6,4,WHITE)
        line(-2,6,8,-6,4,WHITE)
    }
}

internal fun PierArt.fieldSites(bay: BayGame,hw:Float,hh:Float) {
    val work=bay.field
    val t=bay.time
    fun visible(p:Spot)=abs(p.x-bay.player.x)<hw+640 && abs(p.y-bay.player.y)<hh+560
    fun target(g:Gear,i:Int,p:Spot) {
        if(!visible(p)) return
        at(p.x,p.y) {
            val complete=work.done(g,i)
            if(!complete && work.has(g)) {
                dot(0,-13,66,GOLD,73)
                ring(0,-13,63+4*sin(t*4),5,GOLD)
                star(52,-75,12,WHITE)
            }
            site(g,complete,t)
        }
    }
    target(Gear.CAN,-1,Gear.planter)
    for(g in Gear.entries) for((i,p) in g.points.withIndex()) target(g,i,p)
    for((gear,p) in work.loose) if(visible(p)) at(p.x,p.y) {
        shadow(45)
        at(0,-35+6*sin(t*3),0.89f) {
            dot(0,0,51,CREAM)
            ring(0,0,51,6,GOLD)
            tool(gear)
            star(40,-39,13,WHITE)
        }
    }
    work.area?.let { zone ->
        for(p in zone.bushes) at(p.x,p.y) { shrub() }
        if(work.count(zone.gear)<3) for(bird in zone.birds) at(bird.pos.x,bird.pos.y) {
            val awake=work.has(zone.gear) && work.watch
            if(awake && !bird.distracted) at(0,0,angle=bird.heading*180/PI.toFloat()) {
                val color=if(bird.danger) RED else GOLD
                val reach=if(work.quiet) 146f else 268f
                sightCone(reach,color)
                for(i in listOf(-1,1)) line(0,0,reach*0.84f,i*reach*0.548f,3,color,195)
            }
            shadow(30)
            at(0,-50+6*cos(t*4)) {
                for(i in listOf(-1,1)) at(i*29,0,angle=i*38*cos(t*8)) { oval(i*7,0,28,9,0x444277) }
                dot(0,0,30,0x50528a)
                for(i in listOf(-1,1)) {
                    dot(i*12,-3,11,WHITE)
                    dot(i*12+3*cos(bird.heading),-3+3*sin(bird.heading),5,INK)
                }
                poly(GOLD,-9,3,9,3,0,17)
                if(bird.danger || bird.distracted) {
                    dot(0,-56,18,if(bird.distracted) TEAL else RED)
                    text(if(bird.distracted) "?" else "!",0,-47,26,WHITE)
                }
            }
        }
    }
    work.decoy?.let { p -> at(p.x,p.y) {
        ring(0,0,18+(t*80)%68,4,CREAM)
        oval(0,-19,16,23,0x853c2d)
        for(i in 0..2) line(-13,-10-i*10,13,-10-i*10,5,0xd58b52)
    } }
}

internal fun PierArt.shrub() {
    shadow(63)
    for(i in -2..2) {
        val x=i*23
        val y=-38+abs(i)*11
        dot(x,y,34,0x136549)
        dot(x,y-11,31,0x2c9155)
        dot(x-5,y-26,15,0x67bc56)
        dot(x+8,y-8,5,if(i%2==0) RED else CREAM)
    }
}

internal fun PierArt.fieldEffects(bay: BayGame) {
    val work=bay.field
    if(work.hidden) at(bay.player.x,bay.player.y) {
        shrub()
        for(i in listOf(-1,1)) {
            dot(i*11,-43,10,WHITE)
            dot(i*11,-43,6,INK)
        }
    }
    if(work.alert>0) at(bay.player.x,bay.player.y-185) {
        box(-65,-10,130,20,10,INK)
        box(-61,-6,122*work.alert,12,6,RED)
    }
    if(work.sparkle>0f) work.effect?.let { p -> at(p.x,p.y-43) {
        val s=1.15f-work.sparkle
        val a=if(work.effectGear==Gear.CAN) 0x65e9ff else GOLD
        for(i in 0..9) star(cos(i*0.628f)*(42+s*68),sin(i*0.628f)*(42+s*68)-s*35,
            10*work.sparkle,a,4)
    } }
}
