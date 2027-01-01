package com.family.kidview.pier

import kotlin.math.*

/** Streets have two lanes, a turning circle at each end, and coordinated crossing signals. */
internal class Traffic(val horizontal: Boolean, val road: Int, val number: Int, count: Int) {
    val style=(number*3+road*2+(if(horizontal) 1 else 0))%7
    val bus=style==6
    val length=if(bus) 88f else 63f
    private val first=if(horizontal) 182f else 224f
    private val end=if(horizontal) BayMap.WIDTH-196f else 3000f
    private val axis=if(horizontal) 600f+1080*road else 1104f+1520*road
    private val straight=end-first
    private val turn=PI.toFloat()*42
    private val circuit=2*(straight+turn)
    private var progress=(number+0.38f)*circuit/count
    var speed=0f
        private set
    var pos=Spot(0f,0f)
        private set
    var angle=0f
        private set
    var braking=false
        private set

    init { place() }

    private fun place() {
        val back=progress>=straight+turn
        val u=if(back) progress-straight-turn else progress
        val a=max(0f,u-straight)/42
        val offset=if(back) -1 else 1
        val longitudinal=(if(back) end else first)+offset*(min(straight,u)+42*sin(a))
        val side=axis+42*offset*cos(a)
        val heading=(if(back) 180 else 0)-a*180/PI.toFloat()
        pos=if(horizontal) Spot(longitudinal,side) else Spot(2*axis-side,longitudinal)
        angle=if(horizontal) heading else 90+heading
    }

    fun step(dt: Float, clock: Float, leader: Traffic, player: Spot?, pedestrians: List<Citizen>) {
        val sign=if(progress<straight+turn) 1 else -1
        val along=if(horizontal) pos.x else pos.y
        val side=if(horizontal) pos.y else pos.x
        var clearance=(leader.progress-progress+circuit)%circuit-length-leader.length-36
        val crossingCount=if(horizontal) 5 else 3
        for(i in 0 until crossingCount) {
            val x=if(horizontal) i*1520+1104 else road*1520+1104
            val y=if(horizontal) road*1080+600 else i*1080+600
            val d=((if(horizontal) x else y)-along)*sign
            if(d<length+85 || d>510) continue
            if(!green(clock,if(horizontal) i else road,if(horizontal) road else i,horizontal))
                clearance=min(clearance,d-length-99)
        }
        fun yieldTo(p: Spot,radius: Float) {
            if(abs((if(horizontal) p.y else p.x)-side)>radius+33) return
            val d=((if(horizontal) p.x else p.y)-along)*sign
            if(d>0) clearance=min(clearance,d-radius-length-20)
        }
        if(player!=null) yieldTo(player,52f)
        for(person in pedestrians) if(person.outside) yieldTo(person.pos,23f)
        val cruising=if(bus) 156f else 188f+style*8
        val target=min(cruising,sqrt(2*450f*max(0f,clearance)))
        braking=target<speed || target<20
        speed=if(speed<target) min(target,speed+210*dt) else max(target,speed-480*dt)
        progress=(progress+min(speed*dt,max(0f,clearance)))%circuit
        place()
    }
    companion object {
        // The all-red interval lets a bus finish crossing before the other lanes move.
        fun green(t: Float,col: Int,row: Int,horizontal: Boolean): Boolean {
            val phase=(t+col*2.2f+row*1.7f)%14
            return if(horizontal) phase<4.7f else phase in 7f..11.7f
        }
    }
}

