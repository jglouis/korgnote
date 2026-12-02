package com.korgnote.app.ui

import com.korgnote.common.org.orgElements
import com.korgnote.common.org.subtreeEnd
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A heading's frame holds its whole subtree, though the note is a list and each element its own
 * item: every element draws its piece of each frame around it.
 */
class ElementFramesTest {
    private val elements = "* A\n** B\n*** C\n** D\n* E\n".orgElements()

    /** Each element's frames as `level:Part`, outermost first, the headings by their titles. */
    private fun frames(folded: Set<String> = emptySet()): Map<String, String> {
        val hidden = BooleanArray(elements.size)
        for ((index, element) in elements.withIndex()) {
            if (element.title in folded) for (i in index + 1 until elements.subtreeEnd(index)) hidden[i] = true
        }
        return elements.zip(elementFrames(elements, hidden))
            .filter { (element, _) -> !element.isPreamble }
            .associate { (element, segments) -> element.title to segments.joinToString(" ") { "${it.level}:${it.part}" } }
    }

    @Test
    fun aHeadingOpensItsFrameAndTheLastUnderItClosesIt() {
        assertEquals(
            mapOf(
                "A" to "1:Top",
                "B" to "1:Middle 2:Top",
                // The last under B, not under A, which goes on to D.
                "C" to "1:Middle 2:Bottom 3:Whole",
                "D" to "1:Bottom 2:Whole",
                "E" to "1:Whole",
            ),
            frames(),
        )
    }

    @Test
    fun aFoldedHeadingClosesItsOwnFrame() {
        assertEquals("1:Middle 2:Whole", frames(folded = setOf("B"))["B"])
        assertEquals("1:Whole", frames(folded = setOf("A"))["A"])
    }

    /** With the last child folded away, the one before it is where the parent ends. */
    @Test
    fun aFrameEndsOnTheLastElementThatShows() {
        val note = "* A\n** B\n*** C\n".orgElements()
        val hidden = BooleanArray(note.size).also { it[note.indexOfFirst { e -> e.title == "C" }] = true }
        val b = elementFrames(note, hidden)[note.indexOfFirst { it.title == "B" }]
        assertEquals("1:Bottom 2:Whole", b.joinToString(" ") { "${it.level}:${it.part}" })
    }

    @Test
    fun onlyItsOwnFrameIsMarkedItsOwn() {
        val c = elementFrames(elements, BooleanArray(elements.size))[elements.indexOfFirst { it.title == "C" }]
        assertEquals(listOf(false, false, true), c.map { it.own })
    }
}
