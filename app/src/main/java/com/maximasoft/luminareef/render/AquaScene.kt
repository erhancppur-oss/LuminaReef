package com.maximasoft.luminareef.render

import android.graphics.Color
import com.maximasoft.luminareef.domain.model.Anchor
import com.maximasoft.luminareef.domain.model.Aquarium
import com.maximasoft.luminareef.domain.model.Catalog
import com.maximasoft.luminareef.domain.model.DecorKind
import com.maximasoft.luminareef.domain.model.PlacedDecor
import com.maximasoft.luminareef.domain.model.Season
import com.maximasoft.luminareef.domain.model.Species
import com.maximasoft.luminareef.domain.model.SwimStyle
import com.maximasoft.luminareef.domain.model.TimeOfDay
import com.maximasoft.luminareef.domain.model.Weather
import com.maximasoft.luminareef.domain.model.Zone
import com.maximasoft.luminareef.render.art.DecorArt
import com.maximasoft.luminareef.render.art.FishArt
import java.util.Calendar
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/** Visual environment chosen by the user. */
data class Env(
    val timeOfDay: TimeOfDay = TimeOfDay.AUTO,
    val weather: Weather = Weather.RAYS,
    val season: Season = Season.NONE,
    val waterId: String = "lagoon",
    val substrateId: String = "sand",
    /** 1 = normal, lower = dimmer (sleep mode). */
    val dim: Float = 1f,
)

/** Global hook so the sound engine's thunder can flash the sky. */
object Lightning {
    @Volatile var strikeAt: Long = 0L
}

/** Shared geometry so the editor (UI thread) and renderer agree on where things are. */
object Geometry {
    const val SURF = 0.045f
    const val FLOOR = 0.845f

    /** Returns centerX, centerY, width, height in world units (tank height = 1, width = [w]). */
    fun decorRect(kind: DecorKind, d: PlacedDecor, w: Float): FloatArray {
        val h = kind.height * d.scale
        val wid = h * kind.aspect
        val cx = d.x * w
        val cy = if (kind.anchor == Anchor.SURFACE) SURF - DecorArt.SURFACE_LINE * h + h / 2f else d.y - h / 2f
        return floatArrayOf(cx, cy, wid, h)
    }
}

class FishSim(val uid: Long, val sp: Species, val variant: Int, seed: Int, w: Float) {
    private val r = Random(seed)
    val aspect = FishArt.aspect(sp.id)
    val tailBase = FishArt.tailBase(sp.id)
    val sizeScale = 0.85f + r.nextFloat() * 0.3f
    var x = 0.1f + r.nextFloat() * (w - 0.2f)
    var y = 0.2f + r.nextFloat() * 0.5f
    var z = 0.25f + r.nextFloat() * 0.75f
    var zTarget = z
    var vx = (r.nextFloat() - 0.5f) * sp.speed
    var vy = 0f
    var facing = if (vx >= 0) 1f else -1f
    var phase = r.nextFloat() * 6.28f
    var amp = 0.1f
    var tx = x
    var ty = y
    var retarget = 0f
    var pause = 0f
    var dart = 0f
    var angle = 0f
    var pulse = r.nextFloat() * 6.28f
    var excite = 0f
    var full = 0.5f
    /** 0 awake .. 1 asleep (night rest for fish that don't glow). */
    var rest = 0f
    /** Seconds left of a curious visit to the front glass. */
    var curious = 0f
    /** Seconds left of a startled flight. */
    var flee = 0f
    var fleeX = 0f
    var fleeY = 0f
    val rnd get() = r

    /** Larger side of the sprite in world units, including depth scaling. */
    fun size(): Float = sp.size * (1.75f - 2.2f * sp.size) * sizeScale * (0.68f + 0.32f * z)
    fun dims(): Pair<Float, Float> {
        val s = size()
        return if (aspect >= 1f) s to s / aspect else s * aspect to s
    }
}

class DecorSim(val placed: PlacedDecor, val kind: DecorKind) {
    var timer = Random.nextFloat() * 6f
    var phase = Random.nextFloat() * 6.28f
    var highlight = false
}

class AquaScene {
    private val cmds = ConcurrentLinkedQueue<(AquaScene) -> Unit>()
    fun post(cmd: (AquaScene) -> Unit) { cmds.add(cmd) }

