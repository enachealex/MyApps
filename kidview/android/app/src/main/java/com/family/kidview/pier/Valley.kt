package com.family.kidview.pier

import kotlin.math.*

internal enum class Motion { REST, REACH, BITE, THROW, CHEER, GASP, DIG }
internal enum class Coat(val title:String,val color:Int) {
    WILD("Forest coat",0x854527), HIKER("Trail vest",0xd87a2f), RANGER("Patrol",0x355376),
    CLINIC("Doctor",0xece6d2), RESCUE("Fire crew",0xb83b29), MEDIC("Paramedic",0x299999),
    SUIT("Director",0x394960), POST("Courier",0x935738), PHOTO("Photographer",0x596547), PORT("Dock crew",0x326581)
}
internal enum class Vehicle(val title:String,val color:Int,val speed:Float) {
    BIKE("Trail bike",0xe05332,531f), BUS("Shuttle bus",0xf5b744,364f), TRACTOR("Tractor",0x678b3b,280f)
}
internal enum class Season(val title:String) { LEAVES("Harvest"), FROST("Winter"), SUN("Summer") }
internal enum class Zone(val title:String,val ground:Int,val top:Int) {
    PINES("Cedar Hollow",0xb3c477,0x879f61), TOWN("Old Mill",0xc8bc91,0x8b9c79),
    MEADOW("Honeyfield",0xd3c773,0xa0b45b), ALPINE("Cloud Pass",0xe2ece2,0x96b9bd),
    BAY("Otter Island",0xf0d49a,0xc88d53), GROTTO("Echo Cavern",0x63545b,0x473c4c),
    CANAL("Storm Drains",0x808d7e,0x495757), REEF("Glass Reef",0x267f89,0x154861),
    FLAT("Loft apartment",0xc78659,0x9e5741),
    WILDS("The Wilds",0x96b777,0x799c65);
    val outside get()=this==PINES || this==TOWN || this==MEADOW || this==ALPINE || this==BAY || this==WILDS
    val indoors get()=this==GROTTO || this==CANAL || this==FLAT
    val water get()=this==REEF || this==BAY
    val objects by lazy { Thing.entries.filter { it.z==this } }
    val walls by lazy { objects.filter { it.icon==Shape.HOUSE || it.icon==Shape.TENT }.map(::Foundation) }
}

internal enum class Shape { DOOR, PATH, BOX, MUSHROOM, BIN, TREE, STUMP, SIGN, PERSON, CLOTHES, TABLE, SEAT, TENT,
    FLOWER, BOOK, MACHINE, TRUCK, BIRD, CROPS, DEVICE, FIRE, GIFT, BALL, BONE, CHEST, WAVE, HOUSE, DRUM, STAR, BED }

/** Physical coordinates serve as both walk targets and drawing anchors. */
internal enum class Thing(val z:Zone,x:Int,y:Int,val icon:Shape,val label:String) {
    CABIN(Zone.PINES,680,405,Shape.HOUSE,"Cedar Cabin"),
    ROAD(Zone.PINES,981,1035,Shape.PATH,"Lantern Bay"),
    BASKET(Zone.PINES,950,510,Shape.BOX,"Picnic basket"),
    CHAIR(Zone.PINES,472,545,Shape.SEAT,"Sit on the log"),
    BUSH(Zone.PINES,1135,394,Shape.TREE,"Hide"),
    COATS(Zone.PINES,420,314,Shape.CLOTHES,"Change outfit"),
    CAMP(Zone.PINES,1357,532,Shape.TENT,"Campsite"),
    SLEEP(Zone.PINES,1532,387,Shape.BED,"Bedroll"),
    MAP(Zone.PINES,396,910,Shape.STUMP,"Hollow stump"),
    MOREL(Zone.PINES,838,872,Shape.MUSHROOM,"Honey cap"),
    WOODPECKER(Zone.PINES,238,323,Shape.BIRD,"Woodpecker"),
    MINE(Zone.PINES,1311,204,Shape.DOOR,"Echo Cavern"),
    VILLAGE(Zone.PINES,1672,554,Shape.PATH,"Old Mill"),
    PEAK(Zone.PINES,966,155,Shape.PATH,"Cloud Pass"),
    BOAT(Zone.PINES,167,554,Shape.PATH,"Otter Island"),
    GEAR(Zone.PINES,1548,987,Shape.BOX,"Camping kit"),
    VOTE(Zone.PINES,581,916,Shape.PERSON,"Pine council"),

