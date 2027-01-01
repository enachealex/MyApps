package com.family.kidview.pier

import kotlin.math.*

/** Durable household and story state. Older Lantern Bay saves have none of these optional fields. */
internal class BayLife(val bay: BayGame, read: (String) -> String?) {
    private val values = read("life").orEmpty().split(',')
    private fun value(index: Int, max: Int = 999999, default: Int = 0) =
        values.getOrNull(index)?.toIntOrNull()?.coerceIn(0,max) ?: default
    var chapter = Chapter.entries[value(0,Chapter.DONE.ordinal)]
        private set
    var day = value(1,default=1).coerceAtLeast(1)
        private set
    var elapsed = value(2,363,if(bay.evening) 248 else 0).toFloat()
        private set
    var energy = value(3,5,5)
        private set
    var pet = Pet.entries.getOrNull(value(4)-1)
        private set
    var hearts = value(5,5)
        private set
    private var restingHearts=value(31,5)
    private var visited=value(32,15)
    var hat = value(6,3)
    var tent = value(7)==1
        private set
    var sticks = value(8,7)
        private set
    var fire = value(9)==1
        private set
    var stock = value(10,3)
        private set
    var orders = value(11)
        private set
    var voyages = value(12)
        private set
    var boat = Boat.entries[value(13,1)]
        private set
    var cargo = value(14,3)
        private set
    var lunches = value(15)
        private set
    var gardenDay = value(16)
        private set
    var picnicDay = value(17)
        private set
    var petFoodDay = value(18)
        private set
    var atFestival = value(19)==1
        private set
    private val bag = Food.entries.associateWith { value(20+it.ordinal,99) }.toMutableMap()
    private val cart = Food.groceries.associateWith { value(27+it.ordinal,12) }.toMutableMap()
    val outing = Outing(this,read("room"),read("inside"))
    val room get() = outing.room
    val fireworks get() = room == Room.DOCK && atFestival
    val hour get() = if (bay.evening) (18 + ((elapsed-220).coerceAtLeast(0f)/24).toInt())
        else 8 + (elapsed/22).toInt().coerceAtMost(9)
    val clock get() = "Day $day  •  ${if(hour%12==0) 12 else hour%12} ${if(hour>=12) "PM" else "AM"}"
    var time = 0f
    var petPos = if (room==null) bay.player else outing.pos
    var ball: Spot? = null
        private set
    var fetched = false
        private set

    fun snapshot(): String {
        val list = listOf(chapter.ordinal,day,elapsed.toInt(),energy,(pet?.ordinal ?: -1)+1,hearts,hat,
            if(tent) 1 else 0,sticks,if(fire) 1 else 0,stock,orders,voyages,boat.ordinal,cargo,lunches,
            gardenDay,picnicDay,petFoodDay,if(atFestival) 1 else 0) +
            Food.entries.map(::count) + Food.groceries.map(::inCart) + listOf(restingHearts,visited)
        return "life=${list.joinToString(",")};room=${room?.name};inside=${outing.pos.x},${outing.pos.y}"
    }

    fun count(food: Food) = bag.getValue(food)
    fun give(food:Food):Boolean {
        if(count(food)==0) return false
        bag[food]=count(food)-1
        return true
    }
    fun receive(food:Food):Boolean {
        if(count(food)+inCart(food)>=99) return false
        bag[food]=count(food)+1
        return true
    }
    fun inCart(food: Food) = cart[food] ?: 0
    val total get() = Food.groceries.sumOf { inCart(it)*it.price }
    val items get() = cart.values.sum()
    val order get() = if (chapter == Chapter.COOK) Food.TOAST else Food.meals[orders%3]
    val requested get() = Food.groceries[(day+bay.jobs%4+stock*3)%4]
    val picked get() = when {
        chapter!=Chapter.SHOP -> null
        count(Food.APPLE)+inCart(Food.APPLE)==0 -> Station.APPLES
        count(Food.LOAF)+inCart(Food.LOAF)==0 -> Station.BREAD
        else -> Station.TILL
    }
    val goal: Station get() = when (chapter) {
        Chapter.LETTER, Chapter.REUNION -> Station.JUNE
        Chapter.SHOP -> picked!!
        Chapter.COOK -> when {
            count(Food.TOAST)>0 -> Station.BO
            count(Food.APPLE)+inCart(Food.APPLE)==0 -> Station.APPLES
            count(Food.LOAF)+inCart(Food.LOAF)==0 -> Station.BREAD
            !canCook(Food.TOAST) -> Station.TILL
            else -> Station.OVEN
        }
        Chapter.PAL -> Station.PETS
        Chapter.CAMP -> when {
            !tent || fire -> Station.TENT
            sticks == 7 -> Station.HEARTH
            else -> Station.entries.first { it.wood && !gathered(it) }
        }
        Chapter.SAIL -> if(room==Room.SEA) Station.JETTY else Station.BOAT
        Chapter.PARTY, Chapter.DONE -> Station.LIGHTS
    }

