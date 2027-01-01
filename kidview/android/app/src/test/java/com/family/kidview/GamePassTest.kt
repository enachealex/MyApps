package com.family.kidview

import org.junit.Assert.assertEquals
import org.junit.Test

class GamePassTest {
    @Test fun noPlayBeyondGrantEvenWhenTheServerStopsResponding() {
        val pass = GamePass(remaining = 120, started = 1000, expires = 7000)
        assertEquals("", pass.block(6999))
        assertEquals(115, pass.left(6999))
        assertEquals("network", pass.block(7000))
        assertEquals(120, pass.left(999))
    }

    @Test fun allowanceAndParentRestrictionsExplainWhyPlayStopped() {
        val pass = GamePass(remaining = 2, started = 2000, expires = 4000)
        assertEquals("limit", pass.block(4000))
        assertEquals("paused", pass.copy(reason = "paused").block(5000))
        assertEquals("hours", pass.copy(reason = "hours").block(2000))
        assertEquals(-1, GamePass().left(123456789L))
    }
}
