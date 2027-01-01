package com.family.kidview.pier

import kotlin.math.*

internal class Stove(private val life:BayLife,meal:Food):LocalPlay(
    Spot(if(life.room==Room.CAFE) 284f else 723f,212f),540f,284f) {
    val pan=Griddle(meal)
    override val hint get()=pan.hint
    private fun pt(p:Spot)=Spot(320+p.x/0.82f,166+p.y/0.82f)
    override fun press(p:Spot):Boolean {
        pan.press(pt(p))
        return abs(p.x)<277 && abs(p.y)<149
    }
    override fun move(p:Spot)=pan.move(pt(p))
    override fun lift(p:Spot) {
        pan.release(pt(p))
        if(pan.ready && life.bay.play===this) {
            life.bay.play=null
            if(life.cook(pan.meal)) life.bay.wild.act(Motion.CHEER)
        }
    }
    override fun cancel()=pan.cancel()
    override fun draw(a:PierArt,t:Float)=a.at(-262,-136,0.82f) { a.drawGriddle(pan,t) }
    override fun tick(dt:Float)=pan.tick(dt)
}

/** Cards at home, stocking the market, and filling a basket all use real
 * inventory and the same source-to-destination drag. */
internal class CounterPlay(val life:BayLife,val station:Station?,val meal:Food?=null):LocalPlay(
    when(station) {
        null -> Spot(life.outing.pos.x.coerceIn(242f,958f),if(life.outing.pos.y>=401) life.outing.pos.y-230 else life.outing.pos.y+139)
        Station.STOCK -> Spot(925f,601f)
        else -> Spot(station.pos.x.coerceIn(248f,952f),212f)
    },451f,241f) {
    private val bay=life.bay
    private val h=bay.friends
    private val pairs=station==null
    private val stock=station==Station.STOCK
    private val items=if(pairs) h.cards else if(stock) Food.groceries else listOfNotNull(meal)
    private var chosen=-1
    private var hand:Spot?=null
    private var miss=-1
    override val hint get()=when {
        stock -> "Slide the ${life.requested.title.lowercase()} onto the shelf • ${life.stock}/4"
        pairs && miss>=0 -> "That was ${items[miss].title.lowercase()} • Try another card"
        pairs -> "Drag a bottom card to the gold one • ${h.pairs.countOneBits()}/3"
        else -> "Drag the ${meal!!.title.lowercase()} into the basket"
    }
    fun source(i:Int)=when {
        pairs -> Spot((i%3-1)*131f,if(i<3) -54f else 55f)
        stock -> Spot((i-1.5f)*102,61f)
        else -> Spot(-115f,0f)
    }
    val target get()=when {
        pairs -> source(h.lead ?: 0)
        stock -> Spot(0f,-57f)
        else -> Spot(109f,0f)
    }
    override fun press(p:Spot):Boolean {
        chosen=items.indices.firstOrNull { (!pairs || it>2 && !h.matched(it)) && p.distance(source(it))<54 } ?: -1
        if(chosen>=0) hand=p
        return abs(p.x)<235 && abs(p.y)<130
    }
    override fun move(p:Spot) { if(chosen>=0) hand=p }
    override fun lift(p:Spot) {
        if(chosen>=0 && p.distance(target)<60 && p.distance(source(chosen))>68) {
            val item=items[chosen]
            val close=when {
                pairs -> {
                    miss=if(h.match(chosen)) -1 else chosen
                    bay.cue?.invoke(Cue.PICKUP)
                    !h.canPlay
                }
                stock -> life.sort(item)
                else -> { life.basket(item,1); true }
            }
            if(close) bay.play=null
        }
        cancel()
    }
    override fun cancel() { chosen=-1; hand=null }
    override fun draw(a:PierArt,t:Float)=with(a) {
        if(station?.food!=null) {
            box(-194,-75,388,163,31,0x6b4633,162)
            box(-194,-82,388,157,31,0xffdd98)
            box(-184,-72,368,137,25,0xaa6743)
            for(i in -2..2) line(-175,i*25,175,i*25,2,0xcd8454)
            dot(-115,0,51,CREAM)
            text("+1",3,-16,21,CREAM)
        }
        if(pairs || stock) {
            box(-220,-112,440,224,18,0x754637)
            for(i in 0..4) box(-214,-106+i*43,428,41,6,0xc38850)
        }
        at(target.x,target.y) {
            if(stock) {
                box(-133,-44,266,78,6,0x673c2d)
                box(-141,23,282,16,4,0xffcd83)
                snack(life.requested)
            } else if(!pairs) {
                ring(0,-9,38,9,0x653721);box(-50,-16,100,57,8,0xb76d3d)
                for(i in 0..2) box(-51,-13+17*i,102,10,4,0xffc863)
                trailArrow(Spot(-167f,0f),Spot(-52f,0f))
            }
            ring(0,0,51+sin(t*5)*4,5,GOLD)
        }
        fun tile(i:Int,p:Spot) {
            at(p.x,p.y) {
                if(pairs) {
                    val match=h.matched(i)
                    box(-43,-42,86,84,12,if(match) TEAL else if(i==h.lead) GOLD else if(i==miss) 0xfbb19e else INK)
                    if(match || i==h.lead || i==miss) snack(items[i]) else star(0,0,22,CREAM)
                } else { shadow(37);snack(items[i]) }
            }
        }
        for(i in items.indices) if(chosen!=i) tile(i,source(i))
        hand?.let { tile(chosen,it) }
        Unit
    }
}
