package at.lukaechen.nplanner

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Home screen widgets. There is one widget per kind; each one can be resized by the launcher from 1x1 up
 * and lays itself out for the size it gets (SizeMode.Exact).
 */
internal object NpWidgets {
    const val EXTRA_PAGE = "np_widget_page"
    const val EXTRA_WORKOUT = "np_widget_workout"
    const val EXTRA_MODE = "np_widget_mode"
    /** Bumped on every refresh, so a running widget session recomposes and reads the store again. */
    val REVISION = intPreferencesKey("np_revision")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private fun all(): List<GlanceAppWidget> =
        listOf(NpProgressWidget(), NpTasksWidget(), NpNextTaskWidget(), NpHistoryWidget(), NpTrainingWidget())

    /** Redraws every placed widget with the current data. */
    suspend fun refresh(context: Context) {
        val manager = GlanceAppWidgetManager(context)
        all().forEach { widget ->
            runCatching {
                manager.getGlanceIds(widget.javaClass).forEach { id ->
                    updateAppWidgetState(context, id) { it[REVISION] = (it[REVISION] ?: 0) + 1 }
                    widget.update(context, id)
                }
            }
        }
    }

    fun refreshAsync(context: Context) {
        val app = context.applicationContext
        scope.launch { refresh(app) }
    }

    fun openApp(context: Context, page: Int, workoutId: String? = null, mode: WorkoutLoggingMode? = null): Action =
        actionStartActivity(Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_PAGE, page)
            // Unique data per target, so the system keeps one PendingIntent per button instead of reusing the first.
            data = android.net.Uri.parse("nplanner://widget/$page/${workoutId ?: "-"}/${mode?.name ?: "-"}")
            if (workoutId != null && mode != null) {
                putExtra(EXTRA_WORKOUT, workoutId)
                putExtra(EXTRA_MODE, mode.name)
            }
        })
}

/** Ticks a goal off or on from a widget, with the same logic as a tap on Today. */
class NpToggleGoalAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val ruleId = parameters[RULE_ID] ?: return
        val data = NpWidgetData(context)
        val rule = data.rules.firstOrNull { it.id == ruleId } ?: return
        val result = data.day.toggle(rule, data.testMode)
        NPlannerStore.flush()
        if (result?.becameDone == true && data.prefs.getBoolean("reward_sounds", true)) {
            NPlannerChime.play(context, data.day.progress().done, result.dayFinished)
        }
        NpWidgets.refresh(context)
    }

    companion object { val RULE_ID = ActionParameters.Key<String>("rule_id") }
}

// ---------- Shared pieces ----------

private val npInk = ColorProvider(NpWidgetColors.ink)
private val npMuted = ColorProvider(NpWidgetColors.muted)
private val npAccent = ColorProvider(NpWidgetColors.accent)

private fun bodyStyle(color: ColorProvider = npInk, size: Float = 13f, bold: Boolean = false, align: TextAlign = TextAlign.Start) =
    TextStyle(color = color, fontSize = size.sp, fontWeight = if (bold) FontWeight.Medium else FontWeight.Normal, textAlign = align)

private fun captionStyle(color: ColorProvider = npMuted, align: TextAlign = TextAlign.Start) =
    TextStyle(color = color, fontSize = 11.sp, fontWeight = FontWeight.Medium, textAlign = align)

/** Reads the revision, so every refresh recomposes; then loads the data fresh from the store. */
@Composable
private fun rememberWidgetData(): NpWidgetData {
    currentState<Preferences>()[NpWidgets.REVISION]
    return NpWidgetData(LocalContext.current)
}

@Composable
private fun WidgetFrame(onClick: Action?, padding: Float, content: @Composable () -> Unit) {
    var modifier = GlanceModifier.fillMaxSize().appWidgetBackground().background(ImageProvider(R.drawable.np_widget_bg))
        .padding(padding.dp)
    if (onClick != null) modifier = modifier.clickable(onClick)
    Box(modifier) { content() }
}

@Composable
private fun Picture(bitmapAndSize: Pair<android.graphics.Bitmap, Pair<Float, Float>>, description: String?) {
    val (bmp, size) = bitmapAndSize
    Image(ImageProvider(bmp), description, GlanceModifier.size(size.first.dp, size.second.dp))
}

@Composable
private fun CheckButton(goal: NpWidgetGoal, sizeDp: Float = 26f) {
    val res = when {
        goal.done -> R.drawable.np_widget_check_on
        goal.optional -> R.drawable.np_widget_check_optional
        else -> R.drawable.np_widget_check_off
    }
    Image(ImageProvider(res), goal.rule.name, GlanceModifier.size(sizeDp.dp)
        .clickable(actionRunCallback<NpToggleGoalAction>(actionParametersOf(NpToggleGoalAction.RULE_ID to goal.rule.id))))
}

