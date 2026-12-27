package at.lukaechen.nplanner

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

/** The Room tables as plain maps, counting the rows written to the set table. */
internal class FakeDao : NPlannerDao {
    val setRows = linkedMapOf<String, DbExerciseSet>()
    var rowsWritten = 0
    val settingRows = linkedMapOf<String, DbSetting>()
    val valueRows = linkedMapOf<String, DbTaskValue>()
    val recordRows = linkedMapOf<String, DbRecord>()
    val taskRows = mutableListOf<DbTask>()
    val dayRows = mutableListOf<DbTaskDay>()
    override fun tasks() = taskRows.toList()
    override fun taskDays() = dayRows.toList()
    override fun clearTaskDays() = dayRows.clear()
    override fun clearTasks() = taskRows.clear()
    override fun putTasks(v: List<DbTask>) { taskRows += v }
    override fun putTaskDays(v: List<DbTaskDay>) { dayRows += v }
    override fun exercises() = emptyList<DbExercise>()
    override fun clearExercises() = Unit
    override fun putExercises(v: List<DbExercise>) = Unit
    override fun workouts() = emptyList<DbWorkout>()
    override fun workoutExercises() = emptyList<DbWorkoutExercise>()
    override fun clearWorkoutExercises() = Unit
    override fun clearWorkouts() = Unit
    override fun putWorkouts(v: List<DbWorkout>) = Unit
    override fun putWorkoutExercises(v: List<DbWorkoutExercise>) = Unit
    override fun sets() = setRows.values.toList()
    override fun clearSets() = setRows.clear()
    var failWrites = false
    override fun putSets(v: List<DbExerciseSet>) { if (failWrites) error("disk full"); rowsWritten += v.size; v.forEach { setRows[it.id] = it } }
    override fun deleteSets(ids: List<String>) { if (failWrites) error("disk full"); check(ids.size <= 999); ids.forEach { setRows.remove(it) } }
    override fun taskValue(key: String) = valueRows[key]
    override fun taskValues() = valueRows.values.toList()
    override fun putTaskValue(v: DbTaskValue) { valueRows[v.key] = v }
    override fun removeTaskValue(key: String) { valueRows.remove(key) }
    override fun record(key: String) = recordRows[key]
    override fun records() = recordRows.values.toList()
    override fun putRecord(v: DbRecord) { recordRows[v.key] = v }
    override fun removeRecord(key: String) { recordRows.remove(key) }
    override fun setting(key: String) = settingRows[key]
    override fun settings() = settingRows.values.toList()
    override fun putSetting(v: DbSetting) { settingRows[v.key] = v }
    override fun removeSetting(key: String) { settingRows.remove(key) }
    override fun wipeTasks() = Unit
    override fun wipeTaskDays() = Unit
    override fun wipeExercises() = Unit
    override fun wipeWorkouts() = Unit
    override fun wipeWorkoutExercises() = Unit
    override fun wipeSets() = setRows.clear()
    override fun wipeTaskValues() = valueRows.clear()
    override fun wipeRecords() = recordRows.clear()
    override fun wipeSettings() = settingRows.clear()
}

class NPlannerStoreTest {
    private val dao = FakeDao()
    private val prefs = NPlannerPreferences(dao)

    private fun write(vararg sets: Pair<String, Int>) {
        val a = JSONArray()
        sets.forEach { (id, reps) -> a.put(JSONObject().put("id", id).put("exerciseId", "e").put("date", "2026-12-15").put("reps", reps)) }
        prefs.edit().putString("exercise_logs_v1", a.toString()).commit()
    }

    private fun stored() = dao.setRows.values.map { it.id to it.reps }.sortedBy { it.first }

    @Test fun onlyChangedSetsAreWritten() {
        write("a" to 1, "b" to 2)
        dao.rowsWritten = 0
        write("a" to 1, "b" to 2, "c" to 3)
        assertEquals(1, dao.rowsWritten)
        write("a" to 1, "c" to 9)
        assertEquals(2, dao.rowsWritten)
        assertEquals(listOf("a" to 1, "c" to 9), stored())
        prefs.edit().clear().commit()
        assertEquals(emptyList<Pair<String, Int>>(), stored())
        write("a" to 1)
        assertEquals(listOf("a" to 1), stored())
    }

