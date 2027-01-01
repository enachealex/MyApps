package com.family.kidview.pier

import kotlin.math.*

internal val roofColors = listOf(0xe3604d, 0x117e88, 0x8552b7, 0x2967b6, 0xf4a839)
internal val additions = listOf("Front porch" to 30, "Sleeping loft" to 70, "Greenhouse" to 110)
internal val fishNames = listOf("Sunspot", "Peppermint fin", "Bluebell", "Gold whisker", "Dusk ray", "Moon carp")

/** One save for mainland travel, work and the cabin. The original beach save remains independent. */
internal class BayGame(val pier: PierGame, data: String? = null) {
    private val fields = data.orEmpty().split(';').associate { it.substringBefore('=') to it.substringAfter('=') }
    private fun number(key: String, default: Int = 0) = fields[key]?.toIntOrNull() ?: default
    private fun position(key: String, default: Spot): Spot {
        val x = fields[key]?.substringBefore(',')?.toFloatOrNull() ?: return default
        val y = fields[key]?.substringAfter(',')?.toFloatOrNull() ?: return default
        return Spot(x,y).takeIf(BayMap::open) ?: default
    }
    var coins = number("coins").coerceIn(0,999999)
        private set
    var level = number("level").coerceIn(0, additions.size)
        private set
    var paint = number("paint").coerceIn(roofColors.indices)
        private set
    var evening = number("evening") == 1
    var moss = number("pip") != 1
    var atPier = number("beach") == 1
        private set
    var player = position("player", Spot(760f,545f))
        private set
    var rides = Ride.entries.associateWith {
        val saved=position(it.name,it.start)
        // The original lots now sit in a traffic lane. Keep custom parking positions.
        if(saved==Spot(it.lot.point.x+186,it.lot.point.y-38)) it.start else saved
    }.toMutableMap()
        private set
    var driving = Ride.entries.find { it.name == fields["driving"] }
        private set
    var selected = Ride.entries.find { it.name == fields["selected"] } ?: Ride.BUG
        private set
    // Only cars parked off the town map need an extra address.
    val parked=buildMap<Ride,Parked> {
        for(car in Ride.entries) {
            val bits=fields["trail_${car.name}"]?.split(',') ?: continue
            val z=Zone.entries.firstOrNull { it.name==bits.first() && it.outside } ?: continue
            val area=WorldRoads.land(z) ?: continue
            val x=bits.getOrNull(1)?.toFloatOrNull() ?: continue
            val y=bits.getOrNull(2)?.toFloatOrNull() ?: continue
            if(x in 0f..area.width.toFloat() && y in 0f..area.height.toFloat() && car!=driving)
                put(car,Parked(z,Spot(x,y)))
        }
    }.toMutableMap()
    private var trailDoor=fields["cabinTrail"]=="1"
    private var streetExit:RoadEnd?=null
    private var crossing:Crossing?=null
    var heading = number("heading").toFloat()
        private set
    var speed = 0f
        private set
    var stride = 0f
    var face = 1f
    var time = 0f
    var moving = false
    var buddy = Spot(player.x-90,player.y)
    var badges = number("badges") and ((1 shl Place.entries.size)-1)
        private set
    var lanterns = number("lanterns") and ((1 shl Place.entries.size)-1)
        private set
    fun foundLantern(place: Place) = lanterns and place.badge != 0
    var jobs = number("jobs").coerceAtLeast(0)
        private set
    var fish = number("fish") and 63
        private set
    var bestLap = number("best").coerceAtLeast(0)
        private set
    var lapTime = number("lap").coerceAtLeast(0) / 1000f
        private set
    var job = Place.entries.find { it.name == fields["job"] && !it.east && !it.arcade && it != Place.HOME }
        private set
    var leg = number("leg").coerceIn(0,4)
        private set
    private var steering: Spot? = null
    private var boarding: Ride? = null
    val route = ArrayDeque<Spot>()
    var message = ""
    var messageTime = 0f
    var cue: ((Cue) -> Unit)? = null
    var arrived: ((Place) -> Unit)? = null
    private var destination: Place? = null
    val life = BayLife(this) { fields[it] }
    val streets = StreetLife()
    val field = Fieldwork(this) { fields[it] }
    val town = Town(this) { fields[it] }
    val wild = Wilderness(this) { fields[it] }
    var look=Look.load(fields["look"],life.hat)
        private set
    var wardrobe:(()->Unit)?=null
    fun dress(style:Look,uniform:Coat) {
        look=style
        life.hat=style.hat.coerceAtMost(3)
        wild.coat=uniform
    }
    val team=FamilyPlay(this)
    val friends get()=town.friends
    var bookmark=number("bookmark",-1)
    var counter: (() -> Unit)?=null
    private var guest: Citizen?=null
    private var enteredFrom: Room?=life.room
    private var doorway: Room? = null
    private var meet: Friend? = null
    private val flies = listOf(Spot(566f,1490f), Spot(560f,1910f), Spot(958f,1830f),
        Spot(1230f,1460f), Spot(900f,1250f))
    private val mailRuns = listOf(
        listOf(Place.HOME, Place.RIDGE, Place.STARS),
        listOf(Place.LAKE, Place.GARAGE, Place.FARM),
        listOf(Place.FARM, Place.WOODS, Place.FERRY))
    private var run = number("run").coerceIn(0, 2)
    private val rally = listOf(Place.FARM, Place.RIDGE, Place.WOODS, Place.FERRY, Place.GARAGE)
    private val tours = listOf(listOf(Place.LAKE,Place.STARS), listOf(Place.FARM,Place.RIDGE),
        listOf(Place.WOODS,Place.HOME))
    val stops get() = when(job) {
        Place.POST -> mailRuns[run]
        Place.GARAGE -> rally
        Place.FERRY -> tours[run]
        else -> emptyList()
    }
    val required get() = if (job == Place.WOODS) flies.size else stops.size
    val target get() = if (job == Place.WOODS) flies.getOrNull(leg) else stops.getOrNull(leg)?.point
    val district get() = BayMap.district(player)
    val near get() = district.takeIf { it.point.distance(player) < 234 }
    val nextUpgrade get() = additions.getOrNull(level)
    val carNearby get() = Ride.entries.filterNot { it in parked }.minByOrNull { rides.getValue(it).distance(player) }
        ?.takeIf { rides.getValue(it).distance(player) < 245 }
    val trailCarNearby get()=parked.entries.filter { it.value.zone==wild.zone && it.value.point.distance(wild.pos)<228 }
        .minByOrNull { it.value.point.distance(wild.pos) }?.key