    FOREST(Zone.TOWN,130,554,Shape.PATH,"Cedar Hollow"),
    FLATS(Zone.TOWN,311,308,Shape.HOUSE,"Loft apartment"),
    DEPOT(Zone.TOWN,1380,297,Shape.TRUCK,"Garage"),
    GAS(Zone.TOWN,1578,474,Shape.MACHINE,"Refill tank"),
    LICENSE(Zone.TOWN,1082,274,Shape.SIGN,"Driving test"),
    PAINT(Zone.TOWN,1608,757,Shape.FLOWER,"Vehicle paint"),
    SEWER(Zone.TOWN,536,1030,Shape.DOOR,"Storm drains"),
    CLINIC(Zone.TOWN,779,348,Shape.TABLE,"First aid"),
    MARKET(Zone.TOWN,399,812,Shape.TABLE,"Pie stand"),
    AD(Zone.TOWN,968,813,Shape.SIGN,"Advertise"),
    COUNCIL(Zone.TOWN,1410,901,Shape.HOUSE,"Town hall"),
    PRESS(Zone.TOWN,246,969,Shape.BOOK,"Press room"),
    CALL(Zone.TOWN,746,507,Shape.DEVICE,"Call a friend"),
    WORK(Zone.TOWN,1039,510,Shape.PERSON,"Job board"),
    FEST(Zone.TOWN,1490,997,Shape.GIFT,"Holiday square"),
    RETURN(Zone.TOWN,949,1055,Shape.PATH,"Lantern Bay"),

    FIELD(Zone.MEADOW,850,636,Shape.CROPS,"Vegetable patch"),
    SEED(Zone.MEADOW,421,477,Shape.BOX,"Seed crate"),
    WELL(Zone.MEADOW,1171,485,Shape.MACHINE,"Water pump"),
    BARN(Zone.MEADOW,1359,300,Shape.HOUSE,"Farm shop"),
    MILL(Zone.MEADOW,617,906,Shape.SIGN,"Mill accounts"),
    COURSE(Zone.MEADOW,1321,898,Shape.BALL,"Golf"),
    BIKE(Zone.MEADOW,303,858,Shape.TRUCK,"Motocross"),
    TRACTOR(Zone.MEADOW,619,296,Shape.TRUCK,"Borrow tractor"),
    TREAT(Zone.MEADOW,952,961,Shape.GIFT,"Pumpkin trail"),
    LARK(Zone.MEADOW,1527,572,Shape.BIRD,"Skylark"),
    MEADOW_EXIT(Zone.MEADOW,419,1070,Shape.PATH,"Star Hill"),

    LODGE(Zone.ALPINE,494,359,Shape.HOUSE,"Winter lodge"),
    SKATES(Zone.ALPINE,1147,727,Shape.BALL,"Ice skating"),
    SNOW(Zone.ALPINE,812,560,Shape.BALL,"Snowball game"),
    GIFT(Zone.ALPINE,1349,377,Shape.GIFT,"Present exchange"),
    OWL(Zone.ALPINE,785,235,Shape.BIRD,"Snow owl"),
    PEAK_MUSH(Zone.ALPINE,450,799,Shape.MUSHROOM,"Frost cap"),
    SLOPE(Zone.ALPINE,1387,921,Shape.PATH,"Ski at Snowcap"),
    PASS_EXIT(Zone.ALPINE,966,1050,Shape.PATH,"Cedar Hollow"),

