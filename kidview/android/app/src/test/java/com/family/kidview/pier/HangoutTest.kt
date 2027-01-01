package com.family.kidview.pier

import org.junit.Assert.*
import org.junit.Test

class HangoutTest {
    private fun BayGame.reload()=BayGame(PierGame(),snapshot())
    private fun BayGame.befriend(p:Place=Place.HOME):Neighbor {
        val n=town[p]
        town.talk(n.person)
        val story=town.chats[n]
        town.chats.reply(story,Answer.BUILD)
        town.chats.reply(story,Answer.PAIR)
        return n
    }
    private fun BayGame.arrive() {
        repeat(2600) {
            step(1f/30)
            if(route.isEmpty() && life.outing.dest==null && !moving) return
        }
        fail("Stuck at $player, remaining $route")
    }

    @Test fun lettersWaitForFriendshipAndCanBeDeclinedUntilAnotherDay() {
        val g=BayGame(PierGame())
        val n=g.town[Place.HOME]
        assertFalse(g.friends.start(n,Hangout.RIDE))
        repeat(200){ g.step(1f/30) }
        assertNull(g.friends.invite)
        g.befriend()
        repeat(150){ g.step(1f/30) }
        assertEquals(n,g.friends.invite?.from)
        val saved=g.reload()
        val req=saved.friends.invite!!
        assertTrue(saved.friends.skip())
        assertFalse(saved.friends.accept(req))
        saved.goInside(Room.CABIN)
        saved.arrive()
        assertNull(saved.friends.invite)
        saved.life.sleep()
        repeat(150){ saved.step(1f/30) }
        val next=saved.friends.invite!!
        assertNotEquals(req.plan,next.plan)
        assertTrue(saved.friends.accept(next))
        assertFalse(saved.friends.accept(next))
        assertNull(saved.friends.invite)
    }

    @Test fun cabinPairsSaveMidGameAndOnlyPayOnce() {
        var g=BayGame(PierGame())
        val maya=g.befriend()
        g.town.accept(maya)
        assertTrue(g.friends.start(maya,Hangout.HOME))
        assertFalse(g.friends.match(3))
        g.friends.guide()
        g.arrive()
        assertTrue(g.friends.canPlay)
        val cards=g.friends.cards
        assertFalse(g.friends.match(0))
        assertFalse(g.friends.match((3..5).first{cards[it]!=cards[0]}))
        for(i in 0..2) {
            assertEquals(cards,g.friends.cards)
            assertEquals(i,g.friends.lead)
            val twin=(3..5).first{cards[it]==cards[i]}
            assertTrue(g.friends.match(twin))
            assertFalse(g.friends.match(twin))
            g=g.reload()
        }
        assertTrue(g.friends.complete)
        val pal=g.friends.pal!!
        assertEquals(4,pal.hearts)
        assertEquals(1,g.life.count(maya.favorite))
        assertEquals(1,pal.outingCount)
        assertEquals(Beat.WOOD,g.town.chats[pal].beat)
        assertEquals(QuestStep.SEARCH,g.town.tracked?.step)
        g.findNeighbor(pal.person)
        assertSame(pal,g.town.speaking)
        assertEquals(Room.CABIN,g.life.room)
        assertTrue(g.town.hello.contains("snacks"))
    }

    @Test fun passengerResumesAfterParkingAndReturnsToWorkOnGoodbye() {
        val g=BayGame(PierGame(),"life=0,1,40,5")
        val n=g.befriend(Place.RIDGE)
        assertTrue(n.person.working)
        assertTrue(g.friends.start(n,Hangout.RIDE))
        assertFalse(g.friends.start(g.befriend(Place.LAKE),Hangout.FISH))
        assertFalse(n.person.working)
        g.friends.guide()
        g.steer(1f,0f)
        repeat(40) { g.step(1f/30) }
        assertTrue(g.friends.progress in 1..99)
        assertFalse(n.person.outside)
        var b=g.reload()
        assertTrue(b.friends.traveling)
        b.park()
        b.step(0.03f)
        assertTrue(b.friends.pal!!.person.outside)
        val soFar=b.friends.progress
        b.visit(Place.HOME.point)
        b.arrive()
        assertEquals(soFar,b.friends.progress)
        b.friends.guide()
        b.steer(1f,0f);repeat(120) { b.step(0.03f) };b.stop()
        b.arrive()
        b=b.reload()
        val visiting=b.friends.pal!!
        assertTrue(b.friends.complete)
        assertEquals(100,b.friends.progress)
        assertTrue(visiting.hasSticker(Hangout.RIDE))
        b.friends.goodbye()
        assertNull(b.friends.pal)
        assertTrue(visiting.person.working)
        assertFalse(visiting.person.visiting)
    }

