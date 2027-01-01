package com.family.kidview.pier

import kotlin.math.*

/** Work sites are 1000 by 600 units in both orientations. Each completed
 * step is a save point. No time limit and no loss of coins on a retry. */
internal class ShiftPlay(val role:Shift, initial:Int, val variant:Int) {
    var step=initial
        private set
    var clock=0f
        private set
    var held=false
        private set
    var pointer=Spot(500f,300f)
        private set
    var fraction=0f
        private set
    var piece=0
        private set
    var grabbed=-1
        private set
    private var angle=0f
    private var note=""
    private var noteTime=0f
    var flash=0f
        private set
    val complete get()=step==3
    private val index get()=step.coerceAtMost(2)
    val grip get()=when {
        complete -> null
        role==Shift.FIRE && step==2 -> Spot(65f,14f+(pointer.y-290)*0.09f)
        role==Shift.PHOTO -> Spot(42f,-14f)
        role==Shift.CRANE -> Spot(43f,21f+sin(clock*6)*6)
        held -> Spot(54f,21f+sin(clock*6)*5)
        else -> null
    }

    val hydrant=Spot(175f,400f)
    val coupling=Spot(471f,473f)
    val valve=Spot(210f,306f)
    val fires=listOf(Spot(589f,293f),Spot(754f,220f),Spot(883f,356f))
    val heat=FloatArray(3){1f}
    val cones=listOf(Spot(227f,467f),Spot(775f,145f))
    val stops=listOf(Spot(361f,356f),Spot(642f,249f))
    var walkerY=443f
        private set
    val walker get()=Spot(500f,walkerY)
    val coneIndex get()=if(step==0) piece else 1-piece
    val conePickup get()=if(step==0) cones[coneIndex] else stops[coneIndex]
    val coneDrop get()=if(step==0) stops[coneIndex] else cones[coneIndex]
    val clinicTool=Spot(267f,440f)
    val heart=Spot(581f,293f)
    val crackX=681f+(variant%3)*35
    val scanX get()=pointer.x.coerceIn(550f,829f)
    val wrist=Spot(740f,360f)
    val wrap get()=Spot(646f+piece*38,if(piece%2==0) 294f else 432f)
    val cot=Spot(225f,442f)
    val hiker=Spot(467f,375f)
    val ambulance=Spot(842f,245f)
    val strapX get()=hiker.x-52+piece*104
    var trolley=hiker
        private set
    val path=listOf(hiker,Spot(564f,450f),Spot(706f,426f),Spot(717f,271f),ambulance)
    val supplies=listOf(Spot(280f,455f),Spot(499f,455f),Spot(724f,455f))
    val park=listOf(Spot(342f,227f),Spot(627f,261f),Spot(824f,214f))
    fun material(i:Int)=(variant+i)%3
    val required get()=(piece+variant*2)%3
    val signature=listOf(Spot(357f,361f),Spot(465f,265f),Spot(540f,394f),Spot(636f,300f),Spot(760f,360f))
    val ink=mutableListOf<Spot>()
    val parcel=(variant+1)%3
    val loading=Spot(764f,261f)
    // Old Mill garage, east intersection, loft avenue and the actual front step.
    val vanStart=Spot(1437f,342f)
    val road=listOf(vanStart,Spot(1179f,342f),Spot(1179f,583f),Spot(586f,583f),Spot(586f,432f),Spot(325f,432f))
    val dropOff=Spot(860f,451f)
    val doorstep=Spot(832f,221f)
    var van=vanStart
        private set
    var steering=180f
        private set
    val birds=listOf("Goldfinch","Kingfisher","Wren")
    val subject get()=(index+variant)%3
    fun bird(i:Int)=Spot(364f+i*198+99*sin(clock*(0.87f+i*0.13f)+i*2),
        265f+94*cos(clock*(1.25f+i*0.1f)+2*i)+i*37)
    val crate get()=Spot(201f+index*118,421f)
    val deck get()=Spot(708f+index*103,392f)
    var hook=Spot(348f,157f)
        private set
    var loaded=false
        private set
    var clear=false
        private set
    val cargo get()=Spot(hook.x,hook.y+48f)
    val frame get()=Spot(pointer.x,pointer.y-49)
    val hint:String get() {
        if(noteTime>0) return note
        if(complete) return "Shift complete!"
        return when(role) {
            Shift.FIRE -> when(step) {
                0 -> "Drag the brass hose end to the hydrant"
                1 -> "Turn the red wheel in a circle"
                else -> "Hold and sweep the water over all three fires"
            }
            Shift.POLICE -> when(step) {
                0 -> "Drag both cones onto the stop lines"
                1 -> "Guide the walkers up the striped crossing"
                else -> "Drag the cones back to the pavement"
            }
            Shift.DOCTOR -> when(step) {
                0 -> "Drag the stethoscope to the heart and listen"
                1 -> "Slide the scanner over the arm • Hold on the crack"
                else -> "Wrap the arm • Follow the zigzag with the roll"
            }
            Shift.MEDIC -> when(step) {
                0 -> "Slide the stretcher under the hiker"
                1 -> "Pull both buckles across the stretcher"
                else -> "Guide the wheels along the path to the ambulance"
            }
            Shift.EXEC -> when(step) {
                0 -> "Drag the three ordered supplies into the crate"
                1 -> "Build the park • Match each item to its outline"
                else -> "Sign the park plan • Trace the line from the left"
            }
            Shift.COURIER -> when(step) {
                0 -> "Load parcel ${parcel+1} into the van"
                1 -> "Drag the van along the arrows to the loft"
                else -> "Carry the parcel from the van to the doormat"
            }
            Shift.PHOTO -> "Frame the ${birds[subject].lowercase()} • Hold steady, then release"
            Shift.CRANE -> when {
                !loaded -> "Lower the hook onto crate ${step+1} and hold"
                !clear -> "Lift the crate above the striped wall"
                else -> "Lower onto deck ${step+1} • Release when green"
            }
        }
    }

