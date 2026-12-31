package com.example.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.engine.DrawingEngine
import com.example.model.AppSettings
import com.example.model.BackgroundType
import com.example.model.InputMode
import com.example.model.LayerBlendMode
import com.example.model.LayerData
import com.example.model.LocalProjectMeta
import com.example.model.ThemeMode
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

/**
 * Armazenamento local offline em filesDir (camadas em PNG + metadados JSON),
 * autosave de rascunho, exportação PNG/JPG para Galeria via MediaStore,
 * compartilhamento via FileProvider e configurações locais.
 */
class LocalProjectStorage(private val context: Context) {

    private val projectsRoot: File
        get() = File(context.filesDir, "nyart_projects").apply { if (!exists()) mkdirs() }

    private val prefs by lazy {
        context.getSharedPreferences("nyart_prefs", Context.MODE_PRIVATE)
    }

    fun loadSettings(): AppSettings {
        val modeName = prefs.getString("theme_mode", ThemeMode.AUTO.name) ?: ThemeMode.AUTO.name
        val themeMode = ThemeMode.entries.firstOrNull { it.name == modeName } ?: ThemeMode.AUTO
        val savedInputName = prefs.getString("input_mode", null)
        val inputMode = if (savedInputName != null) {
            InputMode.entries.firstOrNull { it.name == savedInputName } ?: InputMode.ALL
        } else {
            if (prefs.getBoolean("stylus_only", false)) InputMode.STYLUS_ONLY else InputMode.ALL
        }
        return AppSettings(
            themeMode = themeMode,
            inputMode = inputMode,
            palmRejection = prefs.getBoolean("palm_rejection", true),
            palmSensitivity = prefs.getFloat("palm_sensitivity", 0.55f),
            lockZoomWhilePainting = prefs.getBoolean("lock_zoom_while_painting", false),
            defaultStabilizer = prefs.getInt("default_stabilizer", 3).coerceIn(0, 10)
        )
    }

    fun saveSettings(settings: AppSettings) {
        prefs.edit()
            .putString("theme_mode", settings.themeMode.name)
            .putString("input_mode", settings.inputMode.name)
            .putBoolean("stylus_only", settings.stylusOnly)
            .putBoolean("palm_rejection", settings.palmRejection)
            .putFloat("palm_sensitivity", settings.palmSensitivity)
            .putBoolean("lock_zoom_while_painting", settings.lockZoomWhilePainting)
            .putInt("default_stabilizer", settings.defaultStabilizer.coerceIn(0, 10))
            .apply()
    }

    fun getLastProjectId(): String? = prefs.getString("last_project_id", null)

    fun setLastProjectId(projectId: String?) {
        prefs.edit().putString("last_project_id", projectId).apply()
    }

    fun getPendingDeleteIds(): Set<String> {
        return prefs.getStringSet("pending_cloud_deletes", emptySet())?.toSet() ?: emptySet()
    }

    fun addPendingDeleteId(projectId: String) {
        val set = getPendingDeleteIds().toMutableSet()
        set.add(projectId)
        prefs.edit().putStringSet("pending_cloud_deletes", set).apply()
    }

    fun removePendingDeleteId(projectId: String) {
        val set = getPendingDeleteIds().toMutableSet()
        set.remove(projectId)
        prefs.edit().putStringSet("pending_cloud_deletes", set).apply()
    }

