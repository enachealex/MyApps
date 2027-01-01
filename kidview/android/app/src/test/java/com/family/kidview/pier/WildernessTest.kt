package com.family.kidview.pier

import org.junit.Assert.*
import org.junit.Test

class WildernessTest {
    private fun BayGame.reopen()=BayGame(PierGame(),snapshot())
    private fun BayGame.arrive() {
        repeat(540) {
            step(1f/30)
            if(wild.target==null) return
        }
        fail("Did not reach ${wild.target} from ${wild.pos}")
    }
    private fun BayGame.touch(o:Thing) {
        assertEquals(o.z,wild.zone)
        tap(o.pos)
        arrive()
        if(play!=null) workHere()
    }

    @Test fun originalSaveCanCrossBetweenGamesWithoutLosingProgress() {
        val b=BayGame(PierGame(),"coins=94;level=2")
        assertNull(b.wild.zone)
        b.wild.enter(Zone.PINES)
        b.touch(Thing.CABIN)
        assertNull(b.wild.zone)
        assertEquals(Room.CABIN,b.life.room)
        b.wild.enter(Zone.MEADOW)
        assertNull(b.life.room)
        b.travel(Place.LAKE)
        assertNull(b.wild.zone)
        assertEquals(94,b.reopen().coins)
        assertEquals(2,b.level)
    }

    @Test fun followAllTwelveCluesIncludingGateAndBallotAcrossSaves() {
        var b=BayGame(PierGame())
        b.wild.enter(Zone.PINES)
        b.wild.coat=Coat.HIKER
        repeat(65) {
            if(b.wild.story==12) return@repeat
            val mark=b.wild.mark!!
            b.touch(mark)
            b=b.reopen()
        }
        assertEquals(12,b.wild.story)
        assertTrue(b.wild.gate)
        assertEquals(2,b.wild.choice)
        assertEquals(180,b.coins)
        assertTrue("Bell keeper" in b.wild.medals)
    }

    @Test fun allCareersRequireRealStepsAndRetainCheckpoints() {
        var b=BayGame(PierGame())
        for(job in Shift.entries) {
            b.wild.hire(job)
            assertEquals(job.coat,b.wild.coat)
            repeat(3) {
                b.wild.follow()
                b.arrive()
                val d=checkNotNull(b.wild.duty) { "$job step $it, at ${b.wild.zone} ${b.wild.pos}, job ${b.wild.jobPos}" }
                assertEquals(it,d.step)
                repeat(8) { b.tap(b.wild.jobPos!!); b.step(1f/30) }
                assertEquals(it,d.step)
                d.performTask()
                b.step(1f/30)
                assertEquals("$job step $it",it+1,d.step)
                b=b.reopen()
            }
            assertNull(b.wild.shift)
            assertEquals(job.ordinal+1,b.jobs)
        }
        assertEquals(8,b.jobs)
        assertTrue("Town hero" in b.wild.medals)
    }

    @Test fun fieldCropCanGrowOvernightAndOnlySellOnce() {
        val b=BayGame(PierGame())
        b.wild.enter(Zone.MEADOW)
        listOf(Thing.SEED,Thing.FIELD,Thing.WELL,Thing.FIELD).forEach { b.touch(it) }
        assertEquals(0,b.coins)
        b.life.restOutside()
        b.touch(Thing.FIELD)
        assertEquals(1,b.life.count(Food.BERRY))
        b.wild.enter(Zone.TOWN)
        b.tap(Thing.MARKET.pos)
        b.arrive()
        assertTrue(b.play is Register)
        assertEquals(27,b.coins)
        b.workHere()
        assertEquals(3,b.coins)
        b.touch(Thing.MARKET)
        b.touch(Thing.MARKET)
        assertEquals(23,b.coins)
        assertEquals(0,b.life.count(Food.BERRY))
    }

    @Test fun courseControlsRewardLicenseAndHandleVehicleFuel() {
        val b=BayGame(PierGame())
        b.wild.enter(Zone.TOWN)
        b.touch(Thing.LICENSE)
        b.playCourse()
        assertTrue(b.wild.license)
        assertNull(b.wild.course)
        b.touch(Thing.DEPOT)
        assertEquals(Vehicle.BIKE,b.wild.vehicle)
        b.tap(Spot(814f,510f)); b.arrive()
        assertTrue(b.wild.fuel<100)
        b.touch(Thing.GAS)
        b.touch(Thing.GAS)
        assertEquals(100f,b.wild.fuel,0.01f)
        b.touch(Thing.FARM_ROAD)
        assertEquals(Zone.MEADOW,b.wild.zone)
        assertEquals(Vehicle.BIKE,b.reopen().wild.vehicle)
        b.touch(Thing.MILL_ROAD)
        assertEquals(Zone.TOWN,b.wild.zone)
        assertEquals(Vehicle.BIKE,b.wild.vehicle)
    }

    private fun BayGame.playCourse() {
        val race=wild.course!!
        repeat(20) { tap(race.target); step(0.05f) }
        assertEquals(0,race.count)
        repeat(1200) {
            if(wild.course==null) return
            val p=race.target
            if(!race.aiming) wild.steer(p.x-wild.pos.x,p.y-wild.pos.y)
            else if(!race.busy) {
                race.control((p.x-race.origin.x)/2.6f,(p.y-race.origin.y)/2.6f)
                race.release()
            }
            step(1f/30)
        }
        fail("Stuck in ${race.sport} at ${race.count} • ${race.ball}")
    }

    @Test fun everySportRequiresSteeringOrAnAimedShot() {
        for(o in listOf(Thing.COURSE,Thing.BIKE,Thing.SNOW,Thing.SKATES,Thing.BOARD,Thing.SKIS)) {
            val b=BayGame(PierGame())
            b.wild.enter(o.z)
            b.touch(o)
            assertNotNull(o.name,b.wild.course)
            b.playCourse()
            assertNull(o.name,b.wild.course)
            assertEquals(24,b.coins)
        }
    }

    @Test fun idleVisitorIsSafeAndCoverBreaksPursuit() {
        val b=BayGame(PierGame())
        b.wild.enter(Zone.PINES)
        val start=b.wild.pos
        repeat(600) { b.step(1f/30) }
        assertEquals(start,b.wild.pos)
        assertEquals(0f,b.wild.alarm,0f)
        b.wild.pos=Thing.BUSH.pos
        b.wild.chase=true
        b.wild.alarm=1f
        repeat(25) { b.step(1f/30) }
        assertTrue(b.wild.hidden)
        assertFalse(b.wild.chase)
        assertEquals(Thing.BUSH.pos,b.wild.pos)
    }

    @Test fun foodAndShelterGiveRealRecovery() {
        val b=BayGame(PierGame())
        b.wild.enter(Zone.PINES)
        b.wild.hunger=0f
        b.touch(Thing.BASKET)
        assertEquals(Food.APPLE,b.wild.carried)
        b.life.eat(Food.APPLE)
        assertEquals(Motion.BITE,b.wild.motion)
        assertTrue(b.wild.hunger>30)
        b.wild.enter(Zone.REEF)
        b.wild.pos=Spot(912f,685f)
        repeat(144) { b.step(1f/30) }
        assertEquals(2,b.wild.health)
        b.wild.enter(Zone.ALPINE)
        b.touch(Thing.LODGE)
        assertEquals(3,b.wild.health)
        assertEquals(2,b.life.day)
    }
}
