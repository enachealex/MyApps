package com.family.kidview

import org.junit.Assert.*
import org.junit.Test

class VideoQueueTest {
    private fun video(n: Int) = Video(n.toString().padStart(11, '0'), "Item $n", "Channel", null)
    private val videos = (1..5).map(::video)

    @Test fun opensAtChosenPositionAndStopsAtEnds() {
        val q = VideoQueue.start(videos, video(3).id)!!
        assertEquals(video(2), q.previous)
        assertEquals(video(4), q.next)
        assertEquals(q, q.back().forward())
        val last = q.forward().forward()
        assertNull(last.next)
        assertSame(last, last.forward())
        val first = q.back().back()
        assertNull(first.previous)
        assertSame(first, first.back())
    }

    @Test fun pickingAnotherThumbnailRetainsHistoryAndUnplayedItems() {
        val q = VideoQueue.start(videos, video(2).id)!!.pick(video(5))
        assertEquals(video(2), q.back().current)
        assertEquals(video(5), q.back().forward().current)
        assertEquals(video(3), q.next)
        assertEquals(listOf(3, 4, 2, 1).map(::video), q.more)
        val backToFirst = q.pick(video(1))
        assertEquals(video(5), backToFirst.previous)
        assertEquals(video(3), backToFirst.next)
    }

    @Test fun recommendationAppearsOnceAndOnlyJoinsQueueWhenTapped() {
        val q = VideoQueue.start(videos, video(5).id)!!
        val suggestions = q.suggestions(listOf(video(5), video(6), video(6), video(1)))
        assertEquals(listOf(6, 1, 4, 3, 2).map(::video), suggestions)
        assertNull(q.next)
        val tapped = q.pick(suggestions.first())
        assertEquals(video(5), tapped.previous)
        assertEquals(video(6), tapped.current)
        assertNull(tapped.next)
        assertSame(q, q.pick(video(6).copy(id = "invalid")))
    }

    @Test fun ignoresDuplicateAndInvalidIds() {
        val bad = video(1).copy(id = "invalid")
        val q = VideoQueue.start(listOf(video(1), video(1), bad), video(1).id)!!
        assertTrue(q.more.isEmpty())
        assertNull(q.next)
        assertNull(q.previous)
        assertNull(VideoQueue.start(listOf(bad), bad.id))
        assertNull(VideoQueue.start(emptyList(), video(1).id))
    }

    @Test fun largeLibraryKeepsSelectionInBoundedWindow() {
        val q = VideoQueue.start((1..2000).map(::video), video(1999).id)!!
        assertEquals(500, q.items.size)
        assertEquals(video(1998), q.previous)
        assertEquals(video(2000), q.next)
    }
}
