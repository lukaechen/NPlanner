package at.lukaechen.nplanner

import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/** Parses the stored "rules" JSON. Shared by the app and the home screen widgets. */
internal fun npParseRules(raw: String): List<Rule> = JSONArray(raw).let { a ->
    (0 until a.length()).map { i ->
        val o = a.getJSONObject(i)
        val d = o.getJSONArray("days")
        Rule(
            id = o.getString("id"),
            name = o.getString("name"),
            days = (0 until d.length()).map { d.getInt(it) }.toSet(),
            kind = runCatching { RuleKind.valueOf(o.optString("kind", "ALLDAY")) }.getOrDefault(RuleKind.ALLDAY),
            timeMin = o.optInt("time", 8 * 60),
            everyMin = o.optInt("every", 120),
            fromMin = o.optInt("from", 8 * 60),
            toMin = o.optInt("to", 20 * 60),
            weeklyTarget = o.optInt("weeklyTarget", 1).coerceIn(1, 14),
            createdDate = o.optString("createdDate", ""),
            oneTimeDate = o.optString("oneTimeDate", ""),
            archived = o.optBoolean("archived", false),
            optional = o.optBoolean("optional", false),
            timed = o.optBoolean("timed", false),
            repeatUnit = o.optString("repeatUnit", ""),
            repeatEvery = o.optInt("repeatEvery", 1).coerceIn(1, 52),
            repeatFrom = o.optString("repeatFrom", "")
        )
    }
}

internal data class TaskStat(val name: String, val done: Int, val total: Int) {
    val percent: Int get() = if (total == 0) 0 else (done * 100 + total / 2) / total
}

/** Per goal: on how many of the last [days] days (up to [today]) it applied and on how many it was done. Goals without any such day are left out. */
internal fun taskStats(rules: List<Rule>, today: LocalDate, days: Int, isDone: (Rule, LocalDate) -> Boolean): List<TaskStat> =
    rules.filter { !it.archived && it.kind != RuleKind.WEEKLY && it.kind != RuleKind.ONE_TIME }.mapNotNull { rule ->
        val created = runCatching { LocalDate.parse(rule.createdDate) }.getOrNull()
        val applicable = (0 until days).map { today.minusDays(it.toLong()) }
            .filter { (created == null || !it.isBefore(created)) && rule.occursOn(it) }
        if (applicable.isEmpty()) null else TaskStat(rule.name, applicable.count { isDone(rule, it) }, applicable.size)
    }

/** The next timed, still open required goal from [nowMin] on (null when none is left today). */
internal fun nextTimedGoal(mandatoryDaily: List<Rule>, count: (Rule) -> Int, nowMin: Int): Pair<Rule, Int>? =
    mandatoryDaily
        .filter { count(it) < totalOf(it) }
        .mapNotNull { r -> nextTime(r, count(r))?.let { t -> r to t } }
        .filter { it.second >= nowMin }
        .minByOrNull { it.second }

/** Status line under Today's progress display. */
internal fun todayStatus(open: Int, next: Pair<Rule, Int>?): String = when {
    open == 0 -> npString(R.string.np_d0e1ef5286dc)
    next != null -> npString(R.string.np_9886f3aa23b9, fmt(next.second), next.first.name)
    else -> npString(R.string.np_8ad305b002c2, open, if (open == 1) npString(R.string.np_bc96c191b7dd) else npString(R.string.np_72062a54a368))
}

/** What one tap changed, for haptics, sounds and the day-complete animation. */
internal data class NpToggleResult(val becameDone: Boolean, val becameUndone: Boolean, val dayFinished: Boolean)

/**
 * Today's goals and their done state for [date], read from and written to [prefs].
 * One source of truth for the app and the widgets, so ticking a goal off works the same in both.
 */
internal class NpDay(private val prefs: SharedPreferences, private val rules: List<Rule>, val date: LocalDate) {
    fun weekKey(rule: Rule, d: LocalDate = date) = "wk:${weekStartKey(d)}:${rule.id}"
    fun weekCountKey(rule: Rule, d: LocalDate = date) = "wk_cnt:${weekStartKey(d)}:${rule.id}"
    fun weeklyDayKey(rule: Rule, d: LocalDate = date) = "wk_day:${d}:${rule.id}"
    fun weeklyPauseKey(rule: Rule) = "wk_skip:${date}:${rule.id}"

