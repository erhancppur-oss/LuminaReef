package com.maximasoft.luminareef.render.reef3d

import com.maximasoft.luminareef.domain.model.DecorKind
import java.util.Random
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/**
 * All decorations as geometry. Local space: height 1, base at y = 0, centred on x; width = aspect.
 * Surface plants: y = 0 is the water line, leaves lie on it and roots hang below.
 */
object DecorModels {
    private const val ROCK = 0f; private const val LEAF = 1f; private const val CORAL = 2f; private const val WOOD = 3f; private const val GOLD = 4f
    private const val STONE = 5f; private const val CRYSTAL = 6f; private const val SHELL = 7f; private const val TENT = 8f; private const val LAMP = 9f; private const val MOSS = 10f

    fun build(k: DecorKind): Mesh {
        val m = MeshBuilder(); val r = Random(k.id.hashCode().toLong()); val w = k.aspect
        when (k.id) {
            "rock_round" -> { m.a0 = ROCK
                m.rock(w * 0.16f, 0.4f, -0.12f, w * 0.31f, 0.56f, 0.42f, 3, 34, 0.26f, 0x7E7A72); m.rock(-w * 0.24f, 0.2f, 0.1f, w * 0.25f, 0.37f, 0.33f, 8, 28, 0.24f, 0x948A7A)
                m.rock(w * 0.02f, 0.06f, 0.34f, w * 0.15f, 0.19f, 0.2f, 12, 22, 0.22f, 0x6A6E74); m.rock(w * 0.40f, 0.04f, 0.26f, w * 0.09f, 0.13f, 0.12f, 14, 18, 0.2f, 0x8A8478) }
            "rock_stack" -> { m.a0 = ROCK
                var y = 0.1f; var rx = w * 0.46f
                val c = intArrayOf(0x6C6A66, 0x8C8272, 0x73767C, 0x9A8F7E, 0x7C766C)
                for (i in 0..4) { val h = 0.135f - i * 0.008f; m.rock((r.nextFloat() - 0.5f) * 0.07f, y, (r.nextFloat() - 0.5f) * 0.05f, rx, h, rx * 0.82f, 20 + i, 24, 0.13f, c[i]); y += h * 1.62f; rx *= 0.8f } }
            "rock_arch" -> arch(m, w)
            "driftwood" -> driftwood(m, w, r)
            "shells" -> shells(m, w)
            "coral_branch" -> branch(m, w, r)
            "coral_brain" -> brain(m, w)
            "sea_fan" -> fan(m, r)
            "anemone" -> anemone(m, w, r)
            "tube_coral" -> tubes(m, w, r)
            "air_stone" -> { m.a0 = STONE; m.color(0x9AA4A8); m.lathe(0f, 0f, floatArrayOf(0f, 0f, 0.62f, 0f, 0.66f, 0.12f, 0.66f, 0.62f, 0.58f, 0.8f, 0f, 0.84f), 28); m.a0 = SHELL; m.color(0x2C6A8C); m.tube(List(9) { i -> val t = i / 8f; V3(-0.5f - t * 0.55f, 0.3f - t * 0.25f + 0.1f * sin(t * 5f), -0.3f * t) }, 8) { 0.07f } }
            "chest" -> chest(m, w, r)
            "amphora" -> amphora(m, w)
            "castle" -> castle(m, w, r)
            "shipwreck" -> wreck(m, w, r)
            "bridge" -> bridge(m, w, r)
            "diver" -> diver(m)
            "temple" -> temple(m, w, r)
            "lighthouse" -> lighthouse(m, r)
            "crystal" -> crystal(m, w, r)
            "kelp" -> kelp(m, w, r)
            "eelgrass" -> grass(m, w, r, 0x3E7A2C, 0x86B850, 74, 0.030f)
            "glow_grass" -> grass(m, w, r, 0x0E6A58, 0x58E0B0, 58, 0.032f)
            "fern" -> fern(m, w, r)
            "ludwigia" -> ludwigia(m, w, r)
            "moss_ball" -> mossBall(m, r)
            "lily" -> lily(m, w, r, false)
            "lotus" -> lily(m, w, r, true)
            else -> { m.a0 = ROCK; m.rock(0f, 0.3f, 0f, w * 0.4f, 0.5f, 0.4f, 1) }
        }
        return m.build()
    }

    private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t

    private fun arch(m: MeshBuilder, w: Float) {
        m.a0 = ROCK
        // an eroded limestone arch: a noisy tube bent over an ellipse, on two boulder feet
        m.surface(54, 40, true, flip = true, attr = { _, _, q -> val n = Noise3.fbm(q.x * 6f, q.y * 6f, q.z * 6f); m.color(0x8E8272, 0.68f + n * 0.6f); m.a2 = (0.5f + q.y * 0.55f - (if (q.y < 0.62f && abs(q.x) < w * 0.24f) 0.22f else 0f)).coerceIn(0.3f, 1f) }) { u, v, o ->
            val t = PIF * (1.06f - u * 1.12f)
            val cx = cos(t) * w * 0.365f; val cy = sin(t) * 0.70f
            val nx = cos(t) * 0.70f; val ny = sin(t) * w * 0.365f
            val l = max(0.001f, kotlin.math.sqrt(nx * nx + ny * ny))
            val a = v * 2 * PIF
            var th = 0.185f + 0.075f * abs(cos(t)).pow(2f)
            val dx = nx / l * cos(a); val dy = ny / l * cos(a); val dz = sin(a)
            th *= 1f + (Noise3.fbm(cx * 3f + dx, cy * 3f + dy, dz * 1.6f + 4f) - 0.47f) * 1.35f + (Noise3.ridge(cx * 5f + dx, cy * 5f + dy, dz * 2.4f) - 0.4f) * 0.32f
            o.set(cx + dx * th, cy + dy * th, dz * th * 1.35f)
        }
        m.rock(-w * 0.41f, 0.05f, 0.14f, 0.2f, 0.16f, 0.2f, 31, 20, 0.3f, 0x7C7264); m.rock(w * 0.42f, 0.04f, 0.16f, 0.17f, 0.13f, 0.18f, 33, 20, 0.3f, 0x887C6C); m.rock(w * 0.27f, 0.02f, 0.32f, 0.09f, 0.07f, 0.09f, 35, 16, 0.25f, 0x72695E)
    }

    private fun limb(m: MeshBuilder, r: Random, p0: V3, dir: V3, len: Float, rad: Float, depth: Int, seed: Int) {
        val n = 9
        var d = dir.norm(); val path = ArrayList<V3>(); var p = p0; path.add(p)
        for (i in 0 until n) { d = V3(d.x + (r.nextFloat() - 0.5f) * 0.42f, d.y + (r.nextFloat() - 0.46f) * 0.42f, d.z + (r.nextFloat() - 0.5f) * 0.42f).norm(); p += d * (len / n); path.add(p) }
        m.tube(path, 12, { t -> m.color(0x6B4A30, 0.8f + 0.35f * t) }) { t -> rad * (1f - 0.72f * t) * (1f + 0.22f * sin(t * 13f + seed)) }
        if (depth > 0) for (i in 0..1) { val q = path[3 + i * 3]; limb(m, r, q, V3(d.x + (r.nextFloat() - 0.5f) * 2f, d.y + r.nextFloat() * 0.9f, d.z + (r.nextFloat() - 0.5f) * 1.6f), len * 0.5f, rad * 0.5f, depth - 1, seed + i + 3) }
    }

    private fun driftwood(m: MeshBuilder, w: Float, r: Random) {
        m.a0 = WOOD
        val trunk = List(18) { i -> val t = i / 17f; V3(lerp(-w * 0.47f, w * 0.42f, t), 0.12f + 0.30f * t * t + 0.07f * sin(t * 7f), 0.10f * sin(t * 5f)) }
        m.tube(trunk, 20, { t -> m.color(0x6B4A30, 0.75f + 0.3f * sin(t * 9f).pow(2)); m.a2 = 0.75f + 0.25f * t }) { t -> (0.155f - 0.085f * t) * (1f + 0.16f * sin(t * 21f) + 0.1f * sin(t * 47f)) }
        m.a2 = 1f
        limb(m, r, trunk[5], V3(-0.4f, 1f, -0.15f), 0.72f, 0.075f, 1, 1)
        limb(m, r, trunk[9], V3(0.15f, 1f, 0.2f), 0.85f, 0.085f, 1, 4)
        limb(m, r, trunk[14], V3(0.45f, 0.9f, -0.2f), 0.66f, 0.06f, 1, 9)
        limb(m, r, trunk[3], V3(-0.4f, 0.25f, 0.8f), 0.45f, 0.055f, 0, 6)
    }

