package com.family.kidview.pier

import org.junit.Assert.*
import org.junit.Test

class StreetsTest {
    private fun BayGame.runUntil(ready:()->Boolean) {
        repeat(1800) {
            step(1f/30)
            if(ready()) return
        }
        fail("At $player in ${life.room}, route ends at ${route.lastOrNull()}")
    }
    private fun BayGame.arrive() = runUntil { route.isEmpty() && !moving }
    private fun BayGame.reload()=BayGame(PierGame(),snapshot())

    @Test fun originalCoordinatesAndBitsAreStable() {
        val game=BayGame(PierGame(),"badges=511;lanterns=511;player=3800,2760;level=3;coins=77")
        assertEquals(Place.GARAGE,game.district)
        assertEquals(9,game.badges.countOneBits())
        assertEquals(9,game.lanterns.countOneBits())
        assertEquals(3,game.level)
        assertEquals(77,game.coins)
        for(p in Place.entries) assertEquals(p,BayMap.district(p.point))
        assertTrue(game.field.loose.containsKey(Gear.CAN))
        assertNull(game.field.equipment)
    }

    @Test fun everyDoorIsReachableOnFootAndLeadsToItsOwnRoom() {
        val game=BayGame(PierGame())
        for(r in Room.entries.filter { it!=Room.SEA }) {
            assertTrue(r.title,BayMap.open(r.step))
            game.goInside(r)
            game.runUntil { game.life.room==r }
            assertEquals(r.district,game.district)
            assertEquals(r,game.reload().life.room)
            if(!r.outdoor) {
                game.tap(Spot(600f,722f))
                game.runUntil { game.life.room==null }
            } else game.leaveRoom()
            assertEquals(r.step,game.player)
        }
    }

    @Test fun manuallyWalkingIntoACabinAndBackOutDoesNotBounce() {
        val game=BayGame(PierGame())
        game.steer(0f,-1f)
        game.runUntil { game.life.room==Room.CABIN }
        game.steer(0f,1f)
        game.runUntil { game.life.room==null }
        game.steer(0f,1f)
        repeat(20) { game.step(1f/30) }
        assertNull(game.life.room)
        assertTrue(game.player.y>Place.HOME.point.y)
    }

    @Test fun takeDropReloadAndUseTheSameCan() {
        var game=BayGame(PierGame())
        game.tap(Gear.canStart)
        game.arrive()
        assertEquals(Gear.CAN,game.field.equipment)
        assertTrue(game.field.drop())
        game=game.reload()
        val where=game.field.loose.getValue(Gear.CAN)
        assertFalse(game.field.has(Gear.CAN))
        assertFalse(game.field.use(Gear.CAN,-1))
        game.tap(where)
        game.arrive()
        assertTrue(game.field.has(Gear.CAN))
        game.tap(Gear.planter)
        game.arrive()
        assertFalse(game.field.done(Gear.CAN,-1))
        game.useTool()
        assertEquals(5,game.coins)
        assertTrue(game.field.done(Gear.CAN,-1))
        assertFalse(game.reload().field.use(Gear.CAN,-1))
    }

    @Test fun allSixOutdoorJobsPayOnlyOnCompletionAndRefreshAtDawn() {
        for(g in Gear.entries) {
            val game=BayGame(PierGame(),"player=${g.place.point.x},${g.place.point.y}")
            assertFalse(game.field.take(g) && g!=Gear.CAN)
            game.goInside(Room.main(g.place))
            game.runUntil { game.life.room!=null }
            game.tap(Spot(215f,212f))
            game.runUntil { game.field.has(g) }
            assertEquals(g,game.field.equipment)
            game.leaveRoom()
            for(i in 0..2) {
                if(g.guarded) game.field.toss(game.player)
                game.field.guide(g)
                game.arrive()
                game.useTool()
                assertEquals(g.title,i+1,game.field.count(g))
                assertEquals(if(i<2) 0 else g.place.pay,game.coins)
            }
            val saved=game.reload()
            assertEquals(3,saved.field.count(g))
            assertFalse(saved.field.use(g,2))
            assertEquals(1,saved.jobs)
            assertEquals(g.place.badge,saved.badges)
            val day=saved.life.day
            repeat(365) { saved.life.step(1f) }
            assertTrue(saved.life.day>day)
            assertTrue(saved.field.has(g))
            assertEquals(0,saved.field.count(g))
        }
    }

