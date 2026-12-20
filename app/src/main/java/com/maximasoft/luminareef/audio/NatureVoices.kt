package com.maximasoft.luminareef.audio

import com.maximasoft.luminareef.render.Lightning
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.max

/** One layer of the soundscape. Renders (overwrites) [n] stereo frames. */
abstract class Voice(val sr: Int) {
    open val reverbSend: Float = 0f
    abstract fun render(l: FloatArray, r: FloatArray, n: Int)
}

/** Short decaying event used by rain drops, bubbles, crackles and chirps. */
private class Grain {
    var active = false
    var phase = 0f
    var freq = 0f
    var sweep = 0f
    var amp = 0f
    var decay = 0f
    var panL = 1f
    var panR = 1f
    var noise = 0f
}

class NoiseVoice(sr: Int, private val type: Int, seed: Int) : Voice(sr) {
    private val rngL = Rng(seed)
    private val rngR = Rng(seed * 31 + 7)
    private val pinkL = PinkNoise(rngL); private val pinkR = PinkNoise(rngR)
    private val brownL = BrownNoise(rngL); private val brownR = BrownNoise(rngR)
    private val lpL = OnePole(Dsp.coefLp(9000f, sr)); private val lpR = OnePole(Dsp.coefLp(9000f, sr))
    override fun render(l: FloatArray, r: FloatArray, n: Int) {
        for (i in 0 until n) {
            when (type) {
                0 -> { l[i] = lpL.lp(rngL.white()) * 0.22f; r[i] = lpR.lp(rngR.white()) * 0.22f }
                1 -> { l[i] = pinkL.next() * 0.5f; r[i] = pinkR.next() * 0.5f }
                else -> { l[i] = brownL.next() * 0.6f; r[i] = brownR.next() * 0.6f }
            }
        }
    }
}

class RainVoice(sr: Int) : Voice(sr) {
    private val rng = Rng(911)
    private val pinkL = PinkNoise(Rng(5)); private val pinkR = PinkNoise(Rng(6))
    private val bpL = Svf(sr, 2200f, 0.5f); private val bpR = Svf(sr, 2400f, 0.5f)
    private val lpL = OnePole(Dsp.coefLp(5000f, sr)); private val lpR = OnePole(Dsp.coefLp(5000f, sr))
    private val drift = Drift(rng, sr, 6f)
    private val drops = Array(28) { Grain() }
    private val dropHp = OnePole(Dsp.coefLp(1500f, sr))

    override fun render(l: FloatArray, r: FloatArray, n: Int) {
        val dt = 1f / sr
        for (i in 0 until n) {
            val m = 0.75f + 0.25f * drift.next()
            bpL.process(pinkL.next()); bpR.process(pinkR.next())
            var sl = lpL.lp(bpL.band + bpL.high * 0.3f) * 0.55f * m
            var sr2 = lpR.lp(bpR.band + bpR.high * 0.3f) * 0.55f * m
            if (rng.uni() < 30f * dt) spawn()
            for (g in drops) {
                if (!g.active) continue
                val s = (Dsp.sin1(g.phase) * 0.6f + dropHp.hp(rng.white()) * g.noise) * g.amp
                g.phase += g.freq * dt
                g.freq *= g.sweep
                g.amp *= g.decay
                if (g.amp < 0.0005f) g.active = false
                sl += s * g.panL; sr2 += s * g.panR
            }
            l[i] = sl; r[i] = sr2
        }
    }

    private fun spawn() {
        val g = drops.firstOrNull { !it.active } ?: return
        g.active = true
        g.phase = 0f
        g.freq = rng.range(1800f, 5200f)
        g.sweep = 1f - rng.range(0f, 0.00004f)
        g.amp = rng.range(0.02f, 0.11f)
        g.decay = Dsp.decay(rng.range(0.006f, 0.02f), sr)
        val p = rng.uni()
        g.panL = 1f - p * 0.8f; g.panR = 0.2f + p * 0.8f
        g.noise = rng.range(0.2f, 0.8f)
    }
}