    private fun shells(m: MeshBuilder, w: Float) {
        m.a0 = SHELL
        // scallop: ribbed fan, slightly open, lying on the sand
        val cx = -w * 0.24f
        m.surface(16, 72, false, attr = { u, v, _ -> val rib = 0.5f + 0.5f * cos(v * 11 * 2 * PIF); m.color(0xF2C4B0); m.mix(0xC8604C, (1f - rib) * 0.45f + 0.3f * (0.5f + 0.5f * sin(u * 24f))); m.a2 = 0.6f + 0.4f * rib }) { u, v, o ->
            val a = PIF * (0.10f + 0.80f * v); val rr = 0.56f * u * (1f + 0.05f * cos(v * 11 * 2 * PIF)) * (0.86f + 0.14f * sin(a))
            val dome = 0.25f * sin(u.pow(0.75f) * PIF * 0.93f) + 0.022f * cos(v * 11 * 2 * PIF) * u
            o.set(cx + cos(a) * rr, 0.10f + sin(a) * rr * 0.72f - dome * 0.10f, -0.18f + dome - sin(a) * rr * 0.32f)
        }
        // cone snail
        val path = List(40) { i -> val t = i / 39f; val a = t * 5.2f * 2 * PIF; V3(0.14f + t * 0.30f, 0.17f + cos(a) * 0.12f * (1 - t), 0.35f + sin(a) * 0.12f * (1 - t)) }
        m.tube(path, 10, { t -> m.color(0xD8B48C); m.mix(0x7A4A2C, 0.5f + 0.5f * sin(t * 90f) * 0.6f) }) { t -> 0.115f * (1f - 0.86f * t) }
        // sea star with bumpy arms
        m.a0 = CORAL
        m.surface(18, 90, true, attr = { u, v, _ -> m.color(0xD8602C); m.mix(0xF0B070, if (sin(u * 40f) * cos(v * 5 * 2 * PIF * 3f) > 0.55f) 0.7f else 0f); m.a2 = 1f }) { u, v, o ->
            val a = v * 2 * PIF; val c = 0.5f + 0.5f * cos(a * 5f); val rr = (0.11f + 0.36f * c.pow(2.3f)) * u
            val h = 0.13f * (1f - u).pow(0.7f) * (0.45f + 0.55f * c) + 0.012f * abs(sin(u * 40f))
            o.set(w * 0.30f + cos(a + 0.3f) * rr, 0.05f + h + sin(a + 0.3f) * rr * 0.28f + 0.08f, 0.1f + sin(a + 0.3f) * rr * 0.9f)
        }
    }

    private fun branch(m: MeshBuilder, w: Float, r: Random) {
        m.a0 = CORAL
        m.color(0x9A6A60); m.a0 = ROCK; m.rock(0f, 0.03f, 0f, 0.26f, 0.10f, 0.22f, 51, 16, 0.25f, 0x8A7468); m.a0 = CORAL
        fun go(p: V3, d: V3, len: Float, rad: Float, depth: Int) {
            val n = 5; var q = p; var dd = d.norm(); val path = arrayListOf(p)
            repeat(n) { dd = V3(dd.x + (r.nextFloat() - 0.5f) * 0.3f, dd.y + 0.09f, dd.z + (r.nextFloat() - 0.5f) * 0.3f).norm(); q += dd * (len / n); path.add(q) }
            val y0 = p.y
            m.tube(path, 11, { t -> val h = (lerp(y0, q.y, t)).coerceIn(0f, 1f); m.color(0xC84068); m.mix(0xF4889C, h); if (depth == 0) m.mix(0xFFE6E0, t.pow(3f) * 0.85f); m.a1 = h * h * 0.35f; m.a2 = 0.55f + 0.45f * h }) { t -> rad * (1f - 0.22f * t) * (1f + 0.07f * sin(t * 17f)) }
            if (depth > 0) { val k = if (depth >= 3) 3 else 2; val a0 = r.nextFloat() * 6.28f
                for (i in 0 until k) { val a = a0 + i * 2 * PIF / k; go(q, V3(dd.x + cos(a) * 0.72f, dd.y + 0.12f, dd.z + sin(a) * 0.6f), len * (0.74f + r.nextFloat() * 0.14f), rad * 0.79f, depth - 1) } }
        }
        for (i in 0..3) { val a = i * 1.7f; go(V3(cos(a) * 0.05f, 0.05f, sin(a) * 0.05f), V3(cos(a) * 0.62f, 1f, sin(a) * 0.5f), 0.27f, 0.048f, 3) }
        m.a1 = 0f; m.a2 = 1f
    }

    private fun brain(m: MeshBuilder, w: Float) {
        m.a0 = CORAL
        m.surface(120, 200, true, flip = true, attr = { u, v, q -> 
            val th = u * PIF * 0.56f; val ph = v * 2 * PIF; val g = groove(sin(th) * cos(ph), cos(th), sin(th) * sin(ph))
            m.color(0x6A7A34); m.mix(0xC8C878, g.pow(1.4f)); m.a2 = (0.35f + 0.65f * g) * (0.55f + 0.45f * (q.y).coerceIn(0f, 1f)) }) { u, v, o ->
            val th = u * PIF * 0.56f; val ph = v * 2 * PIF; val x = sin(th) * cos(ph); val y = cos(th); val z = sin(th) * sin(ph)
            val k = 1f + 0.085f * (groove(x, y, z) - 0.5f) + (Noise3.fbm(x * 1.5f, y * 1.5f, z * 1.5f) - 0.47f) * 0.3f
            o.set(x * w * 0.47f * k, 0.10f + y * 0.88f * k, z * w * 0.42f * k)
        }
    }

    /** Winding valleys: iso-lines of warped noise. */
    private fun groove(x: Float, y: Float, z: Float): Float {
        val a = Noise3.fbm(x * 2.6f + 3f, y * 2.6f, z * 2.6f, 3); val b = Noise3.fbm(x * 2.6f, y * 2.6f + 7f, z * 2.6f, 3)
        return 0.5f + 0.5f * sin((a * 17f + b * 9f + x * 5f + z * 3f) * 2.1f)
    }

    private fun fan(m: MeshBuilder, r: Random) {
        m.a0 = CORAL
        // space-colonising style branching inside a flat fan, then thin cross-links
        class Node(val p: V3, val rad: Float)
        val tips = ArrayList<Node>()
        fun go(p: V3, ang: Float, len: Float, rad: Float, depth: Int) {
            val n = 5; var a = ang; var q = p; val path = arrayListOf(p)
            repeat(n) { a += (r.nextFloat() - 0.5f) * 0.22f; q += V3(sin(a) * len / n, cos(a) * len / n, 0.02f * sin(q.x * 9f + q.y * 6f)); path.add(q) }
            val y0 = p.y
            m.tube(path, if (depth > 2) 7 else 4, { t -> val h = lerp(y0, q.y, t).coerceIn(0f, 1f); m.color(0x5A2478); m.mix(0xC860C8, h * 0.8f + (if (depth == 0) t * 0.3f else 0f)); m.a1 = h * h * 0.55f; m.a2 = 0.6f + 0.4f * h }) { t -> rad * (1f - 0.3f * t) }
            for (pp in path) tips.add(Node(pp, rad))
            val lim = kotlin.math.sqrt((q.x * q.x) / (0.47f * 0.47f) + (q.y - 0.55f) * (q.y - 0.55f) / (0.46f * 0.46f))
            if (depth > 0 && (lim < 0.97f || q.y < 0.4f)) { go(q, a - 0.18f - r.nextFloat() * 0.33f, len * 0.83f, rad * 0.70f, depth - 1); go(q, a + 0.18f + r.nextFloat() * 0.33f, len * 0.83f, rad * 0.70f, depth - 1) }
        }
        go(V3(0f, 0f, 0f), 0f, 0.17f, 0.024f, 0)
        for (i in -2..2) go(V3(0f, 0.15f, 0f), i * 0.42f, 0.2f, 0.0155f, 5)
        var c = 0
        for (i in 0 until 5200) {
            val a = tips[r.nextInt(tips.size)]; val b = tips[r.nextInt(tips.size)]
            val d = b.p - a.p; val l = d.len()
            if (l in 0.014f..0.05f && abs(d.x) > abs(d.y) * 0.5f && a.p.y > 0.2f) { val h = a.p.y; m.color(0x8A3A9C); m.a1 = h * h * 0.55f; m.tube(listOf(a.p, (a.p + b.p) * 0.5f, b.p), 3) { 0.0021f }; if (++c > 900) break }
        }
        m.a0 = ROCK; m.a1 = 0f; m.a2 = 1f; m.rock(0f, 0.01f, 0f, 0.12f, 0.055f, 0.1f, 61, 14, 0.25f, 0x7A6E62)
    }

