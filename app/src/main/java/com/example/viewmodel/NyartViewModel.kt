package com.example.viewmodel

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PointF
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.FirestoreSyncRepository
import com.example.data.GoogleAuthHelper
import com.example.data.LocalProjectStorage
import com.example.engine.CanvasHistoryManager
import com.example.engine.DrawingEngine
import com.example.engine.HistoryState
import com.example.model.AppSettings
import com.example.model.BackgroundType
import com.example.model.CanvasPreset
import com.example.model.CloudProjectDoc
import com.example.model.LayerData
import com.example.model.LocalProjectMeta
import com.example.model.ShapeType
import com.example.model.SyncStatus
import com.example.model.TextStampConfig
import com.example.model.ToolType
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.math.roundToInt

enum class AppScreen {
    HOME,
    EDITOR,
    SETTINGS
}

data class EditorUiState(
    val projectId: String = "",
    val projectName: String = "Meu Desenho",
    val canvasWidth: Int = 1080,
    val canvasHeight: Int = 1080,
    val backgroundType: BackgroundType = BackgroundType.WHITE,
    val backgroundColor: Int = Color.WHITE,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val layers: List<LayerData> = emptyList(),
    val activeLayerId: String = "",
    val selectedTool: ToolType = ToolType.PEN,
    val selectedColor: Int = 0xFFE04C8A.toInt(),
    val brushSize: Float = 14f,
    val brushOpacity: Float = 1f,
    val selectedShape: ShapeType = ShapeType.HEART,
    val shapeFilled: Boolean = false,
    val textConfig: TextStampConfig = TextStampConfig(),
    val selectedSticker: String = "✨",
    val stickerSize: Float = 120f,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val zoomScale: Float = 1f,
    val panOffsetX: Float = 0f,
    val panOffsetY: Float = 0f,
    val isZoomLocked: Boolean = false,
    val canvasRevision: Long = 0L,
    val isBusy: Boolean = false
)

data class CloudUiState(
    val isFirebaseAvailable: Boolean = false,
    val userId: String? = null,
    val userName: String? = null,
    val userEmail: String? = null,
    val isOnline: Boolean = true,
    val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY,
    val pendingCount: Int = 0,
    val cloudError: String? = null
)

