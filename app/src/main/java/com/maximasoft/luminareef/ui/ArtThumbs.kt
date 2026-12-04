package com.maximasoft.luminareef.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import com.maximasoft.luminareef.domain.model.Catalog
import com.maximasoft.luminareef.render.art.DecorArt
import com.maximasoft.luminareef.render.art.FishArt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Turns the procedural art into UI thumbnails (cached). */
object ArtThumbs {
    private val cache = LruCache<String, ImageBitmap>(160)

    suspend fun get(id: String, variant: Int = 0): ImageBitmap? = withContext(Dispatchers.Default) {
        val key = "$id:$variant"
        cache.get(key) ?: run {
            val bmp = make(id, variant) ?: return@run null
            val w = 256
            val h = (256f * bmp.height / bmp.width).toInt().coerceAtLeast(1)
            val aspect = aspectOf(id)
            // undo the non-uniform bitmap scaling so the thumb has the true aspect
            val tw = if (aspect >= 1f) w else (w * aspect).toInt().coerceAtLeast(1)
            val th = if (aspect >= 1f) (w / aspect).toInt().coerceAtLeast(1) else w
            val scaled = Bitmap.createScaledBitmap(bmp, tw, th, true)
            if (scaled != bmp) bmp.recycle()
            val img = scaled.asImageBitmap()
            cache.put(key, img)
            if (h < 0) null else img
        }
    }

    private fun aspectOf(id: String): Float =
        Catalog.decorById(id)?.aspect ?: if (Catalog.speciesById(id) != null) FishArt.aspect(id) else 1f

    private fun make(id: String, variant: Int): Bitmap? {
        Catalog.speciesById(id)?.let { return FishArt.bitmap(id, variant) }
        Catalog.decorById(id)?.let { return DecorArt.bitmap(it) }
        Catalog.substrates.firstOrNull { it.id == id }?.let { s -> return swatch(s.base.toInt(), s.accent.toInt(), true) }
        Catalog.waters.firstOrNull { it.id == id }?.let { w -> return swatch(w.top.toInt(), w.deep.toInt(), false) }
        return null
    }

    private fun swatch(a: Int, b: Int, dots: Boolean): Bitmap {
        val bmp = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = LinearGradient(0f, 0f, 0f, 256f, a, b, Shader.TileMode.CLAMP)
        c.drawRoundRect(8f, 8f, 248f, 248f, 40f, 40f, p)
        if (dots) {
            val r = java.util.Random(a.toLong())
            val dp = Paint(Paint.ANTI_ALIAS_FLAG)
            repeat(160) {
                dp.color = if (it % 2 == 0) b else android.graphics.Color.argb(120, 255, 255, 255)
                c.drawCircle(20f + r.nextFloat() * 216f, 20f + r.nextFloat() * 216f, 3f + r.nextFloat() * 7f, dp)
            }
        } else {
            val hp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.argb(70, 255, 255, 255) }
            for (k in 0 until 4) c.drawRect(40f + k * 50f, 8f, 62f + k * 50f, 200f, hp)
        }
        return bmp
    }

    fun file(path: String): ImageBitmap? = cache.get("file:$path") ?: runCatching {
        BitmapFactory.decodeFile(path)?.asImageBitmap()?.also { cache.put("file:$path", it) }
    }.getOrNull()
}

@Composable
fun ArtImage(id: String, modifier: Modifier = Modifier, variant: Int = 0) {
    val img by produceState<ImageBitmap?>(null, id, variant) { value = ArtThumbs.get(id, variant) }
    img?.let { Image(it, contentDescription = null, modifier = modifier, contentScale = ContentScale.Fit) }
}