    @Test fun bothTakeTurnsAtLilyLake() {
        val g=BayGame(PierGame())
        val n=g.befriend()
        g.friends.start(n,Hangout.FISH)
        g.friends.guide()
        g.arrive()
        assertTrue(g.friends.canFish)
        val r=BayRound(Place.LAKE,1,n.person)
        repeat(100) { if(r.score==0) { r.step(0.03f); r.drag(r.fishX) } }
        assertTrue(r.partnerTurn)
        r.tap(0f)
        assertEquals(1,r.score)
        repeat(140) { r.step(0.03f) }
        assertEquals(2,r.score)
        repeat(140) { r.step(0.03f); r.drag(r.fishX) }
        assertTrue(g.claimRound(r))
        assertFalse(g.claimRound(r))
        assertTrue(n.hasSticker(Hangout.FISH))
        assertTrue(g.reload().friends.finishedLine!!.contains(fishNames[r.species]))
        assertEquals(1,n.outingCount)
    }

    @Test fun campLogMarshmallowsAndSleepWorkWithOtherActivities() {
        var g=BayGame(PierGame())
        val n=g.befriend()
        g.friends.start(n,Hangout.CAMP)
        g.friends.guide()
        g.arrive()
        assertEquals(Room.CAMP,g.life.room)
        g.life.pitch()
        assertEquals(1,g.life.sticks)
        g=g.reload()
        g.life.collect(Station.LOG2)
        g.life.collect(Station.LOG3)
        g.life.kindle()
        assertFalse(g.friends.complete)
        g.life.toast()
        assertTrue(g.friends.complete)
        g.life.toast()
        val friend=g.friends.pal!!
        assertEquals(1,friend.outingCount)
        assertEquals(4,friend.hearts)
        assertTrue(friend.hasSticker(Hangout.CAMP))
        g.life.sleep()
        assertTrue(friend.person.visiting)
        assertTrue(g.friends.start(friend,Hangout.RIDE))
        g.friends.guide()
        g.steer(1f,0f);repeat(120) { g.step(0.03f) };g.stop()
        g.arrive()
        assertEquals(2,friend.stickers.countOneBits())
        assertEquals(5,friend.hearts)
        assertEquals(2,friend.outingCount)
    }

    @Test fun everyNeighborCanVisitAndNoOneAppearsTwice() {
        for(p in Place.entries) {
            val g=BayGame(PierGame())
            val n=g.befriend(p)
            assertTrue(g.friends.start(n,Hangout.HOME))
            g.visit(Place.POST.point)
            g.arrive()
            assertTrue(n.person.outside)
            assertTrue(n.person.pos.distance(g.player)<220f)
            g.friends.guide()
            g.arrive()
            assertTrue(n.awake)
            val row=g.friends.cards
            assertEquals(3,row.take(3).distinct().size)
            assertEquals(row.take(3).toSet(),row.takeLast(3).toSet())
            for(i in 0..2) {
                val twin=row.lastIndexOf(row[i])
                assertTrue(g.friends.match(twin))
                assertTrue(g.friends.matched(twin))
            }
            assertTrue(g.friends.complete)
            assertFalse(n.person.outside)
            assertFalse(n.person.working)
            assertEquals(1,g.streets.residents.count { it.visiting })
            g.friends.goodbye()
            assertTrue(g.streets.residents.none { it.visiting })
        }
    }
}
