package com.family.kidview.pier

import kotlin.math.abs

/** The same spots are used for drawing, touch targets, walking and journal directions. */
internal enum class Room(val title: String, val district: Place) {
    CABIN("Inside Cedar Cabin", Place.HOME),
    MARKET("Clover Market", Place.POST),
    CAFE("Honeybee Café", Place.POST),
    CAMP("Whisper Camp", Place.WOODS),
    DOCK("Lantern Quay", Place.FERRY),
    SEA("Firefly Sound", Place.FERRY),
    LODGE("Snowcap Lodge",Place.RIDGE),
    DOME("Observatory",Place.STARS),
    HUT("Forest Hut",Place.WOODS),
    MAIL("Post Office",Place.POST),
    BARN("Apple Barn",Place.FARM),
    BAIT("Tackle Shop",Place.LAKE),
    PORT("Ferry Terminal",Place.FERRY),
    MOTORS("Pit Lane Motors",Place.GARAGE),
    GLASS("Glasshouse",Place.BLOOM),
    PHOTO("Photo Studio",Place.KITE),
    REPAIR("Clockworks",Place.CLOCK),
    FIELD("Field Station",Place.MOTH),
    STORE("Salvage Shed",Place.YARD),
    TOWER("Lighthouse",Place.BEACON);

    val workplace get() = ordinal >= LODGE.ordinal
    val outdoor get() = this == CAMP || this == DOCK || this == SEA
    val width get() = if (this == SEA) 2400f else 1200f
    val height get() = if (this == SEA) 1600f else 800f
    val entrance get() = when (this) {
        MARKET -> Spot(1880f,1565f)
        CAFE -> Spot(2790f,1565f)
        CAMP -> Spot(355f,1565f)
        DOCK -> Spot(2280f,2970f)
        else -> district.door
    }
    val stations by lazy { Station.entries.filter { it.room == this } }
    val step get() = when(this) {
        CAMP, MARKET, CAFE -> Spot(entrance.x,entrance.y+39)
        DOCK -> entrance
        else -> Spot(entrance.x,entrance.y+55)
    }
    companion object {
        val doors by lazy { listOf(MARKET,CAFE,CAMP,DOCK) }
        val buildings by lazy { entries.filter { it.workplace || it==CABIN }.associateBy { it.district } }
        fun main(place: Place) = buildings.getValue(place)
        fun crossing(district: Place,p: Spot):Room? {
            val r=main(district)
            if(abs(p.x-r.step.x)<49 && abs(p.y-r.step.y)<20) return r
            return doors.firstOrNull { it.district==district && abs(p.x-it.step.x)<48 && abs(p.y-it.step.y)<21 }
        }
    }
}

internal enum class Friend(val title: String, val color: Int, val walk: Place, val favorite: Food) {
    JUNE("June",0x448857,Place.FARM,Food.BERRY),
    BO("Bo",0xc95831,Place.RIDGE,Food.APPLE),
    KIT("Kit",0xa55076,Place.LAKE,Food.CHEESE),
    NORI("Nori",0x3975ad,Place.GARAGE,Food.LOAF);

    val meeting=Spot(walk.point.x-320,walk.point.y+143)
    val tip get()=favorite.price+15
}

internal enum class Food(val title: String, val price: Int, val tone: Int) {
    APPLE("Apple",3,RED), LOAF("Bread",4,0xe6a24e),
    BERRY("Berries",5,0x6551ad), CHEESE("Cheese",6,GOLD),
    TOAST("Apple toast",12,0xdf9845), MELT("Cheese melt",15,GOLD), TART("Berry tart",16,0xc74d75);

    val ingredients: List<Food> get() = when (this) {
        TOAST -> listOf(APPLE,LOAF)
        MELT -> listOf(CHEESE,LOAF)
        TART -> listOf(BERRY,LOAF)
        else -> emptyList()
    }
    val cooked get() = ordinal>=4
    companion object {
        val meals = entries.filter { it.cooked }
        val groceries = entries.filterNot { it.cooked }
    }
}

internal enum class Pet(val title: String, val kind: String, val coat: Int) {
    PUP("Maple","puppy",0xe2a15b), CAT("Fig","kitten",0x8f90af)
}
internal enum class Boat(val title: String, val speed: Float, val color: Int) {
    SKIFF("Skipper",285f,0xf55b47), CUTTER("Bluefin",420f,0x2268bb)
}

