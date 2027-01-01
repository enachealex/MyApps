package com.family.kidview.pier

import kotlin.math.*

/** The protocol uses the existing save ordinals for the ten valleys and twenty rooms. */
internal const val STREET=10
internal const val BEACH=11
internal const val BUILDING=12
internal val aliases=listOf("Otter","Robin","Badger","Seal","Wren","Fox","Orca","Bee","Lynx","Owl","Hare","Moose")
internal val ribbons=intArrayOf(0x116e67,0xb23651,0x6741a0,0x1e6597,0x943819,0xa12878)

internal data class PlayPose(val area:Int,val spot:Spot,val face:Float,val angle:Int,val moving:Boolean,
    val moss:Boolean,val wave:Boolean,val ride:Int,val uniform:Coat,val look:Look,val relay:Boolean) {
    val place get()=when(area) {
        STREET -> BayMap.district(spot).title
        BEACH -> "Pebble Pier"
        Zone.WILDS.ordinal -> Wilds.at(spot).title
        in 0..9 -> Zone.entries[area].title
        else -> Room.entries[area-BUILDING].title
    }
    val land get()=when(area) {
        STREET -> WorldRoads.streets
        in 0..9 -> WorldRoads.land(Zone.entries[area])
        else -> null
    }
}

internal data class Relay(val score:Int,val goal:Int,val count:Int,val wait:Boolean,val light:Spot?)
internal data class TeamFrame(val slot:Int,val peers:Map<Int,PlayPose>,val relay:Relay?)
internal class Teammate(var pose:PlayPose) {
    var spot=pose.spot
    var stride=0f
    fun update(next:PlayPose) {
        if(next.area!=pose.area || spot.distance(next.spot)>540) spot=next.spot
        pose=next
    }
    fun advance(dt:Float) {
        val d=spot.distance(pose.spot)
        val to=spot.toward(pose.spot,min(d,(d*12+16)*dt))
        stride+=spot.distance(to)*0.05f
        spot=to
    }
}

internal class FamilyPlay(private val bay:BayGame) {
    val members=mutableMapOf<Int,Teammate>()
    var slot=-1
        private set
    var playing=false
        private set
    var relay:Relay?=null
        private set
    val area get()=when {
        bay.atPier -> BEACH
        bay.life.room!=null -> BUILDING+bay.life.room!!.ordinal
        else -> bay.wild.zone?.ordinal ?: STREET
    }
    val here get()=if(bay.atPier) bay.pier.player else bay.here
    val light get()=relay?.takeIf { playing && it.count>=2 && !it.wait && area==Zone.PINES.ordinal }?.light
    val hint:String? get() {
        if(!playing) return null
        val r=relay ?: return "Firefly Relay • Connecting…"
        return when {
            r.score>=r.goal -> "Team win! All ${r.goal} fireflies • New round soon"
            r.count<2 -> "Waiting for a teammate • Join from Pause"
            r.wait -> "Caught it! ${r.score}/${r.goal} • Teammate’s turn"
            else -> "Your turn • Catch the glowing firefly • ${r.score}/${r.goal}"
        }
    }
    fun join() {
        bay.stop()
        bay.wild.quitCourse()
        bay.wild.pauseDuty()
        if(bay.wild.zone!=Zone.PINES) bay.wild.enter(Zone.PINES)
        playing=true
        relay=null
    }
    fun leave() { playing=false;relay=null }
    fun disconnect() {
        members.clear()
        relay=null
        slot=-1
    }
    fun pose():PlayPose {
        val w=bay.wild
        val room=bay.life.room
        val o=bay.life.outing
        val beach=bay.atPier
        val p=here
        val face=when { beach->bay.pier.facing; room!=null->o.face; w.zone!=null->w.face; else->bay.face }
        val angle=when { beach->0f; room!=null->o.heading; w.zone!=null->w.heading; else->bay.heading }
        val moving=when { beach->bay.pier.walking;room!=null->o.moving;w.zone!=null->w.moving;else->bay.moving }
        val ride=when {
            beach -> 0
            room==Room.SEA -> 7+bay.life.boat.ordinal
            room!=null -> 0
            bay.driving!=null -> 1+bay.driving!!.ordinal
            w.vehicle!=null -> 4+w.vehicle!!.ordinal
            else -> 0
        }
        return PlayPose(area,Spot(p.x.coerceAtLeast(0f),p.y.coerceAtLeast(0f)),face,
            (angle.roundToInt()%360+360)%360,moving,bay.moss,w.wave>0,ride,w.coat,bay.look,
            playing && area==Zone.PINES.ordinal)
    }
    fun receive(frame:TeamFrame) {
        slot=frame.slot
        members.keys.retainAll(frame.peers.keys)
        frame.peers.forEach { (id,point) -> members.getOrPut(id){ Teammate(point) }.update(point) }
        if(playing && frame.relay!=null) {
            if(frame.relay.score>(relay?.score ?: 0)) {
                bay.cue?.invoke(Cue.PEARL)
                if(frame.relay.wait || frame.relay.light==null) bay.wild.waveHello()
            }
            relay=frame.relay
        }
    }
    fun advance(dt:Float) {
        if(playing && area!=Zone.PINES.ordinal) leave()
        members.values.forEach { it.advance(dt) }
    }
    fun relative(m:Teammate):Spot? {
        if(area==m.pose.area) return m.spot
        val from=m.pose.land ?: return null
        val to=WorldRoads.land(bay.wild.zone)?.takeIf { area<=STREET } ?: return null
        return to.local(from.global(m.spot))
    }
}

