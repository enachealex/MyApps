package com.family.kidview.pier

import org.junit.Assert.*
import org.junit.Test

class ConnectedRoadsTest {
    private val BayGame.worldPoint get()=WorldRoads.land(wild.zone)!!.global(here)
    private fun BayGame.reload()=BayGame(PierGame(pier.snapshot()),snapshot())
    private fun BayGame.until(done:()->Boolean) {
        repeat(3000) {
            step(1f/30)
            if(done()) return
        }
        fail("Stopped in ${wild.zone} at $here, room=${life.room}, pier=$atPier")
    }

    @Test fun eachSignLeadsAcrossTheSameRoadInBothDirections() {
        assertEquals(20,WorldRoads.ends.size)
        for(end in WorldRoads.ends) {
            val back=WorldRoads.at(end.next.zone).single { it.land.global(it.edge)==end.land.global(end.edge) }
            assertSame(end.land,back.next)
            val p=end.inside(275f)
            val b=BayGame(PierGame(),"player=${p.x},${p.y}")
            end.land.zone?.let { b.wild.join(it,p,null) }
            b.drive(Ride.TRUCK)
            b.tap(Spot(end.board.x,end.board.y-73))
            var old=b.worldPoint
            b.until {
                val now=b.worldPoint
                assertTrue("${end.title}: $old to $now",now.distance(old)<16)
                old=now
                b.wild.zone==end.next.zone && b.here.distance(back.inside(154f))<1
            }
            assertEquals(Ride.TRUCK,b.driving)
            assertNull(b.life.room)
        }
    }

    @Test fun tapGroundInTheNextAreaAndChangeDirectionBeforeArrival() {
        for(e in WorldRoads.ends) {
            val p=e.inside(162f)
            val b=BayGame(PierGame(),"player=${p.x},${p.y}")
            e.land.zone?.let { b.wild.join(it,p,null) }
            b.drive(Ride.BUG)
            val target=e.inside(-194f)
            b.tap(target)
            b.step(1f/30)
            b.steer(-e.dx*109f,-e.dy*109f)
            b.step(1f/30)
            b.stop()
            assertEquals(e.land.zone,b.wild.zone)
            b.tap(target)
            b.until { b.wild.zone==e.next.zone && b.here.distance(e.across(target))<1 }
            assertEquals(Ride.BUG,b.driving)
        }
    }

    @Test fun heldSteeringCrossesAllBordersInEitherDirectionEvenWithoutTouchingASign() {
        for(e in WorldRoads.ends) {
            val p=e.inside(114f)
            val b=BayGame(PierGame(),"player=${p.x},${p.y}")
            e.land.zone?.let { b.wild.join(it,p,null) }
            val start=b.worldPoint
            repeat(21) {
                b.steer(e.dx*109f,e.dy*109f)
                b.step(1f/30)
            }
            assertEquals(e.title,e.next.zone,b.wild.zone)
            assertTrue(e.title,b.worldPoint.distance(start) in 150f..200f)
        }
    }

    @Test fun driveFromHomeThroughThreeRegionsAndRecoverParkedCarAfterRestart() {
        var b=BayGame(PierGame())
        b.wild.enter(Zone.PINES)
        b.toggleRide()
        val seen=mutableSetOf<Zone>()
        repeat(307) {
            b.steer(146f,0f)
            val old=b.worldPoint
            b.step(1f/30)
            assertTrue("$old -> ${b.worldPoint}",b.worldPoint.distance(old) in 17f..18f)
            seen.add(b.wild.zone!!)
            if(it==140) b=b.reload()
            assertEquals(Ride.BUG,b.driving)
        }
        assertEquals(setOf(Zone.PINES,Zone.TOWN,Zone.MEADOW,Zone.WILDS),seen)
        b.park()
        val car=b.parked.getValue(Ride.BUG)
        b=b.reload()
        assertNull(b.driving)
        assertEquals(car,b.parked[Ride.BUG])
        b.tap(car.point)
        b.until { b.driving==Ride.BUG }
        assertTrue(b.parked.isEmpty())
    }

    @Test fun everyWildsJunctionHasAWayBackAndTheLongestTripUsesRealRoads() {
        val gate=Wilds.cell(0,7)
        for(s in Wilds.sites) assertEquals(gate.fork,s.routeToTown().last())
        val far=Wilds.cell(7,0)
        val b=BayGame(PierGame())
        b.wild.join(Zone.WILDS,far.fork,null)
        b.drive(Ride.RACER)
        b.tap(far.town.post)
        var last=b.worldPoint
        val visited=mutableSetOf<WildSite>()
        b.until {
            assertTrue(last.distance(b.worldPoint)<24)
            last=b.worldPoint
            if(b.wild.zone!=null) visited.add(b.wild.wilds.current)
            b.wild.zone==null
        }
        assertEquals(Place.BLOOM,b.district)
        assertEquals(Ride.RACER,b.driving)
        for(i in 0..7) {
            assertTrue(visited.contains(Wilds.cell(7,i)))
            assertTrue(visited.contains(Wilds.cell(i,7)))
        }
    }

