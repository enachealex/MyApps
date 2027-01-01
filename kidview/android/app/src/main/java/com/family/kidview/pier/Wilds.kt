package com.family.kidview.pier

import kotlin.math.*
import com.family.kidview.pier.Survey.*

/** Each survey area is the size of a whole original valley. Coordinates stay in
 * world space as the player, vehicles and other explorers cross the boundaries. */
internal enum class RangeLand(val title:String,val soil:Int,val shade:Int,val ink:Int) {
    SNOW("Crown Peaks",0xdbe9ed,0xa2bfce,0x385b83),
    STEAM("Copper Springs",0xeeb77c,0xd48651,0x974628),
    FIR("Tall Timber",0x8fbc79,0x65995e,0x1e644f),
    STONE("Prism Canyon",0xd29d86,0xad786e,0x843c52),
    FIELD("Windmill Vale",0xe4cd72,0xc0af53,0x876421),
    MARSH("Dragonfly Fen",0x91c4a6,0x5aa198,0x196363),
    SHORE("Shell Coast",0xf9d996,0xe6b66a,0x166985),
    NIGHT("Starfall Woods",0x9993bf,0x746c9b,0x50386f)
}

internal enum class Survey(val action:String,val gesture:Stroke,val tool:Item) {
    BIRD("Keep the bird in the lens",Stroke.FOCUS,Item.LENS),
    MILL("Turn the wheel in a circle",Stroke.TURN,Item.LOG),
    LAMPS("Set a light in each socket",Stroke.ROW,Item.LAMP),
    DIG("Brush back and forth to uncover the fossil",Stroke.RUB,Item.SPADE),
    BELLS("Pull up the bell to ring it",Stroke.LIFT,Item.BELL),
    GROVE("Plant a seed in each bed",Stroke.ROW,Item.SEED),
    PAINT("Trace the pattern with the brush",Stroke.TRACE,Item.PAINT),
    BEES("Follow the bee with the net",Stroke.FOCUS,Item.NET),
    BEACON("Raise the lantern",Stroke.LIFT,Item.LAMP),
    PIER("Fit three posts into the gaps",Stroke.ROW,Item.LOG),
    POST("Slide the parcel into the box",Stroke.MOVE,Item.PARCEL),
    WATER("Turn the valve to start the fountain",Stroke.TURN,Item.WATER),
    BERRY("Put the berries in the basket",Stroke.MOVE,Item.APPLE),
    POLISH("Rub back and forth to restore the sign",Stroke.RUB,Item.PAINT)
}

internal class WildSite(val id:Int,val title:String,val task:Survey) {
    val land=RangeLand.entries[id/8]
    val col=land.ordinal%2*4+id%4
    val row=land.ordinal/2*2+id%8/4
    val bit=1L shl id
    val x=col*1800
    val y=row*1200
    // Scatter the crossroads, keeping the approaches clear of the area edges.
    val fork=Spot(x+575f+(id*419+172)%658,y+408f+(id*173+108)%317)
    val post=Spot(fork.x+if(id%3==0) -231 else 231,fork.y-128)
    val stand=Spot(post.x-95,post.y+115)
    val lane=Spot(fork.x, fork.y+89)
    val town=Waypost(Spot(fork.x+127,fork.y+123),"Town",
        if(row==7) -1 else 0, if(row<7 || col==0) 1 else 0)