/** One goal: check button, name and time or count. The whole row toggles. */
@Composable
private fun GoalRow(goal: NpWidgetGoal, data: NpWidgetData, showChip: Boolean) {
    val toggle = actionRunCallback<NpToggleGoalAction>(actionParametersOf(NpToggleGoalAction.RULE_ID to goal.rule.id))
    Row(GlanceModifier.fillMaxWidth().padding(vertical = 5.dp).clickable(toggle), verticalAlignment = Alignment.CenterVertically) {
        CheckButton(goal, 22f)
        Spacer(GlanceModifier.width(10.dp))
        Text(goal.rule.name, GlanceModifier.defaultWeight(), bodyStyle(if (goal.done) npMuted else npInk), maxLines = 1)
        val chip = goal.chip
        if (showChip && chip != null) {
            Spacer(GlanceModifier.width(8.dp))
            // Red only for what is due now, like in the app.
            val due = !goal.done && goal.time != null && goal.time <= data.nowMin
            Text(chip, style = captionStyle(if (due) npAccent else npMuted), maxLines = 1)
        }
    }
}

/** Rough cell count of the launcher grid for a size in dp. */
private fun cells(dp: Float): Int = when { dp < 100f -> 1; dp < 180f -> 2; dp < 260f -> 3; else -> 4 }

private fun widgetPadding(w: Float, h: Float) = if (w < 100f || h < 100f) 8f else 14f

// ---------- 1. Daily progress ----------

class NpProgressWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact
    override suspend fun provideGlance(context: Context, id: GlanceId) = provideContent {
        val data = rememberWidgetData()
        val size = LocalSize.current
        val context = LocalContext.current
        val bmp = npRenderProgress(context, data, size.width.value, size.height.value)
        Box(GlanceModifier.fillMaxSize().appWidgetBackground().background(ImageProvider(R.drawable.np_widget_bg))
            .clickable(NpWidgets.openApp(context, 0))) {
            Image(ImageProvider(bmp), data.status, GlanceModifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
        }
    }
}

class NpProgressWidgetReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = NpProgressWidget() }

// ---------- 2. Today's tasks ----------

class NpTasksWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact
    override suspend fun provideGlance(context: Context, id: GlanceId) = provideContent {
        val data = rememberWidgetData()
        val size = LocalSize.current
        val w = size.width.value
        val h = size.height.value
        val context = LocalContext.current
        val pad = widgetPadding(w, h)
        val open = NpWidgets.openApp(context, 0)
        WidgetFrame(null, pad) {
            when {
                // 1x1: the count; a tap opens Today.
                cells(w) == 1 && cells(h) == 1 -> Box(GlanceModifier.fillMaxSize().clickable(open), contentAlignment = Alignment.Center) {
                    Picture(npCountBitmap(context, data, w - pad * 2, (h - pad * 2) * .6f), data.status)
                }
                // One row high: the next open goal to tick off, the count on the right when there is room.
                cells(h) == 1 -> Row(GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    val next = data.nextGoal
                    if (next == null) {
                        Text(npString(R.string.np_widget_all_done), GlanceModifier.defaultWeight().clickable(open), bodyStyle(npMuted), maxLines = 1)
                    } else {
                        Box(GlanceModifier.defaultWeight()) { GoalRow(next, data, cells(w) >= 3) }
                    }
                    if (cells(w) >= 2) {
                        Spacer(GlanceModifier.width(10.dp))
                        Box(GlanceModifier.clickable(open)) { Picture(npCountBitmap(context, data, 70f, h - pad * 2 - 8f), null) }
                    }
                }
                // Two rows and more: count on top, all of today's goals below as a scrolling list.
                else -> Column(GlanceModifier.fillMaxSize()) {
                    Row(GlanceModifier.fillMaxWidth().clickable(open), verticalAlignment = Alignment.CenterVertically) {
                        Picture(npCountBitmap(context, data, (w - pad * 2) * .6f, if (h < 180f) 26f else 38f), null)
                        Spacer(GlanceModifier.defaultWeight())
                        Text(npString(R.string.np_2ae2ac311151), style = captionStyle(), maxLines = 1)
                    }
                    Spacer(GlanceModifier.height(6.dp))
                    if (data.goals.isEmpty()) {
                        Text(npString(R.string.np_widget_empty), style = bodyStyle(npMuted))
                    } else {
                        LazyColumn(GlanceModifier.fillMaxWidth().defaultWeight()) {
                            items(data.goals, itemId = { it.rule.id.hashCode().toLong() }) { goal ->
                                GoalRow(goal, data, cells(w) >= 2)
                            }
                        }
                    }
                }
            }
        }
    }
}

class NpTasksWidgetReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = NpTasksWidget() }

