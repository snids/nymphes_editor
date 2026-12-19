package com.example.nymphes

import com.example.nymphes.nymphes.Chords
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChordsTest {
    @Test
    fun voicing() {
        assertEquals(listOf(4, 7, 12, 16, 19), Chords.voice(listOf(4, 7), octaves = true))
        assertEquals(listOf(4, 7, 0, 0, 0), Chords.voice(listOf(4, 7), octaves = false))
        assertEquals(listOf(3, 7, 10, 14, 17), Chords.voice(listOf(3, 7, 10, 14, 17), octaves = true))
        for (s in Chords.shapes) {
            val v = Chords.voice(s.intervals, true)
            assertEquals(5, v.size)
            assert(v.all { it in -127..127 })
        }
    }

    @Test
    fun naming() {
        assertEquals("Major", Chords.name(listOf(4, 7, 12, 16, 19)))
        assertEquals("Minor 7", Chords.name(listOf(3, 7, 10, 0, 0)))
        assertEquals("Unison", Chords.name(listOf(0, 0, 0, 0, 0)))
        assertEquals("Octave", Chords.name(listOf(12, -12, 0, 24, 0)))
        assertNull(Chords.name(listOf(1, 2, 0, 0, 0)))
        // every shape names itself, whichever fill
        assertEquals("Unison", Chords.name(Chords.voice(emptyList(), true)))
        for (s in Chords.shapes) {
            if ((s.intervals + 0).all { Math.floorMod(it, 12) == 0 }) continue   // Unison / Octave: checked above
            val n = Chords.name(Chords.voice(s.intervals, true))
            val first = Chords.shapes.first { t -> (t.intervals + 0).map { Math.floorMod(it, 12) }.toSet() == (s.intervals + 0).map { Math.floorMod(it, 12) }.toSet() }
            assertEquals(first.name, n)
        }
    }

    @Test
    fun noteNames() {
        assertEquals("E", Chords.noteName(4))
        assertEquals("A#", Chords.noteName(-2))
        assertEquals("5+1", Chords.intervalName(19))
        assertEquals("b7-1", Chords.intervalName(-2))
        assertEquals("R", Chords.intervalName(0))
    }
}
