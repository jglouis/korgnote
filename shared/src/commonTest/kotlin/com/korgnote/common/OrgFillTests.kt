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

    // Expected results below are what `org-fill-paragraph' gives in Emacs 31 (`emacs -Q`) on the same text.

    @Test
    fun anItemIsFilledOnePastItsBulletWhateverSpacesFollowIt() {
        // Two or three spaces after the bullet, as a phone keyboard can leave: the lines after the
        // first went in as far as the text, blanks Emacs does not put there.
        assertEquals("-   one two three\n  four five six\n", fill("-   one two three four five six\n"))
        assertEquals("1.  [ ] one two\n   three four five\n", fill("1.  [ ] one two three four five\n"))
    }

    @Test
    fun anItemIndentedWithATabIsFilledToItsColumn() {
        // A tab is 8 columns: its lines went in 3 spaces, which ended the item in Org.
        val under = " ".repeat(10)
        assertEquals(
            "\t- one two\n${under}three four\n${under}five six\n${under}seven\n",
            fill("\t- one two three four five six seven\n"),
        )
        val deeper = " ".repeat(14)
        assertEquals(
            "\t  10.   one\n${deeper}two\n${deeper}three\n${deeper}four\n${deeper}five\n${deeper}six\n",
            fill("\t  10.   one two three four five six\n"),
        )
    }

    @Test
    fun aDescriptionTermIsNeverBroken() {
        assertEquals(
            "- a long term :: one\n  two three four\n  five\n",
            fill("- a long term :: one two three four five\n"),
        )
        // Broken in the term, its second half became a paragraph and the item lost its description.
        assertEquals("- a much longer term :: one\n  two three\n", fill("- a much longer term :: one two three\n"))
    }

    @Test
    fun aNumberedItemHasNoTermToKeepWhole() {
        // Org has descriptions in plain lists only: after a number, `::` is text like any other.
        assertEquals("1. a much longer\n   term :: one two\n   three\n", fill("1. a much longer term :: one two three\n"))
    }

    @Test
    fun aLineIsNotBrokenAfterAFullStopWithOneSpace() {
        // Emacs takes a full stop for the end of a sentence only with two spaces after it, or at
        // the end of its line: broken after `Mr.`, the next fill would put two spaces there.
        assertEquals(
            "Ask Mr. Smith about\nit e.g. tomorrow or\nlater\n",
            fill("Ask Mr. Smith about it e.g. tomorrow or later\n"),
        )
        // Only a full stop: a question mark, or a bracket after the stop, is a place to break.
        assertEquals(
            "Is it so? Yes (it\nis.) And so on and\non it goes\n",
            fill("Is it so? Yes (it is.) And so on and on it goes\n"),
        )
    }

    @Test
    fun twoSpacesAfterASentenceAreKept() {
        // Two, however many were typed; a line may be broken there.
        assertEquals(
            "It is done.  Next\ncomes the rest of\nit.  Then more.\n",
            fill("It is done.  Next comes the rest of it.   Then more.\n"),
        )
        // A sentence that ended its line gets them when the next line is joined to it.
        assertEquals("It ends.  Next one\ngoes on and on here\n", fill("It ends.\nNext one goes on and on here\n"))
    }

    @Test
    fun aTabAfterASpaceIsAsWideAsOrgHasIt() {
        // Org counts that tab as 8 to tell what is inside the item, 9 with the space, though the
        // bullet stands at column 8: a line 9 spaces in is not the item's, and keeps its own indent.
        val nine = " ".repeat(9)
        assertEquals(
            " \t- one two three\n${nine}four five six seven\n${nine}eight nine\n",
            fill(" \t- one two three\n${nine}four five six seven eight nine\n", column = 30),
        )
    }

    @Test
    fun aParagraphFurtherDownAnItemIsFilledToTheItemsText() {
        assertEquals(
            "- item\n\n    one two three\n  four five six\n  seven\n",
            fill("- item\n\n    one two three four five six seven\n"),
        )
        // Two blank lines end the item: the paragraph keeps its own indentation.
        assertEquals(
            "- item\n\n\n    one two three\n    four five six\n    seven\n",
            fill("- item\n\n\n    one two three four five six seven\n"),
        )
        // A line back at the bullet's column ends the item, and the paragraph with it.
        assertEquals(
            "- item\n\n  one two three four\n  five six\nseven eight nine ten\neleven twelve\n",
            fill("- item\n\n  one two three four five six\nseven eight nine ten eleven twelve\n"),
        )
    }

    @Test
    fun windowsLineEndsStayOnEveryLine() {
        assertEquals(
            "one two three four\r\nfive six seven eight\r\nnine\r\n* H\r\n",
            fill("one two three four five six seven eight nine\r\n* H\r\n"),
        )
        // Two lines joined: no `\r` left inside the text.
        assertEquals(
            "one two three four\r\nfive six seven\r\n",
            fill("one two three four five\r\nsix seven\r\n"),
        )
    }

    @Test
    fun noFilledLineEndsInBlanks() {
        val filled = fill("one two three four   \n  five six seven eight nine ten   \n- item one two three four five   \n")
        assertTrue(filled.lines().none { it.endsWith(" ") || it.endsWith("\t") }, filled)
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
