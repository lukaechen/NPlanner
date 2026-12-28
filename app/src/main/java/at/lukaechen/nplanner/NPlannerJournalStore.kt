package at.lukaechen.nplanner

import android.content.SharedPreferences
import java.time.LocalDate

private const val QUESTIONS = "journal:q"
private const val ENTRY = "journal:e:"
private const val WEEK = "journal:w:"
private const val PIN = "journal:pin"
private const val DISMISSED = "journal_dismissed"
private const val FINGERPRINT = "journal_fingerprint"
private const val REMIND = "journal_remind"
private const val REMIND_MINUTE = "journal_remind_min"
private const val FAILS = "journal_fails"
private const val LOCK_UNTIL = "journal_lock_until"

/** A damaged stored value reads as missing but is never written over. */
internal class JournalStore(private val prefs: SharedPreferences) {
    fun questions(starter: () -> List<JQuestion>): List<JQuestion> {
        val raw = prefs.getString(QUESTIONS, null) ?: return starter().also(::saveQuestions)
        return questionsFromJson(raw).orEmpty()
    }

    fun questionsDamaged(): Boolean = prefs.getString(QUESTIONS, null).let { it != null && questionsFromJson(it) == null }

    fun saveQuestions(q: List<JQuestion>) {
        if (questionsDamaged()) return
        prefs.edit().putString(QUESTIONS, questionsToJson(q)).apply()
    }

    fun entry(day: LocalDate): JEntry? = prefs.getString(ENTRY + day, null)?.let(::entryFromJson)

    fun entryDamaged(day: LocalDate): Boolean = prefs.getString(ENTRY + day, null).let { it != null && entryFromJson(it) == null }

    fun save(entry: JEntry) {
        if (entryDamaged(entry.day)) return
        prefs.edit().putString(ENTRY + entry.day, entryToJson(entry)).apply()
    }

    fun entries(): List<JEntry> = all(ENTRY)

    /** Weekly answers, kept apart from the evenings; [JEntry.day] is the week's Monday. */
    fun week(monday: LocalDate): JEntry? = prefs.getString(WEEK + monday, null)?.let(::entryFromJson)

    fun weekDamaged(monday: LocalDate): Boolean = prefs.getString(WEEK + monday, null).let { it != null && entryFromJson(it) == null }

    fun saveWeek(e: JEntry) {
        if (weekDamaged(e.day)) return
        prefs.edit().putString(WEEK + e.day, entryToJson(e)).apply()
    }

    fun weeks(): List<JEntry> = all(WEEK)

    private fun all(prefix: String): List<JEntry> =
        prefs.withPrefix(prefix).values.mapNotNull { (it as? String)?.let(::entryFromJson) }.sortedBy { it.day }

    var pin: String?
        get() = prefs.getString(PIN, null)
        set(v) = prefs.edit().putString(PIN, v).apply()

    /** The day whose "still open" row was dismissed. */
    var dismissed: String?
        get() = prefs.getString(DISMISSED, null)
        set(v) = prefs.edit().putString(DISMISSED, v).apply()

    var fingerprint: Boolean
        get() = prefs.getBoolean(FINGERPRINT, false)
        set(v) = prefs.edit().putBoolean(FINGERPRINT, v).apply()

    var remind: Boolean
        get() = prefs.getBoolean(REMIND, false)
        set(v) = prefs.edit().putBoolean(REMIND, v).apply()

    var remindMinute: Int
        get() = prefs.getInt(REMIND_MINUTE, 21 * 60)
        set(v) = prefs.edit().putInt(REMIND_MINUTE, v).apply()

    /** Wrong PINs in a row. */
    var fails: Int
        get() = prefs.getInt(FAILS, 0)
        set(v) = prefs.edit().putInt(FAILS, v).apply()

    /** Wall-clock end of the current wait. */
    var lockUntil: Long
        get() = prefs.getLong(LOCK_UNTIL, 0L)
        set(v) = prefs.edit().putLong(LOCK_UNTIL, v).apply()
}

/** Asked in every weekly review; not part of the editable questions. */
internal fun weekChangeQuestion() = JQuestion("week_change", npString(R.string.np_j_q_week_change), JType.TEXT, JRhythm.WEEKLY)