    private fun remind(s:String) { note=s; noteTime=1.75f }
    private fun next() {
        step++
        piece=0; fraction=0f; flash=0.62f; held=false; grabbed=-1; noteTime=0f
    }
    private fun donePart(count:Int) {
        piece++; flash=0.34f; grabbed=-1; held=false; noteTime=0f
        if(piece==count) next()
    }
    private fun bearing(p:Spot)=atan2(p.y-valve.y,p.x-valve.x)
    fun press(p:Spot) {
        if(complete) return
        held=true; pointer=p; noteTime=0f; grabbed=-1
        fun grab(src:Spot,range:Float=85f) {
            if(p.distance(src)<=range) grabbed=0
        }
        when(role) {
            Shift.FIRE -> when(step) {
                0 -> grab(coupling)
                1 -> { angle=bearing(p); if(p.distance(valve) in 35f..157f) grabbed=0 }
                else -> grabbed=0
            }
            Shift.POLICE -> if(step==1) grab(walker,108f) else grab(conePickup)
            Shift.DOCTOR -> when(step) {
                0 -> grab(clinicTool)
                1 -> if(p.y in 152f..494f) grabbed=0
                else -> grab(if(piece==0) clinicTool else Spot(wrap.x-38,726f-wrap.y))
            }
            Shift.MEDIC -> when(step) {
                0 -> grab(cot,113f)
                1 -> grab(Spot(strapX,312f),67f)
                else -> grab(trolley,117f)
            }
            Shift.EXEC,Shift.COURIER -> when {
                step==0 || role==Shift.EXEC && step==1 -> {
                    grabbed=supplies.indices.firstOrNull { p.distance(supplies[it])<83 &&
                        !(role==Shift.EXEC && step==1 && material(it)<piece) } ?: -1
                }
                role==Shift.EXEC -> {
                    grab(signature.first())
                    if(grabbed>=0) { ink.clear(); ink.add(signature.first()); piece=1 }
                }
                step==1 -> grab(van,106f)
                else -> grab(dropOff,108f)
            }
            Shift.PHOTO,Shift.CRANE -> grabbed=0
        }
        if(grabbed<0) remind(when(role) {
            Shift.POLICE -> if(step==1) "Start on the walker" else "Start on the glowing cone"
            Shift.DOCTOR -> "Start on the tool"
            Shift.MEDIC -> if(step==1) "Start on the gold buckle" else "Start on the stretcher"
            Shift.COURIER -> if(step==0) "Start on a parcel" else "Start on the van"
            Shift.EXEC -> if(step==2) "Start at the left end" else "Start on a supply"
            Shift.FIRE -> if(step==1) "Start on the red rim" else "Start on the brass fitting"
            else -> hint
        })
    }

