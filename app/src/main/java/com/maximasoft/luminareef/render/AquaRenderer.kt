package com.maximasoft.luminareef.render

import android.graphics.Bitmap
import android.graphics.Color
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.os.SystemClock
import com.maximasoft.luminareef.domain.model.Anchor
import com.maximasoft.luminareef.domain.model.Catalog
import com.maximasoft.luminareef.domain.model.SwimStyle
import com.maximasoft.luminareef.render.art.DecorArt
import com.maximasoft.luminareef.render.art.FishArt
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Draws an [AquaScene]: background shader -> sprites (decor, fish, glow halos) -> particles,
 * all into an off-screen texture, then a composite pass adds rain on the glass, vignette and grading.
 */
class AquaRenderer(private val scene: AquaScene) : GLSurfaceView.Renderer {

    /** Frame cap; 0 = uncapped (vsync). */
    @Volatile var targetFps = 60
    /** Scene render-target scale (lower = faster). */
    @Volatile var renderScale = 1f
    /** Set to receive one screenshot of the next frame (called on the GL thread). */
    @Volatile var captureRequest: ((Bitmap) -> Unit)? = null

    private var width = 1
    private var height = 1
    private var fbo: GlUtil.Fbo? = null
    private var fboScale = 0f

    private var bgProg = 0
    private var spriteProg = 0
    private var haloProg = 0
    private var particleProg = 0
    private var compProg = 0

    private lateinit var quad: FloatBuffer
    private lateinit var grid: FloatBuffer
    private lateinit var gridIdx: ShortBuffer
    private var gridCount = 0
    private lateinit var unitQuad: FloatBuffer
    private val particles: FloatBuffer = GlUtil.floatBuffer(600 * 8)

    private val textures = HashMap<String, Int>()
    private var lastNanos = 0L
    private var lastFrameMs = 0L

