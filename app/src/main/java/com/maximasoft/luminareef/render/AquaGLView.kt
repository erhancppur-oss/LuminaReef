package com.maximasoft.luminareef.render

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.opengl.GLSurfaceView

/** GLSurfaceView hosting the aquarium. Tilt (accelerometer) drives a gentle parallax. */
@SuppressLint("ViewConstructor")
class AquaGLView(context: Context, val scene: AquaScene) : GLSurfaceView(context), SensorEventListener {

    val renderer = AquaRenderer(scene)
    private val sensors = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private var tilt = 0f
    var tiltEnabled = true
        set(value) {
            field = value
            if (!value) scene.post { it.tiltX = 0f }
        }

    init {
        setEGLContextClientVersion(2)
        setEGLConfigChooser(8, 8, 8, 8, 0, 0)
        preserveEGLContextOnPause = true
        setRenderer(renderer)
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    fun setQuality(fps: Int, scale: Float) {
        renderer.targetFps = fps
        renderer.renderScale = scale
    }

    fun capture(cb: (Bitmap) -> Unit) {
        renderer.captureRequest = cb
    }

    override fun onResume() {
        super.onResume()
        sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let {
            sensors.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
    }

    override fun onPause() {
        sensors.unregisterListener(this)
        super.onPause()
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (!tiltEnabled) return
        val x = (-event.values[0] / 4f).coerceIn(-1f, 1f)
        tilt += (x - tilt) * 0.08f
        val t = tilt
        scene.post { it.tiltX = t }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
