package com.maximasoft.luminareef.render.art

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import kotlin.math.cos
import kotlin.math.sin

/** Small painting toolkit shared by fish and decor art. All art is painted in logical units. */
object ArtKit {

    /** Creates a bitmap and a canvas scaled so that the logical size is [lw] x [lh]. */
    fun canvas(bw: Int, bh: Int, lw: Float, lh: Float): Pair<Bitmap, Canvas> {
        val bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.scale(bw / lw, bh / lh)
        return bmp to c
    }

    fun fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; style = Paint.Style.FILL }

    fun stroke(color: Int, width: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.STROKE
        strokeWidth = width
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    fun linear(x0: Float, y0: Float, x1: Float, y1: Float, colors: IntArray, pos: FloatArray? = null) =
        Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = LinearGradient(x0, y0, x1, y1, colors, pos, Shader.TileMode.CLAMP) }

    fun radial(cx: Float, cy: Float, r: Float, colors: IntArray, pos: FloatArray? = null) =
        Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = RadialGradient(cx, cy, r.coerceAtLeast(0.5f), colors, pos, Shader.TileMode.CLAMP) }

    fun alpha(color: Int, a: Int) = Color.argb(a.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))

    fun mix(a: Int, b: Int, t: Float): Int {
        val u = t.coerceIn(0f, 1f)
        return Color.argb(
            (Color.alpha(a) + (Color.alpha(b) - Color.alpha(a)) * u).toInt(),
            (Color.red(a) + (Color.red(b) - Color.red(a)) * u).toInt(),
            (Color.green(a) + (Color.green(b) - Color.green(a)) * u).toInt(),
            (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * u).toInt(),
        )
    }

    fun darker(c: Int, f: Float) = mix(c, Color.BLACK, f).let { alpha(it, Color.alpha(c)) }
    fun lighter(c: Int, f: Float) = mix(c, Color.WHITE, f).let { alpha(it, Color.alpha(c)) }

    fun hsv(h: Float, s: Float, v: Float, a: Int = 255) = Color.HSVToColor(a, floatArrayOf(((h % 360f) + 360f) % 360f, s, v))

    /** Irregular blob path (rocks, patches, moss). */
    fun blob(cx: Float, cy: Float, rx: Float, ry: Float, rnd: java.util.Random, bumps: Int = 9, jitter: Float = 0.18f): Path {
        val p = Path()
        val n = bumps
        val radii = FloatArray(n) { 1f + (rnd.nextFloat() - 0.5f) * 2f * jitter }
        fun pt(i: Int): Pair<Float, Float> {
            val a = (i.toFloat() / n) * 2f * Math.PI.toFloat()
            val r = radii[((i % n) + n) % n]
            return (cx + cos(a) * rx * r) to (cy + sin(a) * ry * r)
        }
        val (sx, sy) = pt(0)
        val (ex, ey) = pt(1)
        p.moveTo((sx + ex) / 2, (sy + ey) / 2)
        for (i in 1..n) {
            val (x1, y1) = pt(i)
            val (x2, y2) = pt(i + 1)
            p.quadTo(x1, y1, (x1 + x2) / 2, (y1 + y2) / 2)
        }
        p.close()
        return p
    }

    /** Fine speckle texture inside the current clip. */
    fun speckle(c: Canvas, x0: Float, y0: Float, x1: Float, y1: Float, n: Int, color: Int, rMin: Float, rMax: Float, rnd: java.util.Random) {
        val p = fill(color)
        repeat(n) {
            val x = x0 + rnd.nextFloat() * (x1 - x0)
            val y = y0 + rnd.nextFloat() * (y1 - y0)
            c.drawCircle(x, y, rMin + rnd.nextFloat() * (rMax - rMin), p)
        }
    }

    /** Soft glossy highlight ellipse. */
    fun gloss(c: Canvas, cx: Float, cy: Float, rx: Float, ry: Float, a: Int = 110) {
        c.save()
        c.scale(1f, ry / rx, cx, cy)
        c.drawCircle(cx, cy, rx, radial(cx, cy, rx, intArrayOf(Color.argb(a, 255, 255, 255), Color.argb(0, 255, 255, 255))))
        c.restore()
    }

    /** Soft contact shadow under floor items. */
    fun groundShadow(c: Canvas, cx: Float, cy: Float, rx: Float, ry: Float, a: Int = 90) {
        c.save()
        c.scale(1f, ry / rx, cx, cy)
        c.drawCircle(cx, cy, rx, radial(cx, cy, rx, intArrayOf(Color.argb(a, 0, 0, 0), Color.argb(0, 0, 0, 0))))
        c.restore()
    }
}
