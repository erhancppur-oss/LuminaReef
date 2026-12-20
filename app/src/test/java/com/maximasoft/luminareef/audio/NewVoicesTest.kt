package com.maximasoft.luminareef.audio

import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.sqrt

class NewVoicesTest {
    private fun check(v: Voice, name: String) {
        val n = 512
        val l = FloatArray(n); val r = FloatArray(n)
        var peak = 0f; var sum = 0.0; var count = 0
        repeat(48000 * 20 / n) {
            v.render(l, r, n)
            for (i in 0 until n) {
                assertTrue("$name NaN", l[i].isFinite() && r[i].isFinite())
                peak = maxOf(peak, abs(l[i]), abs(r[i]))
                sum += (l[i] * l[i] + r[i] * r[i]).toDouble(); count += 2
            }
        }
        val rms = sqrt(sum / count)
        println("$name peak=$peak rms=$rms")
        assertTrue("$name too loud $peak", peak < 1.2f)
        assertTrue("$name silent $rms", rms > 0.003)
    }

    @Test fun whales() = check(WhaleVoice(48000), "whales")
    @Test fun chimes() = check(WindChimeVoice(48000), "chimes")
    @Test fun ocean() = check(OceanVoice(48000), "ocean (reference)")
}