    // Navigation follows the same eight segments that are painted on screen.
    private fun roadTo(next:WildSite,side:Int):List<Spot> {
        val dx=next.fork.x-fork.x
        val dy=next.fork.y-fork.y
        return List(8) { i ->
            val p=(i+1)/8f
            val wave=side*0.082f*sin(p*PI.toFloat()*2)
            Spot(fork.x+dx*p-dy*wave,fork.y+dy*p+dx*wave)
        }
    }
    val east by lazy { if(col==7) emptyList() else roadTo(Wilds.cell(col+1,row),1) }
    val south by lazy { if(row==7) emptyList() else roadTo(Wilds.cell(col,row+1),-1) }
    fun routeToTown()=buildList {
        add(fork)
        for(y in row until 7) addAll(Wilds.cell(col,y).south)
        for(x in col-1 downTo 0) {
            val junction=Wilds.cell(x,7)
            for(i in 6 downTo 0) add(junction.east[i])
            add(junction.fork)
        }
    }
    // The eastbound roads bend down after a fork. Keep the pond on the
    // opposite side, and north of the three approach roads at Gull Rock.
    val pool=Spot(max(x+295f,fork.x-362),
        if(col==0 && row==7) fork.y-289 else min(y+956f,fork.y+286))
    val radius=if(land==RangeLand.SHORE || land==RangeLand.MARSH) 233 else 160
    fun wet(p:Spot)=hypot(p.x-pool.x,(p.y-pool.y)*1.58f)<radius-8
}

