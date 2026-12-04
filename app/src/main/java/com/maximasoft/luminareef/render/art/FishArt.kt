package com.maximasoft.luminareef.render.art

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.maximasoft.luminareef.render.art.ArtKit.alpha
import com.maximasoft.luminareef.render.art.ArtKit.darker
import com.maximasoft.luminareef.render.art.ArtKit.fill
import com.maximasoft.luminareef.render.art.ArtKit.lighter
import com.maximasoft.luminareef.render.art.ArtKit.linear
import com.maximasoft.luminareef.render.art.ArtKit.radial
import com.maximasoft.luminareef.render.art.ArtKit.stroke
import java.util.Random
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class Tail { FORK, FAN, ROUND, VEIL, LYRE, DELTA }
enum class Fin { NONE, LOW, TALL, SAIL, SPINY, LONG, ROUNDED }
enum class Pat { NONE, NEON, VBARS, ZEBRA, CLOWN, KOI, SPOTS, TANG, GRADIENT, WAVY, MANDARIN, EYESPOT, SHIMMER, LANTERN, SPIRIT, LION, METALLIC }

/** Everything needed to paint one side-view fish. Lengths are in logical units (bitmap width = 1000). */
data class FishLook(
    val aspect: Float,
    val bmpW: Int,
    val bmpH: Int,
    val bodyLen: Float,
    val bodyH: Float,
    val tail: Tail,
    val tailLen: Float,
    val tailSpread: Float,
    val dorsal: Fin,
    val dorsalH: Float,
    val anal: Fin,
    val analH: Float,
    val back: Int,
    val base: Int,
    val belly: Int,
    val fin: Int,
    val finAlpha: Int = 200,
    val pat: Pat = Pat.NONE,
    val p1: Int = Color.BLACK,
    val p2: Int = Color.WHITE,
    val eye: Float = 1f,
    val cyShift: Float = 0f,
    val round: Float = 0f,
    val scales: Boolean = true,
    val finSpots: Int = 0,
) {
    /** Where the tail starts, as a fraction of the sprite width (used by the swim shader). */
    val tailBase: Float get() = (975f - bodyLen) / 1000f
}

/** Paints the fish species; [variant] (0..3) gives colour morphs, so no two tanks look the same. */
object FishArt {

    const val VARIANTS = 4

    private fun c(v: Long) = v.toInt()

    fun look(id: String, variant: Int): FishLook? {
        val r = Random(id.hashCode() * 31L + variant)
        return when (id) {
            "goldfish" -> {
                val morph = listOf(
                    Triple(0xFFE8650A, 0xFFFF9A1F, 0xFFFFD27A),
                    Triple(0xFFD93A1C, 0xFFFF6A2B, 0xFFFFC08A),
                    Triple(0xFFF2B33D, 0xFFFFD36B, 0xFFFFF1C2),
                    Triple(0xFFD8481E, 0xFFFFFFFF, 0xFFFFF4EC),
                )[variant % 4]
                FishLook(1.75f, 512, 256, 600f, 330f, Tail.FAN, 330f, 230f, Fin.ROUNDED, 120f, Fin.LOW, 60f,
                    c(morph.first), c(morph.second), c(morph.third), alpha(c(morph.second), 255), 190,
                    if (variant == 3) Pat.KOI else Pat.METALLIC, c(0xFFE0401A), c(0xFFFF8A3D), 1.1f, round = 0.35f)
            }
            "neon" -> FishLook(2.6f, 512, 256, 700f, 190f, Tail.FORK, 230f, 120f, Fin.LOW, 60f, Fin.LOW, 50f,
                c(0xFF5D6B7A), c(0xFFB8C4CC), c(0xFFF2F4F5), c(0xFFDDE8F0), 120, Pat.NEON, c(0xFF20E3FF), c(0xFFFF2E4A), 1.15f)
            "guppy" -> {
                val tails = listOf(0xFFFF4D6D, 0xFF3D8BFF, 0xFFFF9E2C, 0xFFB05CFF)
                FishLook(2.0f, 512, 256, 470f, 170f, Tail.DELTA, 470f, 230f, Fin.LOW, 70f, Fin.LOW, 40f,
                    c(0xFF8C9AA3), c(0xFFCBD6DC), c(0xFFF4F6F6), c(tails[variant % 4]), 215, Pat.METALLIC,
                    c(tails[(variant + 1) % 4]), c(0xFF222222), 1.1f, finSpots = 14)
            }
            "danio" -> FishLook(3.0f, 512, 128, 720f, 160f, Tail.FORK, 220f, 90f, Fin.LOW, 50f, Fin.LOW, 40f,
                c(0xFF9AA6B5), c(0xFFE8E2C9), c(0xFFFFF8E8), c(0xFFF0F0F0), 120, Pat.ZEBRA, c(0xFF2342A8), 0, 1.0f)
            "clown" -> FishLook(2.0f, 512, 256, 680f, 290f, Tail.ROUND, 220f, 150f, Fin.ROUNDED, 110f, Fin.ROUNDED, 80f,
                c(0xFFE0560E), c(0xFFFF7A1A), c(0xFFFF9A3D), c(0xFFFF7A1A), 235, Pat.CLOWN, Color.WHITE, c(0xFF141414), 1.0f)
            "angel" -> {
                val morph = listOf(0xFFD7DDE3, 0xFFE8C46A, 0xFF2A2A2E, 0xFFEFEFEF)[variant % 4]
                FishLook(1.0f, 512, 512, 520f, 380f, Tail.LYRE, 360f, 260f, Fin.TALL, 380f, Fin.TALL, 380f,
                    darker(c(morph), 0.2f), c(morph), lighter(c(morph), 0.4f), alpha(lighter(c(morph), 0.2f), 255), 170,
                    if (variant == 2) Pat.NONE else Pat.VBARS, c(0xFF1C1C22), 0, 1.15f)
            }
            "betta" -> {
                val morph = listOf(0xFFD3122E, 0xFF2547D8, 0xFF7A2BD1, 0xFFF0EEF5)[variant % 4]
                val fin = if (variant == 3) c(0xFFFF5C8A) else lighter(c(morph), 0.1f)
                FishLook(1.25f, 512, 512, 440f, 170f, Tail.VEIL, 520f, 360f, Fin.SAIL, 260f, Fin.SAIL, 300f,
                    darker(c(morph), 0.3f), c(morph), lighter(c(morph), 0.2f), fin, 225, Pat.METALLIC,
                    lighter(c(morph), 0.5f), 0, 0.95f, cyShift = -40f)
            }
            "corydoras" -> FishLook(2.2f, 512, 256, 700f, 290f, Tail.FORK, 230f, 140f, Fin.TALL, 170f, Fin.LOW, 50f,
                c(0xFF8B7B66), c(0xFFC9B99B), c(0xFFF2E6CF), c(0xFFDCCFB8), 160, Pat.SPOTS, c(0xFF3D3428), 0, 1.1f, round = 0.2f)
            "tang" -> FishLook(1.7f, 512, 256, 680f, 430f, Tail.FORK, 260f, 190f, Fin.LONG, 70f, Fin.LONG, 60f,
                c(0xFF0A3FB8), c(0xFF1E6CFF), c(0xFF4C8DFF), c(0xFFFFD21F), 245, Pat.TANG, c(0xFF0B0E26), c(0xFFFFD21F), 1.0f, round = 0.35f)
            "rainbow" -> FishLook(2.2f, 512, 256, 680f, 300f, Tail.FORK, 260f, 150f, Fin.LOW, 90f, Fin.LONG, 70f,
                c(0xFF2C67C9), c(0xFF5DA9E9), c(0xFFF4E39A), c(0xFFFF9C3A), 190, Pat.SHIMMER, c(0xFF2C67C9), c(0xFFFF8A2A), 1.05f)
            "koi" -> {
                FishLook(2.6f, 512, 256, 730f, 230f, Tail.FAN, 250f, 150f, Fin.LOW, 70f, Fin.LOW, 40f,
                    c(0xFFF2EAE0), c(0xFFFFFAF2), c(0xFFFFFFFF), c(0xFFFFF3E6), 200, Pat.KOI,
                    c(listOf(0xFFE8451C, 0xFFF07B12, 0xFFD92A2A, 0xFFF2A91A)[variant % 4]), c(0xFF151515), 0.85f)
            }
            "discus" -> {
                val morph = listOf(0xFFE5452A, 0xFF1F8FBF, 0xFFE8A11B, 0xFF27A86F)[variant % 4]
                FishLook(1.3f, 512, 512, 560f, 520f, Tail.ROUND, 170f, 150f, Fin.LONG, 70f, Fin.LONG, 70f,
                    darker(c(morph), 0.25f), c(morph), lighter(c(morph), 0.2f), alpha(c(morph), 255), 200, Pat.WAVY,
                    c(0xFF4FD8FF), 0, 1.0f, round = 0.9f)
            }
            "butterfly" -> FishLook(1.4f, 512, 512, 600f, 470f, Tail.ROUND, 180f, 160f, Fin.LONG, 90f, Fin.LONG, 80f,
                c(0xFFE6B800), c(0xFFFFE14D), c(0xFFFFF7C2), c(0xFFFFD21F), 235, Pat.EYESPOT, c(0xFF1A1A1A), Color.WHITE, 0.95f, round = 0.6f)
            "gramma" -> FishLook(2.3f, 512, 256, 700f, 260f, Tail.ROUND, 220f, 140f, Fin.LONG, 80f, Fin.LONG, 60f,
                c(0xFF6A1FB0), c(0xFFA040FF), c(0xFFC890FF), c(0xFFFFD21F), 220, Pat.GRADIENT, c(0xFFA03BFF), c(0xFFFFCF1F), 1.05f)
            "lion" -> FishLook(1.25f, 512, 512, 600f, 260f, Tail.ROUND, 220f, 160f, Fin.SPINY, 380f, Fin.ROUNDED, 150f,
                c(0xFF8C3A1E), c(0xFFE0B49A), c(0xFFF8E8DC), c(0xFFFFE5D6), 120, Pat.LION, c(0xFFA6361C), Color.WHITE, 1.0f, cyShift = 40f)
            "mandarin" -> FishLook(2.2f, 512, 256, 700f, 270f, Tail.ROUND, 200f, 140f, Fin.ROUNDED, 150f, Fin.LONG, 70f,
                c(0xFF0F5E6B), c(0xFF1BA3A0), c(0xFF46C8B0), c(0xFFFF8A1F), 230, Pat.MANDARIN, c(0xFFFF7A10), c(0xFF0B3C80), 1.1f, round = 0.2f)
            "lantern" -> FishLook(2.6f, 512, 256, 700f, 210f, Tail.FORK, 230f, 110f, Fin.LOW, 60f, Fin.LOW, 50f,
                c(0xFF14213A), c(0xFF26385C), c(0xFF4A5E85), c(0xFF6B86B5), 140, Pat.LANTERN, c(0xFF66FFF0), 0, 1.4f)
            "spirit_koi" -> FishLook(2.6f, 512, 256, 730f, 230f, Tail.VEIL, 300f, 190f, Fin.LOW, 80f, Fin.LOW, 40f,
                c(0xAACFEFFF), c(0xC8EAF8FF), c(0xDDFFFFFF), c(0x99BFF4FF), 150, Pat.SPIRIT, c(0xFF5CF2FF), c(0xFFB28CFF), 0.85f, scales = true)
            else -> null
        }
    }

