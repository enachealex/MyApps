package com.family.kidview.pier

import kotlin.math.*
import kotlin.random.Random

/** Mini-games freeze with the rest of the world. No penalties or countdowns. */
internal class BayRound(val place: Place, seed: Int, val angler:Citizen?=null) {
    init { require(place.arcade) }
    private val random = Random(seed)
    val species = random.nextInt(fishNames.size)
    val sequence = List(4) { random.nextInt(4) }
    val count = when (place) {
        Place.STARS -> sequence.size
        Place.LAKE -> 3
        else -> 6
    }
    var score = 0
        private set
    val won get() = score == count
    var paid = false
        private set
    fun redeem() { check(won && !paid); paid = true }
    var time = 0f
        private set
    var progress = 0f
        private set
    var across=0.5f
        private set
    private var goal=0.5f
    private var velocity=0f
    var gripping=false
        private set
    var tension=0f
        private set
    var reeled=0f
        private set
    var hooked=false
        private set
    var obstacle = random.nextInt(3)
        private set
    private var turn = 0
    val cone get() = place == Place.FARM && turn % 4 == 2
    private var checked = false
    private var flash = -1
    private var until = 0f
    private var playback = 0f
    val showing get() = place == Place.STARS && playback < sequence.size + 0.2f
    val light get() = when {
        showing && playback >= 0 && playback % 1 < 0.75f -> sequence.getOrNull(playback.toInt()) ?: -1
        !showing && time < until -> flash
        else -> -1
    }
    val hook get()=if(partnerTurn) fishX else across
    val fishX get()=0.5f+0.31f*sin(time*1.04f+species)
    val fishY get()=241f-27f*score-reeled*24f+sin(time*3.2f)*8
    val partnerTurn get()=place==Place.LAKE && angler!=null && score==1
    private val interval get() = if (place == Place.RIDGE) 1.5f else 1.65f
    val hint get() = when {
        won -> "Great work!"
        partnerTurn -> "${angler!!.name} is reeling it in!"
        place==Place.LAKE && !hooked -> "Drag the float over the fish and hold for a bite"
        place==Place.LAKE && tension>0.75f -> "Lift your finger to loosen the line!"
        place == Place.STARS && showing -> "Watch the stars"
        place == Place.STARS -> "Drag the gold star to each post in order"
        place == Place.RIDGE -> "Drag to carve between the flags"
        place == Place.FARM -> "Drag your basket • Dodge pine cones"
        else -> "Follow the fish to reel in • Let go on red"
    }

    fun step(dt: Float) {
        if (won) return
        time += dt
        if(place!=Place.STARS) {
            val top=if(place==Place.RIDGE) 1.22f else 1.85f
            val desired=((goal-across)*10).coerceIn(-top,top)
            velocity+=(desired-velocity)*(1-exp(-dt*if(place==Place.RIDGE) 9f else 14f))
            across=(across+velocity*dt).coerceIn(0.06f,0.94f)
        }
        if(place==Place.LAKE) {
            val near=abs(hook-fishX)<0.154f
            if(partnerTurn) {
                reeled+=dt*0.64f
                tension=max(0f,tension-dt)
            } else if(gripping) {
                if(!hooked) {
                    reeled=if(near) reeled+dt*2.6f else 0f
                    if(reeled>=1) { hooked=true;reeled=0f }
                } else {
                    tension+=dt*(if(near) 0.47f else 0.88f)
                    if(near) reeled+=dt*0.85f
                    if(tension>=1f) {
                        tension=0.36f
                        reeled=0f
                        hooked=false
                        gripping=false
                    }
                }
            } else tension=max(0f,tension-dt*1.36f)
            if(reeled>=1) {
                score++
                reeled=0f
            }
            return
        }
        if (showing) playback += dt
        if (place != Place.RIDGE && place != Place.FARM) return
        progress += dt/interval
        if (!checked && progress >= 0.8f) {
            checked = true
            if (gripping && abs(across-(obstacle+0.5f)/3)<0.137f) {
                if (cone) score = max(0, score-1) else score++
            }
        }
        if (progress >= 1f) {
            checked = false
            progress -= 1f
            turn++
            obstacle = (obstacle + random.nextInt(1,3))%3
        }
    }

    fun drag(x:Float) {
        if(won || partnerTurn || place==Place.STARS) return
        gripping=true
        goal=x.coerceIn(0.06f,0.94f)
    }
    fun letGo() { gripping=false }

    fun tap(x: Float) {
        if (won || showing || partnerTurn) return
        val fraction = x.coerceIn(0f,0.999f)
        when (place) {
            Place.STARS -> {
                flash = (fraction*4).toInt()
                until = time+0.28f
                if (flash == sequence[score]) score++
                else {
                    score = 0
                    playback = -0.3f
                }
            }
            else -> Unit
        }
    }
}