    @Volatile var env: Env = Env()
    @Volatile var feedingEnabled = true
    /** Uid of the decor highlighted in the editor (-1 = none). */
    @Volatile var selectedDecor: Long = -1
    var onFishAte: (() -> Unit)? = null
    var tiltX = 0f

    var w = 0.5f
        private set
    var time = 0f
        private set

    val fish = ArrayList<FishSim>()
    val decor = ArrayList<DecorSim>()

    // lighting (smoothed)
    var light = 1f; var sunset = 0f; var night = 0f; var rays = 1f; var rain = 0f; var flash = 0f
    var ambR = 1f; var ambG = 1f; var ambB = 1f
    val waterTop = floatArrayOf(0.3f, 0.8f, 0.85f)
    val waterDeep = floatArrayOf(0.04f, 0.3f, 0.42f)
    val subBase = floatArrayOf(0.9f, 0.8f, 0.64f)
    val subAccent = floatArrayOf(0.77f, 0.65f, 0.48f)
    var subPattern = 0f
    var dim = 1f

    // particles -----------------------------------------------------------
    val maxBubbles = 240
    val bx = FloatArray(maxBubbles); val by = FloatArray(maxBubbles); val br = FloatArray(maxBubbles)
    val bvy = FloatArray(maxBubbles); val bph = FloatArray(maxBubbles); val bz = FloatArray(maxBubbles)
    val bAlive = BooleanArray(maxBubbles)

    val maxFood = 60
    val fx = FloatArray(maxFood); val fy = FloatArray(maxFood); val fvy = FloatArray(maxFood); val fLife = FloatArray(maxFood)
    val fAlive = BooleanArray(maxFood)

    val maxMotes = 70
    val mx = FloatArray(maxMotes); val my = FloatArray(maxMotes); val mvx = FloatArray(maxMotes); val mvy = FloatArray(maxMotes)
    val ms = FloatArray(maxMotes); val mph = FloatArray(maxMotes)

    val maxTrail = 140
    val tx = FloatArray(maxTrail); val ty = FloatArray(maxTrail); val tvx = FloatArray(maxTrail); val tvy = FloatArray(maxTrail)
    val tLife = FloatArray(maxTrail); private var trailNext = 0

    /** Things outside / floating: 1 snow, 2 petals, 3 leaves. */
    var outsideKind = 0
        private set
    val maxOut = 70
    val ox = FloatArray(maxOut); val oy = FloatArray(maxOut); val ovx = FloatArray(maxOut); val ovy = FloatArray(maxOut)
    val os = FloatArray(maxOut); val oph = FloatArray(maxOut)

    // sand puffs kicked up by food landing and bottom feeders
    val maxPuff = 90
    val px = FloatArray(maxPuff); val py = FloatArray(maxPuff); val pvx = FloatArray(maxPuff); val pvy = FloatArray(maxPuff)
    val pLife = FloatArray(maxPuff); val pSize = FloatArray(maxPuff); private var puffNext = 0
    private val fLanded = BooleanArray(60)

    /** 0 new moon .. 1 full moon; brightens night rays. */
    var moon = moonIllumination()
        private set

    /** x, age, strength for up to 6 surface ripples. */
    val ripples = FloatArray(24)
    private var rippleNext = 0

    private var attractX = 0f
    private var attractY = 0f
    private var attractT = 0f
    private var stormTimer = 8f
    private var lastStrike = 0L
    private var envKey = ""

    init {
        for (i in 0 until maxMotes) resetMote(i, true)
        for (i in 0 until maxOut) resetOut(i, true)
        for (i in 0 until 6) ripples[i * 4 + 1] = 99f
    }

    // ------------------------------------------------------------ public API (call via post from other threads)

    fun resize(width: Int, height: Int) {
        val nw = width.toFloat() / max(1, height)
        if (abs(nw - w) > 0.001f) {
            val k = nw / w
            fish.forEach { it.x *= k; it.tx *= k }
            for (i in 0 until maxMotes) mx[i] *= k
            w = nw
        }
    }