    BOARD(Zone.BAY,734,782,Shape.WAVE,"Surfing"),
    SKIS(Zone.BAY,1285,695,Shape.WAVE,"Waterskiing"),
    DIVE(Zone.BAY,460,906,Shape.WAVE,"Dive to Glass Reef"),
    GULL(Zone.BAY,1209,294,Shape.BIRD,"Tern"),
    PIER(Zone.BAY,901,417,Shape.PERSON,"Waterfront council"),
    PUMP(Zone.BAY,552,453,Shape.DRUM,"Outfall filter"),
    BAY_EXIT(Zone.BAY,1640,554,Shape.PATH,"Cedar Hollow"),
    PORT(Zone.BAY,1343,494,Shape.PATH,"Lantern Quay"),

    BONE(Zone.GROTTO,445,512,Shape.BONE,"Fossil ribs"),
    SKULL(Zone.GROTTO,1427,708,Shape.BONE,"Fossil jaw"),
    GEM(Zone.GROTTO,932,315,Shape.CHEST,"Stone chest"),
    CAP(Zone.GROTTO,1168,892,Shape.MUSHROOM,"Moon cap"),
    CAVE_EXIT(Zone.GROTTO,235,916,Shape.PATH,"Cedar Hollow"),
    CAVE_DRAIN(Zone.GROTTO,1595,406,Shape.DOOR,"Storm drains"),

    GATE(Zone.CANAL,437,400,Shape.MACHINE,"Sluice gate"),
    LEAK(Zone.CANAL,1186,573,Shape.DRUM,"Leaky drum"),
    JAR(Zone.CANAL,1427,892,Shape.CHEST,"Lost tin"),
    DRAIN_EXIT(Zone.CANAL,790,938,Shape.PATH,"Old Mill"),
    DRAIN_CAVE(Zone.CANAL,206,868,Shape.PATH,"Echo Cavern"),
    MASK(Zone.REEF,542,488,Shape.CHEST,"Diver’s cache"),
    FIN(Zone.REEF,1142,357,Shape.BONE,"Fossil fin"),
    NET(Zone.REEF,1448,789,Shape.DRUM,"Discarded net"),
    UP(Zone.REEF,809,976,Shape.WAVE,"Surface"),

    TV(Zone.FLAT,689,401,Shape.DEVICE,"Watch TV"),
    PC(Zone.FLAT,1342,461,Shape.DEVICE,"Computer"),
    SOFA(Zone.FLAT,722,734,Shape.SEAT,"Read on the sofa"),
    FURNITURE(Zone.FLAT,1128,726,Shape.TABLE,"Rearrange"),
    DRESS(Zone.FLAT,360,427,Shape.CLOTHES,"Change outfit"),
    NAP(Zone.FLAT,1476,784,Shape.BED,"Sleep"),
    EXIT(Zone.FLAT,535,936,Shape.PATH,"Old Mill"),
    FARM_ROAD(Zone.TOWN,1690,554,Shape.PATH,"Honeyfield"),
    MILL_ROAD(Zone.MEADOW,158,554,Shape.PATH,"Old Mill"),
    WILDS_GATE(Zone.MEADOW,1680,554,Shape.PATH,"The Wilds"),
    WILDS_EXIT(Zone.WILDS,156,8954,Shape.PATH,"Honeyfield"),
    BLOOM_ROAD(Zone.WILDS,143,9440,Shape.PATH,"Bloom Hill"),
    KITE_ROAD(Zone.WILDS,1905,9440,Shape.PATH,"Kite Ridge");

    val pos=Spot(x.toFloat(),y.toFloat())
    val approach=Spot(pos.x+if(pos.x>1000) -66 else 66,pos.y+52)
    val destination get()=when(this) {
        FOREST,PASS_EXIT,BAY_EXIT,CAVE_EXIT -> Zone.PINES
        VILLAGE,DRAIN_EXIT,EXIT,MILL_ROAD -> Zone.TOWN
        FARM_ROAD,WILDS_EXIT -> Zone.MEADOW
        WILDS_GATE -> Zone.WILDS
        PEAK -> Zone.ALPINE
        BOAT,UP -> Zone.BAY
        MINE,DRAIN_CAVE -> Zone.GROTTO
        CAVE_DRAIN,SEWER -> Zone.CANAL
        DIVE -> Zone.REEF
        FLATS -> Zone.FLAT
        else -> null
    }
}

