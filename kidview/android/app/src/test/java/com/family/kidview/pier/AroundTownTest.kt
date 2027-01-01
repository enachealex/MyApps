package com.family.kidview.pier

import org.junit.Assert.*
import org.junit.Test

class AroundTownTest {
    private fun game(data:String="")=BayGame(PierGame(),data)

    private fun BayGame.arrive() {
        repeat(2400) {
            step(1f/30)
            if(play!=null) return
        }
        fail("No interaction in ${life.room} at $here, $message")
    }
    private fun LocalPlay.drag(from:Spot,to:Spot) {
        assertTrue(hint,press(from))
        move(from.toward(to,from.distance(to)/2))
        lift(to)
    }
    private fun BayGame.answerWith(words:String) {
        val s=play as Speech
        s.replies.first { it.words.startsWith(words) }.choose()
    }

    @Test fun storyCheckoutSurvivesClosingHalfwayAndCommitsJustOnce() {
        val b=game("room=CABIN")
        b.tap(Station.JUNE.pos)
        b.arrive()
        val yes=(b.play as Speech).replies.first()
        yes.choose()
        yes.choose()
        assertEquals(18,b.coins)
        b.answerWith("I’ll go")
        repeat(1200) { b.step(1f/30) }
        assertEquals(Room.MARKET,b.life.room)
        for(s in listOf(Station.APPLES,Station.BREAD)) {
            b.tap(s.pos);b.arrive();b.workHere()
        }
        b.tap(Station.TILL.pos);b.arrive()
        val till=b.play as Register
        till.drag(till.source,till.source)
        assertEquals(Food.APPLE,till.next)
        till.drag(till.source,till.scanner)
        assertEquals(Food.LOAF,till.next)
        till.drag(till.source,till.scanner)
        assertEquals(7,till.due)
        till.drag(till.coinSpot(1),till.tray)
        assertEquals(2,till.due)
        assertEquals(18,b.coins)
        assertEquals(0,b.life.count(Food.APPLE))
        assertTrue(till.press(till.coinSpot(1)))
        b.putAway()
        till.lift(till.tray)
        assertEquals(18,b.coins)
        assertEquals(7,b.life.total)
        val reload=game(b.snapshot())
        reload.atStation(Station.TILL)
        val again=reload.play as Register
        assertEquals(Food.APPLE,again.next)
        reload.workHere()
        again.lift(again.tray)
        assertFalse(again.press(again.coinSpot(0)))
        assertEquals(11,reload.coins)
        assertEquals(Chapter.COOK,reload.life.chapter)
        assertEquals(0,reload.life.items)
        assertEquals(1,reload.life.count(Food.APPLE))
        assertEquals(1,reload.life.count(Food.LOAF))
    }

    @Test fun shortOnCoinsReturnOneAndPayForTheOther() {
        val b=game("room=MARKET;coins=4")
        b.life.basket(Food.APPLE,1)
        b.life.basket(Food.LOAF,1)
        b.atStation(Station.TILL)
        val till=b.play as Register
        repeat(2) { till.drag(till.source,till.scanner) }
        assertEquals(4,b.coins)
        assertEquals(2,b.life.items)
        till.drag(till.source,till.returns)
        assertEquals(1,b.life.items)
        b.workHere()
        assertEquals(0,b.coins)
        assertEquals(0,b.life.count(Food.APPLE))
        assertEquals(1,b.life.count(Food.LOAF))
    }

    @Test fun restaurantBellAndPanUseDifferentDestinationsForTheSameDish() {
        for(s in listOf(Station.MENU,Station.GRILL)) {
            val b=game("room=${s.room};coins=20")
            b.tap(s.pos);b.arrive()
            val counter=b.play as ServingBoard
            counter.drag(counter.place(1),counter.place(1))
            assertSame(counter,b.play)
            counter.drag(counter.place(1),counter.target)
            assertEquals(20,b.coins)
            assertEquals(0,b.life.count(Food.MELT))
            b.workHere()
            assertEquals(5,b.coins)
            assertEquals(1,b.life.count(Food.MELT))
        }
        val b=game("room=CAFE")
        b.atStation(Station.OVEN)
        val stove=b.play as ServingBoard
        stove.drag(stove.place(0),stove.target)
        assertSame(stove,b.play)
        Food.TOAST.ingredients.forEach { b.life.receive(it) }
        stove.drag(stove.place(0),stove.target)
        assertEquals(Food.TOAST,(b.play as Stove).pan.meal)
        assertEquals(1,b.life.count(Food.APPLE))
    }