    private fun next() {
        chapter = Chapter.entries[chapter.ordinal+1]
    }
    fun notice(s: String, cue: Cue = Cue.PEARL) {
        bay.say(s)
        bay.cue?.invoke(cue)
    }
    private fun earn(amount: Int, label: String) {
        bay.addCoins(amount,true)
        notice("$label • +$amount coins",Cue.DELIVERY)
    }
    fun met(f: Friend)=visited and (1 shl f.ordinal)!=0
    fun walker(f: Friend): Spot {
        bay.speaker?.let { if(it.walker==f) return it.center }
        val p=f.meeting
        return Spot(p.x+99*sin(time*0.66f+f.ordinal),p.y+9*sin(time*2+f.ordinal))
    }
    fun share(f: Friend): Boolean {
        val snack=f.favorite
        if(met(f) || room!=null || bay.atPier || bay.player.distance(f.meeting)>190f || count(snack)==0) return false
        bag[snack]=count(snack)-1
        visited=visited or (1 shl f.ordinal)
        earn(f.tip,"${f.title}’s picnic")
        return true
    }

    fun meetJune() {
        if (room!=Room.CABIN) return
        when (chapter) {
            Chapter.LETTER -> {
                next()
                bay.addCoins(18)
                notice("June gave you 18 coins • Visit Clover Market",Cue.PICKUP)
            }
            Chapter.REUNION -> {
                next()
                notice("Sails mended • Meet Nori at the quay",Cue.DELIVERY)
            }
            else -> Unit
        }
    }

    fun basket(food: Food, delta: Int) {
        if(room!=Room.MARKET || food.cooked || abs(delta)!=1) return
        if (delta>0 && (items>=12 || count(food)+inCart(food)>=99)) {
            notice("Basket full • Visit checkout")
            return
        }
        cart[food] = (inCart(food)+delta).coerceAtLeast(0)
        notice("${food.title} • Basket $items for $total coins")
    }

    fun checkout(): Boolean {
        if (room!=Room.MARKET || Food.groceries.any { count(it)+inCart(it)>99 }) return false
        val cost = total
        if ((cost==0 && !(chapter==Chapter.SHOP && picked==Station.TILL)) || !bay.spend(cost)) return false
        for(f in Food.groceries) {
            bag[f] = count(f)+inCart(f)
            cart[f] = 0
        }
        if(chapter==Chapter.SHOP && picked==Station.TILL) {
            next()
            notice("Supplies packed • Visit Honeybee Café",Cue.PICKUP)
        } else notice("Groceries packed • $cost coins spent")
        return true
    }

    fun sort(food: Food): Boolean {
        if(room!=Room.MARKET) return false
        if(food!=requested) {
            notice("Try the ${requested.title.lowercase()}",Cue.BUMP)
            return false
        }
        stock++
        if(stock>=4) {
            stock=0
            earn(14,"Shelves filled")
            return true
        } else notice("Good match • $stock/4")
        return false
    }

    fun canCook(food: Food) = food.cooked && food.ingredients.all { count(it)>0 } && count(food)<99
    fun cook(food: Food): Boolean {
        if (room!=Room.CABIN && room!=Room.CAFE || !canCook(food)) return false
        for (f in food.ingredients) bag[f]=count(f)-1
        bag[food]=count(food)+1
        notice("${food.title} is ready!",Cue.PICKUP)
        return true
    }
    fun buyMeal(food: Food): Boolean {
        if ((room!=Room.CAFE && room!=Room.DOCK) || !food.cooked ||
            count(food)>=99 || !bay.spend(food.price)) return false
        bag[food]=count(food)+1
        notice("${food.title} packed • Open your backpack")
        return true
    }
    fun serve(): Boolean {
        val meal = order
        if(room!=Room.CAFE || count(meal)==0) return false
        bag[meal]=count(meal)-1
        orders++
        if(chapter==Chapter.COOK) next()
        earn(meal.price+10,"Order served")
        return true
    }
    fun packLunch(food: Food): Boolean {
        if(room!=Room.CAFE || food.cooked || count(food)==0 || food!=lunchFood) return false
        bag[food]=count(food)-1
        lunches++
        earn(food.price+8,"Lunch packed")
        return true
    }
    val lunchFood get() = Food.groceries[lunches%4]

