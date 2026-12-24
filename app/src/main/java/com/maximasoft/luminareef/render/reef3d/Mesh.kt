package com.maximasoft.luminareef.render.reef3d

import android.opengl.GLES30
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

internal const val PIF = PI.toFloat()

class V3(@JvmField var x: Float = 0f, @JvmField var y: Float = 0f, @JvmField var z: Float = 0f) {
    fun set(a: Float, b: Float, c: Float): V3 { x = a; y = b; z = c; return this }
    operator fun plus(o: V3) = V3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: V3) = V3(x - o.x, y - o.y, z - o.z)
    operator fun times(k: Float) = V3(x * k, y * k, z * k)
    fun cross(o: V3) = V3(y * o.z - z * o.y, z * o.x - x * o.z, x * o.y - y * o.x)
    fun len() = sqrt(x * x + y * y + z * z)
    fun norm(): V3 { val l = max(len(), 1e-7f); return V3(x / l, y / l, z / l) }
}

/** Value noise used to sculpt rocks, corals and terrain on the CPU. */
object Noise3 {
    private fun h(x: Int, y: Int, z: Int): Float {
        var n = x * 374761393 + y * 668265263 + z * 1274126177
        n = (n xor (n ushr 13)) * 1274126177
        return ((n xor (n ushr 16)) and 0xFFFFFF) / 16777215f
    }
    fun at(x: Float, y: Float, z: Float): Float {
        val xi = floor(x).toInt(); val yi = floor(y).toInt(); val zi = floor(z).toInt()
        val fx = x - xi; val fy = y - yi; val fz = z - zi
        val u = fx * fx * (3 - 2 * fx); val v = fy * fy * (3 - 2 * fy); val w = fz * fz * (3 - 2 * fz)
        fun l(a: Float, b: Float, t: Float) = a + (b - a) * t
        return l(
            l(l(h(xi, yi, zi), h(xi + 1, yi, zi), u), l(h(xi, yi + 1, zi), h(xi + 1, yi + 1, zi), u), v),
            l(l(h(xi, yi, zi + 1), h(xi + 1, yi, zi + 1), u), l(h(xi, yi + 1, zi + 1), h(xi + 1, yi + 1, zi + 1), u), v), w)
    }
    fun fbm(x: Float, y: Float, z: Float, oct: Int = 4): Float {
        var a = 0.5f; var s = 0f; var f = 1f
        repeat(oct) { s += a * at(x * f, y * f, z * f); f *= 2.07f; a *= 0.5f }
        return s
    }
    fun ridge(x: Float, y: Float, z: Float, oct: Int = 4): Float {
        var a = 0.5f; var s = 0f; var f = 1f
        repeat(oct) { val n = 1f - abs(at(x * f, y * f, z * f) * 2f - 1f); s += a * n * n; f *= 2.1f; a *= 0.5f }
        return s
    }
}

/**
 * Builds one mesh. Vertex = position 3, normal 3, uv 2, colour 3, aux 3.
 * aux means (material, sway, occlusion) for decor and (part, flex, side) for fish.
 */
class MeshBuilder {
    companion object { const val STRIDE = 14 }

    private var v = FloatArray(STRIDE * 2048)
    private var vn = 0
    private var ix = IntArray(8192)
    private var ni = 0
    var r = 1f; var g = 1f; var b = 1f
    var a0 = 0f; var a1 = 0f; var a2 = 1f
    val vertexCount get() = vn

    fun color(rgb: Int, k: Float = 1f) {
        r = ((rgb shr 16) and 255) / 255f * k; g = ((rgb shr 8) and 255) / 255f * k; b = (rgb and 255) / 255f * k
    }
    fun mix(rgb: Int, t: Float) {
        r += (((rgb shr 16) and 255) / 255f - r) * t; g += (((rgb shr 8) and 255) / 255f - g) * t; b += ((rgb and 255) / 255f - b) * t
    }

    fun vert(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, u: Float, w: Float): Int {
        if ((vn + 1) * STRIDE > v.size) v = v.copyOf(v.size * 2)
        var o = vn * STRIDE
        v[o++] = x; v[o++] = y; v[o++] = z; v[o++] = nx; v[o++] = ny; v[o++] = nz; v[o++] = u; v[o++] = w
        v[o++] = r; v[o++] = g; v[o++] = b; v[o++] = a0; v[o++] = a1; v[o] = a2
        return vn++
    }