    fun setAquarium(a: Aquarium) {
        // keep existing fish where possible so editing doesn't reset their swim
        val keep = fish.associateBy { it.uid }
        fish.clear()
        a.fish.forEach { tf ->
            val sp = Catalog.speciesById(tf.speciesId) ?: return@forEach
            fish.add(keep[tf.uid] ?: FishSim(tf.uid, sp, ((tf.seed % FishArt.VARIANTS) + FishArt.VARIANTS) % FishArt.VARIANTS, tf.seed, w))
        }
        val oldDecor = decor.associateBy { it.placed.uid }
        decor.clear()
        a.decor.forEach { d ->
            val k = Catalog.decorById(d.kindId) ?: return@forEach
            val sim = DecorSim(d, k)
            oldDecor[d.uid]?.let { sim.timer = it.timer; sim.phase = it.phase }
            decor.add(sim)
        }
        decor.sortBy { it.placed.z }
        env = env.copy(waterId = a.waterId, substrateId = a.substrateId)
    }

    fun dropFood(xWorld: Float) {
        if (!feedingEnabled) return
        var spawned = 0
        for (i in 0 until maxFood) {
            if (!fAlive[i] && spawned < 5) {
                fAlive[i] = true
                fx[i] = (xWorld + (Random.nextFloat() - 0.5f) * 0.08f).coerceIn(0.02f, w - 0.02f)
                fy[i] = Geometry.SURF + 0.005f
                fvy[i] = 0.03f + Random.nextFloat() * 0.02f
                fLife[i] = 0f
                fLanded[i] = false
                spawned++
            }
        }
        ripple(xWorld, 1f)
    }

    fun touch(xWorld: Float, yWorld: Float) {
        attractX = xWorld
        attractY = yWorld
        attractT = 1.2f
        for (k in 0 until 3) {
            val i = trailNext
            trailNext = (trailNext + 1) % maxTrail
            tx[i] = xWorld + (Random.nextFloat() - 0.5f) * 0.02f
            ty[i] = yWorld + (Random.nextFloat() - 0.5f) * 0.02f
            tvx[i] = (Random.nextFloat() - 0.5f) * 0.05f
            tvy[i] = -0.02f - Random.nextFloat() * 0.04f
            tLife[i] = 1f
        }
    }

    /** A knock on the glass: nearby fish dart away, then come back to look. */
    fun startle(xWorld: Float, yWorld: Float) {
        for (f in fish) {
            val dx = f.x - xWorld
            val dy = f.y - yWorld
            val d = sqrt(dx * dx + dy * dy)
            if (d > 0.35f) continue
            val k = 1f - d / 0.35f
            f.flee = 0.6f + 0.8f * k
            val n = max(d, 0.001f)
            f.fleeX = dx / n
            f.fleeY = dy / n
            f.zTarget = 0.15f + f.rnd.nextFloat() * 0.3f
            f.rest = 0f
            f.excite = 1f
            f.pause = 0f
            f.curious = 0f
        }
        puff(xWorld, 0.9f, 4)
    }

    /** Finds the fish under a point (front-most first); returns its uid or -1. */
    fun pickFish(xWorld: Float, yWorld: Float): Long {
        var best: FishSim? = null
        for (f in fish) {
            val (fw, fh) = f.dims()
            val hw = fw * 0.6f + 0.02f
            val hh = fh * 0.6f + 0.025f
            if (abs(f.x - xWorld) < hw && abs(f.y - yWorld) < hh && (best == null || f.z > best.z)) best = f
        }
        best?.let { it.curious = 4f; it.zTarget = 1f; it.pause = 3f; it.tx = it.x; it.ty = it.y }
        return best?.uid ?: -1L
    }

    fun fishByUid(uid: Long): FishSim? = fish.firstOrNull { it.uid == uid }

    fun puff(x: Float, y: Float, n: Int) {
        repeat(n) {
            val i = puffNext
            puffNext = (puffNext + 1) % maxPuff
            px[i] = x + (Random.nextFloat() - 0.5f) * 0.02f
            py[i] = y - Random.nextFloat() * 0.01f
            pvx[i] = (Random.nextFloat() - 0.5f) * 0.05f
            pvy[i] = -0.01f - Random.nextFloat() * 0.025f
            pLife[i] = 1f
            pSize[i] = 0.6f + Random.nextFloat() * 0.8f
        }
    }

    fun ripple(xWorld: Float, strength: Float) {
        val i = rippleNext
        rippleNext = (rippleNext + 1) % 6
        ripples[i * 4] = xWorld
        ripples[i * 4 + 1] = 0f
        ripples[i * 4 + 2] = strength
    }

    // ------------------------------------------------------------ update

