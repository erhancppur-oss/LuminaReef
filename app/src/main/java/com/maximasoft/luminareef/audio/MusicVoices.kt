package com.maximasoft.luminareef.audio

import kotlin.math.sqrt

/**
 * Generative, never-repeating music. Each voice composes on the fly from calm chord progressions,
 * so there are no audio files and no licences to worry about.
 */
private object Harmony {
    /** Chord progressions as lists of chords; each chord = midi notes (root first). */
    val calm = listOf(
        listOf(intArrayOf(48, 55, 59, 64), intArrayOf(45, 52, 55, 60), intArrayOf(41, 48, 52, 57), intArrayOf(43, 50, 55, 59)), // Cmaj7 Am7 Fmaj7 G
        listOf(intArrayOf(41, 48, 52, 57), intArrayOf(40, 47, 50, 55), intArrayOf(38, 45, 48, 53), intArrayOf(36, 43, 47, 52)), // F Em Dm C
        listOf(intArrayOf(43, 50, 54, 59), intArrayOf(40, 47, 50, 55), intArrayOf(36, 43, 47, 52), intArrayOf(38, 45, 50, 54)), // G Em C D
        listOf(intArrayOf(45, 52, 55, 60), intArrayOf(41, 48, 52, 57), intArrayOf(48, 55, 59, 64), intArrayOf(43, 50, 55, 59)), // Am F C G
    )
    /** Major pentatonic pitch classes of C (the progressions are all diatonic to C). */
    val penta = intArrayOf(0, 2, 4, 7, 9)

    fun pentaNote(index: Int): Int {
        val oct = Math.floorDiv(index, 5)
        val deg = Math.floorMod(index, 5)
        return 60 + oct * 12 + penta[deg]
    }
}

/** Simple additive "piano/bell" note pool. */
private class NotePool(private val sr: Int, size: Int, private val partials: Int, private val ratios: FloatArray, private val gains: FloatArray) {
    class N(p: Int) {
        var active = false
        var freq = 0f
        val ph = FloatArray(p)
        val amp = FloatArray(p)
        val dec = FloatArray(p)
        var attack = 0f
        var attackStep = 0f
        var panL = 1f
        var panR = 1f
    }
    val notes = Array(size) { N(partials) }

    fun play(midi: Float, vel: Float, decaySec: Float, pan: Float, detuneCents: Float = 0f, attackSec: Float = 0.004f) {
        val n = notes.firstOrNull { !it.active } ?: notes.minByOrNull { it.amp[0] } ?: return
        n.active = true
        n.freq = Dsp.midiHz(midi + detuneCents / 100f)
        for (k in 0 until partials) {
            n.ph[k] = 0f
            n.amp[k] = vel * gains[k]
            n.dec[k] = Dsp.decay(decaySec / (1f + 0.7f * k), sr)
        }
        n.attack = 0f
        n.attackStep = 1f / (attackSec * sr).coerceAtLeast(1f)
        n.panL = 1f - pan * 0.7f
        n.panR = 0.3f + pan * 0.7f
    }

    fun render(l: FloatArray, r: FloatArray, n: Int, pitchMod: Float = 1f) {
        val dt = 1f / sr
        for (note in notes) {
            if (!note.active) continue
            for (i in 0 until n) {
                if (note.attack < 1f) note.attack = (note.attack + note.attackStep).coerceAtMost(1f)
                var s = 0f
                for (k in 0 until partials) {
                    s += Dsp.sin1(note.ph[k]) * note.amp[k]
                    note.ph[k] += note.freq * ratios[k] * dt * pitchMod
                    if (note.ph[k] > 1f) note.ph[k] -= 1f
                    note.amp[k] *= note.dec[k]
                }
                s *= note.attack
                l[i] += s * note.panL
                r[i] += s * note.panR
            }
            if (note.amp[0] < 0.0004f) note.active = false
        }
    }
}

private fun inharmonic(n: Int, b: Float) = FloatArray(n) { val k = it + 1f; k * sqrt(1f + b * k * k) }

class PianoVoice(sr: Int) : Voice(sr) {
    override val reverbSend = 0.5f
    private val rng = Rng(314)
    private val pool = NotePool(sr, 18, 4, inharmonic(4, 0.0004f), floatArrayOf(1f, 0.42f, 0.2f, 0.1f))
    private var prog = Harmony.calm[rng.next().let { Math.floorMod(it, Harmony.calm.size) }]
    private var chord = 0
    private var beat = 0
    private val beatLen = (sr * 0.92f).toInt()
    private var counter = 0
    private var melody = 7
    private var restBar = false

