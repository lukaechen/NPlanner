package at.lukaechen.nplanner

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class NPlannerJournalTest {
    @Test fun dayEndsAtFour() {
        assertEquals(LocalDate.of(2026, 12, 27), journalDay(LocalDateTime.of(2026, 12, 28, 3, 59)))
        assertEquals(LocalDate.of(2026, 12, 28), journalDay(LocalDateTime.of(2026, 12, 28, 4, 0)))
    }

    @Test fun oneRotatingQuestionRepeatsAfterPoolSize() {
        val q = listOf(JQuestion("d", "d", JType.SCALE, JRhythm.DAILY)) +
            (1..14).map { JQuestion("r$it", "r", JType.TEXT, JRhythm.ROTATING) }
        val day = LocalDate.of(2026, 12, 27)
        val picks = (0L..13L).map { tonight(q, day.plusDays(it)).also { t -> assertEquals(2, t.size) }[1].id }
        assertEquals(14, picks.toSet().size)
        assertEquals(picks[0], tonight(q, day.plusDays(14))[1].id)
    }

    @Test fun tonightSkipsInactiveAndOtherRhythms() {
        val q = listOf(
            JQuestion("d", "d", JType.SCALE, JRhythm.DAILY),
            JQuestion("off", "off", JType.SCALE, JRhythm.DAILY, active = false),
            JQuestion("r", "r", JType.TEXT, JRhythm.ROTATING, active = false),
            JQuestion("w", "w", JType.TEXT, JRhythm.WEEKLY),
            JQuestion("x", "x", JType.TEXT, JRhythm.DEEP),
        )
        assertEquals(listOf("d"), tonight(q, LocalDate.of(2026, 12, 27)).map { it.id })
    }

    @Test fun unfinishedQuestionsTakeNoRotationSlot() {
        val q = listOf(
            JQuestion("new", "", JType.TEXT, JRhythm.ROTATING),
            JQuestion("choice", "c", JType.SINGLE, JRhythm.ROTATING),
            JQuestion("r", "r", JType.TEXT, JRhythm.ROTATING),
        )
        (0L..2L).forEach { assertEquals(listOf("r"), tonight(q, LocalDate.of(2026, 12, 27).plusDays(it)).map { t -> t.id }) }
    }

    @Test fun blankAnswersAreEmpty() {
        val d = LocalDate.of(2026, 12, 27)
        assertTrue(JEntry(d, mapOf("a" to JAnswer.Words("  "), "b" to JAnswer.Picks(emptyList()))).isEmpty)
        assertFalse(JEntry(d, mapOf("a" to JAnswer.Num(3))).isEmpty)
        assertFalse(JEntry(d, intention = "früh raus").isEmpty)
        assertFalse(JEntry(d, intentionResult = 1).isEmpty)
    }

    @Test fun jsonRoundTripAndDamage() {
        val e = JEntry(LocalDate.of(2026, 12, 27), mapOf("a" to JAnswer.Num(4), "b" to JAnswer.Picks(listOf("Natur")), "c" to JAnswer.Words("x")), "früh raus", 2, true)
        assertEquals(e, entryFromJson(entryToJson(e)))
        assertNull(entryFromJson("{kaputt"))
        assertNull(questionsFromJson("{kaputt"))
        val bare = JEntry(e.day)
        assertEquals(bare, entryFromJson(entryToJson(bare)))
    }

    @Test fun questionsRoundTripAndOneBrokenQuestionIsDamage() {
        val q = listOf(
            JQuestion("s", "Energie?", JType.SCALE, JRhythm.DAILY, low = "leer", high = "voll"),
            JQuestion("m", "Was?", JType.MULTI, JRhythm.DEEP, options = listOf("Natur", "Sport"), active = false),
        )
        assertEquals(q, questionsFromJson(questionsToJson(q)))
        assertEquals(emptyList<JQuestion>(), questionsFromJson("[]"))
        assertNull(questionsFromJson(questionsToJson(q).dropLast(1) + ",{\"id\":\"k\"}]"))
    }

    @Test fun pin() {
        assertFalse(pinValid("123")); assertFalse(pinValid("12a4")); assertTrue(pinValid("1234"))
        val h = pinHash("1234")
        assertTrue(pinMatches("1234", h)); assertFalse(pinMatches("1235", h))
        assertEquals(32, java.util.Base64.getDecoder().decode(h.substringAfter(':')).size)
        assertNotEquals(h, pinHash("1234"))
        assertFalse(pinMatches("1234", "kaputt"))
        assertFalse(pinMatches("1234", "!!:!!")); assertFalse(pinMatches("1234", ":abcd"))
    }

    @Test fun pinWait() {
        assertEquals(listOf(0L, 30_000L, 60_000L, 120_000L), listOf(4, 5, 6, 7).map(::pinWaitMillis))
        assertEquals(listOf(0L, 30_720_000L, 30_720_000L), listOf(0, 15, Int.MAX_VALUE).map(::pinWaitMillis))
    }

    @Test fun pinLockEndSurvivesClockChanges() {
        assertEquals(20_000L, pinLockEnd(20_000L, 0L, 5))
        // Clock moved back a day: only the full wait is left, not a day more.
        assertEquals(30_000L, pinLockEnd(86_400_000L, 0L, 5))
        assertEquals(0L, pinLockEnd(86_400_000L, 0L, 4))
    }

    private val day = LocalDate.of(2026, 12, 27)
    private val starter = JQuestion("s", "s", JType.TEXT, JRhythm.DAILY)

    @Test fun entrySurvivesRestartInRecords() {
        val dao = FakeDao()
        JournalStore(NPlannerPreferences(dao)).save(JEntry(day, mapOf("a" to JAnswer.Words("halb"))))
        NPlannerPreferences.flush()
        assertEquals(setOf("journal:e:2026-12-27"), dao.recordRows.keys)
        assertEquals(JAnswer.Words("halb"), JournalStore(NPlannerPreferences(dao)).entry(day)!!.answers["a"])
    }

    @Test fun entriesAreSortedAndDamagedOnesAreSkippedAndKept() {
        val prefs = NPlannerPreferences(FakeDao())
        val s = JournalStore(prefs)
        s.save(JEntry(day, intention = "b"))
        s.save(JEntry(day.minusDays(2), intention = "a"))
        prefs.edit().putString("journal:e:2026-12-26", "{kaputt").apply()
        assertEquals(listOf(day.minusDays(2), day), s.entries().map { it.day })
        assertNull(s.entry(day.minusDays(1)))
        s.save(JEntry(day.minusDays(1), intention = "neu"))
        assertEquals("{kaputt", prefs.getString("journal:e:2026-12-26", null))
    }

    @Test fun questionsAreSeededOnlyWhileTheKeyIsAbsent() {
        val s = JournalStore(NPlannerPreferences(FakeDao()))
        assertEquals(listOf(starter), s.questions { listOf(starter) })
        assertEquals(listOf(starter), s.questions { error("seeded twice") })
        s.saveQuestions(emptyList())
        assertTrue(s.questions { error("seeded again") }.isEmpty())
    }

    @Test fun damagedQuestionsStayAsTheyAre() {
        val prefs = NPlannerPreferences(FakeDao())
        val s = JournalStore(prefs)
        prefs.edit().putString("journal:q", "{kaputt").apply()
        assertTrue(s.questions { listOf(starter) }.isEmpty())
        s.saveQuestions(listOf(starter))
        assertEquals("{kaputt", prefs.getString("journal:q", null))
    }

    @Test fun pinAndFingerprint() {
        val dao = FakeDao()
        val s = JournalStore(NPlannerPreferences(dao))
        assertNull(s.pin)
        assertFalse(s.fingerprint)
        s.pin = "hash"
        s.fingerprint = true
        NPlannerPreferences.flush()
        val again = JournalStore(NPlannerPreferences(dao))
        assertEquals("hash", again.pin)
        assertTrue(again.fingerprint)
        again.pin = null
        assertNull(again.pin)
    }

    @Test fun lateDayIsYesterdayOnlyWhileItIsOpen() {
        val prefs = NPlannerPreferences(FakeDao())
        val s = JournalStore(prefs)
        assertNull(lateDay(s, day))
        // First evening ever: there was nothing to miss yesterday.
        s.save(JEntry(day, intention = "erster"))
        assertNull(lateDay(s, day))
        s.save(JEntry(day.minusDays(2), intention = "a"))
        assertEquals(day.minusDays(1), lateDay(s, day))
        s.save(JEntry(day.minusDays(1)))
        assertEquals(day.minusDays(1), lateDay(s, day))
        // Only answering "did it work?" does not count as having written that evening.
        s.save(JEntry(day.minusDays(1), intentionResult = 3))
        assertEquals(day.minusDays(1), lateDay(s, day))
        s.save(JEntry(day.minusDays(1), intention = "b"))
        assertNull(lateDay(s, day))
        prefs.edit().putString("journal:e:2026-12-26", "{kaputt").apply()
        assertNull(lateDay(s, day))
    }

    @Test fun damageIsReported() {
        val prefs = NPlannerPreferences(FakeDao())
        val s = JournalStore(prefs)
        assertFalse(s.entryDamaged(day))
        assertFalse(s.questionsDamaged())
        prefs.edit().putString("journal:e:$day", "{kaputt").putString("journal:q", "{kaputt").apply()
        assertTrue(s.entryDamaged(day))
        assertTrue(s.questionsDamaged())
    }

    @Test fun seriesKeepsNumbersInDateOrder() {
        val entries = listOf(
            JEntry(day, mapOf("q" to JAnswer.Num(5))),
            JEntry(day.minusDays(2), mapOf("q" to JAnswer.Num(2))),
            JEntry(day.minusDays(1), mapOf("other" to JAnswer.Num(1))),
        )
        assertEquals(listOf(day.minusDays(2) to 2, day to 5), series(entries, "q"))
    }

    @Test fun eveningsCountOnlyFilledOnesOfTheLast30Days() {
        val filled = { d: LocalDate -> JEntry(d, intention = "a") }
        val entries = listOf(filled(day), filled(day.minusDays(29)), filled(day.minusDays(30)),
            filled(day.plusDays(1)), JEntry(day.minusDays(1)))
        assertEquals(2, eveningsOf30(entries, day))
    }

    @Test fun nothingExcludesTheOtherPicks() {
        assertEquals(listOf("a", "b"), togglePick(listOf("a"), "b", multi = true))
        assertEquals(listOf("nichts Besonderes"), togglePick(listOf("a", "b"), "nichts Besonderes", multi = true))
        assertEquals(listOf("a"), togglePick(listOf("nothing, it was fine"), "a", multi = true))
        assertEquals(emptyList<String>(), togglePick(listOf("a"), "a", multi = true))
        assertEquals(listOf("b"), togglePick(listOf("a"), "b", multi = false))
        assertEquals(emptyList<String>(), togglePick(listOf("b"), "b", multi = false))
        assertEquals(listOf("a", "Nichtstun"), togglePick(listOf("a"), "Nichtstun", multi = true))
    }

    @Test fun onlyYesterdaysIntentionIsPending() {
        val of = { d: LocalDate, text: String -> pendingIntention(listOf(JEntry(d, intention = text)), day) }
        assertEquals("früh raus", of(day.minusDays(1), "früh raus"))
        assertNull(of(day.minusDays(2), "früh raus"))
        assertNull(of(day, "früh raus"))
        assertNull(of(day.minusDays(1), "  "))
    }

    @Test fun journalReminderIsNextStrictlyAfterNow() {
        val at = { d: LocalDate, h: Int, m: Int -> d.atTime(h, m) }
        assertEquals(at(day, 21, 0), nextJournalReminder(at(day, 20, 59), 1260))
        assertEquals(at(day.plusDays(1), 21, 0), nextJournalReminder(at(day, 21, 0), 1260))
        assertEquals(at(day.plusDays(1), 0, 30), nextJournalReminder(at(day, 23, 0), 30))
    }

    @Test fun weekReviewIsSundayAndTheMondayAfter() {
        val monday = LocalDate.of(2026, 12, 21)
        assertEquals(monday, reviewWeek(LocalDate.of(2026, 12, 27)))
        assertEquals(monday, reviewWeek(LocalDate.of(2026, 12, 28)))
        assertNull(reviewWeek(LocalDate.of(2026, 12, 29)))
    }

    @Test fun deepQuestionRotatesByWeek() {
        val q = listOf(
            JQuestion("off", "off", JType.TEXT, JRhythm.DEEP, active = false),
            JQuestion("a", "a", JType.TEXT, JRhythm.DEEP), JQuestion("b", "b", JType.TEXT, JRhythm.DEEP),
        )
        val monday = LocalDate.of(2026, 12, 21)
        val first = deepQuestion(q, monday)!!.id
        assertNotEquals(first, deepQuestion(q, monday.plusWeeks(1))!!.id)
        assertEquals(first, deepQuestion(q, monday.plusWeeks(2))!!.id)
        assertNull(deepQuestion(q.take(1), monday))
    }

    @Test fun weekSurvivesRestartApartFromTheEveningsAndDamageStays() {
        val dao = FakeDao()
        val monday = LocalDate.of(2026, 12, 21)
        val entry = JEntry(monday, mapOf("week_change" to JAnswer.Words("früher")))
        JournalStore(NPlannerPreferences(dao)).saveWeek(entry)
        NPlannerPreferences.flush()
        assertEquals(setOf("journal:w:2026-12-21"), dao.recordRows.keys)
        val prefs = NPlannerPreferences(dao)
        val s = JournalStore(prefs)
        assertEquals(entry, s.week(monday))
        assertEquals(listOf(entry), s.weeks())
        assertTrue(s.entries().isEmpty())
        prefs.edit().putString("journal:w:2026-12-21", "{kaputt").apply()
        assertTrue(s.weekDamaged(monday))
        s.saveWeek(entry)
        assertEquals("{kaputt", prefs.getString("journal:w:2026-12-21", null))
    }

    private fun rows(holds: Boolean, n: Int, value: Int) = List(n) { holds to value }

    @Test fun insightNeedsFourteenPerGroupAndHalfAPoint() {
        assertEquals(JInsight("q", "c", 4.0, 3.0, 0), insight("q", "c", rows(true, 14, 4) + rows(false, 14, 3)))
        assertEquals(1, insight("q", "c", rows(true, 13, 4) + rows(false, 14, 3))!!.missing)
        assertEquals(3, insight("q", "c", rows(true, 13, 4) + rows(false, 12, 3))!!.missing)
        assertNull(insight("q", "c", rows(true, 14, 3) + rows(false, 14, 3)))
        // Exactly half a point is shown.
        assertEquals(0, insight("q", "c", rows(true, 7, 4) + rows(true, 7, 3) + rows(false, 14, 3))!!.missing)
    }

    @Test fun insightsCountOnlyAnsweredEntriesAndNameTheSmallestGap() {
        val mood = JQuestion("m", "Mood", JType.SCALE, JRhythm.DAILY)
        val day = LocalDate.of(2026, 11, 1)
        val entries = (0 until 30).map {
            JEntry(day.plusDays(it.toLong()), if (it < 29) mapOf("m" to JAnswer.Num(if (it < 14) 4 else 3)) else emptyMap())
        }
        val first = JCondition("first") { it.day < day.plusDays(14) }
        val rare = JCondition("rare") { it.day == day }
        val unasked = JCondition("unasked") { null }
        assertEquals(listOf("first"), insights(listOf(mood), entries, listOf(first, rare, unasked)).first.map { it.condition })
        assertNull(insights(listOf(mood), entries, listOf(first, rare)).second)
        assertEquals(13, insights(listOf(mood), entries, listOf(rare, unasked)).second)
        // A full pair without a difference shows nothing, so the line stays.
        val flat = JCondition("flat") { it.day.toEpochDay() % 2 == 0L }
        val (found, missing) = insights(listOf(mood), entries, listOf(flat, rare))
        assertTrue(found.isEmpty())
        assertEquals(13, missing)
    }

    @Test fun answeredDeepQuestionStaysForItsWeek() {
        val a = JQuestion("a", "A", JType.TEXT, JRhythm.DEEP)
        val b = JQuestion("b", "B", JType.TEXT, JRhythm.DEEP)
        val monday = LocalDate.of(2026, 12, 21)
        val other = listOf(a, b).first { it != deepQuestion(listOf(a, b), monday) }
        assertEquals(other, weekDeepQuestion(listOf(a, b), JEntry(monday, mapOf(other.id to JAnswer.Words("x"))), monday))
        assertEquals(deepQuestion(listOf(a, b), monday), weekDeepQuestion(listOf(a, b), JEntry(monday), monday))
    }

    @Test fun conditionsUseFrozenHistoryAndLeaveTheOpenDayOut() {
        val today = LocalDate.of(2026, 12, 28)
        val prefs = MemoryPrefs()
        // Added today in the rules, yet the past days were frozen with their own goals.
        prefs.edit().putString("rules", """[{"id":"a","name":"A","days":[1,2,3,4,5,6,7]}]""")
            .putString("snap:2026-12-20", """{"items":[["Old",1,1,0]]}""")
            .putString("snap:2026-12-21", """{"items":[["Old",0,1,0]]}""")
            .putString("snap:2026-12-22", """{"done":0,"total":0}""").apply()
        val (trained, tasks) = conditions(prefs, emptyList(), today) { "" }
        fun holds(c: JCondition, day: Int) = c.holds(JEntry(LocalDate.of(2026, 12, day)))
        assertEquals(true, holds(tasks, 20))
        assertEquals(false, holds(tasks, 21))
        assertNull(holds(tasks, 22))
        assertNull(holds(tasks, 28))
        assertNull(holds(trained, 28))
        assertEquals(false, holds(trained, 27))
    }
}
