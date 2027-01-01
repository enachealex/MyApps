package com.family.kidview.pier

import org.junit.Assert.*
import org.junit.Test

class TownTest {
    private fun BayGame.until(ready:()->Boolean) {
        repeat(5400) {
            step(1f/30)
            if(ready()) return
        }
        fail("At $player in ${life.room} on day ${life.day}. Last action: $message")
    }
    private fun BayGame.reload()=BayGame(PierGame(),snapshot())

    @Test fun neighborsKeepSeparateMemoriesAcrossSleepAndReload() {
        val old=BayGame(PierGame(),"life=0,4,42,4;coins=77;lanterns=3;badges=9")
        val maya=old.town[Place.HOME]
        old.town.talk(maya.person)
        old.town.talk(maya.person)
        assertEquals(1,maya.hearts)
        assertFalse(old.town.gift(maya))
        assertTrue(old.life.receive(maya.favorite))
        assertTrue(old.town.gift(maya))
        assertFalse(old.town.gift(maya))
        assertEquals(0,old.life.count(maya.favorite))
        old.goInside(Room.CABIN)
        old.until { old.life.room==Room.CABIN }
        old.life.sleep()
        val g=old.reload()
        val n=g.town[Place.HOME]
        assertEquals(77,g.coins)
        assertEquals(3,g.lanterns)
        assertEquals(9,g.badges)
        assertEquals(5,g.life.day)
        assertEquals(4,n.giftDay)
        assertEquals(2,n.hearts)
        assertEquals(Memory.GIFT,n.memory)
        assertEquals(0,g.town[Place.FARM].hearts)
        g.town.talk(n.person)
        assertTrue(g.town.hello.contains("yesterday"))
        repeat(3) { g.life.sleep(); g.town.talk(n.person) }
        assertEquals(5,n.hearts)
        assertTrue(g.town.snack(n))
        assertFalse(g.town.snack(n))
        assertEquals(1,g.life.count(Food.TART))
    }

    @Test fun everyResidentHasAnAccessibleItemAndADistinctRecipient() {
        for(place in Place.entries) {
            val p=place.point
            val g=BayGame(PierGame(),"player=${p.x},${p.y}")
            val t=g.town
            val n=t[place]
            assertNotEquals(place,n.story.recipient)
            t.talk(n.person)
            assertTrue(t.accept(n))
            assertFalse(t.accept(n))
            val spot=t.findSites.getValue(place)
            assertTrue(BayMap.open(spot))
            g.tap(spot)
            g.until { g.play!=null }; g.workHere(); assertEquals(QuestStep.DELIVER,n.step)
            assertFalse(t.deliver(n))
            val saved=g.reload()
            val a=saved.town
            val source=a[place]
            val receiver=a[source.story.recipient]
            assertEquals(QuestStep.DELIVER,source.step)
            a.talk(receiver.person)
            assertTrue(a.deliver(source))
            assertFalse(a.deliver(source))
            assertEquals(source.story.reply,receiver.recall())
            assertFalse(a.claim(source))
            a.talk(source.person)
            assertTrue(a.claim(source))
            assertFalse(a.claim(source))
            assertEquals(20,saved.coins)
            assertTrue(a.accept(source))
            assertEquals(QuestStep.WORK,source.step)
            a.work(place)
            assertTrue(a.claim(source))
            assertEquals(55,saved.coins)
            assertEquals(QuestStep.COMPLETE,saved.reload().town[place].step)
            assertFalse(a.accept(source))
            assertFalse(a.claim(source))
        }
    }

    @Test fun followMovingNeighborsAndResolveAQuestFromTheGameWorld() {
        var g=BayGame(PierGame(),"life=0,1,37,4")
        g.findNeighbor(g.town[Place.HOME].person)
        g.until { g.town.speaking?.place==Place.HOME }
        val n=g.town[Place.HOME]
        assertTrue(g.town.accept(n))
        g.town.guide(n)
        g.until { g.play!=null }; g.workHere(); assertEquals(QuestStep.DELIVER,n.step)
        g.town.guide(n)
        g.until { g.town.speaking?.place==Place.BLOOM }
        assertTrue(g.town.deliver(n))
        g=g.reload()
        val home=g.town[Place.HOME]
        g.town.guide(home)
        g.until { g.town.speaking==home }
        assertTrue(g.town.claim(home))
        g.field.guide(Gear.CAN)
        g.until { g.field.has(Gear.CAN) }
        g.tap(Gear.planter)
        g.until { g.field.interaction!=null }
        g.useTool()
        g.until { g.field.done(Gear.CAN,-1) }
        g.town.talk(home.person)
        assertTrue(g.town.accept(home))
        assertEquals(QuestStep.THANKS,home.step)
        assertTrue(g.town.claim(home))
        assertEquals(60,g.coins)
    }

