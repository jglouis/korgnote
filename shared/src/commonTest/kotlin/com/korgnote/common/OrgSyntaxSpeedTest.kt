package com.korgnote.common

import com.korgnote.common.org.INLINE_REACH
import com.korgnote.common.org.OrgSpanKind
import com.korgnote.common.org.OrgSyntax
import com.korgnote.common.org.orgSpans
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource

/**
 * A note can hold any line, and the patterns that read headings, list items and timestamps meet
 * every one of them, in the index in the background and on the screen as it is drawn. Each of these
 * lines once took them from seconds to minutes, and with it the screen or the agenda; now each is
 * one pass along the line.
 *
 * What is tested is that the time is not quadratic, and no clock on the wall can say that alone: a
 * CI runner that was linking another module took 8 s over what takes 0.2 s here. So a line is timed
 * against an eighth of itself, on the same machine in the same moment. One pass costs 8 times the
 * eighth, a quadratic one 64 times.
 */
class OrgSyntaxSpeedTest {

    private fun inLinearTime(what: String, size: Int, work: (size: Int) -> Unit) {
        // The best of three: a pause of the machine lengthens a run, and nothing shortens one.
        fun best(n: Int) = (1..3).minOf { TimeSource.Monotonic.markNow().also { work(n) }.elapsedNow() }
        val eighth = best(size / 8)
        val whole = best(size)
        // Under the floor the clock measures its own noise, and nothing quadratic was ever that fast.
        assertTrue(whole < 50.milliseconds || whole < eighth * 24, "$what took $whole, and an eighth of it $eighth")
    }

    @Test
    fun aDescriptionTermAfterALongRunOfSpaces() {
        inLinearTime("a list item with a long run of spaces", 20_000) { assertNull(OrgSyntax.descriptionTerm.find("x${" ".repeat(it)}x")) }
        inLinearTime("the same, starting with spaces, as the editor reads it", 20_000) { assertNull(OrgSyntax.descriptionTerm.find(" [ ]${" ".repeat(it)}x")) }
        inLinearTime("a term after the spaces", 20_000) { assertNotNull(OrgSyntax.descriptionTerm.find("${" ".repeat(it)} term :: description")) }
    }

    @Test
    fun tagsAfterALongRunOfSpaces() {
        inLinearTime("a heading with a long run of spaces", 40_000) { assertNull(OrgSyntax.tags.find("Title${" ".repeat(it)}x")) }
        inLinearTime("tags after the spaces", 40_000) { assertEquals(":a:b:", OrgSyntax.tags.find("Title${" ".repeat(it)}:a:b:")?.groupValues?.get(1)) }
    }

    @Test
    fun aLineOfStampsThatNeverClose() {
        inLinearTime("a line of open stamps", 20_000) { assertNull(OrgSyntax.timestamp.find("<2024-01-01 ".repeat(it))) }
        inLinearTime("the same, one closed at the end", 20_000) {
            assertEquals("<2024-01-01 Mon>", OrgSyntax.timestamp.findAll("${"<2024-01-01 ".repeat(it)}<2024-01-01 Mon>").single().value)
        }
    }

    /**
     * Highlighting looks at each bracket of a line through a window ([INLINE_REACH]): on Android a
     * look at the whole line copied it, so a line of 20,000 brackets took half a minute to open.
     * What is far into a long line is still found.
     */
    @Test
    fun aLineOfBracketsIsHighlightedInOnePassAndWhatIsFarIntoItIsFound() {
        inLinearTime("a line of open brackets", 20_000) { orgSpans("${"[<a ".repeat(it)}\n") }
        val filler = "word ".repeat(3_000)
        val line = "$filler[[https://example.com][a link]] $filler<2026-09-25 Fri> *bold* [2/5]"
        val found = orgSpans("$line\n").map { it.kind to line.substring(it.range.first, it.range.last + 1) }
        assertTrue(OrgSpanKind.LinkDescription to "a link" in found, "$found")
        assertTrue(OrgSpanKind.Timestamp to "<2026-09-25 Fri>" in found, "$found")
        assertTrue(found.any { it.first == OrgSpanKind.Bold && "bold" in it.second }, "$found")
        assertTrue(OrgSpanKind.Statistics to "[2/5]" in found, "$found")
    }

    @Test
    fun whatThePatternsReadIsUnchanged() {
        val term = OrgSyntax.descriptionTerm.find("  Coffee beans  :: roasted")!!
        assertEquals(listOf("  ", "Coffee beans", "  ::", " "), term.groupValues.drop(1))
        assertEquals("a", OrgSyntax.descriptionTerm.find("a :: b")?.groupValues?.get(2))
        assertNull(OrgSyntax.descriptionTerm.find("no term here"))
        assertNull(OrgSyntax.descriptionTerm.find("a ::b"))

        assertEquals(":work:urgent:", OrgSyntax.tags.find("Write report   :work:urgent:")?.groupValues?.get(1))
        assertEquals(":a:", OrgSyntax.tags.find(" :a:")?.groupValues?.get(1))
        assertNull(OrgSyntax.tags.find("Ratio 3:4"))

        assertEquals(
            listOf("<2026-09-25 Fri 10:00 +1w>", "[2026-09-24 Thu]"),
            OrgSyntax.timestamp.findAll("Meet <2026-09-25 Fri 10:00 +1w> as noted [2026-09-24 Thu]").map { it.value }.toList(),
        )
        assertEquals(
            listOf("<2026-09-25 Fri>", "<2026-09-27 Sun>"),
            OrgSyntax.timestamp.findAll("<2026-09-25 Fri>--<2026-09-27 Sun>").map { it.value }.toList(),
        )
    }
}
