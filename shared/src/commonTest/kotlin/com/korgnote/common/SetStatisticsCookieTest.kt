package com.korgnote.common

import com.korgnote.common.org.OrgSection
import com.korgnote.common.org.OrgTodoConfig
import com.korgnote.common.org.edit.CookieStyle
import com.korgnote.common.org.edit.allNodes
import com.korgnote.common.org.edit.cookieStyleOf
import com.korgnote.common.org.edit.setStatisticsCookie
import com.korgnote.common.org.edit.updateStatisticsCookies
import com.korgnote.common.org.orgHeadingOf
import com.korgnote.common.org.toOrgDocument
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SetStatisticsCookieTest {

    private val keywords = OrgTodoConfig(todo = setOf("TODO", "DOING"), done = setOf("DONE", "CANCELED"))

    /** [text] with the heading titled [title] given a cookie of [style], or none. */
    private fun set(text: String, style: CookieStyle?, title: String = "Project"): String {
        val doc = text.toOrgDocument(keywords)
        val heading = doc.allNodes().filterIsInstance<OrgSection>().first { orgHeadingOf(doc.text.substring(it.range).substringBefore('\n'), keywords).title.startsWith(title) }
        return doc.setStatisticsCookie(heading, style, keywords).text
    }

    private val children = "** DONE One\n** TODO Two\n** CANCELED Three\n"

    @Test
    fun aFractionIsAddedAtTheEndOfTheTitleAndCountedAtOnce() {
        assertEquals("* Project [2/3]\n$children", set("* Project\n$children", CookieStyle.Fraction))
    }

    @Test
    fun aPercentIsAddedCountedAtOnce() {
        assertEquals("* Project [66%]\n$children", set("* Project\n$children", CookieStyle.Percent))
    }

    @Test
    fun theOtherStyleSwitchesTheCookieInPlace() {
        assertEquals("* Project [66%] notes\n$children", set("* Project [2/3] notes\n$children", CookieStyle.Percent))
        assertEquals("* Project [2/3]\n$children", set("* Project [10%]\n$children", CookieStyle.Fraction))
    }

    @Test
    fun theSameStyleBringsAStaleCookieUpToDate() {
        assertEquals("* Project [2/3]\n$children", set("* Project [0/1]\n$children", CookieStyle.Fraction))
    }

    @Test
    fun noneRemovesTheCookieAndItsSpace() {
        assertEquals("* Project\n$children", set("* Project [2/3]\n$children", null))
        assertEquals("* Project notes\n$children", set("* Project [2/3] notes\n$children", null))
        assertEquals("* [#A] Project\n$children", set("* [#A] [2/3] Project\n$children", null, title = "[2/3] Project"))
    }

    @Test
    fun noneOnAHeadingWithoutACookieChangesNothing() {
        val text = "* Project :work:\n$children"
        assertEquals(text, set(text, null))
    }

    @Test
    fun theCookieGoesBeforeAlignedTagsWhichKeepTheirColumn() {
        val before = "* TODO Project                     :work:home:\n$children"
        val after = set(before, CookieStyle.Fraction)
        assertEquals("* TODO Project [2/3]               :work:home:\n$children", after)
        assertEquals(before.substringBefore('\n').length, after.substringBefore('\n').length)
        // And back again: the tags return to where they were.
        assertEquals(before, set(after, null))
    }

    @Test
    fun tagsAlignedWithTabsKeepTheirColumn() {
        // As Emacs aligns them when it indents with tabs: here the tags start at column 24.
        val after = set("* Project\t\t:work:\n$children", CookieStyle.Fraction)
        assertEquals("* Project [2/3]" + " ".repeat(9) + ":work:\n$children", after)
        // A single tab is alignment too: it reached column 16, and the tags are still there.
        assertEquals("* Project [66%] :work:\n$children", set("* Project\t:work:\n$children", CookieStyle.Percent))
        assertEquals("* Project [2/3]  :work:\n$children", set("* Project\t :work:\n$children", CookieStyle.Fraction))
    }

    @Test
    fun tagsOneSpaceAwayStayOneSpaceAway() {
        assertEquals("* Project [2/3] :work:\n$children", set("* Project :work:\n$children", CookieStyle.Fraction))
        assertEquals("* Project :work:\n$children", set("* Project [2/3] :work:\n$children", null))
    }

    @Test
    fun aTitleTooLongForTheGapPushesTheTagsOneSpaceAway() {
        assertEquals("* Project [2/3] :work:\n$children", set("* Project   :work:\n$children", CookieStyle.Fraction))
    }

    @Test
    fun theTagsAreStillReadAsTags() {
        val line = set("* TODO Project      :work:\n$children", CookieStyle.Percent).substringBefore('\n')
        val heading = orgHeadingOf(line, keywords)
        assertEquals("Project [66%]", heading.title)
        assertEquals(listOf("work"), heading.tags)
    }

    @Test
    fun aPriorityIsKeptFirstAndStillReadAsOne() {
        val line = set("* TODO [#A] Project\n$children", CookieStyle.Fraction).substringBefore('\n')
        assertEquals("* TODO [#A] Project [2/3]", line)
        val heading = orgHeadingOf(line, keywords)
        assertEquals("A", heading.priority?.text)
        assertEquals("Project [2/3]", heading.title)
    }

    @Test
    fun aHeadingThatIsOnlyItsKeywordOrPriorityGetsASpace() {
        assertEquals("* TODO [0/0]", set("* TODO", CookieStyle.Fraction, title = ""))
        assertEquals("* TODO", set("* TODO [0/0]", null, title = "[0/0]"))
        val line = set("* TODO [#B]", CookieStyle.Percent, title = "")
        assertEquals("* TODO [#B] [0%]", line)
        assertEquals("B", orgHeadingOf(line, keywords).priority?.text)
    }

    @Test
    fun aHeadingWithCheckboxesCountsThem() {
        val text = "* Groceries\n- [X] Milk\n- [ ] Eggs\n- [X] Bread\n- [ ] Tea\n"
        assertEquals(text.replace("* Groceries", "* Groceries [2/4]"), set(text, CookieStyle.Fraction, title = "Groceries"))
        assertEquals(text.replace("* Groceries", "* Groceries [50%]"), set(text, CookieStyle.Percent, title = "Groceries"))
    }

    @Test
    fun childTodosWinOverCheckboxes() {
        val text = "* Project\n- [X] Box\n- [X] Box\n** DONE One\n** TODO Two\n"
        assertEquals(text.replace("* Project", "* Project [1/2]"), set(text, CookieStyle.Fraction))
    }

    @Test
    fun aNestedHeadingCountsItsOwnChildrenAndLeavesTheRestAlone() {
        val text = """
            * Outer [0/9]
            ** TODO Project
            *** DONE One
            *** DONE Two
            *** TODO Three
            **** DONE Deeper, not counted
            ** DONE Sibling
        """.trimIndent() + "\n"
        val expected = text.replace("** TODO Project", "** TODO Project [2/3]")
        assertEquals(expected, set(text, CookieStyle.Fraction))
        assertEquals(text.replace("* Outer [0/9]", "* Outer [1/2]"), set(text, CookieStyle.Fraction, title = "Outer"))
    }

    @Test
    fun theCookieAddedIsTheOneOrgKeepsUpToDate() {
        val added = set("* Project\n$children", CookieStyle.Fraction)
        val ticked = added.replace("** TODO Two", "** DONE Two")
        assertEquals(ticked.replace("[2/3]", "[3/3]"), updateStatisticsCookies(ticked, keywords))
    }

    @Test
    fun theStyleIsReadFromTheLine() {
        assertEquals(CookieStyle.Fraction, cookieStyleOf("* Project [1/2] :x:"))
        assertEquals(CookieStyle.Percent, cookieStyleOf("* Project [%]"))
        assertNull(cookieStyleOf("* [#A] Project"))
    }
}
