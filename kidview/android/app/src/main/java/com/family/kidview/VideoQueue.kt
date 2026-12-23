package com.family.kidview

/** A finite snapshot of the list the child opened. Only an explicit tap adds a recommendation. */
@ConsistentCopyVisibility
data class VideoQueue private constructor(val items: List<Video>, val index: Int) {
    val current get() = items[index]
    val next get() = items.getOrNull(index + 1)
    val previous get() = items.getOrNull(index - 1)
    val more get() = items.drop(index + 1) + items.take(index).asReversed()

    fun suggestions(recommended: List<Video>): List<Video> =
        (listOfNotNull(next) + recommended + more).filter { it.id != current.id && isVideoId(it.id) }.distinctBy { it.id }

    fun forward() = if (next != null) copy(index = index + 1) else this
    fun back() = if (previous != null) copy(index = index - 1) else this

    /** Jumping via a thumbnail puts that choice right after the current video, so Back undoes the jump. */
    fun pick(video: Video): VideoQueue {
        if (video.id == current.id || !isVideoId(video.id)) return this
        val reordered = items.toMutableList()
        val from = reordered.indexOfFirst { it.id == video.id }
        val chosen = if (from < 0) video.copy(title = video.title.take(140)) else reordered.removeAt(from)
        val position = reordered.indexOf(current) + 1
        reordered.add(position, chosen)
        return if (reordered.size > 500) start(reordered, chosen.id)!! else VideoQueue(reordered, position)
    }

    companion object {
        fun start(items: List<Video>, id: String): VideoQueue? {
            val unique = items.filter { isVideoId(it.id) }.distinctBy { it.id }
            val index = unique.indexOfFirst { it.id == id }
            if (index < 0) return null
            // Keep the activity extras bounded even for unusually large offline libraries.
            val offset = (index - 250).coerceIn(0, (unique.size - 500).coerceAtLeast(0))
            return VideoQueue(unique.drop(offset).take(500), index - offset)
        }
    }
}
