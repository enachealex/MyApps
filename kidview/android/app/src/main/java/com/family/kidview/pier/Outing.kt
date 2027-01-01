package com.family.kidview.pier

import kotlin.math.*

/** Movement in buildings, at camp and on the water. Steering and point-to-walk share collision rules. */
internal class Outing(private val life: BayLife, saved: String?, xy: String?) {
    var room = Room.entries.find { it.name==saved }
        private set
    private fun start(r: Room?) = when(r) {
        Room.SEA -> Station.JETTY.approach
        Room.CAMP -> Spot(325f,468f)
        Room.DOCK -> Spot(600f,566f)
        else -> Spot(600f,520f)
    }
    var pos = xy?.let {
        val x=it.substringBefore(',').toFloatOrNull() ?: return@let null
        val y=it.substringAfter(',').toFloatOrNull() ?: return@let null
        Spot(x,y).takeIf { p -> x.isFinite() && y.isFinite() && open(p) }
    } ?: start(room)
        private set
    var heading=0f
    var moving=false
    var face=1f
    var stride=0f
    var speed=0f
    var dest: Spot? = null
        private set
    private var use: Station? = null
    private var fixture: Int? = null
    val employee get() = room?.takeIf { it.workplace }?.let { life.bay.streets.residents[it.district.ordinal] }
    private var stick: Spot? = null
    private val course = ArrayDeque<Spot>()
    val owl get() = Spot(771f+cos(life.time*1.1f)*158,431f+sin(life.time*1.1f)*87)
    val awake get() = life.time%6f>4.45f
    var alert=0f
        private set
    private var grace=0f
    val nearby get() = room?.stations?.filter(::available)?.minByOrNull { it.approach.distance(pos) }
        ?.takeIf { it.approach.distance(pos)<155 }
    fun available(s: Station) = room==s.room && !life.gathered(s)
    fun stop() {
        fixture=null
        course.clear()
        dest=null
        use=null
        stick=null
        moving=false
        speed=0f
    }
    fun enter(next: Room?) {
        life.bay.play=null
        stop()
        room=next
        pos=start(next)
        life.bay.friends.placeFriend(0f,true)
        heading=0f
        grace=0f
        alert=0f
        life.resetPet()
        life.bay.messageTime=0f
        if(next==Room.CAMP) life.bay.friends.helpAtCamp()
    }

    fun tap(p: Spot) {
        val area = room ?: return
        if(area==Room.CAMP || area==Room.DOCK) {
            if(townExit.hit(p)) return visit(Spot(townExit.post.x,722f))
            if(area==Room.DOCK && pierFerry.hit(p)) return visit(Spot(1085f,pierFerry.post.y))
        }
        if(!area.outdoor && p.y>697 && p.x in 448f..752f) {
            visit(Spot(600f,701f))
            return
        }
        if(area.workplace && p.y in 62f..372f) {
            visit(Spot(when { p.x<400 -> 215f; p.x<800 -> 600f; else -> 976f },407f))
            fixture=when { p.x<400 -> 0; p.x<800 -> 1; else -> 2 }
            return
        }
        val choice = area.stations.filter { available(it) && abs(p.x-it.pos.x)<108 &&
            p.y in it.pos.y-226..it.pos.y+54 }
            .minByOrNull { hypot(p.x-it.pos.x,p.y-it.pos.y+72) }
        if(choice!=null) return approach(choice)
        visit(p)
    }
    fun approach(s: Station) {
        if(!available(s)) return
        visit(s.approach)
        use=s
    }
    fun visit(p: Spot) {
        stop()
        val r = room ?: return
        dest=when (r) {
            Room.SEA -> Spot(p.x.coerceIn(90f,2310f),p.y.coerceIn(108f,1510f))
            Room.CAMP -> Spot(p.x.coerceIn(64f,1136f),p.y.coerceIn(139f,755f))
            Room.DOCK -> Spot(p.x.coerceIn(98f,1102f),p.y.coerceIn(349f,729f))
            else -> if(p.y>680 && p.x in 448f..752f) {
                course.add(Spot(600f,701f))
                Spot(600f,555f)
            }
                else Spot(p.x.coerceIn(80f,1120f),p.y.coerceIn(371f,586f))
        }
        life.bay.messageTime=0f
    }