    init {
        friends.placeFriend(0f,true)
        streets.step(0f,this)
        if (leg >= required) leg = 0
        driving?.let { rides[it] = player }
        pier.cue = { effect ->
            if (effect == Cue.DELIVERY && pier.complete) {
                credit(Place.FERRY, 55)
                say("Movie night! +55 coins")
            }
            cue?.invoke(effect)
        }
    }

    fun snapshot(): String {
        fun Spot.save() = "$x,$y"
        return listOf("look=${look.save()}","roads=1","cabinTrail=${if(trailDoor) 1 else 0}","bookmark=$bookmark","coins=$coins","level=$level","paint=$paint","evening=${if (evening) 1 else 0}",
            "pip=${if (moss) 0 else 1}","beach=${if (atPier) 1 else 0}","player=${player.save()}",
            "driving=${driving?.name}","selected=${selected.name}","heading=${heading.roundToInt()}",
            "badges=$badges","jobs=$jobs","fish=$fish","best=$bestLap","lap=${(lapTime*1000).toInt()}",
            "job=${job?.name}","leg=$leg","run=$run","lanterns=$lanterns",life.snapshot(),field.snapshot(),town.snapshot(),wild.snapshot()).plus(
            rides.map { (car, p) -> "${car.name}=${p.save()}" }).plus(
            parked.map { (car,at) -> "trail_${car.name}=${at.zone.name},${at.point.save()}" }).joinToString(";")
    }

    fun say(s: String) {
        message = s
        messageTime = 2.6f
    }