    private fun anemone(m: MeshBuilder, w: Float, r: Random) {
        m.a0 = TENT; m.a2 = 0.8f
        m.surface(14, 32, true, attr = { u, _, _ -> m.color(0x9A3A5C); m.mix(0xD88098, u); m.a2 = 0.5f + 0.4f * u; m.a1 = 0f }) { u, v, o -> val a = v * 2 * PIF; val rr = 0.26f + 0.14f * u * u + 0.03f * sin(u * 9f) + 0.012f * cos(a * 14f); o.set(cos(a) * rr, u * 0.4f, sin(a) * rr) }
        m.surface(8, 32, true, attr = { _, _, _ -> m.color(0xC88A74); m.a2 = 0.45f }) { u, v, o -> val a = v * 2 * PIF; o.set(cos(a) * 0.4f * (1 - u), 0.4f - 0.05f * u, sin(a) * 0.4f * (1 - u)) }
        for (i in 0 until 230) {
            val a = i * 2.399963f; val rr = 0.40f * kotlin.math.sqrt((i + 6f) / 236f); val L = 0.40f + 0.22f * r.nextFloat() + rr * 0.35f
            val ox = cos(a); val oz = sin(a); val lean = 0.25f + rr * 2.5f + (r.nextFloat() - 0.5f) * 0.5f
            val bx = r.nextFloat() * 0.3f - 0.15f; val bz = r.nextFloat() * 0.3f - 0.15f
            val path = List(9) { k -> val t = k / 8f; V3(ox * (rr + lean * L * t * (0.6f + 0.55f * t)) + bx * t * t, 0.39f + L * t * (1f - 0.34f * lean * t), oz * (rr + lean * L * t * (0.6f + 0.5f * t)) + bz * t * t) }
            m.tube(path, 6, { t -> m.color(0xC8A878); m.mix(0xF0D8B0, t); if (t > 0.86f) m.color(0xE060B8); m.a1 = 0.75f * t * t; m.a2 = 0.45f + 0.55f * t }) { t -> if (t > 0.9f) 0.019f else 0.0165f * (1f - 0.25f * t) }
        }
        m.a1 = 0f; m.a2 = 1f
    }

    private fun tubes(m: MeshBuilder, w: Float, r: Random) {
        for (i in 0 until 17) {
            val a = i * 2.4f; val rr = 0.34f * kotlin.math.sqrt(i / 17f); val h = 0.95f - rr * 1.35f + (r.nextFloat() - 0.5f) * 0.18f; val rad = 0.062f + r.nextFloat() * 0.028f
            val lx = cos(a) * 0.22f; val lz = sin(a) * 0.18f; val bx = cos(a) * rr; val bz = sin(a) * rr * 0.75f
            m.a0 = CORAL
            // outer wall, rounded lip, then the dark inside
            m.surface(26, 20, true, attr = { u, _, q -> val inside = u > 0.72f; m.color(if (inside) 0x101C3A else 0x2E6AB0); if (!inside) m.mix(0x86D8F0, (u / 0.72f).pow(4f)); m.a2 = if (inside) 0.15f else 0.45f + 0.55f * (q.y).coerceIn(0f, 1f); m.a1 = q.y * q.y * 0.12f }) { u, v, o ->
                val an = v * 2 * PIF; val t = min(1f, u / 0.68f); val inn = ((u - 0.76f) / 0.24f).coerceIn(0f, 1f); val y = h * (if (u < 0.72f) t else 1f - 0.45f * inn); val lip = if (u in 0.6f..0.76f) 0.12f * sin((u - 0.6f) / 0.16f * PIF) else 0f
                val q = rad * (0.82f + 0.3f * t + lip) * (if (u > 0.72f) 0.74f else 1f) * (1f + 0.05f * cos(an * 8f) + 0.05f * sin(y * 34f + i))
                o.set(bx + lx * (y / h).pow(1.5f) + cos(an) * q, y, bz + lz * (y / h).pow(1.5f) + sin(an) * q)
            }
        }
        m.a0 = ROCK; m.a1 = 0f; m.a2 = 1f; m.rock(0f, 0.01f, 0f, w * 0.44f, 0.1f, 0.3f, 71, 18, 0.25f, 0x80756A)
    }

    private fun chest(m: MeshBuilder, w: Float, r: Random) {
        m.a0 = WOOD
        val hw = w * 0.44f; val d = 0.36f
        for (i in 0..3) { m.color(0x6E4526, 0.85f + r.nextFloat() * 0.3f); m.box(0f, 0.075f + i * 0.128f, d, hw * 2, 0.12f, 0.05f); m.color(0x6E4526, 0.8f + r.nextFloat() * 0.3f); m.box(0f, 0.075f + i * 0.128f, -d, hw * 2, 0.12f, 0.05f)
            for (s in intArrayOf(-1, 1)) { m.color(0x643E22, 0.85f + r.nextFloat() * 0.25f); m.box(s * hw, 0.075f + i * 0.128f, 0f, 0.05f, 0.12f, d * 2) } }
        m.color(0x4A2E18); m.box(0f, 0.03f, 0f, hw * 2, 0.05f, d * 2)
        // open curved lid, hinged at the back
        val open = 0.95f; val hy = 0.545f; val hz = -d
        for (i in 0 until 9) { val a = (i + 0.5f) / 9f * PIF; val ly = sin(a) * 0.24f; val lz = d - cos(a) * d; val y = hy + ly * cos(open) + lz * sin(open); val z = hz + lz * cos(open) - ly * sin(open)
            m.color(0x74492A, 0.85f + r.nextFloat() * 0.3f); m.surface(1, 4, false) { u, v, o -> val aa = (i + 0.04f + v * 0.92f) / 9f * PIF; val y2 = sin(aa) * 0.25f; val z2 = d - cos(aa) * d; o.set((u * 2 - 1) * hw, hy + y2 * cos(open) + z2 * sin(open), hz + z2 * cos(open) - y2 * sin(open)) }; if (y < 0) return }
        m.a0 = GOLD; m.color(0x9A7A3A)
        for (x in floatArrayOf(-0.72f, 0f, 0.72f)) { m.box(x * hw, 0.27f, d + 0.03f, 0.055f, 0.54f, 0.02f)
            m.surface(1, 16, false) { u, v, o -> val aa = v * PIF; val y2 = sin(aa) * 0.27f; val z2 = d - cos(aa) * (d + 0.02f); o.set(x * hw + (u - 0.5f) * 0.055f, hy + y2 * cos(open) + z2 * sin(open), hz + z2 * cos(open) - y2 * sin(open)) } }
        m.color(0xC8A050); m.box(0f, 0.44f, d + 0.05f, 0.13f, 0.14f, 0.035f)
        // a heap of coins and a few gems
        m.color(0xF0BC4A)
        for (i in 0 until 170) { val a = r.nextFloat() * 6.28f; val q = kotlin.math.sqrt(r.nextFloat()); val x = cos(a) * q * hw * 0.9f; val z = sin(a) * q * d * 0.85f; coin(m, x, 0.46f + 0.17f * (1 - q * q) + r.nextFloat() * 0.03f, z, 0.043f, (r.nextFloat() - 0.5f) * 1.4f, (r.nextFloat() - 0.5f) * 1.4f + 0.5f) }
        for (i in 0 until 9) coin(m, hw * (0.2f + r.nextFloat() * 1.1f), 0.02f, d + 0.1f + r.nextFloat() * 0.25f, 0.043f, 0.15f, 0.2f)
        m.a0 = CRYSTAL
        for ((i, c) in intArrayOf(0xD82040, 0x2060E0, 0x20B868).withIndex()) { m.color(c); gem(m, -0.2f + i * 0.2f, 0.66f, 0.1f + (i % 2) * 0.1f, 0.05f) }
    }

    private fun coin(m: MeshBuilder, x: Float, y: Float, z: Float, rad: Float, tx: Float, tz: Float) {
        m.surface(3, 12, true) { u, v, o -> val a = v * 2 * PIF; val rr = when (u) { 0f -> 0f; else -> rad }; val h = if (u > 0.9f) -0.012f else if (u > 0.5f) 0f else 0.002f; val px = cos(a) * rr; val pz = sin(a) * rr; o.set(x + px, y + h + px * tx + pz * tz * 0.8f, z + pz) }
    }

    private fun gem(m: MeshBuilder, x: Float, y: Float, z: Float, s: Float) = m.lathe(x, z, floatArrayOf(0f, y - s, s, y, s, y + 0.002f, s * 0.6f, y + s * 0.4f, 0f, y + s * 0.42f), 6)

