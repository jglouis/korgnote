package com.korgnote.common

import com.korgnote.common.org.OrgPriority
import com.korgnote.common.org.OrgSettings
import com.korgnote.common.org.agenda.agendaOptions
import com.korgnote.common.org.agenda.AgendaIndex
import com.korgnote.common.org.agenda.AgendaKind
import com.korgnote.common.org.agenda.AgendaOccurrence
import com.korgnote.common.org.agenda.AgendaOptions
import com.korgnote.common.org.agenda.DaySpan
import com.korgnote.common.org.agenda.agendaEntries
import com.korgnote.common.org.agenda.occurrences
import com.korgnote.common.org.agenda.parseOrgTimestamp
import com.korgnote.common.org.agenda.LARGEST_DURATION_AMOUNT
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The agenda engine (T16): each expansion rule in `docs/07-calendar-agenda.md`, over small
 * corpora with "today" pinned to Wednesday 23 September 2026.
 */
class AgendaTests {
    private val today = LocalDate(2026, 9, 23)
    private val options = AgendaOptions(today = today)

    private fun day(d: Int, month: Int = 9) = LocalDate(2026, month, d)

    private fun occurrences(
        text: String,
        from: LocalDate = day(1),
        to: LocalDate = day(30),
        options: AgendaOptions = this.options,
    ): List<AgendaOccurrence> = agendaEntries(mapOf("notes.org" to text)).occurrences(from, to, options)

    private fun List<AgendaOccurrence>.dates() = map { it.date }

    // --- org-agenda-skip-deadline-prewarning-if-scheduled ---

    private val skipping = options.copy(skipDeadlinePrewarningIfScheduled = true)

    @Test
    fun aScheduledEntryIsNotWarnedOfAheadOfItsDeadline() {
        val text = "* TODO Tax return\nSCHEDULED: <2026-09-25 Fri> DEADLINE: <2026-09-30 Wed>\n"
        val asOrgShips = occurrences(text)
        assertEquals(7, asOrgShips.count { it.daysUntilDeadline != null && it.daysUntilDeadline != 0 }, "a warning a day, from today")

        val found = occurrences(text, options = skipping)
        assertEquals(listOf(day(25), day(30)), found.dates())
        assertEquals(listOf(AgendaKind.Scheduled, AgendaKind.Deadline), found.map { it.entry.kind })
        assertEquals(0, found.last().daysUntilDeadline, "the deadline is still on its day")
    }

    @Test
    fun anEntryThatIsNotScheduledIsStillWarnedOf() {
        val text = "* TODO Tax return\nDEADLINE: <2026-09-30 Wed>\n* TODO Other\nSCHEDULED: <2026-09-25 Fri>\n"
        val found = occurrences(text, options = skipping).filter { it.entry.title == "Tax return" }
        assertEquals((23..30).map { day(it) }, found.dates())
    }

    /** With `t`, Org sets the warning to none, whatever the deadline asks for itself. */
    @Test
    fun aWarningPeriodOfItsOwnDoesNotBringTheWarningBack() {
        val text = "* TODO Tax return\nSCHEDULED: <2026-09-25 Fri>\nDEADLINE: <2026-09-30 Wed -3d>\n"
        assertEquals(listOf(day(25), day(30)), occurrences(text, options = skipping).dates())
    }

    @Test
    fun aMissedDeadlineIsStillOnTodayThoughScheduled() {
        val text = "* TODO Tax return\nSCHEDULED: <2026-09-10 Thu> DEADLINE: <2026-09-20 Sun>\n"
        val late = occurrences(text, options = skipping).filter { it.entry.kind == AgendaKind.Deadline && it.isCarriedOver }
        assertEquals(listOf(today), late.dates())
        assertEquals(-3, late.single().daysUntilDeadline)
    }

    /** An inactive `SCHEDULED` shows nowhere: without the warning the entry would be out of sight until due. */
    @Test
    fun anInactiveScheduledDateDoesNotCount() {
        val text = "* TODO Tax return\nSCHEDULED: [2026-09-25 Fri] DEADLINE: <2026-09-30 Wed>\n"
        assertEquals((23..30).map { day(it) }, occurrences(text, options = skipping).dates())
    }

