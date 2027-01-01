package com.family.kidview.pier

import kotlin.math.*

internal class FairGesture(val bay:BayGame,val fair:StreetFair):LocalPlay(fair.center) {
    override val hint get()=fair.kind.hint
    private var which=-1
    private var finger:Spot?=null
    private var start:Spot?=null
    private var swept=false
    override fun press(p:Spot):Boolean {
        which=fair.hit(at(p),bay.time) ?: -1
        if(which<0 && (!fair.reflex || abs(p.x)>195 || p.y !in -239f..25f)) return false
        start=p;finger=p
        return true
    }
    private fun give(i:Int) {
        if(bay.town.eventAt(fair.place)!==fair || fair.complete) return
        fair.play(bay,i)
    }
    override fun move(p:Spot) {
        val from=start ?: return
        val prev=finger ?: return
        finger=p
        if(!fair.reflex || from.distance(p)<36 && !swept) return
        val n=(prev.distance(p)/18).toInt().coerceIn(1,60)
        if(!swept && which>=0) give(which)
        swept=true
        for(i in 1..n) {
            val q=prev.toward(p,prev.distance(p)*i/n)
            fair.hit(at(q),bay.time)?.let(::give)
        }
    }
    override fun lift(p:Spot) {
        val a=start ?: return
        move(p)
        if(!fair.reflex && which>=0 && a.distance(p)>59) {
            val good=when(fair.kind) {
                Happening.DUCKS -> if(which!=1) p.distance(Spot(0f,-21f))<65 else p.y>a.y+58
                Happening.KITES -> p.y>a.y+62
                else -> p.y<a.y-65
            }
            if(good) {
                val i=which
                if(fair.kind==Happening.DUCKS || fair.kind==Happening.KITES) {
                    val to=Spot(fair.point(i,bay.time).x,center.y+64)
                    bay.town.walkTo(to) { give(i) }
                } else give(i)
            }
        }
        cancel()
    }
    override fun cancel() { start=null;finger=null }
    override fun draw(a:PierArt,t:Float) {
        val p=finger ?: return
        a.at(p.x,p.y) {
            if(fair.reflex) a.ring(0,0,34,5,GOLD)
            else a.fairIcon(fair.kind,t)
        }
    }
}
