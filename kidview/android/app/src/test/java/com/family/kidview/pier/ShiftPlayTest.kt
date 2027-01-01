package com.family.kidview.pier

import kotlin.math.*
import org.junit.Assert.*
import org.junit.Test

private fun ShiftPlay.touchTool(p:Spot) {
    val onMap=site.world(p)
    assertTrue("$role $step is off the map at $onMap",onMap.x in 0f..1800f && onMap.y in 0f..1200f)
    val local=site.here(onMap)
    assertTrue("$role $step cannot grab $local",takes(local))
    press(local)
}

private fun ShiftPlay.drag(a:Spot,b:Spot) {
    touchTool(a)
    for(i in 1..12) { move(a.toward(b,a.distance(b)*i/12)); tick(0.02f) }
    release(b)
}

internal fun ShiftPlay.performTask() {
    fun waitForTool(at:Spot,frames:Int=54) {
        move(at)
        repeat(frames) { tick(1f/30) }
    }
    when(role) {
        Shift.POLICE -> if(step==1) drag(walker,Spot(502f,130f)) else repeat(2) { drag(conePickup,coneDrop) }
        Shift.FIRE -> when(step) {
            0 -> drag(coupling,hydrant)
            1 -> {
                touchTool(Spot(valve.x+63,valve.y))
                repeat(25) { move(Spot(valve.x+cos(0.28f*it)*63,valve.y+sin(0.28f*it)*63)) }
            }
            2 -> { touchTool(fires.first()); fires.forEach { waitForTool(it,26) } }
        }
        Shift.DOCTOR -> when(step) {
            0 -> { touchTool(clinicTool); waitForTool(heart) }
            1 -> { touchTool(wrist); waitForTool(Spot(crackX,350f)) }
            2 -> { touchTool(clinicTool); repeat(6) { move(wrap) } }
        }
        Shift.MEDIC -> when(step) {
            0 -> drag(cot,hiker)
            1 -> repeat(2) { drag(Spot(strapX,312f),Spot(strapX,438f)) }
            2 -> { touchTool(hiker); path.drop(1).forEach { waitForTool(it,15) } }
        }
        Shift.EXEC -> when(step) {
            0 -> repeat(3) { drag(supplies.firstAt(this,required),Spot(708f,236f)) }
            1 -> repeat(3) { drag(supplies.firstAt(this,piece),park[piece]) }
            2 -> { touchTool(signature.first()); signature.drop(1).forEach(::move) }
        }
        Shift.COURIER -> when(step) {
            0 -> drag(supplies[parcel],loading)
            1 -> { touchTool(van);road.drop(1).forEach { waitForTool(it,60) } }
            2 -> drag(dropOff,doorstep)
        }
        Shift.PHOTO -> {
            touchTool(bird(subject))
            repeat(28) { val b=bird(subject);move(Spot(b.x,b.y+49));tick(1f/30) }
            release(pointer)
        }
        Shift.CRANE -> {
            touchTool(hook)
            waitForTool(Spot(crate.x,crate.y-48))
            waitForTool(Spot(crate.x,121f))
            waitForTool(Spot(deck.x,121f))
            waitForTool(Spot(deck.x,deck.y-48))
            release(pointer)
        }
    }
}
private fun List<Spot>.firstAt(d:ShiftPlay,m:Int)=get(indices.first { d.material(it)==m })

class ShiftPlayTest {
    @Test fun alternateOrdersSpeciesAndScansCanAllBeCompleted() {
        for(role in Shift.entries) for(v in 0..2) {
            val d=ShiftPlay(role,0,v)
            repeat(3) {
                d.performTask()
                assertEquals("$role variant $v",it+1,d.step)
            }
        }
    }
    @Test fun invalidDeliveriesAndCancelledGrabsDoNotAdvance() {
        val job=ShiftPlay(Shift.COURIER,0,1)
        job.drag(job.supplies[0],job.loading)
        assertEquals(0,job.step)
        job.press(job.supplies[job.parcel]); job.cancel(); job.release(job.loading)
        assertEquals(0,job.step)
        job.performTask()
        job.press(job.van); job.move(job.road.last()); repeat(80){ job.tick(0.035f) }
        assertEquals(job.vanStart,job.van)
    }
    @Test fun craneCannotDragThroughThePier() {
        val s=ShiftPlay(Shift.CRANE,0,0)
        s.press(Spot(s.crate.x,s.crate.y-48))
        repeat(50) { s.tick(0.03f) }
        assertTrue(s.loaded)
        s.move(s.deck)
        repeat(54) { s.tick(0.03f) }
        s.release(s.deck)
        assertTrue(s.hook.x<506)
        assertEquals(0,s.step)
    }
}
