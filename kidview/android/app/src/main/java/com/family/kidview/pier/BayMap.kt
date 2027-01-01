package com.family.kidview.pier

import java.util.PriorityQueue
import kotlin.math.*

internal enum class Place(val title: String, val activity: String, val pay: Int, val lantern: Spot, val intro: String) {
    HOME("Cedar Cabin", "My home", 0, Spot(525f, 816f), "Paint the roof, build new rooms and hang up lanterns."),
    RIDGE("Snowcap", "Ski run", 35, Spot(2870f, 350f), "Carve down the snowy trail. Ski through six flag gates to earn your pay."),
    STARS("Star Hill", "Star keeper", 40, Spot(3270f, 855f), "Watch the sky light up, then drag the gold star to the posts in order."),
    WOODS("Glow Grove", "Firefly guide", 45, Spot(184f, 1380f), "Gather five lost fireflies. Walk up to each light and track it with your lantern."),
    POST("Maple Square", "Mail carrier", 60, Spot(2740f, 1940f), "Deliver three parcels. Walk or drive to each gold marker, then drag the parcel into its box."),
    FARM("Apple Acres", "Fruit picker", 30, Spot(3420f, 1360f), "Move the basket under six falling apples. Leave the pine cones for the squirrels."),
    LAKE("Lily Lake", "Fishing", 25, Spot(250f, 3010f), "Catch a fish for the lake survey. Find all six species for your field guide."),
    FERRY("Harbor", "Tour driver", 50, Spot(2850f, 2390f), "Pick up a visitor and drive to two scenic stops. Follow the bird at each stop with the lens."),
    GARAGE("Pit Lane", "Road rally", 65, Spot(4210f, 3060f), "Drive through five checkpoints. Beat your best time or enjoy the ride. You earn coins either way."),
    BLOOM("Bloom Hill", "Gardener", 36, Spot(5870f,307f), "Water three dry beds. Come back tomorrow to tend a new crop."),
    KITE("Kite Ridge", "Photographer", 54, Spot(7410f,313f), "Photograph three mountain hares. Sneak past the watch birds so the hares stay still."),
    CLOCK("Clock Square", "Clock repair", 42, Spot(4720f,1350f), "Look for three stopped street clocks. Use the wrench to get them ticking again."),
    MOTH("Mothwood", "Moth survey", 60, Spot(7410f,1370f), "Find three rare moths with the net. Use cover or distract the watch birds with a pine cone."),
    YARD("Shipyard", "Treasure dig", 50, Spot(4670f,2350f), "Dig up three brass ship bells. Keep out of sight of the nesting birds."),
    BEACON("Beacon Beach", "Lamp lighter", 48, Spot(7370f,2380f), "Light three guiding lamps along the coast. Look for their glow at sunset.");

    // Append districts without changing the original nine save bits or street addresses.
    val east get() = ordinal >= 9
    val col get() = if(east) 3+(ordinal-9)%2 else ordinal%3
    val row get() = if(east) (ordinal-9)/2 else ordinal/3
    val point = Spot(760f + col * 1520, 600f + row * 1080)
    val door = Spot(point.x, point.y - 165)
    val badge get() = 1 shl ordinal
    val arcade get() = this == LAKE || this == FARM || this == STARS || this == RIDGE
}

internal enum class Ride(val title: String, val color: Int, val speed: Float, val lot: Place) {
    BUG("Sunbug", GOLD, 520f, Place.HOME),
    TRUCK("Berry truck", 0xf35258, 450f, Place.FARM),
    RACER("Comet", 0x16cad0, 680f, Place.GARAGE);

    val start = Spot(lot.point.x+175,lot.point.y-134)
}

internal object BayMap {
    const val WIDTH = 7600
    const val HEIGHT = 3240
    private const val TILE = 40
    private const val W = WIDTH / TILE
    private const val H = HEIGHT / TILE

    val rows = Place.entries.groupBy { it.row }.mapValues { (_,v) -> v.sortedBy { it.col } }
    fun district(p: Spot) = rows.getValue((p.y/1080).toInt().coerceIn(0,2))[(p.x/1520).toInt().coerceIn(0,4)]

