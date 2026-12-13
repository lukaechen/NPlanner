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
 * Short, quiet, synthesized reward tones (no sound files): every finished task plays one note a step
 * higher on a pentatonic scale; finishing the day plays a rising chord. Silent unless the ringer is on normal.
 */
object NPlannerChime {
    private const val RATE = 44_100
    private const val BASE_HZ = 523.25 // C5
    private val scale = intArrayOf(0, 2, 4, 7, 9, 12, 14, 16, 19, 21, 24)
    // Fast taps must not queue up: every tone gets its own short-lived thread and may overlap the previous one.
    private val worker = Executors.newCachedThreadPool()
    private val cache = java.util.concurrent.ConcurrentHashMap<Int, ShortArray>()

    /** [step] = tasks done today after this one (1-based); [dayComplete] plays the closing chord instead. */
    fun play(context: Context, step: Int, dayComplete: Boolean) {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        if (audio.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        val key = if (dayComplete) -step.coerceIn(1, 7) else step.coerceIn(1, 7)
        worker.execute { runCatching { playPcm(cache.getOrPut(key) { render(step, dayComplete) }) } }
    }

    internal fun render(step: Int, dayComplete: Boolean): ShortArray {
        val root = scale[(step - 1).coerceIn(0, 6)]
        // (semitones, start ms): one note, or root-third-fifth-octave rolled upwards.
        val notes = if (dayComplete) listOf(root to 0, root + 4 to 70, root + 7 to 140, root + 12 to 210) else listOf(root to 0)
        val noteMs = if (dayComplete) 420 else 150
        val decay = if (dayComplete) 8.0 else 28.0
        val total = RATE * (notes.last().second + noteMs) / 1000
        val mix = DoubleArray(total)
        notes.forEach { (semi, startMs) ->
            val hz = BASE_HZ * 2.0.pow(semi / 12.0)
            val start = RATE * startMs / 1000
            for (i in 0 until RATE * noteMs / 1000) {
                val idx = start + i
                if (idx >= total) break
                val t = i.toDouble() / RATE
                // 3 ms attack against clicks, exponential decay; a soft octave partial gives a glassy tone.
                val env = min(1.0, t / 0.003) * exp(-t * decay)
                mix[idx] += env * (sin(2 * PI * hz * t) + .22 * sin(4 * PI * hz * t))
            }
        }
        val peak = mix.maxOf { kotlin.math.abs(it) }.coerceAtLeast(1e-9)
        val gain = 0.28 / peak // quiet on purpose
        return ShortArray(total) { (mix[it] * gain * Short.MAX_VALUE).toInt().toShort() }
    }

    private fun playPcm(pcm: ShortArray) {
        val track = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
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
