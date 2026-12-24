package com.maximasoft.luminareef.render

import android.app.ActivityManager
import android.content.Context
import android.graphics.Bitmap
import android.opengl.GLSurfaceView
import com.maximasoft.luminareef.render.reef3d.ReefRenderer3

/** What the views need from a tank renderer, whichever generation it is. */
interface ReefRenderer : GLSurfaceView.Renderer {
    /** Frame cap; 0 = uncapped (vsync). */
    var targetFps: Int
    /** Scene render-target scale (lower = faster). */
    var renderScale: Float
    /** Set to receive one screenshot of the next frame (called on the GL thread). */
    var captureRequest: ((Bitmap) -> Unit)?

    companion object {
        /** Debug builds fall back to the ES 2 engine when files/es2 exists, to test old phones. */
        private fun forcedOld(c: Context) = c.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE != 0 && java.io.File(c.filesDir, "es2").exists()

        fun es3(context: Context): Boolean = !forcedOld(context) &&
            (context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).deviceConfigurationInfo.reqGlEsVersion >= 0x30000

        /** 3D engine on OpenGL ES 3 phones, the light 2D engine on older ones. Configures [view] too. */
        fun attach(view: GLSurfaceView, scene: AquaScene): ReefRenderer {
            val es3 = es3(view.context)
            view.setEGLContextClientVersion(if (es3) 3 else 2)
            view.setEGLConfigChooser(8, 8, 8, 8, 0, 0)
            view.preserveEGLContextOnPause = true
            val r: ReefRenderer = if (es3) ReefRenderer3(scene) else AquaRenderer(scene)
            view.setRenderer(r)
            view.renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
            return r
        }
    }
}