    /** Returns sprite aspect for any species (custom ones included). */
    fun aspect(id: String): Float = when (id) {
        "seahorse" -> 0.5f
        "jelly" -> 0.55f
        "puffer" -> 1.45f
        "axolotl" -> 2.3f
        else -> look(id, 0)?.aspect ?: 2f
    }

    fun tailBase(id: String): Float = when (id) {
        "puffer" -> 0.22f
        "axolotl" -> 0.42f
        "seahorse", "jelly" -> 0f
        else -> look(id, 0)?.tailBase ?: 0.3f
    }

    fun bitmap(id: String, variant: Int): Bitmap = when (id) {
        "seahorse" -> seahorse(variant)
        "jelly" -> jelly(variant)
        "puffer" -> puffer(variant)
        "axolotl" -> axolotl(variant)
        else -> paint(look(id, variant) ?: look("goldfish", 0)!!, Random(id.hashCode() * 7L + variant))
    }

    // ------------------------------------------------------------------ generic fish

    private fun paint(L: FishLook, rnd: Random): Bitmap {
        val lh = 1000f / L.aspect
        val (bmp, c) = ArtKit.canvas(L.bmpW, L.bmpH, 1000f, lh)
        val cy = lh / 2f + L.cyShift
        val nose = 975f
        val tb = nose - L.bodyLen
        val bh = L.bodyH

        val body = bodyPath(nose, tb, cy, bh, L.bodyLen, L.round)

        // fins behind the body
        drawTail(c, L, tb, cy, bh, rnd)
        drawDorsal(c, L, tb, cy, bh, rnd, top = true)
        drawDorsal(c, L, tb, cy, bh, rnd, top = false)
        // pelvic fin
        val pelvic = Path().apply {
            val x = nose - L.bodyLen * 0.42f
            val y = cy + bh * 0.4f
            moveTo(x + 40f, y - 10f)
            quadTo(x - 10f, y + bh * 0.25f, x - 60f, y + bh * 0.28f)
            quadTo(x - 10f, y + bh * 0.05f, x - 30f, y - 15f)
            close()
        }
        finPaint(c, pelvic, L.fin, L.finAlpha, nose - L.bodyLen * 0.42f, cy + bh * 0.3f, rnd)

        // body
        c.drawPath(body, linear(0f, cy - bh * 0.55f, 0f, cy + bh * 0.55f, intArrayOf(L.back, L.base, L.belly), floatArrayOf(0f, 0.45f, 1f)))
        c.save()
        c.clipPath(body)
        drawPattern(c, L, nose, tb, cy, bh, rnd)
        if (L.scales) drawScales(c, tb, nose, cy, bh, L.back)
        // lateral line
        c.drawPath(Path().apply {
            moveTo(nose - L.bodyLen * 0.25f, cy - bh * 0.18f)
            quadTo(nose - L.bodyLen * 0.6f, cy - bh * 0.16f, tb, cy - bh * 0.02f)
        }, stroke(alpha(Color.WHITE, 40), 4f))
        // volume: dark rim + top gloss
        c.drawPath(body, linear(0f, cy - bh * 0.55f, 0f, cy + bh * 0.55f,
            intArrayOf(Color.argb(70, 0, 0, 0), Color.argb(0, 0, 0, 0), Color.argb(0, 0, 0, 0), Color.argb(60, 0, 0, 0)),
            floatArrayOf(0f, 0.3f, 0.75f, 1f)))
        ArtKit.gloss(c, nose - L.bodyLen * 0.42f, cy - bh * 0.22f, L.bodyLen * 0.32f, bh * 0.16f, 120)
        c.restore()
        c.drawPath(body, stroke(alpha(darker(L.back, 0.4f), 110), 4f))

        // gill
        c.drawPath(Path().apply {
            val gx = nose - L.bodyLen * 0.24f
            moveTo(gx + 10f, cy - bh * 0.32f)
            quadTo(gx - 30f, cy, gx + 5f, cy + bh * 0.3f)
        }, stroke(alpha(darker(L.base, 0.45f), 120), 5f))

        // pectoral fin (in front)
        val px = nose - L.bodyLen * 0.3f
        val py = cy + bh * 0.1f
        val pect = Path().apply {
            moveTo(px, py)
            quadTo(px - 70f, py - 20f, px - 110f, py + 40f)
            quadTo(px - 50f, py + 55f, px, py + 12f)
            close()
        }
        finPaint(c, pect, L.fin, (L.finAlpha * 0.8f).toInt(), px, py, rnd)

        // eye
        val ex = nose - L.bodyLen * 0.12f
        val ey = cy - bh * 0.1f
        val er = bh * 0.11f * L.eye
        c.drawCircle(ex, ey, er * 1.15f, fill(alpha(darker(L.base, 0.3f), 180)))
        c.drawCircle(ex, ey, er, radial(ex - er * 0.3f, ey - er * 0.3f, er * 1.3f, intArrayOf(Color.rgb(255, 246, 210), Color.rgb(200, 160, 60))))
        c.drawCircle(ex + er * 0.1f, ey, er * 0.62f, fill(Color.rgb(12, 12, 18)))
        c.drawCircle(ex - er * 0.15f, ey - er * 0.25f, er * 0.22f, fill(Color.argb(230, 255, 255, 255)))
        // mouth
        c.drawPath(Path().apply {
            moveTo(nose - 4f, cy + bh * 0.07f)
            quadTo(nose - 25f, cy + bh * 0.13f, nose - 45f, cy + bh * 0.1f)
        }, stroke(alpha(darker(L.base, 0.5f), 150), 4f))

        if (L.pat == Pat.LANTERN) photophores(c, nose, tb, cy, bh, L.p1)
        if (L.pat == Pat.SPIRIT) spiritGlow(c, body, nose, tb, cy, bh, L)
        if (L.dorsal == Fin.SPINY) lionPectorals(c, nose, L.bodyLen, cy, bh, L)
        return bmp
    }