    fun tri(a: Int, b: Int, c: Int) {
        if (ni + 3 > ix.size) ix = ix.copyOf(ix.size * 2)
        ix[ni++] = a; ix[ni++] = b; ix[ni++] = c
    }

    /**
     * Parametric surface. [wrap] closes it in the second direction.
     * [attr] may set colour/aux before each vertex is stored; [pos] fills the point.
     */
    inline fun surface(nu: Int, nv: Int, wrap: Boolean, flip: Boolean = false,
                       attr: (Float, Float, V3) -> Unit = { _, _, _ -> }, pos: (Float, Float, V3) -> Unit) {
        val w = nv + 1
        val p = Array((nu + 1) * w) { V3() }
        for (i in 0..nu) for (j in 0..nv) pos(i / nu.toFloat(), j / nv.toFloat(), p[i * w + j])
        val first = vertexCount
        val s = if (flip) -1f else 1f
        for (i in 0..nu) for (j in 0..nv) {
            val a = p[minOf(i + 1, nu) * w + j]; val b = p[maxOf(i - 1, 0) * w + j]
            val jn = if (j == nv) (if (wrap) 1 else nv) else j + 1
            val jp = if (j == 0) (if (wrap) nv - 1 else 0) else j - 1
            val c = p[i * w + jn]; val d = p[i * w + jp]
            var n = (a - b).cross(c - d)
            if (n.len() < 1e-9f) {
                // pole: borrow the direction from the neighbouring ring
                val i2 = if (i == 0) 1 else if (i == nu) nu - 1 else i
                val e = V3(); for (k in 0 until nv) { e.x += p[i2 * w + k].x; e.y += p[i2 * w + k].y; e.z += p[i2 * w + k].z }
                n = (p[i * w + j] - e * (1f / nv)) * s
            }
            n = n.norm()
            val q = p[i * w + j]
            attr(i / nu.toFloat(), j / nv.toFloat(), q)
            vert(q.x, q.y, q.z, n.x * s, n.y * s, n.z * s, i / nu.toFloat(), j / nv.toFloat())
        }
        for (i in 0 until nu) for (j in 0 until nv) {
            val a = first + i * w + j; val b = a + 1; val c = a + w; val d = c + 1
            tri(a, c, b); tri(b, c, d)
        }
    }

    /** Round tube along [path]; radius by position. Closed at the far end. */
    fun tube(path: List<V3>, sides: Int, attr: ((Float) -> Unit)? = null, radius: (Float) -> Float) {
        val n = path.size - 1
        if (n < 1) return
        // parallel-transport frames
        val fr = ArrayList<Pair<V3, V3>>()
        var up = V3(0.01f, 0.02f, 1f)
        for (i in 0..n) {
            val t = (path[minOf(i + 1, n)] - path[maxOf(i - 1, 0)]).norm()
            val s = t.cross(up).norm()
            up = s.cross(t).norm()
            fr.add(s to up)
        }
        val segs = n + 1
        surface(segs, sides, true, flip = true, attr = { u, _, _ -> attr?.invoke(u) }) { u, w, o ->
            val i = (u * segs + 0.5f).toInt()
            val k = minOf(i, n)
            val rad = if (i > n) 0f else radius(k / n.toFloat())
            val a = w * 2f * PIF
            val (s, t) = fr[k]
            val c = path[k]
            val tip = if (i > n) (path[n] - path[n - 1]).norm() * (radius(1f) * 0.5f) else V3()
            o.set(c.x + (s.x * cos(a) + t.x * sin(a)) * rad + tip.x, c.y + (s.y * cos(a) + t.y * sin(a)) * rad + tip.y, c.z + (s.z * cos(a) + t.z * sin(a)) * rad + tip.z)
        }
    }

    /** Surface of revolution around Y. [prof] = radius,y pairs from bottom to top. */
    fun lathe(cx: Float, cz: Float, prof: FloatArray, seg: Int, attr: (Float, Float, V3) -> Unit = { _, _, _ -> }, warp: (Float, Float) -> Float = { _, _ -> 1f }) {
        val n = prof.size / 2 - 1
        surface(n, seg, true, flip = false, attr = attr) { u, w, o ->
            val i = (u * n + 0.5f).toInt()
            val a = w * 2f * PIF
            val rr = prof[i * 2] * warp(u, w)
            o.set(cx + cos(a) * rr, prof[i * 2 + 1], cz + sin(a) * rr)
        }
    }