    fun update(dtIn: Float) {
        while (true) {
            val c = cmds.poll() ?: break
            c(this)
        }
        val dt = min(dtIn, 0.05f)
        time += dt
        if (time > 3600f) time -= 3600f
        updateEnv(dt)
        updateFish(dt)
        updateDecor(dt)
        updateParticles(dt)
    }

    private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t

    private fun colorInto(argb: Long, out: FloatArray, t: Float) {
        val c = argb.toInt()
        out[0] = lerp(out[0], Color.red(c) / 255f, t)
        out[1] = lerp(out[1], Color.green(c) / 255f, t)
        out[2] = lerp(out[2], Color.blue(c) / 255f, t)
    }

    private var moonTimer = 0f

    private fun updateEnv(dt: Float) {
        val e = env
        moonTimer += dt
        if (moonTimer > 600f) { moonTimer = 0f; moon = moonIllumination() }
        // time of day targets
        var tLight = 1f; var tSun = 0f; var tNight = 0f
        val tod = if (e.timeOfDay == TimeOfDay.AUTO) {
            val cal = Calendar.getInstance()
            val h = cal.get(Calendar.HOUR_OF_DAY) + cal.get(Calendar.MINUTE) / 60f
            when {
                h >= 6.5f && h < 17.5f -> TimeOfDay.DAY
                h >= 17.5f && h < 20.5f -> TimeOfDay.SUNSET
                h >= 5f && h < 6.5f -> TimeOfDay.SUNSET
                else -> TimeOfDay.NIGHT
            }
        } else e.timeOfDay
        when (tod) {
            TimeOfDay.SUNSET -> { tLight = 0.75f; tSun = 1f }
            TimeOfDay.NIGHT -> { tLight = 0.1f + 0.06f * moon; tNight = 1f }
            else -> Unit
        }
        val raining = e.weather == Weather.RAIN || e.weather == Weather.STORM
        val tRain = if (raining) 1f else 0f
        val tRays = when (e.weather) {
            Weather.RAYS -> 1f
            Weather.CLEAR, Weather.SNOW -> 0.55f
            else -> 0.15f
        } * (1f - tNight * (0.78f - 0.5f * moon))
        if (raining) tLight *= 0.8f
        val k = min(1f, dt * 0.8f)
        light = lerp(light, tLight, k); sunset = lerp(sunset, tSun, k); night = lerp(night, tNight, k)
        rain = lerp(rain, tRain, k); rays = lerp(rays, tRays, k)
        dim = lerp(dim, e.dim, min(1f, dt * 1.5f))
        // ambient colour
        val dayAmb = floatArrayOf(1f, 1f, 1f)
        val sunAmb = floatArrayOf(1.08f, 0.88f, 0.78f)
        val nightAmb = floatArrayOf(0.28f, 0.36f, 0.62f)
        ambR = (dayAmb[0] * (1 - sunset - night).coerceAtLeast(0f) + sunAmb[0] * sunset + nightAmb[0] * night)
        ambG = (dayAmb[1] * (1 - sunset - night).coerceAtLeast(0f) + sunAmb[1] * sunset + nightAmb[1] * night)
        ambB = (dayAmb[2] * (1 - sunset - night).coerceAtLeast(0f) + sunAmb[2] * sunset + nightAmb[2] * night)
        if (raining) { ambR *= 0.9f; ambG *= 0.92f; ambB *= 0.97f }

        val water = Catalog.waterById(e.waterId)
        val sub = Catalog.substrateById(e.substrateId)
        val ck = min(1f, dt * 2f)
        val key = e.waterId + e.substrateId
        val snap = key != envKey && envKey.isEmpty()
        val t = if (snap) 1f else ck
        envKey = key
        colorInto(water.top, waterTop, t); colorInto(water.deep, waterDeep, t)
        colorInto(sub.base, subBase, t); colorInto(sub.accent, subAccent, t)
        subPattern = sub.pattern.toFloat()

        // lightning
        if (e.weather == Weather.STORM) {
            stormTimer -= dt
            if (stormTimer <= 0f) { flash = 1f; stormTimer = 9f + Random.nextFloat() * 18f }
        }
        val strike = Lightning.strikeAt
        if (strike != lastStrike) { lastStrike = strike; flash = 1f }
        flash = max(0f, flash - dt * 2.2f)

        outsideKind = when {
            e.weather == Weather.SNOW || e.season == Season.WINTER -> 1
            e.season == Season.SPRING -> 2
            e.season == Season.AUTUMN -> 3
            else -> 0
        }

        // raindrops on the surface
        if (rain > 0.3f && Random.nextFloat() < dt * 6f * rain) ripple(Random.nextFloat() * w, 0.5f + Random.nextFloat() * 0.5f)
        for (i in 0 until 6) ripples[i * 4 + 1] += dt
    }

