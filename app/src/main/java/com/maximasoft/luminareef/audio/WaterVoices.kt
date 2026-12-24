package com.maximasoft.luminareef.audio

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Physical model of ringing air bubbles, the thing we actually hear when water moves.
 * A bubble of radius r (metres) rings at the Minnaert frequency f = 3.26 / r Hz, loses energy to
 * heat and sound at d = 0.13 / r + 0.0072 r^-1.5 per second, and its pitch climbs as it nears the surface
 * (van den Doel, "Physically based models for liquid sounds", 2005).
 */
class BubbleField(private val sr: Int, seed: Int, voices: Int) {
    private val rng = Rng(seed)
    private val ph = FloatArray(voices); private val f = FloatArray(voices); private val df = FloatArray(voices)
    private val a = FloatArray(voices); private val dec = FloatArray(voices); private val att = FloatArray(voices)
    private val gl = FloatArray(voices); private val gr = FloatArray(voices)
    private var next = 0

    /** Releases one bubble; [mm] radius, [amp] loudness, [pan] 0..1, [rise] how strongly the pitch climbs. */
    fun pop(mm: Float, amp: Float, pan: Float, rise: Float) {
        val k = next; next = (next + 1) % a.size
        val r = mm * 0.001f
        val hz = (3.26f / r).coerceAtMost(sr * 0.42f)
        val d = 0.13f / r + 0.0072f * r.pow(-1.5f)
        ph[k] = 0f; f[k] = hz / sr; df[k] = f[k] * rise * d / sr
        a[k] = amp; dec[k] = exp(-d / sr); att[k] = 0f
        val p = pan.coerceIn(0f, 1f); gl[k] = sqrt(1f - p); gr[k] = sqrt(p)
    }

    fun rnd() = rng

    fun add(out: FloatArray) {
        for (k in a.indices) {
            if (a[k] < 1e-4f) continue
            ph[k] += f[k]; if (ph[k] >= 1f) ph[k] -= 1f
            f[k] = (f[k] + df[k]).coerceAtMost(0.45f)
            att[k] += (1f - att[k]) * 0.08f
            val s = Dsp.sin1(ph[k]) * a[k] * att[k]
            a[k] *= dec[k]
            out[0] += s * gl[k]; out[1] += s * gr[k]
        }
    }
}

/** What a glass box of water does to a sound: a few low resonances and a soft top end. */
private class TankBody(sr: Int) {
    private val a = Svf(sr, 285f, 5f); private val b = Svf(sr, 540f, 6f); private val c = Svf(sr, 890f, 5f)
    private val lp = OnePole(Dsp.coefLp(7200f, sr))
    fun process(x: Float): Float {
        a.process(x); b.process(x); c.process(x)
        return lp.lp(x) * 0.8f + a.band * 0.10f + b.band * 0.08f + c.band * 0.05f
    }
}

/** Air stone: a fizzing curtain of small bubbles with now and then a fat, glugging one. */
class BubblesVoice(sr: Int) : Voice(sr) {
    override val reverbSend = 0.05f
    private val field = BubbleField(sr, 1717, 96)
    private val rng = Rng(1719)
    private val flow = Drift(Rng(1720), sr, 1.6f)
    private val slow = Drift(Rng(1721), sr, 7f)
    private val bodyL = TankBody(sr); private val bodyR = TankBody(sr)
    private var glug = 0; private var glugMm = 6f; private var glugPan = 0.5f; private var glugGap = 0
    private val o = FloatArray(2)

    override fun render(l: FloatArray, r: FloatArray, n: Int) {
        val dt = 1f / sr
        for (i in 0 until n) {
            val m = 0.35f + 0.65f * flow.next() * (0.5f + 0.5f * slow.next())
            if (rng.uni() < 170f * m * dt) { val u = rng.uni(); field.pop(0.75f + 2.6f * u * u, 0.045f * rng.range(0.3f, 1f) * (0.5f + u), 0.5f + rng.white() * 0.3f, 0.10f) }
            if (rng.uni() < 5f * m * dt) field.pop(rng.range(2.8f, 5f), rng.range(0.05f, 0.13f), 0.5f + rng.white() * 0.25f, 0.16f)
            // a pocket of air lets go: three to seven notes tumbling upwards
            if (glug == 0 && rng.uni() < 0.16f * dt) { glug = 3 + (rng.uni() * 5).toInt(); glugMm = rng.range(5f, 8.5f); glugPan = rng.range(0.25f, 0.75f); glugGap = 0 }
            if (glug > 0 && glugGap-- <= 0) { field.pop(glugMm, 0.17f, glugPan, 0.22f); glugMm *= rng.range(0.80f, 0.97f); glug--; glugGap = (sr * rng.range(0.035f, 0.10f)).toInt() }
            o[0] = 0f; o[1] = 0f; field.add(o)
            l[i] = bodyL.process(o[0]) * 3.0f; r[i] = bodyR.process(o[1]) * 3.0f
        }
    }
}

/**
 * A living-room aquarium at arm's length: the pump's mains hum through the cabinet, the filter outlet
 * splashing back into the tank, the air stone, and the odd gulp at the surface.
 */
class AquariumVoice(sr: Int) : Voice(sr) {
    override val reverbSend = 0.07f
    private val field = BubbleField(sr, 2203, 96)
    private val rng = Rng(2207)
    private val pinkL = PinkNoise(Rng(2211)); private val pinkR = PinkNoise(Rng(2213)); private val brown = BrownNoise(Rng(2217))
    private val spL = Svf(sr, 1500f, 0.7f); private val spR = Svf(sr, 1750f, 0.7f)
    private val low = Svf(sr, 190f, 0.8f)
    private val flow = Drift(Rng(2221), sr, 0.45f); private val swell = Drift(Rng(2223), sr, 5f); private val air = Drift(Rng(2227), sr, 2.2f)
    private val wob = Drift(Rng(2229), sr, 3f)
    private val bodyL = TankBody(sr); private val bodyR = TankBody(sr)
    private var h1 = 0f; private var h2 = 0f; private var h3 = 0f
    private var gulp = 0; private var gap = 0; private var gm = 6f
    private val o = FloatArray(2)