    @Test fun everyTownSignHasADryWalkingRouteToTheBridge() {
        val exit=WorldRoads.road(Thing.BLOOM_ROAD)!!
        for(s in Wilds.sites) {
            val route=s.routeToTown()+exit.edge
            for((from,to) in route.zipWithNext()) {
                var p=from
                while(p!=to) {
                    assertFalse("${s.title} sends walkers through water at $p",Wilds.at(p).wet(p))
                    p=p.toward(to,9f)
                }
            }
        }
    }

    @Test fun oneDriveFromTheCabinThroughEveryWildsAreaAndTownDistrict() {
        val b=BayGame(PierGame())
        b.wild.enter(Zone.PINES)
        b.drive(Ride.RACER)
        var previous=b.worldPoint
        fun steerTo(goal:Spot) {
            b.until {
                val at=b.worldPoint
                assertTrue("Jump from $previous to $at",previous.distance(at)<24)
                assertEquals(Ride.RACER,b.driving)
                previous=at
                b.steer(goal.x-at.x,goal.y-at.y)
                goal.distance(at)<24
            }
        }
        steerTo(Spot(5680f,-583f))
        for(row in 7 downTo 0) {
            val cols=if(row%2==1) 0..7 else 7 downTo 0
            for(col in cols) steerTo(WorldRoads.wilds.global(Wilds.cell(col,row).fork))
        }
        assertEquals(64,b.wild.wilds.visited)
        b.tap(b.wild.wilds.current.town.post)
        b.until { b.wild.zone==null }
        previous=b.worldPoint
        steerTo(Spot(5664f,600f))
        val visited=mutableSetOf<Place>()
        for(row in 0..2) {
            val districts=BayMap.rows.getValue(row)
            for(place in if(row%2==0) districts.reversed() else districts) {
                steerTo(Spot(place.point.x+344,place.point.y))
                visited.add(b.district)
            }
        }
        assertEquals(Place.entries.toSet(),visited)
    }

    @Test fun parkingAfterCrossingTheBridgeKeepsTheSignClear() {
        val b=BayGame(PierGame())
        val e=WorldRoads.road(Thing.BLOOM_ROAD)!!
        b.wild.join(Zone.WILDS,e.inside(154f),null)
        b.drive(Ride.BUG)
        b.park()
        val p=b.reload().parked.getValue(Ride.BUG).point
        assertTrue(p.distance(e.board)>145)
        assertFalse(Wilds.at(p).wet(p))
    }

    @Test fun trailDoorwaysAndCabinWorkWithoutTheMap() {
        for(o in Thing.entries.filter { it.destination!=null && WorldRoads.road(it)==null || it==Thing.CABIN }) {
            var b=BayGame(PierGame(),"coins=50")
            b.wild.owns=4
            b.wild.join(o.z,Spot(o.pos.x,o.pos.y+98),null)
            b.until {
                b.steer(0f,-100f)
                b.wild.zone!=o.z
            }
            b.stop()
            assertEquals(o.label,o.destination,b.wild.zone)
            if(o==Thing.CABIN) {
                assertEquals(Room.CABIN,b.life.room)
                b=b.reload()
                b.steer(0f,112f)
                b.until { b.life.room==null }
                assertEquals(Zone.PINES,b.wild.zone)
                assertEquals(o.approach,b.here)
            }
        }
    }

    @Test fun walkToTheQuayRideFerryAndReturnToTownAndCamp() {
        val b=BayGame(PierGame())
        b.goInside(Room.DOCK)
        b.until { b.life.room==Room.DOCK }
        b.tap(pierFerry.post)
        b.until { b.atPier }
        assertNull(b.life.room)
        b.tap(quayFerry.post)
        b.until { !b.atPier }
        assertEquals(Room.DOCK,b.life.room)
        b.tap(townExit.post)
        b.until { b.life.room==null }
        assertEquals(Place.FERRY,b.district)
        b.goInside(Room.CAMP)
        b.until { b.life.room==Room.CAMP }
        b.tap(townExit.post)
        b.until { b.life.room==null }
        assertEquals(Place.WOODS,b.district)
    }
}
