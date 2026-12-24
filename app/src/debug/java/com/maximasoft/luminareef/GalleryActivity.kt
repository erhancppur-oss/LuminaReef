package com.maximasoft.luminareef

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Bundle
import android.util.Log
import com.maximasoft.luminareef.domain.model.Catalog
import com.maximasoft.luminareef.render.reef3d.ThumbStudio
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File

/** adb shell am start -n <pkg>/com.maximasoft.luminareef.GalleryActivity --es set fish --ei v 0  -> files/gallery.png */
class GalleryActivity : Activity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val v = intent.getIntExtra("v", 0); val set = intent.getStringExtra("set") ?: "fish"
        val ids = if (set == "fish") Catalog.species.map { it.id } else if (set == "decor") Catalog.decor.map { it.id } else set.split(",")
        val cols = if (ids.size > 9) 6 else 3; val px = if (ids.size > 9) 360 else 640
        CoroutineScope(Dispatchers.Default).launch {
            val rows = (ids.size + cols - 1) / cols
            val sheet = Bitmap.createBitmap(cols * px, rows * px, Bitmap.Config.ARGB_8888); val c = Canvas(sheet); c.drawColor(0xFF2A4A58.toInt())
            ids.forEachIndexed { i, id -> ThumbStudio.render(id, v, px)?.let { c.drawBitmap(it, (i % cols) * px.toFloat(), (i / cols) * px.toFloat(), null) } }
            File(filesDir, "gallery.png").outputStream().use { sheet.compress(Bitmap.CompressFormat.PNG, 100, it) }
            Log.i("Reef3D", "gallery done $set"); finish()
        }
    }
}
