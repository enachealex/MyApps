package com.family.kidview.pier

import org.junit.Assert.*
import org.junit.Test

class NightMarketTest {
    private fun BayGame.advance(until: ()->Boolean) {
        repeat(2400) {
            step(1f/30)
            if(until()) return
        }
        fail("Stuck at $player in ${life.room}, ${life.outing.pos} toward ${life.outing.dest}")
    }
    private fun BayGame.enter(r: Room) {
        goInside(r)
        advance { life.room==r }
    }
    private fun BayGame.interact(s: Station) {
        assertEquals(s.room,life.room)
        tap(s.pos)
        advance { life.outing.dest==null }
        when(val obj=play) {
            is Speech -> {
                assertEquals(s,obj.request)
                obj.replies.first().choose()
                if(s==Station.BO) {
                    val bag=play as Backpack
                    assertTrue(bag.press(bag.slot(life.order.ordinal)))
                    bag.lift(bag.guest!!)
                }
            }
            is ServingBoard -> {
                assertTrue(obj.press(obj.place(0)))
                obj.lift(obj.target)
                assertTrue(play is Stove)
                putAway()
            }
            else -> workHere()
        }
    }
    private fun BayGame.voyage(b: Boat) {
        enter(Room.DOCK)
        life.launch(b)
        assertEquals(Room.SEA,life.room)
        repeat(4) { i ->
            life.outing.pilot()
            advance { life.outing.dest==null }
            if(i<3) { step(1f/30);workHere() }
            if(i<3) assertEquals("Voyage ${life.voyages} at ${life.outing.pos} to ${life.buoy}: $message",i+1,life.cargo)
        }
        assertEquals(Room.DOCK,life.room)
    }
    private fun BayGame.reload()=BayGame(PierGame(pier.snapshot()),snapshot())

    @Test fun entireStoryFromScratchWithRestartsAndNoDuplicateFinalReward() {
        var g=BayGame(PierGame())
        g.enter(Room.CABIN)
        g.interact(Station.JUNE)
        g.life.meetJune()
        g.life.meetJune()
        assertEquals(18,g.coins)
        g.enter(Room.MARKET)
        g.interact(Station.APPLES)
        g=g.reload()
        assertEquals(3,g.life.total)
        g.interact(Station.BREAD)
        g.interact(Station.TILL)
        assertFalse(g.life.checkout())
        assertEquals(11,g.coins)
        g.enter(Room.CAFE)
        g.interact(Station.OVEN)
        assertTrue(g.life.cook(Food.TOAST))
        assertFalse(g.life.cook(Food.TOAST))
        g.interact(Station.BO)
        assertEquals(1,g.life.orders)
        assertFalse(g.life.serve())
        assertEquals(Chapter.PAL,g.life.chapter)
        g.enter(Room.CABIN)
        g.interact(Station.PETS)
        g.life.adopt(Pet.PUP)
        g.life.fetch()
        g.advance { g.life.ball==null }
        assertEquals(2,g.life.hearts)
        g=g.reload()
        assertEquals(Pet.PUP,g.life.pet)
        g.enter(Room.CAMP)
        g.interact(Station.TENT)
        repeat(15) {
            if(g.life.sticks!=7) g.interact(g.life.goal)
        }
        assertEquals(7,g.life.sticks)
        g.interact(Station.HEARTH)
        assertTrue(g.evening)
        g=g.reload()
        g.interact(Station.TENT)
        assertEquals(2,g.life.day)
        assertFalse(g.evening)
        assertEquals(Chapter.SAIL,g.life.chapter)
        g.voyage(Boat.SKIFF)
        assertEquals(Chapter.REUNION,g.life.chapter)
        g.enter(Room.CABIN)
        g.life.meetJune()
        g.enter(Room.DOCK)
        g.interact(Station.LIGHTS)
        g.life.festival()
        val finalBalance=18-7+22+24+48+100
        assertEquals(finalBalance,g.coins)
        g=g.reload()
        assertTrue(g.life.fireworks)
        assertEquals(Chapter.DONE,g.life.chapter)
        g.life.festival()
        assertEquals(finalBalance,g.coins)
    }

