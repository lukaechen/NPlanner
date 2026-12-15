package at.lukaechen.nplanner

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** Best value of each training day, oldest first, in the unit the exercise's record uses. */
internal fun progressPoints(ex: Exercise, logs: List<ExerciseLog>): List<Pair<String, Float>> =
    logs.groupBy { it.date }.toSortedMap().map { (date, sets) ->
        date to sets.maxOf {
            when {
                ex.kind == ExerciseKind.WEIGHT -> it.weightKg
                ex.kind == ExerciseKind.CARDIO || (ex.kind == ExerciseKind.TIMED && ex.targetReps <= 1) -> it.seconds.toFloat()
                else -> it.reps.toFloat()
            }
        }
    }

@Composable
internal fun NpProgressChart(exercise: Exercise, logs: List<ExerciseLog>) {
    val points = progressPoints(exercise, logs).takeLast(30)
    if (points.size < 2) return
    val description = npString(R.string.np_chart_desc, points.size)
    val line = White
    val last = Red
    Surface(color = Panel, shape = NpRadius.Large, modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
        Column(Modifier.padding(20.dp)) {
            NpEyebrow(npString(R.string.np_chart_title))
            Canvas(Modifier.fillMaxWidth().height(96.dp).padding(top = 14.dp).semantics { contentDescription = description }) {
                val low = points.minOf { it.second }
                val span = points.maxOf { it.second } - low
                val r = 3.dp.toPx()
                val dots = points.mapIndexed { i, p ->
                    Offset(
                        r + (size.width - 2 * r) * i / (points.size - 1),
                        if (span > 0f) size.height - r - (size.height - 2 * r) * (p.second - low) / span else size.height / 2
                    )
                }
                dots.zipWithNext().forEach { (a, b) -> drawLine(line, a, b, 1.5.dp.toPx(), StrokeCap.Round) }
                dots.forEachIndexed { i, d -> drawCircle(if (i == dots.lastIndex) last else line, r, d) }
            }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(recordDateLabel(points.first().first, true), color = Muted, fontSize = NpType.Caption)
                Text(recordDateLabel(points.last().first, true), color = Muted, fontSize = NpType.Caption)
            }
        }
    }
}
