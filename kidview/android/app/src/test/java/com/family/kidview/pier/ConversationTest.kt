package com.family.kidview.pier

import org.junit.Assert.*
import org.junit.Test

class ConversationTest {
    private fun BayGame.reload()=BayGame(PierGame(),snapshot())
    private fun BayGame.arrive() {
        repeat(4000) {
            step(1f/30)
            if(!moving && route.isEmpty()) { if(play is Errand) workHere();return }
        }
        fail("Could not reach ${route.lastOrNull()} from $player")
    }
    private fun BayGame.chat(place:Place):Conversation {
        val n=town[place]
        town.talk(n.person)
        return town.chats[n]
    }
    private fun BayGame.say(s:Conversation,reply:Answer) {
        assertTrue("${s.owner.name} ${s.beat} $reply",town.chats.reply(s,reply))
    }

    @Test fun canAskMoreAndReconsiderWithoutFarmingHeartsOrLosingAFavor() {
        var g=BayGame(PierGame(),"coins=82;lanterns=4;level=2")
        val s=g.chat(Place.HOME)
        g.town.accept(s.owner)
        g.say(s,Answer.MORE)
        assertNotEquals(s.topic.question,s.line(s.owner,1))
        g.say(s,Answer.PARTY)
        assertEquals(Beat.TEAM,s.beat)
        assertTrue(g.town.chats.parties.isEmpty())
        g=g.reload()
        val resume=g.chat(Place.HOME)
        assertEquals(Beat.TEAM,resume.beat)
        assertEquals(Idea.PARTY,resume.idea)
        assertEquals(1,resume.owner.hearts)
        g.say(resume,Answer.RETHINK)
        g.say(resume,Answer.BUILD)
        g.say(resume,Answer.PAIR)
        assertFalse(g.town.chats.reply(resume,Answer.PAIR))
        assertFalse(g.town.chats.reply(resume,Answer.RETHINK))
        assertEquals(3,resume.owner.hearts)
        assertEquals(0,resume.guest.hearts)
        assertEquals(QuestStep.SEARCH,g.town.tracked?.step)
        assertEquals(82,g.coins)
        assertEquals(2,g.level)
        assertEquals(4,g.lanterns)
    }

    @Test fun invitationsAreRealHandoffsAndSurviveSleep() {
        val g=BayGame(PierGame())
        val s=g.chat(Place.HOME)
        g.say(s,Answer.BUILD)
        g.say(s,Answer.INVITE)
        assertEquals(2,s.owner.hearts)
        assertEquals(Beat.INVITE,s.beat)
        assertFalse(g.town.chats.reply(s,Answer.SUN))
        g.chat(Place.RIDGE)
        assertFalse(g.town.chats.reply(s,Answer.SEA))
        g.goInside(Room.CABIN)
        g.arrive()
        g.life.sleep()
        val saved=g.reload()
        val flo=saved.town[Place.BLOOM]
        val invite=saved.town.chats.invitation(flo)!!
        assertEquals(Place.HOME,invite.owner.place)
        saved.town.chats.guide(invite)
        repeat(1700) { if(saved.town.speaking!=flo) saved.step(1f/30) }
        assertSame(flo,saved.town.speaking)
        saved.say(invite,Answer.SEA)
        assertFalse(saved.town.chats.reply(invite,Answer.SEA))
        assertEquals(2,flo.hearts)
        assertEquals(Beat.WOOD,invite.beat)
        val next=saved.reload().town.chats.stories.getValue(Place.HOME)
        assertFalse(next.gold)
        assertTrue(next.invited)
        assertEquals(Beat.WOOD,next.beat)
        assertEquals(QuestStep.OFFER,next.guest.step)
    }

    @Test fun allFifteenBuildRoutesHaveReachableTargetsAndPermanentSigns() {
        for(p in Place.entries) {
            var g=BayGame(PierGame(),"player=${p.point.x},${p.point.y}")
            var s=g.chat(p)
            g.say(s,Answer.BUILD)
            g.say(s,Answer.PAIR)
            val sites=g.town.chats.supplySpots.getValue(p)
            assertEquals(p.name,2,sites.distinct().size)
            for(target in sites) {
                assertEquals(p,BayMap.district(target))
                assertTrue(BayMap.open(target))
                assertEquals(target,g.town.chats.supply(s))
                g.tap(target)
                g.arrive()
                g=g.reload()
                s=g.chat(p)
            }
            assertEquals(Beat.REPORT,s.beat)
            val start=g.coins
            g.say(s,Answer.FINISH)
            assertFalse(g.town.chats.reply(s,Answer.FINISH))
            assertEquals(start+25,g.coins)
            assertFalse(g.town.chats.reply(s,Answer.AGAIN))
            val later=g.reload()
            assertTrue(later.chat(p).built)
            assertEquals(1,later.town.chats[later.town[p]].total)
        }
    }