class ThunderVoice(sr: Int) : Voice(sr) {
    private val rng = Rng(4242)
    private val brown = BrownNoise(rng)
    private val brown2 = BrownNoise(Rng(99))
    private val lp = Svf(sr, 160f, 0.7f)
    private val lp2 = Svf(sr, 120f, 0.7f)
    private val crackHp = OnePole(Dsp.coefLp(1200f, sr))
    private var untilNext = (sr * rng.range(3f, 8f)).toInt()
    private var env = 0f
    private var envTarget = 0f
    private var crack = 0f
    private var rumbleDecay = 0.9999f
    private var bumps = 0
    private val drift = Drift(rng, sr, 0.4f)

    override fun render(l: FloatArray, r: FloatArray, n: Int) {
        for (i in 0 until n) {
            untilNext--
            if (untilNext <= 0) {
                untilNext = (sr * rng.range(18f, 45f)).toInt()
                envTarget = rng.range(0.6f, 1f)
                crack = if (rng.chance(0.6f)) rng.range(0.3f, 0.7f) else 0f
                rumbleDecay = Dsp.decay(rng.range(3f, 7f), sr)
                bumps = (sr * rng.range(1.5f, 3f)).toInt()
                Lightning.strikeAt = System.currentTimeMillis()
            }
            if (envTarget > 0f) {
                env += (envTarget - env) * 0.0004f
                if (env >= envTarget * 0.95f) envTarget = 0f
            } else {
                env *= rumbleDecay
            }
            val wob = if (bumps > 0) { bumps--; 0.6f + 0.8f * drift.next() } else 0.8f + 0.2f * drift.next()
            lp.process(brown.next())
            lp2.process(brown2.next())
            val c = crackHp.hp(rng.white()) * crack
            crack *= 0.99985f
            val distant = 0.04f
            l[i] = (lp.low * (env * wob + distant) * 2.2f + c * 0.4f)
            r[i] = (lp2.low * (env * wob + distant) * 2.2f + c * 0.35f)
        }
    }
}

class BubblesVoice(sr: Int) : Voice(sr) {
    private val rng = Rng(1717)
    private val hum = BrownNoise(rng)
    private val humLp = Svf(sr, 260f, 0.6f)
    private val bubbles = Array(18) { Grain() }
    private var burst = 0

    override fun render(l: FloatArray, r: FloatArray, n: Int) {
        val dt = 1f / sr
        for (i in 0 until n) {
            humLp.process(hum.next())
            var sl = humLp.low * 0.5f
            var sr2 = sl
            val rate = if (burst > 0) { burst--; 40f } else 4f
            if (rng.uni() < rate * dt) spawn()
            if (rng.uni() < 0.12f * dt) burst = (sr * rng.range(0.3f, 0.9f)).toInt()
            for (g in bubbles) {
                if (!g.active) continue
                val s = Dsp.sin1(g.phase) * g.amp
                g.phase += g.freq * dt
                g.freq *= g.sweep
                g.amp *= g.decay
                if (g.amp < 0.0005f) g.active = false
                sl += s * g.panL; sr2 += s * g.panR
            }
            l[i] = sl; r[i] = sr2
        }
    }

    private fun spawn() {
        val g = bubbles.firstOrNull { !it.active } ?: return
        g.active = true
        g.phase = 0f
        g.freq = rng.range(350f, 1300f)
        g.sweep = 1f + rng.range(0.00004f, 0.00012f)
        g.amp = rng.range(0.04f, 0.16f)
        g.decay = Dsp.decay(rng.range(0.025f, 0.08f), sr)
        val p = rng.uni()
        g.panL = 1f - p * 0.7f; g.panR = 0.3f + p * 0.7f
    }
}

