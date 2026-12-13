package at.lukaechen.nplanner

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/**
 * Short, quiet, synthesized reward sounds (no sound files): every finished task plays a small mechanical tick a whole
 * tone higher than the last; finishing the day plays a click triplet and a low hum. Plays on the media stream and stays
 * silent when media volume is 0 or muted, or the ringer is not on normal.
 */
object NPlannerChime {
    private const val RATE = 44_100
    // Fast taps must not queue up: every tone gets its own short-lived thread and may overlap the previous one.
    private val worker = Executors.newCachedThreadPool()
    private val cache = java.util.concurrent.ConcurrentHashMap<Int, ShortArray>()

    /** [step] = tasks done today after this one (1-based); [dayComplete] plays the closing chord instead. */
    fun play(context: Context, step: Int, dayComplete: Boolean) {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        if (audio.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        // Checked on every play, so turning media volume down mid-session silences the next tick right away.
        if (audio.isStreamMute(AudioManager.STREAM_MUSIC) || audio.getStreamVolume(AudioManager.STREAM_MUSIC) <= 0) return
        val key = if (dayComplete) -step.coerceIn(1, 7) else step.coerceIn(1, 7)
        worker.execute { runCatching { playPcm(cache.getOrPut(key) { render(step, dayComplete) }) } }
    }

    internal fun render(step: Int, dayComplete: Boolean): ShortArray {
        // Mechanical, minimal tones in the spirit of NothingOS: a tiny noise click plus a short, pitch-dropping tick.
        // Each task rises one whole tone (techy, not a nursery melody); the day ends with a click triplet and a low hum.
        val semis = (step.coerceIn(1, 7) - 1) * 2
        val total = RATE * (if (dayComplete) 820 else 70) / 1000
        val mix = DoubleArray(total)
        fun tick(startMs: Int, semi: Int, level: Double) {
            val start = RATE * startMs / 1000
            val hz = 760.0 * 2.0.pow(semi / 12.0)
            var phase = 0.0
            val rnd = java.util.Random(semi.toLong())
            for (i in 0 until RATE * 60 / 1000) {
                val idx = start + i
                if (idx >= total) break
                val t = i.toDouble() / RATE
                // Pitch falls quickly right after the attack: a "tock" instead of a beep.
                phase += 2 * PI * hz * (1 + .35 * exp(-t * 260)) / RATE
                val body = sin(phase) * exp(-t * 95) * min(1.0, t / 0.0008)
                val click = (rnd.nextDouble() * 2 - 1) * exp(-t * 2600) * .55
                mix[idx] += level * (body + click)
            }
        }
        if (!dayComplete) tick(0, semis, 1.0)
        else {
            tick(0, semis, .8); tick(70, semis + 3, .8); tick(140, semis + 7, .9)
            // Low hum: root and fifth, slightly detuned for a soft shimmer, slow attack and long fade.
            val start = RATE * 230 / 1000
            for (i in 0 until total - start) {
                val t = i.toDouble() / RATE
                val env = min(1.0, t / 0.025) * exp(-t * 5.5)
                mix[start + i] += .55 * env * (sin(2 * PI * 196.0 * t) + .6 * sin(2 * PI * 294.7 * t) + .25 * sin(2 * PI * 392.6 * t))
            }
        }
        val peak = mix.maxOf { kotlin.math.abs(it) }.coerceAtLeast(1e-9)
        val gain = 0.30 / peak // quiet on purpose
        return ShortArray(total) { (mix[it] * gain * Short.MAX_VALUE).toInt().toShort() }
    }

    private fun playPcm(pcm: ShortArray) {
        val track = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA) // follows the media volume slider
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
            .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(pcm.size * 2)
            .build()
        try {
            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep(pcm.size * 1000L / RATE + 60L)
        } finally {
            track.release()
        }
    }
}