    @Test fun eachPartyIsPlayableAndPaysOnceWithoutChangingDailyEvents() {
        for(p in Place.entries) {
            val g=BayGame(PierGame(),"townSeed=4;life=0,1,42,5")
            val s=g.chat(p)
            val daily=g.town.fairs.first()
            g.say(s,Answer.PARTY)
            g.say(s,Answer.PAIR)
            val fair=s.fair!!
            assertNotEquals(daily.place,fair.place)
            assertEquals(s.topic.game,fair.kind)
            g.drive(Ride.BUG)
            g.town.chats.guide(s)
            g.arrive()
            assertTrue(fair.inReach(g))
            val money=g.coins
            for(turn in 0 until fair.kind.goal) {
                if(fair.kind==Happening.SHELLS) {
                    repeat(160) { if(fair.peek(g.time)) g.step(1f/30) }
                }
                val i=if(fair.reflex) turn%5 else fair.target
                g.swipeFair(fair,i)
                g.arrive()
                assertEquals("${p.name} ${fair.kind}",turn+1,fair.count)
                if(fair.reflex) repeat(14) { g.step(1f/30) }
            }
            assertEquals(Beat.REPORT,s.beat)
            assertEquals(0,daily.count)
            assertTrue(g.town.chats.parties.isEmpty())
            fair.play(g,0)
            assertEquals(money+fair.pay,g.coins)
            val saved=g.reload()
            val next=saved.chat(p)
            saved.say(next,Answer.FINISH)
            assertTrue(next.hosted)
            assertEquals(money+fair.pay+25,saved.coins)
        }
    }

    @Test fun dedicationChangesAFriendsNextGreetingAndNextDayOpensTheOtherQuest() {
        val game=BayGame(PierGame())
        val s=game.chat(Place.HOME)
        game.say(s,Answer.BUILD)
        game.say(s,Answer.INVITE)
        game.chat(Place.BLOOM)
        game.say(s,Answer.SEA)
        repeat(2) { game.town.chats.guide(s); game.arrive() }
        game.chat(Place.HOME)
        val guestHearts=s.guest.hearts
        game.say(s,Answer.SHARE)
        assertEquals(guestHearts+1,s.guest.hearts)
        assertFalse(game.town.chats.reply(s,Answer.FINISH))
        val g=game.reload()
        g.chat(Place.BLOOM)
        assertTrue(g.town.hello.contains("ribbon"))
        g.goInside(Room.CABIN)
        g.arrive()
        g.life.sleep()
        val next=g.chat(Place.HOME)
        assertEquals("Flo",next.thankYou)
        assertFalse(next.gold)
        g.say(next,Answer.AGAIN)
        assertFalse(g.town.chats.reply(next,Answer.BUILD))
        g.say(next,Answer.PARTY)
        g.say(next,Answer.PAIR)
        assertTrue(next.built)
        assertEquals(Happening.BUBBLES,next.fair?.kind)
        assertEquals(1,next.total)
    }

    @Test fun simultaneousPlansAndPartialEventsRemainDistinctAcrossDays() {
        val g=BayGame(PierGame(),"townSeed=33")
        for(p in Place.entries) {
            val s=g.chat(p)
            g.say(s,Answer.PARTY)
            g.say(s,Answer.PAIR)
        }
        val first=g.town.chats.stories.getValue(Place.HOME).fair!!
        g.town.attend(first)
        g.arrive()
        first.play(g,1)
        g.goInside(Room.CABIN)
        g.arrive()
        g.life.sleep()
        g.life.setEvening(true)
        val saved=g.reload()
        val t=saved.town
        assertEquals(15,t.chats.active.size)
        assertEquals(3,t.fairs.size)
        assertEquals(12,t.chats.parties.size)
        assertEquals(15,(t.fairs+t.chats.parties).map { it.place }.distinct().size)
        val kept=t.chats[t[Place.HOME]].fair!!
        assertEquals(first.place,kept.place)
        assertEquals(1,kept.count)
    }
}
