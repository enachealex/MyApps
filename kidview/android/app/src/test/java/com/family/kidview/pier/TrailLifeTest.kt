package com.family.kidview.pier

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.*

internal fun BayGame.useTool() {
    val use=checkNotNull(field.interaction)
    val p=use.center
    use.press(p)
    repeat(82) {
        val t=it*0.28f
        val q=when(use.gear) {
            Gear.WRENCH -> Spot(p.x+70*cos(t),p.y+70*sin(t))
            Gear.CAMERA -> p
            Gear.CAN -> Spot(p.x-85*cos(t),p.y)
            Gear.NET -> Spot(use.subject.x+96*cos(t),use.subject.y)
            Gear.TORCH -> Spot(p.x,p.y-101)
            Gear.SPADE -> Spot(p.x,p.y+89*cos(t))
        }
        use.move(q); step(1f/30)
        if(field.interaction==null) return
    }
    fail(use.hint)
}

class TrailLifeTest {
    @Test fun recipesRequireAssemblyMixingFlippingAndPlating() {
        for(meal in Food.meals) {
            val g=Griddle(meal)
            g.press(g.bread); g.cancel(); g.release(g.pan)
            assertEquals(0,g.step)
            for(p in listOf(g.bread,g.topping)) { g.press(p); g.release(g.pan) }
            g.press(Spot(391f,149f))
            repeat(20) { g.move(Spot(g.pan.x+75*cos(it*0.36f),g.pan.y+75*sin(it*0.36f))) }
            assertEquals(3,g.step)
            g.press(g.pan); g.release(Spot(g.pan.x,26f))
            assertFalse(g.ready)
            g.tick(1f)
            g.press(g.pan); g.release(g.plate)
            assertTrue(g.ready)
        }
    }
    @Test fun fishingRequiresLineManagementAndTappingDoesNotReel() {
        val r=BayRound(Place.LAKE,4)
        repeat(100) { r.tap(r.fishX); r.step(0.035f) }
        assertEquals(0,r.score)
        repeat(102) { r.drag(r.fishX); r.step(0.03f) }
        assertTrue(r.score<3)
        assertTrue(r.tension>0)
        r.letGo()
        repeat(60) { r.step(0.03f) }
        assertEquals(0f,r.tension,0f)
    }
    @Test fun pathsWalkAroundCabinWallsAndTents() {
        val b=BayGame(PierGame())
        b.wild.enter(Zone.PINES)
        b.wild.coat=Coat.HIKER
        b.wild.pos=Spot(310f,350f)
        val dest=Spot(979f,341f)
        b.tap(dest)
        repeat(180) {
            b.step(0.03f)
            assertFalse(Zone.PINES.walls.any { it.contains(b.wild.pos) })
        }
        assertEquals(dest,b.wild.pos)
        val cross=Spot(1563f,623f)
        b.tap(cross)
        repeat(180) {
            b.step(0.03f)
            assertFalse(Zone.PINES.walls.any { it.contains(b.wild.pos) })
        }
        assertEquals(cross,b.wild.pos)
    }
    @Test fun footbridgeStaysDryAndCreekMakesRipples() {
        val b=BayGame(PierGame())
        b.wild.enter(Zone.PINES)
        b.wild.pos=Spot(722f,stream(722f)); b.step(0.03f)
        assertFalse(b.wild.trails.wet)
        b.wild.pos=Spot(630f,stream(630f)); b.step(0.03f)
        assertTrue(b.wild.trails.wet)
        assertTrue(b.wild.trails.ripple>0f)
    }
}