    /** Scheduled is the heading's own: another heading's, in the same note, changes nothing. */
    @Test
    fun onlyTheHeadingsOwnScheduledDateCounts() {
        val text = "* TODO Parent\nSCHEDULED: <2026-09-25 Fri>\n** TODO Child\nDEADLINE: <2026-09-30 Wed>\n"
        val child = occurrences(text, options = skipping).filter { it.entry.title == "Child" }
        assertEquals((23..30).map { day(it) }, child.dates())
    }

    @Test
    fun theOrgSettingsAreTheAgendasOptions() {
        val options = OrgSettings(deadlineWarningDays = 2, skipDeadlinePrewarningIfScheduled = true).agendaOptions(today)
        assertEquals(AgendaOptions(today = today, deadlineWarningDays = 2, skipDeadlinePrewarningIfScheduled = true), options)
        val found = occurrences("* TODO Tax return\nDEADLINE: <2026-09-30 Wed>\n", options = options)
        assertEquals(listOf(day(28), day(29), day(30)), found.dates())
        assertEquals(listOf(day(30)), occurrences("* TODO Tax return\nDEADLINE: <2026-09-30 Wed>\n", options = options.copy(deadlineWarningDays = 0)).dates())
    }

    // --- Scheduled ---

    @Test
    fun aScheduledDateIsOneOccurrence() {
        val found = occurrences("* TODO Write report\nSCHEDULED: <2026-09-25 Fri>\n")
        assertEquals(listOf(day(25)), found.dates())
        val entry = found.single().entry
        assertEquals(AgendaKind.Scheduled, entry.kind)
        assertEquals("Write report", entry.title)
        assertEquals("TODO", entry.todo)
    }

    @Test
    fun anUnfinishedPastScheduledItemIsCarriedToToday() {
        val text = "* TODO Call the bank\nSCHEDULED: <2026-09-18 Fri>\n"
        val found = occurrences(text)
        assertEquals(listOf(day(18), today), found.dates())
        assertEquals(listOf(false, true), found.map { it.isCarriedOver })
        assertEquals(null, found.last().time)
    }

    @Test
    fun carryingOverIsAnOption() {
        val found = occurrences("* TODO Call the bank\nSCHEDULED: <2026-09-18 Fri>\n", options = options.copy(carryOver = false))
        assertEquals(listOf(day(18)), found.dates())
    }

    @Test
    fun aFinishedScheduledItemStaysOnItsDate() {
        assertEquals(listOf(day(18)), occurrences("* DONE Call the bank\nSCHEDULED: <2026-09-18 Fri>\n").dates())
    }

    @Test
    fun aHeadingWithoutAKeywordIsStillCarried() {
        // Nothing marks it done, so, as in Org, it is still in front of you.
        val found = occurrences("* Dentist\nSCHEDULED: <2026-09-18 Fri>\n")
        assertEquals(listOf(day(18), today), found.dates())
    }

    @Test
    fun aScheduledDelayHoldsTheEntryBack() {
        val found = occurrences("* TODO Follow up\nSCHEDULED: <2026-09-24 Thu -2d>\n")
        assertEquals(listOf(day(26)), found.dates())
    }

    // --- Deadlines ---

    @Test
    fun aDeadlineWarnsForFourteenDaysByDefault() {
        val found = occurrences("* TODO Tax return\nDEADLINE: <2026-09-30 Wed>\n")
        // Warnings run from today — not from fourteen days before — up to the day itself.
        assertEquals((23..30).map { day(it) }, found.dates())
        assertEquals(listOf(7, 6, 5, 4, 3, 2, 1, 0), found.map { it.daysUntilDeadline })
        assertEquals(listOf(true), found.filter { it.isOnOwnDate }.map { it.date == day(30) })
    }

    @Test
    fun aDeadlineCanSayHowEarlyToWarn() {
        val found = occurrences("* TODO Tax return\nDEADLINE: <2026-09-30 Wed -2d>\n")
        assertEquals(listOf(day(28), day(29), day(30)), found.dates())
    }

