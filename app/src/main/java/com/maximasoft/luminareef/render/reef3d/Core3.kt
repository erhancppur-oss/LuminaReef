package com.maximasoft.luminareef.render.reef3d

import android.opengl.GLES30
import android.util.Log
import com.maximasoft.luminareef.domain.model.Catalog
import com.maximasoft.luminareef.domain.model.Species
import com.maximasoft.luminareef.domain.model.Substrate
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import kotlin.math.max
import kotlin.math.sqrt

/** A linked program with cached uniform locations. */
class Prog(name: String, vs: String, fs: String) {
    val id: Int = GLES30.glCreateProgram()
    private val loc = HashMap<String, Int>()

    init {
        val v = sh(name, GLES30.GL_VERTEX_SHADER, vs); val f = sh(name, GLES30.GL_FRAGMENT_SHADER, fs)
        GLES30.glAttachShader(id, v); GLES30.glAttachShader(id, f)
        GLES30.glLinkProgram(id)
        val ok = IntArray(1)
        GLES30.glGetProgramiv(id, GLES30.GL_LINK_STATUS, ok, 0)
        val log = if (ok[0] == 0) GLES30.glGetProgramInfoLog(id) else ""
        GLES30.glDeleteShader(v); GLES30.glDeleteShader(f)
        if (ok[0] == 0) { Log.e(TAG, "$name link: $log"); throw IllegalStateException("$name: $log") }
    }

    private fun sh(name: String, type: Int, src: String): Int {
        val s = GLES30.glCreateShader(type)
        GLES30.glShaderSource(s, src)
        GLES30.glCompileShader(s)
        val ok = IntArray(1)
        GLES30.glGetShaderiv(s, GLES30.GL_COMPILE_STATUS, ok, 0)
        if (ok[0] == 0) { val log = GLES30.glGetShaderInfoLog(s); Log.e(TAG, "$name compile: $log"); throw IllegalStateException("$name: $log") }
        return s
    }

    private fun l(n: String) = loc.getOrPut(n) { GLES30.glGetUniformLocation(id, n) }
    fun use(): Prog { GLES30.glUseProgram(id); return this }
    fun f(n: String, v: Float) = GLES30.glUniform1f(l(n), v)
    fun i(n: String, v: Int) = GLES30.glUniform1i(l(n), v)
    fun v2(n: String, a: Float, b: Float) = GLES30.glUniform2f(l(n), a, b)
    fun v3(n: String, a: Float, b: Float, c: Float) = GLES30.glUniform3f(l(n), a, b, c)
    fun v3(n: String, a: FloatArray) = GLES30.glUniform3fv(l(n), 1, a, 0)
    fun v4(n: String, a: Float, b: Float, c: Float, d: Float) = GLES30.glUniform4f(l(n), a, b, c, d)
    fun v4s(n: String, count: Int, a: FloatArray) = GLES30.glUniform4fv(l(n), count, a, 0)
    fun m4(n: String, m: FloatArray) = GLES30.glUniformMatrix4fv(l(n), 1, false, m, 0)
    fun rgb(n: String, c: Int) = v3(n, ((c shr 16) and 255) / 255f, ((c shr 8) and 255) / 255f, (c and 255) / 255f)
    fun tex(n: String, unit: Int, t: Int) {
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0 + unit); GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, t); i(n, unit)
    }
    companion object { const val TAG = "Reef3D" }
}

/** Colour texture plus framebuffer. */
class Target(val w: Int, val h: Int, internal: Int, mips: Boolean = false, repeat: Boolean = false, aniso: Float = 0f) {
    val tex: Int = GlTex.create(w, h, internal, mips, repeat, aniso)
    val fbo: Int

    init {
        val f = IntArray(1); GLES30.glGenFramebuffers(1, f, 0); fbo = f[0]
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, fbo)
        GLES30.glFramebufferTexture2D(GLES30.GL_FRAMEBUFFER, GLES30.GL_COLOR_ATTACHMENT0, GLES30.GL_TEXTURE_2D, tex, 0)
    }
    fun ok(): Boolean { GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, fbo); return GLES30.glCheckFramebufferStatus(GLES30.GL_FRAMEBUFFER) == GLES30.GL_FRAMEBUFFER_COMPLETE }
    fun bind() { GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, fbo); GLES30.glViewport(0, 0, w, h) }
    fun mipmap() { GLES30.glActiveTexture(GLES30.GL_TEXTURE0); GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, tex); GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D) }
    /** Keeps the texture, drops the framebuffer (used after baking). */
    fun detach(): Int { GLES30.glDeleteFramebuffers(1, intArrayOf(fbo), 0); return tex }
    fun release() { GLES30.glDeleteFramebuffers(1, intArrayOf(fbo), 0); GLES30.glDeleteTextures(1, intArrayOf(tex), 0) }
}