// ---------- 3. Next task ----------

class NpNextTaskWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact
    override suspend fun provideGlance(context: Context, id: GlanceId) = provideContent {
        val data = rememberWidgetData()
        val size = LocalSize.current
        val w = size.width.value
        val h = size.height.value
        val context = LocalContext.current
        val pad = widgetPadding(w, h)
        val open = NpWidgets.openApp(context, 0)
        val next = data.nextGoal
        WidgetFrame(null, pad) {
            if (next == null) {
                Column(GlanceModifier.fillMaxSize().clickable(open), verticalAlignment = Alignment.CenterVertically,
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(ImageProvider(R.drawable.np_widget_check_on), null, GlanceModifier.size(if (h < 100f) 22.dp else 30.dp))
                    if (w >= 100f || h >= 100f) {
                        Spacer(GlanceModifier.height(6.dp))
                        Text(npString(R.string.np_widget_all_done), style = bodyStyle(npMuted, align = TextAlign.Center), maxLines = 2)
                    }
                }
                return@WidgetFrame
            }
            val due = next.time != null && next.time <= data.nowMin
            val timeText = next.time?.let { fmt(it) }
            when {
                // 1x1: big check button, time (or name) below.
                cells(w) == 1 && cells(h) == 1 -> Column(GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically,
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    CheckButton(next, 28f)
                    Spacer(GlanceModifier.height(4.dp))
                    Text(timeText ?: next.rule.name, GlanceModifier.clickable(open),
                        captionStyle(if (due) npAccent else npInk, TextAlign.Center), maxLines = 1)
                }
                // One row high: check, then time and name.
                cells(h) == 1 -> Row(GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    CheckButton(next, 28f)
                    Spacer(GlanceModifier.width(10.dp))
                    Column(GlanceModifier.defaultWeight().clickable(open)) {
                        if (timeText != null) Text(timeText, style = captionStyle(if (due) npAccent else npMuted), maxLines = 1)
                        Text(next.rule.name, style = bodyStyle(bold = true), maxLines = 1)
                    }
                }
                // Larger: caption, time in the heading font, name, check button; then the goals after it.
                else -> Column(GlanceModifier.fillMaxSize()) {
                    Text(npString(R.string.np_widget_next_caption), GlanceModifier.clickable(open), captionStyle(), maxLines = 1)
                    Spacer(GlanceModifier.height(4.dp))
                    Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(GlanceModifier.defaultWeight().clickable(open)) {
                            if (timeText != null) {
                                Picture(npHeadingBitmap(context, data, timeText, (w - pad * 2) * .7f, if (h < 180f) 30f else 44f,
                                    if (due) NpWidgetColors.accent else NpWidgetColors.ink), timeText)
                            }
                            Text(next.rule.name, style = bodyStyle(size = 15f, bold = true), maxLines = if (cells(h) >= 3) 2 else 1)
                            if (cells(h) >= 3) Text(scheduleLabel(next.rule), style = captionStyle(), maxLines = 1)
                        }
                        Spacer(GlanceModifier.width(8.dp))
                        CheckButton(next, 34f)
                    }
                    val after = data.goalsAfterNext((cells(h) - 2).coerceAtLeast(0) * 2)
                    if (after.isNotEmpty()) {
                        Spacer(GlanceModifier.height(8.dp))
                        Text(npString(R.string.np_widget_then).uppercase(npLocale()), style = captionStyle(), maxLines = 1)
                        after.forEach { GoalRow(it, data, cells(w) >= 2) }
                    }
                }
            }
        }
    }
}

class NpNextTaskWidgetReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = NpNextTaskWidget() }

// ---------- 4. History ----------

class NpHistoryWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact
    override suspend fun provideGlance(context: Context, id: GlanceId) = provideContent {
        val data = rememberWidgetData()
        val size = LocalSize.current
        val context = LocalContext.current
        val bmp = npRenderHistory(context, data, size.width.value, size.height.value)
        Box(GlanceModifier.fillMaxSize().appWidgetBackground().background(ImageProvider(R.drawable.np_widget_bg))
            .clickable(NpWidgets.openApp(context, 1))) {
            Image(ImageProvider(bmp), npString(R.string.np_widget_history_name), GlanceModifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
        }
    }
}

class NpHistoryWidgetReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = NpHistoryWidget() }

// ---------- 5. Training ----------

/** Frosted pill like the app's glass buttons (no blur on the home screen: flat tint plus hairline). */
@Composable
private fun GlassPill(label: String, action: Action, modifier: GlanceModifier = GlanceModifier, compact: Boolean = false) {
    Box(modifier.background(ImageProvider(R.drawable.np_widget_pill)).clickable(action)
        .padding(horizontal = if (compact) 10.dp else 14.dp, vertical = if (compact) 5.dp else 8.dp),
        contentAlignment = Alignment.Center) {
        Text(label, style = bodyStyle(size = if (compact) 12f else 13f, bold = true, align = TextAlign.Center), maxLines = 1)
    }
}

class NpTrainingWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact
    override suspend fun provideGlance(context: Context, id: GlanceId) = provideContent {
        val data = rememberWidgetData()
        val size = LocalSize.current
        val w = size.width.value
        val h = size.height.value
        val context = LocalContext.current
        val pad = widgetPadding(w, h)
        val open = NpWidgets.openApp(context, 2)
        val workout = data.nextWorkout
        WidgetFrame(null, pad) {
            if (workout == null) {
                Box(GlanceModifier.fillMaxSize().clickable(open), contentAlignment = Alignment.Center) {
                    Text(npString(R.string.np_widget_no_workouts), style = bodyStyle(npMuted, align = TextAlign.Center), maxLines = 2)
                }
                return@WidgetFrame
            }
            val running = workout.id == data.activeWorkoutId
            val live = NpWidgets.openApp(context, 2, workout.id, WorkoutLoggingMode.LIVE)
            val log = NpWidgets.openApp(context, 2, workout.id, WorkoutLoggingMode.LOG)
            // AMRAP runs on its timer only, so it has no log button (as in the app).
            val canLog = !running && workout.kind != WorkoutKind.AMRAP
            val liveLabel = npString(if (running) R.string.np_widget_resume else R.string.np_widget_live)
            val logLabel = npString(R.string.np_widget_log)
            when {
                // 1x1: name and one button for live training.
                cells(w) == 1 && cells(h) == 1 -> Column(GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically,
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(workout.name, GlanceModifier.clickable(open), captionStyle(npInk, TextAlign.Center), maxLines = 2)
                    Spacer(GlanceModifier.height(4.dp))
                    GlassPill(liveLabel, live, compact = true)
                }
                // One row high: name left, the two buttons right (narrow: buttons under the name).
                cells(h) == 1 && cells(w) >= 3 -> Row(GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    Column(GlanceModifier.defaultWeight().clickable(open)) {
                        Text(workout.name, style = bodyStyle(bold = true), maxLines = 1)
                        Text(data.workoutSubtitle(workout), style = captionStyle(), maxLines = 1)
                    }
                    Spacer(GlanceModifier.width(8.dp))
                    GlassPill(liveLabel, live, compact = true)
                    if (canLog) { Spacer(GlanceModifier.width(6.dp)); GlassPill(logLabel, log, compact = true) }
                }
                cells(h) == 1 -> Column(GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    Text(workout.name, GlanceModifier.clickable(open), bodyStyle(bold = true), maxLines = 1)
                    Spacer(GlanceModifier.height(4.dp))
                    Row {
                        GlassPill(liveLabel, live, compact = true)
                        if (canLog) { Spacer(GlanceModifier.width(6.dp)); GlassPill(logLabel, log, compact = true) }
                    }
                }
                // Larger: name in the heading font, details, two separate glass buttons; other workouts below when tall.
                else -> Column(GlanceModifier.fillMaxSize()) {
                    Column(GlanceModifier.fillMaxWidth().clickable(open)) {
                        Text(npString(R.string.np_774ee3f1d3c3), style = captionStyle(), maxLines = 1)
                        Spacer(GlanceModifier.height(4.dp))
                        Picture(npHeadingBitmap(context, data, workout.name, w - pad * 2, if (h < 180f) 24f else 32f), workout.name)
                        Text(data.workoutSubtitle(workout), style = captionStyle(), maxLines = 1)
                    }
                    Spacer(GlanceModifier.height(10.dp))
                    Row(GlanceModifier.fillMaxWidth()) {
                        GlassPill(liveLabel, live, GlanceModifier.defaultWeight(), compact = cells(w) == 1)
                        if (canLog) { Spacer(GlanceModifier.width(8.dp)); GlassPill(logLabel, log, GlanceModifier.defaultWeight(), compact = cells(w) == 1) }
                    }
                    val others = data.workouts.filter { it.id != workout.id && it.exercises > 0 }.take(((cells(h) - 2) * 2).coerceAtLeast(0))
                    if (others.isNotEmpty() && data.activeWorkoutId == null) {
                        Spacer(GlanceModifier.height(10.dp))
                        others.forEach { other ->
                            Row(GlanceModifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(other.name, GlanceModifier.defaultWeight().clickable(open), bodyStyle(npMuted), maxLines = 1)
                                GlassPill(npString(R.string.np_widget_live), NpWidgets.openApp(context, 2, other.id, WorkoutLoggingMode.LIVE), compact = true)
                            }
                        }
                    }
                }
            }
        }
    }
}

class NpTrainingWidgetReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = NpTrainingWidget() }
