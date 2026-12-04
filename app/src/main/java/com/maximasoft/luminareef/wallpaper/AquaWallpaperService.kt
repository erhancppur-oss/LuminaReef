package com.maximasoft.luminareef.wallpaper

import android.content.Context
import android.opengl.GLSurfaceView
import android.service.wallpaper.WallpaperService
import android.view.MotionEvent
import android.view.SurfaceHolder
import com.maximasoft.luminareef.domain.model.Aquarium
import com.maximasoft.luminareef.domain.repository.AquariumRepository
import com.maximasoft.luminareef.domain.repository.SettingsRepository
import com.maximasoft.luminareef.render.AquaRenderer
import com.maximasoft.luminareef.render.AquaScene
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Live wallpaper: the user's chosen tank, rendered by the same GL engine at a battery-friendly 30 fps. */
@AndroidEntryPoint
class AquaWallpaperService : WallpaperService() {

    @Inject lateinit var aquariums: AquariumRepository
    @Inject lateinit var settingsRepo: SettingsRepository

    override fun onCreateEngine(): Engine = AquaEngine()

    inner class AquaEngine : Engine() {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
        private val scene = AquaScene()
        private var view: WallpaperGLView? = null
        private var w = 1f
        private var h = 1f

        override fun onCreate(surfaceHolder: SurfaceHolder) {
            super.onCreate(surfaceHolder)
            setTouchEventsEnabled(true)
            view = WallpaperGLView(this@AquaWallpaperService).also {
                it.renderer.targetFps = 30
                it.renderer.renderScale = 0.75f
            }
            scope.launch {
                settingsRepo.settings.collectLatest { s ->
                    scene.env = scene.env.copy(timeOfDay = s.timeOfDay, weather = s.weather, season = s.season)
                    val id = if (s.wallpaperAquariumId != 0L) s.wallpaperAquariumId else s.activeAquariumId
                    val a = (if (id != 0L) aquariums.get(id) else null) ?: Aquarium.starter("Lumina Reef")
                    scene.post { it.setAquarium(a) }
                }
            }
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            w = width.toFloat(); h = height.toFloat()
        }

        override fun onVisibilityChanged(visible: Boolean) {
            super.onVisibilityChanged(visible)
            if (visible) view?.onResume() else view?.onPause()
        }

        override fun onTouchEvent(event: MotionEvent) {
            if (event.actionMasked == MotionEvent.ACTION_UP && event.eventTime - event.downTime < 250) {
                val x = event.x / h
                scene.post { it.dropFood(x) }
            } else if (event.actionMasked == MotionEvent.ACTION_MOVE) {
                val x = event.x / h; val y = event.y / h
                scene.post { it.touch(x, y) }
            }
            super.onTouchEvent(event)
        }

        override fun onDestroy() {
            scope.cancel()
            view?.onDetached()
            view = null
            super.onDestroy()
        }

        /** GLSurfaceView that draws into the wallpaper's surface instead of a window. */
        inner class WallpaperGLView(context: Context) : GLSurfaceView(context) {
            val renderer = AquaRenderer(scene)
            init {
                setEGLContextClientVersion(2)
                setEGLConfigChooser(8, 8, 8, 8, 0, 0)
                preserveEGLContextOnPause = true
                setRenderer(renderer)
                renderMode = RENDERMODE_CONTINUOUSLY
            }
            override fun getHolder(): SurfaceHolder = surfaceHolder
            fun onDetached() = super.onDetachedFromWindow()
        }
    }
}