    private fun amphora(m: MeshBuilder, w: Float) {
        m.a0 = STONE
        val k = w * 0.42f
        val prof = floatArrayOf(0f, 0f, 0.26f, 0.0f, 0.28f, 0.03f, 0.2f, 0.07f, 0.34f, 0.16f, 0.68f, 0.3f, 0.95f, 0.45f, 1f, 0.56f, 0.9f, 0.66f, 0.6f, 0.74f, 0.36f, 0.79f, 0.31f, 0.86f, 0.34f, 0.92f, 0.52f, 0.96f, 0.54f, 0.985f, 0.44f, 0.99f, 0.28f, 0.94f, 0.24f, 0.8f, 0f, 0.78f)
        val fine = ArrayList<Float>(); val n = prof.size / 2
        for (i in 0 until n - 1) for (j in 0..3) { val t = j / 4f; fine.add(lerp(prof[i * 2], prof[i * 2 + 2], t) * k); fine.add(lerp(prof[i * 2 + 1], prof[i * 2 + 3], t)) }
        fine.add(0f); fine.add(0.78f)
        m.lathe(0f, 0f, fine.toFloatArray(), 48, attr = { u, v, q -> m.color(0xB4653A); val y = q.y
            if (y in 0.42f..0.60f) { val key = ((v * 22f) % 1f); val f = (y - 0.42f) / 0.18f; if (f < 0.1f || f > 0.9f || (key > 0.35f && key < 0.65f && f < 0.7f) || (key < 0.65f && f in 0.42f..0.56f)) m.color(0x2C1A14) }
            m.a2 = if (u > 0.86f) 0.25f else 0.5f + 0.5f * y })
        m.color(0xA85C34); m.a2 = 1f
        for (s in intArrayOf(-1, 1)) m.tube(List(12) { i -> val t = i / 11f; V3(s * (0.34f * k + sin(t * PIF * 0.86f) * 0.52f * k + t * 0.40f * k), 0.89f - t * 0.22f + 0.035f * sin(t * PIF), 0f) }, 9) { 0.03f }
    }

    private fun masonry(m: MeshBuilder, r: Random, cx: Float, cz: Float, rad: Float, y0: Float, y1: Float, tint: Int, seg: Int = 40, flare: Float = 0f) {
        m.a0 = STONE
        val rows = ((y1 - y0) / 0.045f).toInt().coerceAtLeast(2); val s = r.nextInt(1000)
        m.surface(rows * 4, seg * 2, true, attr = { u, v, q -> val row = (u * rows).toInt(); val off = if (row % 2 == 0) 0f else 0.5f; val fy = u * rows - row; val fx = (v * seg / 2.5f + off) % 1f; val id = Noise3.at(row * 3.7f + s, ((v * seg / 2.5f + off).toInt()) * 5.3f, 1f)
            val mort = fy < 0.13f || fy > 0.87f || fx < 0.08f || fx > 0.92f; m.color(tint, (if (mort) 0.55f else 0.8f + 0.4f * id)); m.a2 = (if (mort) 0.6f else 1f) * (0.55f + 0.45f * min(1f, q.y * 3f)) }) { u, v, o ->
            val row = (u * rows).toInt(); val off = if (row % 2 == 0) 0f else 0.5f; val fy = u * rows - row; val fx = (v * seg / 2.5f + off) % 1f
            val mort = fy < 0.13f || fy > 0.87f || fx < 0.08f || fx > 0.92f
            val rr = rad * (1f + flare * (1f - u)) * (if (mort) 0.975f else 1f) + Noise3.at(v * 30f + s, u * 20f, 0f) * rad * 0.03f; val a = v * 2 * PIF
            o.set(cx + cos(a) * rr, lerp(y0, y1, u), cz + sin(a) * rr)
        }
    }

    private fun battlement(m: MeshBuilder, cx: Float, cz: Float, rad: Float, y: Float, n: Int, tint: Int) {
        m.a0 = STONE; m.color(tint); m.a2 = 0.95f
        m.lathe(cx, cz, floatArrayOf(rad, y - 0.03f, rad * 1.16f, y, rad * 1.16f, y + 0.02f, 0f, y + 0.021f), 32)
        for (i in 0 until n) { val a = i * 2 * PIF / n; m.color(tint, 0.9f + 0.15f * (i % 3)); m.box(cx + cos(a) * rad * 1.04f, y + 0.045f, cz + sin(a) * rad * 1.04f, rad * 0.3f, 0.055f, rad * 0.22f, 0f, -a + PIF / 2) }
    }

    private fun window(m: MeshBuilder, x: Float, y: Float, z: Float, w: Float, h: Float) {
        m.a0 = LAMP; m.color(0xE8A040); m.a2 = 1f; m.box(x, y, z, w, h, 0.02f); m.a0 = STONE; m.color(0x5E584E); m.box(x, y - h * 0.58f, z + 0.005f, w * 1.6f, 0.018f, 0.035f); m.box(x, y + h * 0.58f, z + 0.005f, w * 1.5f, 0.018f, 0.03f)
    }

    private fun castle(m: MeshBuilder, w: Float, r: Random) {
        val t = 0x9A9284
        masonry(m, r, 0f, -0.1f, 0.17f, 0f, 0.78f, t); battlement(m, 0f, -0.1f, 0.17f, 0.78f, 10, t)
        for (s in intArrayOf(-1, 1)) { val h = if (s < 0) 0.58f else 0.5f; masonry(m, r, s * w * 0.36f, 0.03f, 0.115f, 0f, h, t, 28); cone(m, s * w * 0.36f, 0.03f, 0.145f, h, h + 0.21f, 0x7A3A2C) }
        cone(m, 0f, -0.1f, 0.1f, 0.83f, 1f, 0x7A3A2C)
        for (s in intArrayOf(-1, 1)) for (row in 0..6) for (c in 0..3) { m.a0 = STONE; m.color(t, 0.78f + 0.36f * r.nextFloat()); m.a2 = 0.6f + row * 0.05f; val off = if (row % 2 == 0) 0f else 0.02f; m.box(s * (0.12f + c * 0.062f + off), 0.028f + row * 0.05f, 0.02f, 0.058f, 0.046f, 0.09f) }
        for (s in intArrayOf(-1, 1)) for (c in 0..2) { m.color(t, 0.95f); m.box(s * (0.14f + c * 0.085f), 0.385f, 0.02f, 0.045f, 0.05f, 0.09f) }
        // gate
        m.a0 = STONE; for (i in 0..8) { val a = i / 8f * PIF; m.color(0x7E766A, 0.9f + 0.2f * (i % 2)); m.box(cos(a) * 0.095f, 0.15f + sin(a) * 0.1f, 0.085f, 0.04f, 0.045f, 0.06f, a) }
        m.a0 = WOOD; m.color(0x3C2716); m.box(0f, 0.09f, 0.075f, 0.16f, 0.2f, 0.02f)
        window(m, 0f, 0.52f, 0.075f, 0.035f, 0.075f); window(m, -w * 0.36f, 0.42f, 0.148f, 0.028f, 0.06f); window(m, w * 0.36f, 0.35f, 0.148f, 0.028f, 0.06f)
        m.a0 = ROCK; m.a2 = 1f; m.rock(-w * 0.2f, 0.0f, 0.18f, 0.13f, 0.06f, 0.1f, 81, 16, 0.25f, 0x7C7468); m.rock(w * 0.3f, 0f, 0.2f, 0.1f, 0.05f, 0.09f, 82, 16, 0.25f, 0x7C7468)
    }

    private fun cone(m: MeshBuilder, cx: Float, cz: Float, rad: Float, y0: Float, y1: Float, tint: Int) {
        m.a0 = STONE
        m.surface(24, 40, true, attr = { u, v, _ -> val row = (u * 8).toInt(); val fx = (v * 20f + (row % 2) * 0.5f) % 1f; m.color(tint, 0.75f + 0.3f * Noise3.at(row * 3f, (v * 20f + (row % 2) * 0.5f).toInt() * 7f, 2f)); if (fx < 0.1f || (u * 8) % 1f < 0.12f) m.color(tint, 0.5f); m.a2 = 0.95f }) { u, v, o -> val a = v * 2 * PIF; val rr = rad * (1 - u) * (1f + 0.035f * (1f - (u * 8) % 1f)); o.set(cx + cos(a) * rr, lerp(y0, y1, u.pow(1.08f)), cz + sin(a) * rr) }
        m.surface(2, 40, true, attr = { _, _, _ -> m.color(tint, 0.35f); m.a2 = 0.4f }) { u, v, o -> val a = v * 2 * PIF; o.set(cx + cos(a) * rad * (1 - u), y0, cz + sin(a) * rad * (1 - u)) }
    }