class OceanVoice(sr: Int) : Voice(sr) {
    private inner class Wave(seed: Int, offset: Float) {
        val rng = Rng(seed)
        val pink = PinkNoise(rng)
        val lp = Svf(sr, 400f, 0.6f)
        val hp = OnePole(Dsp.coefLp(2500f, sr))
        var phase = offset
        var period = rng.range(8f, 12f)
        var counter = 0
        fun next(): Float {
            phase += 1f / (period * sr)
            if (phase >= 1f) { phase -= 1f; period = rng.range(7f, 12f) }
            val env = if (phase < 0.55f) (phase / 0.55f).let { it * it } else exp(-(phase - 0.55f) * 5f)
            if (counter-- <= 0) { lp.set(250f + 2400f * env, 0.6f); counter = 64 }
            val x = pink.next()
            lp.process(x)
            val foam = hp.hp(rng.white()) * max(0f, env - 0.3f) * 0.25f
            return lp.low * (0.15f + 0.85f * env) * 1.3f + foam
        }
    }
    private val a = Wave(31, 0f)
    private val b = Wave(57, 0.45f)
    override fun render(l: FloatArray, r: FloatArray, n: Int) {
        for (i in 0 until n) {
            val wa = a.next()
            val wb = b.next()
            l[i] = wa * 0.8f + wb * 0.3f
            r[i] = wb * 0.8f + wa * 0.3f
        }
    }
}

class WaterfallVoice(sr: Int) : Voice(sr) {
    private val rngL = Rng(71); private val rngR = Rng(73)
    private val bpL = Svf(sr, 1100f, 0.4f); private val bpR = Svf(sr, 1250f, 0.4f)
    private val rumble = BrownNoise(Rng(75))
    private val rLp = Svf(sr, 140f, 0.7f)
    private val drift = Drift(rngL, sr, 3f)
    override fun render(l: FloatArray, r: FloatArray, n: Int) {
        for (i in 0 until n) {
            val m = 0.85f + 0.15f * drift.next()
            bpL.process(rngL.white()); bpR.process(rngR.white())
            rLp.process(rumble.next())
            val low = rLp.low * 0.9f
            l[i] = (bpL.band * 0.35f + bpL.low * 0.12f) * m + low
            r[i] = (bpR.band * 0.35f + bpR.low * 0.12f) * m + low
        }
    }
}

class ForestVoice(sr: Int) : Voice(sr) {
    private val rng = Rng(2024)
    private val wind = PinkNoise(rng)
    private val windLp = Svf(sr, 500f, 0.7f)
    private val leaves = OnePole(Dsp.coefLp(3000f, sr))
    private val windDrift = Drift(rng, sr, 5f)
    private val leafDrift = Drift(Rng(3), sr, 1.5f)
    private var counter = 0

    // bird song state
    private var untilSong = (sr * 1.5f).toInt()
    private var chirpsLeft = 0
    private var gap = 0
    private var cPhase = 0f
    private var cTime = 0f
    private var cLen = 0f
    private var f0 = 0f
    private var f1 = 0f
    private var vib = 0f
    private var cAmp = 0f
    private var pan = 0.5f

