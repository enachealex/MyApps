package com.family.kidview.pier

import kotlin.math.*

/** One counter, with a scale for groceries and a coin tray. Scans and tender
 * are provisional. Only the final drop can call the existing sale logic. */
internal class Register private constructor(
    val bay:BayGame, center:Spot, private val label:String,
    private val price:Int, private val grocery:Boolean, private val settle:()->Boolean
):LocalPlay(center,470f,296f) {
    private val life=bay.life
    private val cart=if(grocery) Food.groceries.associateWith { life.inCart(it) }.toMutableMap() else mutableMapOf()
    private val queue=cart.flatMap { (food,n) -> List(n) { food } }.toMutableList()
    private var packed:Food?=null
    private var tender=0
    private var flash=0f
    private var held:Spot?=null
    private var value=0
    private var start:Spot?=null
    private var tip=""
    val next get()=queue.firstOrNull()
    val total get()=if(grocery) cart.entries.sumOf { (food,n) -> n*food.price } else price
    val due get()=total-tender
    val source=Spot(-143f,48f)
    val scanner=Spot(60f,31f)
    val returns=Spot(-146f,-86f)
    val tray=Spot(138f,39f)
    fun coinSpot(i:Int)=Spot(-170f+93*i,49f)
    // Even a big purchase takes only a handful of drags. Exact change is always possible.
    val stacks get()=listOf(1,5,10,25,50,100,250,500).filter { it<=due }.takeLast(2).plus(due)
        .distinct().filter { it>0 }
    override val hint get()=when {
        tip.isNotEmpty() -> tip
        next!=null -> "Slide the ${next!!.title.lowercase()} onto the scanner or up to put it back."
        due>bay.coins -> "Short by ${due-bay.coins} coins. Leave to keep your money."
        else -> "Drag coins to the green tray. $due left to pay."
    }
    private fun matches()=bay.play===this && (!grocery || life.room==Room.MARKET && cart.all { (food,n) -> n==life.inCart(food) })
    override fun press(p:Spot):Boolean {
        if(!matches() || abs(p.x)>245 || abs(p.y)>162) return false
        cancel()
        tip=""
        val i=stacks.indices.firstOrNull { p.distance(coinSpot(it))<50 }
        if(next!=null && p.distance(source)<81 || next==null && i!=null) {
            value=if(next!=null) 0 else stacks[i!!]
            start=p
            held=p
        }
        return true
    }
    override fun move(p:Spot) { if(start!=null) held=p }
    override fun cancel() { start=null;held=null }
    override fun tick(dt:Float) { flash=max(0f,flash-dt) }
    override fun lift(p:Spot) {
        val origin=start ?: return
        cancel()
        if(!matches() || origin.distance(p)<44) return
        val f=next
        if(f!=null) {
            when {
                p.distance(returns)<71 -> {
                    life.basket(f,-1)
                    cart[f]=life.inCart(f)
                    if(total==0) { bay.putAway(); return }
                }
                p.distance(scanner)<84 -> {
                    packed=f
                    flash=0.55f
                    bay.cue?.invoke(Cue.KICK)
                }
                else -> return
            }
            queue.removeAt(0)
            if(next!=null || due<=bay.coins) return
            // Keep the whole basket editable when the child cannot pay.
            queue.addAll(cart.flatMap { (food,n) -> List(n) { food } })
            packed=null
            tip="Short by ${due-bay.coins} coins. Slide items up to put them back."
            return
        }
        if(p.distance(tray)>82 || value !in 1..due || bay.coins<total) return
        if(value<due) {
            tender+=value
            bay.cue?.invoke(Cue.KICK)
            return
        }
        // Clear ownership before invoking the callback. It may start another activity.
        val amount=total
        bay.putAway()
        if(settle()) {
            bay.receipt=Receipt(amount,bay.here)
            bay.wild.act(Motion.CHEER)
        } else life.notice("Sale canceled. Check your bag and coins.")
    }

    override fun draw(a:PierArt,t:Float):Unit=with(a) {
        oval(0,121,225,30,INK,60)
        box(-231,-60,462,201,23,0x7c4236)
        box(-231,-71,462,190,23,0xd38a4f)
        box(-224,-65,448,177,21,0xffcf84)
        for(i in 0..4) line(-216,-40+i*35,216,-40+i*35,3,0xeab16b)
        // Enamel till and backlit receipt.
        box(-55,-145,279,137,23,0x22515a)
        box(-55,-145,279,119,23,0x248880)
        box(-44,-134,257,94,16,0x163c40)
        text(if(grocery) "Clover Market" else label,84,-104,20,CREAM)
        val display=if(next!=null) "Total   $total" else "Due   $due"
        at(0,-76,1f) { coin() }
        text(display,111,-58,34,0x97ffba)
        if(next!=null) {
            box(-222,-132,151,94,16,0xad5943)
            box(-214,-124,135,76,13,0x814432)
            text("Return",-146,-78,25,CREAM)
            box(-211,-6,138,110,16,0xb05734)
            for(i in -2..2) box(-153+i*25,14,14,74,6,0xf8934b)
            box(-215,-8,146,21,7,0xffb04f)
            box(-73,-5,273,103,16,0x41656b)
            box(-57,4,234,75,10,0x193a41)
            val scan=if(flash>0) 0x70f8b4 else 0xff6761
            for(i in -3..3) line(59+i*23,16,59+i*23,66,5,0x2a5457)
            val beam=41+22*sin(t*5)
            line(-47,beam,167,beam,14,scan,75)
            line(-47,beam,167,beam,4,scan)
            trailArrow(Spot(-89f,40f),Spot(36f,40f))
            text("Scan",66,104,20,CREAM)
            if(held==null) at(source.x,source.y+3*sin(t*4),1.34f) { snack(next!!) }
            dot(-199,87,23,INK)
            text(queue.size.toString(),-199,95,21,WHITE)
            if(flash>0) packed?.let { food ->
                at(104+134*(1-flash/0.55f),27-70*sin(flash*5.7f),flash*1.8f) { snack(food) }
            }
        } else {
            box(-222,-124,152,92,16,0x86422e)
            box(-222,-129,152,81,16,0xbd6635)
            text("Wallet",-146,-100,21,CREAM)
            text((bay.coins-tender).toString(),-146,-66,28,GOLD)
            box(57,-14,160,118,20,0x175d54)
            box(64,-9,146,98,14,0x35a978)
            box(76,2,122,75,12,0x187257)
            text("Pay",137,50,29,CREAM)
            for((i,n) in stacks.withIndex()) {
                val p=coinSpot(i)
                oval(p.x,p.y+12,44,39,INK,66)
                if(held==null || n!=value) at(p.x,p.y) { money(n) }
            }
            trailArrow(Spot(31f,0f),Spot(95f,16f))
        }
        held?.let { p -> at(p.x,p.y-16,1.24f) { if(value==0) next?.let { snack(it) } else money(value) } }
    }

    private fun PierArt.money(n:Int) {
        dot(0,6,40,0xac622c)
        dot(0,0,40,GOLD)
        ring(0,0,34,4,0xffefab)
        text(n.toString(),0,10,if(n>99) 23 else 30,0x783719)
    }

    companion object {
        fun market(l:BayLife) {
            if(l.items==0) {
                if(!l.checkout()) l.notice("Find groceries on the shelves first.")
                return
            }
            l.bay.begin(Register(l.bay,Spot(251f,543f),"Clover Market",0,true,l::checkout))
        }
        fun sale(b:BayGame,center:Spot,label:String,cost:Int,finish:()->Boolean) {
            if(cost<=0 || cost>b.coins) { b.life.notice("You need $cost coins for $label."); return }
            b.begin(Register(b,center,label,cost,false,finish))
        }
    }
}

