package com.family.kidview.pier

import kotlin.math.*

internal enum class PocketItem(val title:String) { MAP("Map"), BOOK("Journal"), PHONE("Phone") }

internal fun BayGame.unpack(item:PocketItem) {
    if(atPier || wild.challenge || wild.course!=null) return
    begin(when(item) {
        PocketItem.MAP -> PaperMap(this)
        PocketItem.BOOK -> FieldJournal(this)
        PocketItem.PHONE -> BayPhone(this)
    })
    wild.act(Motion.REACH)
    cue?.invoke(Cue.KICK)
}

/** Held objects use the live scene's camera and pointer ownership. A tap outside
 * returns to walking. A cancelled touch never selects a place, page or contact. */
internal abstract class PocketPlay(val bay:BayGame,w:Float,h:Float):LocalPlay(
    Spot(bay.here.x,bay.here.y-82),w,h
) {
    protected var down:Spot?=null
    protected var finger:Spot?=null
    protected var age=0f
    protected val opening get()=min(1f,age*4)
    override fun tick(dt:Float) { age+=dt }
    override fun press(p:Spot):Boolean {
        if(bay.play!==this || abs(p.x)>width/2+8 || abs(p.y)>height/2+8) return false
        down=p;finger=p
        return true
    }
    override fun move(p:Spot) { if(down!=null) finger=p }
    override fun lift(p:Spot) {
        val start=down ?: return
        cancel()
        if(bay.play===this) release(start,p)
    }
    override fun cancel() { down=null;finger=null }
    protected abstract fun release(start:Spot,end:Spot)
    protected fun leave(action:()->Unit) {
        if(bay.play!==this) return
        bay.putAway()
        action()
    }
    protected fun click() { bay.cue?.invoke(Cue.KICK) }
    protected fun PierArt.thumb(x:Int,y:Int,side:Int) {
        at(x,y,angle=side*25f) {
            if(bay.moss) {
                line(0,17,0,38,19,0x77391f)
                oval(0,10,20,22,0x9b542d)
                oval(0,-2,16,22,0xf4b375)
                oval(3,-10,9,9,0xffcd96)
            } else {
                oval(0,3,21,23,RED)
                poly(CREAM,-7,-18,6,-18,0,-3)
            }
        }
    }
}

internal fun PierArt.pocketIcon(item:PocketItem,ringing:Boolean=false) {
    when(item) {
        PocketItem.MAP -> {
            poly(0x5a352c,-41,-26,-13,-35,13,-24,41,-34,41,26,13,37,-13,26,-41,35)
            for(i in -1..1) {
                val x=i*26
                val slope=if(i==0) 9 else -9
                poly(if(i==0) 0xe8cf95 else CREAM,x-13,-28-slope/2,x+13,-28+slope/2,x+13,28+slope/2,x-13,28-slope/2)
                line(x-10,13-slope,x+9,9+slope,8,0x5dbabe)
            }
            dot(-24,-9,11,0x79ae62)
            poly(RED,3,-6,26,-6,15,17);dot(15,-11,14,RED);dot(15,-11,6,CREAM)
        }
        PocketItem.BOOK -> {
            box(-29,-35,58,74,8,0x763b29)
            box(-26,-30,53,64,6,CREAM)
            box(-29,-39,59,65,7,0x15726c)
            line(-19,-35,-19,23,4,0x55bb96)
            star(5,-9,16,GOLD)
            poly(RED,9,23,21,23,21,43,15,38,9,43)
        }
        PocketItem.PHONE -> {
            box(-25,-41,50,82,11,0x202f4a)
            box(-21,-36,42,72,8,0x65c7cb)
            box(-9,-36,18,6,3,INK)
            dot(0,0,18,0x137c53)
            at(0,0,0.54f) { handset(WHITE) }
            line(-7,31,7,31,3,WHITE)
            if(ringing) { dot(22,-32,13,RED);text("!",22,-25,19,WHITE) }
        }
    }
}

internal fun PierArt.handset(color:Int) {
    at(0,0,angle=-43f) {
        line(-9,-14,-12,0,9,color);line(-12,0,-9,14,9,color)
        box(-13,-23,20,14,5,color)
        box(-13,9,20,14,5,color)
    }
}

internal fun PierArt.pill(s:String,x:Number,y:Number,w:Number,h:Number,tone:Int,ink:Int=CREAM,size:Int=22) {
    val span=w.toFloat()
    val tall=h.toFloat()
    box(x.toFloat()-span/2,y.toFloat()-tall/2,span,tall,min(17f,tall/2),tone)
    val font=fitText(s,size,span-10)
    text(s,x,y.toFloat()+font*0.35f,font,ink)
}

internal fun PierArt.pageArrow(x:Int,y:Int,side:Int) {
    dot(x,y+3,25,INK,60)
    dot(x,y,25,0x226462)
    line(x-5*side,y-10,x+6*side,y,5,CREAM)
    line(x+6*side,y,x-5*side,y+10,5,CREAM)
}
