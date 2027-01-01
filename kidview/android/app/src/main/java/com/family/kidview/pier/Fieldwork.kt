package com.family.kidview.pier

import kotlin.math.*

internal enum class Gear(val title: String,val verb: String,val place: Place,val color: Int) {
    CAN("Watering can","Water",Place.BLOOM,0x15a3a4),
    CAMERA("Camera","Snap",Place.KITE,0x485977),
    WRENCH("Wrench","Repair",Place.CLOCK,0x6193b7),
    NET("Moth net","Survey",Place.MOTH,0x8f6fc9),
    SPADE("Spade","Dig",Place.YARD,0xe58445),
    TORCH("Lantern","Light",Place.BEACON,0xffbd39);

    val points = listOf(
        Spot(place.point.x-488,place.point.y-223),
        Spot(place.point.x+539,place.point.y+215),
        Spot(place.point.x-212,place.point.y+288))
    val guarded get() = this==NET || this==CAMERA || this==SPADE
    val mask get() = 1 shl ordinal
    fun flag(index: Int)=1 shl (ordinal*3+index)
    companion object {
        val byDistrict=entries.associateBy { it.place }
        val canStart=Spot(485f,524f)
        val planter=Spot(936f,829f)
    }
}

internal class WatchBird(private val anchor: Spot, private val offset: Float) {
    var pos=anchor
    var heading=0f
    var distracted=false
    var danger=false
    fun step(t: Float,dt: Float,decoy: Spot?) {
        val phase=t*0.91f+offset
        val aim=decoy ?: Spot(anchor.x+92*cos(phase),anchor.y+43*sin(phase*2))
        distracted=decoy!=null
        val next=pos.toward(aim,330*dt)
        heading=if(decoy==null) sin(phase)*2.15f+offset else atan2(aim.y-pos.y,aim.x-pos.x)
        pos=next
    }
    fun sees(p: Spot,reach: Float): Boolean {
        val d=p.distance(pos)
        if(d>reach || distracted) return false
        val dot=(p.x-pos.x)*cos(heading)+(p.y-pos.y)*sin(heading)
        return dot>d*cos(0.58f)
    }
}

internal class Hideout(val gear: Gear) {
    private val center=gear.place.point
    val bushes=listOf(Spot(center.x-480,center.y+152),Spot(center.x+98,center.y+266),
        Spot(center.x+595,center.y-145),Spot(center.x-269,center.y-277))
    val birds=listOf(WatchBird(Spot(center.x-561,center.y-119),0f),
        WatchBird(Spot(center.x-68,center.y+227),3.14f), WatchBird(Spot(center.x+584,center.y+137),1.57f))
}

internal class Fieldwork(private val bay: BayGame, read: (String)->String?) {
    private var owned=read("tools")?.toIntOrNull()?.and(63) ?: 0
    var equipment=Gear.entries.find { it.name==read("hand") && has(it) }
        private set
    private var progress=read("sites")?.toIntOrNull()?.and(0x3ffff) ?: 0
    private var flowers=read("flowers")=="1"
    var quiet=read("quiet")=="1"
        private set
    val loose=mutableMapOf<Gear,Spot>()
    val areas=Gear.entries.filter { it.guarded }.associate { it.place to Hideout(it) }
    val area get()=areas[bay.district]
    var alert=0f
        private set
    var hidden=false
        private set
    var decoy: Spot?=null
        private set
    private var decoyTime=0f
    var throwing=false
        private set
    private var grace=0f
    val covered get()=quiet && bay.driving==null
    val watch get()=area!=null && bay.driving==null && bay.life.room==null
    var effect: Spot?=null
    var sparkle=0f
    var effectGear: Gear?=null
    private var pending: (() -> Unit)?=null
    var interaction:ToolUse?=null
        private set

