package app.alarm.dusk.ring

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import app.alarm.dusk.data.Sound
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Plays the app's alarm sounds. Each sound is synthesized into one loop of PCM,
 * then streamed on the alarm audio channel, so nothing depends on bundled audio files.
 */
class ToneEngine(private val sound: Sound) {
    private val rate = 44100
    @Volatile private var running = false
    private var thread: Thread? = null

    /** [rampMs]: fade in from quiet to full volume (gentle wake). [limitMs]: stop after this long (previews). */
    fun start(rampMs: Long = 45_000, limitMs: Long = Long.MAX_VALUE, usageAlarm: Boolean = true) {
        if (sound == Sound.SILENT || running) return
        running = true
        thread = Thread {
            // Built on this thread: the piano voice takes a moment to render, too long for the main thread.
            val loop = buildLoop(sound)
            val minBuf = AudioTrack.getMinBufferSize(rate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(if (usageAlarm) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder().setSampleRate(rate)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build(),
                )
                .setBufferSizeInBytes(maxOf(minBuf, 8192))
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
            track.play()
            val chunk = ShortArray(2048)
            var pos = 0
            var written = 0L
            val rampSamples = rampMs * rate / 1000
            val limitSamples = if (limitMs == Long.MAX_VALUE) Long.MAX_VALUE else limitMs * rate / 1000
            try {
                while (running && written < limitSamples) {
                    for (i in chunk.indices) {
                        val g = if (rampSamples <= 0) 1f else (0.12f + 0.88f * min(1f, (written + i).toFloat() / rampSamples))
                        chunk[i] = (loop[pos] * g).toInt().toShort()
                        pos = (pos + 1) % loop.size
                    }
                    track.write(chunk, 0, chunk.size)
                    written += chunk.size
                }
            } finally {
                runCatching { track.pause(); track.flush(); track.stop() }
                track.release()
                running = false
            }
        }.apply { isDaemon = true; start() }
    }

    fun stop() {
        running = false
        thread?.join(300)
        thread = null
    }

    internal fun buildLoop(s: Sound): FloatArray {
        val notes: Pattern = when (s) {
            // Warm rising arpeggio with a long rest: easy to wake to.
            Sound.SUNRISE -> listOf(
                Note(523.25, 0.0, 0.55), Note(659.25, 0.28, 0.55), Note(783.99, 0.56, 0.55),
                Note(1046.5, 0.84, 1.1),
            ).withLength(2.4)
            // Brisker, brighter pattern.
            Sound.BRIGHT -> listOf(
                Note(783.99, 0.0, 0.18, 2), Note(987.77, 0.16, 0.18, 2), Note(1174.66, 0.32, 0.18, 2),
                Note(1567.98, 0.48, 0.35, 2), Note(1174.66, 0.80, 0.18, 2), Note(1567.98, 0.96, 0.45, 2),
            ).withLength(1.7)
            // Bell partials with long decays.
            Sound.CHIMES -> listOf(
                Note(1318.5, 0.0, 1.6, 3), Note(987.77, 0.55, 1.6, 3), Note(830.61, 1.1, 2.0, 3),
            ).withLength(3.4)
            // Old mechanical bell: fast alternating strikes.
            Sound.BELL -> (0 until 24).map { i -> Note(if (i % 2 == 0) 1400.0 else 1750.0, i * 0.042, 0.08, 4) }.withLength(1.6)
            // The melodies are all played on the piano voice. [sustain] is how long each note
            // rings (seconds): long for the pedalled Prelude, shorter where notes move quickly.
            // Bach, Prelude in C major (BWV 846), opening bars: each broken chord played twice.
            Sound.BACH_PRELUDE -> score(
                listOf("C4 E4 G4 C5 E5 G4 C5 E5", "C4 D4 A4 D5 F5 A4 D5 F5", "B3 D4 G4 D5 F5 G4 D5 F5", "C4 E4 G4 C5 E5 G4 C5 E5")
                    .joinToString(" ") { bar -> "$bar $bar" }.split(' ').joinToString(" ") { "$it:1" } + " r:8",
                unit = 0.22, sustain = 2.2,
            )
            // Bach, Toccata in D minor (BWV 565), the opening call in octaves, then its answer an octave lower.
            Sound.BACH_TOCCATA -> score(
                "A5+A4:0.7 G5+G4:0.7 A5+A4:6 r:3 G5+G4:0.7 F5+F4:0.7 E5+E4:0.7 D5+D4:0.7 C#5+C#4:2.5 D5+D4:7 r:4 " +
                    "A4+A3:0.7 G4+G3:0.7 A4+A3:6 r:3 E4+E3:1.2 F4+F3:1.2 C#4+C#3:2.5 D4+D3:8 r:6",
                unit = 0.16, sustain = 1.8,
            )
            // Beethoven, Für Elise (WoO 59), first phrase twice with its broken-chord answers.
            Sound.BEETHOVEN_ELISE -> score(
                "E5:1 D#5:1 E5:1 D#5:1 E5:1 B4:1 D5:1 C5:1 A4+A3:2 C4:1 E4:1 A4:1 B4+E3:2 E4:1 G#4:1 B4:1 C5+A3:2 E4:1 " +
                    "E5:1 D#5:1 E5:1 D#5:1 E5:1 B4:1 D5:1 C5:1 A4+A3:2 C4:1 E4:1 A4:1 B4+E3:2 E4:1 C5:1 B4:1 A4+A3:4 r:6",
                unit = 0.22, sustain = 1.2,
            )
            // Beethoven, Symphony No. 9, "Ode to Joy" theme with a simple bass.
            Sound.BEETHOVEN_JOY -> score(
                "E5+C4:2 E5:2 F5:2 G5:2 G5+G3:2 F5:2 E5:2 D5:2 C5+C4:2 C5:2 D5:2 E5:2 E5+G3:3 D5:1 D5:4 " +
                    "E5+C4:2 E5:2 F5:2 G5:2 G5+G3:2 F5:2 E5:2 D5:2 C5+C4:2 C5:2 D5:2 E5:2 D5+G3:3 C5:1 C5+C4:4 r:4",
                unit = 0.27, sustain = 1.2,
            )
            // Beethoven, Symphony No. 5, the opening motif in octaves.
            Sound.BEETHOVEN_FIFTH -> score(
                "r:1 G4+G3:1 G4+G3:1 G4+G3:1 Eb4+Eb3:10 r:3 F4+F3:1 F4+F3:1 F4+F3:1 D4+D3:12 r:6",
                unit = 0.2, sustain = 2.4,
            )
            Sound.SILENT -> listOf<Note>().withLength(1.0)
        }
        val total = (notes.length * rate).toInt()
        val out = FloatArray(total)
        for (n in notes.items) {
            if (n.timbre == PIANO) { piano(out, n); continue }
            val start = (n.at * rate).toInt()
            val len = (n.dur * rate).toInt()
            for (i in 0 until len) {
                val idx = start + i
                if (idx >= total) break
                val t = i.toDouble() / rate
                val attack = min(1.0, t / 0.012)
                val env = attack * when (n.timbre) {
                    3 -> exp(-t * 2.2)
                    4 -> exp(-t * 18)
                    else -> exp(-t * 3.0)
                }
                val w = 2 * PI * n.f * t
                val v = when (n.timbre) {
                    2 -> sin(w) * 0.75 + sin(2 * w) * 0.2 + sin(3 * w) * 0.05
                    3 -> sin(w) * 0.6 + sin(2.76 * w) * 0.25 * exp(-t * 3) + sin(5.4 * w) * 0.15 * exp(-t * 6)
                    4 -> sin(w) * 0.7 + sin(2.0 * w) * 0.3
                    else -> sin(w) * 0.85 + sin(2 * w) * 0.15
                }
                out[idx] += (v * env).toFloat()
            }
        }
        val peak = out.maxOfOrNull { kotlin.math.abs(it) }?.takeIf { it > 0f } ?: 1f
        val scale = 0.8f * Short.MAX_VALUE / peak
        for (i in out.indices) out[i] *= scale
        return out
    }

    /**
     * Adds one piano note to [out]. Additive synthesis: overtones slightly sharp (string
     * stiffness), higher overtones and higher notes dying away faster, a quick initial fall
     * then a softer long tail, and each overtone on two slightly detuned strings for shimmer.
     */
    private fun piano(out: FloatArray, n: Note) {
        val start = (n.at * rate).toInt()
        val len = min((n.dur * rate).toInt(), out.size - start)
        if (len <= 0) return
        val base = 0.55 + n.f / 800.0
        val attack = 0.002 * rate
        val tail = 0.06 * rate // fade the end so a cut-off note doesn't click
        fun edge(i: Int) = if (i >= attack && len - i >= tail) 1.0 else min(1.0, min(i / attack, (len - i) / tail))
        for (k in 1..7) {
            val fk = n.f * k * sqrt(1 + 0.0003 * k * k)
            if (fk > 8000) break
            val amp = if (k == 1) 1.0 else 0.55 / k.toDouble().pow(1.1)
            val d = base * (1 + 0.5 * (k - 1))
            val fast = exp(-d * 2.4 / rate); val slow = exp(-d * 0.45 / rate)
            val w1 = 2 * PI * fk / rate; val w2 = w1 * 1.0006
            // Sine oscillators by recurrence (y[i+1] = 2cos(w)·y[i] − y[i−1]): far cheaper than sin() per sample.
            val c1 = 2 * cos(w1); val c2 = 2 * cos(w2)
            var a0 = 0.0; var a1 = -sin(w1); var b0 = 0.0; var b1 = -sin(w2)
            var eFast = 0.7; var eSlow = 0.3
            for (i in 0 until len) {
                val v = (a0 + b0) * 0.5 * (eFast + eSlow) * edge(i)
                out[start + i] += (amp * v).toFloat()
                val a = c1 * a0 - a1; a1 = a0; a0 = a
                val b = c2 * b0 - b1; b1 = b0; b0 = b
                eFast *= fast; eSlow *= slow
            }
        }
        // Felt hammer: a brief, bright knock at the start of the note.
        val hammer = 2 * PI * n.f * 7.3 / rate
        for (i in 0 until min(len, rate / 40)) out[start + i] += (0.12 * sin(hammer * i) * exp(-i * 260.0 / rate) * edge(i)).toFloat()
    }

    private data class Note(val f: Double, val at: Double, val dur: Double, val timbre: Int = 1)
    private class Pattern(val items: List<Note>, val length: Double)
    private fun List<Note>.withLength(sec: Double) = Pattern(this, sec)

    private companion object {
        const val PIANO = 5
        private val NAME = Regex("([A-G])(#|b)?(\\d)")
        private val PITCH = mapOf('C' to 0, 'D' to 2, 'E' to 4, 'F' to 5, 'G' to 7, 'A' to 9, 'B' to 11)

        /** "A4" → frequency in Hz (A4 = 440). */
        fun freq(name: String): Double {
            val m = NAME.matchEntire(name) ?: error("Bad note $name")
            val (letter, acc, oct) = m.destructured
            val midi = 12 * (oct.toInt() + 1) + PITCH.getValue(letter[0]) + when (acc) { "#" -> 1; "b" -> -1; else -> 0 }
            return 440.0 * Math.pow(2.0, (midi - 69) / 12.0)
        }

        /**
         * A piano melody written as "NOTE[+NOTE…]:length" tokens ("r" is a rest), lengths in [unit]
         * seconds. Each note rings for [sustain] seconds or its written length if longer, so notes
         * overlap the way they do with the sustain pedal.
         */
        fun score(text: String, unit: Double, sustain: Double): Pattern {
            val notes = mutableListOf<Note>()
            var at = 0.0
            for (tok in text.trim().split(Regex("\\s+"))) {
                val (pitches, len) = tok.split(':').let { it[0] to it[1].toDouble() * unit }
                if (pitches != "r") pitches.split('+').forEach { notes += Note(freq(it), at, maxOf(sustain, len + 0.05), PIANO) }
                at += len
            }
            return Pattern(notes, at)
        }
    }
}