internal enum class Shift(val title:String,val coat:Coat,val icon:Shape,val actions:List<String>) {
    POLICE("Police officer",Coat.RANGER,Shape.SIGN,listOf("Stop traffic","Guide the crossing","Open the road")),
    DOCTOR("Doctor",Coat.CLINIC,Shape.PERSON,listOf("Listen to the heartbeat","Scan the arm","Wrap the cast")),
    FIRE("Firefighter",Coat.RESCUE,Shape.FIRE,listOf("Attach the hose","Turn the valve","Put out the fire")),
    MEDIC("Paramedic",Coat.MEDIC,Shape.PERSON,listOf("Move the stretcher","Fasten the belts","Return to the ambulance")),
    EXEC("Executive",Coat.SUIT,Shape.BOOK,listOf("Fill the order","Build a park","Sign the plan")),
    COURIER("Courier",Coat.POST,Shape.BOX,listOf("Load the van","Drive the route","Deliver the parcel")),
    PHOTO("Photographer",Coat.PHOTO,Shape.BIRD,listOf("Frame a bird","Focus on a second bird","Finish the album")),
    CRANE("Port worker",Coat.PORT,Shape.BOX,listOf("Load the first crate","Lift the second crate","Stow the last crate"))
}

internal enum class Sport(val title:String,val instruction:String) {
    TEST("Road test","Hold and steer between cones • Let go to brake"),
    GOLF("Golf","Drag toward the flag for power • Release to putt"),
    CROSS("Motocross","Hold and steer • Hit dirt ramps for airtime"),
    SNOW("Snowball fight","Drag to aim ahead • Release to throw"),
    SKATE("Ice skating","Swipe to push off • Coast through the stars"),
    SURF("Surfing","Lean into waves • Drag to steer"),
    SKI("Waterskiing","Lead the boat • Swing through the buoys")
}

/** Keep velocity between frames. The five moving sports use the same
 * thumb input but have different acceleration, coast, currents and jumps. */