    init {
        for(g in Gear.entries) {
            if(has(g)) continue
            val data=read("drop${g.ordinal}")?.split(',')
            val x=data?.getOrNull(0)?.toFloatOrNull()
            val y=data?.getOrNull(1)?.toFloatOrNull()
            if(x!=null && y!=null && BayMap.open(Spot(x,y))) loose[g]=Spot(x,y)
            else if(g==Gear.CAN) loose[g]=Gear.canStart
        }
    }
    fun snapshot() = "tools=$owned;hand=${equipment?.name};sites=$progress;flowers=${if(flowers)1 else 0};quiet=${if(quiet)1 else 0}"+
        loose.entries.joinToString("") { (g,p) -> ";drop${g.ordinal}=${p.x},${p.y}" }

    fun has(g: Gear)=owned and g.mask!=0
    fun done(g: Gear,i: Int) = if(i<0) flowers else progress and g.flag(i)!=0
    fun count(g: Gear)=g.points.indices.count { done(g,it) }
    fun next(g: Gear)=g.points.indices.firstOrNull { !done(g,it) }
    fun resetDay() {
        progress=0
        flowers=false
    }
    fun cancel() { pending=null; interaction=null }
    fun enter() {
        cancel()
        throwing=false
        hidden=false
        decoy=null
        alert=0f
    }
    fun toggleQuiet() {
        quiet=!quiet
        throwing=false
        bay.life.notice(if(quiet) "Quiet steps • Stop to blend in" else "Walking normally")
    }
    fun aim() {
        if(!watch) return
        throwing=!throwing
        bay.say(if(throwing) "Tap where to toss a pine cone" else "Toss cancelled")
    }
    fun toss(p: Spot) {
        throwing=false
        if(!watch) return
        decoy=bay.player.toward(p,474f)
        bay.wild.act(Motion.THROW)
        decoyTime=5f
        bay.life.notice("Watch birds distracted!",Cue.KICK)
    }
    fun equip(g: Gear) {
        if(!has(g)) return
        equipment=if(equipment==g) null else g
        bay.life.notice(if(equipment==null) "Tool packed" else "${g.title} ready • ${g.place.title}")
    }
    fun take(g: Gear): Boolean {
        val atRack=bay.life.room?.let { it.workplace && it.district==g.place }==true
        if(!atRack && (bay.life.room!=null || (loose[g]?.distance(bay.player) ?: Float.MAX_VALUE)>93)) return false
        loose.remove(g)
        owned=owned or g.mask
        bay.wild.act(Motion.REACH)
        equipment=g
        bay.life.notice("${g.title} ready • Walk up to a work site",Cue.PICKUP)
        return true
    }
    fun drop(): Boolean {
        val g=equipment ?: return false
        if(bay.life.room!=null || bay.atPier || bay.driving!=null) return false
        val p=bay.player
        loose[g]=listOf(Spot(p.x+88,p.y),Spot(p.x-88,p.y),Spot(p.x,p.y+86),p).first {
            BayMap.open(it) && loose.values.none { other -> other.distance(it)<70 } || it==p
        }
        owned=owned and g.mask.inv()
        equipment=null
        bay.life.notice("${g.title} set down • Tap to pick up")
        return true
    }

    fun use(g: Gear,index: Int): Boolean {
        if(bay.atPier || bay.life.room!=null || bay.driving!=null || !has(g)) return false
        val p=if(index==-1 && g==Gear.CAN) Gear.planter else g.points.getOrNull(index) ?: return false
        if(done(g,index) || bay.player.distance(p)>105) return false
        equipment=g
        effectGear=g
        bay.wild.act(Motion.DIG)
        effect=p
        sparkle=1.15f
        if(index==-1) {
            flowers=true
            bay.town.work(Place.HOME)
            bay.addCoins(5)
            bay.life.notice("First blooms! +5 coins",Cue.PICKUP)
        } else {
            progress=progress or g.flag(index)
            if(count(g)==3) {
                bay.completeFieldJob(g.place)
                bay.life.notice("${g.place.activity} • +${g.place.pay} coins",Cue.DELIVERY)
            } else bay.life.notice("${g.place.activity} • ${count(g)}/3")
        }
        return true
    }