    override fun render(l: FloatArray, r: FloatArray, n: Int) {
        val dt = 1f / sr
        for (i in 0 until n) {
            // impeller hum: 50 Hz family with a slow beat, felt more than heard
            val w = 0.75f + 0.25f * wob.next()
            h1 += 100f * dt; h2 += 199.6f * dt; h3 += 300.9f * dt
            if (h1 > 1f) h1 -= 1f; if (h2 > 1f) h2 -= 1f; if (h3 > 1f) h3 -= 1f
            low.process(brown.next())
            val hum = (Dsp.sin1(h1) * 0.012f + Dsp.sin1(h2) * 0.007f + Dsp.sin1(h3) * 0.0035f) * w + low.band * 0.03f
            // outlet: a thin sheet of water falling a finger's width, hundreds of tiny entrained bubbles
            val f = 0.45f + 0.55f * flow.next() * (0.6f + 0.4f * swell.next())
            if (rng.uni() < 210f * f * dt) { val u = rng.uni(); field.pop(0.55f + 2.1f * u * u * u, 0.026f * rng.range(0.3f, 1f) * (0.4f + 1.2f * u), 0.30f + rng.white() * 0.16f, 0.08f) }
            if (rng.uni() < 7f * f * dt) field.pop(rng.range(2.2f, 4.6f), rng.range(0.025f, 0.075f), 0.32f + rng.white() * 0.15f, 0.2f)
            // air stone on the other side
            val m = 0.3f + 0.7f * air.next()
            if (rng.uni() < 48f * m * dt) { val u = rng.uni(); field.pop(1f + 2.4f * u * u, 0.034f * rng.range(0.3f, 1f), 0.72f + rng.white() * 0.12f, 0.12f) }
            // a fish gulps at the surface, or the filter burps
            if (gulp == 0 && rng.uni() < 0.07f * dt) { gulp = 2 + (rng.uni() * 4).toInt(); gm = rng.range(4.5f, 8f) }
            if (gulp > 0 && gap-- <= 0) { field.pop(gm, 0.11f, 0.5f + rng.white() * 0.2f, 0.25f); gm *= rng.range(0.78f, 0.95f); gulp--; gap = (sr * rng.range(0.04f, 0.12f)).toInt() }
            spL.process(pinkL.next()); spR.process(pinkR.next())
            o[0] = 0f; o[1] = 0f; field.add(o)
            l[i] = bodyL.process(o[0] + spL.band * 0.085f * f) * 4.2f + hum
            r[i] = bodyR.process(o[1] + spR.band * 0.050f * f) * 4.2f + hum
        }
    }
}

/** Small reactions to the player's touch; mixed in only while the soundscape is playing. */
class WaterFx(sr: Int) : Voice(sr) {
    enum class Fx { FEED, NIBBLE, GLASS }
    override val reverbSend = 0.25f
    private val field = BubbleField(sr, 3301, 40)
    private val rng = field.rnd()
    private val noise = Rng(3307)
    private val splash = Svf(sr, 2400f, 0.8f)
    private val body = TankBody(sr)
    private var env = 0f; private val envDec = Dsp.decay(0.05f, sr)
    // knuckle on glass: damped plate modes
    private val gf = floatArrayOf(182f, 431f, 768f, 1290f); private val gt = floatArrayOf(0.09f, 0.055f, 0.03f, 0.016f); private val gg = floatArrayOf(0.30f, 0.17f, 0.08f, 0.04f)
    private val gp = FloatArray(4); private val ga = FloatArray(4); private val gd = FloatArray(4) { Dsp.decay(gt[it], sr) }
    private var pan = 0.5f; private var left = 0; private var pops = 0; private var gap = 0; private var mm = 3f; private var amp = 0f
    private val o = FloatArray(2)
    val busy get() = left > 0

    fun hit(fx: Fx, x: Float) {
        pan = x.coerceIn(0.1f, 0.9f); left = sr
        when (fx) {
            Fx.FEED -> { env = 0.20f; pops = 7; mm = 3.6f; amp = 0.26f; gap = (sr * 0.012f).toInt() }
            Fx.NIBBLE -> { pops = 2; mm = rng.range(1.8f, 2.6f); amp = 0.10f; gap = 0 }
            Fx.GLASS -> for (k in 0..3) { ga[k] = gg[k]; gp[k] = 0f }
        }
    }

    override fun render(l: FloatArray, r: FloatArray, n: Int) {
        for (i in 0 until n) {
            if (pops > 0 && gap-- <= 0) { field.pop(mm * rng.range(0.55f, 1.25f), amp * rng.range(0.4f, 1f), pan + rng.white() * 0.1f, 0.22f); pops--; gap = (sr * rng.range(0.01f, 0.07f)).toInt() }
            splash.process(noise.white()); env *= envDec
            o[0] = 0f; o[1] = 0f; field.add(o)
            var g = 0f
            for (k in 0..3) if (ga[k] > 1e-4f) { gp[k] += gf[k] / sr; if (gp[k] > 1f) gp[k] -= 1f; g += Dsp.sin1(gp[k]) * ga[k]; ga[k] *= gd[k] }
            val s = body.process(g + splash.band * env * 0.5f)
            l[i] = o[0] + s * (1.2f - pan); r[i] = o[1] + s * (0.2f + pan)
            if (left > 0) left--
        }
    }
}