internal enum class Station(val room: Room, val label: String, x: Int, y: Int,
                            val friend: Friend? = null, val food: Food? = null) {
    BED(Room.CABIN,"Sleep",174,314), CLOSET(Room.CABIN,"Dress up",416,314),
    KITCHEN(Room.CABIN,"Kitchen",723,314), PANTRY(Room.CABIN,"Fridge",1026,314),
    PETS(Room.CABIN,"Pets",199,654), JUNE(Room.CABIN,"June",935,632,Friend.JUNE),
    APPLES(Room.MARKET,"Apples",164,314,food=Food.APPLE), BREAD(Room.MARKET,"Bread",445,314,food=Food.LOAF),
    BERRIES(Room.MARKET,"Berries",738,314,food=Food.BERRY), CHEESE(Room.MARKET,"Cheese",1020,314,food=Food.CHEESE),
    TILL(Room.MARKET,"Checkout",215,658), STOCK(Room.MARKET,"Shop job",947,638,Friend.KIT),
    OVEN(Room.CAFE,"Stove",225,314), BO(Room.CAFE,"Chef Bo",575,314,Friend.BO),
    MENU(Room.CAFE,"Order",975,314), TABLE(Room.CAFE,"Eat here",222,644),
    PACK(Room.CAFE,"Make lunch",937,650),
    TENT(Room.CAMP,"Tent",202,313), LOG1(Room.CAMP,"Wood",672,225),
    LOG2(Room.CAMP,"Wood",1042,408), LOG3(Room.CAMP,"Wood",721,693),
    HEARTH(Room.CAMP,"Firepit",397,622), KIT(Room.CAMP,"Kit",170,622,Friend.KIT),
    BOAT(Room.DOCK,"Boats",957,410), NORI(Room.DOCK,"Nori",338,401,Friend.NORI),
    GRILL(Room.DOCK,"Pier grill",166,652), LIGHTS(Room.DOCK,"Festival",670,329),
    JETTY(Room.SEA,"Return",260,815);

    val pos = Spot(x.toFloat(),y.toFloat())
    val wood get() = this == LOG1 || this == LOG2 || this == LOG3
    val approach by lazy { when {
        room == Room.SEA -> Spot(354f,815f)
        wood -> Spot(pos.x,pos.y+50)
        food!=null -> Spot(pos.x,510f)
        this==JUNE -> Spot(782f,585f)
        this==TILL -> Spot(522f,535f)
        this==GRILL -> Spot(548f,569f)
        room.outdoor -> Spot(pos.x+if(pos.x>600) -114 else 114,pos.y+50)
        this==BO -> Spot(pos.x-114,398f)
        this==OVEN -> Spot(534f,408f)
        this==KITCHEN -> Spot(441f,408f)
        this==MENU -> Spot(652f,408f)
        y < 400 -> Spot(pos.x,398f)
        else -> Spot(pos.x+if(pos.x>600) -139 else 139,540f)
    } }
}

internal enum class Chapter(val title: String, val guide: String, val friend: Friend, val line: String) {
    LETTER("The windstorm","Meet June inside Cedar Cabin.",Friend.JUNE,
        "Last night the wind swept our floating lanterns out to sea! Will you help us put the Night Market back together?"),
    SHOP("An empty pantry","Pick up an apple and bread at Clover Market, then check out.",Friend.KIT,
        "Bo has a hungry crew and an empty kitchen. My apple trees survived the storm. Let's make his favorite snack."),
    COOK("Breakfast for Bo","Make apple toast at the café stove and serve it to Bo.",Friend.BO,
        "I found a tiny paw print in the flour. Someone followed the lantern trail back to Cedar Cabin!"),
    PAL("A furry detective","Choose a pet at home and play fetch together.",Friend.JUNE,
        "These little noses are good at finding things. Try a game of fetch. See what your new friend brings back."),
    CAMP("A night in the pines","Pitch a tent. Sneak past the owl for three logs, light the fire and sleep at camp.",Friend.KIT,
        "A scrap of lantern paper! I saw lights drifting along the shore. Stay the night and we'll watch where they go."),
    SAIL("Lights at sea","Take a boat from Lantern Quay. Collect three floating lights and bring them back to the jetty.",Friend.NORI,
        "Those lights are ours! Follow the gold compass. Bring all three back and I can get the boats ready for the parade."),
    REUNION("A final stitch","Bring the rescued lights to June at home.",Friend.JUNE,
        "The lanterns still glow! Bo has the treats and Kit has the bunting. Help me stitch the sails back on."),
    PARTY("Opening night","Meet everyone at the festival arch on Lantern Quay.",Friend.NORI,
        "We saved the front seat for you. When you're ready, send those lights up over the bay!"),
    DONE("Keeper of the bay","The Night Market is open. Visit the arch to replay the fireworks.",Friend.BO,
        "The whole bay is glowing again! There's a little souvenir at your house. Come back for another shift anytime.")
}