    fun saveProject(
        projectId: String,
        name: String,
        width: Int,
        height: Int,
        backgroundType: BackgroundType,
        backgroundColor: Int,
        layers: List<LayerData>,
        createdAtMillis: Long,
        pendingSync: Boolean,
        syncedToCloud: Boolean
    ): LocalProjectMeta {
        val dir = File(projectsRoot, projectId).apply { if (!exists()) mkdirs() }
        val now = System.currentTimeMillis()

        // Salva cada camada como PNG lossless
        val layersJson = JSONArray()
        val keptFiles = mutableSetOf("project.json", "thumb.png")
        layers.forEachIndexed { index, layer ->
            val fileName = "layer_${layer.id}.png"
            keptFiles.add(fileName)
            val file = File(dir, fileName)
            FileOutputStream(file).use { out ->
                layer.bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            layersJson.put(
                JSONObject().apply {
                    put("id", layer.id)
                    put("name", layer.name)
                    put("visible", layer.visible)
                    put("locked", layer.locked)
                    put("alphaLock", layer.alphaLock)
                    put("clipping", layer.clipping)
                    put("blendMode", layer.blendMode.name)
                    put("opacity", layer.opacity.toDouble())
                    put("orderIndex", index)
                    put("fileName", fileName)
                }
            )
        }

        // Remove arquivos de camadas excluídas
        dir.listFiles()?.forEach { f ->
            if (f.name !in keptFiles) f.delete()
        }

        // Gera miniatura do projeto (máximo 360px)
        val composite = DrawingEngine.compositeProject(
            layers = layers,
            width = width,
            height = height,
            backgroundType = backgroundType,
            backgroundColor = backgroundColor
        )
        val thumbFile = File(dir, "thumb.png")
        val maxSide = 360f
        val scale = minOf(maxSide / width, maxSide / height, 1f)
        val thumbW = (width * scale).toInt().coerceAtLeast(1)
        val thumbH = (height * scale).toInt().coerceAtLeast(1)
        val thumbBmp = Bitmap.createScaledBitmap(composite, thumbW, thumbH, true)
        FileOutputStream(thumbFile).use { out ->
            thumbBmp.compress(Bitmap.CompressFormat.PNG, 90, out)
        }
        if (thumbBmp !== composite) thumbBmp.recycle()
        composite.recycle()

        val metaJson = JSONObject().apply {
            put("id", projectId)
            put("name", name)
            put("width", width)
            put("height", height)
            put("backgroundType", backgroundType.name)
            put("backgroundColor", backgroundColor)
            put("createdAtMillis", createdAtMillis)
            put("updatedAtMillis", now)
            put("pendingSync", pendingSync)
            put("syncedToCloud", syncedToCloud)
            put("layers", layersJson)
        }
        File(dir, "project.json").writeText(metaJson.toString(2))
        setLastProjectId(projectId)

        return LocalProjectMeta(
            id = projectId,
            name = name,
            width = width,
            height = height,
            backgroundType = backgroundType,
            backgroundColor = backgroundColor,
            layerCount = layers.size,
            updatedAtMillis = now,
            createdAtMillis = createdAtMillis,
            thumbnailPath = thumbFile.absolutePath,
            pendingSync = pendingSync,
            syncedToCloud = syncedToCloud
        )
    }

    fun markProjectSyncState(projectId: String, pendingSync: Boolean, syncedToCloud: Boolean) {
        val metaFile = File(File(projectsRoot, projectId), "project.json")
        if (!metaFile.exists()) return
        try {
            val json = JSONObject(metaFile.readText())
            json.put("pendingSync", pendingSync)
            json.put("syncedToCloud", syncedToCloud)
            metaFile.writeText(json.toString(2))
        } catch (_: Exception) {
        }
    }

    fun listLocalProjects(): List<LocalProjectMeta> {
        val dirs = projectsRoot.listFiles()?.filter { it.isDirectory } ?: return emptyList()
        val list = mutableListOf<LocalProjectMeta>()
        for (dir in dirs) {
            val metaFile = File(dir, "project.json")
            if (!metaFile.exists()) continue
            try {
                val json = JSONObject(metaFile.readText())
                val bgName = json.optString("backgroundType", BackgroundType.WHITE.name)
                val bgType = BackgroundType.entries.firstOrNull { it.name == bgName } ?: BackgroundType.WHITE
                val thumbFile = File(dir, "thumb.png")
                list.add(
                    LocalProjectMeta(
                        id = json.optString("id", dir.name),
                        name = json.optString("name", "Sem título"),
                        width = json.optInt("width", 1080),
                        height = json.optInt("height", 1080),
                        backgroundType = bgType,
                        backgroundColor = json.optInt("backgroundColor", Color.WHITE),
                        layerCount = json.optJSONArray("layers")?.length() ?: 1,
                        updatedAtMillis = json.optLong("updatedAtMillis", metaFile.lastModified()),
                        createdAtMillis = json.optLong("createdAtMillis", metaFile.lastModified()),
                        thumbnailPath = if (thumbFile.exists()) thumbFile.absolutePath else null,
                        pendingSync = json.optBoolean("pendingSync", false),
                        syncedToCloud = json.optBoolean("syncedToCloud", false)
                    )
                )
            } catch (_: Exception) {
            }
        }
        return list.sortedByDescending { it.updatedAtMillis }
    }

    data class LoadedProject(
        val meta: LocalProjectMeta,
        val layers: List<LayerData>
    )

    fun loadProject(projectId: String): LoadedProject? {
        val dir = File(projectsRoot, projectId)
        val metaFile = File(dir, "project.json")
        if (!metaFile.exists()) return null
        return try {
            val json = JSONObject(metaFile.readText())
            val width = json.optInt("width", 1080).coerceIn(128, 4096)
            val height = json.optInt("height", 1080).coerceIn(128, 4096)
            val bgName = json.optString("backgroundType", BackgroundType.WHITE.name)
            val bgType = BackgroundType.entries.firstOrNull { it.name == bgName } ?: BackgroundType.WHITE
            val bgColor = json.optInt("backgroundColor", Color.WHITE)
            val layersArr = json.optJSONArray("layers") ?: JSONArray()
            val layers = mutableListOf<LayerData>()
            for (i in 0 until layersArr.length()) {
                val obj = layersArr.getJSONObject(i)
                val layerId = obj.optString("id", "layer_$i")
                val fileName = obj.optString("fileName", "layer_$layerId.png")
                val imgFile = File(dir, fileName)
                val decoded = if (imgFile.exists()) {
                    BitmapFactory.decodeFile(imgFile.absolutePath)?.copy(Bitmap.Config.ARGB_8888, true)
                } else null
                val bitmap = when {
                    decoded == null -> DrawingEngine.createEmptyBitmap(width, height)
                    decoded.width != width || decoded.height != height -> {
                        val scaled = Bitmap.createScaledBitmap(decoded, width, height, true)
                            .copy(Bitmap.Config.ARGB_8888, true)
                        decoded.recycle()
                        scaled
                    }
                    else -> decoded
                }
                val blendName = obj.optString("blendMode", LayerBlendMode.NORMAL.name)
                val blendMode = LayerBlendMode.entries.firstOrNull { it.name == blendName } ?: LayerBlendMode.NORMAL
                layers.add(
                    LayerData(
                        id = layerId,
                        name = obj.optString("name", "Camada ${i + 1}"),
                        bitmap = bitmap,
                        visible = obj.optBoolean("visible", true),
                        locked = obj.optBoolean("locked", false),
                        alphaLock = obj.optBoolean("alphaLock", false),
                        clipping = obj.optBoolean("clipping", false),
                        blendMode = blendMode,
                        opacity = obj.optDouble("opacity", 1.0).toFloat().coerceIn(0f, 1f)
                    )
                )
            }
            if (layers.isEmpty()) {
                layers.add(
                    LayerData(
                        id = "layer_1",
                        name = "Camada 1",
                        bitmap = DrawingEngine.createEmptyBitmap(width, height)
                    )
                )
            }
            val thumbFile = File(dir, "thumb.png")
            val meta = LocalProjectMeta(
                id = json.optString("id", projectId),
                name = json.optString("name", "Sem título"),
                width = width,
                height = height,
                backgroundType = bgType,
                backgroundColor = bgColor,
                layerCount = layers.size,
                updatedAtMillis = json.optLong("updatedAtMillis", metaFile.lastModified()),
                createdAtMillis = json.optLong("createdAtMillis", metaFile.lastModified()),
                thumbnailPath = if (thumbFile.exists()) thumbFile.absolutePath else null,
                pendingSync = json.optBoolean("pendingSync", false),
                syncedToCloud = json.optBoolean("syncedToCloud", false)
            )
            LoadedProject(meta, layers)
        } catch (_: Exception) {
            null
        }
    }

    fun deleteLocalProject(projectId: String) {
        val dir = File(projectsRoot, projectId)
        if (dir.exists()) {
            dir.deleteRecursively()
        }
        if (getLastProjectId() == projectId) {
            setLastProjectId(listLocalProjects().firstOrNull()?.id)
        }
    }

    fun renameLocalProject(projectId: String, newName: String) {
        val metaFile = File(File(projectsRoot, projectId), "project.json")
        if (!metaFile.exists()) return
        try {
            val json = JSONObject(metaFile.readText())
            json.put("name", newName)
            json.put("updatedAtMillis", System.currentTimeMillis())
            json.put("pendingSync", true)
            metaFile.writeText(json.toString(2))
        } catch (_: Exception) {
        }
    }

    fun decodeImageFromUri(uri: Uri, maxDimension: Int = 2048): Bitmap? {
        return try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, boundsOpts)
            }
            var sampleSize = 1
            while (boundsOpts.outWidth / sampleSize > maxDimension * 2 || boundsOpts.outHeight / sampleSize > maxDimension * 2) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return null