    @Test
    fun theDefaultWarningPeriodIsAnOption() {
        val found = occurrences("* TODO Tax return\nDEADLINE: <2026-09-30 Wed>\n", options = options.copy(deadlineWarningDays = 1))
        assertEquals(listOf(day(29), day(30)), found.dates())
    }

    @Test
    fun aMissedDeadlineIsCarriedToTodayCountingHowLate() {
        val found = occurrences("* TODO Renew passport\nDEADLINE: <2026-09-20 Sun>\n")
        assertEquals(listOf(day(20), today), found.dates())
        assertEquals(listOf(0, -3), found.map { it.daysUntilDeadline })
        assertTrue(found.last().isCarriedOver)
    }

    @Test
    fun aFinishedDeadlineNeitherWarnsNorCarries() {
        val found = occurrences("* DONE Renew passport\nDEADLINE: <2026-09-20 Sun>\n* DONE Tax\nDEADLINE: <2026-09-30 Wed>\n")
        assertEquals(listOf(day(20), day(30)), found.dates())
    }

    @Test
    fun aRepeatingDeadlineWarnsOnlyForTheNextOne() {
        // Daily, with the default fortnight's warning: without this rule every day would hold
        // fourteen warnings about its successors.
        val found = occurrences("* TODO Stand-up notes\nDEADLINE: <2026-09-24 Thu +1d>\n", from = day(24), to = day(27))
        assertEquals(listOf(day(24), day(25), day(26), day(27)), found.dates())
        assertTrue(found.all { it.daysUntilDeadline == 0 })
    }

    @Test
    fun anUnfinishedRepeatingDeadlineIsOverdueRatherThanWarningOfTheNextOne() {
        // Missed on the 7th and not done since: that is what today must say, as for a scheduled
        // item. The next repeat's warning landed on today first and kept the carried entry out.
        val found = occurrences("* TODO Timesheet\nDEADLINE: <2026-09-07 Mon +1w>\n", from = day(20), to = day(30))
        assertEquals(listOf(day(21), today, day(28)), found.dates())
        assertEquals(listOf(false, true, false), found.map { it.isCarriedOver })
        assertEquals(-16, found[1].daysUntilDeadline)
    }

    // --- Repeaters ---

    @Test
    fun aRepeaterExpandsAcrossTheRange() {
        val found = occurrences("* Team meeting <2026-09-01 Tue 10:00 +1w>\n", from = day(20), to = day(10, 10))
        assertEquals(listOf(day(22), day(29), day(6, 10)), found.dates())
        assertTrue(found.all { it.time == LocalTime(10, 0) })
    }

    @Test
    fun aMonthlyRepeatOnThe31stKeepsComingBack() {
        val found = occurrences(
            "* Pay rent <2026-01-31 Sat +1m>\n",
            from = LocalDate(2026, 1, 1),
            to = LocalDate(2026, 4, 30),
        )
        assertEquals(
            listOf(LocalDate(2026, 1, 31), LocalDate(2026, 2, 28), LocalDate(2026, 3, 31), LocalDate(2026, 4, 30)),
            found.dates(),
        )
    }

    @Test
    fun aYearlyRepeatFindsItsDayYearsLater() {
        val found = occurrences("* Birthday <1990-09-25 Tue +1y>\n")
        assertEquals(listOf(day(25)), found.dates())
    }

    @Test
    fun anHourlyRepeatMovesTheTime() {
        val found = occurrences("* Medication <2026-09-10 Thu 20:00 +8h>\n", from = day(10), to = day(11))
        assertEquals(
            listOf(day(10) to LocalTime(20, 0), day(11) to LocalTime(4, 0), day(11) to LocalTime(12, 0), day(11) to LocalTime(20, 0)),
            found.map { it.date to it.time },
        )
    }

    @Test
    fun aFinishedRepeatingEntryShowsOnlyItsNextTime() {
        val found = occurrences("* DONE Water plants\nSCHEDULED: <2026-09-01 Tue +1w>\n")
        assertEquals(listOf(day(29)), found.dates())
    }