    /** Weathered boulder: a sphere pushed around by ridged noise and flattened by random planes. */
    fun rock(cx: Float, cy: Float, cz: Float, rx: Float, ry: Float, rz: Float, seed: Int, detail: Int = 22, rough: Float = 0.3f, tint: Int = 0x8A8175) {
        val s = seed * 7.13f
        val rnd = java.util.Random(seed.toLong())
        val planes = Array(7) { V3(rnd.nextFloat() - 0.5f, rnd.nextFloat() - 0.4f, rnd.nextFloat() - 0.5f).norm() to 0.72f + rnd.nextFloat() * 0.2f }
        surface(detail, detail * 2, true, flip = true, attr = { _, _, q ->
            val n = Noise3.fbm(q.x * 9f + s, q.y * 9f, q.z * 9f)
            color(tint, 0.72f + n * 0.55f)
            val h = (q.y - (cy - ry)) / (2f * ry)
            a2 = (0.45f + h * 0.75f).coerceIn(0.35f, 1f)
        }) { u, w, o ->
            val th = u * PIF; val ph = w * 2f * PIF
            val d = V3(sin(th) * cos(ph), cos(th), sin(th) * sin(ph))
            var k = 1f + (Noise3.fbm(d.x * 1.6f + s, d.y * 1.6f + 3f, d.z * 1.6f, 4) - 0.47f) * rough * 1.7f +
                (Noise3.ridge(d.x * 3.2f + s, d.y * 3.2f, d.z * 3.2f, 3) - 0.4f) * rough * 0.35f
            for ((pn, pd) in planes) {
                val dd = d.x * pn.x + d.y * pn.y + d.z * pn.z
                if (dd > 0.01f) { val lim = pd / dd; if (k > lim) k = lim + (k - lim) * 0.25f }
            }
            o.set(cx + d.x * rx * k, cy + d.y * ry * k, cz + d.z * rz * k)
        }
    }

    /** Box with slightly rounded edges, rotated around Z then Y. */
    fun box(cx: Float, cy: Float, cz: Float, sx: Float, sy: Float, sz: Float, rotZ: Float = 0f, rotY: Float = 0f, taper: Float = 1f) {
        val bev = minOf(sx, sy, sz) * 0.12f
        val c = cos(rotZ); val s = sin(rotZ); val c2 = cos(rotY); val s2 = sin(rotY)
        fun tr(p: V3): V3 { val x = p.x * c - p.y * s; val y = p.x * s + p.y * c; return V3(x * c2 + p.z * s2, y, -x * s2 + p.z * c2) }
        val hx = sx / 2; val hy = sy / 2; val hz = sz / 2
        val dirs = listOf(V3(1f), V3(-1f), V3(0f, 1f), V3(0f, -1f), V3(0f, 0f, 1f), V3(0f, 0f, -1f))
        for (n in dirs) {
            val t = if (abs(n.y) > 0.5f) V3(1f, 0f, 0f) else V3(0f, 1f, 0f)
            val bt = n.cross(t)
            val idx = IntArray(16)
            val e = floatArrayOf(-1f, -1f, 1f, 1f)
            for (i in 0..3) for (j in 0..3) {
                fun ext(ax: V3) = abs(ax.x) * hx + abs(ax.y) * hy + abs(ax.z) * hz
                val inI = i == 1 || i == 2; val inJ = j == 1 || j == 2
                val a = e[i] * (ext(t) - if (inI) bev else 0f)
                val b = e[j] * (ext(bt) - if (inJ) bev else 0f)
                val dn = ext(n) - if (inI && inJ) 0f else bev * 0.42f
                val p = V3(n.x * dn + t.x * a + bt.x * b, n.y * dn + t.y * a + bt.y * b, n.z * dn + t.z * a + bt.z * b)
                val tp = 1f + (taper - 1f) * (p.y / sy + 0.5f)
                p.x *= tp; p.z *= tp
                val nn = tr(V3(n.x + (if (inI) 0f else t.x * e[i] * 0.8f) + (if (inJ) 0f else bt.x * e[j] * 0.8f),
                    n.y + (if (inI) 0f else t.y * e[i] * 0.8f) + (if (inJ) 0f else bt.y * e[j] * 0.8f),
                    n.z + (if (inI) 0f else t.z * e[i] * 0.8f) + (if (inJ) 0f else bt.z * e[j] * 0.8f)).norm())
                val q = tr(p)
                idx[i * 4 + j] = vert(cx + q.x, cy + q.y, cz + q.z, nn.x, nn.y, nn.z, a * 4f, b * 4f)
            }
            for (i in 0..2) for (j in 0..2) { val a = idx[i * 4 + j]; val b = idx[i * 4 + j + 1]; val d = idx[(i + 1) * 4 + j]; val f = idx[(i + 1) * 4 + j + 1]; tri(a, d, b); tri(b, d, f) }
        }
    }

