package com.maximasoft.luminareef.render.art

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Path
import android.graphics.RectF
import com.maximasoft.luminareef.domain.model.DecorKind
import com.maximasoft.luminareef.render.art.ArtKit.alpha
import com.maximasoft.luminareef.render.art.ArtKit.darker
import com.maximasoft.luminareef.render.art.ArtKit.fill
import com.maximasoft.luminareef.render.art.ArtKit.gloss
import com.maximasoft.luminareef.render.art.ArtKit.groundShadow
import com.maximasoft.luminareef.render.art.ArtKit.lighter
import com.maximasoft.luminareef.render.art.ArtKit.linear
import com.maximasoft.luminareef.render.art.ArtKit.radial
import com.maximasoft.luminareef.render.art.ArtKit.stroke
import java.util.Random
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Paints every decoration and plant. Logical canvas is (aspect*1000) x 1000, bottom centre = anchor.
 * Surface plants keep their water line at [SURFACE_LINE] of the height.
 */
object DecorArt {

    const val SURFACE_LINE = 0.3f

    fun bitmapSize(aspect: Float): Pair<Int, Int> = when {
        aspect >= 1.7f -> 512 to 256
        aspect >= 0.75f -> 512 to 512
        aspect >= 0.45f -> 256 to 512
        else -> 128 to 512
    }

    fun bitmap(kind: DecorKind): Bitmap {
        val (bw, bh) = bitmapSize(kind.aspect)
        val w = kind.aspect * 1000f
        val (bmp, c) = ArtKit.canvas(bw, bh, w, 1000f)
        val rnd = Random(kind.id.hashCode().toLong())
        when (kind.id) {
            "rock_round" -> riverStones(c, w, rnd)
            "rock_stack" -> stoneStack(c, w, rnd)
            "rock_arch" -> rockArch(c, w, rnd)
            "driftwood" -> driftwood(c, w, rnd)
            "shells" -> shells(c, w, rnd)
            "coral_branch" -> branchCoral(c, w, rnd)
            "coral_brain" -> brainCoral(c, w, rnd)
            "sea_fan" -> seaFan(c, w, rnd)
            "anemone" -> anemone(c, w, rnd)
            "tube_coral" -> tubeCoral(c, w, rnd)
            "air_stone" -> airStone(c, w, rnd)
            "chest" -> chest(c, w, rnd)
            "amphora" -> amphora(c, w, rnd)
            "castle" -> castle(c, w, rnd)
            "shipwreck" -> shipwreck(c, w, rnd)
            "bridge" -> bridge(c, w, rnd)
            "diver" -> diver(c, w, rnd)
            "temple" -> temple(c, w, rnd)
            "lighthouse" -> lighthouse(c, w, rnd)
            "crystal" -> crystal(c, w, rnd)
            "kelp" -> kelp(c, w, rnd)
            "eelgrass" -> eelgrass(c, w, rnd, Color.rgb(70, 150, 70), Color.rgb(160, 220, 110), 26)
            "glow_grass" -> eelgrass(c, w, rnd, Color.rgb(20, 120, 110), Color.rgb(120, 255, 200), 20, glow = true)
            "fern" -> fern(c, w, rnd)
            "ludwigia" -> ludwigia(c, w, rnd)
            "moss_ball" -> mossBall(c, w, rnd)
            "lily" -> lily(c, w, rnd, lotus = false)
            "lotus" -> lily(c, w, rnd, lotus = true)
            else -> riverStones(c, w, rnd)
        }
        return bmp
    }

    // ---------------------------------------------------------------- helpers

    private fun stone(c: Canvas, cx: Float, cy: Float, rx: Float, ry: Float, col: Int, rnd: Random, moss: Boolean = false) {
        val p = ArtKit.blob(cx, cy, rx, ry, rnd, 10, 0.1f)
        c.drawPath(p, radial(cx - rx * 0.35f, cy - ry * 0.45f, maxOf(rx, ry) * 1.5f,
            intArrayOf(lighter(col, 0.35f), col, darker(col, 0.45f)), floatArrayOf(0f, 0.5f, 1f)))
        c.save()
        c.clipPath(p)
        ArtKit.speckle(c, cx - rx, cy - ry, cx + rx, cy + ry, (rx * ry / 300f).toInt().coerceIn(10, 160), alpha(darker(col, 0.4f), 70), 2f, 6f, rnd)
        ArtKit.speckle(c, cx - rx, cy - ry, cx + rx, cy + ry, (rx * ry / 600f).toInt().coerceIn(5, 80), alpha(Color.WHITE, 50), 2f, 4f, rnd)
        if (moss) {
            val m = Path()
            m.addPath(ArtKit.blob(cx - rx * 0.2f, cy - ry * 0.85f, rx * 0.7f, ry * 0.35f, rnd, 12, 0.35f))
            c.drawPath(m, fill(alpha(Color.rgb(90, 150, 60), 200)))
            ArtKit.speckle(c, cx - rx, cy - ry * 1.2f, cx + rx * 0.5f, cy - ry * 0.5f, 60, alpha(Color.rgb(150, 210, 90), 150), 2f, 5f, rnd)
        }
        gloss(c, cx - rx * 0.25f, cy - ry * 0.5f, rx * 0.45f, ry * 0.2f, 70)
        c.restore()
    }

    private fun tube(c: Canvas, x0: Float, y0: Float, x1: Float, y1: Float, w: Float, col: Int) {
        c.drawLine(x0, y0, x1, y1, stroke(darker(col, 0.3f), w * 1.15f))
        c.drawLine(x0, y0, x1, y1, stroke(col, w))
        c.drawLine(x0 - w * 0.2f, y0, x1 - w * 0.2f, y1, stroke(alpha(Color.WHITE, 60), w * 0.25f))
    }

    // ---------------------------------------------------------------- rocks

    private fun riverStones(c: Canvas, w: Float, rnd: Random) {
        groundShadow(c, w / 2, 960f, w * 0.48f, 50f)
        stone(c, w * 0.65f, 640f, w * 0.3f, 320f, Color.rgb(120, 128, 140), rnd, moss = true)
        stone(c, w * 0.3f, 740f, w * 0.26f, 230f, Color.rgb(150, 142, 130), rnd)
        stone(c, w * 0.52f, 860f, w * 0.18f, 130f, Color.rgb(100, 110, 125), rnd)
    }