    override fun render(l: FloatArray, r: FloatArray, n: Int) {
        java.util.Arrays.fill(l, 0, n, 0f)
        java.util.Arrays.fill(r, 0, n, 0f)
        var i = 0
        while (i < n) {
            if (counter <= 0) { tick(); counter = beatLen / 2 }
            val step = minOf(counter, n - i)
            counter -= step
            i += step
        }
        pool.render(l, r, n)
    }

    private var half = 0
    private fun tick() {
        val onBeat = half % 2 == 0
        half++
        if (onBeat) {
            if (beat % 8 == 0) {
                if (beat > 0) chord = (chord + 1) % prog.size
                if (chord == 0 && beat > 0 && rng.chance(0.3f)) prog = Harmony.calm[Math.floorMod(rng.next(), Harmony.calm.size)]
                val c = prog[chord]
                pool.play(c[0].toFloat() - 12f + 12f, 0.28f, 5f, 0.35f)
                // rolled chord a moment later
                c.drop(1).forEachIndexed { k, m -> pending.add(floatArrayOf(m.toFloat() + 12f, 0.12f, (k + 1) * 0.07f)) }
                restBar = rng.chance(0.15f)
            }
            beat++
        }
        flushPending()
        if (restBar) return
        val p = if (onBeat) 0.55f else 0.2f
        if (rng.chance(p)) {
            melody = (melody + listOf(-2, -1, -1, 0, 1, 1, 2, 3, -3)[Math.floorMod(rng.next(), 9)]).coerceIn(3, 14)
            val note = Harmony.pentaNote(melody).toFloat()
            pool.play(note, rng.range(0.12f, 0.22f), 3.2f - (note - 60f) / 30f, rng.range(0.4f, 0.7f))
        }
    }

    private val pending = ArrayList<FloatArray>()
    private fun flushPending() {
        // play the rolled notes right away (offsets are tiny compared to the half-beat grid)
        pending.forEach { pool.play(it[0], it[1], 4f, 0.5f) }
        pending.clear()
    }
}

class AmbientVoice(sr: Int) : Voice(sr) {
    override val reverbSend = 0.65f
    private class Pad { var f = 0f; var ph1 = 0f; var ph2 = 0f; var env = 0f; var target = 0f; var active = false }
    private val rng = Rng(777)
    private val pads = Array(12) { Pad() }
    private val bells = NotePool(sr, 6, 3, floatArrayOf(1f, 2.76f, 5.4f), floatArrayOf(1f, 0.3f, 0.12f))
    private val lpL = Svf(sr, 1200f, 0.6f)
    private val lpR = Svf(sr, 1300f, 0.6f)
    private val drift = Drift(rng, sr, 8f)
    private var counter = 0
    private var chordTimer = 0
    private var prog = Harmony.calm[1]
    private var chord = 0
    private var filterCounter = 0

    override fun render(l: FloatArray, r: FloatArray, n: Int) {
        val dt = 1f / sr
        val attack = 1f / (4f * sr)
        val release = 1f / (6f * sr)
        for (i in 0 until n) {
            if (chordTimer-- <= 0) {
                chordTimer = (sr * rng.range(10f, 15f)).toInt()
                pads.forEach { it.target = 0f }
                val c = prog[chord]
                chord = (chord + 1) % prog.size
                if (chord == 0) prog = Harmony.calm[Math.floorMod(rng.next(), Harmony.calm.size)]
                c.forEachIndexed { k, m ->
                    val p = pads.firstOrNull { !it.active } ?: return@forEachIndexed
                    p.active = true
                    p.f = Dsp.midiHz(m.toFloat() + if (k == 0) 0f else 12f)
                    p.env = 0f
                    p.target = if (k == 0) 0.7f else 0.45f
                }
            }
            if (counter-- <= 0) {
                counter = (sr * rng.range(3f, 8f)).toInt()
                if (rng.chance(0.6f)) bells.play(Harmony.pentaNote(10 + Math.floorMod(rng.next(), 6)).toFloat(), 0.05f, 6f, rng.uni())
            }
            var sl = 0f
            var sr2 = 0f
            for (p in pads) {
                if (!p.active) continue
                p.env += if (p.env < p.target) attack else -release
                if (p.target == 0f && p.env <= 0f) { p.active = false; continue }
                p.ph1 += p.f * dt; if (p.ph1 > 1f) p.ph1 -= 1f
                p.ph2 += p.f * 1.003f * dt; if (p.ph2 > 1f) p.ph2 -= 1f
                sl += Dsp.tri1(p.ph1) * p.env * 0.08f
                sr2 += Dsp.tri1(p.ph2) * p.env * 0.08f
            }
            if (filterCounter-- <= 0) {
                val d = drift.next()
                lpL.set(500f + 1500f * d, 0.6f); lpR.set(550f + 1500f * d, 0.6f)
                filterCounter = 64
            }
            lpL.process(sl); lpR.process(sr2)
            l[i] = lpL.low; r[i] = lpR.low
        }
        bells.render(l, r, n)
    }
}

