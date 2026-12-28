package at.lukaechen.nplanner

import android.content.SharedPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

internal class MemoryPrefs : SharedPreferences {
    val values = HashMap<String, Any?>()
    override fun getAll() = values
    override fun getString(key: String, def: String?) = values[key] as String? ?: def
    @Suppress("UNCHECKED_CAST")
    override fun getStringSet(key: String, def: MutableSet<String>?) = values[key] as MutableSet<String>? ?: def
    override fun getInt(key: String, def: Int) = values[key] as Int? ?: def
    override fun getLong(key: String, def: Long) = values[key] as Long? ?: def
    override fun getFloat(key: String, def: Float) = values[key] as Float? ?: def
    override fun getBoolean(key: String, def: Boolean) = values[key] as Boolean? ?: def
    override fun contains(key: String) = key in values
    override fun registerOnSharedPreferenceChangeListener(l: SharedPreferences.OnSharedPreferenceChangeListener) = Unit
    override fun unregisterOnSharedPreferenceChangeListener(l: SharedPreferences.OnSharedPreferenceChangeListener) = Unit
    // Like the real preferences, changes become visible only on apply() or commit().
    override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
        private val changes = mutableListOf<() -> Unit>()
        private fun change(c: () -> Unit) = apply { changes += c }
        override fun putString(k: String, v: String?) = change { values[k] = v }
        override fun putStringSet(k: String, v: MutableSet<String>?) = change { values[k] = v }
        override fun putInt(k: String, v: Int) = change { values[k] = v }
        override fun putLong(k: String, v: Long) = change { values[k] = v }
        override fun putFloat(k: String, v: Float) = change { values[k] = v }
        override fun putBoolean(k: String, v: Boolean) = change { values[k] = v }
        override fun remove(k: String) = change { values.remove(k) }
        override fun clear() = change { values.clear() }
        override fun apply() { changes.forEach { it() }; changes.clear() }
        override fun commit(): Boolean { apply(); return true }
    }
}

class NPlannerLogicTest {
    private val monday = LocalDate.of(2026, 12, 14)
    private val everyDay = (1..7).toSet()
    private val prefs = MemoryPrefs()
    private fun day(vararg rules: Rule, date: LocalDate = monday) = NpDay(prefs, rules.toList(), date)

    @Test fun tickingTheLastTaskFinishesTheDayAndCanBeUndone() {
        val rule = Rule("a", "A", everyDay)
        val d = day(rule)
        assertTrue(d.toggle(rule, false)!!.dayFinished)
        assertEquals(1, d.doneCount(rule))
        assertTrue(d.toggle(rule, false)!!.becameUndone)
        assertEquals(0, d.doneCount(rule))
    }

    @Test fun intervalCountsEverySlot() {
        val rule = Rule("i", "I", everyDay, RuleKind.INTERVAL, everyMin = 120, fromMin = 480, toMin = 720)
        val d = day(rule)
        repeat(3) { d.toggle(rule, false) }
        assertEquals(3, d.doneCount(rule))
        assertTrue(d.progress().complete)
    }

    @Test fun weeklyGoalCountsOncePerDay() {
        val rule = Rule("w", "W", emptySet(), RuleKind.WEEKLY, weeklyTarget = 3)
        val d = day(rule)
        d.stepWeeklyRule(rule, 1, false)
        assertNull(d.stepWeeklyRule(rule, 1, false))
        assertEquals(1, d.doneCount(rule))
        val tuesday = day(rule, date = monday.plusDays(1))
        tuesday.stepWeeklyRule(rule, 1, false)
        assertEquals(2, tuesday.doneCount(rule))
    }

    @Test fun pausedWeeklyGoalCountsAsDoneForTheDay() {
        val rule = Rule("w", "W", emptySet(), RuleKind.WEEKLY, weeklyTarget = 2)
        val d = day(rule)
        assertTrue(d.toggleWeeklyPause(rule)!!.dayFinished)
        assertNull(d.stepWeeklyRule(rule, 1, false))
    }

    @Test fun oneTimeTaskShowsFromItsDueDate() {
        val rule = Rule("o", "O", emptySet(), RuleKind.ONE_TIME, oneTimeDate = monday.toString())
        assertTrue(day(rule, date = monday.minusDays(1)).dailyRules.isEmpty())
        assertEquals(1, day(rule, date = monday.plusDays(2)).dailyRules.size)
    }

    @Test fun pastDaysComeFromTheirSnapshotEvenAfterRulesAreGone() {
        val rule = Rule("a", "A", everyDay)
        day(rule).toggle(rule, false)
        val later = day(date = monday.plusDays(1))
        assertEquals(DayCompletionState.ALL, later.readDayStatus(monday).state)
        assertEquals(DayCompletionState.NONE, later.readDayStatus(monday.plusDays(5)).state)
    }

    @Test fun updaterComparesVersionNumbersNotText() {
        assertTrue(NPlannerUpdater.isNewer("v1.2.10", "1.2.9"))
        assertFalse(NPlannerUpdater.isNewer("0.99.23", "0.99.23"))
        assertFalse(NPlannerUpdater.isNewer("0.99", "0.99.1"))
    }

    @Test fun streakCountsFinishedDaysAndIgnoresAnOpenToday() {
        val rule = Rule("a", "A", everyDay, createdDate = monday.minusDays(5).toString())
        day(rule, date = monday.minusDays(2)).toggle(rule, false)
        day(rule, date = monday.minusDays(1)).toggle(rule, false)
        assertEquals(2, day(rule).streak())
        day(rule).toggle(rule, false)
        assertEquals(3, day(rule).streak())
    }

    @Test fun streakSkipsDaysWithoutGoals() {
        val mondays = Rule("m", "M", setOf(1), createdDate = monday.minusDays(14).toString())
        day(mondays, date = monday.minusDays(7)).toggle(mondays, false)
        assertEquals(1, day(mondays).streak())
    }

    @Test fun reminderSkipsToTheNextMatchingWeekday() {
        val rule = Rule("f", "F", setOf(1), RuleKind.FIXED, timeMin = 480)
        assertEquals(monday.atTime(7, 45), nextReminder(listOf(rule), monday.atTime(7, 0)))
        assertEquals(monday.plusDays(7).atTime(7, 0), nextReminder(listOf(rule), monday.atTime(8, 0)))
        assertNull(nextReminder(listOf(Rule("x", "X", everyDay)), monday.atTime(7, 0)))
    }

    @Test fun intervalReminderStaysQuietForTickedSlots() {
        val rule = Rule("i", "I", everyDay, RuleKind.INTERVAL, everyMin = 120, fromMin = 480, toMin = 720)
        assertEquals(1, dueAt(listOf(rule), monday.atTime(10, 0)) { 1 }.size)
        assertTrue(dueAt(listOf(rule), monday.atTime(10, 0)) { 2 }.isEmpty())
    }

    @Test fun chartTakesTheBestSetOfEachDay() {
        val bench = Exercise("b", "B", "Brust", kind = ExerciseKind.WEIGHT)
        val logs = listOf(ExerciseLog("1", "b", "2026-12-02", weightKg = 60f), ExerciseLog("2", "b", "2026-12-01", weightKg = 50f),
            ExerciseLog("3", "b", "2026-12-02", weightKg = 55f))
        assertEquals(listOf("2026-12-01" to 50f, "2026-12-02" to 60f), progressPoints(bench, logs))
    }
}