    private fun stoneStack(c: Canvas, w: Float, rnd: Random) {
        groundShadow(c, w / 2, 965f, w * 0.48f, 40f)
        val cols = listOf(Color.rgb(110, 115, 125), Color.rgb(140, 132, 120), Color.rgb(95, 100, 112), Color.rgb(160, 156, 148))
        var y = 900f
        var rx = w * 0.46f
        for (i in 0 until 4) {
            val ry = 95f - i * 10f
            stone(c, w / 2 + (rnd.nextFloat() - 0.5f) * 40f, y, rx, ry, cols[i], rnd, moss = i == 0)
            y -= ry * 1.75f
            rx *= 0.78f
        }
    }

    private fun rockArch(c: Canvas, w: Float, rnd: Random) {
        groundShadow(c, w / 2, 960f, w * 0.48f, 50f)
        val col = Color.rgb(120, 110, 100)
        val arch = Path().apply {
            moveTo(w * 0.05f, 980f)
            cubicTo(w * 0.0f, 300f, w * 0.35f, 60f, w * 0.55f, 80f)
            cubicTo(w * 0.85f, 100f, w * 1.0f, 400f, w * 0.95f, 980f)
            lineTo(w * 0.72f, 980f)
            cubicTo(w * 0.74f, 560f, w * 0.62f, 400f, w * 0.5f, 400f)
            cubicTo(w * 0.36f, 400f, w * 0.28f, 600f, w * 0.3f, 980f)
            close()
        }
        c.drawPath(arch, linear(0f, 80f, w, 980f, intArrayOf(lighter(col, 0.3f), col, darker(col, 0.4f))))
        c.save()
        c.clipPath(arch)
        for (i in 0 until 18) {
            val x = rnd.nextFloat() * w
            val y = 100f + rnd.nextFloat() * 850f
            c.drawPath(Path().apply { moveTo(x, y); lineTo(x + 30f + rnd.nextFloat() * 50f, y + 20f + rnd.nextFloat() * 30f); lineTo(x + 50f, y + 80f) },
                stroke(alpha(darker(col, 0.5f), 110), 4f))
        }
        ArtKit.speckle(c, 0f, 0f, w, 1000f, 260, alpha(darker(col, 0.3f), 80), 2f, 7f, rnd)
        c.drawRect(0f, 0f, w, 260f, linear(0f, 60f, 0f, 260f, intArrayOf(alpha(Color.rgb(80, 150, 70), 210), alpha(Color.rgb(80, 150, 70), 0))))
        ArtKit.speckle(c, 0f, 60f, w, 240f, 120, alpha(Color.rgb(150, 210, 100), 160), 2f, 6f, rnd)
        c.restore()
        c.drawPath(arch, stroke(alpha(darker(col, 0.5f), 120), 6f))
    }

    private fun driftwood(c: Canvas, w: Float, rnd: Random) {
        groundShadow(c, w / 2, 965f, w * 0.48f, 40f)
        val col = Color.rgb(122, 86, 58)
        val main = Path().apply {
            moveTo(w * 0.02f, 930f)
            cubicTo(w * 0.3f, 820f, w * 0.55f, 900f, w * 0.98f, 520f)
        }
        c.drawPath(main, stroke(darker(col, 0.4f), 190f))
        c.drawPath(main, stroke(col, 160f))
        c.drawPath(main, stroke(lighter(col, 0.25f), 60f))
        val branches = listOf(
            floatArrayOf(w * 0.35f, 870f, w * 0.3f, 600f, w * 0.18f, 380f),
            floatArrayOf(w * 0.55f, 820f, w * 0.62f, 520f, w * 0.52f, 200f),
            floatArrayOf(w * 0.75f, 700f, w * 0.85f, 450f, w * 0.8f, 280f),
        )
        branches.forEach { b ->
            val p = Path().apply { moveTo(b[0], b[1]); quadTo(b[2], b[3], b[4], b[5]) }
            c.drawPath(p, stroke(darker(col, 0.4f), 70f))
            c.drawPath(p, stroke(col, 55f))
            c.drawPath(p, stroke(lighter(col, 0.2f), 18f))
        }
        for (i in 0 until 40) {
            val t = rnd.nextFloat()
            val x = w * 0.05f + t * w * 0.9f
            val y = 930f - t * 380f + (rnd.nextFloat() - 0.5f) * 80f
            c.drawLine(x, y, x + 40f, y - 18f, stroke(alpha(darker(col, 0.55f), 120), 4f))
        }
    }

    private fun shells(c: Canvas, w: Float, rnd: Random) {
        groundShadow(c, w / 2, 950f, w * 0.48f, 70f)
        // scallop
        val sx = w * 0.3f
        val sy = 880f
        val scallop = Path().apply {
            moveTo(sx, sy)
            for (i in 0..8) {
                val a = PI.toFloat() * (1f + i / 8f)
                val r = 300f
                val x = sx + cos(a) * r
                val y = sy + sin(a) * r * 0.9f
                if (i == 0) lineTo(x, y) else quadTo(sx + cos(a - 0.2f) * r * 1.1f, sy + sin(a - 0.2f) * r, x, y)
            }
            close()
        }
        c.drawPath(scallop, radial(sx, sy, 320f, intArrayOf(Color.rgb(255, 230, 215), Color.rgb(250, 170, 150), Color.rgb(220, 120, 110))))
        for (i in 0..8) {
            val a = PI.toFloat() * (1f + i / 8f)
            c.drawLine(sx, sy, sx + cos(a) * 290f, sy + sin(a) * 260f, stroke(alpha(Color.rgb(190, 90, 80), 120), 8f))
        }
        // starfish
        val fx = w * 0.72f
        val fy = 840f
        val star = Path()
        for (i in 0 until 10) {
            val a = -PI.toFloat() / 2 + i * PI.toFloat() / 5
            val r = if (i % 2 == 0) 230f else 90f
            val x = fx + cos(a) * r
            val y = fy + sin(a) * r * 0.6f
            if (i == 0) star.moveTo(x, y) else star.lineTo(x, y)
        }
        star.close()
        c.drawPath(star, fill(Color.rgb(240, 110, 70)))
        c.drawPath(star, stroke(Color.rgb(200, 70, 40), 14f))
        ArtKit.speckle(c, fx - 200f, fy - 150f, fx + 200f, fy + 150f, 50, Color.rgb(255, 200, 150), 5f, 9f, rnd)
    }

