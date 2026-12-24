package com.maximasoft.luminareef.render.reef3d

import android.graphics.Bitmap
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLES30
import android.opengl.Matrix
import android.util.Log
import com.maximasoft.luminareef.domain.model.Catalog
import com.maximasoft.luminareef.domain.model.SwimStyle
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import kotlin.math.max

/**
 * Small off-screen photo studio: portraits of the real 3D models for menus.
 * Owns a private GL context on one worker thread; the context is freed after a short idle time.
 */
object ThumbStudio {
    private val pool = ThreadPoolExecutor(1, 1, 15, TimeUnit.SECONDS, LinkedBlockingQueue()) { r ->
        Thread({ try { r.run() } finally { close() } }, "reef-studio").apply { priority = Thread.NORM_PRIORITY - 1; isDaemon = true }
    }.apply { allowCoreThreadTimeOut(true) }
    private val dispatcher = pool.asCoroutineDispatcher()

    private var dpy: EGLDisplay = EGL14.EGL_NO_DISPLAY; private var ctx: EGLContext = EGL14.EGL_NO_CONTEXT; private var srf: EGLSurface = EGL14.EGL_NO_SURFACE
    private var core: Core3? = null
    private var white = 0; private var shadow = 0
    @Volatile private var broken = false

    suspend fun render(id: String, variant: Int, px: Int, turn: Float? = null): Bitmap? = if (broken) null else withContext(dispatcher) {
        runCatching { open(); shoot(id, variant, px, turn) }.onFailure { Log.e(Prog.TAG, "studio", it); broken = true; close() }.getOrNull()
    }

