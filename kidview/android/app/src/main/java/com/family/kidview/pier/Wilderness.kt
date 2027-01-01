package com.family.kidview.pier

import kotlin.math.*

internal data class Visitor(val pos:Spot,val wave:Boolean)

internal class Wilderness(val bay:BayGame, read:(String)->String?) {
    private val save=read("wild").orEmpty().split(',')
    private fun n(i:Int,default:Int=0,max:Int=999999)=save.getOrNull(i)?.toIntOrNull()?.coerceIn(0,max) ?: default
    private val life get()=bay.life
    var zone=Zone.entries.getOrNull(n(0)-1)?.takeIf { life.room==null && !bay.atPier && (bay.driving==null || it.outside && read("roads")=="1") }
        private set
    val wilds=Wilds(this,read)
    val width get()=if(zone==Zone.WILDS) Wilds.WIDTH else 1800
    val height get()=if(zone==Zone.WILDS) Wilds.HEIGHT else 1200
    var pos=if(read("roads")=="1" && zone?.outside==true)
        Spot(n(1,810,width).toFloat(),n(2,615,height).toFloat())
    else Spot(n(1,810,width-60).coerceAtLeast(60).toFloat(),n(2,615,height-60).coerceAtLeast(95).toFloat())
    var coat=Coat.entries[n(3,max=Coat.entries.lastIndex)]
    var story=n(4,max=12)
    var album=n(5,max=Int.MAX_VALUE)
    var fuel=n(6,100,100).toFloat()
    var license=n(7)==1
    var paint=n(8,max=roofColors.lastIndex)
    var owns=n(9)
    var campDay=n(10)
    var shopDay=n(11)
    var adDay=n(12)
    var patch=n(13,max=3)
    var planted=n(14)
    var giftDay=n(15)
    var harvestDay=n(16)
    var picked=n(17)
    var gathered=n(18)
    var hunger=n(19,100,100).toFloat()
    var health=n(20,3,3)
    var trip=n(21)
    var decor=n(22,max=3)
    var seasonOffset=n(23,max=2)
    var shift=Shift.entries.getOrNull(n(24)-1)
    var stage=n(25,max=2)
    var trades=n(26)
    var wins=n(27)
    var channel=n(28,max=3)
    var choice=n(29,max=2)
    var gate=n(30)==1
    var vehicle=Vehicle.entries.getOrNull(n(31)-1)?.takeIf { road && license && fuel>0 }
    var garage=n(32,max=2)
    var clueDay=n(33)
    var shiftCount=n(34)
    var dialogueTime=0f
    var dialogue=""
    var carried=Food.entries.getOrNull(n(35)-1)?.takeIf { life.count(it)>0 }
    fun snapshot()="wild="+listOf((zone?.ordinal ?: -1)+1,pos.x.roundToInt(),pos.y.roundToInt(),coat.ordinal,
        story,album,fuel.roundToInt(),if(license) 1 else 0,paint,owns,campDay,shopDay,adDay,patch,planted,giftDay,
        harvestDay,picked,gathered,hunger.roundToInt(),health,trip,decor,seasonOffset,(shift?.ordinal ?: -1)+1,
        stage,trades,wins,channel,choice,if(gate) 1 else 0,if(course==null) (vehicle?.ordinal ?: -1)+1 else 0,
        garage,clueDay,shiftCount,(carried?.ordinal ?: -1)+1).joinToString(",")+";"+wilds.snapshot()