    // ---------------------------------------------------------------- coral

    private fun branchCoral(c: Canvas, w: Float, rnd: Random) {
        groundShadow(c, w / 2, 965f, w * 0.4f, 35f)
        val base = Color.rgb(255, 110, 150)
        fun branch(x: Float, y: Float, ang: Float, len: Float, width: Float, depth: Int) {
            val ex = x + cos(ang) * len
            val ey = y + sin(ang) * len
            c.drawLine(x, y, ex, ey, stroke(darker(base, 0.25f), width * 1.15f))
            c.drawLine(x, y, ex, ey, stroke(ArtKit.mix(base, Color.rgb(255, 200, 215), depth / 6f), width))
            if (depth <= 0 || len < 40f) {
                c.drawCircle(ex, ey, width * 0.8f, fill(Color.rgb(255, 225, 235)))
                return
            }
            val n = 2 + if (rnd.nextFloat() < 0.3f) 1 else 0
            repeat(n) {
                val na = (ang + (rnd.nextFloat() - 0.5f) * 1.0f).coerceIn(-PI.toFloat() * 0.85f, -PI.toFloat() * 0.15f)
                branch(ex, ey, na, len * (0.68f + rnd.nextFloat() * 0.15f), width * 0.75f, depth - 1)
            }
        }
        branch(w / 2, 990f, -PI.toFloat() / 2, 210f, 64f, 5)
    }

    private fun brainCoral(c: Canvas, w: Float, rnd: Random) {
        groundShadow(c, w / 2, 965f, w * 0.48f, 45f)
        val col = Color.rgb(170, 200, 90)
        val dome = RectF(w * 0.04f, 200f, w * 0.96f, 1180f)
        val clip = Path().apply { addOval(dome, Path.Direction.CW) }
        c.save()
        c.clipRect(0f, 0f, w, 980f)
        c.drawOval(dome, radial(w * 0.4f, 380f, w * 0.7f, intArrayOf(lighter(col, 0.3f), col, darker(col, 0.5f))))
        c.clipPath(clip)
        val g = stroke(alpha(darker(col, 0.45f), 200), 18f)
        val h = stroke(alpha(lighter(col, 0.4f), 120), 7f)
        var y = 240f
        while (y < 1000f) {
            val p = Path()
            p.moveTo(0f, y)
            var x = 0f
            while (x < w) {
                val amp = 25f + rnd.nextFloat() * 30f
                p.quadTo(x + 30f, y + (if (rnd.nextBoolean()) amp else -amp), x + 60f, y)
                x += 60f
            }
            c.drawPath(p, g)
            c.drawPath(p, h)
            y += 55f
        }
        c.restore()
    }

    private fun seaFan(c: Canvas, w: Float, rnd: Random) {
        val col = Color.rgb(200, 70, 190)
        val cx = w / 2
        val by = 990f
        c.drawLine(cx, by, cx, 760f, stroke(darker(col, 0.3f), 40f))
        val tips = ArrayList<FloatArray>()
        for (i in 0 until 34) {
            val a = PI.toFloat() * (1.08f + i / 33f * 0.84f)
            val r = 620f + rnd.nextFloat() * 160f
            tips.add(floatArrayOf(cx + cos(a) * r * 0.75f, 780f + sin(a) * r))
        }
        val br = stroke(alpha(col, 230), 10f)
        tips.forEach { t ->
            c.drawPath(Path().apply { moveTo(cx, 780f); quadTo((cx + t[0]) / 2 + (rnd.nextFloat() - 0.5f) * 80f, (780f + t[1]) / 2, t[0], t[1]) }, br)
        }
        // lattice
        val lat = stroke(alpha(lighter(col, 0.2f), 170), 4f)
        for (k in 1..9) {
            val f = k / 10f
            val p = Path()
            tips.forEachIndexed { i, t ->
                val x = cx + (t[0] - cx) * f
                val y = 780f + (t[1] - 780f) * f
                if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
            }
            c.drawPath(p, lat)
        }
        tips.forEach { t -> c.drawCircle(t[0], t[1], 9f, fill(lighter(col, 0.4f))) }
    }

    private fun anemone(c: Canvas, w: Float, rnd: Random) {
        groundShadow(c, w / 2, 965f, w * 0.4f, 40f)
        val col = Color.rgb(190, 110, 230)
        val tip = Color.rgb(255, 220, 250)
        val cx = w / 2
        // column
        c.drawPath(Path().apply {
            moveTo(cx - 180f, 990f); quadTo(cx - 220f, 750f, cx - 260f, 640f); lineTo(cx + 260f, 640f); quadTo(cx + 220f, 750f, cx + 180f, 990f); close()
        }, linear(0f, 640f, 0f, 990f, intArrayOf(Color.rgb(230, 120, 140), Color.rgb(150, 60, 100))))
        // tentacles
        for (i in 0 until 60) {
            val bx = cx + (rnd.nextFloat() - 0.5f) * 520f
            val len = 260f + rnd.nextFloat() * 260f
            val a = -PI.toFloat() / 2 + (bx - cx) / 520f * 1.6f + (rnd.nextFloat() - 0.5f) * 0.4f
            val ex = bx + cos(a) * len
            val ey = 650f + sin(a) * len
            val p = Path().apply { moveTo(bx, 660f); quadTo(bx + (rnd.nextFloat() - 0.5f) * 120f, (650f + ey) / 2, ex, ey) }
            c.drawPath(p, stroke(darker(col, 0.15f), 30f))
            c.drawPath(p, stroke(col, 22f))
            c.drawCircle(ex, ey, 14f, fill(tip))
        }
    }