internal fun PierArt.family(b:BayGame) {
    val f=b.team
    if(f.slot<0) return
    val t=if(b.atPier) b.pier.time else b.time
    val clip=c.clipBounds
    for((id,m) in f.members) {
        val p=f.relative(m) ?: continue
        if(!clip.intersects(p.x.toInt()-156,p.y.toInt()-280,p.x.toInt()+156,p.y.toInt()+140)) continue
        val peer=m.pose
        // Two children can start at exactly the same spawn point.
        val nudge=(1-p.distance(f.here)/96).coerceIn(0f,1f)
        val dx=if(id%2==0) -112 else 112
        at(p.x+dx*nudge,p.y+42*(id%3)*nudge) {
            val color=ribbons[id%ribbons.size]
            oval(0,0,48,13,color,178)
            when(peer.ride) {
                in 1..3 -> car(Ride.entries[peer.ride-1],peer.angle.toFloat(),true,peer.moss,t)
                in 4..6 -> at(0,0) {
                    c.scale(peer.face,1f)
                    transport(b.wild,Vehicle.entries[peer.ride-4],false)
                }
                in 7..8 -> at(0,0,angle=peer.angle.toFloat()) { vessel(Boat.entries[peer.ride-7],t) }
                else -> if(peer.moss) moss(t,m.stride,peer.face,peer.moving,heading=peer.angle.toFloat(),
                    look=peer.look,disguise=peer.uniform,waveTime=if(peer.wave) 1.25f else 0f)
                else pip(t,m.stride,peer.moving,peer.face,null,false,false,peer.look)
            }
            val height=when { peer.ride in 4..6 -> 185;peer.ride>0 -> 117;peer.moss -> 236;else -> 146 }
            at(0,-height,0.84f) { plaque(if(peer.wave) "Hello!" else aliases[id],peer.wave,color) }
        }
    }
    if(b.wild.wave>0 && (b.atPier || !b.moss || b.driving!=null)) at(f.here.x,f.here.y-154) { plaque("Hello!",true) }
    f.light?.let { p -> at(p.x,p.y) {
        val pulse=sin(t*5)
        oval(0,0,44,13,INK,87)
        ring(0,0,44+pulse*4,5,GOLD)
        at(0,-42+pulse*7) {
            dot(0,0,59,GOLD,64)
            dot(0,0,39,0xfff6a3,136)
            for(side in listOf(-1,1)) oval(19*side,-11+sin(t*18)*6,15,10,WHITE,228)
            dot(0,0,19,INK);dot(0,6,14,GOLD)
            for(side in listOf(-1,1)) dot(5*side,-7,3,WHITE)
            star(0,6,9,CREAM)
        }
    } }
}