    @Test fun accidentalDropsDoNotConsumeFoodAndTargetDeterminesWhoEats() {
        val b=game("room=CABIN;life=0,1,40,1")
        val l=b.life
        l.adopt(Pet.CAT)
        repeat(30) { b.step(0.03f) }
        repeat(2) { l.receive(Food.APPLE) }
        b.openPack()
        val bag=b.play as Backpack
        val apple=bag.slot(0)
        bag.drag(apple,apple)
        bag.drag(apple,Spot(231f,-25f))
        bag.press(apple);bag.move(bag.hero);bag.cancel();bag.lift(bag.hero)
        assertEquals(2,l.count(Food.APPLE))
        bag.drag(apple,bag.pet!!)
        assertEquals(1,l.energy)
        assertEquals(2,l.hearts)
        assertEquals(1,l.count(Food.APPLE))
        b.openPack()
        (b.play as Backpack).drag(apple,bag.hero)
        assertEquals(2,l.energy)
        assertEquals(2,l.hearts)
        assertEquals(Motion.BITE,b.wild.motion)
        assertEquals(0,l.count(Food.APPLE))
        b.openPack()
        (b.play as Backpack).drag(bag.slot(7),bag.hero)
        assertNotNull(l.ball)
        repeat(300) { b.step(0.03f) }
        assertNull(l.ball)
        assertEquals(3,l.hearts)
    }

    @Test fun borrowedToolCanBeHeldStowedAndSetDownFromTheSamePack() {
        val b=game("tools=1")
        b.openPack()
        val bag=b.play as Backpack
        bag.drag(bag.pocket,bag.pocket)
        assertTrue(bag.tools)
        bag.drag(bag.slot(1),bag.hero)
        assertNull(b.field.equipment)
        bag.drag(bag.slot(0),bag.hero)
        assertEquals(Gear.CAN,b.field.equipment)
        b.openPack(true)
        (b.play as Backpack).drag(bag.slot(0),bag.hero)
        assertNull(b.field.equipment)
        assertTrue(b.field.has(Gear.CAN))
        b.field.equip(Gear.CAN)
        b.openPack(true)
        (b.play as Backpack).drag(bag.slot(0),Spot(-200f,120f))
        assertFalse(b.field.has(Gear.CAN))
        assertNotNull(b.field.loose[Gear.CAN])
    }

    @Test fun speakerWaitsWhileTownMovesAndRepliesStillBranchAndPersist() {
        val b=game("life=0,1,40,4")
        val n=b.town[Place.HOME]
        b.findNeighbor(n.person);b.arrive()
        val pos=n.person.pos
        val before=b.life.elapsed
        val car=b.streets.vehicles.first()
        val street=car.pos
        repeat(60) { b.step(1f/30) }
        assertEquals(pos,n.person.pos)
        assertNotEquals(street,car.pos)
        assertTrue(b.life.elapsed>before)
        assertSame(n,b.speaker?.neighbor)
        val s=b.town.chats[n]
        b.answerWith("Tell me more")
        b.answerWith(s.topic.make)
        assertEquals(Beat.TEAM,s.beat)
        b.answerWith("Can we think")
        b.answerWith(s.topic.make)
        b.answerWith("Just you and me")
        assertEquals(Beat.WOOD,s.beat)
        assertTrue(n.isFriend)
        b.answerWith("Can I help")
        b.answerWith("I can do that")
        assertEquals(QuestStep.SEARCH,n.step)
        val saved=game(b.snapshot())
        val old=saved.town[Place.HOME]
        assertEquals(QuestStep.SEARCH,old.step)
        assertEquals(Beat.WOOD,saved.town.chats[old].beat)
        b.putAway()
        repeat(2100) { b.step(1f/30) }
        assertNotEquals(pos,n.person.pos)
    }

    @Test fun giftGoesToTheSpeakerOnlyOnceAndWrongFoodStaysPacked() {
        val b=game("life=0,1,40,4")
        val n=b.town[Place.BLOOM]
        b.findNeighbor(n.person);b.arrive()
        assertEquals(Room.GLASS,b.life.room)
        assertSame(n,b.speaker?.neighbor)
        val wrong=Food.entries.first { it!=n.favorite }
        b.life.receive(wrong)
        repeat(2) { b.life.receive(n.favorite) }
        val hearts=n.hearts
        b.openPack()
        val pack=b.play as Backpack
        pack.drag(pack.slot(wrong.ordinal),pack.guest!!)
        assertEquals(1,b.life.count(wrong))
        assertEquals(hearts,n.hearts)
        pack.drag(pack.slot(n.favorite.ordinal),pack.guest)
        assertEquals(hearts+1,n.hearts)
        assertEquals(1,b.life.count(n.favorite))
        b.converse(n.person)
        b.openPack()
        val again=b.play as Backpack
        again.drag(again.slot(n.favorite.ordinal),again.guest!!)
        assertEquals(1,b.life.count(n.favorite))
    }