    @Test fun deletingManySetsStaysBelowTheSqliteLimit() {
        write(*Array(1500) { "s$it" to 1 })
        write()
        assertEquals(emptyList<Pair<String, Int>>(), stored())
    }

    @Test fun prefixReadMatchesAFilteredGetAll() {
        prefs.edit().putString("workout_session:1", "{}").putString("workout_template:2", "t")
            .putString("workout_template_archive:3", "old").putBoolean("done:2026-12-15:x", true).putInt("cnt:x", 2).commit()
        for (prefix in listOf("workout_session:", "workout_template:", "workout_template_archive:", "done:", "cnt:", "none:")) {
            assertEquals(prefs.all.filterKeys { it.startsWith(prefix) }, prefs.withPrefix(prefix))
        }
    }
}

class NPlannerCacheAndFormatTest {
    @Test fun setsJsonIsReusedUntilASetChanges() {
        val prefs = NPlannerPreferences(FakeDao())
        fun write(vararg ids: String) {
            val a = JSONArray(); ids.forEach { a.put(JSONObject().put("id", it).put("exerciseId", "e").put("date", "2026-12-15")) }
            prefs.edit().putString("exercise_logs_v1", a.toString()).commit()
        }
        write("a")
        val first = prefs.getString("exercise_logs_v1", null)
        assertEquals(true, first === prefs.getString("exercise_logs_v1", null))
        write("a", "b")
        assertEquals(2, JSONArray(prefs.getString("exercise_logs_v1", null)).length())
    }

    @Test fun exerciseExportCanBeImportedAgain() {
        val exercises = listOf(
            Exercise("1", "Kniebeuge", kind = ExerciseKind.WEIGHT, targetWeightKg = 60f, targetReps = 8),
            Exercise("2", "Plank", kind = ExerciseKind.TIMED, targetSeconds = 90)
        )
        val back = parseNpefExercises(exportNpefJson(exercises)).getOrThrow()
        assertEquals(exercises.map { it.name to it.kind }, back.map { it.name to it.kind })
        assertEquals(60f, back[0].targetWeightKg)
        assertEquals(90, back[1].targetSeconds)
    }

    @Test fun importRejectsOtherJson() {
        assertEquals(true, parseNpefExercises("""{"format":"other"}""").isFailure)
    }
}

class NPlannerOneTimeReminderTest {
    private val day = LocalDate.of(2026, 12, 20)
    private fun oneTime(timed: Boolean, date: String = day.toString()) =
        Rule("o", "Arzt", emptySet(), kind = RuleKind.ONE_TIME, timeMin = 14 * 60 + 30, oneTimeDate = date, timed = timed)

    @Test fun timedOneTimeGoalRemindsOnItsDayAtItsTime() {
        assertEquals(listOf(day.atTime(14, 30)), reminderTimes(oneTime(true), day))
        assertEquals(emptyList<LocalDateTime>(), reminderTimes(oneTime(true), day.plusDays(1)))
    }

    @Test fun allDayOneTimeGoalHasNoReminder() {
        assertEquals(emptyList<LocalDateTime>(), reminderTimes(oneTime(false), day))
    }

    @Test fun dueOnlyWhileOpen() {
        val at = day.atTime(14, 30)
        assertEquals(listOf("o"), dueAt(listOf(oneTime(true)), at) { 0 }.map { it.id })
        assertEquals(emptyList<Rule>(), dueAt(listOf(oneTime(true)), at) { 1 })
    }

    @Test fun nudgesAreThreePerDay() {
        assertEquals(day.atTime(9, 0), nextNudge(day.atTime(8, 0)))
        assertEquals(day.atTime(17, 0), nextNudge(day.atTime(13, 0)))
        assertEquals(day.plusDays(1).atTime(9, 0), nextNudge(day.atTime(17, 0)))
    }

