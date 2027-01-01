package com.family.kidview.pier

import org.junit.Assert.*
import org.junit.Test

class FamilyPlayTest {
    @Test fun everyItemSurvivesClosingTheGameAndOldHatsStillWork() {
        val old=BayGame(PierGame())
        old.life.hat=3
        val save=old.snapshot().split(';').filterNot { it.startsWith("look=") }.joinToString(";")
        val b=BayGame(PierGame(),save)
        assertEquals(3,b.look.hat)
        assertEquals(listOf(7,7,6,6,5,6,6),Piece.entries.map { it.choices.size })
        val style=Look(Piece.entries.map { it.choices.lastIndex })
        b.dress(style,Coat.HIKER)
        val next=BayGame(PierGame(),b.snapshot())
        assertEquals(style,next.look)
        assertEquals(Coat.HIKER,next.wild.coat)
        assertEquals(style,next.team.pose().look)
        assertEquals(Look.basic,Look.load("7,-1,foo,541"))
    }

    @Test fun realClosetAndOutdoorClothingRacksOpenTheSameWardrobe() {
        val b=BayGame(PierGame())
        var visits=0
        b.wardrobe={visits++}
        b.goInside(Room.CABIN)
        repeat(180) { b.step(1f/30) }
        b.tap(Station.CLOSET.pos)
        repeat(100) { b.step(1f/30) }
        assertEquals(1,visits)
        for(item in listOf(Thing.COATS,Thing.DRESS)) {
            b.wild.enter(item.z)
            b.tap(item.pos)
            repeat(140) { b.step(1f/30) }
        }
        assertEquals(3,visits)
    }

    @Test fun teammatesCrossRoadsWithoutJumpingAndRoomsStaySeparate() {
        val b=BayGame(PierGame())
        assertEquals(STREET,b.team.area)
        b.wild.enter(Zone.PINES)
        b.drive(Ride.RACER)
        val peer=b.team.pose().copy(area=Zone.TOWN.ordinal,spot=Spot(42f,617f))
        assertEquals(3,peer.ride)
        b.team.receive(TeamFrame(0,mapOf(1 to peer),null))
        assertEquals(Spot(1842f,617f),b.team.relative(b.team.members.getValue(1)))
        b.team.receive(TeamFrame(0,mapOf(1 to peer.copy(area=BUILDING)),null))
        assertNull(b.team.relative(b.team.members.getValue(1)))
        b.team.disconnect()
        assertTrue(b.team.members.isEmpty())
        assertEquals(-1,b.team.slot)
        assertEquals(17,BUILDING+Room.SEA.ordinal)
        assertEquals(31,BUILDING+Room.entries.lastIndex)
        assertEquals(10,Zone.entries.size)
    }

    @Test fun relayIsOptInAndNeverStoredAsProgress() {
        val b=BayGame(PierGame())
        b.team.join()
        assertEquals(Zone.PINES,b.wild.zone)
        assertTrue(b.team.pose().relay)
        val target=Spot(1045f,630f)
        val round=Relay(0,6,2,false,target)
        b.team.receive(TeamFrame(0,emptyMap(),round))
        assertEquals(target,b.team.light)
        b.tap(target)
        repeat(64) { b.step(1f/30) }
        assertEquals(target,b.wild.pos)
        b.team.receive(TeamFrame(0,emptyMap(),round.copy(score=1,wait=true)))
        assertNull(b.team.light)
        assertFalse(BayGame(PierGame(),b.snapshot()).team.pose().relay)
        b.wild.enter(Zone.TOWN)
        b.step(0.03f)
        assertFalse(b.team.playing)
    }
}