    fun steer(x: Float,y: Float) {
        course.clear()
        val len = hypot(x,y)
        if(len<1) return stop()
        stick=Spot(x/len,y/len)
        fixture=null
        dest=null
        use=null
    }
    /** Route the optional pilot around shoals. Dragging takes control back immediately. */
    fun pilot() {
        if(room!=Room.SEA) return
        stop()
        val target=life.buoy
        val points=listOf(pos,target)+channel
        val best=FloatArray(points.size) { Float.POSITIVE_INFINITY }
        val via=IntArray(points.size) { -1 }
        val seen=BooleanArray(points.size)
        best[0]=0f
        for(i in points.indices) {
            val a=points.indices.filterNot { seen[it] }.minBy { best[it] }
            if(a==1 || !best[a].isFinite()) break
            seen[a]=true
            for(b in points.indices) {
                if(seen[b]) continue
                val candidate=best[a]+points[a].distance(points[b])
                if(candidate<best[b] && clear(points[a],points[b])) {
                    best[b]=candidate
                    via[b]=a
                }
            }
        }
        if(via[1]<0) return life.notice("Turn away from the island and try again")
        var i=1
        while(i>0) {
            course.addFirst(points[i])
            i=via[i]
        }
        dest=course.removeFirst()
        if(life.cargo==3) use=Station.JETTY
        life.bay.messageTime=0f
    }
    private fun clear(a: Spot,b: Spot): Boolean {
        val dx=b.x-a.x
        val dy=b.y-a.y
        return islands.none {
            val t=(((it.x-a.x)*dx+(it.y-a.y)*dy)/(dx*dx+dy*dy).coerceAtLeast(0.001f)).coerceIn(0f,1f)
            hypot(a.x+t*dx-it.x,a.y+t*dy-it.y)<135f
        }
    }
    private fun open(p: Spot) = when(room) {
        Room.SEA -> p.x in 90f..2310f && p.y in 108f..1510f && islands.none { it.distance(p)<135f }
        Room.DOCK -> p.x in 98f..1102f && p.y in 349f..729f
        Room.CAMP -> p.x in 64f..1136f && p.y in 139f..755f
        else -> p.x in 80f..1120f && p.y in 371f..586f || p.x in 448f..752f && p.y in 586f..716f
    }