    private fun zoneRange(z: Zone): Pair<Float, Float> = when (z) {
        Zone.TOP -> 0.1f to 0.42f
        Zone.MID -> 0.18f to 0.72f
        Zone.BOTTOM -> 0.68f to 0.8f
        Zone.ANY -> 0.1f to 0.78f
    }

    private fun nearestFood(x: Float, y: Float, bottomOnly: Boolean): Int {
        var best = -1
        var bd = 1e9f
        for (i in 0 until maxFood) {
            if (!fAlive[i]) continue
            if (bottomOnly && fy[i] < 0.7f) continue
            val dx = fx[i] - x
            val dy = fy[i] - y
            val d = dx * dx + dy * dy
            if (d < bd) { bd = d; best = i }
        }
        return best
    }

    private fun updateFish(dt: Float) {
        val nightSlow = 1f - 0.4f * night
        attractT -= dt
        for (f in fish) {
            val sp = f.sp
            val glowy = sp.glowAmount >= 1f
            val speedK = if (glowy) 1f else nightSlow
            // night rest: fish that don't glow settle low and barely move
            val wantRest = if (!glowy && sp.style != SwimStyle.DRIFT && night > 0.6f && f.flee <= 0f) 1f else 0f
            f.rest += (wantRest - f.rest) * min(1f, dt * 0.12f)
            var speed = sp.speed * speedK * (1f + f.excite) * (1f - 0.8f * f.rest)
            f.excite = max(0f, f.excite - dt * 0.5f)
            f.full = max(0f, f.full - dt * 0.002f)
            val (fw, fh) = f.dims()
            val (zLo, zHi) = zoneRange(sp.zone)
            val minX = fw * 0.5f
            val maxX = w - fw * 0.5f

            // depth wander, and now and then a curious visit to the front glass
            f.curious = max(0f, f.curious - dt)
            if (f.curious <= 0f && Random.nextFloat() < dt * 0.05f) f.zTarget = 0.25f + Random.nextFloat() * 0.75f
            if (f.curious <= 0f && f.rest < 0.3f && !sp.school && sp.style != SwimStyle.DRIFT && Random.nextFloat() < dt * 0.006f) {
                f.curious = 5f + f.rnd.nextFloat() * 4f
                f.zTarget = 1f
                f.tx = w * (0.3f + f.rnd.nextFloat() * 0.4f)
                f.ty = zLo + (zHi - zLo) * 0.5f
                f.retarget = f.curious
            }
            f.z += (f.zTarget - f.z) * min(1f, dt * 0.15f)

            // choose target
            f.retarget -= dt
            val food = if (f.full < 1f) nearestFood(f.x, f.y, sp.style == SwimStyle.BOTTOM) else -1
            if (food >= 0) {
                f.tx = fx[food]; f.ty = fy[food]
                speed *= 1.8f
                f.pause = 0f
                val dx = fx[food] - (f.x + f.facing * fw * 0.4f)
                val dy = fy[food] - f.y
                if (dx * dx + dy * dy < (fw * 0.35f) * (fw * 0.35f) + 0.0004f) {
                    fAlive[food] = false
                    if (fy[food] < Geometry.SURF + 0.06f) ripple(fx[food], 0.6f)
                    if (fy[food] > 0.86f) puff(fx[food], fy[food], 3)
                    f.full += 0.34f
                    f.excite = 0.6f
                    onFishAte?.invoke()
                }
            } else if (f.flee > 0f) {
                f.tx = (f.x + f.fleeX * 0.5f).coerceIn(minX, maxX)
                f.ty = (f.y + f.fleeY * 0.3f).coerceIn(zLo, zHi)
                speed *= 3.2f
                f.flee -= dt
                if (f.flee <= 0f) { f.curious = 3f; f.retarget = 0f }
            } else if (attractT > 0f && sp.style != SwimStyle.DRIFT) {
                f.tx = attractX + (f.rnd.nextFloat() - 0.5f) * 0.15f
                f.ty = attractY + (f.rnd.nextFloat() - 0.5f) * 0.1f
            } else if (f.retarget <= 0f) {
                f.tx = minX + f.rnd.nextFloat() * (maxX - minX)
                f.ty = zLo + f.rnd.nextFloat() * (zHi - zLo)
                if (f.rest > 0.5f) {
                    // a sleepy spot low in the tank, close to where it already is
                    f.tx = (f.x + (f.rnd.nextFloat() - 0.5f) * 0.12f).coerceIn(minX, maxX)
                    f.ty = max(f.ty, 0.62f + f.rnd.nextFloat() * 0.14f)
                }
                f.retarget = when (sp.style) {
                    SwimStyle.GLIDE -> 6f + f.rnd.nextFloat() * 6f
                    SwimStyle.HOVER, SwimStyle.VERTICAL -> 3f + f.rnd.nextFloat() * 5f
                    SwimStyle.BOTTOM -> 4f + f.rnd.nextFloat() * 6f
                    else -> 3f + f.rnd.nextFloat() * 4f
                }
                if (sp.style == SwimStyle.HOVER || sp.style == SwimStyle.BOTTOM || sp.style == SwimStyle.VERTICAL) {
                    if (f.rnd.nextFloat() < 0.45f) f.pause = 1.5f + f.rnd.nextFloat() * 3f
                    // clownfish love anemones
                    if (sp.id == "clown") decor.firstOrNull { it.kind.id == "anemone" }?.let { a ->
                        val r = Geometry.decorRect(a.kind, a.placed, w)
                        f.tx = r[0] + (f.rnd.nextFloat() - 0.5f) * r[2] * 0.8f
                        f.ty = r[1] - r[3] * 0.1f + (f.rnd.nextFloat() - 0.5f) * r[3] * 0.4f
                    }
                }
                if (sp.style == SwimStyle.DART && f.rnd.nextFloat() < 0.4f && f.rest < 0.3f) f.dart = 0.5f
                if (f.rest > 0.5f) f.retarget *= 2.5f
                // bottom feeders sift the sand
                if (sp.style == SwimStyle.BOTTOM && f.pause > 0f) puff(f.x + f.facing * fw * 0.4f, 0.865f + f.z * 0.09f, 2)
            }
            if (sp.style == SwimStyle.BOTTOM) f.ty = 0.865f + f.z * 0.09f - fh * 0.45f

            var dvx: Float
            var dvy: Float
            val dx = f.tx - f.x
            val dy = f.ty - f.y
            val dist = sqrt(dx * dx + dy * dy).coerceAtLeast(0.0001f)
            if (f.pause > 0f && food < 0) {
                f.pause -= dt
                dvx = 0f; dvy = 0f
            } else {
                var s = speed
                if (f.dart > 0f) { s *= 3f; f.dart -= dt }
                val arrive = min(1f, dist / 0.08f)
                dvx = dx / dist * s * arrive
                dvy = dy / dist * s * arrive * 0.7f
            }

            // schooling
            if (sp.school) {
                var cx = 0f; var cy = 0f; var ax = 0f; var ay = 0f; var sx = 0f; var sy = 0f; var n = 0
                for (o in fish) {
                    if (o === f || o.sp !== sp) continue
                    val ddx = o.x - f.x
                    val ddy = o.y - f.y
                    val d2 = ddx * ddx + ddy * ddy
                    if (d2 < 0.06f) {
                        cx += o.x; cy += o.y; ax += o.vx; ay += o.vy; n++
                        if (d2 < 0.0012f) { sx -= ddx; sy -= ddy }
                    }
                }
                if (n > 0) {
                    cx /= n; cy /= n; ax /= n; ay /= n
                    dvx = dvx * 0.5f + (cx - f.x) * 0.6f + ax * 0.5f + sx * 3f
                    dvy = dvy * 0.5f + (cy - f.y) * 0.6f + ay * 0.5f + sy * 3f
                }
            }

            // personal space between different fish
            run {
                var sx = 0f; var sy = 0f
                for (o in fish) {
                    if (o === f || (sp.school && o.sp === sp)) continue
                    val ddx = o.x - f.x
                    val ddy = o.y - f.y
                    if (abs(o.z - f.z) > 0.35f) continue
                    val rr = (fw + o.dims().first) * 0.42f
                    val d2 = ddx * ddx + ddy * ddy
                    if (d2 < rr * rr && d2 > 1e-6f) { val d = sqrt(d2); sx -= ddx / d * (rr - d); sy -= ddy / d * (rr - d) }
                }
                dvx += sx * 2.2f
                dvy += sy * 2.2f
            }

            when (sp.style) {
                SwimStyle.DRIFT -> {
                    f.pulse += dt * 2.2f
                    val p = sin(f.pulse)
                    dvx = dx * 0.05f
                    dvy = if (p > 0.6f) -0.05f else 0.012f
                    if (f.y < zLo + 0.05f) dvy = 0.02f
                }
                SwimStyle.VERTICAL -> {
                    dvy += sin(f.time() * 1.3f + f.phase) * 0.01f
                }
                else -> Unit
            }

            val turn = when (sp.style) {
                SwimStyle.DART -> 4f
                SwimStyle.GLIDE, SwimStyle.DRIFT -> 0.8f
                else -> 2f
            }
            val k = min(1f, dt * turn)
            f.vx += (dvx - f.vx) * k
            f.vy += (dvy - f.vy) * k
            f.x = (f.x + f.vx * dt).coerceIn(minX, maxX)
            f.y = (f.y + f.vy * dt).coerceIn(Geometry.SURF + fh * 0.5f + 0.01f, 0.97f - fh * 0.4f)

            // facing & tilt
            if (sp.style != SwimStyle.DRIFT) {
                val want = when {
                    f.vx > 0.004f -> 1f
                    f.vx < -0.004f -> -1f
                    else -> if (f.facing >= 0f) 1f else -1f
                }
                f.facing += (want - f.facing) * min(1f, dt * 3.5f)
                val sp2 = abs(f.vx) + 0.0001f
                val tilt = if (sp.style == SwimStyle.VERTICAL) 0f else atan2(f.vy, sp2).coerceIn(-0.45f, 0.45f) * 0.6f
                f.angle += (tilt * (if (f.facing >= 0) 1f else -1f) - f.angle) * min(1f, dt * 3f)
            } else {
                f.facing = 1f
                f.angle = 0f
            }
            val spd = sqrt(f.vx * f.vx + f.vy * f.vy)
            val norm = (spd / max(0.001f, sp.speed)).coerceIn(0f, 3f)
            f.phase += dt * (3f + norm * 7f) * (1f - 0.55f * f.rest)
            f.amp += ((0.08f + norm * 0.08f) * (1f - 0.5f * f.rest) - f.amp) * min(1f, dt * 2f)
        }
    }