    private fun wreck(m: MeshBuilder, w: Float, r: Random) {
        m.a0 = WOOD
        val L = w * 0.48f; val tilt = 0.14f
        fun hull(u: Float, v: Float, side: Float, o: V3) { // u stern..bow, v keel..rail
            val b = 0.23f * (1f - (abs(u - 0.42f) / 0.58f).pow(2.4f)).coerceAtLeast(0.03f); val sheer = 0.34f + 0.17f * ((u - 0.45f) * 2f).pow(2f)
            val y = 0.02f + v * sheer; val z = side * b * v.coerceAtLeast(0f).pow(0.42f); val x = lerp(-L, L, u) + (if (u > 0.8f) v * (u - 0.8f) * 0.7f else 0f); o.set(x * cos(tilt) - y * sin(tilt) * 0.5f, y * cos(tilt) + (x + L) * sin(tilt) * 0.32f, z - 0.03f)
        }
        for (side in floatArrayOf(1f, -1f)) for (p in 0 until 9) {
            val broken = r.nextInt(9)
            for (seg in 0 until 6) { if (side > 0 && p in 3..5 && seg in 2..3 && (seg + p) % 2 == 0) continue; if (p == 8 && seg == broken % 6) continue
                val u0 = seg / 6f + 0.004f; val u1 = (seg + 1) / 6f - 0.004f; val k = 0.7f + r.nextFloat() * 0.45f
                m.surface(6, 2, false, attr = { _, v, _ -> m.color(0x5C4028, k * (if (abs(v - 0.5f) > 0.3f) 0.72f else 1f)); m.a2 = 0.5f + 0.055f * p }) { u, v, o -> hull(lerp(u0, u1, u), (p + 0.06f + v * 0.88f) / 9f, side, o); o.z += side * (0.012f * (1f - abs(v * 2 - 1))) } } }
        // ribs, deck, masts
        for (i in 0..10) { val u = 0.06f + i * 0.085f; for (side in floatArrayOf(1f, -1f)) { m.color(0x46301E); m.a2 = 0.6f; m.tube(List(7) { k -> val o = V3(); hull(u, k / 6f * 1.05f, side, o); o.z *= 0.93f; o }, 6) { 0.016f } } }
        for (i in 0 until 12) { val o = V3(); hull(0.1f + i * 0.066f, 0.78f, 0f, o); if (i == 5 || i == 8) continue; m.color(0x6A4C30, 0.75f + r.nextFloat() * 0.4f); m.box(o.x, o.y, -0.03f, 0.085f, 0.022f, 0.36f, tilt * 0.3f + (r.nextFloat() - 0.5f) * 0.1f) }
        m.color(0x5A3E26); m.a2 = 1f
        m.tube(List(8) { i -> val t = i / 7f; V3(-L * 0.28f - t * 0.12f, 0.3f + t * 0.68f, -0.03f) }, 10) { t -> 0.028f * (1 - 0.4f * t) }
        m.tube(List(6) { i -> val t = i / 5f; V3(L * 0.34f + t * 0.10f, 0.4f + t * 0.34f, -0.03f + t * 0.05f) }, 10) { t -> 0.025f * (1 - 0.25f * t) }
        m.tube(List(6) { i -> val t = i / 5f; V3(-L * 0.36f + (t - 0.5f) * 0.46f, 0.78f + (t - 0.5f) * 0.1f, 0.0f) }, 8) { t -> 0.013f }
        m.tube(List(6) { i -> val t = i / 5f; V3(L * 0.93f + t * 0.26f, 0.52f + t * 0.13f, -0.03f) }, 8) { t -> 0.02f * (1 - 0.5f * t) }
        m.a0 = LEAF; m.color(0x9A9478); m.a2 = 0.9f
        m.surface(10, 8, false, attr = { u, v, _ -> m.color(0x8E8870, 0.7f + 0.3f * v); m.a1 = u * 0.12f }) { u, v, o -> val rag = if (u > 0.8f) sin(v * 25f) * 0.05f else 0f; o.set(-L * 0.36f + (v - 0.5f) * 0.4f, 0.76f + (v - 0.5f) * 0.1f - u * (0.27f - 0.1f * v) - rag, 0.02f + sin(v * 6f + u * 3f) * 0.025f * u) }
        m.a1 = 0f
        m.a0 = LAMP; m.color(0xE09030); for (i in 0..2) { val o = V3(); hull(0.13f + i * 0.09f, 0.82f, 1f, o); m.box(o.x, o.y - 0.045f, o.z + 0.012f, 0.045f, 0.045f, 0.012f) }
        m.a0 = ROCK; m.a2 = 1f; m.rock(-L * 0.6f, 0f, 0.26f, 0.13f, 0.07f, 0.1f, 91, 16); m.rock(L * 0.5f, 0f, 0.28f, 0.16f, 0.08f, 0.12f, 92, 16)
    }

    private fun bridge(m: MeshBuilder, w: Float, r: Random) {
        val hw = w * 0.48f
        fun deck(x: Float) = 0.30f + 0.42f * cos(x / hw * PIF / 2f)
        // spandrel stones: grid with an arch cut out
        for (z in floatArrayOf(-0.16f, 0.16f)) for (iy in 0 until 13) for (ix in 0 until 26) {
            val off = if (iy % 2 == 0) 0f else 0.5f; val x = -hw + (ix + off + 0.5f) / 26.5f * hw * 2; val y = 0.03f + iy * 0.058f
            if (y > deck(x) - 0.02f) continue
            val ax = x / (w * 0.27f); val ay = y / 0.5f; if (ax * ax + ay * ay < 1f) continue
            m.a0 = STONE; m.color(0x8C8478, 0.72f + r.nextFloat() * 0.42f); m.a2 = 0.6f + 0.4f * y; m.box(x, y, z, hw * 2 / 26.5f * 0.95f, 0.054f, 0.09f + r.nextFloat() * 0.014f)
        }
        for (i in 0..16) { val a = i / 16f * PIF; for (z in floatArrayOf(-0.175f, 0.175f)) { m.a0 = STONE; m.color(0xA09686, 0.85f + 0.25f * r.nextFloat()); m.a2 = 0.9f; m.box(cos(a) * w * 0.283f, sin(a) * 0.52f, z, 0.075f, w * 0.052f, 0.09f, a) } }
        m.surface(24, 6, false, attr = { u, v, _ -> m.color(0x4E483F, 0.8f); m.a2 = 0.35f }) { u, v, o -> val a = u * PIF; o.set(cos(a) * w * 0.27f, sin(a) * 0.49f, (v - 0.5f) * 0.34f) }
        for (i in 0 until 22) { val x = -hw + (i + 0.5f) / 22f * hw * 2; m.color(0x7E7668, 0.85f + 0.3f * r.nextFloat()); m.a2 = 1f; m.box(x, deck(x), 0f, hw * 2 / 22f * 0.96f, 0.05f, 0.42f, -0.42f * PIF / 2 / hw * sin(x / hw * PIF / 2)) }
        for (z in floatArrayOf(-0.19f, 0.19f)) { for (i in 0..8) { val x = -hw + i / 8f * hw * 2 * 0.96f + hw * 0.04f; m.color(0x9A9080); m.box(x, deck(x) + 0.08f, z, 0.045f, 0.15f, 0.045f) }; m.color(0xA49A8A); m.tube(List(25) { i -> val x = -hw * 0.98f + i / 24f * hw * 1.96f; V3(x, deck(x) + 0.165f, z) }, 8) { 0.024f } }
    }