    @Test
    fun anUnfinishedRepeatingScheduledItemIsOverdueOnce() {
        // Its dates come round weekly, and the missed one it started from is carried to today.
        val found = occurrences("* TODO Weekly review\nSCHEDULED: <2026-09-07 Mon +1w>\n", from = day(20), to = day(30))
        assertEquals(listOf(day(21), today, day(28)), found.dates())
        assertEquals(listOf(false, true, false), found.map { it.isCarriedOver })
    }

    // --- Ranges and plain stamps ---

    @Test
    fun aMultiDayRangeIsOneOccurrencePerDay() {
        val found = occurrences("* Conference\n<2026-09-21 Mon 09:00>--<2026-09-23 Wed 17:00>\n")
        assertEquals(listOf(day(21), day(22), day(23)), found.dates())
        assertEquals(listOf(DaySpan.Start, DaySpan.Middle, DaySpan.End), found.map { it.span })
        assertEquals(listOf(LocalTime(9, 0), null, null), found.map { it.time })
        assertEquals(listOf(null, null, LocalTime(17, 0)), found.map { it.endTime })
    }

    @Test
    fun aRangeStartedBeforeTheWindowStillShowsItsDaysInside() {
        val found = occurrences("* Holiday\n<2026-08-30 Sun>--<2026-09-02 Wed>\n")
        assertEquals(listOf(day(1), day(2)), found.dates())
        assertEquals(listOf(DaySpan.Middle, DaySpan.End), found.map { it.span })
    }

    @Test
    fun aScheduledRangeIsOnEveryDayItCovers() {
        val found = occurrences("* Holidays\nSCHEDULED: <2026-09-26 Sat>--<2026-10-03 Sat>\n")
        assertEquals((26..30).map { day(it) }, found.dates())
        assertEquals(listOf(DaySpan.Start, DaySpan.Middle, DaySpan.Middle, DaySpan.Middle, DaySpan.Middle), found.map { it.span })
        assertTrue(found.all { it.entry.kind == AgendaKind.Scheduled })
        val inOctober = occurrences("* Holidays\nSCHEDULED: <2026-09-26 Sat>--<2026-10-03 Sat>\n", from = day(1, 10), to = day(31, 10))
        assertEquals((1..3).map { day(it, 10) }, inOctober.dates())
        assertEquals(DaySpan.End, inOctober.last().span)
    }

    @Test
    fun aTimedScheduledRangeStartsAndEndsAtItsTimes() {
        val found = occurrences("* Weekend away\nSCHEDULED: <2026-09-25 Fri 18:00>--<2026-09-27 Sun 11:00>\n")
        assertEquals(listOf(day(25), day(26), day(27)), found.dates())
        assertEquals(listOf(LocalTime(18, 0), null, null), found.map { it.time })
        assertEquals(listOf(null, null, LocalTime(11, 0)), found.map { it.endTime })
    }

    @Test
    fun aScheduledRangeUnderWayIsNotAlsoCarriedOver() {
        val running = occurrences("* TODO Move house\nSCHEDULED: <2026-09-21 Mon>--<2026-09-25 Fri>\n")
        assertEquals((21..25).map { day(it) }, running.dates())
        assertTrue(running.none { it.isCarriedOver })

        val over = occurrences("* TODO Move house\nSCHEDULED: <2026-09-18 Fri>--<2026-09-20 Sun>\n")
        assertEquals(listOf(day(18), day(19), day(20), today), over.dates())
        assertTrue(over.last().isCarriedOver)
    }

    @Test
    fun bodyAndHeadingStampsAreAppointments() {
        val text = """
            * Dentist <2026-09-24 Thu 14:30>
            * Planning
            Workshop on <2026-09-25 Fri 10:00-12:00>, bring laptop.
        """.trimIndent()
        val found = occurrences(text)
        assertEquals(listOf("Dentist", "Planning"), found.map { it.entry.title })
        assertTrue(found.all { it.entry.kind == AgendaKind.Timestamp })
        assertEquals(LocalTime(12, 0), found[1].endTime)
    }

    @Test
    fun inactiveStampsAreLeftOutUnlessAskedFor() {
        val text = "* Note\nWritten [2026-09-20 Sun].\n"
        assertEquals(emptyList(), occurrences(text))
        assertEquals(listOf(day(20)), occurrences(text, options = options.copy(includeInactive = true)).dates())
    }

