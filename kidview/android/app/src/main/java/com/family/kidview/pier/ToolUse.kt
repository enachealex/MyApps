package com.family.kidview.pier

import kotlin.math.*

/** A short gesture on the actual work site. The first touch away from it
 * always returns control to walking. Partial strokes stay until then. */
internal class ToolUse(val gear:Gear,val index:Int,site:Spot) {
    val center=Spot(site.x,site.y-54)
    var progress=0f
        private set
    var contact:Spot?=null
        private set
    private var age=0f
    private var up=true
    private var right=true
    private var started=false
    val subject get()=if(gear==Gear.NET) Spot(center.x+sin(age*2.2f)*70,center.y-52+cos(age*2.97f)*47)
        else center
    val hint get()=when(gear) {
        Gear.CAN -> "Sweep the can back and forth across the soil"
        Gear.CAMERA -> "Hold the camera steady over the hare"
        Gear.NET -> "Sweep the net through the flying moth twice"
        Gear.SPADE -> "Dig down and lift the soil • Three scoops"
        Gear.WRENCH -> "Turn the wrench around the clock"
        Gear.TORCH -> "Pull the lantern up and hold it at the top"
    }
    fun press(p:Spot) {
        contact=p
        if(gear==Gear.TORCH) started=p.y>=center.y && abs(p.x-center.x)<83
    }
    fun move(p:Spot) {
        val last=contact ?: return
        contact=p
        val dx=p.x-center.x
        val dy=p.y-center.y
        when(gear) {
            Gear.CAN -> if(abs(dy)<96) {
                if(!started && dx< -45) started=true
                if(started && (if(right) dx>45 else dx< -45)) {
                    progress+=0.34f
                    right=!right
                }
            }
            Gear.SPADE -> if(abs(dx)<93) {
                if(dy>32 && up) up=false
                if(dy< -61 && !up) { progress+=0.34f; up=true }
            }
            Gear.NET -> {
                if(p.distance(subject)>73) started=true
                if(p.distance(subject)<51 && started) { progress+=0.5f; started=false }
            }
            Gear.WRENCH -> {
                val a=atan2(dy,dx)-atan2(last.y-center.y,last.x-center.x)
                val delta=abs(atan2(sin(a),cos(a)))
                if(hypot(dx,dy) in 27f..139f && delta<1.6f) progress+=delta/5.22f
            }
            else -> Unit
        }
    }
    fun lift() { contact=null; started=false }
    fun tick(dt:Float) {
        age+=dt
        val p=contact ?: return
        if(gear==Gear.CAMERA || gear==Gear.TORCH) {
            val ok=if(gear==Gear.CAMERA) p.distance(center)<64 else
                started && p.y<center.y-68 && abs(p.x-center.x)<83
            progress=(progress+dt*(if(ok) 0.83f else -1f)).coerceIn(0f,1f)
        }
    }
}

internal fun PierArt.workGesture(use:ToolUse,t:Float) {
    val x=use.center.x
    val y=use.center.y
    val p=use.contact
    val a=t*3.5f
    val tip=when(use.gear) {
        Gear.WRENCH -> Spot(x+79*cos(a),y+79*sin(a))
        Gear.CAN -> Spot(x-91*cos(a),y)
        Gear.NET -> Spot(use.subject.x+110*sin(a),use.subject.y)
        Gear.SPADE -> Spot(x,y-16+91*cos(a))
        Gear.TORCH -> Spot(x,y-43+86*cos(a))
        Gear.CAMERA -> Spot(x,y)
    }
    at(x,y-163) {
        box(-79,-11,158,22,10,INK)
        box(-74,-6,148*use.progress.coerceIn(0f,1f),12,6,GOLD)
    }
    if(use.gear==Gear.NET) at(use.subject.x,use.subject.y) {
        for(i in listOf(-1,1)) oval(13*i,0,11,17,0xfcc9ff)
        line(0,-11,0,13,7,INK)
    }
    val end=p ?: tip
    if(p==null) ring(tip.x,tip.y,34,4,CREAM,192)
    at(end.x,end.y,0.99f,if(use.gear==Gear.WRENCH) atan2(end.y-y,end.x-x)*57.3f else 0f) {
        if(p!=null || use.gear!=Gear.CAMERA) tool(use.gear)
        if(use.gear==Gear.CAN && p!=null) for(i in 0..7)
            dot(21+i*4,-6+(t*137+i*13)%50,4,0x3dd9fc)
        if(use.gear==Gear.CAMERA) {
            ring(0,0,55,4,WHITE)
            for(i in listOf(-1,1)) line(i*67,0,i*40,0,5,WHITE)
        }
    }
}
