package com.family.kidview.pier

import kotlin.math.*

internal data class Spot(val x: Float, val y: Float) {
    fun distance(p: Spot) = hypot(x - p.x, y - p.y)
    fun toward(p: Spot, step: Float): Spot {
        val d = distance(p)
        if (d <= step || d == 0f) return p
        return Spot(x + step * (p.x - x) / d, y + step * (p.y - y) / d)
    }
}

internal enum class Prop(val label: String) {
    POPCORN("Popcorn"), REEL("Film reel"), STAR("Star light");
    val bit get() = 1 shl ordinal
}

internal enum class Cue { PEARL, PICKUP, DELIVERY, BUMP, KICK }

internal class Gull(val home: Spot, private val phase: Float) {
    var pos = home
    var lookingLeft = false
    var alert = 0f
    var fooled = 0f
    val radius = 126f

    fun patrol(time: Float, dt: Float, player: Spot, visible: Boolean): Boolean {
        fooled = (fooled - dt).coerceAtLeast(0f)
        val spotted = visible && fooled == 0f && pos.distance(player) < radius
        val a = time * 0.78f + phase
        val target = if (spotted) player else Spot(home.x + 114 * cos(a), home.y + 64 * sin(a))
        val next = pos.toward(target, dt * if (spotted) 112 else 96)
        lookingLeft = next.x < pos.x
        pos = next
        if (!spotted && alert > 0f) fooled = 1.8f
        alert = if (spotted) alert + dt else 0f
        if (alert < 0.85f || pos.distance(player) > 66) return false
        alert = 0f
        fooled = 3f
        return true
    }
}

/** World coordinates are independent of screen size. Only durable progress goes in the save. */
internal class PierGame(save: String? = null) {
    companion object {
        val stage = Spot(720f, 521f)
        private val start = Spot(720f, 610f)
        private val stalls = listOf(Spot(245f, 324f), Spot(990f, 784f), Spot(1190f, 316f))
        val pearls = listOf(
            Spot(560f, 570f), Spot(425f, 423f), Spot(195f, 590f),
            Spot(340f, 805f), Spot(648f, 800f), Spot(862f, 705f),
            Spot(1235f, 623f), Spot(977f, 375f), Spot(693f, 208f)
        )
        const val ALL = 7
        private const val PEARLS = 511
        private const val GRAVITY = 465f
    }

    private val saved = save?.split(',')?.takeIf { it.size == 7 }?.mapNotNull(String::toIntOrNull)
        ?.takeIf { it.size == 7 }
    var night = saved?.get(0)?.coerceIn(1, 9999) ?: 1
        private set
    var delivered = saved?.get(1)?.and(ALL) ?: 0
        private set
    var worn = saved?.get(2)?.let { Prop.entries.getOrNull(it) }?.takeUnless { has(it) }
        private set
    var collected = saved?.get(3)?.and(PEARLS) ?: 0
        private set
    var player = saved?.let { onSand(Spot(it[4].toFloat(), it[5].toFloat())) } ?: start
        private set
    val complete get() = delivered == ALL
    val pearlCount get() = collected.countOneBits()
    val gulls = stalls.mapIndexed { i, spot -> Gull(spot, 1.2f + 2f * i) }
    var time = 0f
        private set
    var walking = false
        private set
    var facing = 1f
        private set
    var goal: Spot? = null
        private set
    var stride = 0f
        private set
    var shield = 0f
        private set
    private val initialBall = Spot(864f, 600f)
    var ball = initialBall
        private set
    var roll = 0f
        private set
    private var vx = 0f
    private var vy = 0f
    private var verticalSpeed = 0f
    var height = 0f
        private set
    var bounces = 0
        private set
    var record = saved?.get(6)?.coerceAtLeast(0) ?: 0
        private set
    val ballCenter get() = Spot(ball.x, ball.y - 24 - height)
    var turtle = Spot(player.x - 82, player.y)
        private set
    val hasBuddy get() = record >= 3
    var message = ""
        private set
    var messageTime = 0f
        private set
    var cue: ((Cue) -> Unit)? = null

    fun snapshot() = listOf(night, delivered, worn?.ordinal ?: -1, collected,
        player.x.roundToInt(), player.y.roundToInt(), record).joinToString(",")

    fun has(prop: Prop) = delivered and prop.bit != 0
    fun found(i: Int) = collected and (1 shl i) != 0
    fun location(prop: Prop) = stalls[(prop.ordinal + night - 1) % stalls.size]
    fun stop() { goal = null; walking = false }
    fun land() {
        stop()
        player=Spot(267f,quayFerry.post.y)
        turtle=Spot(player.x-82,player.y)
    }
    fun goTo(spot: Spot) { goal = onSand(spot) }
    fun steer(dx: Float, dy: Float) {
        val length = hypot(dx, dy)
        if (length == 0f) stop()
        else goTo(Spot(player.x + dx / length * 80, player.y + dy / length * 80))
    }