    fun step(dt: Float) {
        val sea = room==Room.SEA
        val old = pos
        val aim = stick ?: dest?.let { Spot(it.x-pos.x,it.y-pos.y) }
        if(aim!=null) {
            if(aim.x!=0f || aim.y!=0f) heading=atan2(aim.y,aim.x)*180f/PI.toFloat()
            speed=if(sea) min(life.boat.speed,speed+355*dt)
                else if(room==Room.CAMP && life.bay.field.quiet) 139f else if(life.energy>=4) 310f else 256f
            val p=dest?.let { pos.toward(it,speed*dt) } ?: Spot(pos.x+aim.x*speed*dt,pos.y+aim.y*speed*dt)
            pos=when {
                open(p) -> p
                open(Spot(pos.x,p.y)) -> Spot(pos.x,p.y)
                open(Spot(p.x,pos.y)) -> Spot(p.x,pos.y)
                else -> pos
            }
            if(abs(pos.x-old.x)>0.01f) face=sign(pos.x-old.x)
            stride+=pos.distance(old)*0.044f
            if(dest!=null && pos!=dest && pos==old) {
                stop()
                if(sea) life.notice("Shallows • Steer around the island",Cue.BUMP)
            }
        }
        moving=pos!=old
        if(moving && (room==Room.CAMP || room==Room.DOCK)) {
            if(pos.y>=705 && abs(pos.x-townExit.post.x)<63) return life.bay.leaveRoom()
            if(room==Room.DOCK && pos.x>=1065 && abs(pos.y-pierFerry.post.y)<57) return life.bay.ferry(true)
        }
        if(sea && stick!=null && moving && pos.distance(Station.JETTY.pos)<42) return life.dock()
        if(room?.outdoor==false && pos.y>=684f) {
            life.bay.leaveRoom()
            return life.notice("Back outside")
        }
        if (room==Room.CAMP && life.tent && !life.fire) {
            grace=max(0f,grace-dt)
            val spotted = awake && moving && owl.distance(pos)<(if(life.bay.field.quiet) 111 else 271) && grace==0f
            alert = (alert+dt*(if(spotted) 1.8f else -3f)).coerceIn(0f,1f)
            if(alert>=1) {
                stop()
                pos=Spot(370f,436f)
                grace=5f
                alert=0f
                life.notice("Hoot! Freeze in the red circle • Wood kept",Cue.BUMP)
            }
        }
        if(sea && !life.bay.putDown && !moving && life.cargo<3 && pos.distance(life.buoy)<83 && life.bay.play==null) {
            val buoy=life.buoy
            life.bay.errand(Spot(buoy.x,buoy.y-70),"Pull the lantern up into the boat",Stroke.LIFT,Item.LAMP) {
                if(room==Room.SEA && life.buoy==buoy) life.salvage()
            }
        }
        if(dest==pos) {
            if(course.isNotEmpty()) {
                dest=course.removeFirst()
                return
            }
            val target = use
            val action = fixture
            stop()
            if(target!=null) interact(target)
            if(action!=null) useFixture(action)
        }
    }

    private fun useFixture(action:Int) {
        val bay=life.bay
        val person=employee ?: return
        val gear=Gear.byDistrict[person.work]
        when {
            action==0 && gear!=null -> if(bay.field.has(gear)) bay.field.equip(gear) else bay.field.take(gear)
            action==2 && person.working -> bay.converse(person)
            action==2 -> bay.life.notice("${person.name} is ${person.activity}")
            else -> bay.counter?.invoke()
        }
    }

    private fun interact(s: Station) {
        if(!available(s)) return
        life.bay.wild.act(Motion.REACH)
        when {
            s.food!=null -> life.bay.begin(CounterPlay(life,s,s.food))
            s==Station.TENT && !life.tent -> life.bay.errand(Spot(241f,247f),
                "Set a stake in each of the three holes",Stroke.ROW,Item.LOG) { life.pitch() }
            s.wood && life.tent -> life.bay.errand(Spot(s.pos.x.coerceIn(210f,985f),s.pos.y-62),
                "Lift the log from the forest floor",Stroke.LIFT,Item.LOG) { life.collect(s) }
            s.wood -> life.notice("Pitch a tent first")
            s==Station.HEARTH && !life.fire && life.sticks==7 -> life.bay.errand(Spot(397f,529f),
                "Rub the sticks back and forth to build a spark",Stroke.RUB,Item.LOG) { life.kindle() }
            s==Station.HEARTH && life.fire -> life.bay.errand(Spot(397f,529f),
                "Turn the marshmallow over the flame",Stroke.TURN,Item.MARSHMALLOW) { life.toast() }
            s==Station.LIGHTS && life.chapter>=Chapter.PARTY -> life.bay.errand(Spot(670f,234f),
                "Hang all three lights for the festival",Stroke.ROW,Item.LAMP) { life.festival() }
            s==Station.JETTY -> life.dock()
            else -> life.bay.atStation(s)
        }
    }

    companion object {
        val islands=listOf(Spot(576f,453f),Spot(1390f,807f),Spot(2011f,1377f),Spot(981f,1210f),Spot(1784f,231f))
        private val channel=islands.flatMap { p ->
            List(8) { i -> Spot(p.x+172*cos(i*PI.toFloat()/4),p.y+172*sin(i*PI.toFloat()/4)) }
        }.filter { it.x in 90f..2310f && it.y in 108f..1510f }
    }
}
