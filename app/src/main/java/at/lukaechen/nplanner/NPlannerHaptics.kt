package at.lukaechen.nplanner

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback

@Suppress("DEPRECATION") // HAPTIC_FEEDBACK_ENABLED: no replacement for reading the user's choice
internal fun triggerHaptic(
    context: Context,
    haptic: HapticFeedback,
    style: HapticStyle,
    view: android.view.View? = null
) {
    if (view?.isHapticFeedbackEnabled == false ||
        android.provider.Settings.System.getInt(
            context.contentResolver, android.provider.Settings.System.HAPTIC_FEEDBACK_ENABLED, 1
        ) == 0
    ) return

    val undo = style == HapticStyle.UNDO
    val lightweight = undo || style == HapticStyle.TICK
    val (rhythm, strengths) = when (style) {
        HapticStyle.TICK -> longArrayOf(0L, 10L) to intArrayOf(0, 60)
        HapticStyle.UNDO -> longArrayOf(0L, 10L) to intArrayOf(0, 36)
        HapticStyle.TASK_DONE -> longArrayOf(0L, 46L) to intArrayOf(0, 255)
        HapticStyle.CONFIRM -> longArrayOf(0L, 18L, 45L, 31L) to intArrayOf(0, 100, 0, 185)
        HapticStyle.DELETE -> longArrayOf(0L, 38L, 55L, 17L) to intArrayOf(0, 205, 0, 95)
        HapticStyle.DAY_COMPLETE ->
            // Double tap, rising swell, syncopated triple, then a firm hit with a soft echo.
            longArrayOf(0L, 16L, 44L, 26L, 110L, 23L, 26L, 32L, 155L,
                16L, 38L, 21L, 70L, 36L, 125L, 52L, 28L, 29L, 24L, 18L, 90L, 16L) to
                intArrayOf(0, 95, 0, 145, 0, 125, 175, 225, 0,
                    115, 0, 155, 0, 215, 0, 255, 170, 105, 65, 40, 0, 80)
    }
    val played = if (context.checkSelfPermission(android.Manifest.permission.VIBRATE) ==
        android.content.pm.PackageManager.PERMISSION_GRANTED
    ) runCatching {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            (context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator)
        }
        if (vibrator == null || !vibrator.hasVibrator() || (style == HapticStyle.TICK && !vibrator.hasAmplitudeControl())) false else {
            // The lengths and rhythm remain distinct even if amplitudes are flattened by the device.
            val effect = if (vibrator.hasAmplitudeControl()) {
                VibrationEffect.createWaveform(rhythm, strengths, -1)
            } else {
                val alternating = mutableListOf(0L)
                var on = false
                rhythm.forEachIndexed { index, duration ->
                    val pulse = strengths[index] != 0
                    if (pulse == on) alternating[alternating.lastIndex] += duration
                    else { alternating.add(duration); on = pulse }
                }
                VibrationEffect.createWaveform(alternating.toLongArray(), -1)
            }
            @Suppress("DEPRECATION")
            val touch = android.media.AudioAttributes.Builder()
                .setUsage(android.media.AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .build()
            @Suppress("DEPRECATION")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                vibrator.vibrate(effect, android.os.VibrationAttributes.createForUsage(android.os.VibrationAttributes.USAGE_TOUCH))
            } else {
                vibrator.vibrate(effect, touch)
            }
            true
        }
    }.getOrDefault(false) else false

    if (played) return
    // Platform effects also work when the app has no VIBRATE permission.
    val soft = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
        android.view.HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
    else android.view.HapticFeedbackConstants.CLOCK_TICK
    val click = android.view.HapticFeedbackConstants.CLOCK_TICK
    val firm = android.view.HapticFeedbackConstants.LONG_PRESS
    if (view != null) {
        when (style) {
            HapticStyle.TICK -> view.performHapticFeedback(soft)
            HapticStyle.UNDO -> view.performHapticFeedback(soft)
            HapticStyle.TASK_DONE -> view.performHapticFeedback(firm)
            else -> {
                val (timing, effects) = when (style) {
                    HapticStyle.CONFIRM -> longArrayOf(0L, 65L) to intArrayOf(soft, firm)
                    HapticStyle.DELETE -> longArrayOf(0L, 92L) to intArrayOf(firm, soft)
                    else -> longArrayOf(0L, 60L, 196L, 432L, 486L, 577L, 738L, 979L) to
                        intArrayOf(soft, click, firm, soft, click, click, firm, soft)
                }
                timing.forEachIndexed { index, at ->
                    if (index == 0) view.performHapticFeedback(effects[index])
                    else view.postDelayed({
                        if (view.isAttachedToWindow && view.hasWindowFocus()) view.performHapticFeedback(effects[index])
                    }, at)
                }
            }
        }
    } else {
        haptic.performHapticFeedback(if (lightweight) HapticFeedbackType.TextHandleMove else HapticFeedbackType.LongPress)
    }
}

@Composable
internal fun npHapticClick(onClick: () -> Unit): () -> Unit = npActionWithHaptics(HapticStyle.TICK, onClick)

@Composable
internal fun npActionWithHaptics(style: HapticStyle, onClick: () -> Unit): () -> Unit {
    val context = LocalContext.current
    val feedback = LocalHapticFeedback.current
    val view = LocalView.current
    return {
        triggerHaptic(context, feedback, style, view)
        onClick()
    }
}
