package com.family.kidview.pier

import org.junit.Assert.*
import org.junit.Test

class BayGameTest {
    private fun BayGame.finishTrip() {
        repeat(1500) {
            step(1f/30)
            assertTrue(BayMap.open(player))
            if (route.isEmpty() && !moving) return
        }
        fail("Stopped at $player en route to ${route.lastOrNull()}")
    }

    private fun BayGame.go(place: Place) {
        travel(place)
        finishTrip()
        assertEquals(place, near)
    }

    @Test fun allDistrictsReachableOnFootAndInEveryCar() {
        val bay = BayGame(PierGame())
        for (mode in listOf(null) + Ride.entries) {
            if (mode != null) bay.drive(mode)
            for (dest in Place.entries) bay.go(dest)
            bay.go(Place.HOME)
        }
        bay.park()
        assertNull(bay.driving)
        bay.tap(bay.rides.getValue(Ride.RACER))
        bay.finishTrip()
        assertEquals(Ride.RACER,bay.driving)
    }

    @Test fun everyLanternIsReachableAndPaysOnlyOnceAcrossReloads() {
        var bay = BayGame(PierGame())
        for (place in Place.entries) {
            assertEquals(place, BayMap.district(place.lantern))
            assertTrue(BayMap.open(place.lantern))
            bay.tap(place.lantern)
            bay.finishTrip()
            if(bay.job==Place.POST) bay.workHere()
            bay = BayGame(PierGame(),bay.snapshot())
            assertTrue(bay.foundLantern(place))
            bay.step(1f/30)
            assertEquals(10*(place.ordinal+1),bay.coins)
        }
        assertEquals(0, bay.jobs)
    }

    @Test fun manualDrivingRespectsTheCabinAndWater() {
        val bay = BayGame(PierGame())
        bay.toggleRide()
        bay.steer(0f,-1f)
        repeat(120) { bay.step(1f/30) }
        assertTrue(bay.player.y >= 478)
        bay.steer(0f,1f)
        repeat(300) { bay.step(1f/30) }
        bay.stop()
        assertTrue(BayMap.open(bay.player))
        assertTrue(bay.player.y <= 3090)
        bay.go(Place.LAKE)
    }

    @Test fun deliveriesResumeAndCoinsCanOnlyBeSpentAtHome() {
        var bay = BayGame(PierGame())
        assertFalse(bay.upgrade())
        assertFalse(bay.startJob(Place.POST))
        bay.toggleRide()
        bay.go(Place.POST)
        assertTrue(bay.startJob(Place.POST))
        repeat(3) {
            bay.visit(bay.target!!)
            bay.finishTrip()
            if(bay.job==Place.POST) bay.workHere()
            bay = BayGame(PierGame(),bay.snapshot())
            assertEquals(Ride.BUG, bay.driving)
            if (it<2) {
                assertEquals(it+1,bay.leg)
                assertEquals(0,bay.coins)
            }
        }
        assertEquals(60,bay.coins)
        assertNull(bay.job)
        assertFalse(bay.upgrade())
        bay.go(Place.HOME)
        assertTrue(bay.upgrade())
        assertFalse(bay.upgrade())
        bay.repaint(3)
        val loaded = BayGame(PierGame(), bay.snapshot())
        assertEquals(1, loaded.level)
        assertEquals(30, loaded.coins)
        assertEquals(3, loaded.paint)
    }

    @Test fun allRoutesCanBeCompletedAndCancelled() {
        val bay = BayGame(PierGame())
        for (task in listOf(Place.POST,Place.FERRY,Place.GARAGE,Place.WOODS)) {
            bay.go(task)
            val before = bay.coins
            assertTrue(bay.startJob(task))
            assertFalse(bay.startJob(task))
            bay.cancelJob()
            assertEquals(before,bay.coins)
            assertTrue(bay.startJob(task))
            repeat(bay.required) {
                bay.visit(bay.target!!)
                bay.finishTrip()
                if(task==Place.GARAGE) {
                    bay.steer(1f,0f)
                    bay.step(1f/30)
                    bay.stop()
                } else bay.workHere()
            }
            assertNull(bay.job)
            assertEquals(before+task.pay,bay.coins)
        }
        assertTrue(bay.bestLap>0)
        bay.go(Place.HOME)
        repeat(3) { assertTrue(bay.upgrade()) }
        assertNull(bay.nextUpgrade)
    }

    @Test fun eachMiniGameIsPlayableAndPaysOnce() {
        val bay = BayGame(PierGame())
        for (place in Place.entries.filter { it.arcade }) {
            bay.go(place)
            val round = BayRound(place,4)
            val before = bay.coins
            assertFalse(bay.claimRound(round))
            for (i in 0..1800) {
                round.step(1f/60)
                if (round.won) break
                when (place) {
                    Place.LAKE -> if(round.tension<0.78f) round.drag(round.fishX) else round.letGo()
                    Place.STARS -> if (!round.showing) round.tap((round.sequence[round.score]+0.5f)/4)
                    else -> round.drag(((round.obstacle + (if(round.cone) 1 else 0))%3+0.5f)/3)
                }
            }
            assertTrue(place.title,round.won)
            assertTrue(bay.claimRound(round))
            assertFalse(bay.claimRound(round))
            assertEquals(before+place.pay,bay.coins)
        }
        assertEquals(1, bay.fish.countOneBits())
    }

    @Test fun originalPierProgressSurvivesAndMoviePaysOnce() {
        val old = PierGame("2,3,2,17,720,540,4")
        val bay = BayGame(old)
        bay.go(Place.FERRY)
        bay.ferry(true)
        repeat(50) { bay.step(1f/60) }
        assertFalse(old.complete)
        bay.workHere()
        assertTrue(old.complete)
        assertEquals(55,bay.coins)
        val loaded = BayGame(PierGame(old.snapshot()), bay.snapshot())
        assertTrue(loaded.atPier)
        assertTrue(loaded.pier.hasBuddy)
        assertEquals(17, loaded.pier.collected)
        loaded.step(0.02f)
        assertEquals(55, loaded.coins)
        loaded.ferry(false)
        assertEquals(Place.FERRY,loaded.near)
    }
}