    fun doneCount(rule: Rule, d: LocalDate = date): Int = when (rule.kind) {
        RuleKind.INTERVAL -> prefs.getInt("cnt:${d}:${rule.id}", 0).coerceIn(0, totalOf(rule))
        RuleKind.WEEKLY -> {
            val target = totalOf(rule)
            if (prefs.contains(weekCountKey(rule, d))) {
                prefs.getInt(weekCountKey(rule, d), 0).coerceIn(0, target)
            } else if (prefs.getBoolean(weekKey(rule, d), false)) {
                1
            } else {
                0
            }
        }
        else -> if (prefs.getBoolean("done:${d}:${rule.id}", false)) 1 else 0
    }

    fun doneTodayForWeekly(rule: Rule, d: LocalDate = date): Boolean = prefs.getBoolean(weeklyDayKey(rule, d), false)

    fun isWeeklyPaused(rule: Rule): Boolean = prefs.getBoolean(weeklyPauseKey(rule), false)

    fun oneTimeDue(rule: Rule): LocalDate? = rule.oneTimeDate.takeIf { it.isNotBlank() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

    private fun oneTimeDoneOn(rule: Rule): LocalDate? = prefs.getString("one_time_done_date:${rule.id}", "").orEmpty()
        .takeIf(String::isNotBlank)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

    /** Goals shown on Today: overdue one-time goals first, then by time. */
    val dailyRules: List<Rule> by lazy(LazyThreadSafetyMode.NONE) {
        rules.filter { rule ->
            if (rule.archived || rule.kind == RuleKind.WEEKLY) false
            else if (rule.kind == RuleKind.ONE_TIME) oneTimeDue(rule)?.let { !date.isBefore(it) } == true
            else rule.occursOn(date)
        }.sortedWith(compareBy<Rule> { if (it.kind == RuleKind.ONE_TIME && oneTimeDue(it)?.isBefore(date) == true) 0 else 1 }.thenBy { sortKey(it) })
    }

    val weeklyRules: List<Rule> by lazy(LazyThreadSafetyMode.NONE) { rules.filter { it.kind == RuleKind.WEEKLY && !it.archived } }

    fun progress(): TodayProgress = calculateTodayProgress(dailyRules, weeklyRules, { doneCount(it) }, { doneTodayForWeekly(it) }, ::isWeeklyPaused)

    fun weeklyProgressThroughDay(rule: Rule, d: LocalDate): Int {
        val weekStart = d.minusDays((d.dayOfWeek.value - 1).toLong())
        return (0L..(d.dayOfWeek.value - 1).toLong())
            .count { offset -> prefs.getBoolean(weeklyDayKey(rule, weekStart.plusDays(offset)), false) }
            .coerceIn(0, totalOf(rule))
    }

    fun daySnapshot(d: LocalDate): DaySnapshot {
        val allDailyForDay = rules.filter { r ->
            r.kind != RuleKind.WEEKLY &&
                (if (r.kind == RuleKind.ONE_TIME) {
                    val due = oneTimeDue(r)
                    val completedOn = oneTimeDoneOn(r)
                    due != null && !d.isBefore(due) && (completedOn == null || !d.isAfter(completedOn))
                } else r.occursOn(d)) &&
                (r.createdDate.isBlank() || r.createdDate <= d.toString())
        }
        val mandatoryDailyForDay = allDailyForDay.filterNot { it.optional }
        val weeklyOnDay = if (d.isAfter(date)) emptyList() else rules.asSequence()
            .filter { it.kind == RuleKind.WEEKLY && (it.createdDate.isBlank() || it.createdDate <= d.toString()) }
            .mapNotNull { rule ->
                val checked = doneTodayForWeekly(rule, d)
                val paused = prefs.getBoolean("wk_skip:${d}:${rule.id}", false)
                if (!checked && !paused && (d != date || rule.archived)) null
                else CalendarWeeklyEntry(rule.id, rule.name, weeklyProgressThroughDay(rule, d),
                    totalOf(rule), checked, paused)
            }.toList()
        // Flexible weekly goals are shown as x/target in the day details, but they do
        // not decide whether the day itself is complete.
        val doneDaily = mandatoryDailyForDay.count { doneCount(it, d) >= totalOf(it) }
        return DaySnapshot(
            date = d,
            done = doneDaily,
            total = mandatoryDailyForDay.size,
            dailyRules = allDailyForDay,
            weeklyEntries = weeklyOnDay
        )
    }

    fun snapshotItems(snap: DaySnapshot, d: LocalDate): JSONArray {
        val items = JSONArray()
        snap.dailyRules.forEach { r ->
            items.put(JSONArray().put(r.name).put(doneCount(r, d)).put(totalOf(r)).put(if (r.optional) 1 else 0))
        }
        snap.weeklyEntries.filter { it.checked || it.paused }.forEach { items.put(it.toSnapshotJson()) }
        return items
    }

    fun persistTodaySnapshot(d: LocalDate = date) {
        val snap = daySnapshot(d)
        val obj = JSONObject().put("done", snap.done).put("total", snap.total).put("items", snapshotItems(snap, d))
        prefs.edit().putString("snap:${d}", obj.toString()).apply()
    }

    fun readDayStatus(d: LocalDate): HistoryDay {
        if (d.isAfter(date)) return HistoryDay(d, DayCompletionState.NONE)
        val dayKey = d.toString()
        val daily by lazy(LazyThreadSafetyMode.NONE) {
            var done = 0
            var total = 0
            for (rule in rules) {
                if (rule.optional || rule.kind == RuleKind.WEEKLY ||
                    (rule.createdDate.isNotBlank() && rule.createdDate > dayKey)) continue
                val applies = if (rule.kind == RuleKind.ONE_TIME) {
                    val due = oneTimeDue(rule)
                    val completedOn = oneTimeDoneOn(rule)
                    due != null && !d.isBefore(due) && (completedOn == null || !d.isAfter(completedOn))
                } else rule.occursOn(d)
                if (!applies) continue
                total++
                if (doneCount(rule, d) >= totalOf(rule)) done++
            }
            done to total
        }
        fun hasWeeklyCheck(excluded: Set<String> = emptySet()) = rules.any { rule ->
            rule.kind == RuleKind.WEEKLY && rule.id !in excluded &&
                (rule.createdDate.isBlank() || rule.createdDate <= dayKey) && doneTodayForWeekly(rule, d)
        }
        fun state(done: Int, total: Int, weekly: Boolean) = HistoryDay(d, when {
            total > 0 && done >= total -> DayCompletionState.ALL
            done > 0 || weekly -> DayCompletionState.PARTIAL
            else -> DayCompletionState.NONE
        }, if (total > 0) (done.toFloat() / total).coerceIn(0f, 1f) else 0f, total > 0)
        if (d.isBefore(date)) {
            val raw = prefs.getString("snap:$dayKey", null)
            if (raw != null) {
                val status = runCatching {
                    val obj = JSONObject(raw)
                    val rows = obj.optJSONArray("items")
                    val savedWeeklyIds = mutableSetOf<String>()
                    var hasDailyRows = false
                    var weeklyChecked = false
                    var done = 0
                    var total = 0
                    for (i in 0 until (rows?.length() ?: 0)) {
                        val row = rows?.optJSONArray(i) ?: continue
                        val name = row.optString(0)
                        if (name.isBlank()) continue
                        val optional = row.optInt(3) == 1
                        val metadata = row.optJSONObject(4)
                        when {
                            metadata != null && metadata.optString("kind") == "weekly" -> {
                                savedWeeklyIds.add(metadata.optString("id"))
                                weeklyChecked = weeklyChecked || metadata.optBoolean("checked")
                            }
                            metadata == null && optional && name.endsWith(" (Wochenziel)") -> weeklyChecked = true
                            else -> {
                                hasDailyRows = true
                                if (!optional) {
                                    val target = row.optInt(2, 1)
                                    done += row.optInt(1).coerceAtMost(target)
                                    total += target
                                }
                            }
                        }
                    }
                    if (!hasDailyRows) {
                        done = runCatching { obj.getInt("done") }.getOrElse { daily.first }
                        total = runCatching { obj.getInt("total") }.getOrElse { daily.second }
                    }
                    state(done, total, weeklyChecked || hasWeeklyCheck(savedWeeklyIds))
                }.getOrNull()
                if (status != null) return status
            }
        }
        return state(daily.first, daily.second, hasWeeklyCheck())
    }

    /** Days in a row with every required goal done. An unfinished today does not break it; days without goals are skipped. */
    fun streak(): Int {
        if (rules.isEmpty()) return 0
        val earliest = rules.mapNotNull { runCatching { LocalDate.parse(it.createdDate) }.getOrNull() }.minOrNull()
        var d = date
        var days = 0
        // shortcut: looks back at most ten years, the same limit as the frozen history.
        repeat(3650) {
            val status = readDayStatus(d)
            if (status.hasGoals) {
                if (status.state == DayCompletionState.ALL) days++ else if (d != date) return days
            }
            d = d.minusDays(1)
            if (earliest != null && d.isBefore(earliest)) return days
        }
        return days
    }

    /** Pauses a weekly goal for today, or lifts the pause. Null = nothing changed. */
    fun toggleWeeklyPause(rule: Rule): NpToggleResult? {
        if (rule.kind != RuleKind.WEEKLY || rule.archived || doneTodayForWeekly(rule)) return null
        val paused = isWeeklyPaused(rule)
        if (!paused && doneCount(rule) >= totalOf(rule)) return null
        val wasComplete = progress().complete
        val editor = prefs.edit()
        if (paused) editor.remove(weeklyPauseKey(rule)) else editor.putBoolean(weeklyPauseKey(rule), true)
        editor.apply()
        persistTodaySnapshot(date)
        return NpToggleResult(!paused, paused, !paused && !wasComplete && progress().complete)
    }

    /** One step up or down on a weekly goal. Null = nothing changed. */
    fun stepWeeklyRule(rule: Rule, delta: Int, testMode: Boolean): NpToggleResult? {
        if (isWeeklyPaused(rule)) return null
        val wasDayComplete = progress().complete
        val target = totalOf(rule)
        val current = doneCount(rule)
        val checkedToday = doneTodayForWeekly(rule)
        val e = prefs.edit()

        if (testMode) {
            val next = (current + delta).coerceIn(0, target)
            if (next == current) return null
            e.putInt(weekCountKey(rule), next)
            e.putBoolean(weekKey(rule), next >= target)
            if (delta > 0) {
                e.putBoolean(weeklyDayKey(rule), true)
            } else if (next == 0) {
                e.putBoolean(weeklyDayKey(rule), false)
            }
            e.apply()
            persistTodaySnapshot(date)
            return NpToggleResult(
                becameDone = delta > 0,
                becameUndone = delta < 0,
                dayFinished = delta > 0 && !wasDayComplete && progress().complete
            )
        }
        if (delta > 0 && !checkedToday && current < target) {
            val next = (current + 1).coerceIn(0, target)
            e.putInt(weekCountKey(rule), next)
            e.putBoolean(weekKey(rule), next >= target)
            e.putBoolean(weeklyDayKey(rule), true)
            e.apply()
            persistTodaySnapshot(date)
            return NpToggleResult(becameDone = true, becameUndone = false, dayFinished = !wasDayComplete && progress().complete)
        }
        if (delta < 0 && checkedToday && current > 0) {
            val next = (current - 1).coerceIn(0, target)
            e.putInt(weekCountKey(rule), next)
            e.putBoolean(weekKey(rule), next >= target)
            e.putBoolean(weeklyDayKey(rule), false)
            e.apply()
            persistTodaySnapshot(date)
            return NpToggleResult(becameDone = false, becameUndone = true, dayFinished = false)
        }
        return null
    }

    /** Ticks a goal off or back on, exactly like a tap on Today. Null = nothing changed. */
    fun toggle(rule: Rule, testMode: Boolean): NpToggleResult? {
        val e = prefs.edit()
        var becameDone = false
        var becameUndone = false
        when (rule.kind) {
            RuleKind.INTERVAL -> {
                val c = doneCount(rule)
                val total = totalOf(rule)
                val next = if (c >= total) c - 1 else c + 1
                e.putInt("cnt:${date}:${rule.id}", next)
                becameDone = next > c
                becameUndone = next < c
            }
            RuleKind.WEEKLY -> return stepWeeklyRule(rule, if (doneTodayForWeekly(rule)) -1 else 1, testMode)
            else -> {
                val wasDone = doneCount(rule) >= totalOf(rule)
                e.putBoolean("done:${date}:${rule.id}", !wasDone)
                if (rule.kind == RuleKind.ONE_TIME) e.putString("one_time_done_date:${rule.id}", if (!wasDone) date.toString() else "")
                becameDone = !wasDone
                becameUndone = wasDone
            }
        }
        val wasDayComplete = progress().complete
        e.apply()
        persistTodaySnapshot(date)
        return NpToggleResult(becameDone, becameUndone, becameDone && !wasDayComplete && progress().complete)
    }
}