    private fun diver(m: MeshBuilder) {
        m.a0 = STONE; m.color(0xB08A54); m.a2 = 0.9f
        fun limb(a: V3, b: V3, c: V3, r0: Float, r1: Float) = m.tube(listOf(a, (a + b) * 0.5f, b, (b + c) * 0.5f, c), 14, { t -> m.color(0xA88858, 0.9f + 0.15f * sin(t * 30f)) }) { t -> lerp(r0, r1, t) * (1f + 0.07f * sin(t * 26f)) }
        limb(V3(-0.09f, 0.42f, 0f), V3(-0.13f, 0.24f, 0.05f), V3(-0.13f, 0.07f, -0.02f), 0.085f, 0.058f); limb(V3(0.09f, 0.42f, 0f), V3(0.13f, 0.25f, 0.09f), V3(0.16f, 0.07f, 0.05f), 0.085f, 0.058f)
        m.surface(16, 26, true, attr = { u, _, _ -> m.color(0xAC8C5A, 0.9f + 0.15f * sin(u * 40f)) }) { u, v, o -> val a = v * 2 * PIF; val q = 0.15f + 0.045f * sin(u * PIF) + 0.02f * u; o.set(cos(a) * q, 0.36f + u * 0.32f, sin(a) * q * 0.78f) }
        limb(V3(-0.17f, 0.62f, 0f), V3(-0.27f, 0.48f, 0.05f), V3(-0.22f, 0.36f, 0.16f), 0.062f, 0.045f); limb(V3(0.17f, 0.62f, 0f), V3(0.29f, 0.56f, 0.08f), V3(0.33f, 0.72f, 0.15f), 0.062f, 0.045f)
        m.a0 = GOLD; m.color(0xB07A40); m.a2 = 1f
        m.lathe(0f, 0f, floatArrayOf(0.2f, 0.645f, 0.205f, 0.665f, 0.17f, 0.70f, 0.115f, 0.715f, 0.115f, 0.73f), 30)
        m.surface(20, 32, true) { u, v, o -> val th = u * PIF * 0.86f; val a = v * 2 * PIF; o.set(sin(th) * cos(a) * 0.15f, 0.845f + cos(th) * 0.152f, sin(th) * sin(a) * 0.15f) }
        for ((x, z, s) in listOf(Triple(0f, 0.148f, 0.062f), Triple(-0.13f, 0.07f, 0.042f), Triple(0.13f, 0.07f, 0.042f))) { val n = V3(x, 0f, z).norm(); val t = V3(n.z, 0f, -n.x)
            m.a0 = GOLD; m.color(0xC89450); m.tube(List(21) { i -> val a = i / 20f * 2 * PIF; V3(x + t.x * cos(a) * s, 0.85f + sin(a) * s, z + t.z * cos(a) * s) }, 7) { 0.011f }
            m.a0 = LAMP; m.color(0x4A90A8); m.surface(3, 18, true) { u, v, o -> val a = v * 2 * PIF; val q = s * u; o.set(x + t.x * cos(a) * q + n.x * 0.012f * (1 - u), 0.85f + sin(a) * q, z + t.z * cos(a) * q + n.z * 0.012f * (1 - u)) } }
        m.a0 = GOLD; m.color(0x6A6A6C); for (s in intArrayOf(-1, 1)) m.box(if (s < 0) -0.13f else 0.165f, 0.035f, 0.05f + (if (s > 0) 0.05f else 0f), 0.12f, 0.07f, 0.24f)
        m.a0 = SHELL; m.color(0x3A2A20); m.tube(List(14) { i -> val t = i / 13f; V3(0.05f + 0.1f * sin(t * 4f), 0.95f + t * 0.05f - t * t * 0.5f, -0.14f - t * 0.4f) }, 7) { 0.013f }
    }

    private fun column(m: MeshBuilder, x: Float, z: Float, rad: Float, y0: Float, y1: Float, broken: Boolean) {
        m.a0 = STONE
        m.surface(24, 80, true, attr = { u, v, q -> val f = abs(sin(v * PIF * 16f)); m.color(0xC8BEA6, 0.72f + 0.35f * f); m.a2 = (0.55f + 0.45f * f) * (0.7f + 0.3f * min(1f, q.y * 2.5f)); if (u == 1f) m.a2 = 0.9f }) { u, v, o -> val a = v * 2 * PIF; val fl = 1f - 0.09f * (1f - abs(sin(v * PIF * 16f))); val drum = if ((u * 5) % 1f < 0.05f) 0.96f else 1f; val top = if (broken) y1 - 0.08f * Noise3.at(v * 7f, 3f, 1f) - 0.06f * v else y1; val q = rad * (1f - 0.14f * u) * fl * drum; o.set(x + cos(a) * q, lerp(y0, top, u), z + sin(a) * q) }
        m.color(0xCABFA8); m.a2 = 0.95f
        if (broken) m.surface(3, 24, true) { u, v, o -> val a = v * 2 * PIF; val q = rad * 0.86f * (1 - u); o.set(x + cos(a) * q, y1 - (0.08f * Noise3.at(v * 7f, 3f, 1f) + 0.06f * v) * (1 - u) - 0.05f * u, z + sin(a) * q) }
        else { m.lathe(x, z, floatArrayOf(rad * 0.88f, y1 - 0.01f, rad * 1.25f, y1 + 0.02f), 28); m.box(x, y1 + 0.03f, z, rad * 2.7f, 0.028f, rad * 2.7f) }
        m.box(x, y0 - 0.012f, z, rad * 2.6f, 0.03f, rad * 2.6f)
    }

    private fun temple(m: MeshBuilder, w: Float, r: Random) {
        m.a0 = STONE
        for (i in 0..2) { m.color(0xB4AA94, 0.85f + i * 0.07f); m.a2 = 0.7f + i * 0.12f; m.box(0f, 0.03f + i * 0.045f, 0f, w * (0.98f - i * 0.07f), 0.046f, 0.62f - i * 0.07f) }
        val y0 = 0.17f; val y1 = 0.72f
        for (i in 0..4) for (z in floatArrayOf(-0.17f, 0.17f)) { val x = lerp(-w * 0.38f, w * 0.38f, i / 4f); val br = z > 0 && i == 4; column(m, x, z, 0.043f, y0, if (br) 0.46f else y1, br) }
        m.a0 = STONE; m.a2 = 0.95f; m.color(0xC2B8A0); m.box(-w * 0.055f, 0.785f, 0.17f, w * 0.80f, 0.075f, 0.11f); m.box(0f, 0.785f, -0.17f, w * 0.9f, 0.075f, 0.11f)
        // pediment, right corner fallen
        for (z in floatArrayOf(-0.17f, 0.17f)) { val n0 = 9; for (row in 0..3) { val half = w * 0.43f * (1f - row / 4.2f); for (i in 0 until n0) { val x = -half + (i + 0.5f) / n0 * half * 2; if (z > 0 && x > w * 0.24f) continue; m.color(0xBEB49C, 0.8f + 0.3f * r.nextFloat()); m.box(x, 0.845f + row * 0.042f, z, half * 2 / n0 * 0.97f, 0.041f, 0.1f) } } }
        m.color(0xB2A890); m.box(w * 0.36f, 0.2f, 0.4f, 0.2f, 0.08f, 0.09f, 0.35f, 0.5f)
        m.a0 = LAMP; m.color(0x50D8E8); m.a2 = 1f; m.surface(12, 20, true) { u, v, o -> val th = u * PIF; val a = v * 2 * PIF; o.set(sin(th) * cos(a) * 0.07f, 0.36f + cos(th) * 0.07f, sin(th) * sin(a) * 0.07f) }
        m.a0 = STONE; m.color(0xBEB49C); m.lathe(0f, 0f, floatArrayOf(0.09f, 0.165f, 0.06f, 0.19f, 0.045f, 0.26f, 0.075f, 0.29f, 0f, 0.295f), 20)
    }

    private fun lighthouse(m: MeshBuilder, r: Random) {
        m.a0 = ROCK; m.rock(0f, 0.02f, 0f, 0.24f, 0.10f, 0.22f, 101, 24, 0.3f, 0x7A7268); m.rock(0.15f, 0.02f, 0.12f, 0.1f, 0.06f, 0.1f, 102, 16)
        m.a0 = STONE
        m.surface(60, 40, true, attr = { u, v, _ -> val stripe = ((u * 5f).toInt() % 2 == 0); m.color(if (stripe) 0xE4DCCC else 0xB03024, 0.82f + 0.25f * Noise3.fbm(v * 20f, u * 14f, 0f)); m.a2 = 0.6f + 0.4f * min(1f, u * 4f) }) { u, v, o -> val a = v * 2 * PIF; val q = 0.135f - 0.055f * u.pow(0.8f); o.set(cos(a) * q, 0.07f + u * 0.66f, sin(a) * q) }
        m.color(0x4A4A4E); m.lathe(0f, 0f, floatArrayOf(0.08f, 0.72f, 0.125f, 0.745f, 0.125f, 0.76f, 0f, 0.761f), 30)
        m.a0 = GOLD; m.color(0x55565A); for (i in 0 until 14) { val a = i * 2 * PIF / 14; m.tube(listOf(V3(cos(a) * 0.118f, 0.755f, sin(a) * 0.118f), V3(cos(a) * 0.118f, 0.8f, sin(a) * 0.118f)), 4) { 0.004f } }
        m.tube(List(33) { i -> val a = i / 32f * 2 * PIF; V3(cos(a) * 0.118f, 0.8f, sin(a) * 0.118f) }, 5) { 0.005f }
        m.a0 = LAMP; m.color(0xFFE08A); m.lathe(0f, 0f, floatArrayOf(0.058f, 0.76f, 0.06f, 0.78f, 0.06f, 0.86f, 0.055f, 0.88f), 20)
        m.a0 = GOLD; m.color(0x4A4A4E); for (i in 0 until 8) { val a = i * 2 * PIF / 8; m.tube(listOf(V3(cos(a) * 0.063f, 0.76f, sin(a) * 0.063f), V3(cos(a) * 0.063f, 0.885f, sin(a) * 0.063f)), 4) { 0.0045f } }
        m.a0 = STONE; m.color(0xA02C22); m.lathe(0f, 0f, floatArrayOf(0f, 0.878f, 0.088f, 0.88f, 0.075f, 0.91f, 0.04f, 0.95f, 0.012f, 0.97f, 0.012f, 0.99f, 0f, 1f), 28)
        for (i in 0..2) { window(m, 0.03f - 0.03f * i, 0.24f + i * 0.17f, 0.118f - i * 0.016f, 0.026f, 0.05f) }
        m.a0 = WOOD; m.a2 = 0.9f; m.color(0x4A2E1A); m.box(-0.03f, 0.13f, 0.128f, 0.055f, 0.1f, 0.012f)
    }