    // A stationary finger still steers when the camera tracks the van.
    fun aimVan(x:Float,y:Float) {
        if(driving && held && (pointer.x!=x || pointer.y!=y)) move(Spot(x,y))
    }
    fun move(p:Spot) {
        if(!held || complete) return
        pointer=p
        if(grabbed<0) return
        when(role) {
            Shift.FIRE -> if(step==1) {
                val a=bearing(p)
                val delta=abs(atan2(sin(a-angle),cos(a-angle)))
                if(p.distance(valve) in 26f..182f && delta<1.6f) fraction+=delta/4.75f
                angle=a
                if(fraction>=1) next()
            }
            Shift.POLICE -> if(step==1) {
                if(abs(p.x-500)<107) walkerY=p.y.coerceIn(132f,443f)
                else remind("Stay on the stripes")
                if(walkerY<=150) next()
            }
            Shift.DOCTOR -> if(step==2 && p.distance(wrap)<53) {
                if(++piece==6) next()
            }
            Shift.EXEC -> if(step==2) {
                if(ink.last().distance(p)>5) ink.add(p)
                if(p.distance(signature[piece])<52 && ++piece==signature.size) next()
            }
            else -> Unit
        }
    }
    fun release(p:Spot) {
        move(p)
        if(!held || complete) return
        if(grabbed>=0) when(role) {
            Shift.FIRE -> if(step==0 && p.distance(hydrant)<83) next()
            Shift.POLICE -> if(step!=1 && p.distance(coneDrop)<82) donePart(2)
            Shift.DOCTOR -> if(step!=2) fraction=0f
            Shift.MEDIC -> when(step) {
                0 -> if(p.distance(hiker)<93) next()
                1 -> if(p.distance(Spot(strapX,438f))<64) donePart(2)
            }
            Shift.EXEC -> when(step) {
                0 -> if(p.distance(Spot(708f,236f))<110) {
                    if(material(grabbed)==required) donePart(3) else remind("Check the order on the left")
                }
                1 -> if(material(grabbed)==piece && p.distance(park[piece])<88) donePart(3)
                    else remind("Match the bright outline first")
            }
            Shift.COURIER -> when(step) {
                0 -> if(p.distance(loading)<121) {
                    if(grabbed==parcel) next() else remind("Check the number on the package")
                }
                2 -> if(p.distance(doorstep)<90) next()
            }
            Shift.PHOTO -> {
                if(fraction>=0.95f && frame.distance(bird(subject))<110) next()
                else { fraction=0f; remind("Keep the right bird in frame until green") }
            }
            Shift.CRANE -> {
                if(loaded && clear && cargo.distance(deck)<51) {
                    loaded=false; clear=false; hook=Spot(hook.x,156f); next()
                } else if(loaded) remind("Still hooked! Lower it into the outline")
                fraction=0f
            }
        }
        held=false; grabbed=-1
    }
    fun cancel() {
        held=false; grabbed=-1
        if(role!=Shift.FIRE) fraction=0f
    }

    /** Follow the road instead of cutting through the blocks. The vehicle has
     * to reach each turn before the driver can lead it round the next bend. */
    private fun drive(route:List<Spot>,at:Spot,dt:Float):Spot {
        val dest=route[piece+1]
        val origin=route[piece]
        val dx=dest.x-origin.x
        val dy=dest.y-origin.y
        val u=(((pointer.x-origin.x)*dx+(pointer.y-origin.y)*dy)/(dx*dx+dy*dy)).coerceIn(0f,1f)
        val goal=Spot(origin.x+dx*u,origin.y+dy*u)
        if(pointer.distance(goal)>143) {
            remind("Follow the bend a little closer")
            return at
        }
        val result=at.toward(goal,dt*385)
        steering=atan2(dy,dx)*180f/PI.toFloat()
        if(result.distance(dest)<38) {
            piece++
            if(piece==route.lastIndex) next()
            return dest
        }
        return result
    }

    fun tick(dt:Float) {
        clock+=dt
        noteTime-=dt
        flash=max(0f,flash-dt)
        if(complete || !held || grabbed<0) return
        when(role) {
            Shift.FIRE -> if(step==2) {
                for(i in fires.indices) {
                    if(pointer.distance(fires[i])<99) heat[i]=max(0f,heat[i]-dt*1.32f)
                }
                if(heat.all { it<=0f }) next()
            }
            Shift.DOCTOR -> if(step<2) {
                val steady=if(step==0) pointer.distance(heart)<76 else abs(scanX-crackX)<41
                fraction=(fraction+dt*(if(steady) 0.94f else -2f)).coerceIn(0f,1f)
                if(fraction>=1) next()
            }
            Shift.MEDIC -> if(step==2) trolley=drive(path,trolley,dt)
            Shift.COURIER -> if(step==1) van=drive(road,van,dt)
            Shift.PHOTO -> {
                fraction=(fraction+dt*(if(frame.distance(bird(subject))<103) 1.6f else -2.5f)).coerceIn(0f,1f)
            }
            Shift.CRANE -> {
                val dest=Spot(pointer.x.coerceIn(92f,950f),pointer.y.coerceIn(93f,376f))
                var point=hook.toward(dest,dt*478)
                if(loaded) {
                    if(point.y<188) clear=true
                    if(hook.x<506 && point.y>194) point=Spot(min(point.x,505f),point.y)
                    else if(hook.x>642 && point.y>194) point=Spot(max(point.x,643f),point.y)
                    else if(point.x in 506f..642f) point=Spot(point.x,min(point.y,187f))
                } else {
                    fraction=if(Spot(point.x,point.y+48).distance(crate)<51) fraction+dt*2.8f else 0f
                    if(fraction>=1f) { loaded=true; flash=0.35f; fraction=0f }
                }
                hook=point
            }
            else -> Unit
        }
    }
}