    private fun bodyPath(nose: Float, tb: Float, cy: Float, bh: Float, len: Float, round: Float): Path = Path().apply {
        val r = round
        moveTo(nose, cy + bh * 0.06f)
        cubicTo(nose - len * (0.04f - r * 0.02f), cy - bh * (0.42f + r * 0.12f), nose - len * (0.42f - r * 0.05f), cy - bh * (0.56f + r * 0.04f), tb + len * (0.22f + r * 0.1f), cy - bh * (0.26f + r * 0.12f))
        quadTo(tb + len * 0.08f, cy - bh * 0.14f, tb, cy - bh * 0.13f)
        lineTo(tb, cy + bh * 0.13f)
        quadTo(tb + len * 0.08f, cy + bh * 0.14f, tb + len * (0.22f + r * 0.1f), cy + bh * (0.26f + r * 0.12f))
        cubicTo(nose - len * (0.42f - r * 0.05f), cy + bh * (0.52f + r * 0.05f), nose - len * (0.06f - r * 0.02f), cy + bh * (0.42f + r * 0.1f), nose, cy + bh * 0.06f)
        close()
    }

    private fun finPaint(c: Canvas, path: Path, color: Int, a: Int, ox: Float, oy: Float, rnd: Random, rays: Boolean = true) {
        val b = RectF()
        path.computeBounds(b, true)
        c.drawPath(path, radial(ox, oy, maxOf(b.width(), b.height()).coerceAtLeast(10f),
            intArrayOf(alpha(color, a), alpha(lighter(color, 0.15f), (a * 0.7f).toInt()), alpha(lighter(color, 0.35f), (a * 0.35f).toInt()))))
        if (rays) {
            c.save()
            c.clipPath(path)
            val rp = stroke(alpha(darker(color, 0.35f), 70), 2.5f)
            val n = 14
            val reach = maxOf(b.width(), b.height()) * 1.3f
            for (i in 0..n) {
                val ang = (i.toFloat() / n) * 2f * PI.toFloat()
                c.drawLine(ox, oy, ox + cos(ang) * reach, oy + sin(ang) * reach, rp)
            }
            c.restore()
        }
        c.drawPath(path, stroke(alpha(Color.WHITE, 45), 2.5f))
    }

