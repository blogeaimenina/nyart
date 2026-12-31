package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.os.Build
import android.util.Base64
import android.util.Log
import com.example.R
import com.example.engine.DrawingEngine
import com.example.model.BackgroundType
import com.example.model.CloudLayerDoc
import com.example.model.CloudProjectDoc
import com.example.model.LayerData
import com.example.model.LocalProjectMeta
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write")
}

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = try {
        FirebaseAuth.getInstance().currentUser
    } catch (_: Exception) {
        null
    }

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

/**
 * Repositório de sincronização na nuvem usando Firebase Firestore no plano gratuito.
 * Cada projeto é salvo em /users/{uid}/projects/{projectId} e cada camada em
 * /users/{uid}/projects/{projectId}/layers/{layerId}, respeitando o limite de 1MB por documento.
 */
class FirestoreSyncRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Usuário precisa estar conectado com Google para sincronizar na nuvem.")
    }

    /**
     * Observa em tempo real os projetos salvos na nuvem do usuário autenticado.
     */
    fun observeCloudProjects(userId: String): Flow<List<CloudProjectDoc>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Usuário autenticado diferente do solicitado." }
        val path = "users/$uid/projects"
        emitAll(
            db.collection("users").document(uid).collection("projects")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudProjectDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    /**
     * Envia um projeto local completo (metadados + todas as camadas) para o Firestore.
     */
    suspend fun uploadProject(
        meta: LocalProjectMeta,
        layers: List<LayerData>
    ): Result<Unit> = withContext(Dispatchers.IO) {
        var currentPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/${meta.id}"
        try {
            val uid = requireUserId()
            val safeId = sanitizeDocId(meta.id)
            val safeName = meta.name.trim().ifEmpty { "Sem título" }.take(100)
            val safeWidth = meta.width.coerceIn(128, 4096).toLong()
            val safeHeight = meta.height.coerceIn(128, 4096).toLong()
            val limitedLayers = layers.take(32)

            val composite = DrawingEngine.compositeProject(
                layers = limitedLayers,
                width = meta.width,
                height = meta.height,
                backgroundType = meta.backgroundType,
                backgroundColor = meta.backgroundColor
            )
            val thumbB64 = encodeThumbnailBase64(composite)
            composite.recycle()

            val projectRef = db.collection("users").document(uid)
                .collection("projects").document(safeId)
            currentPath = projectRef.path

            val existingSnap = projectRef.get().await()
            if (existingSnap.exists()) {
                val updateMap = mapOf(
                    "name" to safeName,
                    "width" to safeWidth,
                    "height" to safeHeight,
                    "backgroundType" to meta.backgroundType.name,
                    "backgroundColor" to meta.backgroundColor.toLong(),
                    "layerCount" to limitedLayers.size.toLong(),
                    "thumbnailBase64" to thumbB64,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                projectRef.update(updateMap).await()
            } else {
                val createMap = mapOf(
                    "userId" to uid,
                    "name" to safeName,
                    "width" to safeWidth,
                    "height" to safeHeight,
                    "backgroundType" to meta.backgroundType.name,
                    "backgroundColor" to meta.backgroundColor.toLong(),
                    "layerCount" to limitedLayers.size.toLong(),
                    "thumbnailBase64" to thumbB64,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                projectRef.set(createMap).await()
            }

            // Sincroniza subcoleção de camadas
            val layersColl = projectRef.collection("layers")
            val existingLayerSnaps = layersColl.get().await().documents
            val existingLayerIds = existingLayerSnaps.map { it.id }.toSet()
            val activeLayerIds = mutableSetOf<String>()

            limitedLayers.forEachIndexed { index, layer ->
                val safeLayerId = sanitizeDocId(layer.id)
                activeLayerIds.add(safeLayerId)
                val layerRef = layersColl.document(safeLayerId)
                currentPath = layerRef.path
                val encodedLayer = encodeLayerBase64(layer.bitmap)
                val safeLayerName = layer.name.trim().ifEmpty { "Camada ${index + 1}" }.take(80)

                if (safeLayerId in existingLayerIds) {
                    layerRef.update(
                        mapOf(
                            "name" to safeLayerName,
                            "orderIndex" to index.toLong(),
                            "visible" to layer.visible,
                            "locked" to layer.locked,
                            "opacity" to layer.opacity.toDouble().coerceIn(0.0, 1.0),
                            "imageBase64" to encodedLayer,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    layerRef.set(
                        mapOf(
                            "userId" to uid,
                            "projectId" to safeId,
                            "name" to safeLayerName,
                            "orderIndex" to index.toLong(),
                            "visible" to layer.visible,
                            "locked" to layer.locked,
                            "opacity" to layer.opacity.toDouble().coerceIn(0.0, 1.0),
                            "imageBase64" to encodedLayer,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            // Remove camadas órfãs que foram excluídas localmente
            for (oldId in existingLayerIds) {
                if (oldId !in activeLayerIds) {
                    currentPath = layersColl.document(oldId).path
                    layersColl.document(oldId).delete().await()
                }
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, currentPath)
            Result.failure(e)
        }
    }

    /**
     * Baixa um projeto da nuvem (metadados + camadas) para o armazenamento local.
     */
    suspend fun downloadProject(
        projectId: String,
        storage: LocalProjectStorage
    ): Result<LocalProjectMeta> = withContext(Dispatchers.IO) {
        var currentPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId"
        try {
            val uid = requireUserId()
            val safeId = sanitizeDocId(projectId)
            val projectRef = db.collection("users").document(uid)
                .collection("projects").document(safeId)
            currentPath = projectRef.path

            val projSnap = projectRef.get().await()
            val projDoc = projSnap.toObject(
                CloudProjectDoc::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return@withContext Result.failure(IllegalStateException("Projeto não encontrado na nuvem."))

            val width = projDoc.width.toInt().coerceIn(128, 4096)
            val height = projDoc.height.toInt().coerceIn(128, 4096)
            val bgType = BackgroundType.entries.firstOrNull { it.name == projDoc.backgroundType }
                ?: BackgroundType.WHITE
            val bgColor = projDoc.backgroundColor.toInt()

            val layersColl = projectRef.collection("layers")
            currentPath = layersColl.path
            val layerDocs = layersColl.get().await()
                .toObjects(CloudLayerDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.orderIndex }

            val layers = layerDocs.mapIndexed { idx, lDoc ->
                val bmp = decodeBase64Bitmap(lDoc.imageBase64, width, height)
                    ?: DrawingEngine.createEmptyBitmap(width, height)
                LayerData(
                    id = lDoc.id.ifBlank { "layer_$idx" },
                    name = lDoc.name.ifBlank { "Camada ${idx + 1}" },
                    bitmap = bmp,
                    visible = lDoc.visible,
                    locked = lDoc.locked,
                    opacity = lDoc.opacity.toFloat().coerceIn(0f, 1f)
                )
            }.ifEmpty {
                listOf(
                    LayerData(
                        id = "layer_1",
                        name = "Camada 1",
                        bitmap = DrawingEngine.createEmptyBitmap(width, height)
                    )
                )
            }

            val savedMeta = storage.saveProject(
                projectId = safeId,
                name = projDoc.name.ifBlank { "Projeto Nuvem" },
                width = width,
                height = height,
                backgroundType = bgType,
                backgroundColor = bgColor,
                layers = layers,
                createdAtMillis = projDoc.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                pendingSync = false,
                syncedToCloud = true
            )
            layers.forEach { it.bitmap.recycle() }
            Result.success(savedMeta)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, currentPath)
            Result.failure(e)
        }
    }

    /**
     * Exclui um projeto da nuvem e todas as suas camadas.
     */
    suspend fun deleteCloudProject(projectId: String): Result<Unit> = withContext(Dispatchers.IO) {
        var currentPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId"
        try {
            val uid = requireUserId()
            val safeId = sanitizeDocId(projectId)
            val projectRef = db.collection("users").document(uid)
                .collection("projects").document(safeId)
            currentPath = projectRef.path

            val layerSnaps = projectRef.collection("layers").get().await().documents
            for (doc in layerSnaps) {
                currentPath = doc.reference.path
                doc.reference.delete().await()
            }
            currentPath = projectRef.path
            projectRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, currentPath)
            Result.failure(e)
        }
    }

    companion object {
        private const val MAX_THUMB_B64 = 200_000
        private const val MAX_LAYER_B64 = 800_000

        fun sanitizeDocId(raw: String): String {
            val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            return cleaned.ifBlank { "nyart_${System.currentTimeMillis()}" }.take(120)
        }

        private fun encodeThumbnailBase64(bitmap: Bitmap): String {
            val maxSide = 220f
            val scale = minOf(maxSide / bitmap.width, maxSide / bitmap.height, 1f)
            val w = (bitmap.width * scale).toInt().coerceAtLeast(1)
            val h = (bitmap.height * scale).toInt().coerceAtLeast(1)
            val scaled = Bitmap.createScaledBitmap(bitmap, w, h, true)
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 72, out)
            if (scaled !== bitmap) scaled.recycle()
            val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            return if (b64.length <= MAX_THUMB_B64) b64 else ""
        }

        /**
         * Codifica camada respeitando o limite de 1MB por documento do Firestore.
         * Tenta PNG lossless primeiro; se ficar grande demais, reduz resolução/usa WebP com transparência.
         */
        private fun encodeLayerBase64(bitmap: Bitmap): String {
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            var b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            if (b64.length <= MAX_LAYER_B64) return b64

            // Tenta WebP (preserva transparência e ocupa muito menos espaço)
            val webpFormat = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                @Suppress("DEPRECATION")
                Bitmap.CompressFormat.WEBP
            }
            for (quality in listOf(88, 72, 55)) {
                out.reset()
                bitmap.compress(webpFormat, quality, out)
                b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                if (b64.length <= MAX_LAYER_B64) return b64
            }

            // Fallback: reduz escala proporcionalmente mantendo transparência
            var factor = 0.75f
            while (factor >= 0.25f) {
                val sw = (bitmap.width * factor).toInt().coerceAtLeast(64)
                val sh = (bitmap.height * factor).toInt().coerceAtLeast(64)
                val scaled = Bitmap.createScaledBitmap(bitmap, sw, sh, true)
                out.reset()
                scaled.compress(webpFormat, 70, out)
                if (scaled !== bitmap) scaled.recycle()
                b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                if (b64.length <= MAX_LAYER_B64) return b64
                factor -= 0.15f
            }
            return ""
        }

        fun decodeBase64Bitmap(base64: String, targetWidth: Int, targetHeight: Int): Bitmap? {
            if (base64.isBlank()) return null
            return try {
                val bytes = Base64.decode(base64, Base64.DEFAULT)
                val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
                if (decoded.width == targetWidth && decoded.height == targetHeight) {
                    decoded.copy(Bitmap.Config.ARGB_8888, true).also {
                        if (it !== decoded) decoded.recycle()
                    }
                } else {
                    val scaled = Bitmap.createScaledBitmap(decoded, targetWidth, targetHeight, true)
                        .copy(Bitmap.Config.ARGB_8888, true)
                    decoded.recycle()
                    scaled
                }
            } catch (_: Exception) {
                null
            }
        }
    }
}