class NyartViewModel(
    private val appContext: Context,
    private val storage: LocalProjectStorage,
    private val cloudRepository: FirestoreSyncRepository?
) : ViewModel() {

    private val _screen = MutableStateFlow(AppScreen.HOME)
    val screen: StateFlow<AppScreen> = _screen.asStateFlow()

    private val _settings = MutableStateFlow(storage.loadSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val _localProjects = MutableStateFlow<List<LocalProjectMeta>>(emptyList())
    private val _cloudProjects = MutableStateFlow<List<CloudProjectDoc>>(emptyList())

    private val _projects = MutableStateFlow<List<LocalProjectMeta>>(emptyList())
    val projects: StateFlow<List<LocalProjectMeta>> = _projects.asStateFlow()

    private val _editor = MutableStateFlow(EditorUiState())
    val editor: StateFlow<EditorUiState> = _editor.asStateFlow()

    private val _cloud = MutableStateFlow(
        CloudUiState(
            isFirebaseAvailable = GoogleAuthHelper.isFirebaseConfigured(appContext) && cloudRepository != null
        )
    )
    val cloud: StateFlow<CloudUiState> = _cloud.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val history = CanvasHistoryManager(maxStates = 12)
    private var autosaveJob: Job? = null
    private var cloudObserverJob: Job? = null
    private var lastSavedProjectId: String? = storage.getLastProjectId()

    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            _cloud.update { it.copy(isOnline = true) }
            if (_cloud.value.userId != null) {
                syncPendingQueue()
            }
        }

        override fun onLost(network: Network) {
            val stillOnline = checkOnline()
            _cloud.update {
                it.copy(
                    isOnline = stillOnline,
                    syncStatus = if (!stillOnline && it.pendingCount > 0) SyncStatus.PENDING_OFFLINE else it.syncStatus
                )
            }
        }
    }

    init {
        refreshLocalProjects()
        _cloud.update { it.copy(isOnline = checkOnline()) }
        try {
            connectivityManager?.registerDefaultNetworkCallback(networkCallback)
        } catch (_: Exception) {
        }
    }

    override fun onCleared() {
        super.onCleared()
        cloudObserverJob?.cancel()
        autosaveJob?.cancel()
        try {
            connectivityManager?.unregisterNetworkCallback(networkCallback)
        } catch (_: Exception) {
        }
    }

    private fun checkOnline(): Boolean {
        val cm = connectivityManager ?: return true
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun clearMessage() {
        _message.value = null
    }

    fun showMessage(msg: String) {
        _message.value = msg
    }

    fun navigateTo(target: AppScreen) {
        if (_screen.value == AppScreen.EDITOR && target != AppScreen.EDITOR && _editor.value.layers.isNotEmpty()) {
            saveCurrentProject(syncIfSignedIn = true, silent = true)
        }
        _screen.value = target
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val updated = transform(_settings.value)
        _settings.value = updated
        storage.saveSettings(updated)
        if (updated.lockZoomWhilePainting) {
            _editor.update { it.copy(isZoomLocked = true) }
        }
    }

    // ==================== CLOUD AUTH & SYNC ====================

    fun onAuthUserChanged(uid: String?, displayName: String?, email: String?) {
        val prevUid = _cloud.value.userId
        if (uid == prevUid && (uid == null || cloudObserverJob?.isActive == true)) return

        cloudObserverJob?.cancel()
        cloudObserverJob = null

        if (uid.isNullOrBlank() || cloudRepository == null) {
            _cloudProjects.value = emptyList()
            _cloud.update {
                it.copy(
                    userId = null,
                    userName = null,
                    userEmail = null,
                    syncStatus = SyncStatus.LOCAL_ONLY,
                    cloudError = null
                )
            }
            rebuildMergedProjects()
            return
        }

        _cloud.update {
            it.copy(
                userId = uid,
                userName = displayName ?: "Artista",
                userEmail = email,
                syncStatus = SyncStatus.SYNCING,
                cloudError = null
            )
        }

        cloudObserverJob = viewModelScope.launch {
            cloudRepository.observeCloudProjects(uid)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val root = firestoreError ?: error
                    Log.w(TAG, "Erro ao observar nuvem", root)
                    _cloud.update {
                        it.copy(
                            syncStatus = SyncStatus.ERROR,
                            cloudError = root.localizedMessage ?: "Erro de sincronização na nuvem"
                        )
                    }
                }
                .collect { docs ->
                    _cloudProjects.value = docs
                    rebuildMergedProjects()
                    _cloud.update { state ->
                        state.copy(
                            syncStatus = if (state.pendingCount > 0) SyncStatus.PENDING_OFFLINE else SyncStatus.SYNCED,
                            cloudError = null
                        )
                    }
                }
        }

        syncPendingQueue()
    }

    fun stopCloudListenerBeforeSignOut() {
        cloudObserverJob?.cancel()
        cloudObserverJob = null
    }

    fun syncPendingQueue() {
        val repo = cloudRepository ?: return
        val uid = _cloud.value.userId ?: return
        if (!checkOnline()) {
            _cloud.update {
                it.copy(
                    isOnline = false,
                    syncStatus = if (it.pendingCount > 0) SyncStatus.PENDING_OFFLINE else SyncStatus.LOCAL_ONLY
                )
            }
            return
        }

        viewModelScope.launch {
            _cloud.update { it.copy(syncStatus = SyncStatus.SYNCING, cloudError = null) }
            var hadError = false
            withContext(Dispatchers.IO) {
                // 1. Exclui projetos removidos offline
                val pendingDeletes = storage.getPendingDeleteIds()
                for (delId in pendingDeletes) {
                    val res = repo.deleteCloudProject(delId)
                    if (res.isSuccess) {
                        storage.removePendingDeleteId(delId)
                    } else {
                        hadError = true
                    }
                }

                // 2. Envia projetos pendentes ou não sincronizados
                val locals = storage.listLocalProjects()
                for (meta in locals) {
                    if (meta.pendingSync || !meta.syncedToCloud) {
                        val loaded = storage.loadProject(meta.id) ?: continue
                        val res = repo.uploadProject(loaded.meta, loaded.layers)
                        loaded.layers.forEach { it.bitmap.recycle() }
                        if (res.isSuccess) {
                            storage.markProjectSyncState(meta.id, pendingSync = false, syncedToCloud = true)
                        } else {
                            hadError = true
                        }
                    }
                }
            }
            refreshLocalProjects()
            if (_cloud.value.userId == uid) {
                val pending = countPendingItems()
                _cloud.update {
                    it.copy(
                        pendingCount = pending,
                        syncStatus = when {
                            hadError -> SyncStatus.ERROR
                            pending > 0 -> SyncStatus.PENDING_OFFLINE
                            else -> SyncStatus.SYNCED
                        }
                    )
                }
            }
        }
    }

    private fun countPendingItems(): Int {
        val pendingLocals = _localProjects.value.count { it.pendingSync }
        val pendingDeletes = storage.getPendingDeleteIds().size
        return pendingLocals + pendingDeletes
    }

    fun refreshLocalProjects() {
        viewModelScope.launch {
            val list = withContext(Dispatchers.IO) { storage.listLocalProjects() }
            _localProjects.value = list
            lastSavedProjectId = storage.getLastProjectId() ?: list.firstOrNull()?.id
            rebuildMergedProjects()
        }
    }

    private fun rebuildMergedProjects() {
        val locals = _localProjects.value
        val clouds = _cloudProjects.value
        val cloudIds = clouds.map { it.id }.toSet()

        val merged = mutableListOf<LocalProjectMeta>()
        val localIds = mutableSetOf<String>()

        for (local in locals) {
            localIds.add(local.id)
            merged.add(
                local.copy(
                    syncedToCloud = local.syncedToCloud || (local.id in cloudIds && !local.pendingSync)
                )
            )
        }

        for (c in clouds) {
            if (c.id !in localIds) {
                val bgType = BackgroundType.entries.firstOrNull { it.name == c.backgroundType }
                    ?: BackgroundType.WHITE
                merged.add(
                    LocalProjectMeta(
                        id = c.id,
                        name = c.name.ifBlank { "Projeto Nuvem" },
                        width = c.width.toInt().coerceIn(128, 4096),
                        height = c.height.toInt().coerceIn(128, 4096),
                        backgroundType = bgType,
                        backgroundColor = c.backgroundColor.toInt(),
                        layerCount = c.layerCount.toInt().coerceAtLeast(1),
                        updatedAtMillis = c.updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
                        createdAtMillis = c.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                        thumbnailPath = null,
                        pendingSync = false,
                        syncedToCloud = true,
                        cloudOnly = true,
                        cloudThumbnailBase64 = c.thumbnailBase64
                    )
                )
            }
        }

        _projects.value = merged.sortedByDescending { it.updatedAtMillis }
        _cloud.update { it.copy(pendingCount = countPendingItems()) }
    }

    fun hasContinuableProject(): Boolean {
        return lastSavedProjectId != null && _projects.value.any { it.id == lastSavedProjectId } ||
            _projects.value.isNotEmpty()
    }

    fun continueLastProject() {
        val targetId = lastSavedProjectId?.takeIf { id -> _projects.value.any { it.id == id } }
            ?: _projects.value.firstOrNull()?.id
        if (targetId != null) {
            openProject(targetId)
        } else {
            createNewProject("Meu Desenho", CanvasPreset.SQUARE_1080, BackgroundType.WHITE, Color.WHITE)
        }
    }

    // ==================== PROJECT LIFECYCLE ====================

    fun createNewProject(
        name: String,
        preset: CanvasPreset,
        backgroundType: BackgroundType,
        backgroundColor: Int
    ) {
        val cleanName = name.trim().ifEmpty { "Meu Desenho" }.take(100)
        val projectId = "nyart_${UUID.randomUUID().toString().take(10)}"
        val now = System.currentTimeMillis()
        val firstLayer = LayerData(
            id = "layer_${UUID.randomUUID().toString().take(8)}",
            name = "Camada 1",
            bitmap = DrawingEngine.createEmptyBitmap(preset.width, preset.height),
            visible = true,
            locked = false,
            opacity = 1f
        )
        history.clear()
        _editor.value = EditorUiState(
            projectId = projectId,
            projectName = cleanName,
            canvasWidth = preset.width,
            canvasHeight = preset.height,
            backgroundType = backgroundType,
            backgroundColor = backgroundColor,
            createdAtMillis = now,
            layers = listOf(firstLayer),
            activeLayerId = firstLayer.id,
            isZoomLocked = _settings.value.lockZoomWhilePainting,
            canvasRevision = 1L
        )
        _screen.value = AppScreen.EDITOR
        saveCurrentProject(syncIfSignedIn = true, silent = true)
    }

    fun createProjectFromImageUri(uri: Uri) {
        viewModelScope.launch {
            val decoded = withContext(Dispatchers.IO) { storage.decodeImageFromUri(uri, 2048) }
            if (decoded == null) {
                showMessage("Não foi possível abrir a imagem selecionada.")
                return@launch
            }
            val w = decoded.width.coerceIn(512, 2048)
            val h = decoded.height.coerceIn(512, 2048)
            val fitted = DrawingEngine.fitBitmapToCanvas(decoded, w, h)
            decoded.recycle()

            val projectId = "nyart_${UUID.randomUUID().toString().take(10)}"
            val now = System.currentTimeMillis()
            val imgLayer = LayerData(
                id = "layer_${UUID.randomUUID().toString().take(8)}",
                name = "Imagem importada",
                bitmap = fitted,
                visible = true,
                locked = false,
                opacity = 1f
            )
            val paintLayer = LayerData(
                id = "layer_${UUID.randomUUID().toString().take(8)}",
                name = "Pintura",
                bitmap = DrawingEngine.createEmptyBitmap(w, h),
                visible = true,
                locked = false,
                opacity = 1f
            )
            history.clear()
            _editor.value = EditorUiState(
                projectId = projectId,
                projectName = "Arte Importada",
                canvasWidth = w,
                canvasHeight = h,
                backgroundType = BackgroundType.WHITE,
                backgroundColor = Color.WHITE,
                createdAtMillis = now,
                layers = listOf(imgLayer, paintLayer),
                activeLayerId = imgLayer.id,
                isZoomLocked = _settings.value.lockZoomWhilePainting,
                canvasRevision = 1L
            )
            _screen.value = AppScreen.EDITOR
            saveCurrentProject(syncIfSignedIn = true, silent = true)
            showMessage("Imagem importada como camada!")
        }
    }

    fun openProject(projectId: String) {
        val meta = _projects.value.firstOrNull { it.id == projectId }
        viewModelScope.launch {
            _editor.update { it.copy(isBusy = true) }
            if (meta?.cloudOnly == true && cloudRepository != null) {
                val dl = cloudRepository.downloadProject(projectId, storage)
                if (dl.isFailure) {
                    _editor.update { it.copy(isBusy = false) }
                    showMessage("Erro ao baixar projeto da nuvem: ${dl.exceptionOrNull()?.localizedMessage ?: "tente novamente"}")
                    return@launch
                }
                refreshLocalProjects()
            }

            val loaded = withContext(Dispatchers.IO) { storage.loadProject(projectId) }
            if (loaded == null) {
                _editor.update { it.copy(isBusy = false) }
                showMessage("Não foi possível carregar o projeto.")
                return@launch
            }
            history.clear()
            storage.setLastProjectId(projectId)
            lastSavedProjectId = projectId
            _editor.value = EditorUiState(
                projectId = loaded.meta.id,
                projectName = loaded.meta.name,
                canvasWidth = loaded.meta.width,
                canvasHeight = loaded.meta.height,
                backgroundType = loaded.meta.backgroundType,
                backgroundColor = loaded.meta.backgroundColor,
                createdAtMillis = loaded.meta.createdAtMillis,
                layers = loaded.layers,
                activeLayerId = loaded.layers.last().id,
                isZoomLocked = _settings.value.lockZoomWhilePainting,
                canvasRevision = 1L,
                isBusy = false
            )
            _screen.value = AppScreen.EDITOR
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                storage.deleteLocalProject(projectId)
            }
            val uid = _cloud.value.userId
            if (uid != null && cloudRepository != null) {
                if (checkOnline()) {
                    val res = cloudRepository.deleteCloudProject(projectId)
                    if (res.isFailure) {
                        storage.addPendingDeleteId(projectId)
                    }
                } else {
                    storage.addPendingDeleteId(projectId)
                }
            }
            refreshLocalProjects()
            showMessage("Projeto excluído.")
        }
    }

    fun renameProject(projectId: String, newName: String) {
        val clean = newName.trim().ifEmpty { "Sem título" }.take(100)
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                storage.renameLocalProject(projectId, clean)
            }
            if (_editor.value.projectId == projectId) {
                _editor.update { it.copy(projectName = clean) }
            }
            refreshLocalProjects()
            if (_cloud.value.userId != null) {
                syncPendingQueue()
            }
            showMessage("Projeto renomeado para \"$clean\".")
        }
    }

    fun scheduleAutosave() {
        autosaveJob?.cancel()
        autosaveJob = viewModelScope.launch {
            delay(1800L)
            saveCurrentProject(syncIfSignedIn = true, silent = true)
        }
    }

    fun saveCurrentProject(syncIfSignedIn: Boolean = true, silent: Boolean = false) {
        val state = _editor.value
        if (state.projectId.isBlank() || state.layers.isEmpty()) return

        viewModelScope.launch {
            val isSignedIn = _cloud.value.userId != null && cloudRepository != null
            val savedMeta = withContext(Dispatchers.IO) {
                storage.saveProject(
                    projectId = state.projectId,
                    name = state.projectName,
                    width = state.canvasWidth,
                    height = state.canvasHeight,
                    backgroundType = state.backgroundType,
                    backgroundColor = state.backgroundColor,
                    layers = state.layers,
                    createdAtMillis = state.createdAtMillis,
                    pendingSync = isSignedIn,
                    syncedToCloud = false
                )
            }
            refreshLocalProjects()
            if (!silent) {
                showMessage("Projeto salvo no aparelho!")
            }

            if (syncIfSignedIn && isSignedIn && cloudRepository != null) {
                if (checkOnline()) {
                    _cloud.update { it.copy(syncStatus = SyncStatus.SYNCING) }
                    val layersSnapshot = state.layers.map {
                        it.copy(bitmap = it.bitmap.copy(Bitmap.Config.ARGB_8888, false))
                    }
                    val res = cloudRepository.uploadProject(savedMeta, layersSnapshot)
                    layersSnapshot.forEach { it.bitmap.recycle() }
                    if (res.isSuccess) {
                        withContext(Dispatchers.IO) {
                            storage.markProjectSyncState(savedMeta.id, pendingSync = false, syncedToCloud = true)
                        }
                        refreshLocalProjects()
                        _cloud.update { it.copy(syncStatus = SyncStatus.SYNCED, cloudError = null) }
                    } else {
                        _cloud.update {
                            it.copy(
                                syncStatus = SyncStatus.PENDING_OFFLINE,
                                cloudError = res.exceptionOrNull()?.localizedMessage
                            )
                        }
                    }
                } else {
                    _cloud.update { it.copy(syncStatus = SyncStatus.PENDING_OFFLINE) }
                }
            }
        }
    }

    // ==================== TOOLS & BRUSH SETTINGS ====================

    fun selectTool(tool: ToolType) = _editor.update { it.copy(selectedTool = tool) }
    fun selectColor(color: Int) = _editor.update { it.copy(selectedColor = color) }
    fun setBrushSize(size: Float) = _editor.update { it.copy(brushSize = size.coerceIn(2f, 120f)) }
    fun setBrushOpacity(opacity: Float) = _editor.update { it.copy(brushOpacity = opacity.coerceIn(0.05f, 1f)) }
    fun selectShape(shape: ShapeType) = _editor.update { it.copy(selectedShape = shape) }
    fun setShapeFilled(filled: Boolean) = _editor.update { it.copy(shapeFilled = filled) }
    fun updateTextConfig(transform: (TextStampConfig) -> TextStampConfig) =
        _editor.update { it.copy(textConfig = transform(it.textConfig)) }
    fun selectSticker(emoji: String) = _editor.update { it.copy(selectedSticker = emoji) }
    fun setStickerSize(size: Float) = _editor.update { it.copy(stickerSize = size.coerceIn(32f, 260f)) }

    // ==================== ZOOM & PAN ====================

    fun setZoomAndPan(scale: Float, panX: Float, panY: Float) {
        if (_editor.value.isZoomLocked) return
        _editor.update {
            it.copy(
                zoomScale = scale.coerceIn(0.25f, 8f),
                panOffsetX = panX,
                panOffsetY = panY
            )
        }
    }

    fun zoomIn() {
        if (_editor.value.isZoomLocked) {
            showMessage("Zoom travado. Destrave o cadeado para aproximar.")
            return
        }
        _editor.update { it.copy(zoomScale = (it.zoomScale * 1.25f).coerceAtMost(8f)) }
    }

    fun zoomOut() {
        if (_editor.value.isZoomLocked) {
            showMessage("Zoom travado. Destrave o cadeado para afastar.")
            return
        }
        _editor.update { it.copy(zoomScale = (it.zoomScale / 1.25f).coerceAtLeast(0.25f)) }
    }

    fun resetZoomFit() {
        _editor.update { it.copy(zoomScale = 1f, panOffsetX = 0f, panOffsetY = 0f) }
    }

    fun toggleZoomLock() {
        _editor.update { it.copy(isZoomLocked = !it.isZoomLocked) }
    }

    // ==================== HISTORY (UNDO / REDO) ====================

    fun pushUndoSnapshot() {
        val s = _editor.value
        if (s.layers.isEmpty()) return
        history.pushUndo(s.layers, s.activeLayerId, s.backgroundType, s.backgroundColor)
        _editor.update { it.copy(canUndo = history.canUndo, canRedo = history.canRedo) }
    }

    fun undo() {
        val s = _editor.value
        val prev = history.undo(s.layers, s.activeLayerId, s.backgroundType, s.backgroundColor) ?: return
        restoreHistoryState(prev)
    }

    fun redo() {
        val s = _editor.value
        val next = history.redo(s.layers, s.activeLayerId, s.backgroundType, s.backgroundColor) ?: return
        restoreHistoryState(next)
    }

    private fun restoreHistoryState(state: HistoryState) {
        val restoredLayers = state.layers.map { snap ->
            val bmp = BitmapFactory.decodeByteArray(snap.pngBytes, 0, snap.pngBytes.size)
                ?.copy(Bitmap.Config.ARGB_8888, true)
                ?: DrawingEngine.createEmptyBitmap(_editor.value.canvasWidth, _editor.value.canvasHeight)
            LayerData(
                id = snap.id,
                name = snap.name,
                bitmap = bmp,
                visible = snap.visible,
                locked = snap.locked,
                opacity = snap.opacity,
                revision = System.nanoTime()
            )
        }
        _editor.update {
            it.copy(
                layers = restoredLayers,
                activeLayerId = state.activeLayerId.takeIf { id -> restoredLayers.any { l -> l.id == id } }
                    ?: restoredLayers.last().id,
                backgroundType = state.backgroundType,
                backgroundColor = state.backgroundColor,
                canUndo = history.canUndo,
                canRedo = history.canRedo,
                canvasRevision = it.canvasRevision + 1L
            )
        }
        scheduleAutosave()
    }

    fun notifyCanvasMutated() {
        _editor.update { state ->
            val updatedLayers = state.layers.map { l ->
                if (l.id == state.activeLayerId) l.copy(revision = l.revision + 1L) else l
            }
            state.copy(
                layers = updatedLayers,
                canvasRevision = state.canvasRevision + 1L,
                canUndo = history.canUndo,
                canRedo = history.canRedo
            )
        }
        scheduleAutosave()
    }

    // ==================== TAP / INSTANT CANVAS TOOLS ====================

    fun getActiveLayer(): LayerData? {
        val s = _editor.value
        return s.layers.firstOrNull { it.id == s.activeLayerId }
    }

    fun canDrawOnActiveLayer(): Boolean {
        val active = getActiveLayer() ?: return false
        if (active.locked) {
            showMessage("Camada \"${active.name}\" está travada.")
            return false
        }
        if (!active.visible) {
            showMessage("Camada \"${active.name}\" está oculta.")
            return false
        }
        return true
    }

    fun applyBucketFill(canvasX: Float, canvasY: Float) {
        if (!canDrawOnActiveLayer()) return
        val active = getActiveLayer() ?: return
        val s = _editor.value
        pushUndoSnapshot()
        val changed = DrawingEngine.floodFill(
            bitmap = active.bitmap,
            startX = canvasX.roundToInt(),
            startY = canvasY.roundToInt(),
            fillColor = s.selectedColor,
            opacity = s.brushOpacity
        )
        if (changed) {
            notifyCanvasMutated()
        }
    }

    fun applyEyedropper(canvasX: Float, canvasY: Float) {
        val s = _editor.value
        val picked = DrawingEngine.sampleCompositeColor(
            layers = s.layers,
            backgroundType = s.backgroundType,
            backgroundColor = s.backgroundColor,
            x = canvasX.roundToInt(),
            y = canvasY.roundToInt(),
            width = s.canvasWidth,
            height = s.canvasHeight
        )
        _editor.update { it.copy(selectedColor = picked) }
        showMessage("Cor capturada!")
    }

    fun applyShape(start: PointF, end: PointF) {
        if (!canDrawOnActiveLayer()) return
        val active = getActiveLayer() ?: return
        val s = _editor.value
        pushUndoSnapshot()
        val canvas = Canvas(active.bitmap)
        DrawingEngine.drawShape(
            canvas = canvas,
            shapeType = s.selectedShape,
            start = start,
            end = end,
            color = s.selectedColor,
            strokeWidth = s.brushSize,
            opacity = s.brushOpacity,
            filled = s.shapeFilled
        )
        notifyCanvasMutated()
    }

    fun applyTextAt(canvasX: Float, canvasY: Float) {
        if (!canDrawOnActiveLayer()) return
        val active = getActiveLayer() ?: return
        val s = _editor.value
        if (s.textConfig.text.isBlank()) {
            showMessage("Digite um texto nas opções de texto antes de tocar na tela.")
            return
        }
        pushUndoSnapshot()
        val canvas = Canvas(active.bitmap)
        DrawingEngine.drawTextStamp(
            canvas = canvas,
            config = s.textConfig,
            x = canvasX,
            y = canvasY,
            color = s.selectedColor,
            opacity = s.brushOpacity
        )
        notifyCanvasMutated()
    }

    fun applyStickerAt(canvasX: Float, canvasY: Float) {
        if (!canDrawOnActiveLayer()) return
        val active = getActiveLayer() ?: return
        val s = _editor.value
        pushUndoSnapshot()
        val canvas = Canvas(active.bitmap)
        DrawingEngine.drawStickerStamp(
            canvas = canvas,
            emoji = s.selectedSticker,
            x = canvasX,
            y = canvasY,
            sizePx = s.stickerSize,
            opacity = s.brushOpacity
        )
        notifyCanvasMutated()
    }

    // ==================== LAYER MANAGEMENT ====================

    fun selectLayer(layerId: String) {
        _editor.update { it.copy(activeLayerId = layerId) }
    }

    fun addTransparentLayer(customName: String? = null) {
        val s = _editor.value
        if (s.layers.size >= 32) {
            showMessage("Limite máximo de 32 camadas atingido.")
            return
        }
        pushUndoSnapshot()
        val newLayer = LayerData(
            id = "layer_${UUID.randomUUID().toString().take(8)}",
            name = customName ?: "Camada ${s.layers.size + 1}",
            bitmap = DrawingEngine.createEmptyBitmap(s.canvasWidth, s.canvasHeight)
        )
        val activeIdx = s.layers.indexOfFirst { it.id == s.activeLayerId }.let { if (it < 0) s.layers.lastIndex else it }
        val mutable = s.layers.toMutableList()
        mutable.add(activeIdx + 1, newLayer)
        _editor.update {
            it.copy(
                layers = mutable,
                activeLayerId = newLayer.id,
                canvasRevision = it.canvasRevision + 1L
            )
        }
        scheduleAutosave()
    }

    fun addColoredLayer(color: Int) {
        val s = _editor.value
        if (s.layers.size >= 32) {
            showMessage("Limite máximo de 32 camadas atingido.")
            return
        }
        pushUndoSnapshot()
        val newLayer = LayerData(
            id = "layer_${UUID.randomUUID().toString().take(8)}",
            name = "Cor ${s.layers.size + 1}",
            bitmap = DrawingEngine.createFilledBitmap(s.canvasWidth, s.canvasHeight, color)
        )
        val activeIdx = s.layers.indexOfFirst { it.id == s.activeLayerId }.let { if (it < 0) s.layers.lastIndex else it }
        val mutable = s.layers.toMutableList()
        mutable.add(activeIdx + 1, newLayer)
        _editor.update {
            it.copy(
                layers = mutable,
                activeLayerId = newLayer.id,
                canvasRevision = it.canvasRevision + 1L
            )
        }
        scheduleAutosave()
    }

    fun deleteLayer(layerId: String) {
        val s = _editor.value
        if (s.layers.size <= 1) {
            showMessage("O projeto precisa ter pelo menos 1 camada.")
            return
        }
        pushUndoSnapshot()
        val mutable = s.layers.filterNot { it.id == layerId }
        val nextActive = if (s.activeLayerId == layerId) mutable.last().id else s.activeLayerId
        _editor.update {
            it.copy(
                layers = mutable,
                activeLayerId = nextActive,
                canvasRevision = it.canvasRevision + 1L
            )
        }
        scheduleAutosave()
    }

    fun duplicateLayer(layerId: String) {
        val s = _editor.value
        if (s.layers.size >= 32) {
            showMessage("Limite máximo de 32 camadas atingido.")
            return
        }
        val idx = s.layers.indexOfFirst { it.id == layerId }
        if (idx < 0) return
        val orig = s.layers[idx]
        pushUndoSnapshot()
        val copy = LayerData(
            id = "layer_${UUID.randomUUID().toString().take(8)}",
            name = "${orig.name} cópia".take(80),
            bitmap = orig.bitmap.copy(Bitmap.Config.ARGB_8888, true),
            visible = orig.visible,
            locked = false,
            opacity = orig.opacity
        )
        val mutable = s.layers.toMutableList()
        mutable.add(idx + 1, copy)
        _editor.update {
            it.copy(
                layers = mutable,
                activeLayerId = copy.id,
                canvasRevision = it.canvasRevision + 1L
            )
        }
        scheduleAutosave()
    }

    fun moveLayerUp(layerId: String) {
        val s = _editor.value
        val idx = s.layers.indexOfFirst { it.id == layerId }
        if (idx < 0 || idx >= s.layers.lastIndex) return
        pushUndoSnapshot()
        val mutable = s.layers.toMutableList()
        val item = mutable.removeAt(idx)
        mutable.add(idx + 1, item)
        _editor.update { it.copy(layers = mutable, canvasRevision = it.canvasRevision + 1L) }
        scheduleAutosave()
    }

    fun moveLayerDown(layerId: String) {
        val s = _editor.value
        val idx = s.layers.indexOfFirst { it.id == layerId }
        if (idx <= 0) return
        pushUndoSnapshot()
        val mutable = s.layers.toMutableList()
        val item = mutable.removeAt(idx)
        mutable.add(idx - 1, item)
        _editor.update { it.copy(layers = mutable, canvasRevision = it.canvasRevision + 1L) }
        scheduleAutosave()
    }

    fun toggleLayerVisibility(layerId: String) {
        _editor.update { state ->
            state.copy(
                layers = state.layers.map { if (it.id == layerId) it.copy(visible = !it.visible) else it },
                canvasRevision = state.canvasRevision + 1L
            )
        }
        scheduleAutosave()
    }

    fun toggleLayerLock(layerId: String) {
        _editor.update { state ->
            state.copy(
                layers = state.layers.map { if (it.id == layerId) it.copy(locked = !it.locked) else it }
            )
        }
        scheduleAutosave()
    }

    fun setLayerOpacity(layerId: String, opacity: Float) {
        _editor.update { state ->
            state.copy(
                layers = state.layers.map {
                    if (it.id == layerId) it.copy(opacity = opacity.coerceIn(0f, 1f)) else it
                },
                canvasRevision = state.canvasRevision + 1L
            )
        }
    }

    fun renameLayer(layerId: String, newName: String) {
        val clean = newName.trim().ifEmpty { "Camada" }.take(80)
        _editor.update { state ->
            state.copy(
                layers = state.layers.map { if (it.id == layerId) it.copy(name = clean) else it }
            )
        }
        scheduleAutosave()
    }

    fun mergeLayerDown(layerId: String) {
        val s = _editor.value
        val idx = s.layers.indexOfFirst { it.id == layerId }
        if (idx <= 0) {
            showMessage("Não há camada abaixo para mesclar.")
            return
        }
        val top = s.layers[idx]
        val bottom = s.layers[idx - 1]
        if (bottom.locked) {
            showMessage("Destrave a camada de baixo antes de mesclar.")
            return
        }
        pushUndoSnapshot()
        val mergedBmp = bottom.bitmap.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(mergedBmp)
        if (top.visible && top.opacity > 0f) {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                alpha = (top.opacity * 255f).roundToInt().coerceIn(0, 255)
            }
            canvas.drawBitmap(top.bitmap, 0f, 0f, paint)
        }
        val updatedBottom = bottom.copy(bitmap = mergedBmp, revision = bottom.revision + 1L)
        val mutable = s.layers.toMutableList()
        mutable[idx - 1] = updatedBottom
        mutable.removeAt(idx)
        _editor.update {
            it.copy(
                layers = mutable,
                activeLayerId = updatedBottom.id,
                canvasRevision = it.canvasRevision + 1L
            )
        }
        scheduleAutosave()
        showMessage("Camada mesclada com a de baixo!")
    }

    fun flattenAllLayers() {
        val s = _editor.value
        if (s.layers.size <= 1) {
            showMessage("Já existe apenas 1 camada.")
            return
        }
        pushUndoSnapshot()
        val flatBmp = DrawingEngine.createEmptyBitmap(s.canvasWidth, s.canvasHeight)
        val canvas = Canvas(flatBmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        for (layer in s.layers) {
            if (!layer.visible || layer.opacity <= 0f) continue
            paint.alpha = (layer.opacity * 255f).roundToInt().coerceIn(0, 255)
            canvas.drawBitmap(layer.bitmap, 0f, 0f, paint)
        }
        val flattened = LayerData(
            id = "layer_${UUID.randomUUID().toString().take(8)}",
            name = "Camada achatada",
            bitmap = flatBmp
        )
        _editor.update {
            it.copy(
                layers = listOf(flattened),
                activeLayerId = flattened.id,
                canvasRevision = it.canvasRevision + 1L
            )
        }
        scheduleAutosave()
        showMessage("Todas as camadas foram achatadas!")
    }

    fun clearActiveLayer() {
        val active = getActiveLayer() ?: return
        if (active.locked) {
            showMessage("Camada \"${active.name}\" está travada.")
            return
        }
        pushUndoSnapshot()
        active.bitmap.eraseColor(Color.TRANSPARENT)
        notifyCanvasMutated()
        showMessage("Camada limpa.")
    }

    fun setBackground(type: BackgroundType, color: Int = _editor.value.backgroundColor) {
        pushUndoSnapshot()
        _editor.update {
            it.copy(
                backgroundType = type,
                backgroundColor = color,
                canvasRevision = it.canvasRevision + 1L
            )
        }
        scheduleAutosave()
    }

    // ==================== IMPORT IMAGE, REMOVE BG, EXTRACT LINEART ====================

    fun importImageToEditor(uri: Uri) {
        viewModelScope.launch {
            _editor.update { it.copy(isBusy = true) }
            val decoded = withContext(Dispatchers.IO) { storage.decodeImageFromUri(uri, 2048) }
            if (decoded == null) {
                _editor.update { it.copy(isBusy = false) }
                showMessage("Não foi possível importar esta imagem.")
                return@launch
            }
            val s = _editor.value
            val fitted = withContext(Dispatchers.Default) {
                DrawingEngine.fitBitmapToCanvas(decoded, s.canvasWidth, s.canvasHeight)
            }
            decoded.recycle()

            pushUndoSnapshot()
            val newLayer = LayerData(
                id = "layer_${UUID.randomUUID().toString().take(8)}",
                name = "Foto ${s.layers.size + 1}",
                bitmap = fitted
            )
            val mutable = s.layers.toMutableList()
            mutable.add(newLayer)
            _editor.update {
                it.copy(
                    layers = mutable,
                    activeLayerId = newLayer.id,
                    canvasRevision = it.canvasRevision + 1L,
                    isBusy = false
                )
            }
            scheduleAutosave()
            showMessage("Foto importada como nova camada!")
        }
    }

    fun importCameraBitmap(bitmap: Bitmap) {
        val s = _editor.value
        val fitted = DrawingEngine.fitBitmapToCanvas(bitmap, s.canvasWidth, s.canvasHeight)
        pushUndoSnapshot()
        val newLayer = LayerData(
            id = "layer_${UUID.randomUUID().toString().take(8)}",
            name = "Foto câmera",
            bitmap = fitted
        )
        val mutable = s.layers.toMutableList()
        mutable.add(newLayer)
        _editor.update {
            it.copy(
                layers = mutable,
                activeLayerId = newLayer.id,
                canvasRevision = it.canvasRevision + 1L
            )
        }
        scheduleAutosave()
        showMessage("Foto da câmera adicionada!")
    }

    fun applyRemoveBackground(tolerance: Int, softEdge: Boolean) {
        val active = getActiveLayer() ?: return
        if (active.locked) {
            showMessage("Destrave a camada antes de tirar o fundo.")
            return
        }
        viewModelScope.launch {
            _editor.update { it.copy(isBusy = true) }
            pushUndoSnapshot()
            val cleaned = withContext(Dispatchers.Default) {
                DrawingEngine.removeBackgroundFromBorders(active.bitmap, tolerance, softEdge)
            }
            _editor.update { state ->
                state.copy(
                    layers = state.layers.map {
                        if (it.id == active.id) it.copy(bitmap = cleaned, revision = it.revision + 1L) else it
                    },
                    canvasRevision = state.canvasRevision + 1L,
                    isBusy = false
                )
            }
            scheduleAutosave()
            showMessage("Fundo removido com transparência!")
        }
    }

    /**
     * Extrai linhas escuras da camada selecionada para uma NOVA camada transparente
     * no topo de todas, opcionalmente criando uma camada transparente de pintura logo abaixo.
     */
    fun applyExtractLineart(threshold: Int, smooth: Boolean, createPaintLayerBelow: Boolean) {
        val active = getActiveLayer() ?: return
        val s = _editor.value
        if (s.layers.size >= 30) {
            showMessage("Muitas camadas abertas para extrair linha.")
            return
        }
        viewModelScope.launch {
            _editor.update { it.copy(isBusy = true) }
            pushUndoSnapshot()
            val lineBitmap = withContext(Dispatchers.Default) {
                DrawingEngine.extractLineart(active.bitmap, threshold, smooth)
            }
            val lineLayer = LayerData(
                id = "layer_${UUID.randomUUID().toString().take(8)}",
                name = "Linhas (Lineart)",
                bitmap = lineBitmap,
                visible = true,
                locked = true, // Travada para proteger a linha enquanto pinta embaixo!
                opacity = 1f
            )
            val mutable = s.layers.toMutableList()
            val nextActiveId = if (createPaintLayerBelow) {
                val paintLayer = LayerData(
                    id = "layer_${UUID.randomUUID().toString().take(8)}",
                    name = "Pintura (baixo)",
                    bitmap = DrawingEngine.createEmptyBitmap(s.canvasWidth, s.canvasHeight),
                    visible = true,
                    locked = false,
                    opacity = 1f
                )
                mutable.add(paintLayer)
                mutable.add(lineLayer)
                paintLayer.id
            } else {
                mutable.add(lineLayer)
                lineLayer.id
            }
            _editor.update {
                it.copy(
                    layers = mutable,
                    activeLayerId = nextActiveId,
                    canvasRevision = it.canvasRevision + 1L,
                    isBusy = false
                )
            }
            scheduleAutosave()
            showMessage(
                if (createPaintLayerBelow) {
                    "Lineart extraída no topo! Você já está na camada de pintura logo abaixo."
                } else {
                    "Lineart extraída em nova camada transparente no topo!"
                }
            )
        }
    }

    // ==================== EXPORT & SHARE ====================

    fun saveProjectAs(newName: String) {
        val s = _editor.value
        if (s.layers.isEmpty()) return
        val clean = newName.trim().ifEmpty { "Sem título" }.take(100)
        val isDifferentName = !clean.equals(s.projectName, ignoreCase = true)
        val targetId = if (isDifferentName) {
            "nyart_${UUID.randomUUID().toString().take(10)}"
        } else {
            s.projectId
        }
        val targetCreated = if (isDifferentName) System.currentTimeMillis() else s.createdAtMillis
        _editor.update {
            it.copy(
                projectId = targetId,
                projectName = clean,
                createdAtMillis = targetCreated
            )
        }
        saveCurrentProject(syncIfSignedIn = true, silent = false)
    }

    fun exportImageToUri(uri: Uri, asJpg: Boolean) {
        val s = _editor.value
        if (s.layers.isEmpty()) return
        viewModelScope.launch {
            _editor.update { it.copy(isBusy = true) }
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val composite = DrawingEngine.compositeProject(
                        layers = s.layers,
                        width = s.canvasWidth,
                        height = s.canvasHeight,
                        backgroundType = s.backgroundType,
                        backgroundColor = s.backgroundColor,
                        forceOpaqueWhiteForJpg = asJpg
                    )
                    try {
                        appContext.contentResolver.openOutputStream(uri)?.use { out ->
                            val format = if (asJpg) Bitmap.CompressFormat.JPEG else Bitmap.CompressFormat.PNG
                            val quality = if (asJpg) 94 else 100
                            check(composite.compress(format, quality, out)) { "Falha ao gravar imagem." }
                        } ?: error("Não foi possível abrir o local selecionado.")
                    } finally {
                        composite.recycle()
                    }
                }
            }
            _editor.update { it.copy(isBusy = false) }
            result.fold(
                onSuccess = {
                    val ext = if (asJpg) "JPG" else "PNG"
                    val extra = when {
                        asJpg && s.backgroundType == BackgroundType.TRANSPARENT -> " (fundo transparente achatado em branco)"
                        !asJpg && s.backgroundType == BackgroundType.TRANSPARENT -> " (com transparência preservada)"
                        else -> ""
                    }
                    showMessage("Arquivo salvo em $ext$extra!")
                },
                onFailure = { err ->
                    showMessage("Falha ao salvar arquivo: ${err.localizedMessage ?: "erro desconhecido"}")
                }
            )
        }
    }

    fun exportImage(asJpg: Boolean) {
        val s = _editor.value
        if (s.layers.isEmpty()) return
        viewModelScope.launch {
            _editor.update { it.copy(isBusy = true) }
            val result = withContext(Dispatchers.IO) {
                val composite = DrawingEngine.compositeProject(
                    layers = s.layers,
                    width = s.canvasWidth,
                    height = s.canvasHeight,
                    backgroundType = s.backgroundType,
                    backgroundColor = s.backgroundColor,
                    forceOpaqueWhiteForJpg = asJpg
                )
                val res = storage.exportToGallery(composite, s.projectName, asJpg)
                composite.recycle()
                res
            }
            _editor.update { it.copy(isBusy = false) }
            result.fold(
                onSuccess = { name ->
                    val ext = if (asJpg) "JPG" else "PNG"
                    val extra = when {
                        asJpg && s.backgroundType == BackgroundType.TRANSPARENT -> " (fundo transparente achatado em branco)"
                        !asJpg && s.backgroundType == BackgroundType.TRANSPARENT -> " (com transparência preservada)"
                        else -> ""
                    }
                    showMessage("Exportado em $ext para Galeria/Nyart ($name)$extra!")
                },
                onFailure = { err ->
                    showMessage("Falha ao exportar: ${err.localizedMessage ?: "erro desconhecido"}")
                }
            )
        }
    }

    fun prepareShareIntent(onIntentReady: (Intent) -> Unit) {
        val s = _editor.value
        if (s.layers.isEmpty()) return
        viewModelScope.launch {
            _editor.update { it.copy(isBusy = true) }
            val result = withContext(Dispatchers.IO) {
                val composite = DrawingEngine.compositeProject(
                    layers = s.layers,
                    width = s.canvasWidth,
                    height = s.canvasHeight,
                    backgroundType = s.backgroundType,
                    backgroundColor = s.backgroundColor
                )
                val res = storage.createShareIntent(composite, s.projectName)
                composite.recycle()
                res
            }
            _editor.update { it.copy(isBusy = false) }
            result.fold(
                onSuccess = onIntentReady,
                onFailure = { err -> showMessage("Erro ao compartilhar: ${err.localizedMessage}") }
            )
        }
    }

    fun createCameraUri(): Uri = storage.createCameraCaptureUri()

    companion object {
        private const val TAG = "NyartViewModel"

        fun create(appContext: Context): NyartViewModel {
            val storage = LocalProjectStorage(appContext)
            val repo = if (GoogleAuthHelper.isFirebaseConfigured(appContext)) {
                try {
                    val dbId = appContext.getString(R.string.firestore_database_id)
                    val db = FirebaseFirestore.getInstance(dbId)
                    FirestoreSyncRepository(db)
                } catch (_: Exception) {
                    null
                }
            } else {
                null
            }
            return NyartViewModel(appContext, storage, repo)
        }
    }
}