internal class Course(val sport:Sport) {
    var count=0
    var clock=0f
    var ball=Spot(556f,790f)
    var drift=Spot(0f,0f)
    var shots=0
    var hit=0f
    var flight=0f
    var height=0f
    var pull:Spot?=null
    var input=Spot(0f,0f)
    var wake=Spot(0f,0f)
    private var airborne=0f
    val goal get()=if(sport==Sport.GOLF) 3 else 4
    val finished get()=count>=goal
    val target get():Spot {
        val i=count.coerceIn(0,3)
        return when(sport) {
            Sport.GOLF -> holes[i.coerceAtMost(2)]
            Sport.SNOW -> Spot(930f+sin(clock*1.6f+i)*274f,577f+cos(clock*1.9f+i)*136f)
            Sport.TEST -> street[i]
            Sport.SKATE -> ice[i]
            Sport.SURF,Sport.SKI -> sea[i]
            else -> gates[i]
        }
    }
    val aiming get()=sport==Sport.GOLF || sport==Sport.SNOW
    val busy get()=hit>0 || hypot(drift.x,drift.y)>14f
    var throwingFrom=Spot(946f,834f)
    val origin get()=if(sport==Sport.GOLF) ball else throwingFrom
    val end get()=pull?.let { Spot(origin.x+it.x,origin.y+it.y) } ?: origin
    val length get()=pull?.let { hypot(it.x,it.y) } ?: 0f
    fun control(dx:Float,dy:Float) {
        val dist=hypot(dx,dy)
        if(aiming) {
            if(busy) return
            val power=if(sport==Sport.GOLF) 755f else 866f
            val ratio=min(2.6f,power/max(1f,dist))
            pull=if(dist>12) Spot(dx*ratio,dy*ratio) else null
        } else {
            val ratio=1f/max(128f,dist)
            input=Spot(dx*ratio,dy*ratio)
        }
    }
    fun release():Boolean {
        input=Spot(0f,0f)
        if(!aiming || pull==null || finished || busy) return false
        if(sport==Sport.GOLF) {
            drift=Spot(pull!!.x*3.25f,pull!!.y*3.25f)
        } else {
            shots++
            flight=0.19f+length/2300f
            hit=flight
            ball=end
        }
        if(sport==Sport.GOLF) shots++
        pull=null
        return true
    }
    fun cancel() { pull=null; input=Spot(0f,0f) }
    fun slide(p:Spot,dt:Float):Spot {
        val coast=input.x==0f && input.y==0f
        val acceleration=when(sport) {
            Sport.CROSS -> if(height>0) 1.8f else 6f
            Sport.SKATE -> if(coast) 1.4f else 4f
            Sport.SURF -> 4.2f
            Sport.SKI -> 3.1f
            else -> if(coast) 13f else 7f
        }
        val speed=when(sport) {
            Sport.CROSS -> 550f
            Sport.SKATE -> 413f
            Sport.SURF -> 392f
            else -> 460f
        }
        val r=1-exp(-dt*acceleration)
        val current=if(sport==Sport.SURF) sin(clock*1.65f+p.y/167f)*94 else 0f
        wake=Spot(wake.x+(input.x*speed+current-wake.x)*r,wake.y+(input.y*speed-wake.y)*r)
        if(sport==Sport.CROSS) {
            airborne-=dt
            if(airborne< -0.35f && hypot(wake.x,wake.y)>260 && ramps.any { it.distance(p)<100 })
                airborne=0.7f
            height=if(airborne>0) 90*sin(PI.toFloat()*airborne/0.7f) else 0f
        }
        val x=(p.x+wake.x*dt).coerceIn(142f,1658f)
        val y=p.y+wake.y*dt
        return when(sport) {
            Sport.SURF,Sport.SKI -> Spot(x,y.coerceIn(766f,1087f))
            Sport.SKATE -> {
                val d=max(1f,hypot((x-1102)/431,(y-705)/271))
                Spot(1102+(x-1102)/d,705+(y-705)/d)
            }
            else -> Spot(x,y.coerceIn(231f,997f))
        }
    }
    fun step(dt:Float,p:Spot) {
        if(finished) return
        clock+=dt
        when(sport) {
            Sport.GOLF -> {
                val sand=hypot((ball.x-1448)/145,(ball.y-524)/84)<1
                val drag=if(sand) 9f else 3.25f
                val friction=exp(-drag*dt)
                val nx=ball.x+drift.x*(1-friction)/drag
                val ny=ball.y+drift.y*(1-friction)/drag
                ball=Spot(nx.coerceIn(208f,1575f),ny.coerceIn(304f,912f))
                drift=Spot(drift.x*friction*(if(nx!=ball.x) -0.51f else 1f),
                    drift.y*friction*(if(ny!=ball.y) -0.51f else 1f))
                if(ball.distance(target)<45 && hypot(drift.x,drift.y)<740) {
                    ball=target;count++;drift=Spot(0f,0f)
                } else if(!busy) drift=Spot(0f,0f)
            }
            Sport.SNOW -> if(hit>0) {
                hit=max(0f,hit-dt)
                if(hit==0f && ball.distance(target)<126) count++
            }
            else -> if(p.distance(target)<88) count++
        }
    }
    companion object {
        val ramps=listOf(Spot(965f,390f),Spot(956f,801f),Spot(824f,595f))
        private val holes=listOf(Spot(1060f,430f),Spot(1350f,829f),Spot(471f,536f))
        private val street=listOf(Spot(1179f,519f),Spot(586f,607f),Spot(586f,890f),Spot(1179f,619f))
        private val sea=listOf(Spot(405f,855f),Spot(818f,1037f),Spot(1481f,815f),Spot(535f,982f))
        private val ice=listOf(Spot(905f,552f),Spot(1307f,619f),Spot(1220f,889f),Spot(797f,811f))
        private val gates=listOf(Spot(685f,340f),Spot(1220f,470f),Spot(1450f,809f),Spot(410f,832f))
    }
}