    /**
     * Plant leaf: a cupped strip that starts at [base], leaves in direction ([dx],[dz]) and droops.
     * uv.x runs along the leaf, uv.y across it.
     */
    fun leaf(base: V3, dx: Float, dz: Float, rise: Float, len: Float, width: Float, droop: Float, sway0: Float, sway1: Float,
             segs: Int = 8, cup: Float = 0.25f, twist: Float = 0f, shape: (Float) -> Float = { t -> sin(PIF * (0.06f + 0.94f * t)).coerceAtLeast(0f) }) {
        val d = V3(dx, 0f, dz).norm()
        val baseR = r; val baseG = g; val baseB = b
        surface(segs, 4, false, attr = { u, w, _ ->
            a1 = sway0 + (sway1 - sway0) * u * u
            a2 = 0.45f + 0.55f * minOf(1f, u * 1.6f)
            val k = 0.82f + 0.3f * u - 0.16f * (1f - abs(w * 2f - 1f))
            r = baseR * k; g = baseG * k; b = baseB * k
        }) { u, w, o ->
            val s = (w - 0.5f) * 2f
            val out = u * (1f - rise) + droop * u * u * 0.4f
            val up = u * rise - droop * u * u
            val ang = twist * u
            val hw = width * shape(u) * 0.5f
            val sx = -d.z * cos(ang); val sz = d.x * cos(ang)
            o.set(base.x + d.x * out * len + sx * s * hw, base.y + up * len + sin(ang) * s * hw + abs(s) * hw * cup, base.z + d.z * out * len + sz * s * hw)
        }
        r = baseR; g = baseG; b = baseB
    }

    fun build(): Mesh = Mesh(v.copyOf(vn * STRIDE), ix.copyOf(ni))
}

/** Geometry on the CPU; uploaded lazily to a vertex array object. */
class Mesh(private var data: FloatArray?, private var index: IntArray?) {
    private var vao = 0
    val count = index!!.size
    /** min x,y,z then max x,y,z */
    val bounds = FloatArray(6).also { b ->
        val d = data!!; for (k in 0..2) { b[k] = 1e9f; b[k + 3] = -1e9f }
        var i = 0; while (i < d.size) { for (k in 0..2) { if (d[i + k] < b[k]) b[k] = d[i + k]; if (d[i + k] > b[k + 3]) b[k + 3] = d[i + k] }; i += MeshBuilder.STRIDE }
    }

    fun upload(): Mesh {
        val d = data ?: return this
        val i = index!!
        val id = IntArray(3)
        GLES30.glGenVertexArrays(1, id, 0)
        vao = id[0]
        GLES30.glBindVertexArray(vao)
        GLES30.glGenBuffers(2, id, 1)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, id[1])
        val fb = ByteBuffer.allocateDirect(d.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().put(d)
        fb.position(0)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, d.size * 4, fb, GLES30.GL_STATIC_DRAW)
        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, id[2])
        val ib = ByteBuffer.allocateDirect(i.size * 4).order(ByteOrder.nativeOrder()).asIntBuffer().put(i)
        ib.position(0)
        GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, i.size * 4, ib, GLES30.GL_STATIC_DRAW)
        val st = MeshBuilder.STRIDE * 4
        intArrayOf(3, 3, 2, 3, 3).foldIndexed(0) { k, off, n ->
            GLES30.glEnableVertexAttribArray(k)
            GLES30.glVertexAttribPointer(k, n, GLES30.GL_FLOAT, false, st, off * 4)
            off + n
        }
        GLES30.glBindVertexArray(0)
        data = null; index = null
        return this
    }

    fun draw() {
        if (vao == 0) upload()
        GLES30.glBindVertexArray(vao)
        GLES30.glDrawElements(GLES30.GL_TRIANGLES, count, GLES30.GL_UNSIGNED_INT, 0)
    }
}