    @Test fun timedFlagSurvivesTheDatabase() {
        val prefs = NPlannerPreferences(FakeDao())
        prefs.edit().putString("rules", """[{"id":"o","name":"Arzt","days":[],"kind":"ONE_TIME","time":870,"oneTimeDate":"2026-12-20","timed":true}]""").commit()
        val back = npParseRules(prefs.getString("rules", "[]")!!)
        assertEquals(true, back.single().timed)
        assertEquals(870, back.single().timeMin)
    }

    @Test fun headsUpComesAnHourAndAQuarterBefore() {
        val rule = oneTime(true)
        assertEquals(listOf(day.atTime(13, 30) to 60, day.atTime(14, 15) to 15), leadTimes(rule, day))
        assertEquals(listOf("o" to 15), leadDueAt(listOf(rule), day.atTime(14, 15)) { 0 }.map { it.first.id to it.second })
        assertEquals(emptyList<Pair<Rule, Int>>(), leadDueAt(listOf(rule), day.atTime(14, 15)) { 1 })
    }

    @Test fun noHeadsUpBeforeSevenInTheMorning() {
        val early = Rule("e", "Zug", setOf(1, 2, 3, 4, 5, 6, 7), kind = RuleKind.FIXED, timeMin = 7 * 60 + 20)
        assertEquals(listOf(day.atTime(7, 5) to 15), leadTimes(early, day))
    }

    @Test fun untimedAndIntervalGoalsGetNoHeadsUp() {
        assertEquals(emptyList<Pair<LocalDateTime, Int>>(), leadTimes(oneTime(false), day))
        assertEquals(emptyList<Pair<LocalDateTime, Int>>(), leadTimes(Rule("i", "x", setOf(1, 2, 3, 4, 5, 6, 7), kind = RuleKind.INTERVAL), day))
    }
}

class NPlannerRepeatTest {
    private val all = (1..7).toSet()
    private fun rule(unit: String, every: Int, from: String, days: Set<Int> = all) =
        Rule("r", "R", days, kind = RuleKind.ALLDAY, repeatUnit = unit, repeatEvery = every, repeatFrom = from)

    @Test fun weeklyDefaultStillUsesTheWeekdays() {
        assertEquals(true, Rule("r", "R", setOf(1)).occursOn(LocalDate.of(2026, 12, 14)))
        assertEquals(false, Rule("r", "R", setOf(1)).occursOn(LocalDate.of(2026, 12, 15)))
    }

    @Test fun everyTwoWeeksSkipsTheWeekInBetween() {
        val r = rule("WEEK", 2, "2026-12-14", setOf(1))
        assertEquals(listOf(true, false, true), listOf(14, 21, 28).map { r.occursOn(LocalDate.of(2026, 12, it)) })
        assertEquals(false, r.occursOn(LocalDate.of(2026, 11, 30)))
    }

    @Test fun monthlyUsesTheDayOfTheStartAndShortMonths() {
        val r = rule("MONTH", 1, "2026-01-31")
        assertEquals(true, r.occursOn(LocalDate.of(2026, 2, 28)))
        assertEquals(true, r.occursOn(LocalDate.of(2026, 3, 31)))
        assertEquals(false, r.occursOn(LocalDate.of(2026, 3, 30)))
        assertEquals(false, r.occursOn(LocalDate.of(2025, 12, 31)))
    }

    @Test fun yearlyHitsTheSameDayEachYear() {
        val r = rule("YEAR", 1, "2024-02-29")
        assertEquals(true, r.occursOn(LocalDate.of(2027, 2, 28)))
        assertEquals(true, r.occursOn(LocalDate.of(2028, 2, 29)))
        assertEquals(false, r.occursOn(LocalDate.of(2027, 3, 1)))
    }

    @Test fun repeatSurvivesTheDatabase() {
        val prefs = NPlannerPreferences(FakeDao())
        prefs.edit().putString("rules", """[{"id":"r","name":"R","days":[1,2,3,4,5,6,7],"kind":"ALLDAY","repeatUnit":"MONTH","repeatEvery":1,"repeatFrom":"2026-12-15"}]""").commit()
        val back = npParseRules(prefs.getString("rules", "[]")!!).single()
        assertEquals("MONTH" to "2026-12-15", back.repeatUnit to back.repeatFrom)
    }
}