    override fun render(l: FloatArray, r: FloatArray, n: Int) {
        val dt = 1f / sr
        for (i in 0 until n) {
            val wd = windDrift.next()
            if (counter-- <= 0) { windLp.set(300f + 700f * wd, 0.7f); counter = 64 }
            windLp.process(wind.next())
            val ld = leafDrift.next()
            val rustle = leaves.hp(rng.white()) * (ld * ld) * 0.05f
            var s = 0f
            // bird songs
            if (chirpsLeft <= 0) {
                untilSong--
                if (untilSong <= 0) {
                    chirpsLeft = 2 + (rng.uni() * 6).toInt()
                    pan = rng.uni()
                    f0 = rng.range(2200f, 4800f)
                    f1 = f0 * rng.range(0.7f, 1.5f)
                    vib = if (rng.chance(0.4f)) rng.range(20f, 60f) else 0f
                    cLen = rng.range(0.05f, 0.14f)
                    cAmp = rng.range(0.05f, 0.14f)
                    gap = 0
                    cTime = 0f
                    untilSong = (sr * rng.range(2f, 7f)).toInt()
                }
            } else if (gap > 0) {
                gap--
            } else {
                val t = cTime / cLen
                val env = if (t < 1f) kotlin.math.sin(PI.toFloat() * t) else 0f
                val f = f0 + (f1 - f0) * t + Dsp.sin1(cTime * vib) * 200f
                cPhase += f * dt
                s = Dsp.sin1(cPhase) * env * cAmp
                cTime += dt
                if (cTime >= cLen) {
                    chirpsLeft--
                    cTime = 0f
                    gap = (sr * rng.range(0.05f, 0.16f)).toInt()
                    f0 *= rng.range(0.9f, 1.1f)
                    f1 *= rng.range(0.9f, 1.1f)
                }
            }
            val w = windLp.low * (0.25f + 0.5f * wd)
            l[i] = w + rustle + s * (1f - pan * 0.8f)
            r[i] = w * 0.95f + rustle * 0.9f + s * (0.2f + pan * 0.8f)
        }
    }
}

class FireVoice(sr: Int) : Voice(sr) {
    private val rng = Rng(555)
    private val roar = BrownNoise(rng)
    private val roarLp = Svf(sr, 380f, 0.7f)
    private val flicker = Drift(rng, sr, 0.35f)
    private val crackles = Array(14) { Grain() }
    private val hp = OnePole(Dsp.coefLp(2500f, sr))
    private var cluster = 0

    override fun render(l: FloatArray, r: FloatArray, n: Int) {
        val dt = 1f / sr
        for (i in 0 until n) {
            val f = flicker.next()
            roarLp.process(roar.next())
            var sl = roarLp.low * (0.5f + 0.5f * f) * 0.9f
            var sr2 = sl
            val rate = if (cluster > 0) { cluster--; 60f } else 7f
            if (rng.uni() < rate * dt) spawn(false)
            if (rng.uni() < 0.6f * dt) cluster = (sr * rng.range(0.05f, 0.3f)).toInt()
            if (rng.uni() < 0.25f * dt) spawn(true)
            for (g in crackles) {
                if (!g.active) continue
                val s = if (g.freq > 0f) Dsp.sin1(g.phase) * g.amp else hp.hp(rng.white()) * g.amp
                g.phase += g.freq * dt
                g.amp *= g.decay
                if (g.amp < 0.0005f) g.active = false
                sl += s * g.panL; sr2 += s * g.panR
            }
            l[i] = sl; r[i] = sr2
        }
    }

    private fun spawn(pop: Boolean) {
        val g = crackles.firstOrNull { !it.active } ?: return
        g.active = true
        g.phase = 0f
        g.freq = if (pop) rng.range(180f, 420f) else 0f
        val big = rng.uni()
        g.amp = if (pop) rng.range(0.1f, 0.22f) else 0.04f + big * big * big * 0.5f
        g.decay = Dsp.decay(if (pop) rng.range(0.02f, 0.05f) else rng.range(0.002f, 0.012f), sr)
        val p = rng.uni()
        g.panL = 1f - p * 0.6f; g.panR = 0.4f + p * 0.6f
    }
}