    fun eat(food: Food, feeding: Boolean=false) {
        if(count(food)<=0) return
        if(feeding) {
            if(pet==null) return
            hearts=min(5,hearts+1)
            petFoodDay=day
        } else energy=min(5,energy+if(food.cooked) 3 else 1)
        bag[food]=count(food)-1
        if(!feeding) bay.wild.eat(food) else bay.wild.act(Motion.REACH)
        notice(if(feeding) "${pet?.title} loved that snack!" else "Yum! Energy $energy/5")
    }
    fun harvest() {
        if (room!=Room.CABIN || bay.level<3 || gardenDay==day || count(Food.BERRY)>=99) return
        gardenDay=day
        bag[Food.BERRY]=count(Food.BERRY)+1
        notice("Greenhouse berries picked!")
    }
    fun adopt(choice: Pet) {
        if(room!=Room.CABIN || choice==pet) return
        pet=choice
        val previous=hearts
        hearts=max(1,restingHearts)
        restingHearts=previous
        petFoodDay=0
        resetPet()
        notice("Welcome, ${choice.title}!",Cue.PICKUP)
    }
    fun resetPet() {
        petPos = if(room==null) bay.player else outing.pos
        ball=null
        fetched=false
    }
    fun prepareFetch() {
        if(pet==null || room==Room.SEA || ball!=null || (room==null && bay.driving!=null)) return
        val p=if(room==null) bay.player else outing.pos
        bay.errand(Spot(p.x,p.y-89),"Flick the ball up for ${pet?.title}",Stroke.LIFT,Item.BALL) {
            bay.wild.act(Motion.THROW)
            fetch()
        }
    }
    fun fetch() {
        if(pet==null || room==Room.SEA || ball!=null || (room==null && bay.driving!=null)) return
        val p = if(room==null) bay.player else outing.pos
        ball = if(room==null) listOf(Spot(p.x+270,p.y),Spot(p.x-270,p.y),
            Spot(p.x,p.y+270),Spot(p.x,p.y-270)).firstOrNull(BayMap::open)
        else Spot(if(p.x<600) 952f else 236f,473f)
        fetched=false
        notice("Fetch, ${pet?.title}!",Cue.KICK)
    }

    fun step(dt: Float) {
        time+=dt
        val before = elapsed
        elapsed += dt
        if(elapsed>=364) {
            morning()
            notice("A new day in Lantern Bay")
        } else {
            if(before<220f && elapsed>=220f) bay.evening=true
            if((before/55).toInt()!=(elapsed/55).toInt()) energy=max(0,energy-1)
        }
        if (pet==null || room==Room.SEA || (room==null && bay.driving!=null)) return
        val owner = if(room==null) bay.player else outing.pos
        val alongside=Spot(owner.x+if(owner.x<245 || (room==null && owner.x<bay.district.point.x)) 92 else -92,owner.y+7)
        val dest = if(ball==null) alongside else ball?.takeUnless { fetched } ?: owner
        val d = petPos.distance(dest)
        if (d>if(ball==null) 5 else 15) petPos=petPos.toward(dest,dt*360)
        else if (ball!=null) {
            if(!fetched) fetched=true
            else {
                ball=null
                fetched=false
                hearts=min(5,hearts+1)
                if(chapter==Chapter.PAL) {
                    next()
                    notice("A scrap of lantern paper! Visit Whisper Camp",Cue.DELIVERY)
                } else notice("Good catch, ${pet?.title}!")
            }
        }
    }

    fun setEvening(value: Boolean) {
        bay.evening=value
        elapsed=if(value) 237f else 0f
        if(!value) atFestival=false
        bay.streets.residents.forEach { it.schedule(elapsed) }
        bay.town.refresh(false)
    }

