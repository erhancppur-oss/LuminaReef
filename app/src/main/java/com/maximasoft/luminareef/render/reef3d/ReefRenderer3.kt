package com.maximasoft.luminareef.render.reef3d

import android.graphics.Bitmap
import android.graphics.Color
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.os.SystemClock
import android.util.Log
import com.maximasoft.luminareef.domain.model.Anchor
import com.maximasoft.luminareef.domain.model.Catalog
import com.maximasoft.luminareef.domain.model.SwimStyle
import com.maximasoft.luminareef.render.AquaRenderer
import com.maximasoft.luminareef.render.AquaScene
import com.maximasoft.luminareef.render.DecorSim
import com.maximasoft.luminareef.render.FishSim
import com.maximasoft.luminareef.render.Geometry
import com.maximasoft.luminareef.render.ReefRenderer
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The reef as a real 3D space (OpenGL ES 3.0).
 *
 * Frame: waves -> refracted caustics -> sun shadow map -> HDR main pass (4x MSAA) -> light shafts -> bloom -> glass & grading.
 * The simulation still thinks in 2D screen units; [world] lifts a point to the depth where it lands on the same pixel,
 * so touch picking and the editor stay exact. Falls back to the 2D [AquaRenderer] if a driver refuses the shaders.
 */
class ReefRenderer3(private val scene: AquaScene) : ReefRenderer {
    @Volatile override var targetFps = 60
    @Volatile override var renderScale = 1f
    @Volatile override var captureRequest: ((Bitmap) -> Unit)? = null

    private var core: Core3? = null
    private var fallback: AquaRenderer? = null
    private val L = Lighting()
    private var width = 1; private var height = 1
    private var lastNanos = 0L; private var lastFrameMs = 0L

    // targets
    private var rtScale = 0f; private var rw = 1; private var rh = 1
    private var msFbo = 0; private val msRb = IntArray(2); private var samples = 4
    private var sceneT: Target? = null; private var depthTex = 0
    private var raysT: Target? = null; private var raysX: Target? = null; private var soft: Target? = null; private var soft2: Target? = null
    private var b1: Target? = null; private var b1x: Target? = null; private var b2: Target? = null; private var b2x: Target? = null
    private var causT: Target? = null; private var waveT: Target? = null
    private var shTex = 0; private var shFbo = 0
    private val shSize = 1024

    // static geometry
    private var gridVao = 0; private var gridCount = 0
    private var surfVao = 0; private var surfCount = 0
    private var groundMesh: Mesh? = null; private var groundFor = 0f
    private var scatter: Mesh? = null
    private var bed: Pair<Int, Int>? = null; private var bedId = ""
    private var partVao = 0; private var partVbo = 0
    private val partBuf = ByteBuffer.allocateDirect(900 * 32).order(ByteOrder.nativeOrder()).asFloatBuffer()
    private var pn = 0

    private val MIN_SCALE = 0.6f
    // adaptive resolution: weak phones get fewer pixels, never fewer frames
    private var auto = 1f; private var slow = 0f; private var settle = 3f
    private var frame = 0

    private val view = FloatArray(16); private val proj = FloatArray(16); private val model = FloatArray(16); private val tmp = FloatArray(16)
    private val blobs = FloatArray(160); private var nBlobs = 0