    fun open(p: Spot): Boolean {
        if (p.x !in 74f..WIDTH-74f || p.y !in 96f..3090f) return false
        val place = district(p)
        val dx = p.x - place.point.x
        val dy = p.y - place.point.y
        if (abs(dx) < 158 && dy in -354f..-122f) return false
        if (place==Place.POST || place==Place.WOODS) for (r in Room.doors) {
            if (r.district==place && abs(r.entrance.x-p.x)<149 && p.y in r.entrance.y-155..r.entrance.y+12)
                return false
        }
        if (place == Place.LAKE && hypot((dx+453)/280, (dy+323)/210) < 1f) return false
        return true
    }

    fun onRoad(p: Spot): Boolean {
        val center = district(p).point
        return (p.x in 165f..WIDTH-182f && abs(p.y-center.y) < 83) ||
            (p.y in 210f..3017f && abs(p.x-(center.x+344)) < 83)
    }

    /** Pull off both lanes, including the cross street at an intersection. */
    fun parking(p: Spot, available: (Spot)->Boolean): Spot {
        val place=district(p)
        val center=place.point
        val main=Room.main(place).step
        val cross=center.x+344
        val byDoor=p.distance(main)<68
        if(!byDoor && !onRoad(p)) return p
        val xs=when {
            byDoor -> listOf(center.x+175,center.x-175)
            abs(p.x-cross)<142 -> listOf(cross-147,cross+147)
            else -> listOf(p.x)
        }
        val ys=if(abs(p.y-center.y)<133) listOf(center.y-134,center.y+134) else listOf(p.y)
        return xs.flatMap { x -> ys.map { y -> Spot(x,y) } }
            .filter { open(it) && available(it) }.minByOrNull { it.distance(p) } ?: p
    }

    private fun index(p: Spot) = (p.y/TILE).roundToInt().coerceIn(0,H-1)*W +
        (p.x/TILE).roundToInt().coerceIn(0,W-1)
    private fun point(id: Int) = Spot((id%W)*TILE.toFloat(), (id/W)*TILE.toFloat())
    private val cost = IntArray(W*H) {
        val p = point(it)
        when { !open(p) -> 0; onRoad(p) -> 1; else -> 3 }
    }
    private data class Node(val id: Int, val score: Int)

    // Taps and map trips use the same paths. Driving favours paved streets. Manual steering
    // bypasses the planner but still checks shorelines and walls.
    fun route(start: Spot, end: Spot, driving: Boolean): List<Spot> {
        fun nearest(p: Spot): Int {
            val id = index(p)
            if (cost[id] != 0) return id
            return cost.indices.asSequence().filter { cost[it] != 0 }.minBy { point(it).distance(p) }
        }
        val from = nearest(start)
        val to = nearest(end)
        val queue = PriorityQueue<Node>(compareBy { it.score })
        val dist = IntArray(cost.size) { Int.MAX_VALUE }
        val prev = IntArray(cost.size) { -1 }
        dist[from] = 0
        queue.add(Node(from,0))
        while (queue.isNotEmpty()) {
            val cur = queue.remove().id
            if (cur == to) break
            for (dy in -1..1) for (dx in -1..1) {
                if (dx == 0 && dy == 0) continue
                val next = cur + dx + dy*W
                if (next !in cost.indices || cost[next] == 0) continue
                val diagonal = dx != 0 && dy != 0
                if (diagonal && (cost[cur+dx] == 0 || cost[cur+dy*W] == 0)) continue
                val distance = dist[cur] + (if (diagonal) 14 else 10) * (if (driving) cost[next] else 1)
                if (distance >= dist[next]) continue
                dist[next] = distance
                prev[next] = cur
                val heuristic = 10 * max(abs(next%W - to%W), abs(next/W - to/W))
                queue.add(Node(next, distance + heuristic))
            }
        }
        if (dist[to] == Int.MAX_VALUE) return emptyList()
        val path = mutableListOf<Spot>()
        if (open(end)) path.add(end)
        var i = to
        var lastStep = 0
        while (i != from) {
            val step = i - prev[i]
            if (step != lastStep) path.add(point(i))
            lastStep = step
            i = prev[i]
        }
        if (path.isEmpty()) path.add(point(to))
        // A free-steered start can be just off the grid, beside a wall or the lake.
        // Join the grid first if the shortened path would cut through that obstacle.
        val next = path.last()
        val length = start.distance(next)
        if (start != point(from) && (1..(length/8).toInt()).any {
            !open(start.toward(next,it*8f))
        }) path.add(point(from))
        return path.asReversed()
    }
}
