package com.archimede.drivevideo.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryTest {
    private val a = VideoEntry("u:a", "Alpha.mp4", "", 10, 1)
    private val b = VideoEntry("u:b", "beta.mkv", "", 30, 3)
    private val all = listOf(b, a)

    private fun select(q: String = "", f: LibraryFilter = LibraryFilter.ALL, s: SortOrder = SortOrder.NAME) =
        Library.select(all, q, f, s, setOf("u:b"), listOf("u:a", "u:gone"), listOf("u:b", "u:a"))

    @Test fun sortFilterSearch() {
        assertEquals(listOf(a, b), select())
        assertEquals(listOf(b, a), select(s = SortOrder.SIZE))
        assertEquals(listOf(b), select(f = LibraryFilter.FAVORITES))
        assertEquals(listOf(a), select(f = LibraryFilter.HISTORY))
        assertEquals(listOf(b, a), select(f = LibraryFilter.PLAYLIST))
        assertEquals(listOf(b), select(q = " BET "))
    }

    @Test fun detection() {
        assertTrue(Library.isVideo("x.MKV", null))
        assertTrue(Library.isVideo("x", "video/mp4"))
        assertFalse(Library.isVideo("x.txt", "text/plain"))
        assertTrue(Library.isSubtitleFor("Film.it.srt", "film.mkv"))
        assertFalse(Library.isSubtitleFor("film 2.srt", "film.mkv"))
    }

    @Test fun resumeAndHistory() {
        assertNull(ResumePolicy.offer(5_000, 100_000))
        assertNull(ResumePolicy.offer(95_000, 100_000))
        assertEquals(50_000L, ResumePolicy.offer(50_000, 100_000))
        assertEquals(listOf("b", "a"), History.add(listOf("a", "b"), "b"))
        assertEquals(0.5f, nextSpeed(2f))
        assertEquals("1:01:05", formatTime(3_665_000))
    }
}