    private fun tubeCoral(c: Canvas, w: Float, rnd: Random) {
        groundShadow(c, w / 2, 965f, w * 0.45f, 40f)
        val cols = listOf(Color.rgb(80, 210, 230), Color.rgb(255, 160, 80), Color.rgb(120, 230, 200))
        for (i in 0 until 9) {
            val x = w * (0.15f + rnd.nextFloat() * 0.7f)
            val top = 250f + rnd.nextFloat() * 450f
            val r = 55f + rnd.nextFloat() * 40f
            val col = cols[i % 3]
            c.drawRect(x - r, top, x + r, 990f, linear(x - r, 0f, x + r, 0f, intArrayOf(darker(col, 0.3f), lighter(col, 0.2f), darker(col, 0.45f))))
            c.drawOval(RectF(x - r, top - r * 0.4f, x + r, top + r * 0.4f), fill(darker(col, 0.6f)))
            c.drawOval(RectF(x - r, top - r * 0.4f, x + r, top + r * 0.4f), stroke(lighter(col, 0.4f), 10f))
            for (k in 0 until 6) {
                val a = k / 6f * 2f * PI.toFloat()
                c.drawCircle(x + cos(a) * r * 0.7f, top + sin(a) * r * 0.25f - 10f, 9f, fill(Color.rgb(255, 255, 220)))
            }
        }
    }

    // ---------------------------------------------------------------- ornaments

    private fun airStone(c: Canvas, w: Float, rnd: Random) {
        groundShadow(c, w / 2, 950f, w * 0.48f, 80f)
        val r = RectF(w * 0.08f, 380f, w * 0.92f, 960f)
        c.drawOval(r, radial(w * 0.4f, 500f, w * 0.6f, intArrayOf(Color.rgb(140, 150, 165), Color.rgb(80, 88, 100), Color.rgb(45, 50, 60))))
        c.save()
        c.clipPath(Path().apply { addOval(r, Path.Direction.CW) })
        ArtKit.speckle(c, r.left, r.top, r.right, r.bottom, 160, alpha(Color.BLACK, 120), 6f, 14f, rnd)
        c.restore()
        gloss(c, w * 0.4f, 470f, w * 0.25f, 50f, 110)
    }

    private fun chest(c: Canvas, w: Float, rnd: Random) {
        groundShadow(c, w / 2, 965f, w * 0.48f, 40f)
        val wood = Color.rgb(140, 84, 44)
        val metal = Color.rgb(200, 160, 70)
        // gold glow inside
        c.drawCircle(w / 2, 420f, 420f, radial(w / 2, 420f, 420f, intArrayOf(Color.argb(150, 255, 220, 120), Color.argb(0, 255, 220, 120))))
        // open lid (tilted back)
        val lid = Path().apply { moveTo(w * 0.1f, 470f); lineTo(w * 0.18f, 150f); quadTo(w * 0.5f, 60f, w * 0.82f, 150f); lineTo(w * 0.9f, 470f); close() }
        c.drawPath(lid, linear(0f, 100f, 0f, 470f, intArrayOf(darker(wood, 0.35f), darker(wood, 0.55f))))
        c.drawPath(lid, stroke(metal, 20f))
        // treasure
        for (i in 0 until 40) {
            val x = w * (0.14f + rnd.nextFloat() * 0.72f)
            val y = 420f + rnd.nextFloat() * 90f
            c.drawOval(RectF(x - 34f, y - 14f, x + 34f, y + 14f), fill(Color.rgb(255, 205 + rnd.nextInt(40), 60)))
            c.drawOval(RectF(x - 34f, y - 14f, x + 34f, y + 14f), stroke(Color.rgb(190, 140, 30), 4f))
        }
        listOf(Color.rgb(230, 40, 80), Color.rgb(60, 200, 255), Color.rgb(80, 230, 120)).forEachIndexed { i, g ->
            val x = w * (0.3f + i * 0.2f)
            val p = Path().apply { moveTo(x, 380f); lineTo(x + 30f, 420f); lineTo(x, 470f); lineTo(x - 30f, 420f); close() }
            c.drawPath(p, fill(g)); c.drawPath(p, stroke(Color.WHITE, 4f))
        }
        // box
        val box = RectF(w * 0.08f, 480f, w * 0.92f, 960f)
        c.drawRect(box, linear(0f, 480f, 0f, 960f, intArrayOf(lighter(wood, 0.15f), wood, darker(wood, 0.4f))))
        for (k in 1..4) c.drawLine(box.left, 480f + k * 96f, box.right, 480f + k * 96f, stroke(darker(wood, 0.45f), 6f))
        listOf(0.12f, 0.5f, 0.88f).forEach { f ->
            val x = w * f
            c.drawRect(x - 30f, 480f, x + 30f, 960f, linear(x - 30f, 0f, x + 30f, 0f, intArrayOf(darker(metal, 0.3f), lighter(metal, 0.3f), darker(metal, 0.3f))))
        }
        c.drawRect(w * 0.45f, 560f, w * 0.55f, 680f, fill(darker(metal, 0.2f)))
        c.drawCircle(w * 0.5f, 610f, 18f, fill(Color.rgb(40, 30, 20)))
        ArtKit.speckle(c, box.left, 860f, box.right, 960f, 40, alpha(Color.rgb(90, 140, 60), 160), 6f, 14f, rnd)
    }

