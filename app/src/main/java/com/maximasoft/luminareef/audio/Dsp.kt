package com.maximasoft.luminareef.audio

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tan

/** Tiny DSP toolkit: everything the synthesized soundscapes need, allocation-free per sample. */
object Dsp {
    const val TABLE = 4096
    private val sineTable = FloatArray(TABLE + 1) { sin(2.0 * PI * it / TABLE).toFloat() }

    /** Sine of a phase in cycles (0..1 wraps). */
    fun sin1(phase: Float): Float {
        val p = phase - phase.toInt().toFloat() + (if (phase < 0f) 1f else 0f)
        val f = p * TABLE
        val i = f.toInt()
        val fr = f - i
        return sineTable[i] + (sineTable[i + 1] - sineTable[i]) * fr
    }

    fun tri1(phase: Float): Float {
        val p = phase - phase.toInt().toFloat() + (if (phase < 0f) 1f else 0f)
        return if (p < 0.5f) 4f * p - 1f else 3f - 4f * p
    }

    fun midiHz(m: Float): Float = 440f * 2f.pow((m - 69f) / 12f)

    /** Soft clipper used at the end of the mix. */
    fun soft(x: Float): Float = when {
        x > 1.5f -> 1f
        x < -1.5f -> -1f
        else -> x - x * x * x * 0.148f
    }

    fun coefLp(hz: Float, sr: Int): Float = (1f - exp(-2f * PI.toFloat() * hz / sr)).coerceIn(0.0001f, 1f)
    fun decay(seconds: Float, sr: Int): Float = exp(-1f / (seconds * sr).coerceAtLeast(1f))
}

/** Fast xorshift random numbers. */
class Rng(seed: Int = 0x1234567) {
    private var s = if (seed == 0) 0x2545F491 else seed
    fun next(): Int { var x = s; x = x xor (x shl 13); x = x xor (x ushr 17); x = x xor (x shl 5); s = x; return x }
    /** -1..1 */
    fun white(): Float = (next() and 0xFFFFFF) / 8388608f - 1f
    /** 0..1 */
    fun uni(): Float = (next() and 0xFFFFFF) / 16777216f
    fun range(a: Float, b: Float) = a + (b - a) * uni()
    fun chance(p: Float) = uni() < p
}

class OnePole(var a: Float = 0.1f) {
    var y = 0f
    fun lp(x: Float): Float { y += a * (x - y); return y }
    fun hp(x: Float): Float { y += a * (x - y); return x - y }
}

/** Topology-preserving state variable filter (Zavalishin). */
class Svf(sr: Int, hz: Float, q: Float) {
    private val srF = sr.toFloat()
    private var g = 0f; private var k = 0f; private var a1 = 0f; private var a2 = 0f; private var a3 = 0f
    private var ic1 = 0f; private var ic2 = 0f
    var low = 0f; var band = 0f; var high = 0f

    init { set(hz, q) }

    fun set(hz: Float, q: Float) {
        g = tan(PI * (hz.coerceIn(10f, srF * 0.45f)) / srF).toFloat()
        k = 1f / q
        a1 = 1f / (1f + g * (g + k)); a2 = g * a1; a3 = g * a2
    }

    fun process(x: Float) {
        val v3 = x - ic2
        val v1 = a1 * ic1 + a2 * v3
        val v2 = ic2 + a2 * ic1 + a3 * v3
        ic1 = 2f * v1 - ic1
        ic2 = 2f * v2 - ic2
        low = v2; band = v1; high = x - k * v1 - v2
    }
}

class PinkNoise(private val rng: Rng) {
    private var b0 = 0f; private var b1 = 0f; private var b2 = 0f
    fun next(): Float {
        val w = rng.white()
        b0 = 0.99765f * b0 + w * 0.0990460f
        b1 = 0.96300f * b1 + w * 0.2965164f
        b2 = 0.57000f * b2 + w * 1.0526913f
        return (b0 + b1 + b2 + w * 0.1848f) * 0.18f
    }
}

class BrownNoise(private val rng: Rng) {
    private var y = 0f
    fun next(): Float {
        y = (y + rng.white() * 0.02f) * 0.998f
        return y * 3.2f
    }
}

/** Slowly wandering value in 0..1 for natural modulation. */
class Drift(private val rng: Rng, private val sr: Int, private val seconds: Float) {
    private var cur = rng.uni()
    private var target = rng.uni()
    private var left = 0
    private var step = 0f
    fun next(): Float {
        if (left <= 0) {
            target = rng.uni()
            left = (seconds * sr * rng.range(0.6f, 1.4f)).toInt().coerceAtLeast(1)
            step = (target - cur) / left
        }
        cur += step
        left--
        return cur
    }
}

/** Small Schroeder/Freeverb style stereo reverb for the music bus. */
class Reverb(sr: Int) {
    private val scale = sr / 44100f
    private val combL = intArrayOf(1116, 1188, 1277, 1356).map { Comb((it * scale).toInt()) }
    private val combR = intArrayOf(1139, 1211, 1300, 1379).map { Comb((it * scale).toInt()) }
    private val apL = intArrayOf(556, 441).map { AllPass((it * scale).toInt()) }
    private val apR = intArrayOf(579, 464).map { AllPass((it * scale).toInt()) }
    var feedback = 0.84f
    var damp = 0.3f

    fun process(inL: Float, inR: Float, out: FloatArray) {
        val x = (inL + inR) * 0.12f
        var l = 0f; var r = 0f
        for (c in combL) l += c.process(x, feedback, damp)
        for (c in combR) r += c.process(x, feedback, damp)
        for (a in apL) l = a.process(l)
        for (a in apR) r = a.process(r)
        out[0] = l; out[1] = r
    }

    private class Comb(size: Int) {
        private val buf = FloatArray(size.coerceAtLeast(1)); private var i = 0; private var store = 0f
        fun process(x: Float, fb: Float, damp: Float): Float {
            val o = buf[i]
            store = o * (1f - damp) + store * damp
            buf[i] = x + store * fb
            i = (i + 1) % buf.size
            return o
        }
    }

    private class AllPass(size: Int) {
        private val buf = FloatArray(size.coerceAtLeast(1)); private var i = 0
        fun process(x: Float): Float {
            val b = buf[i]
            val o = -x + b
            buf[i] = x + b * 0.5f
            i = (i + 1) % buf.size
            return o
        }
    }
}