    private fun credit(owner: Place, pay: Int) {
        if(!atPier) town.work(owner)
        addCoins(pay,true)
        badges = badges or owner.badge
    }
    fun completeFieldJob(place: Place) {
        require(place.east)
        credit(place,place.pay)
    }
    fun takeCover(spot: Spot) {
        stop()
        player=spot
        life.resetPet()
        life.notice("Spotted! Back in cover • Finds kept",Cue.BUMP)
    }

    fun addCoins(amount: Int, paidJob: Boolean=false) {
        require(amount in 0..999999)
        coins=(coins+amount).coerceAtMost(999999)
        if(paidJob) jobs++
    }

    fun spend(cost: Int): Boolean {
        if(cost !in 0..coins) return false
        coins-=cost
        return true
    }

    fun upgrade(): Boolean {
        val addition = nextUpgrade ?: return false
        if (near != Place.HOME || coins < addition.second) return false
        coins -= addition.second
        level++
        badges = badges or Place.HOME.badge
        say("${addition.first} built!")
        cue?.invoke(Cue.DELIVERY)
        return true
    }

    fun repaint(color: Int) {
        if (near != Place.HOME || color !in roofColors.indices) return
        paint = color
        cue?.invoke(Cue.PEARL)
    }

    fun ferry(board: Boolean) {
        val fromQuay=board && life.room==Room.DOCK
        if (board && !fromQuay && near != Place.FERRY) return
        if(fromQuay) pier.land()
        if(board && life.room!=null) leaveRoom()
        stop()
        atPier = board
        pier.stop()
        cue?.invoke(Cue.PICKUP)
    }

    var play:LocalPlay?=null
    var receipt:Receipt?=null
    var putDown=false
    fun putAway() { stop();putDown=true }
    fun begin(activity:LocalPlay) {
        stop()
        messageTime=0f
        play=activity
    }
    fun stop() {
        putDown=false
        play?.cancel()
        play=null
        wild.stop()
        life.outing.stop()
        field.cancel()
        town.cancel()
        guest=null
        doorway=null
        meet=null
        steering = null
        streetExit=null
        crossing=null
        destination = null
        route.clear()
        boarding = null
        speed = 0f
        moving = false
        pier.stop()
    }

    fun drive(car: Ride) {
        if(wild.zone?.outside==true) {
            if(wild.challenge || wild.course!=null) return
            stop()
            wild.vehicle=null
            wild.sitting=false
            parked.remove(car)
            driving=car
            selected=car
            wild.heading=if(wild.face>0) 0f else 180f
            say("${car.title} • Follow the signs or drag to steer")
            cue?.invoke(Cue.PICKUP)
            return
        }
        wild.leave()
        parked.remove(car)
        if(life.room!=null) leaveRoom()
        stop()
        field.enter()
        life.resetPet()
        driving?.takeIf { it != car }?.let { rides[it] = it.start }
        clearSpace(car)
        driving = car
        selected = car
        rides[car] = player
        say("${car.title} • Drag to steer")
        cue?.invoke(Cue.PICKUP)
    }

    fun park() {
        val car = driving ?: return
        stop()
        if(wild.zone!=null) { parkOnTrail();return }
        clearSpace(car)
        driving = null
        rides[car] = BayMap.parking(player) { p ->
            rides.none { (other,at) -> other!=car && at.distance(p)<150 }
        }
        val beside = listOf(Spot(player.x-95,player.y), Spot(player.x+95,player.y),
            Spot(player.x,player.y+90), Spot(player.x,player.y-90))
        if(rides[car]==player) player = beside.firstOrNull(BayMap::open) ?: player
        life.resetPet()
        say("On foot • Tap a car to drive")
        cue?.invoke(Cue.KICK)
    }