    // uniform locations
    private val u = HashMap<String, Int>()
    private fun loc(prog: Int, name: String): Int = u.getOrPut("$prog/$name") { GLES20.glGetUniformLocation(prog, name) }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        u.clear()
        textures.clear()
        fbo = null
        bgProg = GlUtil.program(Shaders.FULLSCREEN_VS, Shaders.BACKGROUND_FS)
        spriteProg = GlUtil.program(Shaders.SPRITE_VS, Shaders.SPRITE_FS)
        haloProg = GlUtil.program(Shaders.HALO_VS, Shaders.HALO_FS)
        particleProg = GlUtil.program(Shaders.PARTICLE_VS, Shaders.PARTICLE_FS)
        compProg = GlUtil.program(Shaders.FULLSCREEN_VS, Shaders.COMPOSITE_FS)
        quad = GlUtil.floats(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f)
        unitQuad = GlUtil.floats(0f, 0f, 1f, 0f, 0f, 1f, 1f, 1f)
        // 16 x 8 grid for deformable sprites
        val nx = 16
        val ny = 8
        val verts = FloatArray((nx + 1) * (ny + 1) * 2)
        var k = 0
        for (j in 0..ny) for (i in 0..nx) { verts[k++] = i / nx.toFloat(); verts[k++] = j / ny.toFloat() }
        grid = GlUtil.floats(*verts)
        val idx = ShortArray(nx * ny * 6)
        k = 0
        for (j in 0 until ny) for (i in 0 until nx) {
            val a = (j * (nx + 1) + i).toShort()
            val b = (a + 1).toShort()
            val c = ((j + 1) * (nx + 1) + i).toShort()
            val d = (c + 1).toShort()
            idx[k++] = a; idx[k++] = c; idx[k++] = b
            idx[k++] = b; idx[k++] = c; idx[k++] = d
        }
        gridIdx = GlUtil.shortBuffer(idx)
        gridCount = idx.size
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        lastNanos = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, w: Int, h: Int) {
        width = max(1, w)
        height = max(1, h)
        scene.resize(width, height)
        fbo?.release()
        fbo = null
    }

    private fun ensureFbo() {
        val s = renderScale.coerceIn(0.4f, 1f)
        if (fbo == null || s != fboScale) {
            fbo?.release()
            fbo = GlUtil.Fbo(max(1, (width * s).toInt()), max(1, (height * s).toInt()))
            fboScale = s
        }
    }

    private fun texFor(key: String, make: () -> Bitmap): Int = textures.getOrPut(key) {
        val bmp = make()
        val id = GlUtil.texture(bmp)
        bmp.recycle()
        id
    }

    override fun onDrawFrame(gl: GL10?) {
        // frame pacing
        val fps = targetFps
        if (fps in 1..59) {
            val frameMs = 1000L / fps
            val now = SystemClock.uptimeMillis()
            val wait = frameMs - (now - lastFrameMs)
            if (wait in 1..frameMs) SystemClock.sleep(wait)
        }
        lastFrameMs = SystemClock.uptimeMillis()
        val nowN = System.nanoTime()
        val dt = ((nowN - lastNanos) / 1e9f).coerceIn(0f, 0.1f)
        lastNanos = nowN

        scene.update(dt)
        ensureFbo()
        val target = fbo!!

        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, target.fbo)
        GLES20.glViewport(0, 0, target.width, target.height)
        GLES20.glDisable(GLES20.GL_BLEND)
        drawBackground()
        GLES20.glEnable(GLES20.GL_BLEND)
        drawSprites()
        drawParticles()

        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
        GLES20.glViewport(0, 0, width, height)
        GLES20.glDisable(GLES20.GL_BLEND)
        drawComposite(target)
        GLES20.glEnable(GLES20.GL_BLEND)
        drawOutside()

        captureRequest?.let { cb ->
            captureRequest = null
            cb(readPixels())
        }
    }

    // ------------------------------------------------------------------ passes

    private fun drawBackground() {
        val p = bgProg
        GLES20.glUseProgram(p)
        GLES20.glUniform1f(loc(p, "uTime"), scene.time)
        GLES20.glUniform1f(loc(p, "uAspect"), scene.w)
        GLES20.glUniform3fv(loc(p, "uTop"), 1, scene.waterTop, 0)
        GLES20.glUniform3fv(loc(p, "uDeep"), 1, scene.waterDeep, 0)
        GLES20.glUniform3f(loc(p, "uAmbient"), scene.ambR, scene.ambG, scene.ambB)
        GLES20.glUniform1f(loc(p, "uLight"), scene.light)
        GLES20.glUniform1f(loc(p, "uSunset"), scene.sunset)
        GLES20.glUniform1f(loc(p, "uNight"), scene.night)
        GLES20.glUniform1f(loc(p, "uRays"), scene.rays)
        GLES20.glUniform1f(loc(p, "uFlash"), scene.flash)
        GLES20.glUniform3fv(loc(p, "uSubBase"), 1, scene.subBase, 0)
        GLES20.glUniform3fv(loc(p, "uSubAccent"), 1, scene.subAccent, 0)
        GLES20.glUniform1f(loc(p, "uSubPattern"), scene.subPattern)
        GLES20.glUniform2f(loc(p, "uPar"), scene.tiltX, 0f)
        GLES20.glUniform4fv(loc(p, "uRipples"), 6, scene.ripples, 0)
        drawFullscreen(p)
    }

    private fun drawFullscreen(p: Int) {
        val a = GLES20.glGetAttribLocation(p, "aPos")
        GLES20.glEnableVertexAttribArray(a)
        quad.position(0)
        GLES20.glVertexAttribPointer(a, 2, GLES20.GL_FLOAT, false, 0, quad)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        GLES20.glDisableVertexAttribArray(a)
    }

    private class Item(var z: Float, var fish: FishSim?, var decor: DecorSim?)
    private val items = ArrayList<Item>(128)

    private fun drawSprites() {
        items.clear()
        for (d in scene.decor) items.add(Item(d.placed.z, null, d))
        for (f in scene.fish) items.add(Item(f.z, f, null))
        items.sortBy { it.z }

        drawShadows()

        val glowK = scene.night
        // glow halos behind glowing things at night (additive)
        if (glowK > 0.05f) {
            GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE)
            val p = haloProg
            GLES20.glUseProgram(p)
            GLES20.glUniform2f(loc(p, "uWorld"), scene.w, 1f)
            bindUnitQuad(p)
            for (f in scene.fish) {
                val (fw, fh) = f.dims()
                val g = f.sp.glow.toInt()
                val s = max(fw, fh) * 1.6f
                GLES20.glUniform2f(loc(p, "uCenter"), f.x + parallax(f.z), f.y)
                GLES20.glUniform2f(loc(p, "uSize"), s, s * 0.75f)
                GLES20.glUniform3f(loc(p, "uColor"), Color.red(g) / 255f, Color.green(g) / 255f, Color.blue(g) / 255f)
                GLES20.glUniform1f(loc(p, "uAlpha"), glowK * f.sp.glowAmount * 0.42f * (0.85f + 0.15f * sin(scene.time * 2f + f.phase * 0.1f)))
                GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
            }
            for (d in scene.decor) {
                if (d.kind.glow == 0L) continue
                val r = Geometry.decorRect(d.kind, d.placed, scene.w)
                val g = d.kind.glow.toInt()
                GLES20.glUniform2f(loc(p, "uCenter"), r[0] + parallax(d.placed.z), r[1])
                GLES20.glUniform2f(loc(p, "uSize"), r[2] * 1.5f, r[3] * 1.3f)
                GLES20.glUniform3f(loc(p, "uColor"), Color.red(g) / 255f, Color.green(g) / 255f, Color.blue(g) / 255f)
                GLES20.glUniform1f(loc(p, "uAlpha"), glowK * 0.35f * (0.8f + 0.2f * sin(scene.time * 1.3f + d.phase)))
                GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
            }
            GLES20.glDisableVertexAttribArray(GLES20.glGetAttribLocation(p, "aUv"))
        }

        GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        val p = spriteProg
        GLES20.glUseProgram(p)
        GLES20.glUniform2f(loc(p, "uWorld"), scene.w, 1f)
        GLES20.glUniform1f(loc(p, "uTime"), scene.time)
        GLES20.glUniform3f(loc(p, "uAmbient"), scene.ambR, scene.ambG, scene.ambB)
        GLES20.glUniform1f(loc(p, "uFlash"), scene.flash)
        GLES20.glUniform1i(loc(p, "uTex"), 0)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        val fogR = scene.waterDeep[0] * 0.5f + scene.waterTop[0] * 0.5f
        val fogG = scene.waterDeep[1] * 0.5f + scene.waterTop[1] * 0.5f
        val fogB = scene.waterDeep[2] * 0.5f + scene.waterTop[2] * 0.5f
        GLES20.glUniform3f(loc(p, "uFogColor"), fogR * scene.ambR, fogG * scene.ambG, fogB * scene.ambB)
        val caus = 0.55f * scene.light * (1f - scene.rain * 0.5f)
        GLES20.glUniform1f(loc(p, "uCaus"), caus)
        GLES20.glUniform1f(loc(p, "uAbsorb"), 1f - scene.night * 0.5f)

        val aUv = GLES20.glGetAttribLocation(p, "aUv")
        GLES20.glEnableVertexAttribArray(aUv)
        grid.position(0)
        GLES20.glVertexAttribPointer(aUv, 2, GLES20.GL_FLOAT, false, 0, grid)

        for (it in items) {
            val f = it.fish
            if (f != null) drawFish(p, f) else drawDecor(p, it.decor!!)
        }
        GLES20.glDisableVertexAttribArray(aUv)
    }

    /**
     * Soft shadows: fish cast a blurred patch on the sand (larger and fainter the higher they swim),
     * and every floor ornament gets a contact shadow so it sits in the substrate.
     * Multiplicative blend: dest *= (1 - shadow).
     */
    private fun drawShadows() {
        val strength = (0.42f * (0.35f + 0.65f * scene.light) * (1f - scene.rain * 0.35f)).coerceIn(0f, 0.5f)
        if (strength < 0.02f) return
        GLES20.glBlendFunc(GLES20.GL_ZERO, GLES20.GL_ONE_MINUS_SRC_COLOR)
        val p = haloProg
        GLES20.glUseProgram(p)
        GLES20.glUniform2f(loc(p, "uWorld"), scene.w, 1f)
        bindUnitQuad(p)
        GLES20.glUniform3f(loc(p, "uColor"), 1f, 1f, 1f)
        for (d in scene.decor) {
            if (d.kind.anchor == Anchor.SURFACE) continue
            val r = Geometry.decorRect(d.kind, d.placed, scene.w)
            GLES20.glUniform2f(loc(p, "uCenter"), r[0] + parallax(d.placed.z), r[1] + r[3] * 0.48f)
            GLES20.glUniform2f(loc(p, "uSize"), r[2] * 1.15f, max(0.025f, r[3] * 0.16f))
            GLES20.glUniform1f(loc(p, "uAlpha"), strength * 1.1f)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        }
        val sunX = 0.06f + scene.sunset * 0.05f
        for (f in scene.fish) {
            val (fw, fh) = f.dims()
            val floorY = 0.865f + f.z * 0.09f
            val height = (floorY - f.y).coerceAtLeast(0f)
            val spread = 1f + height * 2.6f
            val a = strength * (1f - height * 0.8f).coerceIn(0.22f, 1f) * (if (f.sp.style == SwimStyle.DRIFT) 0.5f else 1f)
            GLES20.glUniform2f(loc(p, "uCenter"), f.x + parallax(f.z) + height * sunX, floorY)
            GLES20.glUniform2f(loc(p, "uSize"), fw * 0.95f * spread, max(0.018f, fh * 0.35f) * (0.6f + 0.4f * spread))
            GLES20.glUniform1f(loc(p, "uAlpha"), a)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        }
        GLES20.glDisableVertexAttribArray(GLES20.glGetAttribLocation(p, "aUv"))
        GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE_MINUS_SRC_ALPHA)
    }

    private fun parallax(z: Float) = scene.tiltX * (z - 0.5f) * 0.025f

    private fun drawFish(p: Int, f: FishSim) {
        val tex = texFor("f:${f.sp.id}:${f.variant}") { FishArt.bitmap(f.sp.id, f.variant) }
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tex)
        val (fw, fh) = f.dims()
        val mode = when (f.sp.style) {
            SwimStyle.DRIFT -> 3f
            SwimStyle.VERTICAL -> 0f
            else -> 1f
        }
        GLES20.glUniform2f(loc(p, "uCenter"), f.x + parallax(f.z), f.y)
        // facing flips the sprite through zero width: reads as the fish turning around
        val face = if (mode == 3f) 1f else f.facing
        GLES20.glUniform2f(loc(p, "uSize"), fw * (if (kotlin.math.abs(face) < 0.08f) 0.08f * kotlin.math.sign(face + 0.0001f) else face), fh)
        GLES20.glUniform1f(loc(p, "uAngle"), f.angle)
        GLES20.glUniform1f(loc(p, "uMode"), mode)
        GLES20.glUniform1f(loc(p, "uPhase"), if (mode == 3f) f.pulse else f.phase)
        GLES20.glUniform1f(loc(p, "uAmp"), f.amp)
        GLES20.glUniform1f(loc(p, "uTailBase"), f.tailBase)
        GLES20.glUniform1f(loc(p, "uFog"), (1f - f.z) * 0.5f)
        val g = f.sp.glow.toInt()
        GLES20.glUniform3f(loc(p, "uGlow"), Color.red(g) / 255f, Color.green(g) / 255f, Color.blue(g) / 255f)
        GLES20.glUniform1f(loc(p, "uGlowAmt"), scene.night * f.sp.glowAmount * 0.45f)
        GLES20.glUniform1f(loc(p, "uAlpha"), 1f)
        GLES20.glUniform1f(loc(p, "uHighlight"), 0f)
        gridIdx.position(0)
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, gridCount, GLES20.GL_UNSIGNED_SHORT, gridIdx)
    }

    private fun drawDecor(p: Int, d: DecorSim) {
        val tex = texFor("d:${d.kind.id}") { DecorArt.bitmap(d.kind) }
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tex)
        val r = Geometry.decorRect(d.kind, d.placed, scene.w)
        GLES20.glUniform2f(loc(p, "uCenter"), r[0] + parallax(d.placed.z), r[1])
        GLES20.glUniform2f(loc(p, "uSize"), r[2] * (if (d.placed.flip) -1f else 1f), r[3])
        GLES20.glUniform1f(loc(p, "uAngle"), 0f)
        val mode = when {
            d.kind.sway <= 0f -> 0f
            d.kind.anchor == Anchor.SURFACE -> 4f
            else -> 2f
        }
        GLES20.glUniform1f(loc(p, "uMode"), mode)
        GLES20.glUniform1f(loc(p, "uPhase"), d.phase)
        GLES20.glUniform1f(loc(p, "uAmp"), d.kind.sway * 0.12f / max(0.3f, d.kind.aspect))
        GLES20.glUniform1f(loc(p, "uTailBase"), 0f)
        GLES20.glUniform1f(loc(p, "uFog"), (1f - d.placed.z) * 0.38f)
        val g = d.kind.glow.toInt()
        GLES20.glUniform3f(loc(p, "uGlow"), Color.red(g) / 255f, Color.green(g) / 255f, Color.blue(g) / 255f)
        GLES20.glUniform1f(loc(p, "uGlowAmt"), if (d.kind.glow != 0L) scene.night * 0.35f else 0f)
        GLES20.glUniform1f(loc(p, "uAlpha"), 1f)
        GLES20.glUniform1f(loc(p, "uHighlight"), if (scene.selectedDecor == d.placed.uid) 1f else 0f)
        gridIdx.position(0)
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, gridCount, GLES20.GL_UNSIGNED_SHORT, gridIdx)
    }

    private fun bindUnitQuad(p: Int) {
        val a = GLES20.glGetAttribLocation(p, "aUv")
        GLES20.glEnableVertexAttribArray(a)
        unitQuad.position(0)
        GLES20.glVertexAttribPointer(a, 2, GLES20.GL_FLOAT, false, 0, unitQuad)
    }

    private var pCount = 0
    private fun put(x: Float, y: Float, sizePx: Float, a: Float, r: Float, g: Float, b: Float, kind: Float) {
        if (pCount >= 600) return
        particles.put(x); particles.put(y); particles.put(sizePx); particles.put(a)
        particles.put(r); particles.put(g); particles.put(b); particles.put(kind)
        pCount++
    }

    private fun flushParticles(blendAdd: Boolean) {
        if (pCount == 0) return
        val p = particleProg
        GLES20.glUseProgram(p)
        GLES20.glUniform2f(loc(p, "uWorld"), scene.w, 1f)
        GLES20.glBlendFunc(GLES20.GL_ONE, if (blendAdd) GLES20.GL_ONE else GLES20.GL_ONE_MINUS_SRC_ALPHA)
        val aP = GLES20.glGetAttribLocation(p, "aP")
        val aC = GLES20.glGetAttribLocation(p, "aC")
        particles.position(0)
        GLES20.glEnableVertexAttribArray(aP)
        GLES20.glVertexAttribPointer(aP, 4, GLES20.GL_FLOAT, false, 32, particles)
        particles.position(4)
        GLES20.glEnableVertexAttribArray(aC)
        GLES20.glVertexAttribPointer(aC, 4, GLES20.GL_FLOAT, false, 32, particles)
        GLES20.glDrawArrays(GLES20.GL_POINTS, 0, pCount)
        GLES20.glDisableVertexAttribArray(aP)
        GLES20.glDisableVertexAttribArray(aC)
        particles.clear()
        pCount = 0
        GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE_MINUS_SRC_ALPHA)
    }

    private fun drawParticles() {
        val pxPerUnit = (fbo?.height ?: height).toFloat()
        val night = scene.night
        particles.clear()
        pCount = 0
        // motes / marine snow (glowing plankton at night)
        for (i in 0 until scene.maxMotes) {
            val tw = 0.6f + 0.4f * sin(scene.mph[i] * 3f)
            val s = scene.ms[i] * pxPerUnit / 900f * (1f + night * 1.5f)
            val r = 0.85f - night * 0.55f
            val g = 0.92f - night * 0.05f
            val b = 1f
            put(scene.mx[i], scene.my[i], s * 3f, (0.35f + night * 0.65f) * tw * scene.dim, r, g, b, 0f)
        }
        // touch trail
        for (i in 0 until scene.maxTrail) {
            val l = scene.tLife[i]
            if (l <= 0f) continue
            put(scene.tx[i], scene.ty[i], pxPerUnit * 0.02f * (0.5f + l), l * (0.4f + night * 0.8f), 0.5f, 1f, 0.95f, 0f)
        }
        flushParticles(true)
        // sand puffs, tinted like the substrate
        for (i in 0 until scene.maxPuff) {
            val l = scene.pLife[i]
            if (l <= 0f) continue
            put(scene.px[i], scene.py[i], pxPerUnit * 0.03f * scene.pSize[i], l * l * 0.35f,
                scene.subBase[0] * scene.ambR * 0.85f, scene.subBase[1] * scene.ambG * 0.85f, scene.subBase[2] * scene.ambB * 0.85f, 3f)
        }
        // bubbles
        for (i in 0 until scene.maxBubbles) {
            if (!scene.bAlive[i]) continue
            val s = scene.br[i] * 2f * pxPerUnit * (0.7f + 0.3f * scene.bz[i])
            put(scene.bx[i] + parallax(scene.bz[i]), scene.by[i], max(2f, s), 0.9f, 0.85f + night * 0.1f, 0.95f, 1f, 1f)
        }
        // food
        for (i in 0 until scene.maxFood) {
            if (!scene.fAlive[i]) continue
            val fade = min(1f, (40f - scene.fLife[i]) / 4f)
            put(scene.fx[i], scene.fy[i], pxPerUnit * 0.011f, fade, 0.72f * scene.ambR, 0.45f * scene.ambG, 0.25f * scene.ambB, 2f)
        }
        // floating petals / leaves on the surface
        val k = scene.outsideKind
        if (k == 2 || k == 3) {
            for (i in 0 until scene.maxOut / 2) {
                val (r, g, b) = if (k == 2) Triple(1f, 0.72f, 0.85f) else Triple(0.95f, 0.5f + 0.3f * (i % 3) / 3f, 0.15f)
                put(scene.ox[i], scene.oy[i], pxPerUnit * 0.012f * scene.os[i], 0.95f, r * scene.ambR, g * scene.ambG, b * scene.ambB, 2f)
            }
        }
        flushParticles(false)
    }

    private fun drawComposite(t: GlUtil.Fbo) {
        val p = compProg
        GLES20.glUseProgram(p)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, t.tex)
        GLES20.glUniform1i(loc(p, "uScene"), 0)
        GLES20.glUniform1f(loc(p, "uTime"), scene.time)
        GLES20.glUniform1f(loc(p, "uAspect"), scene.w)
        GLES20.glUniform1f(loc(p, "uRain"), scene.rain)
        GLES20.glUniform1f(loc(p, "uVignette"), 0.55f + scene.night * 0.5f)
        GLES20.glUniform1f(loc(p, "uFlash"), scene.flash)
        GLES20.glUniform1f(loc(p, "uSunset"), scene.sunset)
        GLES20.glUniform1f(loc(p, "uDim"), scene.dim)
        drawFullscreen(p)
    }

    /** Snow falls in front of the glass. */
    private fun drawOutside() {
        if (scene.outsideKind != 1) return
        particles.clear()
        pCount = 0
        val px = height.toFloat()
        for (i in 0 until scene.maxOut) {
            put(scene.ox[i], scene.oy[i], px * 0.012f * scene.os[i], 0.85f * scene.dim, 1f, 1f, 1f, 3f)
        }
        flushParticles(false)
    }

    private fun readPixels(): Bitmap {
        val buf = ByteBuffer.allocateDirect(width * height * 4).order(ByteOrder.nativeOrder())
        GLES20.glReadPixels(0, 0, width, height, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, buf)
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        buf.position(0)
        bmp.copyPixelsFromBuffer(buf)
        val m = android.graphics.Matrix().apply { preScale(1f, -1f) }
        val flipped = Bitmap.createBitmap(bmp, 0, 0, width, height, m, false)
        bmp.recycle()
        return flipped
    }

    @Suppress("unused")
    private val catalogRef = Catalog
}
