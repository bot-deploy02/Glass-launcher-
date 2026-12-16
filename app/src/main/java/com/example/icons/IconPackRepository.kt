package com.example.icons

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Xml
import com.example.safety.CrashGuard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.zip.ZipInputStream

class IconPackRepository(private val context: Context) {

    private val mappingCache = ConcurrentHashMap<String, AppFilterMapping>()

    private val iconPackActions = listOf(
        "org.adw.launcher.THEMES",
        "com.novalauncher.THEME",
        "com.gau.go.launcherex.theme",
        "com.anddoes.launcher.THEME",
        "com.teslacoilsw.launcher.THEME"
    )

    private val importedPacksRoot: File
        get() = File(context.filesDir, "imported_icon_packs").apply { mkdirs() }

    private val customIconsRoot: File
        get() = File(context.filesDir, "custom_app_icons").apply { mkdirs() }

    suspend fun loadInstalledApps(): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        CrashGuard.safeCall("load_installed_apps", emptyList()) {
            val pm = context.packageManager
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            val resolveInfos = pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
            val seen = HashSet<String>()
            resolveInfos.mapNotNull { info ->
                val activityInfo = info.activityInfo ?: return@mapNotNull null
                val pkg = activityInfo.packageName ?: return@mapNotNull null
                val cls = activityInfo.name ?: return@mapNotNull null
                if (pkg == context.packageName) return@mapNotNull null
                val component = "$pkg/$cls"
                if (!seen.add(component)) return@mapNotNull null
                val label = CrashGuard.safeCall("app_label", pkg) {
                    info.loadLabel(pm)?.toString()?.trim()?.ifEmpty { pkg } ?: pkg
                }
                val isSystem = (activityInfo.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                InstalledAppInfo(
                    packageName = pkg,
                    activityName = cls,
                    componentName = component,
                    label = label,
                    isSystemApp = isSystem
                )
            }.sortedBy { it.label.lowercase() }
        }
    }

    suspend fun discoverIconPacks(): List<IconPackInfo> = withContext(Dispatchers.IO) {
        CrashGuard.safeCall("discover_icon_packs", emptyList()) {
            val pm = context.packageManager
            val discovered = LinkedHashMap<String, IconPackInfo>()

            iconPackActions.forEach { action ->
                val intent = Intent(action)
                val matches = CrashGuard.safeCall("query_icon_pack_$action", emptyList()) {
                    pm.queryIntentActivities(intent, 0)
                }
                matches.forEach { resolveInfo ->
                    val pkg = resolveInfo.activityInfo?.packageName ?: return@forEach
                    if (!discovered.containsKey(pkg) && pkg != context.packageName) {
                        val label = CrashGuard.safeCall("pack_label", pkg) {
                            resolveInfo.loadLabel(pm)?.toString()?.trim()?.ifEmpty { pkg } ?: pkg
                        }
                        val mapping = getOrLoadMapping(pkg)
                        discovered[pkg] = IconPackInfo(
                            packageName = pkg,
                            label = label,
                            mappedCount = mapping.componentToDrawable.size,
                            isImportedArchive = false
                        )
                    }
                }
            }

            // Also include locally imported ZIP icon packs
            importedPacksRoot.listFiles()?.filter { it.isDirectory }?.forEach { dir ->
                val id = "$LOCAL_PACK_PREFIX${dir.name}"
                val metaFile = File(dir, "pack_meta.json")
                val label = CrashGuard.safeCall("local_pack_label", dir.name) {
                    if (metaFile.exists()) {
                        JSONObject(metaFile.readText()).optString("label", dir.name)
                    } else dir.name
                }
                val mapping = getOrLoadMapping(id)
                val count = maxOf(mapping.componentToDrawable.size, mapping.distinctDrawables.size)
                discovered[id] = IconPackInfo(
                    packageName = id,
                    label = label,
                    mappedCount = count,
                    isImportedArchive = true
                )
            }

            discovered.values.sortedBy { it.label.lowercase() }
        }
    }