class LofiVoice(sr: Int) : Voice(sr) {
    override val reverbSend = 0.25f
    private val rng = Rng(1984)
    private val keys = NotePool(sr, 16, 3, floatArrayOf(1f, 2f, 7.1f), floatArrayOf(1f, 0.28f, 0.06f))
    private val bass = NotePool(sr, 3, 2, floatArrayOf(1f, 2f), floatArrayOf(1f, 0.15f))
    private val chords = listOf(
        intArrayOf(38, 53, 57, 60, 64), // Dm9
        intArrayOf(43, 53, 57, 59, 64), // G13
        intArrayOf(36, 52, 55, 59, 62), // Cmaj9
        intArrayOf(45, 55, 60, 64, 67), // Am9
    )
    private val bpm = 74f
    private val eighth = (sr * 60f / bpm / 2f).toInt()
    private var counter = 0
    private var step = 0
    private var bar = 0
    // drums
    private var kickAmp = 0f; private var kickPh = 0f; private var kickF = 0f
    private var snAmp = 0f; private var snTone = 0f
    private var hatAmp = 0f
    private val snBp = Svf(sr, 1800f, 1.2f)
    private val hatHp = OnePole(Dsp.coefLp(6000f, sr))
    private val warmL = OnePole(Dsp.coefLp(4200f, sr)); private val warmR = OnePole(Dsp.coefLp(4200f, sr))
    private val hiss = OnePole(Dsp.coefLp(3000f, sr))
    private var wow = 0f

    override fun render(l: FloatArray, r: FloatArray, n: Int) {
        java.util.Arrays.fill(l, 0, n, 0f)
        java.util.Arrays.fill(r, 0, n, 0f)
        val dt = 1f / sr
        val kickDec = Dsp.decay(0.22f, sr)
        val snDec = Dsp.decay(0.12f, sr)
        val hatDec = Dsp.decay(0.028f, sr)
        for (i in 0 until n) {
            if (counter-- <= 0) {
                val swing = if (step % 2 == 0) 1.16f else 0.84f
                counter = (eighth * swing).toInt()
                onStep(step)
                step = (step + 1) % 8
                if (step == 0) bar++
            }
            // kick
            var d = 0f
            if (kickAmp > 0.0005f) {
                kickF = 48f + (kickF - 48f) * 0.9993f
                kickPh += kickF * dt; if (kickPh > 1f) kickPh -= 1f
                d += Dsp.sin1(kickPh) * kickAmp
                kickAmp *= kickDec
            }
            if (snAmp > 0.0005f) {
                snBp.process(rng.white())
                d += snBp.band * snAmp * 0.9f + Dsp.sin1(snTone) * snAmp * 0.25f
                snTone += 190f * dt; if (snTone > 1f) snTone -= 1f
                snAmp *= snDec
            }
            if (hatAmp > 0.0005f) {
                d += hatHp.hp(rng.white()) * hatAmp
                hatAmp *= hatDec
            }
            // vinyl
            var v = hiss.lp(rng.white()) * 0.012f
            if (rng.uni() < 4f * dt) v += rng.white() * 0.12f
            l[i] = d + v
            r[i] = d * 0.95f + v
        }
        wow += n.toFloat() / sr * 0.45f
        val pm = 1f + Dsp.sin1(wow) * 0.0018f
        keys.render(l, r, n, pm)
        bass.render(l, r, n)
        for (i in 0 until n) { l[i] = warmL.lp(l[i]); r[i] = warmR.lp(r[i]) }
    }