    /** A tap anywhere on a large sprite counts, not only at its feet. */
    fun tap(p: Spot) {
        if (p.distance(ballCenter) < 49f) {
            stop()
            // A new volley starts on the ground. Rebounds count on the way down.
            if (verticalSpeed <= 0f) {
                bounces++
                // Cap the apex even when successive taps land high in the air.
                verticalSpeed = min(300f, sqrt(2 * GRAVITY * (132f - height).coerceAtLeast(0f)))
                vx = 0f
                vy = 0f
                if (bounces > record) {
                    record = bounces
                    if (record == 3) {
                        turtle = Spot(player.x-85, player.y)
                        say("A turtle wants to join you!")
                    }
                    cue?.invoke(Cue.PEARL)
                } else cue?.invoke(Cue.KICK)
            }
            return
        }
        val atCinema = p.x in 585f..855f && p.y in 286f..543f
        if (worn != null && atCinema) return goTo(stage)
        if (worn == null) {
            for (prop in Prop.entries) {
                if (has(prop)) continue
                val pos = location(prop)
                val poster = Spot(660f + prop.ordinal * 60, 390f)
                if (p.distance(Spot(pos.x, pos.y-26)) < 58 || p.distance(poster) <= 30)
                    return goTo(pos)
            }
        }
        if (p.distance(Spot(player.x,player.y-30)) <= 50) stop() else goTo(p)
    }

    fun nextNight() {
        if (!complete) return
        night = night % 9999 + 1
        delivered = 0
        collected = 0
        player = start
        turtle = Spot(start.x-82, start.y)
        ball = initialBall
        height = 0f
        vx = 0f
        vy = 0f
        verticalSpeed = 0f
        bounces = 0
        stop()
        say("Night $night • Find the new hiding spots!")
    }

    private fun say(text: String) {
        message = text
        messageTime = 2.2f
    }

    // Inset the walkable area from the surf, including the four rounded headlands.
    private fun onSand(p: Spot): Spot {
        val point = Spot(p.x.coerceIn(116f, 1324f), p.y.coerceIn(132f, 868f))
        val corner = Spot(point.x.coerceIn(268f, 1172f), point.y.coerceIn(284f, 716f))
        return corner.toward(point, 152f)
    }

    fun step(dt: Float) {
        time += dt
        shield = (shield - dt).coerceAtLeast(0f)
        messageTime = (messageTime - dt).coerceAtLeast(0f)
        val old = player
        goal?.let { target ->
            val speed = if (worn == Prop.REEL) 263f else 188f
            player = old.toward(target, dt * speed)
            if (player == target) goal = null
        }
        walking = old != player
        stride += old.distance(player) * 0.095f
        if (old.x != player.x) facing = sign(player.x - old.x)
        if (hasBuddy && player.distance(turtle) > 82f) {
            turtle = turtle.toward(player, 225f * dt)
        }
        moveBall(dt)

        for (gull in gulls) {
            if (gull.patrol(time, dt, player, walking && shield <= 0f)) {
                shield = 2.6f
                stop()
                player = player.toward(stage, 135f)
                say("Whoops! Stop to hide from gulls")
                cue?.invoke(Cue.BUMP)
            }
        }
        for ((i, p) in pearls.withIndex()) {
            if (!found(i) && p.distance(player) <= 42) {
                collected = collected or (1 shl i)
                if (pearlCount == pearls.size) say("You earned a pearl crown!")
                cue?.invoke(Cue.PEARL)
            }
        }
        val cargo = worn
        if (cargo == null) {
            for (prop in Prop.entries) {
                if (has(prop) || location(prop).distance(player) >= 50f) continue
                worn = prop
                stop()
                shield = 1.1f
                say(if (prop == Prop.REEL) "Roll back to the pier!" else "Take it to the movie screen!")
                cue?.invoke(Cue.PICKUP)
                break
            }
        }
    }

    val ready get()=worn!=null && player.distance(stage)<79f && !walking && goal==null
    fun deliver() {
        if(!ready) return
        val cargo=worn ?: return
        delivered=delivered or cargo.bit
        worn=null
        stop()
        say(cargo.label+" delivered!")
        cue?.invoke(Cue.DELIVERY)
    }

    private fun moveBall(dt: Float) {
        if (bounces > 0) {
            verticalSpeed -= GRAVITY * dt
            height = (height + verticalSpeed * dt).coerceAtLeast(0f)
            roll += dt * 4
            if (height == 0f) {
                if (bounces != 3 || messageTime <= 0) say("$bounces taps   •   Best $record")
                bounces = 0
                verticalSpeed = 0f
            }
            return
        }
        val d = player.distance(ball)
        if (walking && d < 53f && hypot(vx, vy) < 180f) {
            vx = if (d > 1) (ball.x - player.x) * 420 / d else 420f
            vy = if (d > 1) (ball.y - player.y) * 420 / d else 0f
            cue?.invoke(Cue.KICK)
        }
        if (abs(vx) + abs(vy) < 1f) return
        val next = Spot(ball.x + vx * dt, ball.y + vy * dt)
        ball = onSand(next)
        if (ball.x != next.x) vx *= -0.85f
        if (ball.y != next.y) vy *= -0.85f
        roll += vx * dt / 26
        vx *= 1 - dt * 1.25f
        vy *= 1 - dt * 1.25f
        for (gull in gulls) if (ball.distance(gull.pos) < 64) gull.fooled = 3f
    }
}