/** Ids are stored in the entries: never change or reuse one. */
internal fun starterQuestions(): List<JQuestion> {
    fun scale(id: String, text: Int, rhythm: JRhythm, low: String = "", high: String = "") =
        JQuestion(id, npString(text), JType.SCALE, rhythm, low = low, high = high)
    fun choice(id: String, text: Int, type: JType, rhythm: JRhythm, options: Int) =
        JQuestion(id, npString(text), type, rhythm, npString(options).split('|'))
    fun plain(id: String, text: Int, rhythm: JRhythm, type: JType = JType.TEXT) = JQuestion(id, npString(text), type, rhythm)
    fun deep(id: String, text: Int) = plain(id, text, JRhythm.DEEP)

    val notAtAll = npString(R.string.np_j_scale_not_at_all)
    val very = npString(R.string.np_j_scale_very)
    val daily = JRhythm.DAILY
    val rotating = JRhythm.ROTATING
    val weekly = JRhythm.WEEKLY
    return listOf(
        scale("meaning", R.string.np_j_q_meaning, daily, notAtAll, very),
        scale("mood", R.string.np_j_q_mood, daily, npString(R.string.np_j_scale_very_bad), npString(R.string.np_j_scale_very_good)),
        scale("connected", R.string.np_j_q_connected, daily, notAtAll, very),
        choice("energy_gain", R.string.np_j_q_energy_gain, JType.MULTI, daily, R.string.np_j_o_energy_gain),
        choice("energy_drain", R.string.np_j_q_energy_drain, JType.MULTI, daily, R.string.np_j_o_energy_drain),
        plain("went_well", R.string.np_j_q_went_well, daily),

        scale("autonomy", R.string.np_j_q_autonomy, rotating),
        scale("competence", R.string.np_j_q_competence, rotating),
        scale("presence", R.string.np_j_q_presence, rotating),
        plain("authentic", R.string.np_j_q_authentic, rotating, JType.YESNO),
        plain("self_care", R.string.np_j_q_self_care, rotating, JType.YESNO),
        choice("word", R.string.np_j_q_word, JType.SINGLE, rotating, R.string.np_j_o_word),
        choice("needed", R.string.np_j_q_needed, JType.MULTI, rotating, R.string.np_j_o_needed),
        plain("grateful", R.string.np_j_q_grateful, rotating),
        plain("keep_moment", R.string.np_j_q_keep_moment, rotating),
        plain("surprised", R.string.np_j_q_surprised, rotating),
        plain("avoided", R.string.np_j_q_avoided, rotating),
        plain("did_good", R.string.np_j_q_did_good, rotating),
        plain("next_step", R.string.np_j_q_next_step, rotating),
        plain("friend_advice", R.string.np_j_q_friend_advice, rotating),

        scale("week_content", R.string.np_j_q_week_content, weekly),
        plain("week_proud", R.string.np_j_q_week_proud, weekly),

        deep("deep_myself", R.string.np_j_q_deep_myself),
        deep("deep_unjudged", R.string.np_j_q_deep_unjudged),
        deep("deep_shown_trait", R.string.np_j_q_deep_shown_trait),
        deep("deep_old_belief", R.string.np_j_q_deep_old_belief),
        deep("deep_remembered", R.string.np_j_q_deep_remembered),
        deep("deep_time_values", R.string.np_j_q_deep_time_values),
        deep("deep_regret", R.string.np_j_q_deep_regret),
        deep("deep_postponed", R.string.np_j_q_deep_postponed),
        deep("deep_admit", R.string.np_j_q_deep_admit),
        deep("deep_let_go", R.string.np_j_q_deep_let_go),
        deep("deep_unsaid", R.string.np_j_q_deep_unsaid),
        deep("deep_bothered", R.string.np_j_q_deep_bothered),
        deep("deep_help", R.string.np_j_q_deep_help),
        deep("deep_grown", R.string.np_j_q_deep_grown),
        deep("deep_future_self", R.string.np_j_q_deep_future_self),
        deep("deep_good_week", R.string.np_j_q_deep_good_week),
    )
}
