package com.example.icons

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.util.LruCache
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.safety.CrashGuard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

class GlassifyProcessor(private val repository: IconPackRepository) {

    private val iconCache = LruCache<String, ImageBitmap>(360)
    @Volatile
    private var cachedSettingsBitmap: Bitmap? = null

    fun invalidateCache() {
        iconCache.evictAll()
    }

    fun peekCachedIcon(
        app: InstalledAppInfo,
        selectedPackPackage: String?,
        perAppIconOverride: String?,
        glassifyEnabled: Boolean,
        tintColorArgb: Long
    ): ImageBitmap? {
        val cacheKey = "${app.componentName}|${selectedPackPackage ?: ""}|${perAppIconOverride ?: ""}|$glassifyEnabled|$tintColorArgb"
        return iconCache.get(cacheKey)
    }

    suspend fun resolveAppIcon(
        app: InstalledAppInfo,
        selectedPackPackage: String?,
        perAppIconOverride: String?,
        glassifyEnabled: Boolean,
        tintColorArgb: Long
    ): ImageBitmap? = withContext(Dispatchers.Default) {
        val cacheKey = "${app.componentName}|${selectedPackPackage ?: ""}|${perAppIconOverride ?: ""}|$glassifyEnabled|$tintColorArgb"
        iconCache.get(cacheKey)?.let { return@withContext it }

        val processed = CrashGuard.safeCall("glassify_${app.packageName}", null) {
            if (app.isBuiltInSettings && perAppIconOverride.isNullOrBlank()) {
                val settingsBmp = cachedSettingsBitmap ?: renderIosSettingsBitmap().also { cachedSettingsBitmap = it }
                val finalBmp = if (glassifyEnabled) applyGlassifyEffect(settingsBmp, tintColorArgb, isFullBleedIos = true) else settingsBmp
                return@safeCall finalBmp.asImageBitmap()
            }

            var baseBitmap: Bitmap? = null
            var activeMapping: AppFilterMapping? = null
            var activePackPkg: String? = null

            if (!perAppIconOverride.isNullOrBlank()) {
                if (perAppIconOverride.startsWith(FILE_ICON_PREFIX)) {
                    baseBitmap = repository.loadCustomFileIconBitmap(perAppIconOverride)
                } else {
                    val parts = perAppIconOverride.split(":", limit = 2)
                    if (parts.size == 2) {
                        val overridePack = parts[0]
                        val overrideDrawable = parts[1]
                        baseBitmap = repository.loadPackDrawableBitmap(overridePack, overrideDrawable)
                        activePackPkg = overridePack
                    }
                }
            }

            if (baseBitmap == null && !selectedPackPackage.isNullOrBlank()) {
                val mapping = repository.getOrLoadMapping(selectedPackPackage)
                activeMapping = mapping
                activePackPkg = selectedPackPackage
                val normalizedKey = app.componentName.lowercase()
                val mappedDrawable = mapping.componentToDrawable[normalizedKey]
                if (!mappedDrawable.isNullOrBlank()) {
                    baseBitmap = repository.loadPackDrawableBitmap(selectedPackPackage, mappedDrawable)
                }
            }

            val isUnthemedSystemIcon = baseBitmap == null
            if (baseBitmap == null) {
                baseBitmap = repository.loadSystemAppBitmap(app)
            }
            val source = baseBitmap ?: return@safeCall null

            val maskedOrComposited = if (isUnthemedSystemIcon && activeMapping != null && activePackPkg != null &&
                (activeMapping.iconBacks.isNotEmpty() || activeMapping.iconMask != null || activeMapping.iconUpon != null)
            ) {
                applyIconPackTemplate(source, activePackPkg, activeMapping)
            } else {
                source
            }

            val finalBitmap = if (glassifyEnabled) {
                applyGlassifyEffect(maskedOrComposited, tintColorArgb, isFullBleedIos = false)
            } else {
                clipToIosSquircle(maskedOrComposited)
            }
            finalBitmap.asImageBitmap()
        }

        if (processed != null) {
            iconCache.put(cacheKey, processed)
        }
        processed
    }

