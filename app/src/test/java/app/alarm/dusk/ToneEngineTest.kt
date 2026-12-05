package app.alarm.dusk

import app.alarm.dusk.data.Sound
import app.alarm.dusk.ring.ToneEngine
import org.junit.Assert.assertTrue
import org.junit.Test

class ToneEngineTest {
    /** Every sound's notes parse and render to an audible, non-clipping loop. */
    @Test fun everySoundBuilds() {
        for (s in Sound.entries) {
            if (s == Sound.SILENT) continue
            val t0 = System.nanoTime()
            val loop = ToneEngine(s).buildLoop(s)
            println("$s: ${loop.size / 44100.0}s loop, built in ${(System.nanoTime() - t0) / 1_000_000} ms")
            assertTrue("$s is empty", loop.size > 44100 / 2)
            val peak = loop.maxOf { kotlin.math.abs(it) }
            assertTrue("$s is silent", peak > 1000f)
            assertTrue("$s clips", peak <= Short.MAX_VALUE)
        }
    }
}