    private fun drawTail(c: Canvas, L: FishLook, tb: Float, cy: Float, bh: Float, rnd: Random) {
        val tl = L.tailLen
        val sp = L.tailSpread
        val top = cy - bh * 0.12f
        val bot = cy + bh * 0.12f
        val x0 = tb + 14f
        val p = Path()
        when (L.tail) {
            Tail.FORK -> {
                p.moveTo(x0, top)
                p.quadTo(tb - tl * 0.45f, cy - sp * 0.55f, tb - tl, cy - sp)
                p.quadTo(tb - tl * 0.6f, cy - sp * 0.25f, tb - tl * 0.48f, cy)
                p.quadTo(tb - tl * 0.6f, cy + sp * 0.25f, tb - tl, cy + sp)
                p.quadTo(tb - tl * 0.45f, cy + sp * 0.55f, x0, bot)
            }
            Tail.LYRE -> {
                p.moveTo(x0, top)
                p.quadTo(tb - tl * 0.4f, cy - sp * 0.5f, tb - tl, cy - sp * 1.15f)
                p.quadTo(tb - tl * 0.55f, cy - sp * 0.3f, tb - tl * 0.35f, cy)
                p.quadTo(tb - tl * 0.55f, cy + sp * 0.3f, tb - tl, cy + sp * 1.15f)
                p.quadTo(tb - tl * 0.4f, cy + sp * 0.5f, x0, bot)
            }
            Tail.FAN -> {
                p.moveTo(x0, top)
                p.cubicTo(tb - tl * 0.25f, cy - sp * 1.15f, tb - tl * 1.05f, cy - sp * 1.0f, tb - tl, cy - sp * 0.25f)
                p.quadTo(tb - tl * 0.72f, cy, tb - tl, cy + sp * 0.25f)
                p.cubicTo(tb - tl * 1.05f, cy + sp * 1.0f, tb - tl * 0.25f, cy + sp * 1.15f, x0, bot)
            }
            Tail.ROUND -> {
                p.moveTo(x0, top)
                p.cubicTo(tb - tl * 0.6f, cy - sp, tb - tl * 1.15f, cy - sp * 0.5f, tb - tl, cy)
                p.cubicTo(tb - tl * 1.15f, cy + sp * 0.5f, tb - tl * 0.6f, cy + sp, x0, bot)
            }
            Tail.DELTA -> {
                p.moveTo(x0, top)
                p.quadTo(tb - tl * 0.5f, cy - sp * 0.7f, tb - tl, cy - sp)
                p.quadTo(tb - tl * 1.08f, cy, tb - tl, cy + sp)
                p.quadTo(tb - tl * 0.5f, cy + sp * 0.7f, x0, bot)
            }
            Tail.VEIL -> {
                p.moveTo(x0, top)
                p.cubicTo(tb - tl * 0.35f, cy - sp * 0.95f, tb - tl * 0.85f, cy - sp * 0.75f, tb - tl, cy - sp * 0.05f)
                // rippled trailing edge
                var y = cy - sp * 0.05f
                val steps = 5
                for (i in 1..steps) {
                    val ny = cy - sp * 0.05f + (sp * 1.15f) * i / steps
                    val nx = tb - tl * (1f - 0.04f * i)
                    p.quadTo(nx - 30f, (y + ny) / 2f + 10f, nx, ny)
                    y = ny
                }
                p.cubicTo(tb - tl * 0.55f, cy + sp * 0.95f, tb - 20f, cy + bh * 0.45f, x0, bot)
            }
        }
        p.close()
        finPaint(c, p, L.fin, L.finAlpha, tb + 10f, cy, rnd)
        if (L.finSpots > 0) {
            c.save()
            c.clipPath(p)
            val sp1 = fill(alpha(L.p1, 200))
            val sp2 = fill(alpha(L.p2, 160))
            repeat(L.finSpots) {
                val x = tb - rnd.nextFloat() * tl
                val y = cy + (rnd.nextFloat() - 0.5f) * sp * 2f
                c.drawCircle(x, y, 8f + rnd.nextFloat() * 18f, if (it % 3 == 0) sp2 else sp1)
            }
            c.restore()
        }
        if (L.pat == Pat.LION) {
            c.save(); c.clipPath(p)
            val dp = fill(alpha(L.p1, 150))
            repeat(20) { c.drawCircle(tb - rnd.nextFloat() * tl, cy + (rnd.nextFloat() - 0.5f) * sp * 2f, 7f, dp) }
            c.restore()
        }
    }

    private fun drawDorsal(c: Canvas, L: FishLook, tb: Float, cy: Float, bh: Float, rnd: Random, top: Boolean) {
        val type = if (top) L.dorsal else L.anal
        if (type == Fin.NONE) return
        val h = if (top) L.dorsalH else L.analH
        val s = if (top) -1f else 1f
        val len = L.bodyLen
        val nose = 975f
        val baseY = cy + s * bh * 0.36f
        val p = Path()
        when (type) {
            Fin.LOW -> {
                val xs = tb + len * 0.3f
                val xe = tb + len * 0.62f
                p.moveTo(xe, baseY)
                p.quadTo(xe - (xe - xs) * 0.3f, baseY + s * h * 1.1f, xs - 30f, baseY + s * h)
                p.quadTo(xs, baseY + s * h * 0.3f, xs - 10f, baseY - s * 20f)
            }
            Fin.ROUNDED -> {
                val xs = tb + len * 0.15f
                val xe = tb + len * 0.7f
                p.moveTo(xe, baseY)
                p.cubicTo(xe - 20f, baseY + s * h, xs + 20f, baseY + s * h * 1.1f, xs - 20f, baseY + s * h * 0.35f)
                p.quadTo(xs, baseY, xs, baseY - s * 30f)
            }
            Fin.LONG -> {
                val xs = tb + len * 0.06f
                val xe = tb + len * 0.72f
                p.moveTo(xe, baseY - s * 10f)
                p.cubicTo(xe - 60f, baseY + s * h * 0.9f, xs + 80f, baseY + s * h * 1.1f, xs - 15f, baseY + s * h * 0.5f)
                p.quadTo(xs, baseY, xs + 10f, baseY - s * 30f)
            }
            Fin.TALL -> {
                val xs = tb + len * 0.1f
                val xe = tb + len * 0.6f
                p.moveTo(xe, baseY - s * 10f)
                p.cubicTo(xe - 30f, baseY + s * h * 0.6f, xs + 40f, baseY + s * h * 0.95f, xs - 70f, baseY + s * h)
                p.quadTo(xs + 10f, baseY + s * h * 0.35f, xs, baseY - s * 30f)
            }
            Fin.SAIL -> {
                val xs = tb - 30f
                val xe = tb + len * (if (top) 0.55f else 0.75f)
                p.moveTo(xe, baseY - s * 10f)
                p.cubicTo(xe - 40f, baseY + s * h * 0.8f, xs + 60f, baseY + s * h * 1.15f, xs - 90f, baseY + s * h * 0.9f)
                var x = xs - 90f
                var y = baseY + s * h * 0.9f
                for (i in 1..4) {
                    val nx = x + 25f * i
                    val ny = y - s * h * 0.2f
                    p.quadTo(x - 15f, (y + ny) / 2f, nx, ny)
                    x = nx; y = ny
                }
                p.quadTo(xs + 20f, baseY, xs + 40f, baseY - s * 30f)
            }
            Fin.SPINY -> {
                val xs = tb + len * 0.05f
                val xe = tb + len * 0.75f
                p.moveTo(xe, baseY)
                val n = 11
                for (i in 0..n) {
                    val t = i.toFloat() / n
                    val x = xe - (xe - xs) * t
                    val hh = h * (0.55f + 0.45f * sin(t * PI.toFloat())) * (0.85f + rnd.nextFloat() * 0.3f)
                    p.lineTo(x + 6f, baseY + s * hh * 0.45f)
                    p.lineTo(x - 4f, baseY + s * hh)
                    p.lineTo(x - 18f, baseY + s * hh * 0.45f)
                }
                p.lineTo(xs - 20f, baseY)
                // spines drawn after membrane
            }
            Fin.NONE -> return
        }
        p.close()
        finPaint(c, p, L.fin, L.finAlpha, (tb + nose) / 2f, cy, rnd, rays = type != Fin.SPINY)
        if (type == Fin.SPINY) {
            val xs = tb + len * 0.05f
            val xe = tb + len * 0.75f
            val sp = stroke(alpha(L.p1, 230), 6f)
            val sp2 = stroke(alpha(Color.WHITE, 220), 3f)
            for (i in 0..11) {
                val t = i / 11f
                val x = xe - (xe - xs) * t
                val hh = h * (0.55f + 0.45f * sin(t * PI.toFloat()))
                c.drawLine(x, baseY, x - 8f, baseY + s * hh, sp)
                for (k in 0..3) {
                    val yy = baseY + s * hh * (0.15f + k * 0.22f)
                    c.drawLine(x - 2f, yy, x - 6f, yy + s * 10f, sp2)
                }
            }
        }
    }