    suspend fun importIconPackFromZip(uri: Uri): Result<IconPackInfo> = withContext(Dispatchers.IO) {
        try {
            val rawName = resolveDisplayName(uri)?.substringBeforeLast('.')?.trim()
                ?.ifBlank { null } ?: "Imported Pack"
            val packId = "zip_${System.currentTimeMillis()}"
            val packDir = File(importedPacksRoot, packId).apply { mkdirs() }
            val packCanonical = packDir.canonicalPath + File.separator

            var entryCount = 0
            var totalBytes = 0L
            val maxEntries = 2500
            val maxBytes = 60L * 1024L * 1024L

            context.contentResolver.openInputStream(uri)?.use { rawStream ->
                ZipInputStream(rawStream).use { zip ->
                    var entry = zip.nextEntry
                    while (entry != null) {
                        if (!entry.isDirectory) {
                            entryCount++
                            if (entryCount > maxEntries) {
                                packDir.deleteRecursively()
                                return@withContext Result.failure(IllegalArgumentException("Archive contains too many files"))
                            }

                            val fileName = File(entry.name).name.lowercase()
                            val isAllowed = fileName == "appfilter.xml" ||
                                fileName.endsWith(".png") ||
                                fileName.endsWith(".webp") ||
                                fileName.endsWith(".jpg") ||
                                fileName.endsWith(".jpeg")

                            if (isAllowed && fileName.isNotBlank()) {
                                val outFile = if (fileName == "appfilter.xml") {
                                    File(packDir, "appfilter.xml")
                                } else {
                                    File(File(packDir, "icons").apply { mkdirs() }, fileName)
                                }
                                if (!outFile.canonicalPath.startsWith(packCanonical)) {
                                    packDir.deleteRecursively()
                                    return@withContext Result.failure(SecurityException("Invalid archive path"))
                                }

                                FileOutputStream(outFile).use { out ->
                                    val buffer = ByteArray(8192)
                                    while (true) {
                                        val r = zip.read(buffer)
                                        if (r <= 0) break
                                        totalBytes += r
                                        if (totalBytes > maxBytes) {
                                            packDir.deleteRecursively()
                                            return@withContext Result.failure(IllegalArgumentException("Archive exceeds 60 MB limit"))
                                        }
                                        out.write(buffer, 0, r)
                                    }
                                }
                            }
                        }
                        zip.closeEntry()
                        entry = zip.nextEntry
                    }
                }
            } ?: return@withContext Result.failure(IllegalStateException("Unable to read ZIP file"))

            val mapping = parseLocalPackMapping(packDir)
            if (mapping.distinctDrawables.isEmpty()) {
                packDir.deleteRecursively()
                return@withContext Result.failure(IllegalArgumentException("No icon images or appfilter.xml found in ZIP"))
            }

            val meta = JSONObject().put("label", rawName)
            File(packDir, "pack_meta.json").writeText(meta.toString())

            val id = "$LOCAL_PACK_PREFIX$packId"
            mappingCache[id] = mapping
            Result.success(
                IconPackInfo(
                    packageName = id,
                    label = rawName,
                    mappedCount = maxOf(mapping.componentToDrawable.size, mapping.distinctDrawables.size),
                    isImportedArchive = true
                )
            )
        } catch (t: Throwable) {
            CrashGuard.recordWarning("import_zip_pack", t)
            Result.failure(t)
        }
    }

    suspend fun importCustomAppIconImage(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return@withContext Result.failure(IllegalArgumentException("Unreadable image file"))
            }

            var sample = 1
            while (bounds.outWidth / sample > 384 || bounds.outHeight / sample > 384) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            val decoded = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return@withContext Result.failure(IllegalStateException("Could not decode image"))

            val scaled = Bitmap.createScaledBitmap(decoded, 168, 168, true)
            if (scaled !== decoded) decoded.recycle()

