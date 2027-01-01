package com.family.kidview.pier

import kotlin.math.*

internal enum class Happening(val title:String,val hint:String,val goal:Int,val tint:Int) {
    DUCKS("Duck parade","Lead each duckling to the big duck. Pull the family home.",3,0x008371),
    BUBBLES("Bubble party","Swipe through six floating bubbles.",6,0x5069b1),
    KITES("Kite chase","Pull the kite string down at each stop.",3,0xc34749),
    SHELLS("Shell game","Watch the crab hide. Slide its shell up twice.",2,0x9c4982),
    STARS("Star shower","Sweep through five falling stars.",5,0x5951a9),
    LIGHTS("Lantern launch","Flick each glowing lantern up into the sky.",3,0xb74935)
}

internal fun Place.favorSpot():Spot {
    val candidates=listOf(-305 to -235,505 to -180,515 to 132,-585 to -105,-575 to 281,0 to 303)
    return candidates.map { (x,y)->Spot(point.x+x,point.y+y) }.first { p ->
        BayMap.open(p) && p.distance(lantern)>143 && Gear.byDistrict[this]?.points.orEmpty().none { it.distance(p)<147 } &&
            Room.doors.none { it.entrance.distance(p)<205 }
    }
}

/** A fair stays in the district where it appeared until the next dawn. No real-time deadlines. */
internal class StreetFair(val kind:Happening,val place:Place,progress:Int,val seed:Int) {
    val center:Spot
    init {
        val c=place.point
        val obstacles=listOf(place.lantern,place.favorSpot(),Gear.planter)+Gear.byDistrict[place]?.points.orEmpty()+
            Room.doors.filter { it.district==place }.map { it.entrance }+
            Friend.entries.filter { it.walk==place }.map { it.meeting }
        val options=listOf(-473 to 239,-248 to 235,-47 to 233,-463 to -247,-487 to 174)
        center=options.map { (x,y)->Spot(c.x+x,c.y+y) }.filter { p ->
            listOf(-174,0,174).all { dx -> BayMap.open(Spot(p.x+dx,p.y)) }
        }.maxBy { p -> obstacles.minOf { p.distance(it) }.coerceAtMost(232f) }
    }
    val viewingSpot:Spot
        get() = listOf(-203,203).map { Spot(center.x+it,center.y+52) }
            .firstOrNull { BayMap.open(it) && !BayMap.onRoad(it) && it.distance(place.lantern)>85 }
            ?: Spot(center.x,center.y+70)
    var count=progress.coerceIn(0,kind.goal)
        private set
    val complete get()=count==kind.goal
    val pay get()=12+kind.goal*2
    val reflex get()=kind==Happening.BUBBLES || kind==Happening.STARS
    var flash=0f
    var last:Spot=center
    var firstDuck=0
    private val cooldown=FloatArray(5)
    private var trail=mutableListOf<Spot>()
    val followers:List<Spot> get()=trail
    val phase get()=(seed+count*2)%3
    val target get()=when(kind) {
        Happening.DUCKS -> when(count) { 0->0; 1->2-firstDuck; else->1 }
        Happening.KITES -> when(count) { 0 -> 0; 1 -> 2; else -> 1 }
        else -> phase
    }
    fun point(i:Int,t:Float):Spot {
        val x=center.x
        val y=center.y
        if(reflex) {
            val u=(t*(if(kind==Happening.STARS) 0.36f else 0.27f)+i*0.413f)%1
            return Spot(x+(i-2)*67+14*sin(t*2+i),y-19-(if(kind==Happening.STARS) 1-u else u)*188)
        }
        return Spot(x+(i-1)*109,y-when(kind) {
            Happening.KITES -> 85+19*sin(t*3)
            Happening.LIGHTS -> 35f
            else -> 21f
        })
    }
    fun visible(i:Int)=when {
        complete -> false
        reflex -> cooldown[i]<=0
        kind==Happening.KITES -> i==target
        kind==Happening.DUCKS -> i==1 || count==0 || count==1 && i!=firstDuck
        kind==Happening.LIGHTS -> (0 until count).none { (seed+it*2)%3==i }
        else -> true
    }
    fun peek(t:Float)=t%3.6f<1.6f
    fun tick(bay:BayGame,dt:Float) {
        flash=max(0f,flash-dt)
        for(i in cooldown.indices) cooldown[i]-=dt
        if(kind!=Happening.DUCKS || complete) return
        if(bay.district!=place || bay.driving!=null) { trail.clear(); return }
        while(trail.size<count) trail.add(bay.player)
        var p=bay.player
        for(i in trail.indices) {
            val d=p.distance(trail[i])
            if(d>57) trail[i]=trail[i].toward(p,min(d-57,345*dt))
            p=trail[i]
        }
    }
    fun inReach(bay:BayGame)=bay.district==place && bay.driving==null && bay.life.room==null &&
        !bay.atPier && bay.player.distance(center)<248
    fun hit(p:Spot,t:Float):Int? {
        val i=(0 until if(reflex) 5 else 3).filter(::visible).minByOrNull { point(it,t).distance(p) } ?: return null
        return i.takeIf { point(it,t).distance(p)<if(reflex) 49 else 57 }
    }
    fun play(bay:BayGame,i:Int) {
        if(complete || !inReach(bay) || i !in 0 until (if(reflex) 5 else 3) || !visible(i)) return
        if(kind==Happening.SHELLS && peek(bay.time)) {
            bay.say("Wait for the crab to hide!")
            return
        }
        if(!reflex && i!=target && !(kind==Happening.DUCKS && i!=1 && count==0)) {
            bay.say(when(kind) {
                Happening.SHELLS -> "Watch for the crab to peek out again"
                Happening.DUCKS -> "Find the little ducklings first"
                else -> "Look for the golden ring"
            })
            return
        }
        if(kind==Happening.DUCKS && count==0) firstDuck=i
        last=point(i,bay.time)
        flash=0.85f
        cooldown[i]=1f
        count++
        if(complete) {
            flash=2f
            trail.clear()
            bay.town.celebrate(this)
        } else bay.life.notice(when {
            kind==Happening.DUCKS && count==2 -> "Both found! Lead them to the big duck"
            else -> "${kind.title} • $count/${kind.goal}"
        },Cue.PICKUP)
    }
}
