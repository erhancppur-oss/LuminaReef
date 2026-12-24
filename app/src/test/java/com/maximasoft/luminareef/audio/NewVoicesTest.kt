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
    @Test fun bubbles() = check(BubblesVoice(48000), "bubbles")
    @Test fun aquarium() = check(AquariumVoice(48000), "aquarium")
    @Test fun rain() = check(RainVoice(48000), "rain")

    @Test fun bubbleRingsAtMinnaertPitch() {
        // a 3.26 mm bubble must ring at 1 kHz
        val f = BubbleField(48000, 1, 4); f.pop(3.26f, 1f, 0.5f, 0f)
        val o = FloatArray(2); var last = 0f; var crossings = 0
        repeat(480) { o[0] = 0f; o[1] = 0f; f.add(o); if (last < 0f && o[0] >= 0f) crossings++; last = o[0] }
        assertTrue("crossings=$crossings", crossings in 9..11)
    }

    @Test fun effectsAreShortAndSafe() {
        val fx = WaterFx(48000); val l = FloatArray(480); val r = FloatArray(480)
        for (k in WaterFx.Fx.entries) {
            fx.hit(k, 0.3f); var peak = 0f
            repeat(100) { fx.render(l, r, 480); for (x in l) peak = maxOf(peak, abs(x)) }
            println("fx $k peak=$peak"); assertTrue("$k $peak", peak in 0.02f..1f); assertTrue(!fx.busy)
        }
    }

    /** Set LUMINA_WAV to a folder to listen to the water voices. */
    @Test fun writePreview() {
        val dir = System.getenv("LUMINA_WAV") ?: return
        for ((name, v) in listOf("aquarium" to AquariumVoice(48000), "bubbles" to BubblesVoice(48000), "rain" to RainVoice(48000))) {
            val n = 48000 * 12; val buf = java.nio.ByteBuffer.allocate(44 + n * 4).order(java.nio.ByteOrder.LITTLE_ENDIAN)
            buf.put("RIFF".toByteArray()).putInt(36 + n * 4).put("WAVEfmt ".toByteArray()).putInt(16).putShort(1).putShort(2).putInt(48000).putInt(192000).putShort(4).putShort(16).put("data".toByteArray()).putInt(n * 4)
            val l = FloatArray(480); val r = FloatArray(480)
            repeat(n / 480) { v.render(l, r, 480); for (i in 0 until 480) { buf.putShort((l[i].coerceIn(-1f, 1f) * 32767).toInt().toShort()); buf.putShort((r[i].coerceIn(-1f, 1f) * 32767).toInt().toShort()) } }
            java.io.File(dir, "$name.wav").writeBytes(buf.array())
        }
    }

    @Test fun ocean() = check(OceanVoice(48000), "ocean (reference)")
}