    @Test
    fun closedIsLeftOutUnlessAskedFor() {
        val text = "* DONE Ship it\nCLOSED: [2026-09-21 Mon 18:00] SCHEDULED: <2026-09-20 Sun>\n"
        assertEquals(listOf(AgendaKind.Scheduled), occurrences(text).map { it.entry.kind })
        assertEquals(
            listOf(AgendaKind.Scheduled, AgendaKind.Closed),
            occurrences(text, options = options.copy(includeClosed = true)).map { it.entry.kind },
        )
    }

    @Test
    fun onePlanningLineCanScheduleAndSetADeadline() {
        val found = occurrences("* TODO Draft\nSCHEDULED: <2026-09-24 Thu> DEADLINE: <2026-09-26 Sat -1d>\n")
        assertEquals(
            listOf(day(24) to AgendaKind.Scheduled, day(25) to AgendaKind.Deadline, day(26) to AgendaKind.Deadline),
            found.map { it.date to it.entry.kind },
        )
    }

    @Test
    fun stampsInBlocksAndDrawersAreNotAppointments() {
        val text = """
            * Snippets
            :PROPERTIES:
            :CREATED: <2026-09-24 Thu>
            :END:
            #+BEGIN_SRC org
            SCHEDULED: <2026-09-25 Fri>
            #+END_SRC
            #+begin_example
            <2026-09-26 Sat>
            #+end_example
            But this one counts: <2026-09-27 Sun>
        """.trimIndent()
        assertEquals(listOf(day(27)), occurrences(text).dates())
    }

    // --- What an entry says about its heading ---

    @Test
    fun keywordsAreTheOnesTheFileDeclares() {
        val text = """
            #+TODO: NEXT WAITING | FINISHED
            * NEXT Book flights <2026-09-24 Thu>
            * FINISHED Pack <2026-09-24 Thu>
            * API review <2026-09-24 Thu>
            * TODO Not a keyword here <2026-09-24 Thu>
        """.trimIndent()
        val entries = agendaEntries("trip.org", text)
        assertEquals(listOf("NEXT", "FINISHED", null, null), entries.map { it.todo })
        assertEquals(listOf(false, true, false, false), entries.map { it.done })
        assertEquals("API review", entries[2].title)
        assertEquals("TODO Not a keyword here", entries[3].title)
    }

    @Test
    fun aFileThatDeclaresNothingHasOnlyOrgsOwnKeywords() {
        // agenda.org declares its workflows; they are its own, as `#+TODO:` is in Org. A file
        // without the line has `TODO` and `DONE`, and the rest of a heading is its title.
        val files = mapOf(
            "agenda.org" to "#+TODO: TODO DOING | DONE CANCELED\n#+TODO: EVENT | FINISHED\n* EVENT Dentist <2026-09-25 Fri>\n",
            "meetings.org" to "* FINISHED Meeting 1\nSCHEDULED: <2026-09-18 Fri>\n* DONE Meeting 2\nSCHEDULED: <2026-09-19 Sat>\n",
        )
        val entries = agendaEntries(files)
        assertEquals("EVENT", entries.single { it.file == "agenda.org" }.todo)
        val meetings = entries.filter { it.file == "meetings.org" }
        assertEquals(listOf(null, "DONE"), meetings.map { it.todo })
        assertEquals(listOf("FINISHED Meeting 1", "Meeting 2"), meetings.map { it.title })
    }

    @Test
    fun aFileThatDeclaresItsOwnKeywordsKeepsThem() {
        val files = mapOf(
            "agenda.org" to "#+TODO: EVENT | FINISHED\n",
            "work.org" to "#+TODO: NEXT | SHIPPED\n* FINISHED Not a keyword here <2026-09-24 Thu>\n",
        )
        val entry = agendaEntries(files).single()
        assertEquals(null, entry.todo)
        assertEquals("FINISHED Not a keyword here", entry.title)
    }

    @Test
    fun tagsAreInheritedFromParentsAndTheFile() {
        val text = """
            #+FILETAGS: :home:
            * Garden :outdoor:
            ** TODO [#A] Mow the lawn :weekly:
            SCHEDULED: <2026-09-26 Sat>
        """.trimIndent()
        val entry = agendaEntries("house.org", text).single()
        assertEquals(listOf("weekly", "outdoor", "home"), entry.tags)
        assertEquals(OrgPriority.of("A"), entry.priority)
        assertEquals("Mow the lawn", entry.title)
    }

