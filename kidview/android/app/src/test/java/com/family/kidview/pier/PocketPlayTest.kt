package com.family.kidview.pier

import org.junit.Assert.*
import org.junit.Test

class PocketPlayTest {
    private fun LocalPlay.drag(p:Spot,q:Spot=p) {
        assertTrue(hint,press(p))
        move(q)
        lift(q)
    }
    private fun BayGame.pull(item:PocketItem) {
        openPack()
        val bag=play as Backpack
        bag.drag(bag.pouch(item),bag.hero)
    }
    private fun BayGame.befriend(place:Place=Place.HOME):Neighbor {
        val n=town[place]
        town.talk(n.person)
        assertTrue(town.chats.reply(town.chats[n],Answer.BUILD))
        assertTrue(town.chats.reply(town.chats[n],Answer.PAIR))
        return n
    }
    @Test fun allThreePocketsRequireAPullAndKeepTheInventory() {
        val b=BayGame(PierGame(),"tools=1")
        b.life.receive(Food.APPLE)
        for(item in PocketItem.entries) {
            b.openPack()
            val bag=b.play as Backpack
            val from=bag.pouch(item)
            bag.drag(from)
            assertSame(bag,b.play)
            bag.press(from);bag.move(bag.hero);bag.cancel();bag.lift(bag.hero)
            assertSame(bag,b.play)
            bag.drag(from,bag.hero)
            assertTrue(b.play is PocketPlay)
            assertEquals(1,b.life.count(Food.APPLE))
            assertTrue(b.field.has(Gear.CAN))
            val objectInHand=b.play!!
            assertFalse(objectInHand.press(Spot(960f,0f)))
            b.putAway()
            assertFalse(objectInHand.press(Spot(0f,0f)))
        }
    }

    @Test fun pinTravelsBetweenTrailsAndBothHalvesOfTown() {
        val b=BayGame(PierGame())
        b.wild.enter(Zone.PINES)
        b.pull(PocketItem.MAP)
        val first=b.play as PaperMap
        val pin=Spot(-268f,-191f)
        first.press(pin);first.cancel();first.lift(first.zones.getValue(Zone.BAY))
        assertEquals(Zone.PINES,b.wild.zone)
        first.drag(pin,first.zones.getValue(Zone.TOWN))
        assertEquals(Zone.TOWN,b.wild.zone)
        b.pull(PocketItem.MAP)
        val west=b.play as PaperMap
        west.drag(Spot(120f,0f),Spot(-200f,4f))
        assertEquals(Sheet.WEST,west.sheet)
        west.drag(pin,west.room(1))
        repeat(900) { b.step(0.033f) }
        assertNull(b.wild.zone)
        assertEquals(Room.MARKET,b.life.room)
        b.pull(PocketItem.MAP)
        val east=b.play as PaperMap
        east.drag(east.tab(Sheet.EAST))
        east.drag(east.point(Place.MOTH))
        repeat(1500) { b.step(0.033f) }
        assertEquals(Room.FIELD,b.life.room)
    }

    @Test fun tappingTheBottomLandmarkLabelDoesNotSelectARoomShortcut() {
        for(place in listOf(Place.LAKE,Place.BEACON)) {
            val b=BayGame(PierGame())
            b.pull(PocketItem.MAP)
            val map=b.play as PaperMap
            map.drag(map.tab(if(place.east) Sheet.EAST else Sheet.WEST))
            val icon=map.point(place)
            map.drag(Spot(icon.x,icon.y+39))
            repeat(1800) { b.step(0.033f) }
            assertEquals(place,b.district)
            assertEquals(if(place.east) Room.TOWER else null,b.life.room)
        }
    }