    private fun drawScales(c: Canvas, tb: Float, nose: Float, cy: Float, bh: Float, col: Int) {
        val dark = stroke(alpha(darker(col, 0.4f), 32), 2.5f)
        val light = stroke(alpha(Color.WHITE, 30), 2f)
        val step = (bh * 0.16f).coerceAtLeast(16f)
        var row = 0
        var y = cy - bh * 0.6f
        while (y < cy + bh * 0.6f) {
            var x = tb + (if (row % 2 == 0) 0f else step / 2f)
            while (x < nose - (nose - tb) * 0.2f) {
                val r = RectF(x - step / 2f, y - step / 2f, x + step / 2f, y + step / 2f)
                c.drawArc(r, 300f, 120f, false, dark)
                r.offset(2f, -2f)
                c.drawArc(r, 310f, 60f, false, light)
                x += step
            }
            y += step * 0.8f
            row++
        }
    }

    private fun drawPattern(c: Canvas, L: FishLook, nose: Float, tb: Float, cy: Float, bh: Float, rnd: Random) {
        val len = L.bodyLen
        when (L.pat) {
            Pat.NONE -> Unit
            Pat.METALLIC -> {
                c.drawRect(tb, cy - bh, nose, cy + bh, linear(tb, cy - bh * 0.4f, nose, cy + bh * 0.2f,
                    intArrayOf(alpha(L.p1, 0), alpha(L.p1, 90), alpha(Color.WHITE, 60), alpha(L.p1, 0))))
            }
            Pat.NEON -> {
                // red lower rear half
                c.drawRect(tb, cy + bh * 0.02f, nose - len * 0.45f, cy + bh, linear(tb, 0f, nose - len * 0.45f, 0f,
                    intArrayOf(alpha(L.p2, 240), alpha(L.p2, 220), alpha(L.p2, 0)), floatArrayOf(0f, 0.7f, 1f)))
                // electric stripe
                val stripe = Path().apply {
                    moveTo(nose - len * 0.12f, cy - bh * 0.16f)
                    quadTo(nose - len * 0.5f, cy - bh * 0.18f, tb + 10f, cy - bh * 0.04f)
                }
                c.drawPath(stripe, stroke(alpha(L.p1, 90), bh * 0.3f))
                c.drawPath(stripe, stroke(L.p1, bh * 0.15f))
                c.drawPath(stripe, stroke(alpha(Color.WHITE, 140), bh * 0.04f))
            }
            Pat.VBARS -> {
                val bars = listOf(0.12f, 0.42f, 0.72f)
                bars.forEachIndexed { i, t ->
                    val x = nose - len * t
                    val w = if (i == 0) 26f else 34f
                    c.drawPath(Path().apply {
                        moveTo(x - w, cy - bh)
                        quadTo(x + 20f, cy, x - w, cy + bh)
                        lineTo(x + w, cy + bh)
                        quadTo(x + 60f, cy, x + w, cy - bh)
                        close()
                    }, fill(alpha(L.p1, 190)))
                }
            }
            Pat.LION -> {
                var x = tb - 20f
                var i = 0
                while (x < nose) {
                    val w = if (i % 2 == 0) 30f else 18f
                    c.drawPath(Path().apply {
                        moveTo(x, cy - bh); quadTo(x + 25f, cy, x, cy + bh)
                        lineTo(x + w, cy + bh); quadTo(x + w + 25f, cy, x + w, cy - bh); close()
                    }, fill(alpha(if (i % 2 == 0) L.p1 else darker(L.p1, 0.3f), 210)))
                    x += w + 26f
                    i++
                }
            }
            Pat.ZEBRA -> {
                for (k in 0 until 5) {
                    val y = cy - bh * 0.32f + k * bh * 0.16f
                    c.drawPath(Path().apply {
                        moveTo(nose - len * 0.2f, y)
                        quadTo(nose - len * 0.6f, y + 6f, tb - 30f, y + (k - 2) * 4f)
                    }, stroke(alpha(L.p1, 230), bh * 0.07f))
                }
            }
            Pat.CLOWN -> {
                listOf(0.2f to 70f, 0.52f to 80f, 0.95f to 34f).forEach { (t, w) ->
                    val x = nose - len * t
                    val band = Path().apply {
                        moveTo(x - w / 2f, cy - bh)
                        quadTo(x - w / 2f - 40f, cy, x - w / 2f, cy + bh)
                        lineTo(x + w / 2f, cy + bh)
                        quadTo(x + w / 2f - 40f, cy, x + w / 2f, cy - bh)
                        close()
                    }
                    c.drawPath(band, stroke(L.p2, 16f))
                    c.drawPath(band, fill(L.p1))
                }
            }
            Pat.KOI -> {
                val red = fill(alpha(L.p1, 240))
                val blk = fill(alpha(L.p2, 220))
                repeat(4 + rnd.nextInt(3)) {
                    val x = tb + rnd.nextFloat() * len * 0.95f
                    val y = cy - bh * 0.35f + rnd.nextFloat() * bh * 0.5f
                    c.drawPath(ArtKit.blob(x, y, 50f + rnd.nextFloat() * 90f, 30f + rnd.nextFloat() * 50f, rnd, 8, 0.3f), red)
                }
                // head cap (tancho / kohaku style)
                if (rnd.nextBoolean()) c.drawPath(ArtKit.blob(nose - len * 0.15f, cy - bh * 0.25f, 60f, 45f, rnd, 8, 0.2f), red)
                repeat(rnd.nextInt(4)) {
                    val x = tb + rnd.nextFloat() * len * 0.8f
                    val y = cy - bh * 0.3f + rnd.nextFloat() * bh * 0.3f
                    c.drawPath(ArtKit.blob(x, y, 18f + rnd.nextFloat() * 30f, 14f + rnd.nextFloat() * 20f, rnd, 7, 0.3f), blk)
                }
            }
            Pat.SPOTS -> ArtKit.speckle(c, tb, cy - bh * 0.6f, nose - len * 0.15f, cy + bh * 0.3f, 70, alpha(L.p1, 170), 5f, 11f, rnd)
            Pat.TANG -> {
                val palette = Path().apply {
                    moveTo(nose - len * 0.15f, cy - bh * 0.25f)
                    cubicTo(nose - len * 0.5f, cy - bh * 0.45f, tb + len * 0.1f, cy - bh * 0.4f, tb, cy - bh * 0.1f)
                    cubicTo(tb + len * 0.2f, cy - bh * 0.15f, nose - len * 0.6f, cy + bh * 0.1f, nose - len * 0.4f, cy - bh * 0.05f)
                    cubicTo(nose - len * 0.3f, cy - bh * 0.1f, nose - len * 0.2f, cy - bh * 0.05f, nose - len * 0.15f, cy - bh * 0.25f)
                    close()
                }
                c.drawPath(palette, fill(alpha(L.p1, 235)))
                c.drawRect(tb, cy - bh, tb + len * 0.12f, cy + bh, linear(tb, 0f, tb + len * 0.12f, 0f, intArrayOf(L.p2, alpha(L.p2, 0))))
            }
            Pat.GRADIENT -> c.drawRect(tb - 50f, cy - bh, nose, cy + bh, linear(tb, 0f, nose, 0f,
                intArrayOf(L.p2, L.p2, L.p1, L.p1), floatArrayOf(0f, 0.38f, 0.52f, 1f)))
            Pat.WAVY -> {
                for (k in 0 until 9) {
                    val y0 = cy - bh * 0.45f + k * bh * 0.11f
                    c.drawPath(Path().apply {
                        moveTo(tb - 20f, y0)
                        var x = tb - 20f
                        while (x < nose) {
                            quadTo(x + 25f, y0 + (if (((x / 50f).toInt()) % 2 == 0) 14f else -14f), x + 50f, y0)
                            x += 50f
                        }
                    }, stroke(alpha(L.p1, 170), 9f))
                }
            }
            Pat.MANDARIN -> {
                for (k in 0 until 14) {
                    val x = tb + rnd.nextFloat() * len
                    val y = cy + (rnd.nextFloat() - 0.5f) * bh
                    c.drawPath(Path().apply {
                        moveTo(x, y)
                        cubicTo(x + 40f, y - 50f, x + 80f, y + 50f, x + 140f, y - 10f)
                    }, stroke(alpha(L.p2, 200), 18f))
                    c.drawPath(Path().apply {
                        moveTo(x, y)
                        cubicTo(x + 40f, y - 50f, x + 80f, y + 50f, x + 140f, y - 10f)
                    }, stroke(alpha(L.p1, 240), 10f))
                }
            }
            Pat.EYESPOT -> {
                val ex = nose - len * 0.12f
                c.drawPath(Path().apply {
                    moveTo(ex - 30f, cy - bh); quadTo(ex - 10f, cy, ex - 30f, cy + bh)
                    lineTo(ex + 30f, cy + bh); quadTo(ex + 50f, cy, ex + 30f, cy - bh); close()
                }, fill(alpha(L.p1, 230)))
                val sx = tb + len * 0.18f
                val sy = cy - bh * 0.22f
                c.drawCircle(sx, sy, bh * 0.1f, fill(L.p2))
                c.drawCircle(sx, sy, bh * 0.075f, fill(L.p1))
                for (k in 0 until 6) {
                    val y = cy - bh * 0.3f + k * bh * 0.12f
                    c.drawLine(tb, y + 20f, nose - len * 0.25f, y - 20f, stroke(alpha(darker(L.base, 0.3f), 60), 5f))
                }
            }
            Pat.SHIMMER -> {
                c.drawRect(tb - 50f, cy - bh, nose, cy + bh, linear(tb, 0f, nose, 0f,
                    intArrayOf(alpha(L.p2, 230), alpha(L.p2, 120), alpha(L.p1, 60), alpha(L.p1, 200)), floatArrayOf(0f, 0.4f, 0.6f, 1f)))
                for (k in 0 until 6) {
                    val y = cy - bh * 0.3f + k * bh * 0.1f
                    c.drawLine(tb, y, nose - len * 0.2f, y - 5f, stroke(alpha(Color.WHITE, 50), 4f))
                }
            }
            Pat.LANTERN -> Unit
            Pat.SPIRIT -> {
                for (k in 0 until 5) {
                    val x = tb + rnd.nextFloat() * len * 0.8f
                    val y = cy - bh * 0.3f + rnd.nextFloat() * bh * 0.4f
                    c.drawPath(ArtKit.blob(x, y, 40f + rnd.nextFloat() * 50f, 25f + rnd.nextFloat() * 30f, rnd, 8, 0.3f),
                        fill(alpha(if (k % 2 == 0) L.p1 else L.p2, 120)))
                }
            }
        }
    }