    @Test
    fun anEntryPointsAtItsHeadingAndItsStamp() {
        val text = "#+TITLE: Work\n\n* Intro\nNothing dated.\n* TODO Report\nDEADLINE: <2026-09-30 Wed>\n"
        val entry = agendaEntries("work.org", text).single()
        assertEquals(text.indexOf("* TODO Report"), entry.headingOffset)
        assertEquals("<2026-09-30 Wed>", text.substring(entry.stamp.range))
    }

    @Test
    fun entriesComeFromEveryFileInPathOrder() {
        val found = agendaEntries(
            mapOf(
                "b.org" to "* B <2026-09-24 Thu>\n",
                "a.org" to "* A <2026-09-24 Thu>\n* A timed <2026-09-24 Thu 08:00>\n",
            ),
        ).occurrences(day(1), day(30), options)
        // All-day first, then by time; ties by file.
        assertEquals(listOf("A", "B", "A timed"), found.map { it.entry.title })
    }

    // --- The index the app keeps ---

    @Test
    fun theIndexAnswersPerDayWhatTheRangeQueryAnswers() {
        val files = mapOf(
            "notes.org" to """
                * TODO Weekly review
                SCHEDULED: <2026-08-31 Mon +1w>
                * TODO Tax return
                DEADLINE: <2026-10-02 Fri>
                * Trip <2026-09-29 Tue>--<2026-10-03 Sat>
            """.trimIndent(),
        )
        val index = AgendaIndex.of(files, options)
        val from = day(20)
        val to = day(10, 10)
        val byDay = generateSequence(from) { if (it < to) LocalDate.fromEpochDays(it.toEpochDays() + 1) else null }
            .flatMap { index.on(it) }.toList()
        assertEquals(index.between(from, to), byDay)
    }

    // --- Whatever a note says ---

    /**
     * A note can say anything, and one with a huge repeater once overflowed the sums made of it on
     * every launch, which the app never got past. Each of these is an ordinary entry, without the
     * repeat or delay it cannot have, or with as many repeats as fit in the calendar.
     */
    @Test
    fun noRepeaterOrDelayIsTooLargeToReadOrToExpand() {
        val stamps = listOf(
            "<2026-09-18 Fri +2000000000y>", "<2026-09-18 Fri 10:00 +2000000000y>", "<2026-09-18 Fri +99999999999d>",
            "<2026-09-18 Fri +300000000m>", "<2026-09-18 Fri 10:00 +2000000000w>", "<2026-09-18 Fri +2000000000h>",
            "<2026-09-18 Fri -99999999999d>", "<2026-09-18 Fri .+1d/99999999999d>",
            "<2026-09-18 Fri +100000y>", "<2026-09-18 Fri ++100000m>", "<0001-01-01 Mon +1d>", "<9999-12-31 Fri +100000y -100000y>",
        )
        for (stamp in stamps) {
            for (keyword in listOf("SCHEDULED", "DEADLINE")) {
                val text = "* TODO x\n$keyword: $stamp\n"
                val found = occurrences(text, from = LocalDate(2026, 9, 1), to = LocalDate(2027, 9, 1))
                assertTrue(found.size <= 400, "$keyword $stamp: ${found.size}")
                occurrences(text, options = options.copy(carryOver = false))
            }
            assertTrue(parseOrgTimestamp(stamp) != null || stamp.startsWith("<0001"), stamp)
        }
        // Past the largest, the stamp is read without the repeater, as an unknown word would be.
        assertEquals(null, parseOrgTimestamp("<2026-09-18 Fri +2000000000y>")?.repeater)
        assertEquals(LocalDate(2026, 9, 18), parseOrgTimestamp("<2026-09-18 Fri +99999999999d>")?.start)
        assertTrue(parseOrgTimestamp("<2026-09-18 Fri +$LARGEST_DURATION_AMOUNT" + "d>")?.repeater != null)
    }
}