    private fun amphora(c: Canvas, w: Float, rnd: Random) {
        groundShadow(c, w / 2, 965f, w * 0.48f, 40f)
        val col = Color.rgb(196, 110, 60)
        c.save()
        c.rotate(-14f, w / 2, 700f)
        val p = Path().apply {
            moveTo(w * 0.42f, 100f); lineTo(w * 0.58f, 100f)
            quadTo(w * 0.56f, 200f, w * 0.6f, 260f)
            cubicTo(w * 1.0f, 320f, w * 0.95f, 800f, w * 0.55f, 960f)
            lineTo(w * 0.45f, 960f)
            cubicTo(w * 0.05f, 800f, w * 0.0f, 320f, w * 0.4f, 260f)
            quadTo(w * 0.44f, 200f, w * 0.42f, 100f)
            close()
        }
        c.drawPath(p, linear(0f, 0f, w, 0f, intArrayOf(darker(col, 0.4f), lighter(col, 0.25f), col, darker(col, 0.5f)), floatArrayOf(0f, 0.35f, 0.6f, 1f)))
        // handles
        val hs = stroke(darker(col, 0.2f), 34f)
        c.drawArc(RectF(w * 0.18f, 150f, w * 0.48f, 380f), 160f, 160f, false, hs)
        c.drawArc(RectF(w * 0.52f, 150f, w * 0.82f, 380f), 220f, 160f, false, hs)
        c.save()
        c.clipPath(p)
        c.drawRect(0f, 420f, w, 520f, fill(Color.rgb(40, 25, 20)))
        for (i in 0 until 8) c.drawCircle(w * (0.1f + i * 0.12f), 470f, 24f, fill(col))
        c.drawPath(Path().apply { moveTo(w * 0.62f, 560f); lineTo(w * 0.7f, 640f); lineTo(w * 0.66f, 720f); lineTo(w * 0.75f, 800f) }, stroke(Color.rgb(60, 30, 20), 6f))
        ArtKit.speckle(c, 0f, 700f, w, 960f, 50, alpha(Color.rgb(235, 235, 220), 200), 6f, 14f, rnd)
        c.restore()
        c.restore()
    }

    private fun bricks(c: Canvas, r: RectF, col: Int, bw: Float, bh: Float) {
        c.save()
        c.clipRect(r)
        c.drawRect(r, linear(r.left, 0f, r.right, 0f, intArrayOf(darker(col, 0.25f), lighter(col, 0.15f), darker(col, 0.35f))))
        val ln = stroke(alpha(darker(col, 0.5f), 160), 5f)
        var y = r.top
        var row = 0
        while (y < r.bottom) {
            c.drawLine(r.left, y, r.right, y, ln)
            var x = r.left + if (row % 2 == 0) 0f else bw / 2
            while (x < r.right) { c.drawLine(x, y, x, y + bh, ln); x += bw }
            y += bh
            row++
        }
        c.restore()
    }

    private fun castle(c: Canvas, w: Float, rnd: Random) {
        groundShadow(c, w / 2, 970f, w * 0.48f, 35f)
        val stoneCol = Color.rgb(176, 168, 150)
        fun tower(x0: Float, x1: Float, top: Float, roof: Int?) {
            bricks(c, RectF(x0, top, x1, 985f), stoneCol, 70f, 40f)
            val cw = (x1 - x0) / 5f
            for (i in 0 until 5 step 2) c.drawRect(x0 + i * cw, top - 50f, x0 + (i + 1) * cw, top, fill(stoneCol))
            if (roof != null) {
                val rp = Path().apply { moveTo(x0 - 20f, top - 50f); lineTo((x0 + x1) / 2, top - 280f); lineTo(x1 + 20f, top - 50f); close() }
                c.drawPath(rp, linear(x0, 0f, x1, 0f, intArrayOf(lighter(roof, 0.2f), darker(roof, 0.3f))))
            }
        }
        tower(w * 0.02f, w * 0.3f, 380f, Color.rgb(70, 110, 190))
        tower(w * 0.7f, w * 0.98f, 420f, Color.rgb(70, 110, 190))
        tower(w * 0.28f, w * 0.72f, 520f, null)
        tower(w * 0.4f, w * 0.6f, 300f, Color.rgb(190, 70, 80))
        // windows (glow at night via sprite glow)
        val win = fill(Color.rgb(255, 210, 120))
        listOf(w * 0.16f to 520f, w * 0.84f to 560f, w * 0.5f to 420f).forEach { (x, y) ->
            c.drawRoundRect(RectF(x - 28f, y - 50f, x + 28f, y + 50f), 28f, 28f, fill(Color.rgb(40, 30, 30)))
            c.drawRoundRect(RectF(x - 20f, y - 42f, x + 20f, y + 42f), 20f, 20f, win)
        }
        // gate
        c.drawPath(Path().apply { moveTo(w * 0.42f, 985f); lineTo(w * 0.42f, 780f); quadTo(w * 0.5f, 700f, w * 0.58f, 780f); lineTo(w * 0.58f, 985f); close() }, fill(Color.rgb(25, 20, 25)))
        ArtKit.speckle(c, 0f, 850f, w, 985f, 60, alpha(Color.rgb(80, 150, 70), 180), 6f, 16f, rnd)
    }

    private fun shipwreck(c: Canvas, w: Float, rnd: Random) {
        groundShadow(c, w / 2, 965f, w * 0.5f, 40f)
        val wood = Color.rgb(110, 76, 50)
        c.save()
        c.rotate(-8f, w / 2, 800f)
        val hull = Path().apply {
            moveTo(w * 0.02f, 520f)
            lineTo(w * 0.78f, 560f)
            lineTo(w * 0.98f, 420f)
            quadTo(w * 0.85f, 900f, w * 0.55f, 960f)
            lineTo(w * 0.2f, 960f)
            quadTo(w * 0.05f, 800f, w * 0.02f, 520f)
            close()
        }
        c.drawPath(hull, linear(0f, 450f, 0f, 960f, intArrayOf(lighter(wood, 0.15f), wood, darker(wood, 0.5f))))
        c.save()
        c.clipPath(hull)
        for (k in 0 until 10) {
            val y = 500f + k * 48f
            c.drawLine(0f, y, w, y + 20f, stroke(darker(wood, 0.45f), 6f))
        }
        // broken hole
        c.drawPath(ArtKit.blob(w * 0.45f, 760f, 120f, 90f, rnd, 9, 0.4f), fill(Color.rgb(20, 14, 12)))
        ArtKit.speckle(c, 0f, 800f, w, 960f, 80, alpha(Color.rgb(90, 150, 70), 170), 6f, 16f, rnd)
        c.restore()
        // portholes
        listOf(0.22f, 0.32f, 0.62f).forEach { f ->
            val x = w * f
            c.drawCircle(x, 620f, 30f, fill(Color.rgb(200, 160, 70)))
            c.drawCircle(x, 620f, 20f, fill(Color.rgb(255, 200, 110)))
        }
        // broken mast + tattered sail
        c.drawLine(w * 0.42f, 540f, w * 0.48f, 60f, stroke(darker(wood, 0.2f), 34f))
        c.drawLine(w * 0.3f, 220f, w * 0.62f, 200f, stroke(darker(wood, 0.2f), 18f))
        val sail = Path().apply {
            moveTo(w * 0.31f, 230f); lineTo(w * 0.61f, 210f); lineTo(w * 0.6f, 330f); lineTo(w * 0.55f, 300f); lineTo(w * 0.5f, 420f)
            lineTo(w * 0.44f, 340f); lineTo(w * 0.38f, 400f); lineTo(w * 0.33f, 320f); close()
        }
        c.drawPath(sail, fill(Color.argb(200, 230, 220, 190)))
        c.drawPath(sail, stroke(Color.argb(160, 150, 130, 100), 4f))
        c.restore()
    }