    private fun photophores(c: Canvas, nose: Float, tb: Float, cy: Float, bh: Float, col: Int) {
        val n = 9
        for (i in 0 until n) {
            val x = tb + 30f + (nose - tb - 120f) * i / (n - 1)
            val y = cy + bh * 0.28f - (i % 2) * 6f
            c.drawCircle(x, y, 22f, radial(x, y, 22f, intArrayOf(alpha(col, 200), alpha(col, 0))))
            c.drawCircle(x, y, 6f, fill(Color.WHITE))
        }
        val ex = nose - (nose - tb) * 0.12f
        c.drawCircle(ex + 25f, cy - bh * 0.3f, 18f, radial(ex + 25f, cy - bh * 0.3f, 18f, intArrayOf(alpha(col, 230), alpha(col, 0))))
    }

    private fun spiritGlow(c: Canvas, body: Path, nose: Float, tb: Float, cy: Float, bh: Float, L: FishLook) {
        c.drawPath(body, stroke(alpha(L.p1, 90), 14f))
        c.drawPath(body, stroke(alpha(Color.WHITE, 150), 3f))
        // long whiskers (barbels)
        c.drawPath(Path().apply {
            moveTo(nose - 10f, cy + bh * 0.1f)
            cubicTo(nose + 10f, cy + bh * 0.4f, nose - 40f, cy + bh * 0.6f, nose - 10f, cy + bh * 0.8f)
        }, stroke(alpha(L.p1, 200), 4f))
    }

    private fun lionPectorals(c: Canvas, nose: Float, len: Float, cy: Float, bh: Float, L: FishLook) {
        val px = nose - len * 0.32f
        val py = cy + bh * 0.15f
        for (i in 0 until 9) {
            val a = (PI.toFloat() * 0.55f) + i * 0.09f
            val ex = px + cos(a) * 330f
            val ey = py + sin(a) * 330f * 0.9f
            val p = Path().apply {
                moveTo(px, py)
                quadTo((px + ex) / 2f + 20f, (py + ey) / 2f, ex, ey)
                quadTo((px + ex) / 2f - 10f, (py + ey) / 2f + 20f, px - 10f, py + 10f)
                close()
            }
            c.drawPath(p, fill(alpha(L.fin, 110)))
            c.drawPath(Path().apply { moveTo(px, py); quadTo((px + ex) / 2f + 20f, (py + ey) / 2f, ex, ey) },
                stroke(alpha(if (i % 2 == 0) L.p1 else Color.WHITE, 220), 5f))
        }
    }

    // ------------------------------------------------------------------ custom creatures