    fun gathered(s: Station) = s.wood && sticks and (1 shl (s.ordinal-Station.LOG1.ordinal))!=0
    fun pitch() {
        if(room!=Room.CAMP || tent) return
        tent=true
        notice("Gather wood • Freeze when the owl looks")
        bay.friends.helpAtCamp()
    }
    fun collect(s: Station) {
        if(room!=Room.CAMP || !s.wood || gathered(s)) return
        if(!tent) return notice("Pitch a tent first")
        sticks=sticks or (1 shl (s.ordinal-Station.LOG1.ordinal))
        notice("Firewood ${sticks.countOneBits()}/3")
    }
    fun kindle() {
        if(room!=Room.CAMP || !tent || sticks!=7 || fire) return
        fire=true
        setEvening(true)
        earn(24,"Camp host")
    }
    fun toast() {
        if(room!=Room.CAMP || !fire) return
        if(picnicDay==day) return bay.friends.campfire()
        picnicDay=day
        energy=5
        notice("Toasted marshmallows • Energy full")
        bay.friends.campfire()
    }
    fun sleep() {
        if(room!=Room.CABIN && (room!=Room.CAMP || !fire)) return
        if(room==Room.CAMP) {
            bay.friends.campfire()
            if(chapter==Chapter.CAMP) next()
            fire=false
            sticks=0
            tent=false
        }
        morning()
        notice("Good morning! Day $day",Cue.PICKUP)
    }

    fun restOutside() {
        morning()
        notice("Good morning! Day $day",Cue.PICKUP)
    }
    private fun morning() {
        day++
        visited=0
        setEvening(false)
        bay.field.resetDay()
        energy=5
    }

    fun launch(choice: Boat) {
        if(room!=Room.DOCK) return
        boat=choice
        outing.enter(Room.SEA)
        notice("Steer to the glowing floats • Drag or tap")
    }
    val buoy get() = if(cargo==3) Station.JETTY.approach else routes[voyages%routes.size][cargo]
    fun salvage() {
        if(room!=Room.SEA || cargo>=3 || outing.pos.distance(buoy)>83) return
        cargo++
        notice(if(cargo==3) "All aboard! Return to the jetty" else "Lantern recovered • $cargo/3")
    }
    fun dock() {
        if(room!=Room.SEA) return
        val delivered = cargo==3 && outing.pos.distance(Station.JETTY.approach)<110
        outing.enter(Room.DOCK)
        if(delivered) {
            cargo=0
            voyages++
            if(chapter==Chapter.SAIL) next()
            earn(48,"Lantern rescue")
        } else notice("Moored • Kept $cargo lights aboard")
    }
    fun festival() {
        if(room!=Room.DOCK || chapter<Chapter.PARTY) return
        setEvening(true)
        atFestival=true
        if(chapter==Chapter.PARTY) {
            next()
            bay.addCoins(100)
            notice("Night Market open • +100 coins!",Cue.DELIVERY)
        } else notice("Welcome back to the Night Market!")
    }

    fun hint(): String {
        if(room?.workplace==true) return if(room!!.district.east) "Tap the tool or talk to the guide"
            else "Tap the desk to start a job"
        if(ball!=null) return "Fetch, ${pet?.title}!"
        if(room==Room.SEA) return if(cargo==3) "Return to the jetty • $cargo/3"
            else "Drag to steer • Rescue lights $cargo/3"
        if(room==Room.CAMP && tent && !fire && sticks!=7)
            return if(outing.awake) "Freeze in the red circle!" else "Gather wood • ${sticks.countOneBits()}/3"
        if(room==Room.MARKET) return "Tap a shelf • $items in basket for $total coins"
        if(room==goal.room && chapter!=Chapter.DONE) return "Next • ${goal.label}"
        return when(room) {
            Room.CAFE -> "Bo’s order • ${order.title}"
            Room.DOCK -> if(fireworks) "The Night Market is open!" else "Visit Nori or take a boat"
            else -> "Tap a sign to interact"
        }
    }

    companion object {
        private val routes = listOf(
            listOf(Spot(865f,344f), Spot(1960f,600f), Spot(1535f,1300f)),
            listOf(Spot(637f,1277f),Spot(2120f,1120f), Spot(1370f,320f)),
            listOf(Spot(855f,771f),Spot(1280f,1410f), Spot(2128f,330f)))
    }
}