    fun parkOnTrail() {
        val car=driving ?: return
        val z=wild.zone ?: return
        val p=wild.pos
        val options=listOf(Spot(p.x-147,p.y),Spot(p.x+147,p.y),Spot(p.x,p.y+125),Spot(p.x,p.y-125),
            Spot(p.x-141,p.y+96),Spot(p.x+141,p.y+96),Spot(p.x-141,p.y-96),Spot(p.x+141,p.y-96))
            .filter { q -> q.x in 79f..wild.width-79f && q.y in 85f..wild.height-55f &&
                z.walls.none { it.contains(q) } && parked.values.none { it.zone==z && it.point.distance(q)<134 } }
        val spot=options.firstOrNull { q ->
            z.objects.none { abs(it.pos.x-q.x)<160 && q.y-it.pos.y in -117f..65f } &&
                when(z) {
                    Zone.WILDS -> q.x>184 && q.y<wild.height-125 && !Wilds.at(q).wet(q) &&
                        Wilds.at(q).town.post.distance(q)>133
                    Zone.BAY -> q.y<wild.shore(q.x)
                    else -> true
                }
        }
        parked[car]=Parked(z,spot ?: options.firstOrNull() ?: p)
        driving=null
    }

    private fun clearSpace(car: Ride) {
        // A car brought back to a garage may already have another car in its space.
        for (other in Ride.entries) {
            if (other == car || rides.getValue(other).distance(player) >= 150f) continue
            val spots = listOf(other.start, Spot(player.x-170,player.y), Spot(player.x+170,player.y),
                Spot(player.x,player.y+160), Spot(player.x,player.y-160))
            spots.firstOrNull { p -> BayMap.open(p) && player.distance(p) >= 150f &&
                rides.none { (ride,pos) -> ride != other && ride != car && pos.distance(p) < 150f }
            }?.let { rides[other] = it }
        }
    }

    fun toggleRide() {
        if (driving != null) park()
        else drive((if(wild.zone==null) carNearby else trailCarNearby) ?: selected)
    }

    // Crossing re-bases the actor without changing their world position. Keep
    // the heading and passengers, even if the next frame is a steering frame.
    fun cross(next:Land,at:Spot) {
        val before=wild.zone
        val oldHeading=if(before==null) heading else wild.heading
        val oldFace=if(before==null) face else wild.face
        val oldStride=if(before==null) stride else wild.stride
        val velocity=speed
        val transport=wild.vehicle
        stop()
        wild.leave(crossing=true)
        field.enter()
        if(next.zone==null) {
            player=at
            heading=(oldHeading+360)%360
            speed=velocity
            face=oldFace
            stride=oldStride
            driving?.let { rides[it]=player }
            buddy=Spot(player.x-82,player.y)
            friends.placeFriend(0f,true)
            life.resetPet()
            say(if(transport!=null) "Trail ride parked • Walk or call your car" else district.title)
        } else {
            wild.join(next.zone,at,transport)
            wild.heading=oldHeading
            wild.face=oldFace
            wild.stride=oldStride
            say(next.zone.title)
        }
    }

    fun continueAcross():Boolean {
        val trip=crossing ?: return false
        if(here.distance(trip.edge)>1) return false
        cross(trip.to,trip.start)
        if(trip.to.zone==null) visit(trip.target) else wild.walkTo(trip.target)
        return true
    }

    fun crossSign(end:RoadEnd) {
        cross(end.next,end.across(end.edge))
        val arrival=end.across(end.inside(-154f))
        if(end.next.zone==null) visit(arrival) else wild.walkTo(arrival)
    }

    fun visit(spot: Spot) {
        wild.leave()
        stop()
        messageTime = 0f
        route.addAll(BayMap.route(player, spot, driving != null))
    }

    fun travel(place: Place) {
        if(life.room!=null) leaveRoom()
        visit(place.point)
        destination = place
    }

    fun leaveRoom() {
        val back=trailDoor && life.room==Room.CABIN
        trailDoor=false
        enteredFrom=life.room
        stop()
        life.outing.enter(null)
        if(back) wild.join(Zone.PINES,Thing.CABIN.approach,null)
    }

    fun goInside(r: Room) {
        if (atPier || r==Room.SEA) return
        val here=life.room
        if(here==r) return
        if(here!=null) leaveRoom()
        stop()
        visit(r.step)
        doorway=r
    }

