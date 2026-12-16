package com.example.wallpaper

import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.safety.CrashGuard
import com.example.ui.glass.DemoAuroraBackdrop

@Composable
fun VideoWallpaperBackdrop(
    videoVersion: Int,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val videoFile = remember(videoVersion) { VideoWallpaperManager.getActiveVideoFile(context) }

    if (videoFile == null) {
        DemoAuroraBackdrop(modifier = modifier)
        return
    }

    var mediaPlayer by remember(videoFile.absolutePath, videoVersion) { mutableStateOf<MediaPlayer?>(null) }
    var activeSurface by remember(videoFile.absolutePath, videoVersion) { mutableStateOf<Surface?>(null) }

    DisposableEffect(lifecycleOwner, mediaPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            CrashGuard.safeCall("video_lifecycle_$event", Unit) {
                when (event) {
                    Lifecycle.Event.ON_PAUSE -> if (mediaPlayer?.isPlaying == true) mediaPlayer?.pause()
                    Lifecycle.Event.ON_RESUME -> if (mediaPlayer?.isPlaying == false) mediaPlayer?.start()
                    else -> Unit
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    DisposableEffect(videoFile.absolutePath, videoVersion) {
        onDispose {
            CrashGuard.safeCall("video_backdrop_dispose", Unit) {
                mediaPlayer?.let { mp ->
                    if (mp.isPlaying) mp.stop()
                    mp.reset()
                    mp.release()
                }
                activeSurface?.release()
            }
            mediaPlayer = null
            activeSurface = null
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        DemoAuroraBackdrop(modifier = Modifier.fillMaxSize())

        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                TextureView(ctx).apply {
                    val tv = this
                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                        override fun onSurfaceTextureAvailable(
                            surfaceTexture: SurfaceTexture,
                            width: Int,
                            height: Int
                        ) {
                            CrashGuard.safeCall("video_texture_init", Unit) {
                                val surf = Surface(surfaceTexture)
                                activeSurface = surf
                                val mp = MediaPlayer().apply {
                                    setDataSource(videoFile.absolutePath)
                                    setSurface(surf)
                                    isLooping = true
                                    setVolume(0f, 0f)
                                    setOnVideoSizeChangedListener { _, vw, vh ->
                                        applyCenterCropTransform(tv, tv.width, tv.height, vw, vh)
                                    }
                                    setOnPreparedListener { player ->
                                        applyCenterCropTransform(
                                            tv,
                                            tv.width,
                                            tv.height,
                                            player.videoWidth,
                                            player.videoHeight
                                        )
                                        player.start()
                                    }
                                    setOnErrorListener { _, _, _ -> true }
                                    prepareAsync()
                                }
                                mediaPlayer = mp
                            }
                        }

                        override fun onSurfaceTextureSizeChanged(
                            surface: SurfaceTexture,
                            width: Int,
                            height: Int
                        ) {
                            val mp = mediaPlayer ?: return
                            applyCenterCropTransform(tv, width, height, mp.videoWidth, mp.videoHeight)
                        }

                        override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                            CrashGuard.safeCall("video_texture_destroy", Unit) {
                                mediaPlayer?.let { mp ->
                                    if (mp.isPlaying) mp.stop()
                                    mp.reset()
                                    mp.release()
                                }
                                activeSurface?.release()
                            }
                            mediaPlayer = null
                            activeSurface = null
                            return true
                        }

                        override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
                    }
                }
            }
        )
    }
}

private fun applyCenterCropTransform(
    textureView: TextureView,
    viewWidth: Int,
    viewHeight: Int,
    videoWidth: Int,
    videoHeight: Int
) {
    if (viewWidth <= 0 || viewHeight <= 0 || videoWidth <= 0 || videoHeight <= 0) return
    val viewRatio = viewWidth.toFloat() / viewHeight.toFloat()
    val videoRatio = videoWidth.toFloat() / videoHeight.toFloat()

    val scaleX: Float
    val scaleY: Float
    if (videoRatio > viewRatio) {
        scaleX = videoRatio / viewRatio
        scaleY = 1f
    } else {
        scaleX = 1f
        scaleY = viewRatio / videoRatio
    }

    val matrix = Matrix()
    matrix.setScale(scaleX, scaleY, viewWidth / 2f, viewHeight / 2f)
    textureView.setTransform(matrix)
}
