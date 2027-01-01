package com.family.kidview.pier

/** Each route links two residents. The second request pays off the first one's story. */
internal data class Favor(
    val title:String, val item:String, val lostAt:Place, val recipient:Place,
    val opening:String, val reply:String, val nextTitle:String, val nextLine:String,
    val ending:String, val favorite:Food
) {
    companion object {
        val stories=mapOf(
            Place.HOME to Favor("The runaway seeds","seed pouch",Place.HOME,Place.BLOOM,
                "The wind stole my red seed pouch! Find it near the cabin and take it to Flo. She can tell us what’s inside.",
                "Sunflowers! Here’s a handful for Maya’s garden. Tell her to try the planter across from the cabin.",
                "A little sunshine","Flo says these seeds grow taller than me. Water the planter across from my cabin with the watering can.",
                "Look at those flowers! I saved a seed for you.",Food.BERRY),
            Place.RIDGE to Favor("Snow mail","postcard",Place.RIDGE,Place.POST,
                "I dropped a postcard from the top of Snowcap. Can you find it and take it to Leo?",
                "That’s Eli on the ski jump! I’ll put the card in the window.",
                "First tracks","My postcard inspired a new skier. Show them how to pass all six ski gates at Snowcap.",
                "We’ll put your name on the next postcard!",Food.TOAST),
            Place.STARS to Favor("The missing lens","star lens",Place.STARS,Place.KITE,
                "My spare lens rolled down Star Hill. Get it to Noah before he goes looking for moon hares.",
                "I can see every whisker! Tell Iris I spotted a new star.",
                "A star with ears","Noah found a star shaped like a hare. Copy the pattern at the observatory so we can map it.",
                "I named a new constellation after our hare.",Food.TART),
            Place.WOODS to Favor("A tiny glow","glow jar",Place.WOODS,Place.MOTH,
                "My sample jar is glowing in the grove. Bring it to Zig to see who’s inside.",
                "A firefly! I’ll set it free near the others.",
                "Home by starlight","That little light needs company. Guide the five fireflies in Glow Grove.",
                "Now the whole trail twinkles when I walk home.",Food.APPLE),
            Place.POST to Favor("An address at sea","blue letter",Place.POST,Place.FERRY,
                "A letter for a boat blew out of my mailbag in Maple Square. Find it and ask Ola aboard the ferry.",
                "It’s an invitation to the boat parade! I know just who this is for.",
                "Parade post","Ola needs three more invitations delivered. Finish a mail route from Maple Square.",
                "All the crews are coming to the parade!",Food.MELT),
            Place.FARM to Favor("The last apple","golden apple",Place.FARM,Place.HOME,
                "Our best apple bounced right out of its basket. Look around Apple Acres and take it to Maya for planting.",
                "That’s a golden one. I’ll plant every seed.",
                "The next crop","We need a few more seeds for Maya. Catch six apples at Apple Acres.",
                "Our new orchard will have a tree just for you.",Food.LOAF),
            Place.LAKE to Favor("Message in a bottle","sealed bottle",Place.LAKE,Place.BEACON,
                "A bottle washed up by Lily Lake. Find it and bring it to Finn. He knows the old sailors’ code.",
                "It’s a drawing of a very rare fish. Sam will want to see this!",
                "Fish detective","What else lives in that water? Catch a fish at Lily Lake for our survey.",
                "Your catch is in my field notes, right next to the drawing.",Food.MELT),
            Place.FERRY to Favor("Driftwood map","rolled chart",Place.FERRY,Place.YARD,
                "My chart slipped off the boat at the Harbor. Find it and show Lee where the old bell sank.",
                "I know that cove! We can visit on the next tour.",
                "All aboard","Our guests want to follow the chart. Take them on a Harbor driving tour.",
                "The guests asked if you could drive every trip.",Food.BERRY),
            Place.GARAGE to Favor("One loose screw","brass cog",Place.GARAGE,Place.CLOCK,
                "I found a clock part in my toolbox and lost it again near Pit Lane. It belongs to Uma.",
                "My stopwatch gear! I’ll fix it in time for the race.",
                "Beat the clock","Uma fixed our stopwatch. Drive the Pit Lane rally so we can try it out.",
                "Every checkpoint worked. What a lap!",Food.TOAST),
            Place.BLOOM to Favor("A gift for Nell","flower basket",Place.BLOOM,Place.FARM,
                "I left a basket on Bloom Hill. Would you take it to Nell? Her orchard needs bees.",
                "Listen to that buzz! Please thank Flo for me.",
                "Bee breakfast","The bees will be hungry. Water all three beds on Bloom Hill.",
                "The bees have a whole row of new flowers to visit!",Food.APPLE),
            Place.KITE to Favor("A blurry mystery","silver photo",Place.KITE,Place.STARS,
                "I lost my picture of the night sky on Kite Ridge. Find it and ask Iris about the two long ears.",
                "Those aren’t stars. A hare sat on the telescope!",
                "Caught on camera","Can we catch the culprit? Photograph three hares on Kite Ridge.",
                "That one with the bent ear is our telescope visitor!",Food.CHEESE),
            Place.CLOCK to Favor("Late for practice","pocket watch",Place.CLOCK,Place.RIDGE,
                "I left a watch in Clock Square. Find it and get it to Eli before ski practice.",
                "Now I can time my skiers. But the town clocks disagree!",
                "Right on time","Eli spotted a problem. Fix the three stopped clocks in Clock Square.",
                "Every clock in town agrees again.",Food.TART),
            Place.MOTH to Favor("Wings in the woods","field notebook",Place.MOTH,Place.WOODS,
                "My field notebook is somewhere in Mothwood. Take it to Ash to check the wing drawings.",
                "I’ve seen those wings at dusk. Three kinds, I think.",
                "Counting wings","Ash thinks there are three kinds. Find three moths with the net in Mothwood.",
                "Three beautiful specimens! I drew your net in my notebook.",Food.BERRY),
            Place.YARD to Favor("Rust and gold","old key",Place.YARD,Place.GARAGE,
                "I lost a rusty key at the Shipyard. Dev can clean it up if you find it.",
                "Under the rust it says ‘three bells’. Tell Lee to start digging!",
                "The bell locker","Use the spade at the Shipyard to find all three bells for the locker.",
                "That key was worth saving. We found a whole set!",Food.CHEESE),
            Place.BEACON to Favor("Through the fog","signal flag",Place.BEACON,Place.LAKE,
                "My flag flew away on Beacon Beach. Find it and get it to Sam so the fishing boats can see him.",
                "Now I can signal to Finn. We’ll need lights for the way back.",
                "Lights for home","Sam’s boats are returning soon. Light all three lamps on Beacon Beach.",
                "Every boat made it back. I saw them from the tower.",Food.LOAF)
        )
    }
}