internal class Wilds(private val w:Wilderness,read:(String)->String?) {
    private val saved=read("wilds").orEmpty().split(',')
    private var explored=saved.getOrNull(0)?.toLongOrNull() ?: 0L
    private var stamped=saved.getOrNull(1)?.toLongOrNull() ?: 0L
    private val bay get()=w.bay
    val current get()=at(w.pos)
    val count get()=stamped.countOneBits()
    val visited get()=explored.countOneBits()
    fun snapshot()="wilds=$explored,$stamped"
    fun known(s:WildSite)=explored and s.bit!=0L
    fun done(s:WildSite)=stamped and s.bit!=0L
    fun sitesIn(r:RangeLand)=sites.subList(r.ordinal*8,r.ordinal*8+8)
    fun total(r:RangeLand)=((stamped ushr (r.ordinal*8)) and 255L).countOneBits()
    var pending:WildSite?=null
        private set
    private var previous:WildSite?=null
    private var nearest:WildSite?=null
    val goal get()=pending ?: nearest
    val hint get()=when {
        pending!=null -> "On the way to ${pending?.title} • Drag to steer"
        w.vehicle!=null -> "${current.title} • Fuel ${w.fuel.roundToInt()}% • Park to explore"
        !done(current) -> "Tap the gold star at ${current.title} • $count / 64"
        count==64 -> "All 64 stamps! Visit a flag for a picnic."
        else -> "Stamp collected! Follow the star or unfold the Wilds map."
    }
    fun arrive() {
        if(w.zone!=Zone.WILDS) return
        val s=current
        if(previous===s) return
        previous=s
        if(!known(s)) bay.say("${s.land.title}  •  ${s.title}")
        explored=explored or s.bit
        refresh(s)
    }
    private fun refresh(s:WildSite) {
        nearest=if(!done(s)) s else sites.filterNot(::done).minByOrNull { it.post.distance(w.pos) }
    }
    fun cancel() { pending=null }
    fun hit(p:Spot):WildSite? {
        val s=at(p)
        return s.takeIf { abs(p.x-s.post.x)<127 && p.y-s.post.y in -236f..48f }
    }
    /** The map's shuttle drops you on the path; the last stretch is always on foot. */
    fun visit(s:WildSite) {
        if(w.zone!=Zone.WILDS) w.enter(Zone.WILDS)
        w.stop()
        if(w.pos.distance(s.post)>2450) w.pos=s.lane
        arrive()
        w.approach(s)
    }
    fun walk(s:WildSite) { pending=s }
    fun use(s:WildSite) {
        if(w.zone!=Zone.WILDS || w.pos.distance(s.stand)>35) return
        w.vehicle=null
        if(done(s)) {
            w.hunger=100f
            w.fuel=100f
            w.act(Motion.BITE)
            bay.life.notice("Trail stop • Food and fuel topped up")
            return
        }
        bay.errand(Spot(s.post.x,s.post.y-49),"${s.title} • ${s.task.action}",s.task.gesture,s.task.tool) {
            if(w.zone!=Zone.WILDS || w.pos.distance(s.stand)>35 || done(s)) return@errand
            stamped=stamped or s.bit
            refresh(s)
            val complete=total(s.land)==8
            val coins=if(count==64) 100 else if(complete) 25 else 5
            bay.addCoins(coins)
            w.act(Motion.CHEER)
            val msg=when {
                count==64 -> "Wilds champion! All 64 stamps"
                complete -> "${s.land.title} complete! 8 / 8"
                else -> "${s.title} stamp • $count / 64"
            }
            bay.life.notice("$msg • +$coins coins",Cue.DELIVERY)
        }
    }
    companion object {
        const val WIDTH=14400
        const val HEIGHT=9600
        val sites=buildList<WildSite> {
            fun addSite(name:String,task:Survey) { add(WildSite(size,name,task)) }
            run {
                addSite("Snowbell Hut",BELLS);addSite("Ptarmigan Tor",BIRD)
                addSite("Frost Ferry",PIER);addSite("Sled Post",POST)
                addSite("Mammoth Pass",DIG);addSite("Summit Signal",BEACON)
                addSite("Ice Mosaic",PAINT);addSite("Glacier Gate",LAMPS)

                addSite("Steam Works",WATER);addSite("Clay Kiln",PAINT)
                addSite("Amber Hollow",DIG);addSite("Crane Bluff",BIRD)
                addSite("Lava Lights",LAMPS);addSite("Copper Wheel",MILL)
                addSite("Hot Pool Walk",PIER);addSite("Geyser Camp",BELLS)

                addSite("Hemlock Bend",GROVE);addSite("Finch Fork",BIRD)
                addSite("Ranger Depot",POST);addSite("Sawyer Mill",MILL)
                addSite("Bramble Bowl",BERRY);addSite("Bear Crossing",POLISH)
                addSite("Acorn Abbey",BELLS);addSite("Fern Landing",PIER)

                addSite("Quartz Quarry",DIG);addSite("Sun Gate",POLISH)
                addSite("Red Rock Art",PAINT);addSite("Dusty Depot",POST)
                addSite("Sky Ladder",BEACON);addSite("Oasis Falls",WATER)
                addSite("Buzzing Bend",BEES);addSite("Raven Crag",BIRD)

                addSite("Wheat Tower",MILL);addSite("Apricot Farm",GROVE)
                addSite("Honey House",BEES);addSite("Plum Picnic",BERRY)
                addSite("Daisy School",BELLS);addSite("Barn Quilt",PAINT)
                addSite("Sunflower Tap",WATER);addSite("Hay Station",POST)

                addSite("Heron Reach",BIRD);addSite("Lotus Steps",PIER)
                addSite("Bog Orchard",BERRY);addSite("Reed Nursery",GROVE)
                addSite("Fog Signal",BEACON);addSite("Lily Locks",WATER)
                addSite("Peat Crossing",POLISH);addSite("Willow Apiary",BEES)

                addSite("Turtle Strand",DIG);addSite("Coral Jetty",PIER)
                addSite("Koi Fountain",WATER);addSite("Tide Turbine",MILL)
                addSite("Gull Rock",BIRD);addSite("Dune Patrol",POST)
                addSite("Pearl Light",BEACON);addSite("Buoy Beach",BELLS)

                addSite("Wishing Wood",LAMPS);addSite("Comet Crater",DIG)
                addSite("Midnight Moss",GROVE);addSite("Moon Market",BERRY)
                addSite("Violet Arch",PAINT);addSite("Meteor Watch",BEACON)
                addSite("Owl Crossing",POLISH);addSite("Milky Way",LAMPS)
            }
        }
        fun cell(col:Int,row:Int):WildSite {
            val region=row/2*2+col/4
            return sites[region*8+row%2*4+col%4]
        }
        fun at(p:Spot)=cell((p.x/1800).toInt().coerceIn(0,7),(p.y/1200).toInt().coerceIn(0,7))
    }
}