    private val road get()=zone?.outside==true
    val season get()=Season.entries[((life.day-1)/3+seasonOffset)%3]
    val winter get()=zone==Zone.ALPINE || zone==Zone.WILDS && wilds.current.land==RangeLand.SNOW || (season==Season.FROST && zone?.indoors==false && zone?.water==false)
    val swimming get()=bay.driving==null && (zone==Zone.WILDS && vehicle==null && wilds.current.wet(pos) || zone==Zone.REEF || zone==Zone.BAY && pos.y>shore(pos.x) && course==null &&
        !(pos.x in 823f..1069f && pos.y<855))
    fun shore(x:Float)=max(655+73*sin(x/222)+33*cos(x/89),if(x>=1460) 709f else 595f)
    var online=listOf<Visitor>()
    var wave=0f
    var moving=false
    var face=1f
    var heading=0f
    var stride=0f
    var sitting=false
    var motion=Motion.REST
    var phase=0f
    var food=Food.APPLE
    var alarm=0f
    var guard=Spot(1270f,575f)
    var look= -1
    var chase=false
    private var grace=0f
    private var theft=false
    val hidden get()=zone==Zone.PINES && pos.distance(Thing.BUSH.pos)<104 && !moving
    val guide get()=bay.streets.residents.first()
    var workBoard:(()->Unit)?=null
    var playSki:(()->Unit)?=null
    var course:Course?=null
    var target:Spot?=null
        private set
    val trails=TrailLife()
    private val bends=ArrayDeque<Spot>()
    private var boarding:Ride?=null
    internal fun walkTo(p:Spot) {
        val z=zone ?: return
        val end=z.walls.firstOrNull { it.contains(p) }?.corners?.minByOrNull { it.distance(p) } ?: p
        bends.clear()
        bends.addAll(z.detour(pos,end))
        target=end
    }
    private var action:Thing?=null
    private var task=false
    private var steering=false
    private val trail=listOf(Thing.MAP,Thing.GEM,Thing.MASK,Thing.MILL,Thing.PRESS,Thing.COUNCIL,
        Thing.LEAK,Thing.NET,Thing.PUMP,Thing.VOTE,Thing.PIER,Thing.COUNCIL)
    private val clues=listOf("Search the hollow stump","Match the rubbing to the cave chest","Dive for the copper bell",
        "Check the timber ledger","Print the missing lease","Show the council the forged seal",
        "Close the sluice and seal the drum","Untangle the reef","Repair the island filter",
        "Ask the pine council","Hear the islanders","Vote at town hall")
    val arc get()=listOf("The sunken bell","The paper forest","A tide of green","Two ways home","Keeper of the bay")[story/3]
    val clue get()=clues.getOrNull(story) ?: "The bell rings for a cleaner bay!"
    val goal get()=if(story==6 && !gate) Thing.GATE else trail.getOrNull(story)
    val mark get():Thing? {
        val z=zone ?: return null
        val g=goal ?: return null
        if(z==g.z) return g
        return when(z) {
            Zone.PINES -> when(g.z) {
                Zone.MEADOW -> Thing.VILLAGE
                Zone.GROTTO,Zone.CANAL -> Thing.MINE
                Zone.BAY,Zone.REEF -> Thing.BOAT
                else -> Thing.VILLAGE
            }
            Zone.GROTTO -> if(g.z==Zone.CANAL) Thing.CAVE_DRAIN else Thing.CAVE_EXIT
            Zone.TOWN -> when(g.z) { Zone.CANAL -> Thing.SEWER; Zone.MEADOW -> Thing.FARM_ROAD; else -> Thing.FOREST }
            Zone.CANAL -> if(g.z==Zone.TOWN) Thing.DRAIN_EXIT else Thing.DRAIN_CAVE
            Zone.MEADOW -> Thing.MILL_ROAD
            Zone.ALPINE -> Thing.PASS_EXIT
            Zone.WILDS -> null
            Zone.FLAT -> Thing.EXIT
            Zone.BAY -> if(g.z==Zone.REEF) Thing.DIVE else Thing.BAY_EXIT
            Zone.REEF -> Thing.UP
        }
    }
    // Walking away releases the tool but leaves its load, partly cooled
    // flames and other in-progress work in the landscape.
    var assignment=shift?.let { ShiftPlay(it,stage,shiftCount%3) }
        private set
    private var resting=false
    val localJob get()=assignment?.takeIf { it.role.region==zone && course==null }
    val jobPos get()=localJob?.site?.stand
    val duty get()=localJob?.takeIf {
        !resting && target==null && vehicle==null && bay.driving==null && pos.distance(it.site.stand)<it.reach
    }
    val challenge get()=duty!=null
    val objective get()=if(zone==Zone.WILDS) wilds.goal?.post else course?.target ?: jobPos ?: mark?.pos
    var dash=false
    fun pauseDuty() {
        assignment?.cancel()
        resting=true
        stop()
    }
    fun resign() {
        pauseDuty()
        assignment=null
        shift=null
        stage=0
    }
    val hint get()=when {
        challenge -> duty!!.hint
        course!=null -> course!!.let { "${it.sport.instruction}  •  ${it.count}/${it.goal}" }
        hidden -> "Hidden • Wait for the ranger to pass"
        chase -> "Run! Stop in the fern bush to hide"
        alarm>0.2f -> "Tiptoe away from the ranger"
        hunger<18 -> "Hungry! Try the basket or open your bag"
        health<2 -> "Rest in a bed or visit First aid"
        bay.driving!=null -> "${bay.driving?.title} • Follow the road signs"
        zone==Zone.WILDS -> wilds.hint
        shift!=null && jobPos==null -> "Work • ${shift!!.region.title}"
        jobPos!=null -> "${shift!!.title}  •  ${shift!!.actions[stage]}"
        vehicle!=null -> "${vehicle!!.title}  •  Fuel ${fuel.roundToInt()}%"
        sitting -> "Taking a break • Tap to stand up"
        else -> zone?.objects?.minByOrNull { pos.distance(it.pos) }?.takeIf { pos.distance(it.pos)<155 }?.title(this)
            ?: if(goal!=null) "$clue  •  ${goal?.z?.title}" else clue
    }
    val snack get()=carried?.takeIf { life.count(it)>0 } ?: Food.entries.firstOrNull { life.count(it)>0 }
    fun act(m:Motion) { motion=m; phase=0f }
    fun eat(f:Food) {
        food=f
        hunger=min(100f,hunger+if(f.cooked) 65 else 34)
        carried=null
        act(Motion.BITE)
    }
    fun waveHello() { wave=2f; act(Motion.CHEER) }
    fun stop() {
        wilds.cancel()
        boarding=null
        dash=false
        bends.clear()
        target=null; steering=false; action=null; task=false; moving=false
    }
    fun quitCourse() {
        if(course==null) return
        course=null; vehicle=null; stop()
    }
    fun leave(crossing:Boolean=false) {
        if(zone==null) return
        if(!crossing) bay.parkOnTrail()
        bay.play=null
        quitCourse(); pauseDuty()
        vehicle=null; zone=null; online=emptyList()
        sitting=false; theft=false; alarm=0f; chase=false
    }
    fun join(z:Zone,here:Spot,ride:Vehicle?) {
        zone=z
        pos=here
        vehicle=ride
        grace=4f
        trip=trip or (1 shl z.ordinal)
        if(z==Zone.WILDS) wilds.arrive()
    }
    fun enter(z:Zone,viaTrail:Boolean=false) {
        val from=zone.takeIf { viaTrail }
        leave()
        if(bay.atPier) bay.ferry(false)
        if(bay.life.room!=null) bay.leaveRoom()
        if(bay.driving!=null) bay.park()
        bay.stop()
        bay.field.enter()
        val start=if(z==Zone.WILDS) Spot(477f,9090f) else z.objects.firstOrNull { from!=null && it.destination==from }?.approach
            ?: if(z==Zone.PINES) Spot(782f,624f) else Spot(900f,660f)
        join(z,start,null)
        bay.say(if(z==Zone.PINES && story==0) "East to Old Mill • South to town" else z.title)
    }
    fun approach(s:WildSite) {
        if(zone!=Zone.WILDS) return
        stop();sitting=false
        wilds.walk(s)
        walkTo(s.stand)
    }
    fun follow() {
        if(course!=null) return
        when {
            zone==Zone.WILDS -> wilds.goal?.let(::approach) ?: walk(Thing.WILDS_EXIT)
            jobPos!=null -> tap(jobPos!!)
            shift!=null -> commute()
            else -> mark?.let { walk(it) }
        }
    }
    private fun walk(o:Thing) {
        stop(); sitting=false
        action=o; walkTo(WorldRoads.road(o)?.edge ?: o.approach)
        bay.say(o.title(this))
    }
    fun tap(p:Spot) {
        val z=zone ?: return
        bay.play=null
        stop(); sitting=false
        if(course!=null) return
        localJob?.let { j ->
            if(p.distance(j.site.stand)<71 || j.takes(j.site.here(p))) {
                walkTo(j.site.stand); task=true; return
            }
        }
        WorldRoads.at(z).firstOrNull { it.touches(p) || it.ahead(p)>0 && it.along(p)<148 }?.let {
            walk(it.sign!!)
            return
        }
        if(bay.driving==null && vehicle==null) {
            bay.parked.entries.firstOrNull { (_,car) -> car.zone==z && car.point.distance(p)<84 }?.let {
                boarding=it.key
                walkTo(it.value.point)
                return
            }
        }
        if(z==Zone.WILDS) {
            val crossing=Wilds.at(p)
            if(crossing.town.hit(p)) {
                walk(Thing.BLOOM_ROAD)
                bends.addAll(crossing.routeToTown())
                bay.say("Following the road to Bloom Hill • Drag to steer")
                return
            }
            wilds.hit(p)?.let { approach(it);return }
        }
        if(shift==null && course==null) {
            shiftSigns.firstOrNull { it.job.region==z && it.at.distance(p)<44 }?.let { hire(it.job);return }
        }
        run {
            val hit=z.objects.map { o ->
                val tall=o.icon==Shape.HOUSE
                val dy=(p.y-o.pos.y).coerceAtMost(0f)
                val d=hypot(p.x-o.pos.x,p.y-o.pos.y-dy.coerceAtLeast(if(tall) -139f else -63f))
                o to d/if(tall) 120f else 67f
            }.minByOrNull { it.second }
            if(hit!=null && hit.second<1f) { walk(hit.first); return }
        }
        walkTo(bound(p))
    }
    private fun bound(p:Spot)=Spot(p.x.coerceIn(60f,width-60f),p.y.coerceIn(95f,height-60f))
    fun steer(x:Float,y:Float) {
        course?.let { it.control(x,y); return }
        stop(); sitting=false
        val d=hypot(x,y).coerceAtLeast(1f)
        dash=d>113 && !bay.field.quiet && !swimming && vehicle==null && hunger>0
        steering=true
        val next=Spot(pos.x+x*85/d,pos.y+y*85/d)
        target=if(road) next else bound(next)
    }
    private fun notice(msg:String)=life.notice(msg)
    private fun win(msg:String,coins:Int=12,job:Boolean=false) {
        bay.addCoins(coins,job); act(Motion.CHEER)
        life.notice("$msg  •  +$coins",Cue.DELIVERY)
    }
    private fun buy(cost:Int):Boolean {
        if(bay.spend(cost)) return true
        notice("Costs $cost coins • Earn some at the job board")
        return false
    }
    private fun pick(f:Food):Boolean {
        if(!life.receive(f)) { notice("Bag full"); return false }
        carried=f; act(Motion.REACH); notice("${f.title} • Open your backpack to eat")
        return true
    }
    private val finds=listOf(Thing.MOREL,Thing.CAP,Thing.PEAK_MUSH,Thing.SKULL,Thing.BONE,Thing.FIN,
        Thing.OWL,Thing.GULL,Thing.WOODPECKER,Thing.LARK,Thing.JAR,Thing.GEM,Thing.MASK)
    fun found(o:Thing)=finds.indexOf(o).let { it>=0 && album and (1 shl it)!=0 }
    val discoveries get()=finds.filter(::found)
    val medals get()=listOf("Naturalist" to (album and 1023==1023),"Navigator" to (trip.countOneBits()==9),
        "All-rounder" to (wins.countOneBits()==7),"Town hero" to (trades.countOneBits()==8),
        "Bell keeper" to (story==12),"Fishing ace" to (bay.fish==63),"Entrepreneur" to (owns and 3==3))
        .filter { it.second }.map { it.first }
    fun hire(job:Shift) {
        quitCourse(); pauseDuty()
        bay.stop()
        if(zone==null) enter(job.region)
        if(job!=shift || assignment==null) { stage=0; assignment=ShiftPlay(job,0,shiftCount%3) }
        shift=job; coat=job.coat; vehicle=null; dialogueTime=0f
        notice(job.actions[stage])
        commute()
    }
    // Use the same exits as a player walking to work. Steering away cancels
    // this guide. It never moves the player straight to a job fixture.
    private fun commute() {
        val here=zone ?: return
        val destination=shift?.region ?: return
        if(here==destination) { jobPos?.let(::tap);return }
        val exits=ArrayDeque<Pair<Zone,Thing?>>()
        val seen=mutableSetOf(here)
        exits.add(here to null)
        while(exits.isNotEmpty()) {
            val (current,first)=exits.removeFirst()
            for(o in current.objects) {
                val next=o.destination ?: continue
                if(!seen.add(next)) continue
                if(next==destination) { walk(first ?: o);task=true;return }
                exits.add(next to (first ?: o))
            }
        }
    }
    private fun work() {
        val j=shift ?: return
        bay.parkOnTrail()
        vehicle=null; coat=j.coat; motion=Motion.REST; sitting=false
        face=1f; resting=false
        bay.messageTime=0f
    }
    private fun updateDuty(d:ShiftPlay,dt:Float) {
        d.tick(dt)
        if(d.role==Shift.COURIER && stage==1) pos=d.van
        if(d.step==stage) return
        if(d.complete) {
            val job=d.role
            resign()
            trades=trades or (1 shl job.ordinal); shiftCount++
            win("${job.title} shift complete",32+min(18,shiftCount*2),true)
        } else {
            stage=d.step
            if(d.role==Shift.COURIER && stage==2) { walkTo(d.site.stand);task=true }
            act(Motion.REACH)
            bay.cue?.invoke(Cue.PICKUP)
        }
    }
    private fun start(s:Sport) {
        stop(); course=Course(s)
        if(s==Sport.SNOW) course!!.throwingFrom=Spot(pos.x+44,pos.y-98)
        if(s==Sport.GOLF) course!!.ball=Spot(pos.x+51,pos.y-29)
        vehicle=if(s==Sport.CROSS || s==Sport.TEST) Vehicle.BIKE else null
        notice(s.instruction)
    }
    fun vote(platform:Int) {
        if(story!=11 || platform !in 1..2) return
        choice=platform
        advance()
    }
    private fun advance() {
        dialogue=listOf(
            "June • These rings match the lock in Echo Cavern!",
            "Nori • A brass clapper! The rest of the bell sank near Glass Reef.",
            "June • A lease inside the bell? Someone sold our woods!",
            "Kit • I never signed this. Take a copy to the press.",
            "Bo • The ink is fresh. This seal is a forgery!",
            "June • We saved the cedars! Now why is the creek green?",
            "Kit • The pipe is safe. A net is blocking the current.",
            "Nori • The fish are free! Clear the filter above us.",
            "Bo • Clear water! Let's vote on how to spend the bell fund.",
            "June • Can we make camping free for every family?",
            "Nori • Our boats need fuel. Take both ideas to town hall.",
            if(choice==1) "June • Everyone can camp for free!" else "Nori • The fuel pump is free for everyone!"
        )[story]
        dialogueTime=6f
        story++
        if(story%3==0) win(listOf("","The bell is back!","The forest is protected!","Clear water returns!",
            if(choice==1) "Free campsites win!" else "Free fuel wins!")[story/3],45) else notice(clue)
    }
    private fun business(camp:Boolean) {
        val flag=if(camp) 1 else 2
        if(owns and flag==0) {
            if(buy(if(camp && choice==1) 0 else 24)) {
                owns=owns or flag
                notice(if(camp) "Campsite open! Tap to check in campers" else "Pie stand open! Bring berries")
            }
            return
        }
        if(life.day==(if(camp) campDay else shopDay)) { notice("Sold out until tomorrow"); return }
        if(!camp && !life.give(Food.BERRY)) { notice("Find berries at the farm or grocery"); return }
        if(camp) campDay=life.day else shopDay=life.day
        win(if(camp) "Happy campers!" else "Fresh pies sold!",if(adDay==life.day) 40 else 20)
    }
    private fun use(o:Thing,worked:Boolean=false,authorized:Int=0) {
        WorldRoads.road(o)?.let { bay.crossSign(it);return }
        bay.parkOnTrail()
        act(Motion.REACH)
        val price=when(o) {
            Thing.FLATS -> if(owns and 4==0) 32 else 0
            Thing.MARKET -> if(owns and 2==0) 24 else 0
            Thing.CAMP -> if(owns and 1==0 && choice!=1) 24 else 0
            Thing.GEAR -> if(owns and 8==0) 8 else 0
            Thing.AD,Thing.PC -> if(adDay!=life.day) 5 else 0
            Thing.GAS -> if(choice!=2 && fuel<100 && bay.coins>=4) 4 else 0
            else -> 0
        }
        if(price>0 && authorized!=price) {
            val counter=Spot(o.pos.x.coerceIn(267f,1533f),(o.pos.y-122).coerceIn(210f,990f))
            Register.sale(bay,counter,o.label,price) {
                if(zone!=o.z || pos.distance(o.approach)>125) false
                else { use(o,worked,price);true }
            }
            return
        }
        if(o.destination!=null) {
            if(o==Thing.FLATS && owns and 4==0) {
                if(!buy(32)) return
                owns=owns or 4
            }
            enter(o.destination!!,true); return
        }
        if(!worked && activity(o)) return
        if(o==trail.getOrNull(story)) {
            if(o==Thing.LEAK && !gate) { notice("Close the sluice first"); return }
            if(story==11) return
            if(o in finds) album=album or (1 shl finds.indexOf(o))
            advance(); return
        }
        if(o in finds) {
            if(found(o)) { notice("${o.label} • In your journal"); return }
            if(o.icon==Shape.BIRD && !bay.field.quiet && coat!=Coat.PHOTO) { notice("Tiptoe for a close-up"); return }
            album=album or (1 shl finds.indexOf(o))
            win("${o.label} recorded",if(o.icon==Shape.CHEST) 25 else 9)
            act(if(o.icon==Shape.BONE) Motion.DIG else Motion.REACH)
            return
        }
        when(o) {
            Thing.CABIN -> bay.enterTrailCabin()
            Thing.PORT -> { leave(); bay.goInside(Room.DOCK) }
            Thing.BASKET -> {
                if(gathered!=life.day) { gathered=life.day; picked=0 }
                if(picked>=3) { notice("More picnic treats tomorrow"); return }
                if(pick(listOf(Food.APPLE,Food.BERRY,Food.TOAST)[picked])) {
                    picked++; theft=true; grace=0f
                }
            }
            Thing.CHAIR,Thing.SOFA -> { sitting=true; pos=Spot(o.pos.x,o.pos.y+6); notice("Resting") }
            Thing.BUSH -> { pos=o.pos; notice("Under cover!") }
            Thing.COATS,Thing.DRESS -> {
                coat=Coat.entries[(coat.ordinal+1)%Coat.entries.size]
                notice("${coat.title} • Tap again to change")
            }
            Thing.GEAR -> if(owns and 8==0 && buy(8)) { owns=owns or 8; notice("Bedroll and lantern packed!") }
                else if(owns and 8!=0) notice("Bedroll packed")
            Thing.SLEEP,Thing.NAP,Thing.LODGE -> {
                if(o==Thing.SLEEP && owns and 8==0) { notice("Get the camping kit by Old Mill trail"); return }
                life.restOutside(); health=3; hunger=max(55f,hunger); sitting=true
            }
            Thing.CAMP,Thing.MARKET -> business(o==Thing.CAMP)
            Thing.AD,Thing.PC -> if(adDay==life.day) notice("Your ad is running") else if(buy(5)) {
                adDay=life.day; notice("Today's sales doubled!")
            }
            Thing.WORK -> workBoard?.invoke()
            Thing.CALL -> bay.unpack(PocketItem.PHONE)
            Thing.LICENSE -> start(Sport.TEST)
            Thing.TRACTOR,Thing.DEPOT -> when {
                !license -> notice("Pass the test at Old Mill first")
                fuel<=0f -> notice("Walk to the red fuel pump")
                else -> {
                    vehicle=if(o==Thing.TRACTOR) Vehicle.TRACTOR else Vehicle.entries[garage]
                    if(o==Thing.DEPOT) garage=(garage+1)%3
                    notice("${vehicle?.title} • Tap garage to swap")
                }
            }
            Thing.PAINT -> { paint=(paint+1)%roofColors.size; notice("New paint!") }
            Thing.GAS -> if(fuel>=100) notice("Tank full") else if(buy(if(choice==2 || bay.coins<4) 0 else 4)) {
                fuel=100f; notice("Full tank!")
            }
            Thing.CLINIC -> { health=3; notice("All patched up!") }
            Thing.FEST -> {
                seasonOffset=(seasonOffset+1)%3
                notice(when(season) {
                    Season.FROST -> "Winter • Exchange gifts at Cloud Pass"
                    Season.LEAVES -> "Halloween • Hunt for pumpkins at Honeyfield"
                    Season.SUN -> "Summer • Try island surfing"
                })
            }
            Thing.FIELD -> {
                act(Motion.DIG)
                val tractor=vehicle==Vehicle.TRACTOR
                when {
                    patch==0 && !tractor -> notice("Take a seed from the crate")
                    patch<2 -> { patch=if(tractor) 3 else 2; planted=life.day; notice(if(tractor) "Planted and watered" else "Use the water pump") }
                    patch==2 -> notice("Water the bed at the pump")
                    life.day==planted && !tractor -> notice("Ready tomorrow • A tractor speeds things up")
                    harvestDay==life.day -> notice("One harvest a day")
                    else -> { patch=0; harvestDay=life.day; pick(Food.BERRY); win("Berry harvest",27) }
                }
            }
            Thing.SEED -> if(patch==0) { patch=1; notice("Plant in the vegetable patch") } else notice("Seeds already collected")
            Thing.WELL -> if(patch==2) { patch=3; planted=life.day; notice("Watered • Harvest tomorrow") } else notice("Plant first")
            Thing.BARN -> if(life.give(Food.BERRY)) win("Farm shop sale",11) else notice("Bring berries here to sell")
            Thing.COURSE -> start(Sport.GOLF)
            Thing.BIKE -> start(Sport.CROSS)
            Thing.SKATES -> start(Sport.SKATE)
            Thing.SNOW -> start(Sport.SNOW)
            Thing.BOARD -> start(Sport.SURF)
            Thing.SKIS -> start(Sport.SKI)
            Thing.SLOPE -> playSki?.invoke()
            Thing.GIFT,Thing.TREAT -> when {
                giftDay==life.day -> notice("Next present tomorrow")
                o==Thing.GIFT && season!=Season.FROST -> notice("Switch to winter at Holiday square")
                o==Thing.TREAT && season!=Season.LEAVES -> notice("Visit during Halloween")
                pick(if(o==Thing.GIFT) Food.MELT else Food.TART) -> { giftDay=life.day; win("Surprise!",15) }
            }
            Thing.GATE -> { gate=true; notice("Sluice closed") }
            Thing.TV -> { channel=(channel+1)%4; notice(listOf("TV off","The weather","Reef cam","Night sky")[channel]) }
            Thing.FURNITURE -> { decor=(decor+1)%4; notice("New furniture layout") }
            else -> notice(clue)
        }
    }
    private fun activity(o:Thing):Boolean {
        fun work(how:String,kind:Stroke,item:Item):Boolean {
            val center=Spot(o.pos.x.coerceIn(226f,1574f),(o.pos.y-55).coerceIn(202f,983f))
            bay.errand(center,how,kind,item) { choice ->
                if(zone==o.z && pos.distance(o.approach)<125) {
                    if(choice!=0) vote(choice) else use(o,true)
                }
            }
            return true
        }
        if(o==goal) return when(o) {
            Thing.MAP -> work("Brush across the stump four times to reveal its rings",Stroke.RUB,Item.PAINT)
            Thing.GEM -> work("Trace the gold marks to open the stone lock",Stroke.TRACE,Item.PIN)
            Thing.MASK -> work("Haul the sunken bell up from the sand",Stroke.LIFT,Item.BELL)
            Thing.MILL -> work("Rub the page back and forth to reveal the numbers",Stroke.RUB,Item.NOTE)
            Thing.PRESS -> work("Turn the press wheel to print the lease",Stroke.TURN,Item.PIN)
            Thing.COUNCIL -> if(story==11) work("Slide your vote into a box • Free camping or free fuel",Stroke.CHOOSE,Item.NOTE)
                else work("Drag the forged lease into the council’s evidence box",Stroke.MOVE,Item.NOTE)
            Thing.GATE -> work("Turn the sluice wheel to stop the current",Stroke.TURN,Item.PIN)
            Thing.LEAK -> work("Trace the split to seal the drum",Stroke.TRACE,Item.BAND)
            Thing.NET -> work("Follow the knots with the net to free the fish",Stroke.TRACE,Item.NET)
            Thing.PUMP -> work("Brush the filter clean • Sweep back and forth",Stroke.RUB,Item.PAINT)
            Thing.VOTE,Thing.PIER -> work("Take the petition along the dotted signature",Stroke.TRACE,Item.NOTE)
            else -> false
        }
        if(o in finds && !found(o)) return when(o.icon) {
            Shape.BIRD -> if(bay.field.quiet || coat==Coat.PHOTO)
                work("Follow the bird with the lens until the bar fills",Stroke.FOCUS,Item.LENS) else false
            Shape.BONE -> work("Sweep the sand off the fossil",Stroke.RUB,Item.SPADE)
            Shape.CHEST -> work("Turn the dial to unlock the treasure",Stroke.TURN,Item.PIN)
            else -> work("Lift the mushroom from the soil",Stroke.LIFT,Item.MUSHROOM)
        }
        return when(o) {
            Thing.GATE -> !gate && work("Turn the wheel to shut the sluice",Stroke.TURN,Item.PIN)
            Thing.SEED -> patch==0 && work("Lift a seed out of the crate",Stroke.LIFT,Item.SEED)
            Thing.FIELD -> when {
                patch<2 && (patch==1 || vehicle==Vehicle.TRACTOR) -> work("Plant seeds in all three furrows",Stroke.ROW,Item.SEED)
                patch==3 && harvestDay!=life.day && (planted!=life.day || vehicle==Vehicle.TRACTOR) ->
                    work("Gather the ripe berries into the crate",Stroke.MOVE,Item.APPLE)
                else -> false
            }
            Thing.WELL -> patch==2 && work("Sweep the watering can across the rows",Stroke.RUB,Item.WATER)
            Thing.BARN -> life.count(Food.BERRY)>0 && work("Pack berries for the farm shop",Stroke.MOVE,Item.APPLE)
            Thing.CAMP -> owns and 1!=0 && campDay!=life.day && work("Place firewood at three pitches",Stroke.ROW,Item.LOG)
            Thing.MARKET -> owns and 2!=0 && shopDay!=life.day && life.count(Food.BERRY)>0 &&
                work("Turn the oven dial to bake the berry pie",Stroke.TURN,Item.TART)
            Thing.GIFT,Thing.TREAT -> giftDay!=life.day && season==(if(o==Thing.GIFT) Season.FROST else Season.LEAVES) &&
                work("Pull the ribbon up to unwrap the surprise",Stroke.LIFT,Item.PARCEL)
            Thing.PAINT -> work("Brush fresh paint across the panels",Stroke.RUB,Item.PAINT)
            Thing.CLINIC -> health<3 && work("Follow the bandage wrap",Stroke.TRACE,Item.BAND)
            else -> false
        }
    }
    private fun ranger(dt:Float) {
        val distance=guard.distance(pos)
        val patrol=Spot(1100f+cos(bay.time*0.56f)*337,570f+sin(bay.time*0.8f)*96)
        val to=if(chase) pos else patrol
        if(abs(to.x-guard.x)>1) look=if(to.x>guard.x) 1 else -1
        guard=guard.toward(to,dt*(if(chase) 220 else 125))
        val seen=grace<=0 && bay.driving==null && vehicle==null && !hidden && (moving || theft) && (coat==Coat.WILD || theft) &&
            ((pos.x-guard.x)*look>0 && distance<(if(bay.field.quiet) 149f else 307f) || distance<80)
        alarm=(alarm+dt*when {
            hidden -> -2.6f
            chase && distance<438 -> 1f
            seen -> if(bay.field.quiet) 0.36f else 0.88f
            else -> -0.68f
        }).coerceIn(0f,1f)
        if(alarm>=1f) chase=true
        if(alarm==0f) { chase=false; if(distance>400 || hidden) theft=false }
        if(chase && distance<67 && !hidden && bay.driving==null && vehicle==null) {
            if(theft) carried?.let { life.give(it); carried=null }
            bay.stop(); theft=false; alarm=0f; chase=false; grace=6f
            pos=Spot(549f,573f); sitting=false; act(Motion.GASP)
            life.notice("Found you! Try a vest or hide in the ferns",Cue.BUMP)
        }
    }
    private fun hurt() {
        grace=5f; act(Motion.GASP); health--
        if(health<=0) {
            enter(Zone.TOWN); pos=Thing.CLINIC.approach; health=3; hunger=55f
            notice("Rescued! Back at first aid")
        } else notice("Ouch! Rest or visit first aid")
    }
    fun tick(dt:Float) {
        dialogueTime=max(0f,dialogueTime-dt)
        wave=max(0f,wave-dt)
        if(motion!=Motion.REST) {
            phase+=dt/if(motion==Motion.BITE) 1.6f else 0.84f
            if(phase>=1f) { motion=Motion.REST; phase=0f }
        }
        if(carried?.let { life.count(it)==0 }==true) carried=null
        if(zone==null) return
        localJob?.let { d ->
            if(duty===d || d.step!=stage) updateDuty(d,dt) else if(!d.held) d.tick(dt)
        }
        grace-=dt
        hunger=max(0f,hunger-dt*(if(moving) 0.37f else 0.17f))
        val before=pos
        val race=course
        val speed=bay.driving?.speed ?: vehicle?.speed ?: when {
            task && !bay.field.quiet -> 490f
            bay.field.quiet -> 139f
            swimming || hunger<=0 || health==1 || zone==Zone.PINES && inCreek(pos) -> 179f
            dash -> 395f
            else -> 272f
        }
        val aim=bends.firstOrNull() ?: target
        var next=aim?.let { pos.toward(it,speed*dt) } ?: pos
        if(steering && race==null && road) {
            val here=WorldRoads.land(zone)!!
            if(next.x<0 || next.y<0 || next.x>=width || next.y>=height) {
                val dest=WorldRoads.adjacent(here,next)
                if(dest!=null) {
                    val p=dest.local(here.global(next))
                    if(dest.zone!=null || BayMap.open(p)) return bay.cross(dest,p)
                }
                next=Spot(next.x.coerceIn(0f,width-1f),next.y.coerceIn(0f,height-1f))
            }
        }
        pos=when {
            race!=null && !race.aiming -> race.slide(pos,dt)
            steering && zone!!.walls.any { it.contains(next) } -> {
                val horizontal=Spot(next.x,before.y)
                val vertical=Spot(before.x,next.y)
                when {
                    zone!!.walls.none { it.contains(horizontal) } -> horizontal
                    zone!!.walls.none { it.contains(vertical) } -> vertical
                    else -> before
                }
            }
            else -> next
        }
        if(bends.firstOrNull()==pos) bends.removeFirst()
        val d=before.distance(pos)
        moving=d>0.02f
        if(moving) {
            heading=atan2(pos.y-before.y,pos.x-before.x)*180/PI.toFloat()
            if(abs(pos.x-before.x)>0.01f) face=if(pos.x<before.x) -1f else 1f
            stride+=d/21
            if(steering && bay.driving!=null) bay.friends.drove(d)
            if(vehicle!=null && race==null) {
                fuel=max(0f,fuel-d/117)
                if(fuel==0f) { vehicle=null; notice("Out of fuel • Visit Old Mill") }
            }
        }
        if(race!=null) {
            trails.advance(this,before,dt)
            val saved=race.count
            race.step(dt,pos)
            if(saved!=race.count && !race.finished) { act(Motion.CHEER); bay.cue?.invoke(Cue.PEARL) }
            if(race.aiming && race.sport==Sport.GOLF) pos=Spot(race.ball.x-51,race.ball.y+29)
            if(race.finished) {
                wins=wins or (1 shl race.sport.ordinal)
                if(race.sport==Sport.TEST) license=true
                quitCourse()
                win(if(race.sport==Sport.TEST) "License earned!" else "${race.sport.title} complete!",24)
            }
            return
        }
        // Cross the threshold once. Arrivals stand outside the trigger so
        // leaving the stick alone after a crossing cannot bounce us back.
        if(steering && moving && vehicle==null && bay.driving==null) {
            zone!!.objects.firstOrNull { o ->
                when {
                    o!=Thing.CABIN && (o.destination==null || WorldRoads.road(o)!=null) -> false
                    o.icon==Shape.HOUSE -> pos.y<before.y && abs(pos.x-o.pos.x)<54 && pos.y-o.pos.y in 17f..51f
                    else -> before.distance(o.pos)>=52 && pos.distance(o.pos)<52
                }
            }?.let { stop();use(it);return }
        }
        if(resting && jobPos?.let { pos.distance(it)>161 }==true) resting=false
        trails.advance(this,before,dt)
        if(zone==Zone.WILDS) wilds.arrive()
        if(zone==Zone.PINES) ranger(dt)
        if(grace<=0 && ((zone==Zone.CANAL && story<7 && pos.distance(Thing.LEAK.pos)<60) ||
            (zone==Zone.REEF && pos.distance(Spot(912f,685f))<80))) { hurt(); return }
        if(!steering && target==pos) {
            if(bay.continueAcross()) return
            val o=action
            val duty=task
            val survey=wilds.pending
            val car=boarding
            stop()
            if(car!=null) return bay.drive(car)
            if(survey!=null) { bay.parkOnTrail();wilds.use(survey);return }
            if(duty && o!=null) { use(o);commute() }
            else if(duty) work() else if(o!=null) use(o)
        }
    }
}