    fun enterTrailCabin() {
        if(wild.zone!=Zone.PINES) return
        wild.leave()
        player=Room.CABIN.step
        trailDoor=true
        enterOnFoot(Room.CABIN)
    }

    private fun enterOnFoot(r:Room) {
        stop()
        if(r.district.east && job==null && driving!=null) park()
        enteredFrom=r
        field.enter()
        life.outing.enter(r)
        cue?.invoke(Cue.PICKUP)
    }

    fun followStory() {
        val s = life.goal
        if(life.room==Room.SEA) life.outing.pilot()
        else if (life.room==s.room) life.outing.approach(s)
        else goInside(s.room)
    }

    fun converse(person:Citizen) {
        if(driving!=null && life.room==null) {
            park()
            friends.placeFriend(0f,true)
        }
        town.talk(person)
        chatWith(town[person.work])
        cue?.invoke(Cue.PICKUP)
    }

    // Recheck the shift on arrival. A long drive can span lunch or closing time.
    fun findNeighbor(person:Citizen) {
        wild.leave()
        if(person.visiting) {
            stop()
            converse(person)
            return
        }
        val room=Room.main(person.work)
        when {
            person.outside -> {
                if(life.room!=null) leaveRoom()
                if(player.distance(person.pos)<133) {
                    stop()
                    converse(person)
                } else {
                    val p=person.pos
                    val side=listOf(Spot(p.x-108,p.y+13),Spot(p.x+108,p.y+13),
                        Spot(p.x,p.y+115),p).first(BayMap::open)
                    visit(side)
                    guest=person
                }
            }
            person.working -> {
                if(life.room==room) life.outing.tap(Spot(976f,250f))
                else {
                    goInside(room)
                    guest=person
                }
            }
            else -> say("${person.name} is asleep • Try in the morning")
        }
    }

    fun tap(p: Spot) {
        team.light?.takeIf { it.distance(p)<82 && wild.course==null }?.let {
            stop();wild.walkTo(it);return
        }
        if(!atPier && life.room==null && wild.course==null && !field.throwing) {
            WorldRoads.crossing(wild.zone,here,p)?.let { trip ->
                stop()
                if(wild.zone==null) visit(trip.edge) else wild.walkTo(trip.edge)
                crossing=trip
                return
            }
        }
        if(wild.zone!=null) return wild.tap(p)
        if (atPier) {
            if(quayFerry.hit(p)) pier.goTo(Spot(124f,quayFerry.post.y)) else pier.tap(p)
            return
        }
        if(life.room==null && !field.throwing) {
            WorldRoads.at(null).firstOrNull { it.touches(p) || p.y<0 && it.along(p)<164 }?.let {
                visit(it.edge)
                streetExit=it
                return
            }
        }
        val place=BayMap.district(p)
        if(life.room==null && !field.throwing && !foundLantern(place) && p.distance(place.lantern)<79) {
            visit(place.lantern)
            return
        }
        if(life.room==null && field.tap(p)) return
        if(life.room==null && town.tap(p)) return
        if(life.room==null && job==null && !place.east && place!=Place.HOME &&
            abs(p.x-place.point.x)<110 && p.y-place.point.y in 112f..215f) {
            visit(place.point)
            town.onArrival {
                if(near==place) {
                    if(place.arcade) startRound(place) else startJob(place)
                }
            }
            return
        }
        val visitor=friends.pal?.person
        if(visitor!=null && !field.throwing && life.room!=Room.SEA && !friends.traveling &&
            hypot(visitor.pos.x-p.x,visitor.pos.y-p.y-57f)<52) {
            findNeighbor(visitor)
            return
        }
        // A walker passing behind a parked car should not steal the tap on the car.
        if(life.room==null && driving==null) {
            val car = Ride.entries.filterNot { it in parked }.minByOrNull { rides.getValue(it).distance(p) }?.takeIf {
                val spot = rides.getValue(it)
                spot.distance(p)<82f || player.distance(spot)<410f &&
                    abs(p.x-spot.x)<58f && p.y in spot.y-110..spot.y
            }
            if (car != null) {
                visit(rides.getValue(car))
                boarding = car
                return
            }
        }
        if(life.pet!=null && life.room!=Room.SEA && (life.room!=null || driving==null) &&
            hypot(life.petPos.x-p.x,life.petPos.y-p.y-37)<44) return life.prepareFetch()
        if (life.room!=null) return life.outing.tap(p)
        streets.residents.firstOrNull { it.outside && hypot(it.pos.x-p.x,it.pos.y-p.y-50f)<54 }?.let {
            findNeighbor(it)
            return
        }
        for(f in Friend.entries) {
            val person=life.walker(f)
            if(abs(p.x-person.x)<65 && p.y in person.y-191..person.y+27) {
                visit(f.meeting)
                meet=f
                return
            }
        }
        Room.doors.firstOrNull { abs(it.entrance.x-p.x)<157 && p.y in it.entrance.y-232..it.entrance.y+41 }
            ?.let { return goInside(it) }
        val door = place.door
        if (abs(p.x-door.x) < 158 && p.y in door.y-250..door.y+68) goInside(Room.main(place))
        else if (player.distance(p) < 38) stop() else visit(p)
    }