    private fun crystal(m: MeshBuilder, w: Float, r: Random) {
        for (i in 0 until 15) {
            val a = i * 2.4f; val q = 0.30f * kotlin.math.sqrt(i / 15f); val h = (1f - q * 2.1f) * (0.75f + 0.3f * r.nextFloat()); val rad = 0.075f * (0.55f + 0.7f * h); val lx = cos(a) * q * 1.5f; val lz = sin(a) * q * 1.3f; val tw = r.nextFloat() * 2
            m.a0 = CRYSTAL
            val c = intArrayOf(0x8A50E8, 0xA868FF, 0x6A48D8, 0xC890FF)[i % 4]
            val base = V3(cos(a) * q, -0.03f, sin(a) * q * 0.8f); val ax = V3(lx, 1f, lz).norm()
            val s = ax.cross(V3(0.1f, 0f, 1f)).norm(); val t = s.cross(ax)
            // six flat faces and a pointed tip
            for (f in 0..5) { fun p(k: Int, y: Float, rr: Float): V3 { val an = tw + k * PIF / 3; return base + ax * (y * h) + s * (cos(an) * rr) + t * (sin(an) * rr) }
                val b0 = p(f, 0f, rad); val b1 = p(f + 1, 0f, rad); val t0 = p(f, 0.8f + 0.05f * sin(f + i * 1f), rad * 0.9f); val t1 = p(f + 1, 0.8f + 0.05f * sin(f + 1f + i), rad * 0.9f); val tip = base + ax * h
                fun face(vararg q0: V3) { val n = (q0[1] - q0[0]).cross(q0[2] - q0[0]).norm(); val id = q0.map { v -> m.color(c, 0.65f + 0.5f * (v.y / max(0.2f, h)).coerceIn(0f, 1f)); m.a2 = 0.6f + 0.4f * v.y.coerceIn(0f, 1f); m.vert(v.x, v.y, v.z, n.x, n.y, n.z, 0f, 0f) }; m.tri(id[0], id[1], id[2]); if (id.size > 3) m.tri(id[0], id[2], id[3]) }
                face(b0, b1, t1, t0); face(t0, t1, tip) }
        }
        m.a0 = ROCK; m.a2 = 1f; m.rock(0f, 0f, 0f, w * 0.45f, 0.1f, 0.34f, 111, 20, 0.3f, 0x4E4858)
    }

    // ---------------------------------------------------------------- plants

    private fun kelp(m: MeshBuilder, w: Float, r: Random) {
        m.a0 = LEAF
        for (s in 0..2) {
            val h = floatArrayOf(1f, 0.82f, 0.66f)[s]; val x0 = floatArrayOf(0f, -0.055f, 0.06f)[s]; val z0 = floatArrayOf(0f, 0.08f, -0.07f)[s]; val ph = s * 2f
            fun st(t: Float) = V3(x0 + 0.05f * sin(t * 4.2f + ph) * t + 0.012f * sin(t * 13f + ph), t * h, z0 + 0.045f * cos(t * 3.4f + ph) * t)
            m.tube(List(30) { i -> st(i / 29f) }, 7, { t -> m.color(0x5A5420); m.mix(0x8E8A34, t); m.a1 = 0.62f * (t * h).pow(1.7f); m.a2 = 0.5f + 0.5f * t }) { t -> 0.0095f * (1f - 0.55f * t) }
            val n = (22 * h).toInt()
            for (i in 0 until n) {
                val t = 0.07f + 0.93f * i / n; val b = st(t); val a = i * 2.2f + ph + (r.nextFloat() - 0.5f) * 0.6f; val sw = 0.62f * (t * h).pow(1.7f); val L = (0.19f + 0.07f * r.nextFloat()) * (if (t > 0.9f) 0.75f else 1f)
                m.color(0x6E6A22); m.mix(0xA8A03C, r.nextFloat() * 0.7f); m.mix(0x4E6A20, r.nextFloat() * 0.4f)
                val c = Triple(m.r, m.g, m.b)
                // float bladder
                m.a1 = sw; m.a2 = 0.8f; val dx = cos(a); val dz = sin(a)
                m.surface(6, 9, true) { u, v, o -> val th = u * PIF; val p2 = v * 2 * PIF; o.set(b.x + dx * 0.018f + sin(th) * cos(p2) * 0.0105f, b.y + 0.004f + cos(th) * 0.0145f, b.z + dz * 0.018f + sin(th) * sin(p2) * 0.0105f) }
                m.r = c.first; m.g = c.second; m.b = c.third
                val sd = r.nextFloat() * 6f
                // long strap blade: rises, arches over and hangs, with a gently ruffled rim
                m.surface(18, 4, false, attr = { u, v, _ -> val k = 0.78f + 0.30f * u + 0.10f * sin(u * 22f + v * 5f) - 0.12f * (1f - abs(v * 2 - 1)); m.r = c.first * k; m.g = c.second * k; m.b = c.third * k; m.a1 = sw + 0.10f * u * u; m.a2 = 0.75f + 0.25f * u }) { u, v, o ->
                    val q = v * 2 - 1; val wd = 0.0235f * sin(PIF * (0.04f + 0.96f * u.pow(0.62f))).coerceAtLeast(0f); val ruf = sin(u * 17f + sd + q) * 0.0045f * abs(q)
                    val out = L * (u * 0.95f - 0.25f * u * u); val tw = 0.55f * sin(u * 2.4f + sd)
                    o.set(b.x + dx * (0.026f + out) - dz * q * wd * cos(tw), b.y + 0.01f + L * (0.62f * u - 0.95f * u * u) + ruf + q * wd * sin(tw), b.z + dz * (0.026f + out) + dx * q * wd * cos(tw))
                }
            }
        }
        m.a0 = ROCK; m.a1 = 0f; m.a2 = 0.9f; m.rock(0f, 0.0f, 0f, 0.075f, 0.022f, 0.07f, 121, 12, 0.25f, 0x6E6456)
    }

    private fun grass(m: MeshBuilder, w: Float, r: Random, c0: Int, c1: Int, n: Int, wd: Float) {
        m.a0 = LEAF
        for (i in 0 until n) {
            val a = i * 2.4f; val q = kotlin.math.sqrt(i / n.toFloat()); val x = cos(a) * q * w * 0.34f; val z = sin(a) * q * 0.22f; val h = (1f - 0.45f * q * r.nextFloat()) * (0.62f + 0.38f * r.nextFloat()); val lean = (r.nextFloat() - 0.5f) * 0.55f + x * 0.5f; val lz = (r.nextFloat() - 0.5f) * 0.4f; val tw = r.nextFloat() * 3f; val f = r.nextFloat()
            m.surface(16, 2, false, attr = { u, v, _ -> m.color(c0, 0.62f + 0.4f * f); m.mix(c1, u * 0.8f); if (f > 0.86f) m.mix(0x9A7A30, u * 0.75f); m.a1 = 0.85f * (u * h).pow(1.9f); m.a2 = 0.35f + 0.65f * min(1f, u * 1.5f); if (v == 0.5f) { m.r *= 1.12f; m.g *= 1.12f } }) { u, v, o ->
                val s = (v * 2 - 1) * wd * 0.5f * (1f - u.pow(5f)) * (0.7f + 0.3f * sin(u * PIF)); val an = tw + u * 1.4f
                o.set(x + lean * h * u * u + cos(an) * s, h * (u - 0.10f * abs(lean) * u * u), z + lz * h * u * u + sin(an) * s + (if (v == 0.5f) 0.004f else 0f))
            }
        }
        m.a1 = 0f
    }