object GlTex {
    fun create(w: Int, h: Int, internal: Int, mips: Boolean, repeat: Boolean, aniso: Float = 0f): Int {
        val t = IntArray(1); GLES30.glGenTextures(1, t, 0)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, t[0])
        var levels = 1
        if (mips) { var s = max(w, h); while (s > 1) { s /= 2; levels++ } }
        GLES30.glTexStorage2D(GLES30.GL_TEXTURE_2D, levels, internal, w, h)
        p(GLES30.GL_TEXTURE_MIN_FILTER, if (mips) GLES30.GL_LINEAR_MIPMAP_LINEAR else GLES30.GL_LINEAR)
        p(GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        val wrap = if (repeat) GLES30.GL_REPEAT else GLES30.GL_CLAMP_TO_EDGE
        p(GLES30.GL_TEXTURE_WRAP_S, wrap); p(GLES30.GL_TEXTURE_WRAP_T, wrap)
        if (aniso > 1f) GLES30.glTexParameterf(GLES30.GL_TEXTURE_2D, 0x84FE, aniso)
        return t[0]
    }
    fun depth(w: Int, h: Int, compare: Boolean): Int {
        val t = IntArray(1); GLES30.glGenTextures(1, t, 0)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, t[0])
        GLES30.glTexStorage2D(GLES30.GL_TEXTURE_2D, 1, GLES30.GL_DEPTH_COMPONENT24, w, h)
        val f = if (compare) GLES30.GL_LINEAR else GLES30.GL_NEAREST
        p(GLES30.GL_TEXTURE_MIN_FILTER, f); p(GLES30.GL_TEXTURE_MAG_FILTER, f)
        p(GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE); p(GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)
        if (compare) { p(GLES30.GL_TEXTURE_COMPARE_MODE, GLES30.GL_COMPARE_REF_TO_TEXTURE); p(GLES30.GL_TEXTURE_COMPARE_FUNC, GLES30.GL_LEQUAL) }
        return t[0]
    }
    private fun p(k: Int, v: Int) = GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, k, v)
}

/** Everything in the light environment; filled per frame by the renderer, or once by the thumbnail studio. */
class Lighting {
    val vp = FloatArray(16); val shadowM = FloatArray(16)
    val sunDir = floatArrayOf(-0.25f, 0.92f, 0.3f)
    val sun = floatArrayOf(2.6f, 2.6f, 2.5f); val ambUp = floatArrayOf(0.5f, 0.6f, 0.65f); val ambDn = floatArrayOf(0.2f, 0.22f, 0.2f)
    val front = floatArrayOf(0.35f, 0.35f, 0.35f); val sigma = floatArrayOf(0.3f, 0.2f, 0.18f)
    val top = floatArrayOf(0.1f, 0.5f, 0.6f); val deep = floatArrayOf(0.01f, 0.08f, 0.14f); val sky = floatArrayOf(1.5f, 1.9f, 2.1f)
    var time = 0f; var night = 0f; var flash = 0f; var causK = 0.75f
}

class SkinTex(val skin: Int, val norm: Int, val fin: Int)

/** GL objects shared by the tank renderer and the thumbnail studio: programs, baked materials, meshes. One per context. */
class Core3 {
    val fish: Prog; val jelly: Prog; val decor: Prog; val ground: Prog; val sky: Prog; val surf: Prog; val part: Prog
    val shFish: Prog; val shDecor: Prog; val wave: Prog; val caus: Prog; val rays: Prog; val bright: Prog; val blur: Prog; val comp: Prog; val thumb: Prog
    private val detailP: Prog; private val groundP: Prog; private val skinP: Prog
    val detail: Int; val detailN: Int
    val hdr: Boolean
    private val aniso: Float
    private val quadVao: Int
    private val skins = HashMap<String, SkinTex>()
    private val uploaded = HashMap<String, Mesh>()
    var bakesThisFrame = 0