    private fun approach(p: Spot, action: ()->Unit) {
        if(bay.driving!=null) bay.park()
        bay.visit(p)
        pending=action
    }
    // Stand beside the target so the player can see the result of using the tool.
    private fun workAt(p: Spot,g: Gear,i: Int) {
        equipment=g
        val side=listOf(Spot(p.x-88,p.y+22),Spot(p.x+88,p.y+22),p).first(BayMap::open)
        approach(side) {
            if(has(g) && !done(g,i) && bay.player.distance(p)<=105f) {
                interaction=ToolUse(g,i,p)
                bay.messageTime=0f
                grace=max(grace,4f)
            }
        }
    }
    fun guide(g: Gear) {
        if(bay.life.room!=null) bay.leaveRoom()
        if(!has(g)) {
            val p=loose[g]
            if(p!=null) approach(p) { take(g) } else bay.goInside(Room.main(g.place))
            return
        }
        val i=next(g) ?: return
        workAt(g.points[i],g,i)
    }
    fun tap(p: Spot): Boolean {
        if(throwing) { toss(p); return true }
        val item=loose.entries.firstOrNull { (g,at) ->
            hypot(p.x-at.x,p.y-at.y+31)<64 && (!has(g))
        }
        if(item!=null) {
            val gear=item.key
            approach(item.value) { take(gear) }
            return true
        }
        val home=hypot(p.x-Gear.planter.x,p.y-Gear.planter.y+32)<80
        val g=if(home) Gear.CAN else Gear.byDistrict[BayMap.district(p)] ?: return false
        val i=if(home) -1 else g.points.indexOfFirst { hypot(p.x-it.x,p.y-it.y+36)<83 }
        if(!home && i==-1) return false
        if(done(g,i)) return false
        if(!has(g)) {
            bay.say(if(loose[g]!=null) "Find the ${g.title.lowercase()} • See Bag"
                else "Pick up the ${g.title.lowercase()} inside ${Room.main(g.place).title}")
            return true
        }
        workAt(if(home) Gear.planter else g.points[i],g,i)
        return true
    }

    fun step(dt: Float) {
        sparkle=max(0f,sparkle-dt)
        if(!bay.moving && bay.route.isEmpty()) pending?.let {
            pending=null
            it()
        }
        interaction?.let {
            it.tick(dt)
            if(it.progress>=1f) {
                interaction=null
                use(it.gear,it.index)
            }
        }
        val zone=area
        if(zone==null || bay.driving!=null) {
            hidden=false
            alert=0f
            decoy=null
            throwing=false
            return
        }
        grace=max(0f,grace-dt)
        decoyTime-=dt
        if(decoyTime<=0 || (decoy?.let { BayMap.district(it)!=bay.district }==true)) decoy=null
        val p=bay.player
        hidden=zone.bushes.any { it.distance(p)<66 }
        var seen=false
        for(b in zone.birds) {
            b.step(bay.time,dt,decoy)
            val noise=!quiet && bay.moving && b.pos.distance(p)<129
            b.danger=!hidden && grace==0f && !b.distracted && (noise ||
                (bay.moving || !quiet) && b.sees(p,if(quiet) 146f else 268f))
            if(b.danger) seen=true
        }
        // Free travel and the original jobs stay playable without starting a survey.
        if(!has(zone.gear) || count(zone.gear)==3 || bay.town.eventAt(bay.district)?.inReach(bay)==true) seen=false
        alert=(alert+dt*(if(seen) (if(quiet) 0.54f else 1.15f) else -1.4f)).coerceIn(0f,1f)
        if(alert>=1) {
            grace=5f
            alert=0f
            bay.takeCover(zone.bushes.minBy { it.distance(p) })
        }
    }
}
