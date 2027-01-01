package com.family.kidview.pier

import kotlin.math.*

/** Body joints are drawn in local coordinates from the soles upward. */
internal fun PierArt.moss(t:Float,stride:Float=0f,face:Float=1f,moving:Boolean=false,
    hiding:Boolean=false,hat:Prop?=null,crowned:Boolean=false,w:Wilderness?=null,heading:Float=0f,
    look:Look=w?.bay?.look ?: Look.basic, disguise:Coat=w?.coat ?: Coat.WILD, waveTime:Float=w?.wave ?: 0f) {
    val fur=0x844529
    val sun=0xb96a37
    val shade=0x522d24
    val skin=0xe9ad73
    val nose=0x352524
    val action=w?.motion ?: Motion.REST
    val bite=action==Motion.BITE
    val bend=action==Motion.REACH || action==Motion.DIG
    val scared=action==Motion.GASP || (w?.alarm ?: 0f)>0.4f
    val proud=action==Motion.CHEER
    val swim=w?.swimming==true
    val seated=w?.sitting==true
    val sport=w?.course?.sport
    val balance=sport==Sport.SURF || sport==Sport.SKATE || sport==Sport.SKI
    val job=w?.duty
    val working=job?.held==true
    val idle=!moving && !swim && !seated && action==Motion.REST && job==null && sport==null
    val glance=if(idle) sin((t%12f-5).coerceIn(0f,3.14f)) else 0f
    val wave=if(waveTime>0) sin(PI.toFloat()*waveTime*0.5f).coerceAtLeast(0f) else 0f
    val aiming=w?.course?.pull!=null
    val windup=if(aiming) 1f else if(action==Motion.THROW) 1f-(w?.phase ?: 0f) else 0f
    val sprint=moving && !hiding && !balance && !swim && (w?.chase==true || w?.dash==true)
    val top=if(disguise==Coat.WILD) look.top else 0
    val cloth=if(disguise==Coat.WILD) shirts[top] else disguise.color
    val rear=moving && !bend && !bite && sin(heading*0.01745329f)< -0.58f
    val side=moving && abs(cos(heading*0.01745329f))>0.59f
    val phase=w?.phase ?: 0f
    val pulse=sin(phase*PI.toFloat()).coerceAtLeast(0f)
    val step=if(balance) 0.58f+sin(t*4)*0.21f else if(moving) sin(stride) else 0f
    val sneak=if(hiding) 1f else 0f
    val reach=if(bend) pulse else 0f
    val hop=if(proud) pulse*19 else if(sprint) abs(step)*9 else 0f
    val hipY= -62f+13*sneak+reach*18+(if(seated) 36 else if(balance) 11 else 0)-hop
    val bob=sin(t*3)*1.8f-abs(step)*(if(hiding) 3 else 6)
    val shoulder=hipY-42+10*sneak+reach*21+bob+(if(working) 6 else 0)
    val lean=(if(sprint) 17 else if(moving) 7 else 1)+sneak*16+reach*24+if(working) 12 else 0
    val chew=if(bite) abs(sin(phase*PI.toFloat()*3)) else 0f
    val lift=if(bite) min(1f,pulse*2.5f) else 0f
    if(!swim) shadow(if(seated) 47 else 37) else oval(0,-32,58,15,0x95ebe5,180)
    at(0,if(swim) 37 else 0) {
        c.scale(face,1f)
        if(swim) c.clipRect(-130f,-240f,130f,-69f)
        for(s in listOf(-1,1)) {
            val cycle=s*step
            val raised=if(moving && !balance) max(0f,s*cos(stride)) else 0f
            val x=if(seated) 31f+s*18 else s*(if(side) 6f else 13f)+cycle*(if(sprint) 36 else if(hiding) 29 else 24)
            val footY= -6-raised*(if(hiding || sprint) 30 else 15)-hop
            val kneeX=(x+s*12)*0.5f+raised*11+sneak*12+(if(seated) 13 else 0)
            val kneeY=(footY+hipY)*0.5f-sneak*6-(if(seated) 15 else 0)
            val leg=if(s<0) shade else 0x703822
            val pants=look.legs
            val shorts=pants==2 || pants==5
            val tint=trousers[pants]
            val boot=pants!=0 && !shorts
            line(s*12,hipY,kneeX,kneeY,if(pants==0) 11 else 18,if(pants==0) leg else tint)
            line(kneeX,kneeY,x,footY-5,if(boot) 14 else 8,if(boot) tint else leg)
            if(pants==0) poly(leg,kneeX-5,kneeY-4,kneeX-8,kneeY+7,kneeX+3,kneeY)
            else line(kneeX-6,kneeY,kneeX+6,kneeY,4,CREAM,if(shorts) 205 else 69)
            at(x,footY,angle=if(hiding) 21f-33*raised else -cycle*9) {
                if(look.shoes!=0) shoe(look.shoes)
                else {
                oval(3,0,16,5,nose)
                oval(3,-3,15,6,if(s<0) 0xb87850 else skin)
                if(!rear) for(k in 0..2) oval(9+k*4,-1-k,3,3,0xf4c28b)
                }
            }
        }
        fun arm(s:Int) {
            val near=s==1
            val ax=lean+s*(if(side) 12 else 23)
            val liftArm=if(near) lift else 0f
            val point=job?.grip
            val ex=if(balance) ax+s*23 else if(point!=null) ax+13 else ax+s*13-s*step*16-sneak*4
            val ey=if(balance) shoulder+sin(t*5)*8 else shoulder+30-(if(proud) 47*pulse else 0f)-sneak*4-wave*39-windup*29
            val hx=when {
                point!=null -> point.x+s*8
                wave>0 && near -> ex+14+sin(t*18)*14
                windup>0 && near -> ex-42*windup
                balance -> ex+s*28
                swim -> s*62f+sin(t*7)*9
                proud -> ax+s*24f
                near && bite -> ax+16f-liftArm*9
                near && bend -> ax+reach*28
                hiding -> ex+21-cycleReach(step,s)
                sprint -> ex+21-s*step*19f
                else -> ex-s*step*21f+sin(t*2)*3
            }
            val hy=when {
                point!=null -> shoulder+point.y+s*4
                wave>0 && near -> ey+25-wave*66
                windup>0 && near -> ey+22-55*windup
                balance -> ey-10+cos(t*5)*7
                swim -> shoulder+8+sin(t*7+s)*11
                proud -> ey+21-52*pulse
                scared -> shoulder-6
                near && bite -> shoulder+45-57*liftArm
                near && bend -> shoulder+46-4*reach
                hiding -> ey-6+step*s*10
                sprint -> ey-13
                else -> ey+31-abs(step)*11-(if(seated) 23 else 0)
            }
            val base=if(near) fur else shade
            line(ax,shoulder,ex,ey,if(top==0) 10 else 15,if(disguise==Coat.WILD && top==0) base else cloth)
            line(ex,ey,hx,hy,8,base)
            poly(base,ex-4,ey-4,ex-7,ey+7,ex+3,ey)
            oval(hx,hy,8,9,if(near) skin else 0xbc794d)
            dot(hx+6,hy-5,4,skin)
            if(near && sport==Sport.SNOW && aiming) dot(hx,hy-6,13,WHITE)
            if(near && !swim && w!=null) at(hx,hy) {
                when {
                    bite -> at(0,-7,0.56f*(1f-phase)) { snack(w.food) }
                    action==Motion.THROW && w.course==null && !w.challenge -> at(31*phase,-14-55*pulse,0.6f) { dot(0,0,14,0x8f5132) }
                    // The site draws the tool at the player's fingertip during a stroke.
                    w.bay.field.interaction!=null && w.zone==null -> Unit
                    w.bay.field.equipment!=null && w.bay.life.room==null && w.zone==null ->
                        at(7,-9,0.67f,if(bend) 49f*pulse else -18f) { tool(w.bay.field.equipment!!) }
                    w.carried!=null && w.course==null && w.shift==null -> at(0,-9,0.51f) { snack(w.carried!!) }
                }
            }
        }
        arm(-1)
        line(0,hipY-7,lean,shoulder+7,51,shade)
        line(0,hipY-10,lean,shoulder+6,48,cloth)
        oval(lean,shoulder+6,28,20,cloth)
        if(top!=0) shirt(top,lean,shoulder,hipY,rear)
        else if(disguise==Coat.WILD) {
            for(i in -3..3) {
                val y=hipY+10-abs(i)*2
                poly(fur,i*8-6,y-8,i*8+6,y-8,i*8-3,y+12-abs(i))
            }
            if(!rear) oval(lean*0.5f+5,shoulder+22,16,20,0x99542e)
        } else {
            line(-23,hipY+3,24,hipY+3,7,0x533d2d)
            box(-4,hipY-2,10,9,2,0xffbf50)
            line(lean,shoulder+6,0,hipY-4,3,CREAM,130)
            if(!rear) star(lean+13,shoulder+14,7,GOLD)
            if(disguise==Coat.RESCUE) line(-25,hipY-8,25,hipY-8,6,0xffe884)
        }
        if(look.legs>0) {
            box(-23,hipY,46,17,6,trousers[look.legs])
            line(-20,hipY,20,hipY,5,INK,119)
            if(look.legs==4 && !rear) {
                for(s in listOf(-1,1)) line(lean+s*17,shoulder+3,s*13,hipY-6,8,trousers[4])
                box(-18,hipY-22,36,24,5,trousers[4])
                for(s in listOf(-1,1)) dot(s*12,hipY-18,3,GOLD)
            }
        }
        val packX=if(rear) lean*0.6f else lean-23
        if(w?.bay?.play !is Backpack) at(packX,shoulder+21,if(rear) 1f else 0.82f) {
            box(-21,-21,42,47,11,0x3c2c24)
            box(-19,-19,38,42,9,bags[look.bag])
            box(-19,-18,38,17,8,flaps[look.bag])
            box(-6,-7,12,13,3,0x27675c)
            box(-21,-28,42,11,5,if(look.bag==0) 0xdfa84e else flaps[look.bag])
        }
        at(lean,shoulder-4) {
            if(look.scarf!=1) {
                val sc=scarves[look.scarf]
                poly(sc,-7,3,-42,7+step*6,-48,19+step*6,-35,16,-33,25,-2,11)
                box(-26,-6,53,14,7,sc)
                line(-20,-3,17,-3,3,WHITE,82)
            }
            at(4+glance*4,-25+bob*0.3f+chew*5,angle=if(scared) -10f else 4*sneak+12*reach-9*glance+if(working) 7 else 0) {
                oval(-2,-5,31,31,shade)
                oval(-2,-7,30,29,fur)
                for(i in -2..2) {
                    val x=i*10
                    val y= -30+abs(i)*3
                    poly(if(i==0) sun else fur,x-8,y+6,x-3,y-11-3*cos(i.toFloat()),x+9,y+6)
                }
                for(s in listOf(-1,1)) {
                    oval(26*s,0,9,12,shade)
                    oval(26*s,-1,6,7,skin)
                    poly(fur,24*s,-9,34*s,15,27*s,12,26*s,24,12*s,10)
                }
                if(!rear) at(if(side) 8 else 3,0) {
                    oval(0,-3,21,17,0xd89459)
                    val blink=t%4.7f<0.105f || bite && chew>0.81f
                    for(s in listOf(-1,1)) {
                        val x=9*s
                        if(blink || proud) line(x-3,-4,x+3,-5,3,nose)
                        else {
                            oval(x,-4,if(scared) 6 else 4,if(scared) 8 else 6,CREAM)
                            oval(x+1+glance*1.8f,-3-glance,3.1f,4.6f,nose)
                            dot(x,-5,1.25f,WHITE)
                        }
                        line(x-5*s,-13+(if(hiding) 4 else 0),x+5*s,-14-(if(scared) 6 else 0),4,shade)
                        oval(s*17,5,5,3,0xe88050)
                    }
                    oval(3,11+chew*3,20+chew*5,14+chew*5,skin)
                    oval(4,4,10,6,nose)
                    if(scared || bite || proud) {
                        oval(4,15,if(scared) 5 else 10,if(bite) 3+chew*7 else 7,nose)
                        if(!scared) oval(5,18,6,3,0xff8266)
                        if(bite) for(i in 1..4) dot(13+i*5,9+chew*i*6,2,0xf9df93)
                    } else {
                        line(-4,14,3,17,2.6,nose)
                        line(3,17,12,if(hiding) 17 else 12,2.6,nose)
                    }
                    if(look.eyes>0) at(0,-4) { specs(look.eyes) }
                    else if(disguise==Coat.CLINIC) for(s in listOf(-1,1)) ring(s*10,-5,9,2,nose)
                }
                when {
                    hat!=null -> at(0,-53,0.74f) { prop(hat) }
                    look.hat>0 -> at(0,91,0.94f) { outfit(look.hat,true) }
                    crowned -> poly(GOLD,-23,-29,-26,-48,-10,-38,0,-54,10,-38,25,-47,21,-29)
                    disguise!=Coat.WILD -> {
                        oval(0,-30,28,17,cloth)
                        box(-33,-30,71,9,4,if(disguise==Coat.RANGER) 0x73472d else 0x412e25)
                        star(5,-36,7,GOLD)
                    }
                    else -> {
                        line(-13,-34,-19,-48,3,0x504528)
                        at(-23,-47,angle=19f+sin(t*3)*6) { oval(0,0,10,4,0x8caa45) }
                    }
                }
            }
        }
        arm(1)
    }
    if(swim) for(i in -1..1) line(i*31-16,-29,i*31+9,-29,4,CREAM,175)
}

private fun cycleReach(step:Float,s:Int)=s*step*17f
