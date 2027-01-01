package com.family.kidview.pier

import org.junit.Assert.*
import org.junit.Test

class PierGameTest {
    private fun PierGame.walk(p: Spot) {
        goTo(p)
        repeat(400) {
            step(1f / 60)
            if (goal == null) return
        }
        fail("Didn't reach $p")
    }

    @Test fun canFinishInAnyOrderAndResumeMidTrip() {
        for (first in Prop.entries) for (second in Prop.entries.filterNot { it == first }) {
            var game = PierGame()
            val last = Prop.entries.first { it != first && it != second }
            for ((i, prop) in listOf(first, second, last).withIndex()) {
                // A gull can interrupt a long approach. The second try gets a grace period.
                repeat(2) { if (game.worn == null) game.walk(game.location(prop)) }
                assertEquals(prop, game.worn)
                game = PierGame(game.snapshot())
                assertEquals(prop, game.worn)
                repeat(2) { if (!game.has(prop)) { game.walk(PierGame.stage);game.step(0.02f);game.deliver() } }
                assertTrue(game.has(prop))
                assertEquals(i+1, game.delivered.countOneBits())
                assertNull(game.worn)
            }
            assertTrue(game.complete)
            val saved = PierGame(game.snapshot())
            assertTrue(saved.complete)
            saved.nextNight()
            assertFalse(saved.complete)
            assertEquals(2, saved.night)
            assertNotEquals(game.location(first), saved.location(first))
        }
    }

    @Test fun standingStillHidesAndAnAlertCanBeEscaped() {
        val bird = Gull(Spot(500f,500f),0f)
        val p = Spot(500f,500f)
        repeat(10) { assertFalse(bird.patrol(0f,0.05f,p,true)) }
        assertTrue(bird.alert > 0f)
        assertFalse(bird.patrol(0f,0.05f,p,false))
        assertEquals(0f,bird.alert)
        assertTrue(bird.fooled > 0f)
        repeat(100) { assertFalse(bird.patrol(0f,0.05f,p,false)) }
        assertTrue((1..60).any { bird.patrol(0f,0.05f,p,true) })
    }

    @Test fun pearlsArePersistentAndOnlyAwardedOnce() {
        val game = PierGame()
        val pearl = PierGame.pearls.first()
        game.walk(pearl)
        assertEquals(1, game.pearlCount)
        val restored = PierGame(game.snapshot())
        restored.walk(pearl)
        assertTrue(restored.found(0))
        assertEquals(1,restored.pearlCount)
        restored.nextNight()
        assertEquals(1, restored.night)
        assertEquals(1,restored.pearlCount)
    }

    @Test fun cannotLeaveTheIslandOrResumeWithDeliveredCargo() {
        val game = PierGame("1,1,0,0,720,610,0")
        assertNull(game.worn)
        game.goTo(Spot(-500f,2000f))
        val edge = game.goal!!
        assertTrue(edge.x >= 116 && edge.y <= 868)
        assertTrue(edge.distance(Spot(268f,716f)) < 153f)
        game.stop()
        assertNull(game.goal)
    }

    @Test fun threeTimedBouncesWinAPersistentBuddy() {
        val game = PierGame()
        repeat(3) {
            game.tap(game.ballCenter)
            game.tap(game.ballCenter) // tapping again on the upswing is ignored
            repeat(45) {
                game.step(1f/60)
                assertTrue(game.height <= 132f)
            }
        }
        assertEquals(3,game.bounces)
        assertTrue(game.hasBuddy)
        repeat(45) { game.step(1f/60) }
        assertEquals(0,game.bounces)
        val restored = PierGame(game.snapshot())
        assertEquals(3, restored.record)
        assertTrue(restored.hasBuddy)
    }

    @Test fun canNavigateWithTheCinemaPosterOrSteerAndStop() {
        val game = PierGame()
        game.tap(Spot(720f,390f))
        assertEquals(game.location(Prop.REEL),game.goal)
        game.steer(-10f,0f)
        assertTrue(game.goal!!.x < game.player.x)
        game.steer(0f,0f)
        assertNull(game.goal)
    }
}