internal enum class QuestStep {
    OFFER, SEARCH, DELIVER, RETURN, FOLLOW_UP, WORK, THANKS, COMPLETE;
    val active get() = this==SEARCH || this==DELIVER || this==RETURN || this==WORK || this==THANKS
    val reward get() = if(this>=FOLLOW_UP) 35 else 20
}

internal enum class Memory { NONE, GIFT, DELIVERY, LOCAL_JOB, LANTERN, PARTY, FIRST, SECOND, FLOWERS, PET, SPEED, QUIET }

internal class Neighbor(val person:Citizen, saved:String?) {
    val place=person.work
    val story=Favor.stories.getValue(place)
    val name=person.name
    val favorite=story.favorite
    private val data=saved.orEmpty().split(',')
    private fun number(i:Int,max:Int=999999)=data.getOrNull(i)?.toIntOrNull()?.coerceIn(0,max) ?: 0
    var hearts=number(0,5)
    var firstDay=number(1)
    var lastDay=number(2)
    var giftDay=number(3)
    var workDay=number(4)
    var treatDay=number(5)
    var step=QuestStep.entries.getOrNull(number(6)) ?: QuestStep.OFFER
    var memory=Memory.entries.getOrNull(number(7)) ?: Memory.NONE
    var memoryDay=number(8)
    var events=number(9)
    var deliveredFrom=Place.entries.getOrNull(number(10)-1)
    var lastEvent=Happening.entries.getOrNull(number(11)-1)
    var metDays=number(12)
    var reactionDay=number(13)
    var stickers=number(14,15)
    var outingDay=number(15)
    var lastOuting=Hangout.entries.getOrNull(number(16)-1)
    var outingCount=number(17)
    var driveSpot=Place.entries.getOrNull(number(18)-1)
    var catchIndex=number(19,fishNames.lastIndex)
    val isFriend get()=hearts>=3 && firstDay>0
    fun hasSticker(plan:Hangout)=stickers and (1 shl plan.ordinal)!=0
    fun outingMemory()=when(lastOuting) {
        Hangout.HOME -> "Remember matching snacks at your cabin? I still think about those cards!"
        Hangout.FISH -> "We caught a ${fishNames[catchIndex]} together! That fish could really pull."
        Hangout.CAMP -> "I can still hear the owl from our campout at Whisper Camp."
        Hangout.RIDE -> "My favorite part of our drive was seeing ${driveSpot?.title ?: "the bay"} with you."
        null -> null
    }
    val title get()=if(step>=QuestStep.FOLLOW_UP) story.nextTitle else story.title
    val bond get()=when {
        hearts>=5 -> "Best friends"
        hearts>=3 -> "Friends"
        firstDay>0 -> "Neighbors"
        else -> "New face"
    }
    val awake get()=person.outside || person.working || person.visiting
    fun snapshot()=listOf(hearts,firstDay,lastDay,giftDay,workDay,treatDay,step.ordinal,memory.ordinal,
        memoryDay,events,(deliveredFrom?.ordinal ?: -1)+1,(lastEvent?.ordinal ?: -1)+1,metDays,reactionDay,
        stickers,outingDay,(lastOuting?.ordinal ?: -1)+1,outingCount,(driveSpot?.ordinal ?: -1)+1,catchIndex).joinToString(",")
    fun remember(what:Memory,day:Int,points:Int=0) {
        memory=what
        memoryDay=day
        hearts=(hearts+points).coerceAtMost(5)
    }
    fun recall():String?=when(memory) {
        Memory.GIFT -> "I still remember that ${favorite.title.lowercase()} you gave me!"
        Memory.DELIVERY -> deliveredFrom?.let { Favor.stories.getValue(it).reply }
        Memory.LOCAL_JOB -> "Thanks for helping with the work at ${place.title}."
        Memory.LANTERN -> "You found our lantern! I can see its glow from here."
        Memory.PARTY -> "You were wonderful at the ${lastEvent?.title?.lowercase() ?: "fair"}. I told my neighbors!"
        Memory.FIRST -> "I’m glad you found my ${story.item}."
        Memory.SECOND -> story.ending
        Memory.FLOWERS -> "Those flowers you watered made my morning."
        Memory.PET -> "Is your little friend coming along today too?"
        Memory.SPEED -> "You zipped past me! Slow down near the crossing, please."
        Memory.QUIET -> "Those quiet feet fooled me last time!"
        Memory.NONE -> null
    }
}