            // Garante que o lado maior nunca passe de ~2048px (evita travar em fotos grandes!)
            val maxSide = maxOf(decoded.width, decoded.height)
            val result = if (maxSide > maxDimension) {
                val scale = maxDimension.toFloat() / maxSide.toFloat()
                val nw = (decoded.width * scale).toInt().coerceAtLeast(1)
                val nh = (decoded.height * scale).toInt().coerceAtLeast(1)
                val scaled = Bitmap.createScaledBitmap(decoded, nw, nh, true)
                if (scaled !== decoded) decoded.recycle()
                scaled.copy(Bitmap.Config.ARGB_8888, true).also { if (it !== scaled) scaled.recycle() }
            } else {
                decoded.copy(Bitmap.Config.ARGB_8888, true).also { if (it !== decoded) decoded.recycle() }
            }
            result
        } catch (_: Exception) {
            null
        }
    }

    fun createCameraCaptureUri(): Uri {
        val dir = File(context.cacheDir, "camera").apply { if (!exists()) mkdirs() }
        val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    /**
     * Exporta PNG ou JPG diretamente para a Galeria do dispositivo via MediaStore.
     */
    fun exportToGallery(bitmap: Bitmap, projectName: String, asJpg: Boolean): Result<String> {
        return try {
            val safeName = projectName.replace(Regex("[^a-zA-Z0-9_\\- ]"), "").trim().ifEmpty { "Nyart" }
            val ext = if (asJpg) "jpg" else "png"
            val mime = if (asJpg) "image/jpeg" else "image/png"
            val fileName = "${safeName}_${System.currentTimeMillis()}.$ext"

            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, mime)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Nyart")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }

            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return Result.failure(IllegalStateException("Não foi possível criar arquivo na galeria."))

            resolver.openOutputStream(uri)?.use { out ->
                val format = if (asJpg) Bitmap.CompressFormat.JPEG else Bitmap.CompressFormat.PNG
                val quality = if (asJpg) 94 else 100
                bitmap.compress(format, quality, out)
            } ?: return Result.failure(IllegalStateException("Falha ao gravar imagem na galeria."))

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            Result.success(fileName)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Gera arquivo PNG temporário e cria Intent ACTION_SEND via FileProvider.
     */
    fun createShareIntent(bitmap: Bitmap, projectName: String): Result<Intent> {
        return try {
            val shareDir = File(context.cacheDir, "shared").apply { if (!exists()) mkdirs() }
            val safeName = projectName.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifEmpty { "nyart" }
            val file = File(shareDir, "${safeName}_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, projectName)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            Result.success(Intent.createChooser(intent, "Compartilhar arte do Nyart"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