    private val lite get() = renderScale < 0.7f || auto < 0.62f

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        fallback = null; core = null
        sceneT = null; msFbo = 0; depthTex = 0; raysT = null; raysX = null; soft = null; soft2 = null; b1 = null; b1x = null; b2 = null; b2x = null
        groundMesh = null; scatter = null; bed = null; bedId = ""; rtScale = 0f
        try {
            core = Core3()
            createStatic()
        } catch (e: RuntimeException) {
            Log.e(Prog.TAG, "falling back to the 2D renderer", e)
            core = null
            fallback = AquaRenderer(scene).also { it.onSurfaceCreated(gl, config) }
        }
        lastNanos = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, w: Int, h: Int) {
        fallback?.let { it.onSurfaceChanged(gl, w, h); return }
        width = max(1, w); height = max(1, h)
        scene.resize(width, height)
        rtScale = 0f
    }

    private fun createStatic() {
        val c = core!!
        causT = Target(512, 512, if (c.hdr) GLES30.GL_R16F else GLES30.GL_R8, mips = true, repeat = true).also { if (!it.ok()) causT = Target(512, 512, GLES30.GL_R8, mips = true, repeat = true) }
        waveT = Target(256, 256, GLES30.GL_RGBA8, mips = true, repeat = true)
        shTex = GlTex.depth(shSize, shSize, true)
        val f = IntArray(1); GLES30.glGenFramebuffers(1, f, 0); shFbo = f[0]
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, shFbo)
        GLES30.glFramebufferTexture2D(GLES30.GL_FRAMEBUFFER, GLES30.GL_DEPTH_ATTACHMENT, GLES30.GL_TEXTURE_2D, shTex, 0)
        GLES30.glDrawBuffers(1, intArrayOf(GLES30.GL_NONE), 0); GLES30.glReadBuffer(GLES30.GL_NONE)
        grid(120, 120).let { gridVao = it.first; gridCount = it.second }
        grid(24, 40).let { surfVao = it.first; surfCount = it.second }
        val va = IntArray(1); GLES30.glGenVertexArrays(1, va, 0); partVao = va[0]
        GLES30.glBindVertexArray(partVao); GLES30.glGenBuffers(1, va, 0); partVbo = va[0]
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, partVbo); GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, 900 * 32, null, GLES30.GL_DYNAMIC_DRAW)
        GLES30.glEnableVertexAttribArray(0); GLES30.glVertexAttribPointer(0, 4, GLES30.GL_FLOAT, false, 32, 0)
        GLES30.glEnableVertexAttribArray(1); GLES30.glVertexAttribPointer(1, 4, GLES30.GL_FLOAT, false, 32, 16)
        GLES30.glBindVertexArray(0)
    }

    private fun grid(nx: Int, ny: Int): Pair<Int, Int> {
        val v = FloatArray((nx + 1) * (ny + 1) * 2); var k = 0
        for (j in 0..ny) for (i in 0..nx) { v[k++] = i / nx.toFloat(); v[k++] = j / ny.toFloat() }
        val ix = ShortArray(nx * ny * 6); k = 0
        for (j in 0 until ny) for (i in 0 until nx) { val a = j * (nx + 1) + i; val b = a + 1; val c = a + nx + 1; val d = c + 1; for (q in intArrayOf(a, c, b, b, c, d)) ix[k++] = q.toShort() }
        val id = IntArray(3); GLES30.glGenVertexArrays(1, id, 0); GLES30.glBindVertexArray(id[0]); GLES30.glGenBuffers(2, id, 1)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, id[1]); GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, v.size * 4, Core3.floats(v), GLES30.GL_STATIC_DRAW)
        GLES30.glEnableVertexAttribArray(0); GLES30.glVertexAttribPointer(0, 2, GLES30.GL_FLOAT, false, 8, 0)
        val sb = ByteBuffer.allocateDirect(ix.size * 2).order(ByteOrder.nativeOrder()).asShortBuffer().put(ix); sb.position(0)
        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, id[2]); GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, ix.size * 2, sb, GLES30.GL_STATIC_DRAW)
        GLES30.glBindVertexArray(0)
        return id[0] to ix.size
    }

    private fun drawGrid(vao: Int, n: Int) { GLES30.glBindVertexArray(vao); GLES30.glDrawElements(GLES30.GL_TRIANGLES, n, GLES30.GL_UNSIGNED_SHORT, 0) }

    // ------------------------------------------------------------------ world

    /** Seabed height; flat where the player decorates, dunes further back. */
    private fun seabed(x: Float, d: Float): Float {
        val far = ((d - 2.9f) / 3f).coerceIn(0f, 1f)
        return -0.5f + (Noise3.fbm(x * 1.1f + 9f, d * 1.1f, 2f, 3) - 0.44f) * (0.035f + 0.42f * far) + 0.10f * far
    }

    private fun buildGround(w: Float) {
        val m = MeshBuilder()
        m.surface(110, 120, false, flip = true, attr = { _, _, _ -> m.a2 = 1f }) { u, v, o ->
            val d = 1.55f + 11f * u.pow(2.1f); val x = (v * 2 - 1) * (w * 0.25f * d * 1.2f + 0.5f)
            o.set(x, seabed(x, d), -d)
        }
        groundMesh = m.build().upload()
        // pebbles, half-buried stones and distant reef walls
        val s = MeshBuilder(); val r = java.util.Random(77); s.a0 = 0f
        val tints = intArrayOf(0x8A8175, 0x6E6A66, 0xA69884, 0x7C7064, 0x94908A)
        for (i in 0 until 130) {
            val d = 2.02f + r.nextFloat().pow(1.4f) * 2.6f; val x = (r.nextFloat() * 2 - 1) * (w * 0.25f * d * 1.1f); val k = 0.006f + 0.020f * r.nextFloat().pow(3f)
            s.rock(x, seabed(x, d) + k * 0.2f, -d, k * (1f + r.nextFloat() * 0.6f), k * 0.7f, k * (0.8f + r.nextFloat() * 0.4f), 200 + i, 7, 0.3f, tints[i % 5])
        }
        val hw = w * 0.25f
        val big = arrayOf(floatArrayOf(-0.92f, 4.6f, 0.95f, 0.75f), floatArrayOf(-0.55f, 5.6f, 0.8f, 0.45f), floatArrayOf(0.98f, 4.9f, 1.0f, 0.95f), floatArrayOf(0.62f, 6.2f, 1.1f, 0.6f), floatArrayOf(0.05f, 7.4f, 1.6f, 0.5f), floatArrayOf(-1.05f, 3.7f, 0.42f, 0.3f), floatArrayOf(1.05f, 3.6f, 0.36f, 0.24f))
        for ((i, b) in big.withIndex()) { val x = b[0] * hw * b[1]; s.rock(x, seabed(x, b[1]) + b[3] * 0.15f, -b[1], b[2] * 0.75f, b[3], b[2] * 0.6f, 300 + i, 34, 0.42f, tints[i % 5]) }
        for (i in 0 until 14) { val d = 3.4f + r.nextFloat() * 3f; val x = (r.nextFloat() * 2 - 1) * hw * d; val k = 0.08f + 0.16f * r.nextFloat(); s.rock(x, seabed(x, d) + k * 0.15f, -d, k * 1.3f, k * 0.8f, k, 330 + i, 16, 0.35f, tints[i % 5]) }
        scatter = s.build().upload()
        groundFor = w
    }

    private fun fishDepth(f: FishSim, fh: Float): Float {
        if (f.sp.style == SwimStyle.BOTTOM) return 1f / (0.365f + 0.09f * f.z)
        var d = 2.15f + (1f - f.z) * 1.6f
        val lo = f.y + fh * 0.5f + 0.012f; if (lo > 0.55f) d = min(d, 1f / (lo - 0.5f))
        val hi = f.y - fh * 0.5f; if (hi < 0.45f) d = min(d, 0.905f / (0.5f - hi))
        return max(1.95f, d)
    }

    private fun decorDepth(d: DecorSim): Float =
        if (d.kind.anchor == Anchor.SURFACE) 2.02f + (1f - d.placed.z) * 0.10f else 1f / (d.placed.y - 0.5f).coerceIn(0.3f, 0.5f)

    // ------------------------------------------------------------------ frame

    override fun onDrawFrame(gl: GL10?) {
        fallback?.let { it.targetFps = targetFps; it.renderScale = renderScale; captureRequest?.let { c -> captureRequest = null; it.captureRequest = c }; it.onDrawFrame(gl); return }
        val c = core ?: return
        val fps = targetFps
        if (fps in 1..59) { val ms = 1000L / fps; val wait = ms - (SystemClock.uptimeMillis() - lastFrameMs); if (wait in 1..ms) SystemClock.sleep(wait) }
        lastFrameMs = SystemClock.uptimeMillis()
        val now = System.nanoTime(); val real = (now - lastNanos) / 1e9f; lastNanos = now
        adapt(real, if (fps in 1..59) fps else 60)
        scene.update(real.coerceIn(0f, 0.1f))
        c.bakesThisFrame = 0
        frame++
        ensureTargets()
        if (groundMesh == null || abs(groundFor - scene.w) > 0.01f) buildGround(scene.w)
        val sub = Catalog.substrateById(scene.env.substrateId)
        if (sub.id != bedId) { bed?.let { GLES30.glDeleteTextures(2, intArrayOf(it.first, it.second), 0) }; bed = c.bakeGround(sub); bedId = sub.id }
        if (frame % 600 == 0) c.dropSkins(scene.fish.mapTo(HashSet()) { "${it.sp.id}:${it.variant}" })

        light()
        prepare(c)
        waves(c)
        shadows(c)
        main(c)
        post(c)
        captureRequest?.let { cb -> captureRequest = null; cb(readPixels()) }
        val err = GLES30.glGetError()
        if (err != 0 && frame < 400) Log.w(Prog.TAG, "gl error 0x${err.toString(16)} at frame $frame")
    }

    private var calm = 0f; private var retry = 12f; private var raised = false
    private fun adapt(real: Float, fps: Int) {
        settle -= real
        if (settle > 0f || real > 0.4f) return
        slow += ((if (real > 1.35f / fps) 1f else 0f) - slow) * min(1f, real * 0.8f)
        if (slow > 0.6f && auto > MIN_SCALE) {
            if (raised) { retry = min(300f, retry * 2.5f); raised = false } // the phone cannot hold it: ask less often
            auto = max(MIN_SCALE, auto * 0.86f); slow = 0f; calm = 0f; settle = 2.5f; rtScale = 0f; Log.i(Prog.TAG, "adaptive scale $auto")
        } else if (auto < 1f) {
            // a passing hiccup must not leave the reef blurred for good
            calm = if (slow < 0.12f) calm + real else 0f
            if (calm > retry) { auto = min(1f, auto / 0.86f); raised = true; calm = 0f; slow = 0f; settle = 1.5f; rtScale = 0f; Log.i(Prog.TAG, "adaptive scale up $auto") }
        }
    }

    private fun ensureTargets() {
        val s = renderScale.coerceIn(0.4f, 1f) * auto
        if (sceneT != null && s == rtScale) return
        val c = core!!
        for (t in listOf(sceneT, raysT, raysX, soft, soft2, b1, b1x, b2, b2x)) t?.release()
        if (msFbo != 0) { GLES30.glDeleteFramebuffers(1, intArrayOf(msFbo), 0); GLES30.glDeleteRenderbuffers(2, msRb, 0); msFbo = 0 }
        if (depthTex != 0) GLES30.glDeleteTextures(1, intArrayOf(depthTex), 0)
        rtScale = s; rw = max(16, (width * s).toInt()); rh = max(16, (height * s).toInt())
        val fmt = if (c.hdr) GLES30.GL_RGBA16F else GLES30.GL_RGBA8
        sceneT = Target(rw, rh, fmt); depthTex = GlTex.depth(rw, rh, false)
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, sceneT!!.fbo)
        GLES30.glFramebufferTexture2D(GLES30.GL_FRAMEBUFFER, GLES30.GL_DEPTH_ATTACHMENT, GLES30.GL_TEXTURE_2D, depthTex, 0)
        samples = if (lite) 2 else 4
        if (samples > 0) {
            val f = IntArray(1); GLES30.glGenFramebuffers(1, f, 0); msFbo = f[0]; GLES30.glGenRenderbuffers(2, msRb, 0)
            GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, msFbo)
            GLES30.glBindRenderbuffer(GLES30.GL_RENDERBUFFER, msRb[0]); GLES30.glRenderbufferStorageMultisample(GLES30.GL_RENDERBUFFER, samples, fmt, rw, rh)
            GLES30.glFramebufferRenderbuffer(GLES30.GL_FRAMEBUFFER, GLES30.GL_COLOR_ATTACHMENT0, GLES30.GL_RENDERBUFFER, msRb[0])
            GLES30.glBindRenderbuffer(GLES30.GL_RENDERBUFFER, msRb[1]); GLES30.glRenderbufferStorageMultisample(GLES30.GL_RENDERBUFFER, samples, GLES30.GL_DEPTH_COMPONENT24, rw, rh)
            GLES30.glFramebufferRenderbuffer(GLES30.GL_FRAMEBUFFER, GLES30.GL_DEPTH_ATTACHMENT, GLES30.GL_RENDERBUFFER, msRb[1])
            if (GLES30.glCheckFramebufferStatus(GLES30.GL_FRAMEBUFFER) != GLES30.GL_FRAMEBUFFER_COMPLETE) {
                GLES30.glDeleteFramebuffers(1, intArrayOf(msFbo), 0); GLES30.glDeleteRenderbuffers(2, msRb, 0); msFbo = 0; samples = 0
            }
            while (GLES30.glGetError() != 0) Unit
        }
        val q = if (lite) 5 else 3
        raysT = Target(max(8, rw / q), max(8, rh / q), fmt); raysX = Target(max(8, rw / q), max(8, rh / q), fmt)
        soft = Target(rw / 2, rh / 2, fmt); soft2 = Target(rw / 2, rh / 2, fmt)
        b1 = Target(max(8, rw / 4), max(8, rh / 4), fmt); b1x = Target(max(8, rw / 4), max(8, rh / 4), fmt)
        b2 = Target(max(4, rw / 14), max(4, rh / 14), fmt); b2x = Target(max(4, rw / 14), max(4, rh / 14), fmt)
    }

    private fun mix(o: FloatArray, a0: Float, a1: Float, a2: Float) { o[0] = a0; o[1] = a1; o[2] = a2 }

    /** Turns the simulated time of day and weather into physical-ish light. */
    private fun light() {
        val s = scene; val n = s.night; val su = s.sunset; val day = (1f - n - su).coerceAtLeast(0f); val wet = 1f - 0.42f * s.rain
        L.time = s.time; L.night = n; L.flash = s.flash * 0.55f
        fun blend(o: FloatArray, d: FloatArray, e: FloatArray, m: FloatArray, k: Float) { for (i in 0..2) o[i] = (d[i] * day + e[i] * su + m[i] * n) * k }
        val moon = 0.55f + 0.75f * s.moon
        blend(L.sun, floatArrayOf(2.55f, 2.42f, 2.15f), floatArrayOf(2.7f, 1.40f, 0.66f), floatArrayOf(0.16f * moon, 0.30f * moon, 0.52f * moon), wet)
        blend(L.front, floatArrayOf(0.30f, 0.31f, 0.31f), floatArrayOf(0.26f, 0.19f, 0.18f), floatArrayOf(0.035f, 0.055f, 0.10f), 1f)
        blend(L.sky, floatArrayOf(1.9f, 2.5f, 2.7f), floatArrayOf(2.6f, 1.25f, 0.62f), floatArrayOf(0.05f, 0.10f, 0.20f), wet)
        val wl = floatArrayOf(day + su * 0.72f + n * 0.085f, day + su * 0.50f + n * 0.13f, day + su * 0.44f + n * 0.24f)
        for (i in 0..2) {
            val t = Core3.lin(s.waterTop[i]); val d = Core3.lin(s.waterDeep[i])
            L.top[i] = t * wl[i] * wet * 0.36f; L.deep[i] = (d * 0.72f + t * 0.015f) * wl[i] * wet
            L.sigma[i] = 0.14f + 0.40f * (1f - s.waterTop[i]).coerceIn(0f, 1f)
            L.ambUp[i] = L.top[i] * 0.70f + 0.15f * wl[i] * wet
            L.ambDn[i] = L.deep[i] * 0.8f + Core3.lin(s.subBase[i]) * 0.16f * wl[i] * wet
        }
        if (su > 0f) { L.top[0] += su * 0.13f; L.top[1] += su * 0.02f }
        val lean = -0.30f - 0.34f * su + 0.05f * sin(s.time * 0.02f)
        val l = sqrt(lean * lean + 1f + 0.09f); L.sunDir[0] = lean / l; L.sunDir[1] = 1f / l; L.sunDir[2] = 0.3f / l
        L.causK = (0.66f - 0.35f * s.rain) * (1f - 0.25f * n)

        // camera with a barely noticeable drift, so near things slide over far ones
        val cx = 0.05f * s.tiltX + 0.014f * sin(s.time * 0.11f)
        val near = 0.5f; val far = 24f
        Matrix.frustumM(proj, 0, -0.25f * s.w * near, 0.25f * s.w * near, -0.25f * near, 0.25f * near, near, far)
        Matrix.setIdentityM(view, 0); view[12] = -cx; view[8] = -cx / 2.5f
        Matrix.multiplyMM(L.vp, 0, proj, 0, view, 0)
        val cz = -3.0f; val hx = max(1.0f, s.w * 0.95f)
        Matrix.setLookAtM(tmp, 0, L.sunDir[0] * 4f, -0.1f + L.sunDir[1] * 4f, cz + L.sunDir[2] * 4f, 0f, -0.1f, cz, 0f, 0f, -1f)
        val o = FloatArray(16); Matrix.orthoM(o, 0, -hx, hx, -1.35f, 1.35f, 1f, 8f)
        Matrix.multiplyMM(L.shadowM, 0, o, 0, tmp, 0)
    }

    private fun waves(c: Core3) {
        c.flat()
        waveT!!.bind(); c.wave.use(); c.wave.f("uTime", scene.time); c.full(); waveT!!.mipmap()
        causT!!.bind(); GLES30.glClearColor(0f, 0f, 0f, 0f); GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT)
        GLES30.glEnable(GLES30.GL_BLEND); GLES30.glBlendFunc(GLES30.GL_ONE, GLES30.GL_ONE)
        c.caus.use(); c.caus.f("uTime", scene.time); c.caus.f("uDepth", 0.185f); drawGrid(gridVao, gridCount)
        GLES30.glDisable(GLES30.GL_BLEND); causT!!.mipmap()
    }

    // ------------------------------------------------------------------ objects

    private class FishItem(val f: FishSim, val mesh: Mesh, val skin: SkinTex, val m: FloatArray, val d: Float, val mode: Int)
    private class DecorItem(val d: DecorSim, val mesh: Mesh, val m: FloatArray, val k: Float, val sway: Float)
    private val fishes = ArrayList<FishItem>(); private val decors = ArrayList<DecorItem>()

    private fun prepare(c: Core3) {
        fishes.clear(); decors.clear(); nBlobs = 0
        val w = scene.w
        for (d in scene.decor) {
            val mesh = c.mesh("d:${d.kind.id}") ?: continue
            val r = Geometry.decorRect(d.kind, d.placed, w); val dist = decorDepth(d); val k = r[3] * dist / 2f
            val m = FloatArray(16); Matrix.setIdentityM(m, 0)
            val x = (r[0] - w / 2f) * dist / 2f
            val surface = d.kind.anchor == Anchor.SURFACE
            Matrix.translateM(m, 0, x, if (surface) Shaders3.SURF_Y - 0.004f else seabed(x, dist) - 0.012f * k, -dist)
            // every piece stands a little differently, like someone placed it by hand
            Matrix.rotateM(m, 0, ((d.placed.uid * 37) % 25).toInt() - 12f, 0f, 1f, 0f)
            Matrix.scaleM(m, 0, if (d.placed.flip) -k else k, k, k)
            decors.add(DecorItem(d, mesh, m, k, d.kind.sway * 0.16f))
            if (!surface && nBlobs < 40) { val b = nBlobs++ * 4; blobs[b] = x; blobs[b + 1] = -dist; blobs[b + 2] = max(0.05f, r[2] * dist / 2f * 0.5f); blobs[b + 3] = 0.62f }
        }
        for (f in scene.fish) {
            val id = f.sp.id
            val mesh = c.mesh("f:$id") ?: continue
            val sk = c.skin(f.sp, f.variant) ?: continue
            val (fw, fh) = f.dims(); val mode = when (id) { "jelly" -> 1; "seahorse" -> 2; else -> 0 }
            val dist = fishDepth(f, fh); val k = (if (mode == 0) fw else fh) * dist / 2f
            val m = FloatArray(16); Matrix.setIdentityM(m, 0)
            Matrix.translateM(m, 0, (f.x - w / 2f) * dist / 2f, (0.5f - f.y) * dist / 2f, -dist)
            if (mode != 1) {
                val fc = f.facing.coerceIn(-1f, 1f)
                val idle = 13f * sin(scene.time * 0.35f + (f.uid % 17) * 0.9f) + 9f * sin(scene.time * 0.13f + (f.uid % 7))
                Matrix.rotateM(m, 0, -(1f - fc) * 90f + idle * (0.35f + 0.65f * abs(fc)), 0f, 1f, 0f)
                Matrix.rotateM(m, 0, 4f * sin(scene.time * 0.5f + f.uid % 11), 1f, 0f, 0f)
                Matrix.rotateM(m, 0, -Math.toDegrees((f.angle * sign(fc + 1e-4f)).toDouble()).toFloat(), 0f, 0f, 1f)
            } else Matrix.rotateM(m, 0, 8f * sin(scene.time * 0.21f + f.uid % 5), 0f, 0f, 1f)
            Matrix.scaleM(m, 0, k, k, k)
            fishes.add(FishItem(f, mesh, sk, m, dist, mode))
        }
        fishes.sortByDescending { it.d }
    }

    private fun fishUniforms(p: Prog, it: FishItem) {
        val f = it.f
        p.m4("uModel", it.m); p.f("uMode", it.mode.toFloat())
        val stiff = when (f.sp.id) { "puffer" -> 0.72f; "tang", "angel", "discus", "butterfly" -> 0.5f; "mandarin", "lion" -> 0.42f; "koi", "spirit_koi", "axolotl" -> 0.12f; else -> 0.26f }
        val flap = scene.time * (if (f.sp.style == SwimStyle.HOVER) 7.5f else 4.6f) + (f.uid % 31)
        p.v4("uSwim", if (it.mode == 1) f.pulse else f.phase, (f.amp * 0.5f).coerceIn(0.012f, 0.14f), flap, stiff)
        val turn = (1f - abs(f.facing)).coerceIn(0f, 1f) * (if (f.vx > 0) -0.55f else 0.55f)
        p.v2("uTurn", turn, 0f)
    }

    private fun decorUniforms(p: Prog, it: DecorItem) { p.m4("uModel", it.m); p.v3("uSway", it.sway, it.d.phase, 0f) }

    private fun shadows(c: Core3) {
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, shFbo); GLES30.glViewport(0, 0, shSize, shSize)
        GLES30.glEnable(GLES30.GL_DEPTH_TEST); GLES30.glDepthMask(true); GLES30.glDepthFunc(GLES30.GL_LEQUAL); GLES30.glClear(GLES30.GL_DEPTH_BUFFER_BIT)
        GLES30.glEnable(GLES30.GL_POLYGON_OFFSET_FILL); GLES30.glPolygonOffset(1.5f, 3f)
        val p = c.shDecor.use(); p.m4("uVP", L.shadowM); p.f("uTime", scene.time)
        for (d in decors) { decorUniforms(p, d); d.mesh.draw() }
        val q = c.shFish.use(); q.m4("uVP", L.shadowM); q.f("uTime", scene.time)
        for (f in fishes) if (f.mode != 1) { fishUniforms(q, f); f.mesh.draw() }
        GLES30.glDisable(GLES30.GL_POLYGON_OFFSET_FILL)
    }

    private fun main(c: Core3) {
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, if (msFbo != 0) msFbo else sceneT!!.fbo); GLES30.glViewport(0, 0, rw, rh)
        GLES30.glDepthMask(true); GLES30.glClearColor(0f, 0f, 0f, 1f); GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)
        val caus = causT!!.tex
        // open water
        c.flat(); c.sky.use(); c.common(c.sky, L, caus, shTex); c.sky.v2("uHalf", scene.w * 0.25f, 0.25f); c.full()
        GLES30.glEnable(GLES30.GL_DEPTH_TEST); GLES30.glDepthMask(true); GLES30.glDepthFunc(GLES30.GL_LEQUAL)
        // ornaments and rocks
        val p = c.decor.use(); c.common(p, L, caus, shTex); p.tex("uDetail", 2, c.detail); p.tex("uDetailN", 3, c.detailN)
        val sel = scene.selectedDecor
        for (d in decors) {
            decorUniforms(p, d); p.f("uScale", d.k); p.f("uScaleF", d.k); p.f("uMoss", 0.75f); p.f("uSel", if (sel == d.d.placed.uid) 1f else 0f)
            val g = d.d.kind.glow.toInt(); p.v3("uGlow", Core3.lin(Color.red(g) / 255f), Core3.lin(Color.green(g) / 255f), Core3.lin(Color.blue(g) / 255f))
            p.f("uGlowAmt", if (d.d.kind.glow != 0L) scene.night * (0.8f + 0.2f * sin(scene.time * 1.3f + d.d.phase)) else 0f)
            d.mesh.draw()
        }
        Matrix.setIdentityM(model, 0); p.m4("uModel", model); p.v3("uSway", 0f, 0f, 0f); p.f("uScale", 1f); p.f("uMoss", 0.9f); p.f("uSel", 0f); p.f("uGlowAmt", 0f)
        scatter!!.draw()
        // seabed
        val g = c.ground.use(); c.common(g, L, caus, shTex); g.tex("uBed", 2, bed!!.first); g.tex("uBedN", 3, bed!!.second); g.tex("uDetail", 4, c.detail)
        g.i("uBlobs", nBlobs); if (nBlobs > 0) g.v4s("uBlob", nBlobs, blobs)
        groundMesh!!.draw()
        // the surface from below
        val s = c.surf.use(); c.common(s, L, caus, shTex); s.tex("uWave", 2, waveT!!.tex); s.f("uWide", scene.w * 0.25f * 1.15f); s.v3("uSandCol", scene.subBase); s.v3("uSky", L.sky)
        val rip = FloatArray(24); for (i in 0 until 6) { val d = 2.15f; rip[i * 4] = (scene.ripples[i * 4] - scene.w / 2f) * d / 2f; rip[i * 4 + 1] = scene.ripples[i * 4 + 1]; rip[i * 4 + 2] = scene.ripples[i * 4 + 2]; rip[i * 4 + 3] = -d }
        s.v4s("uRip", 6, rip); drawGrid(surfVao, surfCount)
        // fish, far to near; fins blend over what is behind them
        GLES30.glEnable(GLES30.GL_BLEND); GLES30.glBlendFuncSeparate(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA, GLES30.GL_ONE, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        var cur: Prog? = null
        for (f in fishes) {
            val q = if (f.mode == 1) c.jelly else c.fish
            if (q !== cur) { q.use(); c.common(q, L, caus, shTex); cur = q }
            GLES30.glDepthMask(f.mode != 1)
            fishUniforms(q, f)
            val sk = FishModels.skin(f.f.sp.id, f.f.variant); val gl = f.f.sp.glow.toInt()
            q.v3("uGlow", Core3.lin(Color.red(gl) / 255f), Core3.lin(Color.green(gl) / 255f), Core3.lin(Color.blue(gl) / 255f)); q.f("uGlowAmt", scene.night * f.f.sp.glowAmount * 0.75f); q.f("uAlpha", 1f)
            if (f.mode == 1) { q.rgb("uTintA", sk.back); q.rgb("uTintB", sk.p1) }
            else { q.tex("uSkin", 2, f.skin.skin); q.tex("uNorm", 3, f.skin.norm); q.tex("uFinT", 4, f.skin.fin); q.rgb("uEye", sk.eye); q.f("uBias", -0.4f); q.rgb("uTintB", sk.p1) }
            f.mesh.draw()
        }
        GLES30.glDepthMask(false)
        particles(c)
        GLES30.glDisable(GLES30.GL_BLEND)
        if (msFbo != 0) {
            GLES30.glBindFramebuffer(GLES30.GL_READ_FRAMEBUFFER, msFbo); GLES30.glBindFramebuffer(GLES30.GL_DRAW_FRAMEBUFFER, sceneT!!.fbo)
            GLES30.glBlitFramebuffer(0, 0, rw, rh, 0, 0, rw, rh, GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT, GLES30.GL_NEAREST)
            GLES30.glInvalidateFramebuffer(GLES30.GL_READ_FRAMEBUFFER, 2, intArrayOf(GLES30.GL_COLOR_ATTACHMENT0, GLES30.GL_DEPTH_ATTACHMENT), 0)
        }
    }

    // ------------------------------------------------------------------ particles

    private fun put(x: Float, y: Float, d: Float, size: Float, r: Float, g: Float, b: Float, kind: Int, a: Float) {
        if (pn >= 900) return
        partBuf.put((x - scene.w / 2f) * d / 2f).put((0.5f - y) * d / 2f).put(-d).put(size * d / 2f).put(r).put(g).put(b).put(kind + a.coerceIn(0f, 1f) * 0.98f); pn++
    }

    private fun flush(p: Prog, add: Boolean) {
        if (pn == 0) return
        partBuf.position(0); p.f("uAdd", if (add) 1f else 0f)
        if (add) GLES30.glBlendFunc(GLES30.GL_ONE, GLES30.GL_ONE) else GLES30.glBlendFuncSeparate(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA, GLES30.GL_ONE, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        GLES30.glBindVertexArray(partVao); GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, partVbo); GLES30.glBufferSubData(GLES30.GL_ARRAY_BUFFER, 0, pn * 32, partBuf)
        GLES30.glDrawArrays(GLES30.GL_POINTS, 0, pn); partBuf.clear(); pn = 0
    }

    private fun under(y: Float, d: Float) = if (y < 0.45f) min(d, 0.905f / (0.5f - y)) else if (y > 0.6f) min(d, 0.99f / (y - 0.5f)) else d

    private fun particles(c: Core3) {
        val s = scene; val n = s.night; partBuf.clear(); pn = 0
        val p = c.part.use(); c.common(p, L, causT!!.tex, shTex); p.f("uPx", rh * 2f)
        // marine snow; plankton sparks at night
        val lum = 0.10f + 0.10f * (1f - n)
        for (i in 0 until s.maxMotes) {
            val tw = 0.6f + 0.4f * sin(s.mph[i] * 3f); val d = under(s.my[i], 1.5f + (i * 0.381966f % 1f) * 2.6f)
            put(s.mx[i], s.my[i], d, 0.0035f * s.ms[i] * (1f + 0.5f * n), (L.top[0] + lum) * (1f - 0.6f * n), L.top[1] + lum * (1f + n), L.top[2] + lum * (1f + 2.2f * n), 0, (0.55f + 0.4f * n) * tw)
        }
        for (i in 0 until s.maxTrail) { val l = s.tLife[i]; if (l > 0f) put(s.tx[i], s.ty[i], 2.0f, 0.022f * (0.5f + l), 0.16f, 0.65f, 0.6f, 0, l * (0.35f + 0.65f * n)) }
        flush(p, true)
        for (i in 0 until s.maxPuff) { val l = s.pLife[i]; if (l > 0f) put(s.px[i], s.py[i], 1f / (s.py[i].coerceIn(0.82f, 0.99f) - 0.485f), 0.034f * s.pSize[i], s.subBase[0], s.subBase[1], s.subBase[2], 3, l * l * 0.42f) }
        for (i in 0 until s.maxFood) if (s.fAlive[i]) {
            val t = ((s.fy[i] - 0.05f) / 0.85f).coerceIn(0f, 1f); put(s.fx[i], s.fy[i], 2.02f + 0.46f * t, 0.012f, if (i % 3 == 0) 0.75f else 0.62f, if (i % 3 == 1) 0.42f else 0.30f, 0.12f, 2, min(1f, (40f - s.fLife[i]) / 4f))
        }
        for (i in 0 until s.maxBubbles) if (s.bAlive[i]) put(s.bx[i], s.by[i], under(s.by[i], 2.05f + (1f - s.bz[i]) * 0.9f), max(0.0034f, s.br[i] * 2.1f), 1f, 1f, 1f, 1, 1f)
        val k = s.outsideKind
        if (k == 2 || k == 3) for (i in 0 until s.maxOut / 2) { val d = 1.95f + (i * 0.618f % 1f) * 1.2f; val y = 0.5f - 0.904f / d; if (k == 2) put(s.ox[i], y, d, 0.017f * s.os[i], 1f, 0.70f, 0.82f, 2, 0.95f) else put(s.ox[i], y, d, 0.021f * s.os[i], 0.88f, 0.36f + 0.09f * (i % 4), 0.10f, 2, 0.95f) }
        if (k == 1) for (i in 0 until s.maxOut) put(s.ox[i], s.oy[i], 1.0f, 0.012f * s.os[i], L.ambUp[0] + 0.7f, L.ambUp[1] + 0.7f, L.ambUp[2] + 0.75f, 0, 0.85f * (1f - 0.6f * n))
        flush(p, false)
    }

    // ------------------------------------------------------------------ post

    private fun down(c: Core3, src: Int, sw: Int, sh: Int, dst: Target, thr: Float) { dst.bind(); val p = c.bright.use(); p.tex("uT", 0, src); p.v2("uTx", 1f / sw, 1f / sh); p.f("uThr", thr); c.full() }
    private fun blur(c: Core3, a: Target, b: Target, k: Float) {
        val p = c.blur.use()
        b.bind(); p.tex("uT", 0, a.tex); p.v2("uTx", k / a.w, 0f); c.full()
        a.bind(); p.tex("uT", 0, b.tex); p.v2("uTx", 0f, k / a.h); c.full()
    }

    private fun post(c: Core3) {
        c.flat()
        raysT!!.bind(); val r = c.rays.use(); c.common(r, L, causT!!.tex, shTex); r.tex("uDepthT", 2, depthTex); r.v2("uHalf", scene.w * 0.25f, 0.25f); r.v2("uNF", 0.5f, 24f); r.f("uSteps", if (lite) 14f else 26f)
        val sr = (0.22f + 0.80f * scene.rays) * (1f - 0.45f * (1f - scene.night - scene.sunset).coerceIn(0f, 1f)); r.v3("uSun", L.sun[0] * sr * (0.35f + L.top[0]), L.sun[1] * sr * (0.45f + L.top[1] * 0.6f), L.sun[2] * sr * (0.45f + L.top[2] * 0.6f)); c.full()
        blur(c, raysT!!, raysX!!, 1f)
        val st = sceneT!!
        down(c, st.tex, rw, rh, soft!!, 0f); down(c, soft!!.tex, soft!!.w, soft!!.h, b1!!, 0.85f); down(c, b1!!.tex, b1!!.w, b1!!.h, b2!!, 0f)
        blur(c, soft!!, soft2!!, 1f); blur(c, b1!!, b1x!!, 1f); blur(c, b2!!, b2x!!, 1f); blur(c, b2!!, b2x!!, 1.6f)
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0); GLES30.glViewport(0, 0, width, height)
        val p = c.comp.use()
        p.tex("uScene", 0, st.tex); p.tex("uSoft", 1, soft!!.tex); p.tex("uBloom1", 2, b1!!.tex); p.tex("uBloom2", 3, b2!!.tex); p.tex("uRays", 4, raysT!!.tex); p.tex("uDepthT", 5, depthTex)
        p.v2("uNF", 0.5f, 24f); p.v2("uTx", 1f / rw, 1f / rh); p.f("uTime", scene.time % 60f); p.f("uAspect", scene.w); p.f("uRain", scene.rain); p.f("uVig", 0.62f + 0.35f * scene.night); p.f("uFlash", scene.flash)
        p.f("uSunset", scene.sunset); p.f("uDim", scene.dim); p.f("uExp", (0.92f + 0.75f * scene.night) * (1f - 0.36f * (1f - scene.night - scene.sunset).coerceIn(0f, 1f) - 0.16f * scene.sunset)); p.f("uNight", scene.night); p.f("uDof", 0.75f)
        c.full()
    }

    private fun readPixels(): Bitmap {
        val buf = ByteBuffer.allocateDirect(width * height * 4).order(ByteOrder.nativeOrder())
        GLES30.glReadPixels(0, 0, width, height, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, buf)
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888); buf.position(0); bmp.copyPixelsFromBuffer(buf)
        val m = android.graphics.Matrix().apply { preScale(1f, -1f) }
        val flipped = Bitmap.createBitmap(bmp, 0, 0, width, height, m, false); bmp.recycle()
        flipped.setHasAlpha(false)
        return flipped
    }
}
