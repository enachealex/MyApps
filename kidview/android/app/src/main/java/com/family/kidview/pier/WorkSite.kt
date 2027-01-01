package com.family.kidview.pier

import kotlin.math.*

/** The same transform places tools in the landscape and converts touches back
 * to their local coordinates. The player, streets and camera stay in world units. */
internal data class WorkSite(val x:Float,val y:Float,val size:Float,val stand:Spot) {
    fun here(p:Spot)=Spot((p.x-x)/size,(p.y-y)/size)
    fun world(p:Spot)=Spot(x+p.x*size,y+p.y*size)
    val center get()=world(Spot(500f,300f))
}

internal val Shift.region get()=if(this==Shift.CRANE) Zone.BAY else Zone.TOWN
internal val ShiftPlay.driving get()=role==Shift.COURIER && step==1
internal val ShiftPlay.site:WorkSite get() {
    fun site(x:Int,y:Int,k:Float,px:Int,py:Int)=WorkSite(x.toFloat(),y.toFloat(),k,Spot(px.toFloat(),py.toFloat()))
    return when(role) {
        Shift.POLICE -> site(597,439,0.58f,663,738)
        Shift.FIRE -> site(1023,693,0.52f,1207,946)
        Shift.DOCTOR -> site(524,119,0.55f,591,403)
        Shift.MEDIC -> site(1218,170,0.54f,1289,372)
        Shift.EXEC -> if(step==1) site(2,308,0.47f,81,526) else site(1008,705,0.53f,1076,944)
        Shift.COURIER -> when(step) {
            0 -> site(1032,168,0.53f,1110,414)
            1 -> WorkSite(0f,0f,1f,van)
            else -> site(-122,198,0.52f,226,421)
        }
        Shift.PHOTO -> when(step) {
            0 -> site(32,245,0.54f,111,496)
            1 -> site(1083,694,0.54f,1155,948)
            else -> site(566,51,0.54f,639,314)
        }
        Shift.CRANE -> site(775,561,0.55f,830,813)
    }
}

// Reserve the street around a live tool for that gesture only. Empty ground
// outside each tool is still a walking or steering command.
internal fun ShiftPlay.takes(p:Spot):Boolean {
    if(complete) return false
    fun by(a:Spot,r:Int=96)=a.distance(p)<r
    return when(role) {
        Shift.FIRE -> when(step) {
            0 -> by(coupling)
            1 -> by(valve,169)
            else -> fires.any { by(it,172) } || by(Spot(438f,335f),130)
        }
        Shift.POLICE -> by(if(step==1) walker else conePickup,116)
        Shift.DOCTOR -> when(step) {
            0 -> by(clinicTool)
            1 -> p.x in 335f..967f && p.y in 134f..516f
            else -> by(if(piece==0) clinicTool else Spot(wrap.x-38,726f-wrap.y))
        }
        Shift.MEDIC -> when(step) {
            0 -> by(cot,126)
            1 -> by(Spot(strapX,312f))
            else -> by(trolley,135)
        }
        Shift.EXEC -> if(step==2) by(signature.first()) else supplies.any { by(it) }
        Shift.COURIER -> when(step) {
            0 -> supplies.any { by(it) }
            1 -> by(van,115)
            else -> by(dropOff,115)
        }
        Shift.PHOTO -> p.x in 146f..1024f && p.y in 52f..586f
        Shift.CRANE -> p.x in 95f..1037f && p.y in 9f..537f
    }
}

internal val ShiftPlay.focus get()=if(driving) van.toward(road[piece+1],92f) else site.center
internal val ShiftPlay.reach get()=if(driving) 121f else 145f