    private fun bridge(c: Canvas, w: Float, rnd: Random) {
        groundShadow(c, w / 2, 965f, w * 0.5f, 40f)
        val col = Color.rgb(150, 138, 120)
        val shape = Path().apply {
            moveTo(0f, 980f); lineTo(0f, 380f); quadTo(w / 2, 250f, w, 380f); lineTo(w, 980f)
            lineTo(w * 0.82f, 980f)
            cubicTo(w * 0.8f, 600f, w * 0.2f, 600f, w * 0.18f, 980f)
            close()
        }
        c.save()
        c.clipPath(shape)
        bricks(c, RectF(0f, 200f, w, 1000f), col, 90f, 50f)
        c.drawRect(0f, 200f, w, 1000f, linear(0f, 300f, 0f, 1000f, intArrayOf(Color.argb(0, 0, 0, 0), Color.argb(90, 0, 0, 0))))
        ArtKit.speckle(c, 0f, 280f, w, 420f, 120, alpha(Color.rgb(90, 160, 70), 190), 5f, 14f, rnd)
        c.restore()
        c.drawPath(Path().apply { moveTo(0f, 380f); quadTo(w / 2, 250f, w, 380f) }, stroke(lighter(col, 0.3f), 16f))
    }

    private fun diver(c: Canvas, w: Float, rnd: Random) {
        groundShadow(c, w / 2, 965f, w * 0.45f, 40f)
        val brass = Color.rgb(205, 150, 60)
        // collar
        c.drawRect(w * 0.12f, 760f, w * 0.88f, 960f, linear(w * 0.12f, 0f, w * 0.88f, 0f, intArrayOf(darker(brass, 0.4f), lighter(brass, 0.35f), darker(brass, 0.45f))))
        for (i in 0 until 7) c.drawCircle(w * (0.18f + i * 0.107f), 860f, 16f, fill(lighter(brass, 0.4f)))
        // dome
        val dome = RectF(w * 0.1f, 160f, w * 0.9f, 860f)
        c.drawOval(dome, radial(w * 0.38f, 360f, w * 0.7f, intArrayOf(lighter(brass, 0.45f), brass, darker(brass, 0.5f))))
        // windows
        val glass = intArrayOf(Color.rgb(150, 230, 255), Color.rgb(30, 70, 100))
        listOf(Triple(w * 0.5f, 500f, 150f), Triple(w * 0.2f, 520f, 80f), Triple(w * 0.8f, 520f, 80f), Triple(w * 0.5f, 270f, 70f)).forEach { (x, y, r) ->
            c.drawCircle(x, y, r + 22f, fill(darker(brass, 0.2f)))
            c.drawCircle(x, y, r, radial(x - r * 0.3f, y - r * 0.3f, r * 1.4f, glass))
            c.drawLine(x - r, y, x + r, y, stroke(darker(brass, 0.3f), 10f))
            c.drawLine(x, y - r, x, y + r, stroke(darker(brass, 0.3f), 10f))
            gloss(c, x - r * 0.3f, y - r * 0.35f, r * 0.5f, r * 0.25f, 150)
        }
        ArtKit.speckle(c, w * 0.1f, 600f, w * 0.9f, 960f, 50, alpha(Color.rgb(60, 140, 120), 160), 6f, 14f, rnd)
    }

    private fun temple(c: Canvas, w: Float, rnd: Random) {
        groundShadow(c, w / 2, 965f, w * 0.5f, 40f)
        val col = Color.rgb(205, 200, 190)
        c.drawRect(w * 0.02f, 900f, w * 0.98f, 985f, fill(darker(col, 0.15f)))
        c.drawRect(w * 0.06f, 850f, w * 0.94f, 905f, fill(col))
        val heights = listOf(560f, 600f, 330f, 600f, 460f)
        heights.forEachIndexed { i, h ->
            val x = w * (0.14f + i * 0.18f)
            val top = 850f - h
            c.drawRect(x - 45f, top, x + 45f, 850f, linear(x - 45f, 0f, x + 45f, 0f, intArrayOf(darker(col, 0.3f), lighter(col, 0.2f), darker(col, 0.35f))))
            for (k in -1..1) c.drawLine(x + k * 22f, top, x + k * 22f, 850f, stroke(alpha(darker(col, 0.4f), 120), 4f))
            c.drawRect(x - 58f, top - 22f, x + 58f, top, fill(col))
            // glowing rune
            c.drawCircle(x, top + h * 0.45f, 20f, fill(Color.rgb(150, 245, 255)))
        }
        // pediment fragment
        c.save()
        c.rotate(-6f, w * 0.3f, 240f)
        c.drawPath(Path().apply { moveTo(w * 0.04f, 270f); lineTo(w * 0.32f, 120f); lineTo(w * 0.62f, 270f); close() }, linear(0f, 120f, 0f, 270f, intArrayOf(lighter(col, 0.2f), darker(col, 0.2f))))
        c.restore()
        ArtKit.speckle(c, 0f, 700f, w, 985f, 90, alpha(Color.rgb(90, 160, 90), 170), 6f, 16f, rnd)
    }