class CricketsVoice(sr: Int) : Voice(sr) {
    private class Cricket(val freq: Float, val period: Float, var t: Float, val gain: Float, val pan: Float, val pulses: Int) { var ph = 0f }
    private val rng = Rng(88)
    private val crickets = listOf(
        Cricket(4400f, 0.72f, 0f, 0.06f, 0.2f, 3),
        Cricket(4650f, 0.86f, 0.3f, 0.045f, 0.8f, 4),
        Cricket(4100f, 1.1f, 0.5f, 0.025f, 0.5f, 3),
    )
    private val air = BrownNoise(rng)
    private val airLp = Svf(sr, 300f, 0.7f)
    override fun render(l: FloatArray, r: FloatArray, n: Int) {
        val dt = 1f / sr
        for (i in 0 until n) {
            airLp.process(air.next())
            var sl = airLp.low * 0.25f
            var sr2 = sl
            for (c in crickets) {
                c.ph += c.freq * dt
                if (c.ph > 1f) c.ph -= 1f
                c.t += dt
                if (c.t > c.period) c.t -= c.period
                val pulseLen = 0.016f
                val spacing = 0.034f
                val k = (c.t / spacing).toInt()
                val inPulse = k < c.pulses && (c.t - k * spacing) < pulseLen
                if (inPulse) {
                    val pt = (c.t - k * spacing) / pulseLen
                    val env = kotlin.math.sin(PI.toFloat() * pt)
                    val s = Dsp.sin1(c.ph) * env * c.gain
                    sl += s * (1f - c.pan); sr2 += s * c.pan
                }
            }
            l[i] = sl; r[i] = sr2
        }
    }
}

/** Distant whale song: slow gliding moans over a deep underwater hush. */
class WhaleVoice(sr: Int) : Voice(sr) {
    override val reverbSend = 0.85f
    private val rng = Rng(4410)
    private val hush = BrownNoise(Rng(4411))
    private val hushLp = Svf(sr, 180f, 0.5f)
    private val swell = Drift(Rng(4412), sr, 6f)
    private var gap = (sr * 2.5f).toInt()
    private var callLen = 0
    private var callPos = 0
    private var f0 = 0f
    private var f1 = 0f
    private var f2 = 0f
    private var ph = 0f
    private var ph2 = 0f
    private var vib = 0f
    private var pan = 0.5f
    private var gain = 0f
    private val formant = Svf(sr, 600f, 2.5f)
    private var fCounter = 0

    private fun newCall() {
        callLen = (sr * rng.range(2.2f, 4.5f)).toInt()
        callPos = 0
        val base = rng.range(110f, 260f)
        f0 = base
        f1 = base * rng.range(0.55f, 1.9f)
        f2 = base * rng.range(0.6f, 1.4f)
        pan = rng.range(0.2f, 0.8f)
        gain = rng.range(0.16f, 0.26f)
    }

    override fun render(l: FloatArray, r: FloatArray, n: Int) {
        val dt = 1f / sr
        for (i in 0 until n) {
            hushLp.process(hush.next())
            val bed = hushLp.low * (0.55f + 0.25f * swell.next())
            var s = 0f
            if (callLen > 0) {
                val t = callPos / callLen.toFloat()
                // three-point glide: rise or fall, then settle
                val f = if (t < 0.5f) f0 + (f1 - f0) * (t * 2f) else f1 + (f2 - f1) * ((t - 0.5f) * 2f)
                vib += dt * 5.2f
                val freq = f * (1f + 0.012f * Dsp.sin1(vib))
                ph += freq * dt; if (ph >= 1f) ph -= 1f
                ph2 += freq * 2.01f * dt; if (ph2 >= 1f) ph2 -= 1f
                val env = (t / 0.18f).coerceAtMost(1f) * ((1f - t) / 0.35f).coerceAtMost(1f)
                val raw = Dsp.sin1(ph) + 0.45f * Dsp.sin1(ph2) + 0.2f * Dsp.tri1(ph)
                if (fCounter-- <= 0) { formant.set(freq * 2.5f + 300f, 2.2f); fCounter = 64 }
                formant.process(raw)
                s = (raw * 0.6f + formant.band * 0.5f) * env * env * gain
                callPos++
                if (callPos >= callLen) { callLen = 0; gap = (sr * rng.range(3f, 9f)).toInt() }
            } else if (gap-- <= 0) newCall()
            l[i] = (bed + s * (1.2f - pan)) * 0.4f
            r[i] = (bed + s * (0.2f + pan)) * 0.4f
        }
    }
}