    private fun onStep(s: Int) {
        val c = chords[bar % chords.size]
        when (s) {
            0 -> {
                kickAmp = 0.5f; kickF = 120f
                bass.play(c[0].toFloat(), 0.32f, 1.2f, 0.5f)
                c.drop(1).forEachIndexed { k, m -> keys.play(m.toFloat(), 0.07f + k * 0.005f, 2.2f, 0.3f + k * 0.1f, rng.range(-6f, 6f)) }
            }
            2, 6 -> snAmp = 0.35f
            3 -> if (rng.chance(0.5f)) c.drop(2).forEach { keys.play(it.toFloat(), 0.05f, 1.2f, 0.6f, rng.range(-6f, 6f)) }
            4 -> { kickAmp = 0.45f; kickF = 120f; if (rng.chance(0.5f)) bass.play(c[0].toFloat() + 7f, 0.22f, 0.8f, 0.5f) }
            5 -> if (rng.chance(0.3f)) { kickAmp = 0.3f; kickF = 110f }
            7 -> if (rng.chance(0.35f)) keys.play((c[3] + 12).toFloat(), 0.05f, 1.5f, 0.7f)
        }
        if (rng.chance(0.9f)) hatAmp = if (s % 2 == 0) 0.12f else 0.07f
    }
}

class BowlsVoice(sr: Int) : Voice(sr) {
    override val reverbSend = 0.55f
    private val rng = Rng(108)
    private val bowls = NotePool(sr, 10, 4, floatArrayOf(1f, 2.71f, 5.15f, 8.17f), floatArrayOf(1f, 0.5f, 0.22f, 0.1f))
    private val roots = floatArrayOf(55f, 57f, 60f, 62f, 64f, 67f)
    private var counter = sr / 2
    private var dronePh1 = 0f; private var dronePh2 = 0f; private var dronePh3 = 0f
    private val drift = Drift(rng, sr, 6f)

    override fun render(l: FloatArray, r: FloatArray, n: Int) {
        val dt = 1f / sr
        val f1 = Dsp.midiHz(43f)
        for (i in 0 until n) {
            if (counter-- <= 0) {
                counter = (sr * rng.range(9f, 16f)).toInt()
                val m = roots[Math.floorMod(rng.next(), roots.size)]
                val pan = rng.uni()
                bowls.play(m, 0.22f, 16f, pan, attackSec = 0.01f)
                bowls.play(m, 0.12f, 14f, 1f - pan, detuneCents = 4f, attackSec = 0.01f)
            }
            val d = drift.next()
            dronePh1 += f1 * dt; if (dronePh1 > 1f) dronePh1 -= 1f
            dronePh2 += f1 * 1.5f * dt; if (dronePh2 > 1f) dronePh2 -= 1f
            dronePh3 += f1 * 2.003f * dt; if (dronePh3 > 1f) dronePh3 -= 1f
            val drone = (Dsp.sin1(dronePh1) * 0.06f + Dsp.sin1(dronePh2) * 0.035f * d + Dsp.sin1(dronePh3) * 0.02f)
            l[i] = drone; r[i] = drone
        }
        bowls.render(l, r, n)
    }
}

class HarpVoice(sr: Int) : Voice(sr) {
    override val reverbSend = 0.5f
    private class Str(maxLen: Int) {
        val buf = FloatArray(maxLen)
        var len = 1
        var idx = 0
        var active = false
        var pan = 0.5f
        var gain = 0f
    }
    private val rng = Rng(5150)
    private val strings = Array(12) { Str(sr / 50) }
    private val prog = Harmony.calm[3]
    private var chord = 0
    private var step = 0
    private var counter = 0
    private val stepLen = (sr * 0.42f).toInt()

    private fun pluck(midi: Int, gain: Float) {
        val s = strings.firstOrNull { !it.active } ?: strings[Math.floorMod(rng.next(), strings.size)]
        val f = Dsp.midiHz(midi.toFloat())
        s.len = (sr / f).toInt().coerceIn(2, s.buf.size - 1)
        for (k in 0 until s.len) s.buf[k] = rng.white() * 0.5f
        // soften the excitation for a warm pluck
        for (k in 1 until s.len) s.buf[k] = (s.buf[k] + s.buf[k - 1]) * 0.5f
        s.idx = 0
        s.active = true
        s.gain = gain
        s.pan = 0.2f + ((midi - 48) / 36f).coerceIn(0f, 1f) * 0.6f
    }

