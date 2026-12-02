package com.korgnote.common

import com.korgnote.common.org.OrgSettings
import com.korgnote.common.org.fillChangedOrgText
import com.korgnote.common.org.toOrgDocument
import com.korgnote.common.org.toOrgString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** `auto-fill-mode` on what the app writes: only what was touched, and only into lines Org reads the same. */
class OrgFillTests {

    private fun fill(after: String, before: String = "", column: Int = 20) = fillChangedOrgText(before, after, column)

    @Test
    fun aLongParagraphIsFilled() {
        assertEquals(
            "one two three four\nfive six seven eight\nnine\n",
            fill("one two three four five six seven eight nine\n"),
        )
    }

    @Test
    fun aParagraphIsFilledWithItsIndentation() {
        assertEquals(
            "  one two three four\n  five six seven\n",
            fill("  one two three four five six seven\n"),
        )
    }

    @Test
    fun shortLinesAreLeftAsTheyAre() {
        val poem = "roses are red\nviolets\nare blue\n"
        assertEquals(poem, fill(poem))
    }

    @Test
    fun aChangedParagraphWithALongLineIsFilledWhole() {
        assertEquals(
            "one two three four\nfive six seven\n",
            fill("one two three four five\nsix seven\n", before = "one two\nsix seven\n"),
        )
    }

    @Test
    fun whatWasNotTouchedStaysLongerThanTheColumn() {
        val kept = "a paragraph Emacs never filled, far past the column\n"
        val before = "* Heading\n$kept"
        val after = "* Heading\n${kept}\nand a new one written here today\n"
        assertEquals("* Heading\n${kept}\nand a new one\nwritten here today\n", fill(after, before))
    }

    @Test
    fun aListItemIsFilledUnderItsText() {
        assertEquals(
            "- [ ] one two three\n  four five six\n  seven\n- next\n",
            fill("- [ ] one two three four five six seven\n- next\n"),
        )
        assertEquals(
            "  10. one two three\n      four five six\n",
            fill("  10. one two three four five six\n"),
        )
    }

    @Test
    fun aFootnoteIsFilled() {
        assertEquals("[fn:1] one two three\nfour five six\n", fill("[fn:1] one two three four five six\n"))
    }

    @Test
    fun whatIsNotRunningTextIsNeverFilled() {
        val text = """
            * TODO a heading that runs on well past the column
            SCHEDULED: <2026-12-02 Wed> DEADLINE: <2026-12-09 Wed>
            :PROPERTIES:
            :ID:       a-long-identifier-past-the-column
            :END:
            #+begin_src kotlin
            val x = listOf(one, two, three, four, five, six)
            #+end_src
            | a table cell past the column | b |
            #+TITLE: a keyword line past the column
            # a comment line past the column, as written
            : fixed width text past the column, as written
            #+BEGIN: clocktable :scope file :maxlevel 2
            a dynamic block's contents past the column
            #+END:
            \begin{equation}
            x = a + b + c + d + e + f + g + h
            \end{equation}

        """.trimIndent()
        assertEquals(text, fill(text))
    }

    @Test
    fun anUnterminatedDrawerEndsAtTheNextHeading() {
        assertEquals(
            ":LOGBOOK:\n- a line that is far too long\n* Next\none two three four\nfive\n",
            fill(":LOGBOOK:\n- a line that is far too long\n* Next\none two three four five\n"),
        )
    }

    @Test
    fun linksAndTimeStampsAreNeverBroken() {
        assertEquals(
            "see\n[[https://example.org][the example site]]\non\n<2026-12-02 Wed 10:00>\nok\n",
            fill("see [[https://example.org][the example site]] on <2026-12-02 Wed 10:00> ok\n"),
        )
    }

    @Test
    fun aForcedLineBreakStays() {
        assertEquals(
            "one two three four\nfive \\\\\nsix seven\n",
            fill("one two three four five \\\\\nsix seven\n"),
        )
    }

    @Test
    fun noLineIsMadeToStartSomethingElse() {
        // Broken before "-" or "*", the next line would be a list item or a heading.
        assertEquals("one two three fourr -\nfive\n", fill("one two three fourr - five\n"))
        assertEquals("one two three fourr *\nfive\n", fill("one two three fourr * five\n"))
        assertEquals("aaaa bbbb cccc dddd #+eeee\n", fill("aaaa bbbb cccc dddd #+eeee\n"))
    }

    @Test
    fun aWordLongerThanTheColumnStaysWhole() {
        assertEquals("go\nhttps://example.org/a/very/long/path\nnow\n", fill("go https://example.org/a/very/long/path now\n"))
    }

    @Test
    fun fillingChangesTheLinesButNotWhatOrgReads() {
        val text = """
            * TODO A heading
            A paragraph that runs on and on, well past any column anyone would fill to.

            - an item that runs on and on, well past any column anyone would fill to
              - a nested item, long enough to be filled as well, at its own indentation
            - [X] a checked item that also runs long enough to be filled, and then some

            [fn:1] A footnote that runs on and on, well past the column it is filled to.
        """.trimIndent() + "\n"
        val filled = fill(text, column = 30)
        assertEquals(readable(text), readable(filled))
        assertTrue(filled.lines().all { it.length <= 30 }, filled)
    }

    private fun readable(text: String) = text.toOrgDocument().children.joinToString("\n") { it.toOrgString() }
        .replace(Regex("\\s+"), " ")

    @Test
    fun theSettingFillsOnlyWhenOn() {
        val long = "one two three four five six seven eight nine ten eleven twelve thirteen fourteen fifteen sixteen\n"
        assertEquals(long, OrgSettings().filled("", long))
        assertEquals(
            "one two three four five six seven eight nine ten eleven twelve\nthirteen fourteen fifteen sixteen\n",
            OrgSettings(autoFill = true).filled("", long),
        )
    }
}