    private fun lighthouse(c: Canvas, w: Float, rnd: Random) {
        groundShadow(c, w / 2, 965f, w * 0.48f, 30f)
        val tower = Path().apply { moveTo(w * 0.22f, 985f); lineTo(w * 0.34f, 250f); lineTo(w * 0.66f, 250f); lineTo(w * 0.78f, 985f); close() }
        c.save()
        c.clipPath(tower)
        for (k in 0 until 6) {
            val y = 250f + k * 123f
            c.drawRect(0f, y, w, y + 123f, fill(if (k % 2 == 0) Color.rgb(230, 70, 70) else Color.rgb(245, 245, 240)))
        }
        c.drawRect(0f, 0f, w, 1000f, linear(0f, 0f, w, 0f, intArrayOf(Color.argb(90, 0, 0, 0), Color.argb(0, 0, 0, 0), Color.argb(110, 0, 0, 0))))
        c.restore()
        c.drawRect(w * 0.28f, 220f, w * 0.72f, 255f, fill(Color.rgb(60, 60, 70)))
        // lamp room
        c.drawRect(w * 0.36f, 110f, w * 0.64f, 220f, fill(Color.rgb(255, 240, 160)))
        c.drawCircle(w * 0.5f, 165f, 160f, radial(w * 0.5f, 165f, 160f, intArrayOf(Color.argb(200, 255, 250, 200), Color.argb(0, 255, 250, 200))))
        c.drawPath(Path().apply { moveTo(w * 0.32f, 112f); lineTo(w * 0.5f, 30f); lineTo(w * 0.68f, 112f); close() }, fill(Color.rgb(60, 60, 70)))
        ArtKit.speckle(c, w * 0.22f, 800f, w * 0.78f, 985f, 40, alpha(Color.rgb(80, 150, 70), 180), 6f, 14f, rnd)
    }

    private fun crystal(c: Canvas, w: Float, rnd: Random) {
        groundShadow(c, w / 2, 965f, w * 0.45f, 35f)
        c.drawCircle(w / 2, 600f, 480f, radial(w / 2, 600f, 480f, intArrayOf(Color.argb(120, 190, 150, 255), Color.argb(0, 190, 150, 255))))
        val specs = listOf(
            floatArrayOf(0.5f, 120f, 0f, 120f), floatArrayOf(0.3f, 360f, -0.35f, 90f), floatArrayOf(0.72f, 300f, 0.3f, 95f),
            floatArrayOf(0.16f, 620f, -0.6f, 60f), floatArrayOf(0.85f, 600f, 0.55f, 60f), floatArrayOf(0.42f, 560f, -0.15f, 55f),
        )
        specs.forEach { s ->
            val x = w * s[0]
            val top = s[1]
            val ang = s[2]
            val half = s[3]
            c.save()
            c.rotate(Math.toDegrees(ang.toDouble()).toFloat(), x, 960f)
            val left = Path().apply { moveTo(x, top); lineTo(x - half, top + 120f); lineTo(x - half, 960f); lineTo(x, 960f); close() }
            val right = Path().apply { moveTo(x, top); lineTo(x + half, top + 120f); lineTo(x + half, 960f); lineTo(x, 960f); close() }
            c.drawPath(left, linear(x - half, 0f, x, 0f, intArrayOf(Color.rgb(120, 80, 220), Color.rgb(200, 170, 255))))
            c.drawPath(right, linear(x, 0f, x + half, 0f, intArrayOf(Color.rgb(170, 140, 250), Color.rgb(90, 60, 190))))
            c.drawLine(x, top, x, 960f, stroke(Color.argb(200, 255, 255, 255), 5f))
            c.restore()
        }
    }

    // ---------------------------------------------------------------- plants

    private fun kelp(c: Canvas, w: Float, rnd: Random) {
        val stem = Color.rgb(120, 110, 40)
        val leaf = Color.rgb(150, 150, 50)
        val cx = w / 2
        val stemPath = Path().apply { moveTo(cx, 1000f); cubicTo(cx - 30f, 700f, cx + 30f, 350f, cx, 20f) }
        c.drawPath(stemPath, stroke(darker(stem, 0.2f), 30f))
        c.drawPath(stemPath, stroke(stem, 20f))
        for (i in 0 until 8) {
            val y = 920f - i * 105f
            val side = if (i % 2 == 0) 1f else -1f
            val x = cx + sin(y / 160f) * 14f
            val tipX = x + side * w * 0.36f
            val tipY = y - 95f
            val blade = Path().apply {
                moveTo(x, y)
                quadTo(x + side * w * 0.24f, y - 10f, tipX, tipY)
                quadTo(x + side * w * 0.12f, y - 110f, x, y - 30f)
                close()
            }
            c.drawPath(blade, linear(x, y, tipX, tipY, intArrayOf(darker(leaf, 0.2f), lighter(leaf, 0.2f), Color.rgb(190, 180, 80))))
            c.drawPath(Path().apply { moveTo(x, y - 15f); quadTo(x + side * w * 0.2f, y - 40f, tipX, tipY) }, stroke(alpha(darker(leaf, 0.4f), 120), 3f))
            // gas bladder
            c.drawCircle(x + side * 18f, y - 10f, 16f, radial(x + side * 14f, y - 16f, 20f, intArrayOf(Color.rgb(220, 200, 100), Color.rgb(140, 120, 40))))
        }
    }

    private fun eelgrass(c: Canvas, w: Float, rnd: Random, dark: Int, light: Int, blades: Int, glow: Boolean = false) {
        for (i in 0 until blades) {
            val bx = w * (0.15f + rnd.nextFloat() * 0.7f)
            val h = 450f + rnd.nextFloat() * 520f
            val lean = (rnd.nextFloat() - 0.5f) * w * 0.7f
            val col = ArtKit.mix(dark, light, rnd.nextFloat())
            val p = Path().apply {
                moveTo(bx - 12f, 1000f)
                quadTo(bx + lean * 0.2f, 1000f - h * 0.6f, bx + lean, 1000f - h)
                quadTo(bx + lean * 0.2f + 14f, 1000f - h * 0.6f, bx + 12f, 1000f)
                close()
            }
            c.drawPath(p, linear(bx, 1000f, bx + lean, 1000f - h, intArrayOf(darker(col, 0.35f), col, lighter(col, 0.3f))))
            if (glow) c.drawCircle(bx + lean, 1000f - h, 22f, radial(bx + lean, 1000f - h, 26f, intArrayOf(Color.argb(240, 200, 255, 230), Color.argb(0, 120, 255, 200))))
        }
    }

