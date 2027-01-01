package com.family.kidview.pier

import kotlin.math.*

/** Inventory is charged by BayLife.cook only after the finished dish is plated. */
internal class Griddle(val meal:Food) {
    val pan=Spot(316f,149f)
    val plate=Spot(542f,154f)
    val bread=Spot(96f,92f)
    val topping=Spot(96f,238f)
    var step=0
        private set
    var point:Spot?=null
        private set
    var time=0f
        private set
    var progress=0f
        private set
    private var angle=0f
    var jump=0f
        private set
    val ready get()=step==5
    val source get()=when(step) { 0 -> bread; 1 -> topping; else -> pan }
    val hint get()=when(step) {
        0 -> "Drag the bread into the pan"
        1 -> "Add the ${meal.ingredients.first().title.lowercase()}"
        2 -> "Swirl your finger around the pan"
        3 -> "Swipe up to flip it"
        4 -> "Slide it onto the plate"
        else -> "Ready to serve!"
    }
    private fun direction(p:Spot)=atan2(p.y-pan.y,p.x-pan.x)
    fun press(p:Spot) {
        if(ready || jump>0 || p.distance(source)>(if(step<2) 73 else 117)) return
        point=p;angle=direction(p)
    }
    fun move(p:Spot) {
        if(point==null) return
        point=p
        if(step==2) {
            val a=direction(p)
            val dist=abs(atan2(sin(a-angle),cos(a-angle)))
            if(dist<1.5f && p.distance(pan) in 23f..128f) progress+=dist/5f
            angle=a
            if(progress>=1) { step++; cancel() }
        }
    }
    fun release(p:Spot) {
        if(point==null) return
        when(step) {
            0,1 -> if(p.distance(pan)<106) step++
            3 -> if(p.y<pan.y-74) { jump=0.72f; step++ }
            4 -> if(p.distance(plate)<78) step++
        }
        cancel()
    }
    fun cancel() { point=null }
    fun tick(dt:Float) { time+=dt; jump=max(0f,jump-dt) }
}

internal fun PierArt.drawGriddle(g:Griddle,elapsed:Float) {
    val p=g.pan
    box(0,0,640,332,0,0x80543d)
    for(i in 0..6) box(0,i*48,640,45,4,if(i%2==0) 0xb67f51 else 0xc58d5b)
    box(18,19,151,285,21,0xf2cb86)
    box(186,15,261,281,32,0x365954)
    dot(p.x,p.y,118,0x73392b)
    ring(p.x,p.y,112,10,0xe77432)
    box(300,207,32,115,8,INK)
    dot(p.x,p.y,108,0x1c343d)
    dot(p.x,p.y,94,0x425968)
    dot(g.plate.x,g.plate.y,88,0x765338)
    dot(g.plate.x,g.plate.y-6,88,CREAM)
    ring(g.plate.x,g.plate.y-6,68,4,0xddc89b)
    val moving=g.point ?: g.source
    if(g.step<=1) {
        for(i in 0..1) {
            val start=if(i==0) g.bread else g.topping
            val a=when { i==g.step -> moving; i<g.step -> p; else -> start }
            at(a.x,a.y,1.45f) { snack(if(i==0) Food.LOAF else g.meal.ingredients.first()) }
        }
    } else {
        val a=if(g.step==4) moving else p
        val h=sin(g.jump/0.72f*PI.toFloat())
        at(a.x,a.y-78*h,1.58f,angle=if(g.step==2) 360*g.progress else g.jump*500) {
            snack(g.meal)
        }
        if(g.step==2) {
            for(i in 0 until (g.progress*29).toInt()) dot(p.x+cos(i*0.22f)*79,p.y+sin(i*0.22f)*79,6,GOLD)
            at(moving.x,moving.y,angle=-21f) {
                line(0,0,0,119,11,0x80452e);oval(0,0,15,26,0xe9b968)
            }
        }
        if(g.step>=3) for(i in 0..6) {
            val f=(elapsed*0.85f+i/7f)%1
            dot(a.x+24*cos(elapsed+i),a.y-27-78*f,6+f*11,WHITE,((1-f)*107).toInt())
        }
    }
    if(g.point==null && g.jump==0f && !g.ready) {
        val from=g.source
        val end=when(g.step) {
            3 -> Spot(p.x,p.y-112)
            4 -> g.plate
            else -> p
        }
        val t=(elapsed*0.82f)%1
        val hand=if(g.step==2) Spot(p.x+cos(t*6.28f)*75,p.y+sin(t*6.28f)*75) else from.toward(end,from.distance(end)*t)
        dot(hand.x,hand.y,18,CREAM,111);ring(hand.x,hand.y,20,4,WHITE)
    }
}