    private fun FishSim.time() = this@AquaScene.time

    private fun updateDecor(dt: Float) {
        for (d in decor) {
            if (!d.kind.bubbles) continue
            d.timer -= dt
            val r = Geometry.decorRect(d.kind, d.placed, w)
            when (d.kind.id) {
                "air_stone" -> if (d.timer <= 0f) {
                    d.timer = 0.06f + Random.nextFloat() * 0.08f
                    spawnBubble(r[0] + (Random.nextFloat() - 0.5f) * r[2] * 0.5f, r[1] - r[3] * 0.3f, 0.003f + Random.nextFloat() * 0.006f, d.placed.z)
                }
                "chest" -> if (d.timer <= 0f) {
                    d.timer = 8f + Random.nextFloat() * 8f
                    repeat(18) { spawnBubble(r[0] + (Random.nextFloat() - 0.5f) * r[2] * 0.6f, r[1] - r[3] * 0.2f - Random.nextFloat() * 0.03f, 0.004f + Random.nextFloat() * 0.01f, d.placed.z) }
                }
                else -> if (d.timer <= 0f) {
                    d.timer = 3f + Random.nextFloat() * 4f
                    repeat(3 + Random.nextInt(3)) { spawnBubble(r[0] + (Random.nextFloat() - 0.5f) * r[2] * 0.3f, r[1] - r[3] * 0.4f, 0.003f + Random.nextFloat() * 0.006f, d.placed.z) }
                }
            }
        }
        // ambient tiny bubbles from the floor
        if (Random.nextFloat() < dt * 1.2f) spawnBubble(Random.nextFloat() * w, 0.9f, 0.002f + Random.nextFloat() * 0.003f, Random.nextFloat())
    }