    private fun renderIosSettingsBitmap(): Bitmap {
        val size = 168
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, size.toFloat(),
                Color.rgb(212, 217, 226),
                Color.rgb(138, 144, 156),
                Shader.TileMode.CLAMP
            )
        }
        val radius = size * 0.2237f
        val rect = RectF(0f, 0f, size.toFloat(), size.toFloat())
        canvas.drawRoundRect(rect, radius, radius, bgPaint)

        val cx = size / 2f
        val cy = size / 2f

        // Dark machined inner dial
        val dialPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(42, 46, 54)
        }
        canvas.drawCircle(cx, cy, size * 0.36f, dialPaint)

        // Outer metallic gear ring with teeth
        val gearPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, cy - size * 0.32f, 0f, cy + size * 0.32f,
                Color.rgb(245, 247, 250),
                Color.rgb(168, 174, 186),
                Shader.TileMode.CLAMP
            )
            style = Paint.Style.STROKE
            strokeWidth = size * 0.085f
        }
        canvas.drawCircle(cx, cy, size * 0.27f, gearPaint)

        val toothPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(228, 232, 240)
            strokeCap = Paint.Cap.ROUND
            strokeWidth = size * 0.065f
        }
        val teeth = 12
        for (i in 0 until teeth) {
            val angle = (2.0 * PI * i) / teeth
            val r1 = size * 0.28f
            val r2 = size * 0.355f
            canvas.drawLine(
                (cx + cos(angle) * r1).toFloat(),
                (cy + sin(angle) * r1).toFloat(),
                (cx + cos(angle) * r2).toFloat(),
                (cy + sin(angle) * r2).toFloat(),
                toothPaint
            )
        }

        // Inner spokes
        val spokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(212, 217, 226)
            strokeWidth = size * 0.055f
            strokeCap = Paint.Cap.ROUND
        }
        for (i in 0 until 3) {
            val angle = (2.0 * PI * i) / 3.0 - PI / 2.0
            canvas.drawLine(
                cx,
                cy,
                (cx + cos(angle) * size * 0.24f).toFloat(),
                (cy + sin(angle) * size * 0.24f).toFloat(),
                spokePaint
            )
        }

        val hubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(240, 243, 248)
        }
        canvas.drawCircle(cx, cy, size * 0.095f, hubPaint)
        val innerPin = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(72, 78, 90)
        }
        canvas.drawCircle(cx, cy, size * 0.045f, innerPin)

        return bmp
    }

    private fun clipToIosSquircle(source: Bitmap): Bitmap {
        val size = 168
        val output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val bounds = RectF(0f, 0f, size.toFloat(), size.toFloat())
        val radius = size * 0.2237f
        val clipPath = Path().apply {
            addRoundRect(bounds, radius, radius, Path.Direction.CW)
        }
        canvas.clipPath(clipPath)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(source, null, bounds, paint)
        return output
    }

    private fun applyIconPackTemplate(
        source: Bitmap,
        packPkg: String,
        mapping: AppFilterMapping
    ): Bitmap {
        val size = 168
        val result = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        val backName = mapping.iconBacks.firstOrNull()
        val backBitmap = backName?.let { repository.loadPackDrawableBitmap(packPkg, it, size) }
        if (backBitmap != null) {
            canvas.drawBitmap(backBitmap, null, RectF(0f, 0f, size.toFloat(), size.toFloat()), paint)
        }

        val fgLayer = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val fgCanvas = Canvas(fgLayer)
        val pad = size * (1f - mapping.scaleFactor) * 0.5f
        fgCanvas.drawBitmap(source, null, RectF(pad, pad, size - pad, size - pad), paint)

        val maskBitmap = mapping.iconMask?.let { repository.loadPackDrawableBitmap(packPkg, it, size) }
        if (maskBitmap != null) {
            val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)
            }
            fgCanvas.drawBitmap(maskBitmap, null, RectF(0f, 0f, size.toFloat(), size.toFloat()), maskPaint)
        }

        canvas.drawBitmap(fgLayer, 0f, 0f, paint)

        val uponBitmap = mapping.iconUpon?.let { repository.loadPackDrawableBitmap(packPkg, it, size) }
        if (uponBitmap != null) {
            canvas.drawBitmap(uponBitmap, null, RectF(0f, 0f, size.toFloat(), size.toFloat()), paint)
        }

        return result
    }

    private fun applyGlassifyEffect(
        source: Bitmap,
        tintColorArgb: Long,
        isFullBleedIos: Boolean
    ): Bitmap {
        val size = 168
        val output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val bounds = RectF(1.5f, 1.5f, size - 1.5f, size - 1.5f)
        val radius = size * 0.2237f

        val clipPath = Path().apply {
            addRoundRect(bounds, radius, radius, Path.Direction.CW)
        }

        canvas.save()
        canvas.clipPath(clipPath)

        val tintRgb = tintColorArgb.toInt()
        val r = Color.red(tintRgb)
        val g = Color.green(tintRgb)
        val b = Color.blue(tintRgb)

        if (isFullBleedIos) {
            val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(source, null, bounds, iconPaint)
        } else {
            val topTint = Color.argb(135, (r + 255) / 2, (g + 255) / 2, (b + 255) / 2)
            val bottomTint = Color.argb(165, (r * 0.35f).toInt(), (g * 0.38f).toInt(), (b * 0.48f).toInt())

            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, size.toFloat(), size.toFloat(),
                    intArrayOf(topTint, Color.argb(128, 22, 34, 58), bottomTint),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(bounds, bgPaint)

            val bloomPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    size * 0.28f, size * 0.22f, size * 0.72f,
                    intArrayOf(Color.argb(85, 255, 255, 255), Color.TRANSPARENT),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(bounds, bloomPaint)

            val inset = size * 0.12f
            val iconRect = RectF(inset, inset, size - inset, size - inset)
            val iconClip = Path().apply {
                addRoundRect(iconRect, radius * 0.78f, radius * 0.78f, Path.Direction.CW)
            }
            canvas.save()
            canvas.clipPath(iconClip)
            val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(source, null, iconRect, iconPaint)
            canvas.restore()
        }

        // iOS Liquid Glass top specular gloss arc
        val glossPath = Path().apply {
            moveTo(0f, 0f)
            lineTo(size.toFloat(), 0f)
            lineTo(size.toFloat(), size * 0.40f)
            quadTo(size * 0.5f, size * 0.50f, 0f, size * 0.32f)
            close()
        }
        val glossPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, size * 0.48f,
                Color.argb(72, 255, 255, 255),
                Color.argb(4, 255, 255, 255),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawPath(glossPath, glossPaint)

        // Crisp 1.5px liquid glass rim highlight
        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.8f
            shader = LinearGradient(
                0f, 0f, size.toFloat(), size.toFloat(),
                intArrayOf(
                    Color.argb(210, 255, 255, 255),
                    Color.argb(65, r, g, b),
                    Color.argb(125, 255, 255, 255)
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(bounds, radius, radius, rimPaint)

        canvas.restore()
        return output
    }
}

@Composable
fun GlassAppIcon(
    app: InstalledAppInfo,
    processor: GlassifyProcessor,
    selectedPackPackage: String?,
    perAppIconOverride: String?,
    glassifyEnabled: Boolean,
    tintColorArgb: Long,
    modifier: Modifier = Modifier
) {
    val initialBitmap = remember(
        app.componentName,
        selectedPackPackage,
        perAppIconOverride,
        glassifyEnabled,
        tintColorArgb
    ) {
        processor.peekCachedIcon(
            app = app,
            selectedPackPackage = selectedPackPackage,
            perAppIconOverride = perAppIconOverride,
            glassifyEnabled = glassifyEnabled,
            tintColorArgb = tintColorArgb
        )
    }

    var bitmap by remember(
        app.componentName,
        selectedPackPackage,
        perAppIconOverride,
        glassifyEnabled,
        tintColorArgb
    ) { mutableStateOf(initialBitmap) }

    LaunchedEffect(
        app.componentName,
        selectedPackPackage,
        perAppIconOverride,
        glassifyEnabled,
        tintColorArgb
    ) {
        if (bitmap == null) {
            bitmap = withContext(Dispatchers.Default) {
                processor.resolveAppIcon(
                    app = app,
                    selectedPackPackage = selectedPackPackage,
                    perAppIconOverride = perAppIconOverride,
                    glassifyEnabled = glassifyEnabled,
                    tintColorArgb = tintColorArgb
                )
            }
        }
    }

    val currentBitmap = bitmap
    val revealedAlpha by animateFloatAsState(
        targetValue = if (currentBitmap != null) 1f else 0f,
        animationSpec = tween(durationMillis = if (initialBitmap != null) 0 else 160),
        label = "iconRevealAlpha"
    )
    if (currentBitmap != null) {
        Image(
            bitmap = currentBitmap,
            contentDescription = app.label,
            contentScale = ContentScale.Fit,
            modifier = modifier.graphicsLayer { alpha = revealedAlpha }
        )
    } else {
        val fallbackColor = remember(app.packageName) {
            val palette = listOf(
                androidx.compose.ui.graphics.Color(0xFF0A84FF),
                androidx.compose.ui.graphics.Color(0xFF30D158),
                androidx.compose.ui.graphics.Color(0xFF5E5CE6),
                androidx.compose.ui.graphics.Color(0xFFFF9F0A)
            )
            palette[abs(app.packageName.hashCode()) % palette.size]
        }
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(14.dp))
                .background(fallbackColor.copy(alpha = 0.85f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = app.label.take(1).uppercase(),
                color = androidx.compose.ui.graphics.Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp
            )
        }
    }
}