    private fun puffer(variant: Int): Bitmap {
        val lh = 1000f / 1.45f
        val (bmp, c) = ArtKit.canvas(512, 512, 1000f, lh)
        val rnd = Random(77L + variant)
        val base = listOf(0xFFE3D26A, 0xFFB9D37A, 0xFFE8B86A, 0xFFD0D6E0)[variant % 4].toInt()
        val cx = 560f
        val cy = lh / 2f
        val r = 270f
        // tail
        val tail = Path().apply {
            moveTo(cx - r * 0.85f, cy - 30f)
            quadTo(cx - r * 1.4f, cy - 120f, cx - r * 1.55f, cy - 90f)
            quadTo(cx - r * 1.35f, cy, cx - r * 1.55f, cy + 90f)
            quadTo(cx - r * 1.4f, cy + 120f, cx - r * 0.85f, cy + 30f)
            close()
        }
        finPaint(c, tail, lighter(base, 0.2f), 190, cx - r, cy, rnd)
        // spikes
        val spike = fill(darker(base, 0.35f))
        for (i in 0 until 46) {
            val a = i / 46f * 2f * PI.toFloat()
            val x0 = cx + cos(a) * r * 0.95f
            val y0 = cy + sin(a) * r * 0.9f
            val x1 = cx + cos(a) * r * 1.14f
            val y1 = cy + sin(a) * r * 1.08f
            c.drawPath(Path().apply {
                moveTo(x0 + sin(a) * 9f, y0 - cos(a) * 9f); lineTo(x1, y1); lineTo(x0 - sin(a) * 9f, y0 + cos(a) * 9f); close()
            }, spike)
        }
        // body
        val bodyRect = RectF(cx - r, cy - r * 0.92f, cx + r, cy + r * 0.92f)
        c.drawOval(bodyRect, linear(0f, cy - r, 0f, cy + r, intArrayOf(darker(base, 0.15f), base, Color.rgb(250, 248, 236)), floatArrayOf(0f, 0.5f, 0.78f)))
        c.save()
        c.clipPath(Path().apply { addOval(bodyRect, Path.Direction.CW) })
        ArtKit.speckle(c, cx - r, cy - r, cx + r, cy + r * 0.15f, 60, alpha(darker(base, 0.55f), 170), 7f, 15f, rnd)
        c.drawOval(bodyRect, radial(cx + r * 0.1f, cy - r * 0.1f, r * 1.1f, intArrayOf(Color.argb(0, 0, 0, 0), Color.argb(0, 0, 0, 0), Color.argb(80, 0, 0, 0)), floatArrayOf(0f, 0.7f, 1f)))
        ArtKit.gloss(c, cx - r * 0.1f, cy - r * 0.55f, r * 0.55f, r * 0.22f, 140)
        c.restore()
        // fins
        val pect = Path().apply { moveTo(cx + 40f, cy + 20f); quadTo(cx - 60f, cy - 20f, cx - 90f, cy + 60f); quadTo(cx - 20f, cy + 90f, cx + 40f, cy + 40f); close() }
        finPaint(c, pect, lighter(base, 0.3f), 170, cx + 40f, cy + 30f, rnd)
        // eye: big & cute
        val ex = cx + r * 0.5f
        val ey = cy - r * 0.25f
        c.drawCircle(ex, ey, 70f, fill(Color.rgb(250, 250, 240)))
        c.drawCircle(ex + 10f, ey, 48f, radial(ex, ey, 50f, intArrayOf(Color.rgb(40, 90, 60), Color.rgb(10, 20, 15))))
        c.drawCircle(ex - 8f, ey - 20f, 16f, fill(Color.WHITE))
        // mouth
        c.drawPath(Path().apply { moveTo(cx + r * 0.92f, cy + 30f); quadTo(cx + r * 1.0f, cy + 50f, cx + r * 0.9f, cy + 65f) }, stroke(darker(base, 0.5f), 8f))
        return bmp
    }

    private fun seahorse(variant: Int): Bitmap {
        val lw = 1000f
        val lh = 2000f
        val (bmp, c) = ArtKit.canvas(256, 512, lw, lh)
        val col = listOf(0xFFF2B33D, 0xFFE8682A, 0xFFB565D9, 0xFFF4E3B0)[variant % 4].toInt()
        // spine curve points (head top -> tail curl)
        val pts = ArrayList<FloatArray>()
        fun seg(x0: Float, y0: Float, x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float, n: Int) {
            for (i in 0..n) {
                val t = i / n.toFloat()
                val u = 1 - t
                val x = u * u * u * x0 + 3 * u * u * t * x1 + 3 * u * t * t * x2 + t * t * t * x3
                val y = u * u * u * y0 + 3 * u * u * t * y1 + 3 * u * t * t * y2 + t * t * t * y3
                pts.add(floatArrayOf(x, y))
            }
        }
        seg(560f, 330f, 330f, 520f, 380f, 900f, 560f, 1150f, 40)
        seg(560f, 1150f, 700f, 1350f, 520f, 1600f, 420f, 1680f, 30)
        seg(420f, 1680f, 300f, 1760f, 360f, 1900f, 470f, 1850f, 20)
        seg(470f, 1850f, 560f, 1800f, 500f, 1720f, 450f, 1760f, 10)
        val n = pts.size
        // dorsal fin
        val df = Path().apply {
            moveTo(370f, 820f); quadTo(150f, 900f, 230f, 1060f); quadTo(330f, 1020f, 420f, 1000f); close()
        }
        finPaint(c, df, lighter(col, 0.35f), 170, 400f, 900f, Random(3))
        // trunk as tapered circles
        for (i in 0 until n) {
            val t = i / (n - 1f)
            val w = when {
                t < 0.12f -> 120f + t * 600f
                t < 0.45f -> 190f - (t - 0.12f) * 120f
                else -> (150f - (t - 0.45f) * 250f).coerceAtLeast(18f)
            }
            val (x, y) = pts[i].let { it[0] to it[1] }
            c.drawCircle(x, y, w, radial(x - w * 0.35f, y - w * 0.2f, w * 1.3f, intArrayOf(lighter(col, 0.35f), col, darker(col, 0.35f))))
        }
        // ridges
        val ridge = stroke(alpha(darker(col, 0.45f), 150), 7f)
        for (i in 6 until n - 6 step 3) {
            val (x, y) = pts[i].let { it[0] to it[1] }
            val (x2, y2) = pts[i + 1].let { it[0] to it[1] }
            val dx = x2 - x
            val dy = y2 - y
            val l = kotlin.math.sqrt(dx * dx + dy * dy).coerceAtLeast(0.01f)
            val nx = -dy / l
            val ny = dx / l
            val t = i / (n - 1f)
            val w = if (t < 0.45f) 170f else (150f - (t - 0.45f) * 250f).coerceAtLeast(18f)
            c.drawLine(x - nx * w * 0.9f, y - ny * w * 0.9f, x + nx * w * 0.9f, y + ny * w * 0.9f, ridge)
        }
        // head + snout
        c.drawPath(Path().apply {
            moveTo(520f, 260f); quadTo(700f, 250f, 900f, 330f); lineTo(910f, 400f); quadTo(720f, 400f, 600f, 470f); close()
        }, linear(520f, 260f, 520f, 470f, intArrayOf(lighter(col, 0.3f), col, darker(col, 0.3f))))
        c.drawCircle(560f, 330f, 150f, radial(520f, 280f, 190f, intArrayOf(lighter(col, 0.4f), col, darker(col, 0.3f))))
        // coronet
        for (i in 0 until 4) c.drawCircle(470f + i * 35f, 190f - (i % 2) * 25f, 26f, fill(darker(col, 0.15f)))
        // eye
        c.drawCircle(610f, 310f, 42f, fill(Color.rgb(250, 246, 220)))
        c.drawCircle(618f, 312f, 28f, fill(Color.rgb(20, 20, 30)))
        c.drawCircle(605f, 298f, 10f, fill(Color.WHITE))
        ArtKit.speckle(c, 380f, 300f, 700f, 1500f, 70, alpha(Color.WHITE, 120), 5f, 10f, Random(variant.toLong()))
        return bmp
    }