    fun steer(dx: Float, dy: Float) {
        crossing=null
        if(wild.zone!=null) return wild.steer(dx,dy)
        if (atPier) return pier.steer(dx,dy)
        if (life.room!=null) return life.outing.steer(dx,dy)
        val d = hypot(dx,dy)
        if (d < 1f) return stop()
        boarding = null
        route.clear()
        streetExit=null
        steering = Spot(dx/d, dy/d)
    }

    fun startJob(place: Place): Boolean {
        if (atPier || near != place || job != null || place.arcade || place.east || place == Place.HOME) return false
        if(life.room!=null) leaveRoom()
        if ((place == Place.FERRY || place == Place.GARAGE) && driving == null) drive(selected)
        if (place == Place.WOODS) park()
        stop()
        job = place
        leg = 0
        lapTime = 0f
        run = jobs % mailRuns.size
        say(if (place == Place.WOODS) "Follow each firefly with your light" else "Follow the gold arrow")
        cue?.invoke(Cue.PICKUP)
        return true
    }

    fun cancelJob() {
        job = null
        leg = 0
        lapTime = 0f
        stop()
        say("Free to explore")
    }

    val onBank get()=district==Place.LAKE && player.distance(Spot(307f,2657f))<70
    val skiing get()=(play as? LocalRound)?.round?.place==Place.RIDGE
    fun claimRound(round: BayRound): Boolean {
        val slope=wild.zone==Zone.ALPINE && round.place==Place.RIDGE
        if (atPier || (!slope && district!=round.place) || !round.won || round.paid) return false
        round.redeem()
        val place = round.place
        if (place == Place.LAKE) fish = fish or (1 shl round.species)
        credit(place,place.pay)
        say("${place.activity} • +${place.pay} coins")
        friends.caught(round)
        cue?.invoke(Cue.DELIVERY)
        return true
    }