    @Test fun trailPurchasesNeverChargeOnApproachCancelOrReload() {
        val costs=mapOf(Thing.CAMP to 24,Thing.GEAR to 8,Thing.FLATS to 32,Thing.MARKET to 24,
            Thing.GAS to 4,Thing.AD to 5,Thing.PC to 5)
        for((item,price) in costs) {
            val b=game("coins=100")
            b.wild.enter(item.z)
            b.wild.fuel=50f
            b.tap(item.pos)
            b.arrive()
            val till=b.play as Register
            assertEquals(item.label,price,till.due)
            val firstStack=till.stacks.first()
            till.drag(till.coinSpot(0),till.tray)
            assertEquals(100,b.coins)
            assertEquals(price-firstStack,till.due)
            b.putAway()
            val back=game(b.snapshot())
            assertEquals(100,back.coins)
            assertNull(back.play)
            back.tap(item.pos)
            back.arrive()
            back.workHere()
            assertEquals(item.label,100-price,back.coins)
            assertEquals(100-price,game(back.snapshot()).coins)
            when(item) {
                Thing.FLATS -> assertEquals(Zone.FLAT,back.wild.zone)
                Thing.CAMP -> assertEquals(1,back.wild.owns)
                Thing.MARKET -> assertEquals(2,back.wild.owns)
                Thing.GEAR -> assertEquals(8,back.wild.owns)
                Thing.GAS -> assertEquals(100f,back.wild.fuel,0.01f)
                else -> assertEquals(back.life.day,back.wild.adDay)
            }
        }
    }

    @Test fun tapKitToWorkAndPackLunchUsingTheRequestedGrocery() {
        val b=game("room=MARKET")
        b.tap(Station.STOCK.pos)
        b.arrive()
        b.answerWith("Let’s stock")
        repeat(4) { b.workHere() }
        assertEquals(14,b.coins)
        val snack=b.life.lunchFood
        b.life.receive(snack)
        b.goInside(Room.CAFE)
        repeat(1000) { b.step(0.03f) }
        b.tap(Station.PACK.pos)
        b.arrive()
        val bag=b.play as Backpack
        bag.drag(bag.slot(snack.ordinal),bag.guest!!)
        assertEquals(0,b.life.count(snack))
        assertEquals(1,b.life.lunches)
        assertEquals(22+snack.price,b.coins)
    }

    @Test fun everyNeighborCanTalkInPersonAndMakeAnOutingPlan() {
        for(place in Place.entries) {
            val b=game("life=0,1,36,4")
            val n=b.town[place]
            b.findNeighbor(n.person)
            b.arrive()
            assertSame(n,b.speaker?.neighbor)
            b.answerWith(b.town.chats[n].topic.make)
            b.answerWith("Just you and me")
            b.answerWith("Hang out?")
            b.answerWith("Go camping")
            assertSame(n,b.friends.pal)
            assertEquals(Hangout.CAMP,b.friends.plan)
            assertNull(b.play)
        }
    }

    @Test fun abandonedOrderAndStaleRegisterCannotChargeOrDuplicateASale() {
        val b=game("room=CAFE;coins=20")
        b.atStation(Station.MENU)
        val board=b.play as ServingBoard
        board.drag(board.place(2),board.target)
        val till=b.play as Register
        assertTrue(till.press(till.coinSpot(till.stacks.lastIndex)))
        b.leaveRoom()
        till.lift(till.tray)
        assertEquals(20,b.coins)
        assertEquals(0,b.life.count(Food.TART))
        val g=game("room=MARKET;coins=20")
        g.life.basket(Food.APPLE,1)
        g.atStation(Station.TILL)
        val first=g.play as Register
        first.drag(first.source,first.scanner)
        assertTrue(first.press(first.coinSpot(first.stacks.lastIndex)))
        g.life.basket(Food.LOAF,1)
        first.lift(first.tray)
        assertEquals(20,g.coins)
        assertEquals(2,g.life.items)
    }

    @Test fun walkingPicnicAndTrailFoodUseTheSamePack() {
        val b=game()
        val f=Friend.JUNE
        b.life.receive(f.favorite)
        b.tap(b.life.walker(f));b.arrive()
        assertSame(f,b.speaker?.walker)
        b.answerWith("I packed")
        val pack=b.play as Backpack
        pack.drag(pack.slot(f.favorite.ordinal),pack.guest!!)
        assertEquals(f.tip,b.coins)
        assertTrue(b.life.met(f))
        b.wild.enter(Zone.PINES)
        b.life.receive(Food.LOAF)
        b.openPack()
        val trail=b.play as Backpack
        trail.drag(trail.slot(Food.LOAF.ordinal),trail.hero)
        assertEquals(0,b.life.count(Food.LOAF))
        assertEquals(Motion.BITE,b.wild.motion)
    }
}
