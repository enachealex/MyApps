package com.family.kidview.pier

import org.junit.Assert.*
import org.junit.Test

class WildsTest {
    private fun PaperMap.pull(from:Spot,to:Spot=from) {
        assertTrue(press(from))
        move(to)
        lift(to)
    }

    @Test fun mapOpensAll64SitesAndEveryStampRequiresItsGesture() {
        val b=BayGame(PierGame())
        val w=b.wild
        w.enter(Zone.PINES)
        assertEquals(64,Wilds.sites.size)
        assertEquals(64,Wilds.sites.map { it.title }.distinct().size)
        assertEquals(Survey.entries.toSet(),Wilds.sites.map { it.task }.toSet())
        for(s in Wilds.sites) {
            assertSame(s,Wilds.at(s.post))
            assertSame(s,Wilds.at(s.stand))
            assertSame(s,Wilds.at(s.pool))
            assertFalse(w.wilds.done(s))
            b.unpack(PocketItem.MAP)
            val map=b.play as PaperMap
            map.pull(map.tab(Sheet.WILDS))
            assertNull(map.region)
            map.pull(map.regionPos(s.land))
            assertEquals(s.land,map.region)
            map.pull(Spot(-268f,-191f),map.sitePos(s))
            assertEquals(Zone.WILDS,w.zone)
            repeat(525) { if(b.play==null) b.step(1/30f) }
            val prop=b.play as? Errand ?: error("Missing ${s.title} from ${w.pos} to ${w.target}")
            assertEquals(s.task.gesture,prop.stroke)
            assertEquals(s.task.tool,prop.item)
            assertTrue(w.wilds.known(s))
            assertFalse(w.wilds.done(s))
            b.workHere()
            assertTrue(w.wilds.done(s))
            val coins=b.coins
            w.tap(s.post)
            repeat(4) { b.step(1/30f) }
            assertEquals(coins,b.coins)
            assertNull(b.play)
        }
        val restored=BayGame(PierGame(),b.snapshot()).wild
        assertEquals(64,restored.wilds.count)
        assertEquals(64,restored.wilds.visited)
        assertEquals(Zone.WILDS,restored.zone)
        assertTrue(w.pos.distance(restored.pos)<2)
        assertSame(Wilds.sites.last(),restored.wilds.current)
        RangeLand.entries.forEach { assertEquals(8,restored.wilds.total(it)) }
    }

    @Test fun crossTheGateDriveAndReturnOnFootWithoutAMap() {
        val b=BayGame(PierGame())
        val w=b.wild
        w.enter(Zone.MEADOW)
        w.license=true
        w.vehicle=Vehicle.BIKE
        w.tap(Thing.WILDS_GATE.pos)
        repeat(120) { b.step(1/30f) }
        assertEquals(Zone.WILDS,w.zone)
        assertSame(Vehicle.BIKE,w.vehicle)
        val first=w.wilds.current
        repeat(173) { w.steer(110f,0f);b.step(1/30f) }
        assertNotSame(first,w.wilds.current)
        assertTrue(w.wilds.visited>=2)
        assertTrue(w.fuel in 0.1f..99f)
        val riding=BayGame(PierGame(),b.snapshot()).wild
        assertSame(Vehicle.BIKE,riding.vehicle)
        assertTrue(w.pos.distance(riding.pos)<2)
        w.vehicle=null
        w.tap(Thing.WILDS_EXIT.pos)
        repeat(690) { b.step(1/30f) }
        assertSame(Zone.MEADOW,w.zone)
        assertTrue(w.pos.distance(Thing.WILDS_GATE.pos)<260)
    }

    @Test fun steeringCancelsTheTrailAndAnUnfinishedStopPaysNothing() {
        val b=BayGame(PierGame())
        val w=b.wild
        w.enter(Zone.WILDS)
        b.step(1/30f)
        val s=w.wilds.current
        assertSame(s,w.wilds.goal)
        w.follow()
        assertSame(s,w.wilds.pending)
        w.steer(100f,22f)
        assertNull(w.wilds.pending)
        w.tap(s.post)
        repeat(320) { b.step(1/30f) }
        assertTrue(b.play is Errand)
        b.putAway()
        assertFalse(w.wilds.done(s))
        assertEquals(0,b.coins)
        val old=BayGame(PierGame(),"wild=1,9999,9999").wild
        assertEquals(Zone.PINES,old.zone)
        assertTrue(old.pos.x<=1740 && old.pos.y<=1140)
        assertEquals(0,old.wilds.visited)
    }

    @Test fun passportReturnsToTheRegionAndTravelCanResumeFromThere() {
        val b=BayGame(PierGame(),"bookmark=7")
        b.unpack(PocketItem.BOOK)
        val journal=b.play as FieldJournal
        val last=Spot(155f,110f)
        journal.press(last);journal.lift(last)
        val map=b.play as PaperMap
        assertEquals(Sheet.WILDS,map.sheet)
        assertSame(RangeLand.NIGHT,map.region)
        map.pull(map.sitePos(Wilds.sites.last()))
        repeat(130) { b.step(1/30f) }
        b.workHere()
        val resumed=BayGame(PierGame(),b.snapshot())
        assertTrue(resumed.wild.wilds.done(Wilds.sites.last()))
        assertEquals(1,resumed.wild.wilds.count)
        assertEquals(7,resumed.bookmark)
    }
}