    fun step(dt: Float) {
        team.advance(dt)
        if (atPier) {
            wild.wave=max(0f,wild.wave-dt)
            pier.step(dt)
            if(pier.walking && pier.player.x<=140 && abs(pier.player.y-quayFerry.post.y)<47) {
                ferry(false)
                life.outing.enter(Room.DOCK)
                return
            }
            if(!putDown && play==null && pier.ready) {
                val prop=pier.worn!!
                val item=when(prop) { Prop.REEL -> Item.PIN; Prop.STAR -> Item.LAMP; Prop.POPCORN -> Item.PARCEL }
                val how=when(prop) { Prop.REEL -> Stroke.TURN; Prop.STAR -> Stroke.LIFT; Prop.POPCORN -> Stroke.MOVE }
                val title=when(prop) {
                    Prop.REEL -> "Turn the reel to thread the projector"
                    Prop.STAR -> "Pull the star light up over the screen"
                    Prop.POPCORN -> "Put the popcorn in the snack box"
                }
                errand(Spot(PierGame.stage.x,PierGame.stage.y-107),title,how,item) { pier.deliver() }
            }
            return
        }
        receipt?.let { it.remaining-=dt;if(it.remaining<=0) receipt=null }
        play?.tick(dt)
        time += dt
        messageTime = max(0f,messageTime-dt)
        life.step(dt)
        streets.step(dt,this)
        val exploring=wild.zone!=null
        wild.tick(dt)
        if(exploring) { friends.invitationTick(dt);return }
        if(life.room!=null) {
            town.step(dt)
            life.outing.step(dt)
            friends.placeFriend(dt)
            return
        }
        if (job == Place.GARAGE) lapTime += dt
        val old = player
        val aim = steering ?: route.firstOrNull()?.let { Spot(it.x-player.x,it.y-player.y) }
        if (aim != null) {
            val car = driving
            val radians = atan2(aim.y,aim.x)
            val angle = radians * 180f / PI.toFloat()
            val turn = (angle-heading+540f)%360f - 180f
            if (aim.x != 0f || aim.y != 0f) heading = (heading + turn.coerceIn(-440f*dt,440f*dt) + 360f)%360f
            val top = if (car == null) (if(field.quiet) 132f else if(life.energy>=4) 251f else 225f) else car.speed *
                (if (BayMap.onRoad(player)) 1f else if (car == Ride.TRUCK) 0.96f else 0.63f)
            speed = if (car == null) top else min(top, speed+740f*dt)
            if (car != null && abs(turn)>40f) speed = min(speed,150f)
            val dir = if (steering != null && car != null) heading * PI.toFloat()/180f else radians
            val next = if (steering == null) player.toward(route.first(),speed*dt)
                else Spot(player.x + cos(dir)*speed*dt,player.y + sin(dir)*speed*dt)
            if(steering!=null && next.y<0 && next.x in 74f..BayMap.WIDTH-74f) {
                WorldRoads.adjacent(WorldRoads.streets,next)?.let { return cross(it,it.local(next)) }
            }
            player = when {
                BayMap.open(next) -> next
                BayMap.open(Spot(old.x,next.y)) -> Spot(old.x,next.y)
                else -> Spot(next.x,old.y).takeIf(BayMap::open) ?: old
            }
            if (car != null) rides[car] = player
            if (steering == null && player == route.first()) route.removeFirst()
            if (steering == null && route.isEmpty()) {
                if(continueAcross()) return
                streetExit?.takeIf { player.distance(it.edge)<2 }?.let { return crossSign(it) }
                speed = 0f
                boarding?.let { drive(it) }
            }
        }
        moving = player != old
        if(moving && driving!=null && steering!=null) friends.drove(player.distance(old))
        friends.placeFriend(dt)
        val threshold=Room.crossing(district,player)
        if(threshold==null) enteredFrom=null
        if(threshold!=null && enteredFrom!=threshold && driving==null && steering!=null &&
            (threshold==Room.DOCK || steering!!.y< -0.3f)) return enterOnFoot(threshold)
        if (abs(player.x - old.x) > 0.01f) face = sign(player.x-old.x)
        stride += player.distance(old)*0.055f
        if (buddy.distance(player) > 105f) buddy = buddy.toward(player, max(speed,280f)*dt)
        checkJob()
        field.step(dt)
        town.step(dt)
        if(!moving && route.isEmpty() && doorway==null) guest?.let {
            guest=null
            findNeighbor(it)
        }
        if (!moving && route.isEmpty()) checkLantern(district)
        if(!moving && route.isEmpty()) meet?.let {
            meet=null
            picnicWith(it)
        }
        if (!moving && route.isEmpty()) doorway?.let {
            doorway=null
            if(player.distance(it.step)<62) {
                val visitor=guest
                enterOnFoot(it)
                if(visitor!=null) findNeighbor(visitor)
            }
        }
        if (!moving && route.isEmpty()) destination?.let {
            destination = null
            if (it == near) arrived?.invoke(it)
        }
    }

