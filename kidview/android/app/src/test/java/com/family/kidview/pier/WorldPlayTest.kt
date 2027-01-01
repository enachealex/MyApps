package com.family.kidview.pier

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.*

internal fun BayGame.workHere() {
    val e=play ?: error("No prop at $player, ${wild.zone}, ${life.room}, $message")
    when(e) {
        is Errand -> {
            val start=e.source
            assertTrue(e.press(start))
            e.lift(start)
            assertFalse(e.done)
            assertTrue(e.press(e.source))
            when(e.stroke) {
                Stroke.MOVE,Stroke.LIFT -> e.lift(e.goal)
                Stroke.ROW -> repeat(3) { e.press(e.source);e.lift(e.goal) }
                Stroke.TURN -> repeat(35) { e.move(Spot(80*cos(it*0.2f),80*sin(it*0.2f))) }
                Stroke.RUB -> repeat(4) { e.move(e.goal) }
                Stroke.TRACE -> Errand.path.forEach(e::move)
                Stroke.FOCUS -> repeat(42) { e.move(e.goal);e.tick(1f/30) }
                Stroke.CHOOSE -> e.lift(Spot(116f,-34f))
            }
            assertTrue(e.hint,e.done)
        }
        is Register -> {
            while(e.next!=null) { assertTrue(e.press(e.source));e.lift(e.scanner) }
            assertTrue(e.press(e.coinSpot(e.stacks.lastIndex)))
            e.lift(e.tray)
            assertNotSame(e,play)
        }
        is CounterPlay -> {
            val i=if(e.station==Station.STOCK) life.requested.ordinal else 0
            e.press(e.source(i));e.lift(e.target)
        }
        else -> fail(e.hint)
    }
}

internal fun BayGame.swipeFair(f:StreetFair,i:Int) {
    val g=town.festivalTouch(f.point(i,time)) ?: error("Not at ${f.kind} #$i")
    val p=g.local(f.point(i,time))
    val to=when(f.kind) {
        Happening.DUCKS -> if(i!=1) Spot(0f,-21f) else Spot(p.x,p.y+93)
        Happening.KITES -> Spot(p.x,p.y+96)
        Happening.STARS,Happening.BUBBLES -> Spot(p.x,p.y-37)
        else -> Spot(p.x,p.y-95)
    }
    g.lift(to)
}

class WorldPlayTest {
    @Test fun badgesAndSignsStartWorkWithoutAnyPanel() {
        for(s in shiftSigns) {
            val b=BayGame(PierGame())
            b.wild.enter(s.job.region)
            b.tap(s.at)
            repeat(260) { b.step(0.03f) }
            assertEquals(s.job,b.wild.duty?.role)
            assertEquals(s.job.region,b.wild.zone)
        }
        for(p in Place.entries.filter { !it.east && it!=Place.HOME }) {
            val b=BayGame(PierGame(),"player=${p.point.x},${p.point.y}")
            b.tap(Spot(p.point.x,p.point.y+174))
            repeat(300) { b.step(0.03f) }
            assertEquals(p,if(p.arcade) (b.play as? LocalRound)?.round?.place else b.job)
        }
    }

    @Test fun walkingOutReleasesToolsAndKeepsWorkOnTheMap() {
        val b=BayGame(PierGame())
        for(role in Shift.entries) {
            val w=b.wild
            w.hire(role)
            repeat(300) { b.step(0.03f) }
            val job=w.duty!!
            val site=job.site
            assertTrue(site.here(site.world(job.hydrant)).distance(job.hydrant)<0.002f)
            assertEquals(role.region,w.zone)
            assertFalse(job.takes(Spot(-200f,-200f)))
            val before=w.pos
            val hunger=w.hunger
            b.tap(Spot(604f,1069f))
            repeat(300) { b.step(0.03f) }
            assertTrue(role.name,w.pos.distance(before)>150)
            assertNull(w.duty)
            assertTrue(w.hunger<hunger)
            w.follow()
            repeat(300) { b.step(0.03f) }
            assertSame(job,w.duty)
            w.resign()
        }
    }
    @Test fun noAutoPayForGuidanceOrAbandonedCooking() {
        val b=BayGame(PierGame(),"player=2280,1680")
        b.startJob(Place.POST)
        b.visit(b.target!!)
        repeat(400) { b.step(0.05f) }
        assertEquals(0,b.leg)
        assertTrue(b.play is Errand)
        b.stop()
        assertEquals(0,b.coins)
        b.life.outing.enter(Room.CAFE)
        b.life.receive(Food.LOAF);b.life.receive(Food.APPLE)
        b.begin(Stove(b.life,Food.TOAST))
        b.stop()
        assertEquals(1,b.life.count(Food.LOAF))
        assertEquals(1,b.life.count(Food.APPLE))
    }
    @Test fun allFourStreetActivitiesFinishOnSite() {
        for(place in Place.entries.filter { it.arcade }) {
            val b=BayGame(PierGame(),"player=${place.point.x},${place.point.y}")
            b.startRound(place)
            repeat(200) { if(b.play==null) b.step(0.04f) }
            val local=b.play as LocalRound
            val r=local.round
            local.press(Spot(0f,0f))
            repeat(1100) {
                if(b.play==null) return@repeat
                when(place) {
                    Place.STARS -> if(!r.showing) {
                        local.press(Spot(0f,-100f))
                        local.lift(Spot(140f*r.sequence[r.score]-210,26f))
                    }
                    Place.LAKE -> {
                        if(r.tension>0.76f) local.cancel() else {
                            local.press(Spot(0f,0f));local.move(Spot(560f*r.fishX-280,0f))
                        }
                    }
                    else -> local.move(Spot(if(r.cone) 240f else r.obstacle*182f-182,90f))
                }
                b.step(0.04f)
            }
            assertTrue(place.name,r.paid)
            assertEquals(place,b.district)
            assertNull(b.play)
        }
    }
}