            val fileName = "custom_${UUID.randomUUID()}.png"
            val outFile = File(customIconsRoot, fileName)
            FileOutputStream(outFile).use { out ->
                scaled.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            Result.success("$FILE_ICON_PREFIX$fileName")
        } catch (t: Throwable) {
            CrashGuard.recordWarning("import_custom_icon_image", t)
            Result.failure(t)
        }
    }

    fun loadCustomFileIconBitmap(fileSpec: String): Bitmap? {
        return CrashGuard.safeCall("load_custom_file_icon", null) {
            val name = fileSpec.removePrefix(FILE_ICON_PREFIX).trim()
            val file = File(customIconsRoot, name)
            if (!file.exists()) return@safeCall null
            BitmapFactory.decodeFile(file.absolutePath)
        }
    }

    suspend fun getOrLoadMapping(packPackage: String): AppFilterMapping = withContext(Dispatchers.IO) {
        mappingCache[packPackage]?.let { return@withContext it }
        val parsed = if (packPackage.startsWith(LOCAL_PACK_PREFIX)) {
            val dir = File(importedPacksRoot, packPackage.removePrefix(LOCAL_PACK_PREFIX))
            parseLocalPackMapping(dir)
        } else {
            parseAppFilterSafely(packPackage)
        }
        mappingCache[packPackage] = parsed
        parsed
    }

    fun clearCache() {
        mappingCache.clear()
    }

    private fun parseLocalPackMapping(packDir: File): AppFilterMapping {
        return CrashGuard.safeCall("parse_local_pack", AppFilterMapping()) {
            val iconsDir = File(packDir, "icons")
            val availableFiles = iconsDir.listFiles()
                ?.filter { it.isFile }
                ?.map { it.nameWithoutExtension.lowercase() }
                .orEmpty()

            val xmlFile = File(packDir, "appfilter.xml")
            val parsedXml = if (xmlFile.exists()) {
                FileInputStream(xmlFile).use { input ->
                    val parser = Xml.newPullParser().apply { setInput(input, "UTF-8") }
                    parseXmlPullParser(parser)
                }
            } else {
                AppFilterMapping()
            }

            parsedXml.copy(extraDrawables = availableFiles)
        }
    }

    private fun parseAppFilterSafely(packPackage: String): AppFilterMapping {
        return CrashGuard.safeCall("parse_appfilter_$packPackage", AppFilterMapping()) {
            val res = context.packageManager.getResourcesForApplication(packPackage)
            val xmlResId = res.getIdentifier("appfilter", "xml", packPackage)
            if (xmlResId != 0) {
                res.getXml(xmlResId).use { parser ->
                    return@safeCall parseXmlPullParser(parser)
                }
            }
            val assets = res.assets
            val stream: InputStream? = CrashGuard.safeCall("open_asset_appfilter", null) {
                assets.open("appfilter.xml")
            }
            stream?.use { input ->
                val parser = Xml.newPullParser().apply {
                    setInput(input, "UTF-8")
                }
                return@safeCall parseXmlPullParser(parser)
            }
            AppFilterMapping()
        }
    }

    private fun parseXmlPullParser(parser: XmlPullParser): AppFilterMapping {
        val componentMap = HashMap<String, String>()
        val iconBacks = mutableListOf<String>()
        var iconMask: String? = null
        var iconUpon: String? = null
        var scaleFactor = 0.86f

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            if (eventType == XmlPullParser.START_TAG) {
                when (parser.name?.lowercase()) {
                    "item" -> {
                        val rawComponent = parser.getAttributeValue(null, "component")
                        val drawable = parser.getAttributeValue(null, "drawable")
                        if (!rawComponent.isNullOrBlank() && !drawable.isNullOrBlank()) {
                            val normalized = normalizeComponentInfo(rawComponent)
                            if (normalized.isNotEmpty()) {
                                componentMap[normalized] = drawable.trim()
                            }
                        }
                    }
                    "iconback" -> {
                        for (i in 0 until parser.attributeCount) {
                            val attrVal = parser.getAttributeValue(i)
                            if (!attrVal.isNullOrBlank()) {
                                iconBacks.add(attrVal.trim())
                            }
                        }
                    }
                    "iconmask" -> {
                        iconMask = parser.getAttributeValue(null, "img1")
                            ?: parser.getAttributeValue(null, "img")
                    }
                    "iconupon" -> {
                        iconUpon = parser.getAttributeValue(null, "img1")
                            ?: parser.getAttributeValue(null, "img")
                    }
                    "scale" -> {
                        val rawScale = parser.getAttributeValue(null, "factor")
                        rawScale?.toFloatOrNull()?.let { parsed ->
                            scaleFactor = parsed.coerceIn(0.45f, 1.15f)
                        }
                    }
                }
            }
            eventType = parser.next()
        }

        return AppFilterMapping(
            componentToDrawable = componentMap,
            iconBacks = iconBacks,
            iconMask = iconMask,
            iconUpon = iconUpon,
            scaleFactor = scaleFactor
        )
    }

    fun normalizeComponentInfo(raw: String): String {
        val trimmed = raw.trim()
        val inner = if (trimmed.startsWith("ComponentInfo{") && trimmed.endsWith("}")) {
            trimmed.substring("ComponentInfo{".length, trimmed.length - 1)
        } else {
            trimmed
        }
        return inner.trim().lowercase()
    }

    fun loadSystemAppBitmap(app: InstalledAppInfo, maxSizePx: Int = 160): Bitmap? {
        return CrashGuard.safeCall("load_system_icon_${app.packageName}", null) {
            val pm = context.packageManager
            val drawable = try {
                pm.getActivityIcon(ComponentName(app.packageName, app.activityName))
            } catch (_: Throwable) {
                pm.getApplicationIcon(app.packageName)
            }
            drawableToBoundedBitmap(drawable, maxSizePx)
        }
    }

    fun loadPackDrawableBitmap(
        packPackage: String,
        drawableName: String,
        maxSizePx: Int = 160
    ): Bitmap? {
        if (packPackage.startsWith(LOCAL_PACK_PREFIX)) {
            return CrashGuard.safeCall("load_local_drawable_${packPackage}_$drawableName", null) {
                val dir = File(File(importedPacksRoot, packPackage.removePrefix(LOCAL_PACK_PREFIX)), "icons")
                val clean = drawableName.substringBeforeLast('.').trim().lowercase()
                val match = listOf("png", "webp", "jpg", "jpeg")
                    .map { ext -> File(dir, "$clean.$ext") }
                    .firstOrNull { it.exists() }
                    ?: return@safeCall null
                val raw = BitmapFactory.decodeFile(match.absolutePath) ?: return@safeCall null
                if (raw.width > maxSizePx || raw.height > maxSizePx) {
                    Bitmap.createScaledBitmap(raw, maxSizePx, maxSizePx, true)
                } else {
                    raw
                }
            }
        }

        return CrashGuard.safeCall("load_pack_drawable_${packPackage}_$drawableName", null) {
            val res: Resources = context.packageManager.getResourcesForApplication(packPackage)
            val cleanName = drawableName.substringBeforeLast('.').trim()
            val resId = res.getIdentifier(cleanName, "drawable", packPackage)
                .takeIf { it != 0 }
                ?: res.getIdentifier(cleanName, "mipmap", packPackage)
            if (resId == 0) return@safeCall null
            val drawable = res.getDrawable(resId, null) ?: return@safeCall null
            drawableToBoundedBitmap(drawable, maxSizePx)
        }
    }

    fun drawableToBoundedBitmap(drawable: Drawable, maxSizePx: Int = 160): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val src = drawable.bitmap
            if (src.width <= maxSizePx && src.height <= maxSizePx && src.width > 0 && src.height > 0) {
                return src.copy(Bitmap.Config.ARGB_8888, false)
            }
        }
        val intrinsicW = drawable.intrinsicWidth.takeIf { it > 0 } ?: maxSizePx
        val intrinsicH = drawable.intrinsicHeight.takeIf { it > 0 } ?: maxSizePx
        val scale = minOf(
            maxSizePx.toFloat() / intrinsicW.toFloat(),
            maxSizePx.toFloat() / intrinsicH.toFloat(),
            1f
        )
        val targetW = (intrinsicW * scale).toInt().coerceIn(48, maxSizePx)
        val targetH = (intrinsicH * scale).toInt().coerceIn(48, maxSizePx)
        val bitmap = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, targetW, targetH)
        drawable.draw(canvas)
        return bitmap
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return CrashGuard.safeCall("resolve_uri_name", null) {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        }
    }
}