    @Test fun turnedPagesSaveButCancelledSwipeAndStrayTouchesDoNot() {
        val b=BayGame(PierGame())
        b.wild.enter(Zone.PINES)
        b.pull(PocketItem.BOOK)
        val book=b.play as FieldJournal
        val a=Spot(231f,14f);val z=Spot(-218f,9f)
        book.press(a);book.move(z);book.cancel();book.lift(z)
        assertEquals(0,book.page)
        book.drag(z,a)
        assertEquals(0,book.page)
        repeat(9) { book.drag(a,z) }
        assertEquals(7,book.page)
        book.drag(Spot(-277f,157f))
        val saved=BayGame(PierGame(),b.snapshot())
        saved.pull(PocketItem.BOOK)
        val again=saved.play as FieldJournal
        assertEquals(6,again.page)
        repeat(5) { again.drag(z,a) }
        assertEquals(1,again.page)
        again.drag(again.action)
        repeat(500) { saved.step(0.033f) }
        assertEquals(Room.CABIN,saved.life.room)
    }

    @Test fun callEachActivityOnlyAfterConfirmationAndResumeIt() {
        for(plan in Hangout.entries) {
            val b=BayGame(PierGame())
            val n=b.befriend()
            b.wild.enter(Zone.PINES)
            b.pull(PocketItem.PHONE)
            val phone=b.play as BayPhone
            phone.drag(phone.row(0))
            assertEquals(CallState.DIALING,phone.state)
            assertSame(n,phone.person)
            repeat(35) { b.step(0.033f) }
            assertEquals(CallState.TALKING,phone.state)
            phone.drag(phone.option(plan.ordinal))
            assertEquals(CallState.PLAN,phone.state)
            assertNull(b.friends.pal)
            phone.drag(phone.left)
            assertNull(b.friends.pal)
            phone.drag(phone.option(plan.ordinal));phone.drag(phone.right)
            assertSame(n,b.friends.pal)
            assertEquals(plan,b.friends.plan)
            assertNull(b.wild.zone)
            val reload=BayGame(PierGame(),b.snapshot())
            assertEquals(plan,reload.friends.plan)
            reload.pull(PocketItem.PHONE)
            val call=reload.play as BayPhone
            assertEquals(CallState.TOGETHER,call.state)
            call.drag(call.left)
            assertNull(reload.friends.pal)
        }
    }

    @Test fun invitationsCanBeMissedAnsweredOrDeclinedWithoutChangingFriendship() {
        val b=BayGame(PierGame())
        val n=b.befriend()
        b.wild.enter(Zone.PINES)
        repeat(170) { b.step(0.033f) }
        assertSame(n,b.friends.invite?.from)
        b.pull(PocketItem.PHONE)
        assertEquals(CallState.INCOMING,(b.play as BayPhone).state)
        b.putAway()
        for(accept in listOf(false,true)) {
            val g=BayGame(PierGame(),b.snapshot())
            g.pull(PocketItem.PHONE)
            val f=g.play as BayPhone
            assertEquals(CallState.INCOMING,f.state)
            if(accept) {
                f.drag(f.right)
                assertEquals(CallState.PLAN,f.state)
                assertNull(g.friends.pal)
                f.drag(f.right)
                assertEquals(n.place,g.friends.pal?.place)
                assertEquals(b.friends.invite!!.plan,g.friends.plan)
            } else {
                f.drag(f.left)
                assertNull(g.friends.pal)
            }
            assertNull(g.friends.invite)
            assertEquals(n.hearts,g.town[n.place].hearts)
        }
    }

    @Test fun staleOrUnansweredCallsCannotStartPlans() {
        val b=BayGame(PierGame())
        b.pull(PocketItem.PHONE)
        val phone=b.play as BayPhone
        phone.drag(phone.row(0))
        assertEquals(CallState.UNAVAILABLE,phone.state)
        phone.drag(phone.left)
        phone.drag(Spot(102f,-2f),Spot(-92f,0f))
        phone.drag(phone.row(0))
        assertEquals(Place.POST,phone.person?.place)
        b.putAway()
        val n=b.befriend()
        b.pull(PocketItem.PHONE)
        val dial=b.play as BayPhone
        dial.drag(dial.row(0))
        n.person.outside=false;n.person.working=false
        dial.tick(1f)
        assertEquals(CallState.UNAVAILABLE,dial.state)
        assertNull(b.friends.pal)
        n.person.outside=true
        b.begin(BayPhone(b,n))
        val call=b.play as BayPhone
        call.tick(1f)
        call.drag(call.option(2))
        call.press(call.right);b.putAway();call.lift(call.right)
        assertNull(b.friends.pal)
    }
}