    private fun jelly(variant: Int): Bitmap {
        val lw = 1000f
        val lh = 1000f / 0.55f
        val (bmp, c) = ArtKit.canvas(256, 512, lw, lh)
        val tint = listOf(0xFFB9A7FF, 0xFFFFB3E6, 0xFF9EE7FF, 0xFFFFD9A8)[variant % 4].toInt()
        val rnd = Random(91L + variant)
        val cx = 500f
        val rimY = 520f
        // tentacles
        for (i in 0 until 26) {
            val x = 90f + i * 32f + rnd.nextFloat() * 10f
            val len = 700f + rnd.nextFloat() * 500f
            val p = Path().apply {
                moveTo(x, rimY)
                cubicTo(x + 40f, rimY + len * 0.3f, x - 50f, rimY + len * 0.6f, x + 20f, rimY + len)
            }
            c.drawPath(p, stroke(alpha(lighter(tint, 0.4f), 120), 5f))
        }
        // oral arms
        for (k in 0 until 4) {
            val x = cx - 90f + k * 60f
            val p = Path().apply {
                moveTo(x, rimY - 20f)
                cubicTo(x - 80f, rimY + 250f, x + 90f, rimY + 450f, x - 30f, rimY + 720f)
                cubicTo(x + 60f, rimY + 450f, x - 20f, rimY + 250f, x + 40f, rimY - 20f)
                close()
            }
            c.drawPath(p, fill(alpha(tint, 110)))
            c.drawPath(p, stroke(alpha(Color.WHITE, 90), 4f))
        }
        // bell
        val bell = Path().apply {
            moveTo(60f, rimY)
            cubicTo(60f, 40f, 940f, 40f, 940f, rimY)
            var x = 940f
            while (x > 60f) {
                quadTo(x - 22f, rimY + 34f, x - 44f, rimY)
                x -= 44f
            }
            close()
        }
        c.drawPath(bell, radial(cx, 260f, 520f, intArrayOf(alpha(Color.WHITE, 190), alpha(lighter(tint, 0.3f), 150), alpha(tint, 110))))
        // gonads (four horseshoes)
        val g = stroke(alpha(ArtKit.mix(tint, Color.rgb(255, 120, 200), 0.5f), 220), 26f)
        listOf(-1, 1).forEach { sx ->
            listOf(0, 1).forEach { sy ->
                val ox = cx + sx * 110f
                val oy = 300f + sy * 120f
                c.drawArc(RectF(ox - 70f, oy - 60f, ox + 70f, oy + 60f), 200f, 300f, false, g)
            }
        }
        c.drawPath(bell, stroke(alpha(Color.WHITE, 200), 6f))
        ArtKit.gloss(c, cx - 160f, 200f, 170f, 70f, 150)
        return bmp
    }

    private fun axolotl(variant: Int): Bitmap {
        val lh = 1000f / 2.3f
        val (bmp, c) = ArtKit.canvas(512, 256, 1000f, lh)
        val col = listOf(0xFFFFB6CC, 0xFFFFE3EA, 0xFF8B8F7A, 0xFFF2D06B)[variant % 4].toInt()
        val gill = listOf(0xFFE0457B, 0xFFFF7AA5, 0xFF5C6B3A, 0xFFE09A3A)[variant % 4].toInt()
        val cy = lh * 0.55f
        // tail with fin
        val tail = Path().apply {
            moveTo(430f, cy - 60f)
            cubicTo(260f, cy - 150f, 90f, cy - 90f, 20f, cy + 10f)
            cubicTo(90f, cy + 70f, 260f, cy + 110f, 430f, cy + 60f)
            close()
        }
        c.drawPath(tail, fill(alpha(lighter(col, 0.3f), 200)))
        c.drawPath(tail, stroke(alpha(darker(col, 0.25f), 120), 4f))
        // legs
        val leg = fill(darker(col, 0.08f))
        listOf(470f, 760f).forEach { x ->
            c.drawPath(Path().apply { moveTo(x, cy + 40f); quadTo(x - 30f, cy + 110f, x - 60f, cy + 120f); lineTo(x - 20f, cy + 125f); quadTo(x + 10f, cy + 100f, x + 30f, cy + 40f); close() }, leg)
        }
        // body
        val body = Path().apply {
            moveTo(380f, cy - 50f)
            cubicTo(520f, cy - 95f, 700f, cy - 95f, 800f, cy - 80f)
            cubicTo(960f, cy - 110f, 1000f, cy + 20f, 940f, cy + 70f)
            cubicTo(850f, cy + 110f, 560f, cy + 90f, 380f, cy + 55f)
            close()
        }
        c.drawPath(body, linear(0f, cy - 100f, 0f, cy + 100f, intArrayOf(darker(col, 0.1f), col, lighter(col, 0.3f))))
        ArtKit.gloss(c, 700f, cy - 55f, 200f, 30f, 120)
        ArtKit.speckle(c, 420f, cy - 70f, 900f, cy + 30f, 25, alpha(darker(col, 0.3f), 90), 4f, 8f, Random(5))
        // gills (3 fronds)
        for (k in 0 until 3) {
            val bx = 820f - k * 25f
            val by = cy - 60f + k * 30f
            val ex = bx - 120f + k * 10f
            val ey = by - 130f + k * 60f
            c.drawLine(bx, by, ex, ey, stroke(gill, 14f))
            for (j in 1..5) {
                val t = j / 6f
                val x = bx + (ex - bx) * t
                val y = by + (ey - by) * t
                c.drawLine(x, y, x - 25f, y - 25f, stroke(alpha(gill, 220), 7f))
                c.drawLine(x, y, x + 15f, y - 30f, stroke(alpha(gill, 200), 7f))
            }
        }
        // face
        c.drawCircle(905f, cy - 30f, 16f, fill(Color.rgb(25, 20, 30)))
        c.drawCircle(900f, cy - 36f, 5f, fill(Color.WHITE))
        c.drawPath(Path().apply { moveTo(930f, cy + 30f); quadTo(960f, cy + 45f, 985f, cy + 20f) }, stroke(darker(col, 0.45f), 6f))
        return bmp
    }
}