class NPlannerStatsTest {
    private val today = LocalDate.of(2026, 12, 15)

    @Test fun statsCountOnlyDaysTheGoalAppliedOn() {
        val mondays = Rule("m", "Montags", setOf(1), kind = RuleKind.ALLDAY)
        val doneAlways = taskStats(listOf(mondays), today, 30) { _, _ -> true }.single()
        assertEquals(5, doneAlways.total)
        assertEquals(100, doneAlways.percent)
        val half = taskStats(listOf(mondays), today, 30) { _, d -> d.dayOfMonth % 2 == 0 }.single()
        assertEquals(3, half.done)
        assertEquals(60, half.percent)
    }

    @Test fun statsIgnoreDaysBeforeCreationAndOneTimeGoals() {
        val young = Rule("y", "Neu", (1..7).toSet(), kind = RuleKind.ALLDAY, createdDate = "2026-12-10")
        assertEquals(6, taskStats(listOf(young), today, 30) { _, _ -> false }.single().total)
        val once = Rule("o", "Einmal", emptySet(), kind = RuleKind.ONE_TIME, oneTimeDate = "2026-12-01")
        assertEquals(emptyList<TaskStat>(), taskStats(listOf(once), today, 30) { _, _ -> true })
    }

    @Test fun weeklyReviewNotificationIsOnSundayEvening() {
        assertEquals(LocalDate.of(2026, 12, 20).atTime(18, 0), nextWeeklyReview(LocalDate.of(2026, 12, 15).atTime(9, 0)))
        assertEquals(LocalDate.of(2026, 12, 27).atTime(18, 0), nextWeeklyReview(LocalDate.of(2026, 12, 20).atTime(18, 0)))
    }
}

class NPlannerWriteFailureTest {
    @Test fun failedWriteRollsTheMirrorBackAndTellsTheUser() {
        val dao = FakeDao()
        val prefs = NPlannerPreferences(dao)
        fun set(id: String) = JSONArray().put(JSONObject().put("id", id).put("exerciseId", "e").put("date", "2026-12-15")).toString()
        prefs.edit().putString("exercise_logs_v1", set("a")).commit()
        var told = 0
        NPlannerPreferences.onWriteError = { told++ }
        dao.failWrites = true
        assertEquals(false, prefs.edit().putString("exercise_logs_v1", set("b")).commit())
        NPlannerPreferences.flush()
        NPlannerPreferences.onWriteError = null
        assertEquals(1, told)
        assertEquals("a", JSONArray(prefs.getString("exercise_logs_v1", null)).getJSONObject(0).getString("id"))
        dao.failWrites = false
        prefs.edit().putString("exercise_logs_v1", set("c")).commit()
        assertEquals("c", JSONArray(prefs.getString("exercise_logs_v1", null)).getJSONObject(0).getString("id"))
    }
}

class NPlannerUnzipTest {
    private fun zipOf(vararg entries: Pair<String, String>) = java.io.File.createTempFile("backup", ".zip").also { f ->
        java.util.zip.ZipOutputStream(f.outputStream()).use { z -> entries.forEach { (n, c) -> z.putNextEntry(java.util.zip.ZipEntry(n)); z.write(c.toByteArray()); z.closeEntry() } }
    }
    private fun dir() = java.nio.file.Files.createTempDirectory("restore").toFile()

    @Test fun unpacksFilesAndFolders() {
        val target = dir()
        unzipInto(zipOf("nplanner_room_v1.db" to "db", "shared_prefs/a.xml" to "<map/>"), target)
        assertEquals("db", java.io.File(target, "nplanner_room_v1.db").readText())
        assertEquals("<map/>", java.io.File(target, "shared_prefs/a.xml").readText())
    }

    @Test fun refusesAnEntryThatEscapesTheFolder() {
        val target = dir()
        val evil = java.io.File(target.parentFile, "evil-" + target.name + ".txt")
        val failed = runCatching { unzipInto(zipOf("../" + evil.name to "x"), target) }.isFailure
        assertEquals(true, failed)
        assertEquals(false, evil.exists())
    }
}