    @Test fun arrivingByCarLeavesTheWorkshopDoorAndRoadClear() {
        val g=BayGame(PierGame(),"BUG=946.0,562.0")
        assertEquals(Ride.BUG.start,g.rides[Ride.BUG])
        g.drive(Ride.BUG)
        g.goInside(Room.FIELD)
        g.runUntil { g.life.room==Room.FIELD }
        g.leaveRoom()
        assertNull(g.driving)
        assertEquals(Room.FIELD.step,g.player)
        assertTrue(g.rides.getValue(Ride.BUG).distance(g.player)>140)
        assertFalse(BayMap.onRoad(g.rides.getValue(Ride.BUG)))
        assertEquals(Ride.BUG,g.carNearby)
    }

    @Test fun spottedPlayersKeepTheirFindsAndCanRecoverToolsAfterFinishing() {
        val g=BayGame(PierGame(),"player=6279,1561;tools=8;hand=NET;sites=512;coins=12")
        val zone=g.field.area!!
        // Walk within hearing range of the first bird.
        g.runUntil {
            val bird=zone.birds.first().pos
            g.steer(bird.x-g.player.x+2,bird.y-g.player.y)
            zone.bushes.any { it==g.player }
        }
        g.stop()
        g.step(1f/30)
        assertTrue(g.field.hidden)
        assertEquals(1,g.field.count(Gear.NET))
        assertEquals(12,g.coins)
        val finished=BayGame(PierGame(),"player=6750,1770;tools=8;hand=NET;sites=3584")
        assertEquals(3,finished.field.count(Gear.NET))
        assertTrue(finished.field.drop())
        finished.field.guide(Gear.NET)
        finished.arrive()
        assertTrue(finished.field.has(Gear.NET))
        assertEquals(0,finished.coins)
    }

    @Test fun pedestriansCommuteWorkEatAndGoHomeOnTheSaveClock() {
        val town=StreetLife()
        for(c in town.residents) {
            c.schedule(12f)
            assertTrue(c.walking)
            val start=c.pos
            c.schedule(16f)
            assertNotEquals(start,c.pos)
            c.schedule(60f)
            assertTrue(c.working)
            c.schedule(110f)
            assertTrue(c.outside)
            assertFalse(c.working)
            c.schedule(145f)
            assertTrue(c.working)
            c.schedule(262f)
            assertTrue(c.walking)
            c.schedule(336f)
            assertFalse(c.outside)
        }
    }

    @Test fun trafficStopsForCrossingsAndThePlayerAndStartsAgain() {
        val car=Traffic(true,0,0,14)
        val next=Traffic(true,0,1,14)
        val begin=car.pos
        val child=Spot(begin.x+248,begin.y)
        repeat(120) { car.step(1f/30,0f,next,child,emptyList()) }
        assertTrue(car.braking)
        assertTrue(car.pos.x in begin.x+1..child.x-100)
        repeat(160) { car.step(1f/30,8f,next,null,emptyList()) }
        assertTrue(car.pos.x in 890f..965f)
        assertTrue(car.braking)
        repeat(51) { car.step(1f/30,1f,next,null,emptyList()) }
        assertTrue(car.pos.x>1104)
        for(i in 0 until 140) assertFalse(Traffic.green(i*0.1f,0,0,true) &&
            Traffic.green(i*0.1f,0,0,false))
    }

    @Test fun stealthUsesDirectionBushesAndDecoys() {
        val bird=WatchBird(Spot(100f,100f),0f)
        assertTrue(bird.sees(Spot(280f,100f),240f))
        assertFalse(bird.sees(Spot(10f,100f),240f))
        assertFalse(bird.sees(Spot(280f,100f),140f))
        bird.step(0f,0.1f,Spot(350f,120f))
        assertFalse(bird.sees(Spot(280f,100f),240f))
        val g=BayGame(PierGame(),"player=6840,1680;tools=8;hand=NET")
        val zone=g.field.area!!
        g.field.toggleQuiet()
        g.visit(zone.bushes[1])
        g.arrive()
        assertTrue(g.field.hidden)
        g.field.aim()
        g.tap(zone.bushes[0])
        g.step(0.1f)
        assertTrue(zone.birds.all { it.distracted })
        assertEquals(0f,g.field.alert)
        repeat(170) { g.step(1f/30) }
        assertNull(g.field.decoy)
        assertFalse(zone.birds.any { it.distracted })
    }
}