    private fun fern(m: MeshBuilder, w: Float, r: Random) {
        m.a0 = LEAF
        for (i in 0 until 15) {
            val a = i * 2.4f + 0.3f; val L = 0.62f + 0.38f * r.nextFloat(); val out = 0.32f + 0.42f * (i / 15f); val dx = cos(a) * out; val dz = sin(a) * out * 0.8f; val c = r.nextFloat()
            fun st(t: Float) = V3(dx * L * t * (0.55f + 0.5f * t), L * 1.02f * (t - 0.32f * t * t * (0.6f + out)), dz * L * t * (0.55f + 0.5f * t))
            m.tube(List(14) { k -> st(k / 13f) }, 5, { t -> m.color(0x2C4A1C); m.a1 = 0.35f * t * t; m.a2 = 0.45f + 0.55f * t }) { t -> 0.0095f * (1 - 0.7f * t) }
            for (k in 2..25) { val t = k / 25f; val b = st(t); val f = st(min(1f, t + 0.03f)) - b; val tan = f.norm(); val sideV = tan.cross(V3(0f, 1f, 0.2f)).norm(); val ln = 0.165f * sin(PIF * (0.12f + 0.86f * t)).pow(0.7f) * L
                for (s in intArrayOf(-1, 1)) { val sw = 0.35f * t * t
                    m.surface(6, 2, false, attr = { u, v, _ -> m.color(0x2E6A28, 0.75f + 0.4f * c); m.mix(0x7EB848, 0.55f * t + 0.25f * u); m.a1 = sw + 0.05f * u * u; m.a2 = 0.5f + 0.5f * t }) { u, v, o -> val q = (v * 2 - 1) * 0.0165f * sin(PIF * (0.15f + 0.85f * u)); val p = b + sideV * (s * ln * u) + tan * (ln * 0.45f * u + q); o.set(p.x, p.y - ln * 0.30f * u * u + (if (v == 0.5f) 0.004f else 0f), p.z) } } }
        }
        m.a1 = 0f
        m.a0 = ROCK; m.a2 = 0.9f; m.rock(0f, 0f, 0f, 0.15f, 0.05f, 0.13f, 131, 14, 0.25f, 0x5E564A)
    }

    private fun ludwigia(m: MeshBuilder, w: Float, r: Random) {
        m.a0 = LEAF
        for (s in 0 until 7) {
            val a = s * 2.4f; val q = 0.20f * kotlin.math.sqrt(s / 7f); val h = 1f - 0.4f * r.nextFloat() * (if (s == 0) 0f else 1f); val lx = (r.nextFloat() - 0.5f) * 0.22f; val ph = r.nextFloat() * 6f
            fun st(t: Float) = V3(cos(a) * q * w + lx * t * t + 0.014f * sin(t * 9f + ph), t * h, sin(a) * q * 0.6f + 0.012f * cos(t * 8f + ph))
            m.tube(List(18) { k -> st(k / 17f) }, 6, { t -> m.color(0x7A3A30); m.a1 = 0.55f * (t * h).pow(1.8f); m.a2 = 0.4f + 0.6f * t }) { t -> 0.0085f * (1 - 0.45f * t) }
            val n = (17 * h).toInt()
            for (k in 1..n) { val t = k / n.toFloat(); val b = st(t); val sw = 0.55f * (t * h).pow(1.8f); val top = t.pow(1.6f); val L = 0.125f * (0.75f + 0.35f * sin(t * PIF)) * (if (k == n) 0.7f else 1f)
                for (j in 0..3) { val an = k * PIF / 4 + j * PIF / 2 + ph; m.color(0x4E7A2C, 0.85f + 0.3f * r.nextFloat()); m.mix(0xC03A30, top * 0.9f * (0.7f + 0.3f * r.nextFloat())); m.leaf(b, cos(an), sin(an), 0.35f + 0.4f * top, L, 0.05f, 0.42f - 0.3f * top, sw, sw + 0.03f, 7, 0.22f, 0f) } }
        }
        m.a1 = 0f
    }

    private fun mossBall(m: MeshBuilder, r: Random) {
        m.a0 = MOSS
        m.surface(28, 44, true, flip = true, attr = { u, v, q -> m.color(0x2A5A1C, 0.7f + 0.6f * Noise3.fbm(q.x * 14f, q.y * 14f, q.z * 14f)); m.a2 = 0.5f + 0.5f * q.y }) { u, v, o -> val th = u * PIF; val a = v * 2 * PIF; val x = sin(th) * cos(a); val y = cos(th); val z = sin(th) * sin(a); val k = 0.45f * (1f + 0.13f * (Noise3.fbm(x * 5f + 3, y * 5f, z * 5f) - 0.47f)); o.set(x * k, 0.46f + y * k, z * k) }
        // a pelt of short filaments
        for (i in 0 until 2600) { val y = 1f - 2f * (i + 0.5f) / 2600f; val q = kotlin.math.sqrt(1 - y * y); val a = i * 2.399963f; val n = V3(cos(a) * q, y, sin(a) * q); val b = V3(n.x * 0.445f, 0.46f + n.y * 0.445f, n.z * 0.445f); val t = V3(r.nextFloat() - 0.5f, r.nextFloat() - 0.5f, r.nextFloat() - 0.5f); val l = 0.055f + 0.045f * r.nextFloat(); val s = n.cross(t).norm() * 0.006f; val tip = b + n * l + t * 0.05f
            m.a2 = 0.45f + 0.4f * (n.y * 0.5f + 0.5f); m.color(0x2C5E1C, 0.8f); val i0 = m.vert(b.x - s.x, b.y - s.y, b.z - s.z, n.x, n.y, n.z, 0f, 0f); val i1 = m.vert(b.x + s.x, b.y + s.y, b.z + s.z, n.x, n.y, n.z, 0f, 1f); m.color(0x7CB040, 0.75f + 0.5f * r.nextFloat()); m.a2 = 0.7f + 0.3f * (n.y * 0.5f + 0.5f); val i2 = m.vert(tip.x, tip.y, tip.z, n.x, n.y, n.z, 1f, 0.5f); m.tri(i0, i1, i2) }
    }

    private fun lily(m: MeshBuilder, w: Float, r: Random, lotus: Boolean) {
        m.a0 = LEAF
        val pads = if (lotus) 4 else 6
        for (i in 0 until pads) {
            val a = i * 2.4f + 0.5f; val rad = (if (lotus) 0.42f else 0.50f) * (0.7f + 0.4f * r.nextFloat()); val cx = if (i == 0) -w * 0.18f else cos(a) * w * 0.33f; val cz = sin(a) * 0.62f; val rot = r.nextFloat() * 6.28f
            m.surface(10, 44, false, attr = { u, v, _ -> val vein = abs(sin(v * PIF * 11f)); m.color(0x3E6E2A, 0.8f + 0.35f * vein); m.mix(0x8A4A3A, (u - 0.8f).coerceAtLeast(0f) * 2.2f); m.a1 = 0.05f; m.a2 = 0.9f }) { u, v, o -> val an = rot + (0.045f + v * 0.91f) * 2 * PIF; val q = rad * u * (1f + 0.02f * sin(an * 9f)); o.set(cx + cos(an) * q, 0.012f + 0.035f * u.pow(6f) + i * 0.004f - 0.02f * (1 - u) * abs(sin(v * PIF * 11f)) * 0.4f, cz + sin(an) * q) }
            // stalk down into the deep
            m.color(0x5A6A34); m.tube(List(14) { k -> val t = k / 13f; V3(cx + 0.09f * sin(t * 5f + i) * t, 0.0f - t * (1.3f + 0.9f * (i % 3)), cz + 0.05f * cos(t * 4f + i) * t) }, 6, { t -> m.a1 = 0.55f * t * t; m.a2 = 0.85f }) { t -> 0.016f * (1f - 0.35f * t) }
            for (k in 0 until 9) { val ox = (r.nextFloat() - 0.5f) * 0.12f; val L = 0.35f + r.nextFloat() * 0.5f; m.color(0xB8A47C); m.tube(List(8) { j -> val t = j / 7f; V3(cx + ox * (0.4f + t) + 0.03f * sin(t * 9f + k), -0.02f - t * L, cz + (r.nextFloat() - 0.5f) * 0.01f + ox * t) }, 3, { t -> m.a1 = 0.45f * t * t; m.a2 = 0.8f }) { t -> 0.006f * (1f - 0.7f * t) } }
        }
        // blossom
        val fx = if (lotus) 0f else w * 0.1f; val y0 = if (lotus) 0.20f else 0.04f
        m.a0 = TENT; m.a1 = 0.02f
        for (ring in 0..3) { val n = 9 - ring; for (i in 0 until n) { val a = i * 2 * PIF / n + ring * 0.35f; m.color(if (lotus) 0xF090B8 else 0xF4E8EE); m.mix(0xFFFFFF, ring * 0.12f); m.leaf(V3(fx, y0, 0f), cos(a), sin(a), 0.25f + ring * 0.2f, (if (lotus) 0.36f else 0.26f) * (1f - ring * 0.12f), 0.13f, 0.02f, 0.02f, 0.03f, 7, 0.6f) } }
        m.a0 = GOLD; m.color(0xF0B828); m.lathe(fx, 0f, floatArrayOf(0f, y0 + 0.01f, 0.05f, y0 + 0.03f, 0.055f, y0 + 0.08f, 0f, y0 + 0.1f), 12)
        if (lotus) { m.a0 = LEAF; m.color(0x4E7A34); m.tube(listOf(V3(fx, -0.5f, 0f), V3(fx + 0.02f, 0f, 0f), V3(fx, y0 + 0.01f, 0f)), 7) { 0.018f } }
        m.a1 = 0f; m.a2 = 1f
    }
}