    @Test fun noMoneyRequiredToStartAndNoNegativeBalances() {
        val g=BayGame(PierGame())
        g.enter(Room.MARKET)
        val l=g.life
        repeat(13) { l.basket(Food.CHEESE,1) }
        assertEquals(12,l.items)
        assertFalse(l.checkout())
        assertEquals(0,l.count(Food.CHEESE))
        repeat(11) { l.basket(Food.CHEESE,-1) }
        repeat(4) { l.sort(l.requested) }
        assertEquals(14,g.coins)
        assertTrue(l.checkout())
        assertFalse(l.checkout())
        assertFalse(g.spend(-3))
        assertEquals(8,g.coins)
        g.enter(Room.CABIN)
        l.adopt(Pet.CAT)
        l.eat(Food.CHEESE,true)
        l.eat(Food.CHEESE,true)
        assertEquals(2,l.hearts)
        assertEquals(0,l.count(Food.CHEESE))
    }

    @Test fun pilotReachesEveryFloatAndCanResumeMidVoyage() {
        var g=BayGame(PierGame())
        for(boat in Boat.entries) repeat(3) { g.voyage(boat) }
        assertEquals(6*48,g.coins)
        g.life.launch(Boat.CUTTER)
        g.life.outing.pilot()
        g.advance { g.play is Errand }
        assertEquals(0,g.life.cargo)
        g.workHere()
        assertEquals(1,g.life.cargo)
        g=g.reload()
        assertEquals(Boat.CUTTER,g.life.boat)
        g.life.dock()
        assertEquals(1,g.life.cargo)
        assertEquals(6*48,g.coins)
        g.life.launch(Boat.CUTTER)
        repeat(3) { leg ->
            g.life.outing.pilot()
            g.advance { g.life.outing.dest==null }
            if(leg<2) { g.step(1f/30);g.workHere() }
        }
        assertEquals(7*48,g.coins)
    }

    @Test fun picnicIsPaidOncePerNeighborPerDayAndPetBondsPersist() {
        val g=BayGame(PierGame(),"coins=50")
        g.enter(Room.MARKET)
        repeat(2) { g.life.basket(Food.APPLE,1) }
        assertTrue(g.life.checkout())
        g.leaveRoom()
        g.tap(g.life.walker(Friend.BO))
        g.advance { g.play is Speech }
        assertEquals(Friend.BO,(g.play as Speech).walker)
        assertTrue(g.life.share(Friend.BO))
        assertEquals(62,g.coins)
        assertFalse(g.reload().life.share(Friend.BO))
        g.enter(Room.CABIN)
        g.life.adopt(Pet.PUP)
        g.life.eat(Food.APPLE,true)
        g.life.adopt(Pet.CAT)
        val h=g.reload()
        h.life.adopt(Pet.PUP)
        assertEquals(2,h.life.hearts)
        h.life.sleep()
        assertFalse(h.life.met(Friend.BO))
    }

    @Test fun homeMealsWorkAndEnergyDoesNotBlockMovement() {
        val g=BayGame(PierGame(),"level=3;coins=15")
        g.enter(Room.CABIN)
        g.life.harvest()
        g.life.harvest()
        assertEquals(1,g.life.count(Food.BERRY))
        repeat(320) { g.step(1f) }
        assertEquals(0,g.life.energy)
        g.enter(Room.MARKET)
        g.life.basket(Food.LOAF,1)
        g.life.checkout()
        g.enter(Room.CABIN)
        assertTrue(g.life.cook(Food.TART))
        g.life.eat(Food.TART)
        assertEquals(3,g.life.energy)
        g.enter(Room.DOCK)
        assertFalse(g.life.buyMeal(Food.MELT))
        assertEquals(11,g.coins)
        g.life.sleep()
        assertEquals(1,g.life.day)
    }

    @Test fun originalSaveRetainsCarUpgradesAndJob() {
        val g=BayGame(PierGame(),"coins=90;level=2;paint=3;driving=BUG;job=POST;leg=1;lanterns=7")
        assertEquals(Chapter.LETTER,g.life.chapter)
        g.enter(Room.MARKET)
        g.leaveRoom()
        assertEquals(7,g.lanterns)
        assertEquals(Place.POST,g.job)
        assertEquals(1,g.leg)
        assertEquals(90,g.coins)
        assertEquals(2,g.level)
        assertEquals(Ride.BUG,g.driving)
        assertEquals(3,g.paint)
    }
}