/** Brief confirmation in the world. The player can walk away immediately. */
internal class Receipt(val coins:Int,val position:Spot,var remaining:Float=1.55f) {
    fun draw(a:PierArt) = with(a) {
        val progress=(1f-remaining/1.55f).coerceIn(0f,1f)
        val size=min(1f,min(progress*9,(1-progress)*5))
        at(position.x,position.y-202-42*progress,size) {
            box(-91,-31,182,63,15,INK,80)
            box(-91,-37,182,63,15,CREAM)
            dot(-56,-6,23,0x18815c)
            line(-67,-6,-59,3,7,WHITE)
            line(-59,3,-45,-14,7,WHITE)
            at(-7,-6,1.03f) { coin() }
            text("−$coins",45,3,25,INK)
            for(i in -1..1 step 2) star(i*106,-12-18*progress,12,GOLD,4)
        }
    }
}

/** Slide an actual dish from the counter to the order bell or the stove. */
internal class ServingBoard(private val l:BayLife,station:Station):LocalPlay(
    Spot(station.pos.x.coerceIn(264f,936f),if(station.pos.y<400) 244f else 524f),454f,270f
) {
    private val kitchen=station==Station.OVEN || station==Station.KITCHEN
    val target=Spot(0f,-79f)
    private var selected:Food?=null
    private var hand:Spot?=null
    private var note=""
    override val hint get()=note.ifEmpty {
        when {
            selected!=null && kitchen -> selected!!.ingredients.joinToString(" + ") { "${it.title} (${l.count(it)})" }
            kitchen -> "Drag a dish to the pan to cook it."
            else -> "Slide a dish up to the bell, then pay at the till."
        }
    }
    fun place(i:Int)=Spot((i-1)*144f,46f)
    override fun press(p:Spot):Boolean {
        if(abs(p.x)>239 || abs(p.y)>142) return false
        note=""
        selected=Food.meals.firstOrNull { p.distance(place(Food.meals.indexOf(it)))<74 }
        hand=p
        return true
    }
    override fun move(p:Spot) { hand=p }
    override fun cancel() { hand=null;selected=null }
    override fun lift(p:Spot) {
        val f=selected ?: return
        cancel()
        if(l.bay.play!==this) return
        note=when {
            l.count(f)>=99 -> "Your pack is full of ${f.title.lowercase()}."
            kitchen && !l.canCook(f) -> "For ${f.title.lowercase()} bring "+f.ingredients.joinToString(" and ") { it.title.lowercase() }+"."
            !kitchen && f.price>l.bay.coins -> "You need ${f.price-l.bay.coins} more coins."
            p.distance(target)>85 -> "${f.title} • Slide it up to the ${if(kitchen) "pan" else "bell"}."
            else -> {
                if(kitchen) l.bay.begin(Stove(l,f))
                else l.bay.let { b -> Register.sale(b,center,f.title,f.price) { l.buyMeal(f) } }
                ""
            }
        }
    }
    override fun draw(a:PierArt,t:Float):Unit=with(a) {
        box(-220,-40,440,170,24,0x955433)
        box(-220,-48,440,162,24,0xffd69d)
        at(0,-79) {
            oval(0,32,81,14,INK,82)
            if(kitchen) {
                line(42,0,127,0,19,INK)
                oval(0,1,74,48,INK)
                oval(0,-5,60,37,0x496169)
            } else {
                line(0,-43,0,-10,10,INK)
                box(-14,-47,28,12,6,RED)
                oval(0,6,50,39,GOLD)
                oval(-13,-9,18,8,CREAM)
                box(-64,12,128,16,8,INK)
            }
        }
        for((i,f) in Food.meals.withIndex()) at(place(i).x,33) {
            oval(0,6,63,47,0xc58e62)
            oval(0,0,63,46,WHITE)
            oval(0,-1,55,38,0xffedcb)
            if(selected!=f) at(0,-4,1.15f) { snack(f) }
            if(kitchen) for((j,ing) in f.ingredients.withIndex()) at(-24+j*48,59,0.65f) {
                dot(0,0,30,if(l.count(ing)>0) 0x90c87c else 0xce7c60)
                snack(ing)
            } else {
                at(-18,58,0.78f) { coin() }
                text(f.price.toString(),17,68,24,INK)
            }
        }
        selected?.let { food -> hand?.let { p ->
            trailArrow(p,target)
            at(p.x,p.y-11,1.27f) { snack(food) }
        } }
    }
}