    private fun checkLantern(place: Place) {
        if (foundLantern(place) || player.distance(place.lantern) > 76f) return
        lanterns = lanterns or place.badge
        town[place].remember(Memory.LANTERN,life.day,1)
        coins = (coins + 10).coerceAtMost(999999)
        say(if (lanterns.countOneBits() == Place.entries.size) "All lit up! +10 coins"
            else "Cabin lantern ${lanterns.countOneBits()}/${Place.entries.size} • +10 coins")
        cue?.invoke(Cue.PEARL)
    }

    private fun checkJob() {
        val task = job ?: return
        val dest = target ?: return
        if (dest.distance(player) > (if (task == Place.WOODS) 70 else 100)) return
        if ((task == Place.GARAGE || task == Place.FERRY) && driving == null) return
        if (task == Place.WOODS && driving != null) return
        if (moving && task != Place.GARAGE) return
        if(task==Place.GARAGE) {
            if(steering!=null) finishLeg(task)
            return
        }
        if(putDown || play!=null || route.isNotEmpty() || steering!=null || doorway!=null) return
        val anchor=Spot(dest.x,dest.y-134)
        val action={ _:Int -> if(job==task && target==dest && player.distance(dest)<=100) finishLeg(task) }
        when(task) {
            Place.POST -> errand(anchor,"Drag the parcel into the delivery box",Stroke.MOVE,Item.PARCEL,action)
            Place.FERRY -> errand(anchor,"Keep the bird in the viewfinder for your passenger",Stroke.FOCUS,Item.LENS,action)
            Place.WOODS -> errand(anchor,"Follow the glow with your lantern to befriend it",Stroke.FOCUS,Item.LAMP,action)
            else -> Unit
        }
    }

    private fun finishLeg(task:Place) {
        leg++
        if (leg < required) {
            say(when (task) {
                Place.WOODS -> "It’s following you!"
                Place.FERRY -> "Photo taken!"
                Place.POST -> "Parcel delivered!"
                else -> "Checkpoint $leg"
            })
            cue?.invoke(Cue.PEARL)
        } else {
            if (task == Place.GARAGE) {
                val ms = (lapTime*1000).roundToInt().coerceAtLeast(1)
                if (bestLap == 0 || bestLap > ms) bestLap = ms
            }
            job = null
            leg = 0
            credit(task,task.pay)
            say("${task.activity} done! +${task.pay} coins")
            cue?.invoke(Cue.DELIVERY)
        }
    }

    fun hint(): String {
        play?.let { return it.hint }
        field.interaction?.let { return it.hint }
        if (messageTime > 0f) return message
        if(wild.zone!=null) return wild.hint
        if (life.room!=null) return life.hint()
        doorway?.let { return "Heading to ${it.title}" }
        if(field.throwing) return "Tap to toss a pine cone"
        if(field.hidden) return "Hidden in the bushes"
        if(field.alert>0.1f) return "Duck into a bush or sneak and stop!"
        if(job==null && district.east) {
            val g=Gear.byDistrict.getValue(district)
            return when {
                !field.has(g) -> "Find the ${g.title.lowercase()} inside"
                field.count(g)==3 -> "Done! More work tomorrow"
                else -> "${g.verb} • ${field.count(g)}/3" + if(g.guarded) " • Avoid the birds" else ""
            }
        }
        val task = job
        if(task==Place.GARAGE && driving!=null) return "Steer through the flag at ${stops[leg].title} • ${leg+1}/$required"
        if(task==null && friends.traveling && friends.plan==Hangout.RIDE && !friends.complete) return "Drag to drive with ${friends.pal?.name} • ${friends.progress}%"
        if (task == null) return when {
            route.isNotEmpty() -> "Tap anywhere to change course"
            driving != null -> "Drag to drive or pick a stop on the map"
            else -> "Tap to walk  •  Tap a car to drive"
        }
        if (task == Place.WOODS) return if (driving != null) "Park to guide fireflies"
            else "Follow the glow  •  $leg of $required"
        if ((task == Place.FERRY || task == Place.GARAGE) && driving == null) return "Get in a car to continue"
        return "${stops[leg].title}  •  ${leg+1}/$required" +
            if (task == Place.GARAGE) "  •  ${lapTime.toInt()}s" else ""
    }
}