    private fun fern(c: Canvas, w: Float, rnd: Random) {
        groundShadow(c, w / 2, 975f, w * 0.4f, 25f)
        c.drawPath(ArtKit.blob(w / 2, 950f, w * 0.3f, 50f, rnd, 8, 0.2f), fill(Color.rgb(90, 70, 50)))
        for (i in 0 until 11) {
            val a = -PI.toFloat() * (0.15f + 0.7f * i / 10f)
            val len = 520f + rnd.nextFloat() * 300f
            val bx = w / 2 + (rnd.nextFloat() - 0.5f) * 200f
            val ex = bx + cos(a) * len * 0.6f
            val ey = 940f + sin(a) * len
            val col = ArtKit.mix(Color.rgb(30, 90, 40), Color.rgb(90, 160, 70), rnd.nextFloat())
            val leaf = Path().apply {
                moveTo(bx, 940f)
                quadTo((bx + ex) / 2 - 70f, (940f + ey) / 2, ex, ey)
                quadTo((bx + ex) / 2 + 70f, (940f + ey) / 2, bx, 940f)
                close()
            }
            c.drawPath(leaf, linear(bx, 940f, ex, ey, intArrayOf(darker(col, 0.3f), col, lighter(col, 0.25f))))
            c.drawLine(bx, 940f, ex, ey, stroke(alpha(darker(col, 0.5f), 160), 5f))
        }
    }

    private fun ludwigia(c: Canvas, w: Float, rnd: Random) {
        for (s in 0 until 5) {
            val bx = w * (0.15f + s * 0.17f)
            val h = 650f + rnd.nextFloat() * 300f
            val lean = (rnd.nextFloat() - 0.5f) * 120f
            c.drawLine(bx, 1000f, bx + lean, 1000f - h, stroke(Color.rgb(140, 70, 60), 10f))
            var y = 960f
            var k = 0
            while (y > 1000f - h) {
                val t = (1000f - y) / h
                val x = bx + lean * t
                val col = ArtKit.mix(Color.rgb(90, 140, 60), Color.rgb(230, 70, 60), t * 1.2f)
                listOf(-1f, 1f).forEach { side ->
                    val leaf = Path().apply {
                        moveTo(x, y)
                        quadTo(x + side * 70f, y - 50f, x + side * 130f, y - 20f)
                        quadTo(x + side * 70f, y + 20f, x, y)
                        close()
                    }
                    c.drawPath(leaf, fill(col))
                    c.drawLine(x, y, x + side * 120f, y - 20f, stroke(alpha(darker(col, 0.4f), 140), 3f))
                }
                y -= 70f + (k % 2) * 10f
                k++
            }
        }
    }

    private fun mossBall(c: Canvas, w: Float, rnd: Random) {
        groundShadow(c, w / 2, 960f, w * 0.45f, 50f)
        val cx = w / 2
        val cy = 560f
        val r = 400f
        c.drawCircle(cx, cy, r, radial(cx - 120f, cy - 140f, r * 1.4f, intArrayOf(Color.rgb(140, 210, 90), Color.rgb(60, 130, 50), Color.rgb(20, 60, 25))))
        for (i in 0 until 900) {
            val a = rnd.nextFloat() * 2f * PI.toFloat()
            val d = kotlin.math.sqrt(rnd.nextFloat()) * r
            val x = cx + cos(a) * d
            val y = cy + sin(a) * d
            val shade = 1f - (d / r) * 0.4f - ((y - cy) / r) * 0.25f
            val col = ArtKit.mix(Color.rgb(30, 80, 30), Color.rgb(170, 230, 110), shade.coerceIn(0f, 1f))
            val ang = rnd.nextFloat() * 2f * PI.toFloat()
            c.drawLine(x, y, x + cos(ang) * 22f, y + sin(ang) * 22f, stroke(alpha(col, 200), 5f))
        }
    }

    private fun lily(c: Canvas, w: Float, rnd: Random, lotus: Boolean) {
        val line = 1000f * SURFACE_LINE
        // roots/stems hanging down
        for (i in 0 until 7) {
            val x = w * (0.2f + rnd.nextFloat() * 0.6f)
            c.drawPath(Path().apply { moveTo(x, line); cubicTo(x - 60f, line + 250f, x + 60f, line + 450f, x - 20f, 1000f) },
                stroke(Color.argb(170, 110, 150, 80), 9f))
        }
        // pads (seen from the side: thin lens shapes)
        val padCol = Color.rgb(60, 150, 70)
        listOf(0.28f to 0.34f, 0.7f to 0.28f).forEach { (fx, rw) ->
            val pr = RectF(w * (fx - rw), line - 30f, w * (fx + rw), line + 40f)
            c.drawOval(pr, linear(0f, pr.top, 0f, pr.bottom, intArrayOf(lighter(padCol, 0.3f), padCol, darker(padCol, 0.5f))))
            c.drawOval(pr, stroke(darker(padCol, 0.4f), 6f))
        }
        // flower above the water line
        val fx = w * 0.42f
        val petal = if (lotus) Color.rgb(255, 150, 200) else Color.rgb(255, 245, 250)
        val inner = if (lotus) Color.rgb(255, 210, 230) else Color.rgb(255, 200, 220)
        val n = if (lotus) 9 else 7
        for (i in 0 until n) {
            val t = i / (n - 1f)
            val ang = -PI.toFloat() * (0.12f + 0.76f * t)
            val len = if (lotus) 300f else 230f
            val ex = fx + cos(ang) * len * 0.8f
            val ey = line - 20f + sin(ang) * len
            val p = Path().apply {
                moveTo(fx, line - 20f)
                quadTo(fx + cos(ang - 0.35f) * len * 0.7f, line - 20f + sin(ang - 0.35f) * len * 0.7f, ex, ey)
                quadTo(fx + cos(ang + 0.35f) * len * 0.7f, line - 20f + sin(ang + 0.35f) * len * 0.7f, fx, line - 20f)
                close()
            }
            c.drawPath(p, linear(fx, line, ex, ey, intArrayOf(petal, inner)))
            c.drawPath(p, stroke(Color.argb(90, 200, 80, 140), 3f))
        }
        c.drawCircle(fx, line - 60f, 36f, fill(Color.rgb(255, 210, 60)))
    }
}
