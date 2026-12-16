package com.example.wallpaper

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.example.safety.CrashGuard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object VideoWallpaperManager {

    private const val WALLPAPER_DIR = "wallpapers"
    private const val ACTIVE_VIDEO_NAME = "active_live_wallpaper.mp4"
    private const val MAX_VIDEO_BYTES = 250L * 1024L * 1024L

    fun getActiveVideoFile(context: Context): File? {
        val file = File(File(context.filesDir, WALLPAPER_DIR), ACTIVE_VIDEO_NAME)
        return if (file.exists() && file.length() > 0L) file else null
    }

    suspend fun importVideoFromUri(context: Context, uri: Uri): Result<File> = withContext(Dispatchers.IO) {
        try {
            val dir = File(context.filesDir, WALLPAPER_DIR).apply { mkdirs() }
            val tempFile = File(dir, "temp_import.mp4")
            val targetFile = File(dir, ACTIVE_VIDEO_NAME)

            var totalBytes = 0L
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        totalBytes += read
                        if (totalBytes > MAX_VIDEO_BYTES) {
                            tempFile.delete()
                            return@withContext Result.failure(
                                IllegalArgumentException("Video exceeds 250 MB safety limit")
                            )
                        }
                        output.write(buffer, 0, read)
                    }
                }
            } ?: return@withContext Result.failure(IllegalStateException("Could not open selected video"))

            if (totalBytes == 0L) {
                tempFile.delete()
                return@withContext Result.failure(IllegalStateException("Selected video is empty"))
            }

            // Validate video has readable video stream before swapping
            val retriever = MediaMetadataRetriever()
            val validVideo = try {
                retriever.setDataSource(tempFile.absolutePath)
                val hasVideo = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO)
                hasVideo != null
            } catch (t: Throwable) {
                CrashGuard.recordWarning("validate_video", t)
                false
            } finally {
                runCatching { retriever.release() }
            }

            if (!validVideo) {
                tempFile.delete()
                return@withContext Result.failure(IllegalArgumentException("Unsupported or unreadable video format"))
            }

            if (targetFile.exists()) targetFile.delete()
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }

            Result.success(targetFile)
        } catch (t: Throwable) {
            CrashGuard.recordWarning("import_video_wallpaper", t)
            Result.failure(t)
        }
    }

    fun clearVideoWallpaper(context: Context) {
        CrashGuard.safeCall("clear_video_wallpaper", Unit) {
            val file = File(File(context.filesDir, WALLPAPER_DIR), ACTIVE_VIDEO_NAME)
            if (file.exists()) file.delete()
        }
    }

    fun buildSystemLiveWallpaperIntent(context: Context): Intent {
        val component = ComponentName(context, GlassVideoWallpaperService::class.java)
        return Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
            putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, component)
        }
    }
}