    init {
        val ext = GLES30.glGetString(GLES30.GL_EXTENSIONS) ?: ""
        hdr = ext.contains("EXT_color_buffer_float") || ext.contains("EXT_color_buffer_half_float")
        aniso = if (ext.contains("texture_filter_anisotropic")) 4f else 0f
        fish = Prog("fish", Shaders3.FISH_VS, Shaders3.FISH_FS); jelly = Prog("jelly", Shaders3.FISH_VS, Shaders3.JELLY_FS)
        decor = Prog("decor", Shaders3.DECOR_VS, Shaders3.DECOR_FS); ground = Prog("ground", Shaders3.GROUND_VS, Shaders3.GROUND_FS2)
        sky = Prog("sky", Shaders3.FULL_VS, Shaders3.SKY_FS); surf = Prog("surface", Shaders3.SURF_VS, Shaders3.SURF_FS)
        part = Prog("particles", Shaders3.PART_VS, Shaders3.PART_FS)
        shFish = Prog("shadowFish", Shaders3.SHADOW_FISH_VS, Shaders3.SHADOW_FS); shDecor = Prog("shadowDecor", Shaders3.SHADOW_DECOR_VS, Shaders3.SHADOW_FS)
        wave = Prog("wave", Shaders3.FULL_VS, Shaders3.WAVE_FS); caus = Prog("caustic", Shaders3.CAUSTIC_VS, Shaders3.CAUSTIC_FS)
        rays = Prog("rays", Shaders3.FULL_VS, Shaders3.RAYS_FS); bright = Prog("bright", Shaders3.FULL_VS, Shaders3.BRIGHT_FS)
        blur = Prog("blur", Shaders3.FULL_VS, Shaders3.BLUR_FS); comp = Prog("composite", Shaders3.FULL_VS, Shaders3.COMPOSITE_FS); thumb = Prog("thumb", Shaders3.FULL_VS, Shaders3.THUMB_FS)
        detailP = Prog("detail", Shaders3.FULL_VS, Shaders3.DETAIL_FS); groundP = Prog("groundBake", Shaders3.FULL_VS, Shaders3.GROUND_FS); skinP = Prog("skin", Shaders3.FULL_VS, Shaders3.SKIN_FS)

        val va = IntArray(1); GLES30.glGenVertexArrays(1, va, 0); quadVao = va[0]
        GLES30.glBindVertexArray(quadVao)
        val vb = IntArray(1); GLES30.glGenBuffers(1, vb, 0); GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vb[0])
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, 32, floats(floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f)), GLES30.GL_STATIC_DRAW)
        GLES30.glEnableVertexAttribArray(0); GLES30.glVertexAttribPointer(0, 2, GLES30.GL_FLOAT, false, 8, 0)
        GLES30.glBindVertexArray(0)
        flat()
        detail = Target(512, 512, GLES30.GL_RGBA8, mips = true, repeat = true, aniso = aniso).let { t -> t.bind(); detailP.use(); full(); t.mipmap(); t.detach() }
        detailN = Target(512, 512, GLES30.GL_RGBA8, mips = true, repeat = true, aniso = aniso).let { t -> t.bind(); Prog("detailN", Shaders3.FULL_VS, Shaders3.DETAILN_FS).use(); full(); t.mipmap(); t.detach() }
    }

    fun flat() { GLES30.glDisable(GLES30.GL_DEPTH_TEST); GLES30.glDisable(GLES30.GL_BLEND); GLES30.glDisable(GLES30.GL_CULL_FACE); GLES30.glDepthMask(false) }
    fun full() { GLES30.glBindVertexArray(quadVao); GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4) }

    /** (colour, normal) pair for the seabed. */
    fun bakeGround(s: Substrate): Pair<Int, Int> {
        flat(); groundP.use()
        groundP.f("uPat", s.pattern.toFloat()); groundP.rgb("uBase", s.base.toInt()); groundP.rgb("uAcc", s.accent.toInt())
        val r = IntArray(2)
        for (k in 0..1) { val t = Target(1024, 1024, GLES30.GL_RGBA8, mips = true, repeat = true, aniso = aniso); t.bind(); groundP.i("uPass", k); full(); t.mipmap(); r[k] = t.detach() }
        return r[0] to r[1]
    }

    /** Paints the skin of a species variant; null while this frame's bake budget is spent. */
    fun skin(sp: Species, variant: Int, force: Boolean = false): SkinTex? {
        val key = "${sp.id}:$variant"
        skins[key]?.let { return it }
        if (!force && bakesThisFrame >= 1) return null
        bakesThisFrame++
        flat()
        val s = FishModels.skin(sp.id, variant); val f = FishModels.spec(sp.id, variant)
        skinP.use()
        skinP.i("uPat", s.pat); skinP.i("uFinPat", s.finPat); skinP.rgb("uBack", s.back); skinP.rgb("uBase", s.base); skinP.rgb("uBelly", s.belly)
        skinP.rgb("uP1", s.p1); skinP.rgb("uP2", s.p2); skinP.rgb("uFin", s.fin); skinP.rgb("uEdge", s.finEdge); skinP.rgb("uTail", s.tail)
        val ratio = if (f == null) 0.4f else { val h = (f.hT + f.hB) / 2f; val w = h * f.wid; PIF * sqrt((h * h + w * w) / 2f) / f.body }
        skinP.f("uScales", s.scales); skinP.f("uRatio", ratio); skinP.f("uShine", s.shine); skinP.f("uFinA", s.finAlpha); skinP.f("uSeed", variant.toFloat())
        val out = IntArray(3)
        for (k in 0..2) {
            val t = if (k == 2) Target(512, 512, GLES30.GL_RGBA8, true, false, aniso) else Target(1024, 512, GLES30.GL_RGBA8, true, false, aniso)
            t.bind(); skinP.i("uPass", k); full(); t.mipmap(); out[k] = t.detach()
        }
        return SkinTex(out[0], out[1], out[2]).also { skins[key] = it }
    }

    fun dropSkins(keep: Set<String>) {
        val it = skins.entries.iterator()
        while (it.hasNext()) { val e = it.next(); if (e.key !in keep) { GLES30.glDeleteTextures(3, intArrayOf(e.value.skin, e.value.norm, e.value.fin), 0); it.remove() } }
    }

    /** Geometry is sculpted on a worker thread; returns null until it is ready. */
    fun mesh(key: String, wait: Boolean = false): Mesh? {
        uploaded[key]?.let { return it }
        val m = if (wait) MeshStore.make(key) else MeshStore.poll(key) ?: return null
        m.upload()
        uploaded[key] = m
        return m
    }

    fun common(p: Prog, l: Lighting, causTex: Int, shadowTex: Int) {
        p.m4("uVP", l.vp); p.m4("uShadowM", l.shadowM); p.v3("uSunDir", l.sunDir); p.v3("uSun", l.sun); p.v3("uAmbUp", l.ambUp); p.v3("uAmbDn", l.ambDn); p.v3("uFront", l.front)
        p.v3("uSigma", l.sigma); p.v3("uTop", l.top); p.v3("uDeep", l.deep); p.f("uTime", l.time); p.f("uNight", l.night); p.f("uFlash", l.flash); p.f("uCausK", l.causK)
        p.tex("uCaus", 0, causTex); p.tex("uShadow", 1, shadowTex)
    }

    companion object {
        fun floats(a: FloatArray): FloatBuffer = ByteBuffer.allocateDirect(a.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(a); position(0) }
        fun lin(c: Float) = c * c * (0.3f * c + 0.7f)
    }
}

/** Sculpts meshes off the GL thread. Keys: "f:<species>" or "d:<decor>". */
object MeshStore {
    private val pool = Executors.newFixedThreadPool(2) { r -> Thread(r, "reef-mesh").apply { priority = Thread.NORM_PRIORITY - 1; isDaemon = true } }
    private val done = ConcurrentHashMap<String, Mesh>()
    private val busy = ConcurrentHashMap.newKeySet<String>()

    fun make(key: String): Mesh = if (key.startsWith("f:")) FishModels.build(key.substring(2)) else DecorModels.build(Catalog.decorById(key.substring(2))!!)

    fun poll(key: String): Mesh? {
        done.remove(key)?.let { busy.remove(key); return it }
        if (busy.add(key)) pool.execute { runCatching { done[key] = make(key) }.onFailure { Log.e(Prog.TAG, "mesh $key", it) } }
        return null
    }
}
