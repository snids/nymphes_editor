package com.example.nymphes.nymphes

/**
 * Chord shapes for the Nymphes' 8 chords. The root of a chord is always the key played; each chord adds 5 notes,
 * as semitone offsets from it (-127..127), for the Nymphes' 6 voices. A note of 0 is the played note again, i.e. an
 * empty slot. (Each chord also stores a "root" value, which does nothing per the desktop editor's manual.) A shape
 * gives the intervals that make the chord; spare slots are left at 0 or filled with octave doublings.
 */
object Chords {
    class Shape(val name: String, val symbol: String, val intervals: List<Int>)

    val shapes: List<Shape> = listOf(
        Shape("Unison", "uni", emptyList()),
        Shape("Major", "", listOf(4, 7)),
        Shape("Minor", "m", listOf(3, 7)),
        Shape("Power", "5", listOf(7)),
        Shape("Octave", "oct", listOf(12)),
        Shape("Sus2", "sus2", listOf(2, 7)),
        Shape("Sus4", "sus4", listOf(5, 7)),
        Shape("Diminished", "dim", listOf(3, 6)),
        Shape("Augmented", "aug", listOf(4, 8)),
        Shape("Major 6", "6", listOf(4, 7, 9)),
        Shape("Minor 6", "m6", listOf(3, 7, 9)),
        Shape("Dominant 7", "7", listOf(4, 7, 10)),
        Shape("Major 7", "maj7", listOf(4, 7, 11)),
        Shape("Minor 7", "m7", listOf(3, 7, 10)),
        Shape("Minor maj7", "m(maj7)", listOf(3, 7, 11)),
        Shape("Half-dim 7", "m7b5", listOf(3, 6, 10)),
        Shape("Dim 7", "dim7", listOf(3, 6, 9)),
        Shape("7 sus4", "7sus4", listOf(5, 7, 10)),
        Shape("Add 9", "add9", listOf(4, 7, 14)),
        Shape("Minor add 9", "m(add9)", listOf(3, 7, 14)),
        Shape("Dominant 9", "9", listOf(4, 7, 10, 14)),
        Shape("Major 9", "maj9", listOf(4, 7, 11, 14)),
        Shape("Minor 9", "m9", listOf(3, 7, 10, 14)),
        Shape("Major 6/9", "6/9", listOf(4, 7, 9, 14)),
        Shape("Minor 11", "m11", listOf(3, 7, 10, 14, 17)),
        Shape("Quartal", "4ths", listOf(5, 10, 15)),
        Shape("Fifths", "5ths", listOf(7, 14, 21)),
    )

    /** The 5 note values for a shape. [octaves]: fill unused slots with the shape an octave up; else with 0. */
    fun voice(intervals: List<Int>, octaves: Boolean): List<Int> {
        val out = intervals.take(5).toMutableList()
        if (octaves && intervals.isNotEmpty()) {
            val pool = listOf(0) + intervals
            var k = 0
            while (out.size < 5) {
                val v = pool[k % pool.size] + 12 * (k / pool.size + 1)
                if (v <= 127) out += v else out += 0
                k++
            }
        }
        while (out.size < 5) out += 0
        return out
    }

    private val NOTE = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
    private val INTERVAL = listOf("R", "b2", "2", "b3", "3", "4", "b5", "5", "#5", "6", "b7", "7")

    /** "C", "E", ... for a semitone offset, taking the played note as C. */
    fun noteName(semi: Int) = NOTE[Math.floorMod(semi, 12)]

    /** Interval name for a semitone offset: "R", "3", "b7", with octaves as "+1" ("5+1" is a 5th an octave up). */
    fun intervalName(semi: Int): String {
        val oct = Math.floorDiv(semi, 12)
        val base = INTERVAL[Math.floorMod(semi, 12)]
        return when {
            oct == 0 -> base
            oct > 0 -> "$base+$oct"
            else -> "$base$oct"
        }
    }

    /** The shape the notes make, with the played note as root ("Minor 7", "Sus4", ...); null if none matches. */
    fun name(semis: List<Int>): String? {
        val pcs = (semis + 0).map { Math.floorMod(it, 12) }.toSet()
        if (pcs == setOf(0)) return if (semis.any { it != 0 }) "Octave" else "Unison"
        // Exact pitch-class match, preferring simpler shapes.
        shapes.firstOrNull { s -> (s.intervals + 0).map { Math.floorMod(it, 12) }.toSet() == pcs }?.let {
            return it.name
        }
        return null
    }
}
