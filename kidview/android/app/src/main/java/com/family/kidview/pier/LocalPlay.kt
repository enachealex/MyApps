package com.family.kidview.pier

import kotlin.math.*

/** A prop on the current map, using the same camera, clock and movement as
 * everything around it. Only a touch on this prop belongs to it. */
internal abstract class LocalPlay(val center:Spot,val width:Float=400f,val height:Float=240f) {
    abstract val hint:String
    abstract fun press(p:Spot):Boolean
    abstract fun move(p:Spot)
    abstract fun lift(p:Spot)
    abstract fun cancel()
    abstract fun draw(a:PierArt,t:Float)
    open fun tick(dt:Float) {}
    fun local(p:Spot)=Spot(p.x-center.x,p.y-center.y)
    fun at(p:Spot)=Spot(p.x+center.x,p.y+center.y)
}

internal enum class Stroke { MOVE, RUB, TURN, TRACE, FOCUS, CHOOSE, LIFT, ROW }
internal enum class Item { PARCEL, NOTE, BALL, APPLE, LAMP, LENS, LOG, SEED, WATER, SPADE, PAINT, PIN, NET, TART, BELL, MUSHROOM, MARSHMALLOW, BAND }

/** One live object, a physical motion and a success callback. A plain tap
 * cannot complete a stroke. Points are relative to the fixture. */
internal class Errand(center:Spot,override val hint:String,val stroke:Stroke,val item:Item,
    val finish:(Int)->Unit):LocalPlay(center) {
    var progress=0
    var fraction=0f
    var finger:Spot?=null
    var age=0f
    var done=false
    private var start:Spot?=null
    private var previous:Spot?=null
    val goal get()=when(stroke) {
        Stroke.TURN -> Spot(79*cos(fraction*5.5f),79*sin(fraction*5.5f))
        Stroke.RUB -> Spot(if(progress%2==0) 115f else -115f,0f)
        Stroke.TRACE -> path[progress.coerceAtMost(path.lastIndex)]
        Stroke.FOCUS -> Spot(sin(age*1.6f)*88,cos(age*1.3f)*43)
        Stroke.LIFT -> Spot(0f,-88f)
        Stroke.ROW -> Spot(-108f+108*progress.coerceAtMost(2),-54f)
        else -> Spot(116f,0f)
    }
    val source get()=when(stroke) {
        Stroke.TURN -> goal
        Stroke.TRACE -> path[(progress-1).coerceAtLeast(0)]
        Stroke.FOCUS -> Spot(0f,5f)
        Stroke.RUB -> Spot(-goal.x,0f)
        Stroke.LIFT,Stroke.ROW,Stroke.CHOOSE -> Spot(0f,74f)
        else -> Spot(-116f,0f)
    }
    override fun press(p:Spot):Boolean {
        if(done || p.distance(source)>if(stroke==Stroke.FOCUS) 187 else if(stroke==Stroke.TURN) 171 else 74) return false
        start=p;previous=p;finger=p
        return true
    }
    private fun success(choice:Int=0) {
        if(done) return
        done=true
        cancel()
        finish(choice)
    }
    override fun move(p:Spot) {
        val last=previous ?: return
        finger=p
        previous=p
        when(stroke) {
            Stroke.TURN -> {
                val delta=atan2(p.y,p.x)-atan2(last.y,last.x)
                val arc=abs(atan2(sin(delta),cos(delta)))
                if(hypot(p.x,p.y) in 34f..139f && arc<1.7f) fraction+=arc/5.5f
                if(fraction>=1f) success()
            }
            Stroke.RUB -> if(p.distance(goal)<55 && ++progress==4) success()
            Stroke.TRACE -> if(p.distance(goal)<45 && ++progress==path.size) success()
            else -> Unit
        }
    }
    override fun lift(p:Spot) {
        move(p)
        val origin=start ?: return
        if(p.distance(origin)>64) when(stroke) {
            Stroke.MOVE,Stroke.LIFT -> if(p.distance(goal)<73) success()
            Stroke.CHOOSE -> if(p.distance(Spot(-116f,-35f))<72) success(1)
                else if(p.distance(Spot(116f,-35f))<72) success(2)
            Stroke.ROW -> if(p.distance(goal)<60 && ++progress==3) success()
            else -> Unit
        }
        cancel()
    }
    override fun tick(dt:Float) {
        age+=dt
        if(stroke!=Stroke.FOCUS) return
        val p=finger
        fraction=(fraction+dt*(if(p!=null && p.distance(goal)<70) 0.93f else -1.5f)).coerceIn(0f,1f)
        if(fraction>=1) success()
    }
    override fun cancel() { finger=null;start=null;previous=null }
    override fun draw(a:PierArt,t:Float)=a.errand(this,t)
    companion object {
        val path=listOf(Spot(-136f,46f),Spot(-68f,-59f),Spot(0f,38f),Spot(68f,-59f),Spot(136f,46f))
    }
}