    private fun open() {
        if (core != null) return
        dpy = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        EGL14.eglInitialize(dpy, IntArray(1), 0, IntArray(1), 0)
        val cfg = arrayOfNulls<EGLConfig>(1)
        EGL14.eglChooseConfig(dpy, intArrayOf(EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8, EGL14.EGL_BLUE_SIZE, 8, EGL14.EGL_ALPHA_SIZE, 8, EGL14.EGL_RENDERABLE_TYPE, 0x40, EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT, EGL14.EGL_NONE), 0, cfg, 0, 1, IntArray(1), 0)
        ctx = EGL14.eglCreateContext(dpy, cfg[0], EGL14.EGL_NO_CONTEXT, intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 3, EGL14.EGL_NONE), 0)
        srf = EGL14.eglCreatePbufferSurface(dpy, cfg[0], intArrayOf(EGL14.EGL_WIDTH, 16, EGL14.EGL_HEIGHT, 16, EGL14.EGL_NONE), 0)
        check(EGL14.eglMakeCurrent(dpy, srf, srf, ctx)) { "eglMakeCurrent" }
        core = Core3()
        // neutral light: caustic average, nothing in shadow
        white = Target(4, 4, GLES30.GL_RGBA8, repeat = true).let { it.bind(); GLES30.glClearColor(0.17f, 0.17f, 0.17f, 1f); GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT); it.detach() }
        shadow = GlTex.depth(4, 4, true)
        val f = IntArray(1); GLES30.glGenFramebuffers(1, f, 0); GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, f[0])
        GLES30.glFramebufferTexture2D(GLES30.GL_FRAMEBUFFER, GLES30.GL_DEPTH_ATTACHMENT, GLES30.GL_TEXTURE_2D, shadow, 0)
        GLES30.glDrawBuffers(1, intArrayOf(GLES30.GL_NONE), 0); GLES30.glReadBuffer(GLES30.GL_NONE); GLES30.glDepthMask(true); GLES30.glClearDepthf(1f); GLES30.glClear(GLES30.GL_DEPTH_BUFFER_BIT)
        GLES30.glDeleteFramebuffers(1, f, 0)
    }

    private fun close() {
        if (dpy != EGL14.EGL_NO_DISPLAY) {
            EGL14.eglMakeCurrent(dpy, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
            if (srf != EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(dpy, srf)
            if (ctx != EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(dpy, ctx)
        }
        dpy = EGL14.EGL_NO_DISPLAY; ctx = EGL14.EGL_NO_CONTEXT; srf = EGL14.EGL_NO_SURFACE; core = null
    }

    private fun shoot(id: String, variant: Int, px: Int, turn: Float?): Bitmap? {
        val c = core!!
        val sp = Catalog.speciesById(id); val dk = Catalog.decorById(id)
        val mesh = c.mesh(if (sp != null) "f:$id" else "d:$id", wait = true)!!
        val sk = sp?.let { c.skin(it, variant, force = true)!! }
        val fmt = if (c.hdr) GLES30.GL_RGBA16F else GLES30.GL_RGBA8
        val hi = Target(px * 2, px * 2, fmt); val rb = IntArray(1)
        GLES30.glGenRenderbuffers(1, rb, 0); GLES30.glBindRenderbuffer(GLES30.GL_RENDERBUFFER, rb[0]); GLES30.glRenderbufferStorage(GLES30.GL_RENDERBUFFER, GLES30.GL_DEPTH_COMPONENT24, px * 2, px * 2)
        hi.bind(); GLES30.glFramebufferRenderbuffer(GLES30.GL_FRAMEBUFFER, GLES30.GL_DEPTH_ATTACHMENT, GLES30.GL_RENDERBUFFER, rb[0])
        GLES30.glEnable(GLES30.GL_DEPTH_TEST); GLES30.glDepthFunc(GLES30.GL_LEQUAL); GLES30.glDepthMask(true); GLES30.glClearColor(0f, 0f, 0f, 0f); GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)
        GLES30.glEnable(GLES30.GL_BLEND); GLES30.glBlendFuncSeparate(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA, GLES30.GL_ONE, GLES30.GL_ONE_MINUS_SRC_ALPHA)

        val l = Lighting()
        l.sun[0] = 2.3f; l.sun[1] = 2.25f; l.sun[2] = 2.1f; l.front.fill(0.55f); l.ambUp.fill(0.42f); l.ambDn.fill(0.22f); l.causK = 1f; l.sigma.fill(0.05f)
        Matrix.setIdentityM(l.shadowM, 0)
        // fit the model (after its turn) into the frame
        val b = mesh.bounds; val yaw = turn ?: if (sp != null) (if (id == "jelly") 0f else 16f) else -18f; val pitch = if (dk != null) 9f else 0f
        val low = if (dk != null && b[1] < -0.75f) -0.75f else b[1]
        val cx = (b[0] + b[3]) / 2; val cy = (low + b[4]) / 2
        val rot = FloatArray(16); Matrix.setIdentityM(rot, 0); Matrix.rotateM(rot, 0, pitch, 1f, 0f, 0f); Matrix.rotateM(rot, 0, yaw, 0f, 1f, 0f)
        var hx = 0f; var hy = 0f; val v = FloatArray(4)
        for (i in 0..7) { Matrix.multiplyMV(v, 0, rot, 0, floatArrayOf((if (i and 1 == 0) b[0] else b[3]) - cx, (if (i and 2 == 0) low else b[4]) - cy, if (i and 4 == 0) b[2] else b[5], 1f), 0); hx = max(hx, kotlin.math.abs(v[0])); hy = max(hy, kotlin.math.abs(v[1])) }
        val s = 0.25f / max(hx, hy); val dist = 1.7f
        val m = FloatArray(16); Matrix.setIdentityM(m, 0); Matrix.translateM(m, 0, 0f, 0f, -dist); Matrix.multiplyMM(l.vp, 0, m, 0, rot, 0); Matrix.scaleM(l.vp, 0, s, s, s); Matrix.translateM(m, 0, l.vp, 0, -cx, -cy, 0f)
        val h = 0.25f / dist * 0.5f * 1.06f; Matrix.frustumM(l.vp, 0, -h, h, -h, h, 0.5f, 5f)

        if (sp != null) {
            val jelly = id == "jelly"; val q = if (jelly) c.jelly.use() else c.fish.use(); val k = FishModels.skin(id, variant)
            c.common(q, l, white, shadow); q.m4("uModel", m); q.f("uMode", if (jelly) 1f else if (sp.style == SwimStyle.VERTICAL) 2f else 0f); q.v4("uSwim", 2.2f, 0.035f, 1f, 0.3f); q.v2("uTurn", 0f, 0f)
            q.v3("uGlow", 0f, 0f, 0f); q.f("uGlowAmt", 0f); q.f("uAlpha", 1f); q.f("uBias", -0.5f)
            if (jelly) { q.rgb("uTintA", k.back); q.rgb("uTintB", k.p1); GLES30.glDepthMask(false) }
            else { q.tex("uSkin", 2, sk!!.skin); q.tex("uNorm", 3, sk.norm); q.tex("uFinT", 4, sk.fin); q.rgb("uEye", k.eye); q.rgb("uTintB", k.p1) }
        } else {
            val p = c.decor.use(); c.common(p, l, white, shadow); p.tex("uDetail", 2, c.detail); p.tex("uDetailN", 3, c.detailN)
            p.m4("uModel", m); p.v3("uSway", 0.02f, 0f, 0f); p.f("uScale", dk!!.height * 1.25f); p.f("uScaleF", 1f); p.f("uMoss", 0.6f); p.f("uSel", 0f); p.f("uGlowAmt", 0f)
        }
        mesh.draw()
        GLES30.glDepthMask(true)
        val out = Target(px, px, GLES30.GL_RGBA8); out.bind(); c.flat(); val t = c.thumb.use(); t.tex("uT", 0, hi.tex); c.full()
        val buf = ByteBuffer.allocateDirect(px * px * 4).order(ByteOrder.nativeOrder()); GLES30.glReadPixels(0, 0, px, px, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, buf)
        hi.release(); out.release(); GLES30.glDeleteRenderbuffers(1, rb, 0)
        val raw = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888); raw.copyPixelsFromBuffer(buf)
        val bmp = Bitmap.createBitmap(raw, 0, 0, px, px, android.graphics.Matrix().apply { preScale(1f, -1f) }, false)
        if (bmp != raw) raw.recycle()
        return bmp
    }
}