internal class Citizen(val name: String, val job: String, val work: Place, val shirt: Int) {
    private val i=work.ordinal
    val complexion=when(i%4) { 0->0xaa6348; 1->0xffcf95; 2->0x804233; else->0xe39565 }
    val hair=when(i%3) { 0->0x35283a; 1->0xa4472c; else->0x553221 }
    val style get()=i%4
    var pos=work.point
    var outside=true
    var working=false
    var visiting=false
    var walking=false
    var activity=""
    var face=1
    var gait=0f
    private val desk=Spot(work.point.x-(if(work==Place.HOME) 130 else 0),work.point.y-105)
    private val turn=work.point.x+195
    private val lunch=Spot(work.point.x-270,work.point.y+205)
    private val xHome=work.point.x+if(work.col==0) 575 else -545
    private val home=Spot(xHome,work.point.y+283)
    private val sidewalk=work.point.y+153
    private val commute=listOf(home,Spot(xHome,sidewalk),Spot(turn,sidewalk),
        Spot(turn,desk.y),desk)
    private val picnic=listOf(desk,Spot(turn,desk.y),Spot(turn,sidewalk),
        Spot(lunch.x,sidewalk),lunch)
    private val stroll=listOf(home,Spot(xHome,sidewalk),Spot(work.point.x+92,sidewalk),
        Spot(work.point.x+92,work.point.y+248))
    private fun walk(points: List<Spot>,u: Float) {
        walking=true
        val f=u.coerceIn(0f,0.99999f)*(points.size-1)
        val start=points[f.toInt()]
        val end=points[f.toInt()+1]
        pos=start.toward(end,start.distance(end)*(f-f.toInt()))
        if(start.x!=end.x) face=if(start.x<end.x) 1 else -1
    }

    /** Derive the complete routine from the save clock, even after a nap or a trip inside. */
    fun schedule(elapsed: Float) {
        if(visiting) return
        val t=elapsed-(i*7%11)
        gait=t*8+i
        walking=false
        outside=true
        working=false
        activity=when {
            t<0 -> { pos=home; "getting ready for work" }
            t<23 -> { walk(commute,t/23); "on the way to work" }
            t<86 || t in 125f..198f -> {
                pos=desk
                working=true
                outside=work==Place.HOME
                "working at ${work.title}"
            }
            t<100 -> { walk(picnic,(t-86)/14); "out for lunch" }
            t<111 -> { pos=lunch; "having a picnic" }
            t<125 -> { walk(picnic,1-(t-111)/14); face=-face; "back to work" }
            t<221 -> { walk(commute,1-(t-198)/23); face=-face; "heading home" }
            t<265 -> { walk(stroll,(t-221)/44); "on an evening walk" }
            t<303 -> { walk(stroll,1-(t-265)/38); face=-face; "going home for the night" }
            else -> { outside=false; pos=home; "asleep" }
        }
    }
}

internal class StreetLife {
    val residents=listOf(
        Citizen("Maya","gardener",Place.HOME,0x278975),
        Citizen("Eli","ski coach",Place.RIDGE,0xd45343),
        Citizen("Iris","astronomer",Place.STARS,0x6952a7),
        Citizen("Ash","trail guide",Place.WOODS,0x408644),
        Citizen("Leo","postmaster",Place.POST,0x255ea8),
        Citizen("Nell","farmer",Place.FARM,0xc85043),
        Citizen("Sam","angler",Place.LAKE,0xe48626),
        Citizen("Ola","deckhand",Place.FERRY,0x33669f),
        Citizen("Dev","mechanic",Place.GARAGE,0x008e93),
        Citizen("Flo","florist",Place.BLOOM,0xd14a77),
        Citizen("Noah","photographer",Place.KITE,0xdf7335),
        Citizen("Uma","clockmaker",Place.CLOCK,0x376ea5),
        Citizen("Zig","naturalist",Place.MOTH,0x007757),
        Citizen("Lee","treasure hunter",Place.YARD,0x8e588a),
        Citizen("Finn","lighthouse keeper",Place.BEACON,0xbc5045))
    private val streets=List(8) { road ->
        val count=if(road<3) 14 else 6
        List(count) { Traffic(road<3,if(road<3) road else road-3,it,count) }
    }
    val vehicles=streets.flatten()
    fun step(dt: Float, bay: BayGame) {
        val listener=bay.speaker?.neighbor?.person
        for(person in residents) if(person!==listener) person.schedule(bay.life.elapsed)
        val player=bay.player.takeIf { bay.life.room==null && !bay.atPier }
        for(lane in streets) for((i,car) in lane.withIndex())
            car.step(dt,bay.time,lane[(i+1)%lane.size],player,residents)
    }
}