    override fun render(l: FloatArray, r: FloatArray, n: Int) {
        for (i in 0 until n) {
            if (counter-- <= 0) {
                counter = stepLen
                val c = prog[chord]
                val pattern = intArrayOf(0, 1, 2, 3, 2, 1, 2, 3)
                val k = pattern[step % 8]
                val note = if (k == 0) c[0] else c[k] + 12
                if (step % 8 == 0 || rng.chance(0.85f)) pluck(note, if (k == 0) 0.5f else 0.35f)
                if (step % 8 == 4 && rng.chance(0.5f)) pluck(Harmony.pentaNote(8 + Math.floorMod(rng.next(), 5)), 0.22f)
                step++
                if (step % 16 == 0) chord = (chord + 1) % prog.size
            }
            var sl = 0f
            var sr2 = 0f
            for (s in strings) {
                if (!s.active) continue
                val a = s.buf[s.idx]
                val b = s.buf[(s.idx + 1) % s.len]
                val y = (a + b) * 0.4985f
                s.buf[s.idx] = y
                s.idx = (s.idx + 1) % s.len
                val o = a * s.gain
                sl += o * (1f - s.pan); sr2 += o * s.pan
                if (s.idx == 0 && kotlin.math.abs(y) < 0.0003f) s.active = false
            }
            l[i] = sl; r[i] = sr2
        }
    }
}

/** One-shot chimes (focus timer finished, rewards). */
class ChimeVoice(sr: Int) : Voice(sr) {
    override val reverbSend = 0.6f
    private val pool = NotePool(sr, 8, 4, floatArrayOf(1f, 2.76f, 5.4f, 8.93f), floatArrayOf(1f, 0.4f, 0.2f, 0.08f))
    fun ring(gentle: Boolean) {
        if (gentle) {
            pool.play(76f, 0.25f, 4f, 0.4f, attackSec = 0.005f)
        } else {
            pool.play(72f, 0.25f, 5f, 0.3f, attackSec = 0.005f)
            pool.play(79f, 0.18f, 5f, 0.6f, attackSec = 0.005f)
            pool.play(84f, 0.12f, 5f, 0.5f, attackSec = 0.005f)
        }
    }
    override fun render(l: FloatArray, r: FloatArray, n: Int) {
        java.util.Arrays.fill(l, 0, n, 0f)
        java.util.Arrays.fill(r, 0, n, 0f)
        pool.render(l, r, n)
    }
    val busy get() = pool.notes.any { it.active }
}

/** Wind chimes stirred by a slowly changing breeze. */
class WindChimeVoice(sr: Int) : Voice(sr) {
    override val reverbSend = 0.55f
    private val rng = Rng(8080)
    private val pool = NotePool(sr, 12, 4, floatArrayOf(1f, 2.76f, 5.4f, 8.93f), floatArrayOf(1f, 0.32f, 0.14f, 0.05f))
    private val breeze = Drift(Rng(8081), sr, 7f)
    private val air = PinkNoise(Rng(8082))
    private val airLp = Svf(sr, 700f, 0.5f)
    private val tubes = intArrayOf(72, 74, 76, 79, 81, 84, 86, 88)
    private var counter = sr
    private var wind = 0.5f
    override fun render(l: FloatArray, r: FloatArray, n: Int) {
        java.util.Arrays.fill(l, 0, n, 0f)
        java.util.Arrays.fill(r, 0, n, 0f)
        for (i in 0 until n) {
            wind = 0.5f + 0.5f * breeze.next()
            if (counter-- <= 0) {
                counter = (sr * rng.range(0.15f, 1.1f) / (0.4f + wind)).toInt()
                if (rng.chance(0.35f + wind * 0.6f)) {
                    val k = Math.floorMod(rng.next(), tubes.size)
                    pool.play(tubes[k].toFloat(), rng.range(0.05f, 0.14f) * (0.5f + wind), rng.range(3.5f, 6f), rng.range(0.15f, 0.85f), detuneCents = rng.range(-8f, 8f), attackSec = 0.002f)
                }
            }
            airLp.process(air.next())
            val a = airLp.low * 0.08f * wind
            l[i] = a; r[i] = a
        }
        pool.render(l, r, n)
    }
}