    @Test fun spontaneousEventsUnlockOnceAndDoNotRerollOrEraseFavors() {
        val g=BayGame(PierGame(),"townSeed=16")
        val t=g.town
        t.talk(t[Place.HOME].person)
        t.accept(t[Place.HOME])
        assertEquals(1,t.fairs.size)
        g.until { t.fairs.size==2 }
        g.until { t.fairs.size==3 }
        assertEquals(3,t.fairs.map { it.place }.distinct().size)
        val first=t.fairs.map { it.kind to it.place }
        g.life.setEvening(false)
        assertEquals(first,g.reload().town.fairs.map { it.kind to it.place })
        g.goInside(Room.CABIN)
        g.until { g.life.room==Room.CABIN }
        g.life.sleep()
        assertEquals(1,t.fairs.size)
        assertNotEquals(first[0].first,t.fairs.first().kind)
        assertEquals(QuestStep.SEARCH,g.reload().town.tracked?.step)
    }

    @Test fun friendsTellEachOtherAndDucklingsSurviveReloadInEitherOrder() {
        val g=BayGame(PierGame())
        val first=g.town.fairs.first()
        g.town.attend(first)
        g.until { first.inReach(g) && !g.moving && g.route.isEmpty() }
        g.swipeFair(first,2)
        g.until { first.count==1 }
        val saved=g.reload()
        val event=saved.town.fairs.first()
        assertEquals(0,event.target)
        for(i in listOf(0,1)) {
            saved.swipeFair(event,i)
            saved.until { !saved.moving && saved.route.isEmpty() }
        }
        assertEquals(18,saved.coins)
        assertTrue(event.complete)
        val next=saved.reload()
        next.town.talk(next.town[Place.FARM].person)
        assertTrue(next.town.hello.contains("Maya"))
        assertTrue(next.town.hello.contains("duck parade"))
    }

    @Test fun everyBlockHasRoomForAParadeAndTheApproachIsClear() {
        for(place in Place.entries) {
            val f=StreetFair(Happening.DUCKS,place,0,1)
            assertTrue(place.name,BayMap.open(f.viewingSpot))
            assertFalse(place.name,BayMap.onRoad(f.viewingSpot))
            for(i in 0..2) {
                val p=f.point(i,0f)
                assertEquals(place,BayMap.district(p))
                assertFalse(place.name,BayMap.onRoad(p))
                assertTrue(place.name,BayMap.open(Spot(p.x,f.center.y+64)))
                assertTrue(place.name,p.distance(place.lantern)>80)
                for(target in Gear.byDistrict[place]?.points.orEmpty())
                    assertTrue(place.name,p.distance(target)>87)
            }
        }
    }

    @Test fun drivingToAnyEventParksClearAndWalksIntoInteractionRange() {
        for(place in Place.entries) {
            val g=BayGame(PierGame(),"fairDay=1;fairs=${place.name},0,0,DUCKS")
            val fair=g.town.fairs.first()
            g.drive(Ride.BUG)
            g.town.attend(fair)
            g.until { g.route.isEmpty() && !g.moving }
            assertTrue(place.name,fair.inReach(g))
            assertEquals(place,g.district)
            assertEquals(fair.viewingSpot,g.player)
            assertNull(g.driving)
            assertTrue(g.rides.getValue(Ride.BUG).distance(fair.center)>200)
            g.swipeFair(fair,0)
            g.until { fair.count==1 }
        }
    }

    @Test fun eventsRequireProximityAndRewardOnlyOnceEvenAfterReload() {
        val kinds=mutableSetOf<Happening>()
        for(day in 1..2) {
            for(slot in 0..2) {
                val g=BayGame(PierGame(),"life=0,$day,241,3;townSeed=4;evening=1")
                val f=g.town.fairs[slot]
                kinds+=f.kind
                f.play(g,f.target)
                assertEquals(0,f.count)
                g.town.attend(f)
                g.until { f.inReach(g) && !g.moving && g.route.isEmpty() }
                val before=g.coins
                for(turn in 0 until f.kind.goal) {
                    if(f.kind==Happening.SHELLS) {
                        g.until { !f.peek(g.time) }
                        g.tap(f.point((f.target+1)%3,g.time))
                        assertEquals(turn,f.count)
                    }
                    val i=if(f.reflex) turn%5 else f.target
                    g.swipeFair(f,i)
                    if(f.kind==Happening.DUCKS || f.kind==Happening.KITES) g.until { g.route.isEmpty() && !g.moving }
                    assertEquals(f.kind.name,turn+1,f.count)
                    if(f.reflex) repeat(12) { g.step(1f/30) }
                }
                assertTrue(f.complete)
                assertEquals(before+f.pay,g.coins)
                val saved=g.reload()
                val after=saved.town.fairs[slot]
                after.play(saved,0)
                assertTrue(after.complete)
                assertEquals(g.coins,saved.coins)
                assertEquals(Memory.PARTY,saved.town[after.place].memory)
                assertEquals(1,saved.town.stamps.countOneBits())
            }
        }
        assertEquals(6,kinds.size)
    }
}