internal fun BayGame.errand(anchor:Spot,how:String,stroke:Stroke,item:Item,finish:(Int)->Unit) {
    begin(Errand(anchor,how,stroke,item) { choice ->
        play=null
        wild.act(if(item==Item.SPADE) Motion.DIG else Motion.REACH)
        finish(choice)
    })
}

internal fun PierArt.trailArrow(a:Spot,b:Spot) {
    val n=(a.distance(b)/17).toInt().coerceAtLeast(2)
    for(i in 1 until n) {
        val q=a.toward(b,a.distance(b)*i/n)
        dot(q.x,q.y,5,INK,135);dot(q.x,q.y-1,3,CREAM)
    }
    at(b.x,b.y,angle=atan2(b.y-a.y,b.x-a.x)*57.296f) {
        poly(INK,-24,-16,4,0,-24,16,-18,0)
        poly(GOLD,-20,-11,0,0,-20,11,-14,0)
    }
}
private fun PierArt.errand(e:Errand,t:Float)=with(e) {
    val to=goal
    val p=finger ?: source
    if(stroke==Stroke.CHOOSE) {
        for(i in listOf(-1,1)) at(i*116,-35) {
            box(-69,-45,138,91,12,if(i<0) 0x216652 else 0x305179)
            box(-45,-33,90,11,5,INK)
            text(if(i<0) "Camp" else "Fuel",0,18,24,CREAM)
            ring(0,0,76,4,GOLD)
        }
    } else if(stroke==Stroke.TURN) {
        dot(0,0,83,INK,172)
        for(i in 0..5) at(0,0,angle=i*60+fraction*315) { line(0,0,76,0,11,0xf48a45) }
        ring(0,0,78,16,RED)
        dot(0,0,23,INK);dot(0,0,18,GOLD)
        poly(CREAM,71,0,101,0,80,27)
    } else if(stroke==Stroke.FOCUS) {
        at(to.x,to.y) {
            if(item==Item.LENS) {
                oval(0,0,29,19,0x216e7a);dot(18,-15,16,GOLD)
                dot(24,-17,3,INK);poly(RED,30,-17,49,-10,30,-6)
                at(-6,0,angle=sin(t*8)*31) { oval(-12,-5,23,10,0x62afbd) }
            } else {
                dot(0,0,39,GOLD,107);dot(0,0,17,INK);dot(0,6,14,GOLD)
                for(i in listOf(-1,1)) oval(14*i,-13,13,8,WHITE)
            }
        }
        ring(p.x,p.y,62,8,INK,135);ring(p.x,p.y,61,4,CREAM)
        for(i in listOf(-1,1)) line(p.x+i*47,p.y,p.x+i*75,p.y,4,WHITE)
    } else {
        if(stroke==Stroke.TRACE) for(i in 1 until Errand.path.size) {
            val a=Errand.path[i-1];val b=Errand.path[i]
            line(a.x,a.y,b.x,b.y,14,INK,126)
            line(a.x,a.y,b.x,b.y,8,if(i<progress) GOLD else CREAM)
        }
        if(stroke==Stroke.ROW) for(i in 0..2) {
            oval(-108+i*108,-54,46,32,0x6b3f2b)
            if(i<progress) {
                val x=-108+i*108
                when(item) {
                    Item.LAMP -> at(x,-75,0.83f) { tool(Gear.TORCH) }
                    Item.LOG -> {
                        box(x-13,-111,26,65,5,0x77502f)
                        oval(x,-110,13,7,0xf3ba71)
                        if(i>0) line(x-108,-82,x,-82,12,0xbc8551)
                    }
                    else -> {
                        line(x,-54,x,-82,8,0x336b38)
                        oval(x+11,-76,14,8,0x88ca64)
                    }
                }
                star(-118+i*108,-68,13,GOLD)
            }
        }
        if(stroke==Stroke.MOVE) at(to.x,to.y) {
            box(-51,-29,102,74,9,0x744029)
            box(-47,-24,94,39,7,0x462c23)
            for(i in 0..1) box(-53,6+i*20,106,17,4,0xd69248)
        }
        ring(to.x,to.y,45,7,INK,135);ring(to.x,to.y,44,4,GOLD)
        if(p.distance(to)>38) trailArrow(p,to)
    }
    if(stroke==Stroke.FOCUS || stroke==Stroke.TURN || stroke==Stroke.RUB) {
        box(-83,-121,166,18,8,INK)
        box(-78,-116,156*(if(stroke==Stroke.RUB) progress*0.25f else fraction),8,4,GOLD)
    }
    if(stroke!=Stroke.FOCUS) at(p.x,p.y) {
        if(finger==null) { dot(0,0,39,INK,106);ring(0,0,42+4*sin(t*4),4,CREAM) }
        when(item) {
            Item.BALL -> ball()
            Item.NOTE -> { box(-29,-23,58,46,3,CREAM);line(-20,-10,17,-10,4,INK);line(-20,2,12,2,4,INK);star(15,10,11,RED) }
            Item.LOG -> { line(-23,16,22,-17,28,0x854d2b);dot(20,-16,14,0xf9c684);ring(20,-16,8,3,0xaa7349) }
            Item.WATER -> { tool(Gear.CAN); if(finger!=null) for(i in 0..6) dot(i*5,12+(t*110+i*17)%54,4,0x6aeaff) }
            Item.SPADE -> tool(Gear.SPADE)
            Item.SEED -> { oval(0,0,17,26,0xffc064);oval(7,-23,15,8,0x6dab47) }
            Item.APPLE -> snack(Food.BERRY)
            Item.TART -> snack(Food.TART)
            Item.LAMP -> tool(Gear.TORCH)
            Item.NET -> tool(Gear.NET)
            Item.PAINT -> { line(0,-10,0,28,11,0x72462f);box(-25,-29,50,26,3,0x339eb1);box(-24,-9,48,9,2,CREAM) }
            Item.PARCEL -> { box(-32,-26,64,52,6,0xb06438);box(-30,-25,60,42,3,0xe59651);box(-6,-26,12,52,2,CREAM) }
            Item.BELL -> {
                ring(0,-25,10,6,0xf8b139);dot(0,22,10,0x844223)
                oval(0,-2,24,27,0xc25b24)
                poly(0xed9134,-19,-14,19,-14,32,18,-32,18)
                box(-34,12,68,11,5,GOLD);line(-12,-12,-16,3,7,0xffda7f)
            }
            Item.MUSHROOM -> {
                box(-9,-4,18,36,7,CREAM)
                oval(0,-11,32,17,0xc8702f)
                for(i in -1..1) dot(i*14,-16+i%2*4,4,CREAM)
            }
            Item.MARSHMALLOW -> at(0,0,angle=fraction*315) {
                line(0,0,2,51,7,0x754024)
                box(-22,-19,44,39,9,if(fraction>0.55f) 0xe1a75c else CREAM)
                line(-12,-13,9,-13,5,WHITE)
            }
            Item.BAND -> { line(-21,-14,21,14,23,CREAM);dot(0,0,9,RED) }
            else -> { dot(0,0,21,INK);dot(0,0,16,GOLD);dot(-4,-4,6,WHITE) }
        }
    }
}