    fun spawnBubble(x: Float, y: Float, r: Float, z: Float) {
        for (i in 0 until maxBubbles) {
            if (!bAlive[i]) {
                bAlive[i] = true
                bx[i] = x; by[i] = y; br[i] = r; bz[i] = z
                bvy[i] = 0.08f + r * 18f
                bph[i] = Random.nextFloat() * 6.28f
                return
            }
        }
    }

    private fun resetMote(i: Int, anywhere: Boolean) {
        mx[i] = Random.nextFloat() * w
        my[i] = if (anywhere) Geometry.SURF + Random.nextFloat() * 0.9f else 0.95f
        mvx[i] = (Random.nextFloat() - 0.5f) * 0.01f
        mvy[i] = -0.002f - Random.nextFloat() * 0.006f
        ms[i] = 1f + Random.nextFloat() * 2.5f
        mph[i] = Random.nextFloat() * 6.28f
    }

    private fun resetOut(i: Int, anywhere: Boolean) {
        ox[i] = Random.nextFloat() * max(w, 0.5f)
        oy[i] = if (anywhere) Random.nextFloat() else -0.05f
        ovx[i] = (Random.nextFloat() - 0.5f) * 0.03f
        ovy[i] = 0.03f + Random.nextFloat() * 0.05f
        os[i] = 0.5f + Random.nextFloat()
        oph[i] = Random.nextFloat() * 6.28f
    }

