package com.example.wallpaper

import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.media.MediaPlayer
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import com.example.safety.CrashGuard

class GlassVideoWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine = VideoWallpaperEngine()

    inner class VideoWallpaperEngine : Engine() {
        private var mediaPlayer: MediaPlayer? = null
        private var surfaceReady = false
        private var currentVideoPath: String? = null

        override fun onSurfaceCreated(holder: SurfaceHolder) {
            super.onSurfaceCreated(holder)
            surfaceReady = true
            startOrReloadVideo(holder)
        }

        override fun onVisibilityChanged(visible: Boolean) {
            super.onVisibilityChanged(visible)
            CrashGuard.safeCall("wallpaper_visibility", Unit) {
                if (visible) {
                    val file = VideoWallpaperManager.getActiveVideoFile(applicationContext)
                    if (file != null && file.absolutePath != currentVideoPath && surfaceReady) {
                        startOrReloadVideo(surfaceHolder)
                    } else if (mediaPlayer?.isPlaying == false) {
                        mediaPlayer?.start()
                    }
                } else {
                    if (mediaPlayer?.isPlaying == true) {
                        mediaPlayer?.pause()
                    }
                }
            }
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            surfaceReady = false
            releasePlayer()
            super.onSurfaceDestroyed(holder)
        }

        override fun onDestroy() {
            releasePlayer()
            super.onDestroy()
        }

        private fun startOrReloadVideo(holder: SurfaceHolder) {
            releasePlayer()
            val file = VideoWallpaperManager.getActiveVideoFile(applicationContext)
            if (file == null) {
                drawFallbackCanvas(holder)
                return
            }

            currentVideoPath = file.absolutePath
            CrashGuard.safeCall("wallpaper_media_player", Unit) {
                val player = MediaPlayer().apply {
                    setDataSource(file.absolutePath)
                    setSurface(holder.surface)
                    isLooping = true
                    setVolume(0f, 0f)
                    setVideoScalingMode(MediaPlayer.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING)
                    setOnErrorListener { _, _, _ ->
                        releasePlayer()
                        drawFallbackCanvas(holder)
                        true
                    }
                    setOnPreparedListener { mp ->
                        if (surfaceReady && isVisible) {
                            mp.start()
                        }
                    }
                    prepareAsync()
                }
                mediaPlayer = player
            }
        }

        private fun drawFallbackCanvas(holder: SurfaceHolder) {
            CrashGuard.safeCall("wallpaper_fallback_canvas", Unit) {
                val canvas = holder.lockCanvas() ?: return@safeCall
                try {
                    val paint = Paint().apply {
                        shader = LinearGradient(
                            0f,
                            0f,
                            canvas.width.toFloat(),
                            canvas.height.toFloat(),
                            intArrayOf(
                                Color.rgb(6, 15, 36),
                                Color.rgb(16, 44, 86),
                                Color.rgb(10, 22, 48)
                            ),
                            null,
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRect(0f, 0f, canvas.width.toFloat(), canvas.height.toFloat(), paint)
                } finally {
                    holder.unlockCanvasAndPost(canvas)
                }
            }
        }

        private fun releasePlayer() {
            CrashGuard.safeCall("wallpaper_release_player", Unit) {
                mediaPlayer?.let { mp ->
                    if (mp.isPlaying) mp.stop()
                    mp.reset()
                    mp.release()
                }
            }
            mediaPlayer = null
            currentVideoPath = null
        }
    }
}