    private fun updateParticles(dt: Float) {
        for (i in 0 until maxBubbles) {
            if (!bAlive[i]) continue
            by[i] -= bvy[i] * dt
            bph[i] += dt * 6f
            bx[i] += sin(bph[i]) * 0.02f * dt
            if (by[i] < Geometry.SURF + 0.005f) {
                bAlive[i] = false
                if (br[i] > 0.006f) ripple(bx[i], 0.25f)
            }
        }
        for (i in 0 until maxFood) {
            if (!fAlive[i]) continue
            fLife[i] += dt
            val floorY = 0.9f
            if (fy[i] < floorY) {
                fy[i] += fvy[i] * dt
                fx[i] += sin(fLife[i] * 2.3f + i) * 0.008f * dt
            } else if (!fLanded[i]) {
                fLanded[i] = true
                puff(fx[i], floorY, 2)
            }
            if (fLife[i] > 40f) fAlive[i] = false
        }
        for (i in 0 until maxMotes) {
            mph[i] += dt
            mx[i] += (mvx[i] + sin(mph[i] * 0.7f) * 0.003f) * dt
            my[i] += (mvy[i] * (0.4f + night * 0.6f) + sin(mph[i] * 0.5f) * 0.002f) * dt
            if (my[i] < Geometry.SURF || mx[i] < 0f || mx[i] > w) resetMote(i, false)
        }
        for (i in 0 until maxPuff) {
            if (pLife[i] <= 0f) continue
            pLife[i] -= dt * 0.45f
            px[i] += pvx[i] * dt
            py[i] += pvy[i] * dt
            pvx[i] *= exp(-dt * 1.5f)
            pvy[i] = pvy[i] * exp(-dt * 1.2f) + dt * 0.006f
            pSize[i] += dt * 0.5f
        }
        for (i in 0 until maxTrail) {
            if (tLife[i] <= 0f) continue
            tLife[i] -= dt * 0.55f
            tx[i] += tvx[i] * dt
            ty[i] += tvy[i] * dt
            tvx[i] *= exp(-dt)
        }
        if (outsideKind != 0) {
            for (i in 0 until maxOut) {
                oph[i] += dt
                if (outsideKind == 1) {
                    ox[i] += (ovx[i] + sin(oph[i]) * 0.02f) * dt
                    oy[i] += ovy[i] * dt
                    if (oy[i] > 1.05f) resetOut(i, false)
                } else {
                    // petals / leaves float on the water surface, drifting sideways
                    oy[i] = Geometry.SURF - 0.004f + sin(oph[i] * 1.3f) * 0.002f
                    ox[i] += (0.01f + ovx[i] * 0.3f) * dt
                    if (ox[i] > w + 0.05f) ox[i] = -0.05f
                }
            }
        }
    }
}

/** Fraction of the moon that is lit tonight (0 new .. 1 full). */
fun moonIllumination(nowMs: Long = System.currentTimeMillis()): Float {
    val knownNew = 947182440000L // 2000-01-06 18:14 UTC
    val synodic = 29.530588853 * 86400000.0
    val age = ((nowMs - knownNew) % synodic + synodic) % synodic / synodic
    return ((1.0 - kotlin.math.cos(age * 2.0 * Math.PI)) / 2.0).toFloat()
}
