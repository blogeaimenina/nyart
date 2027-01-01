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
import com.example.engine.ImageFilters
import com.example.model.AppSettings
import com.example.model.BackgroundType
import com.example.model.BrushStyle
import com.example.model.BucketReferenceMode
import com.example.model.CloudProjectDoc
import com.example.model.EraserStyle
import com.example.model.FrameStyle
import com.example.model.LayerBlendMode
import com.example.model.LayerData
import com.example.model.LocalProjectMeta
import com.example.model.NyartPalettes
import com.example.model.ShapeType
import com.example.model.SymmetryMode
import com.example.model.SyncStatus
import com.example.model.TextStampConfig
import com.example.model.ToolType
import com.example.model.TransformDraft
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

/**
 * Foto recém-escolhida aguardando decisão da usuária:
 * "Extrair desenho de linha?" -> Sim (abre 3 controles Branco/Preto/Médio) ou Não (mantém foto).
 */
data class PendingPhotoImport(
    val bitmap: Bitmap,
    val sourceLabel: String = "Foto",
    val createNewProject: Boolean = false
)

/**
 * Janela flutuante de imagem de referência para copiar/estudar sem entrar na arte.
 */
data class ReferenceWindowState(
    val visible: Boolean = false,
    val collapsed: Boolean = false,
    val bitmap: Bitmap? = null,
    val grayscale: Boolean = false,
    val flippedH: Boolean = false,
    val zoom: Float = 1f
)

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
    val selectedTool: ToolType = ToolType.BRUSH,
    val selectedBrush: BrushStyle = BrushStyle.DIP_PEN,
    val eraserStyle: EraserStyle = EraserStyle.HARD,
    val selectedColor: Int = 0xFFE04C8A.toInt(),
    val recentColors: List<Int> = NyartPalettes.cuteSwatches.take(8),
    val brushSize: Float = 14f,
    val brushOpacity: Float = 1f,
    val eraserSize: Float = 28f,
    val eraserOpacity: Float = 1f,
    val stabilizerLevel: Int = 3,
    val smartShapesEnabled: Boolean = true,
    val symmetryMode: SymmetryMode = SymmetryMode.NONE,
    val bucketReferenceMode: BucketReferenceMode = BucketReferenceMode.LINE_LAYER,
    val bucketTolerance: Int = 34,
    val magicWandTolerance: Int = 32,
    val selectedShape: ShapeType = ShapeType.HEART,
    val shapeFilled: Boolean = false,
    val selectedFrame: FrameStyle = FrameStyle.ROUNDED_CUTE,
    val frameStrokeWidth: Float = 10f,
    val frameMargin: Float = 36f,
    val textConfig: TextStampConfig = TextStampConfig(),
    val selectedSticker: String = "✨",
    val stickerSize: Float = 120f,
    val hasSelection: Boolean = false,
    val selectionOverlayBitmap: Bitmap? = null,
    val transformDraft: TransformDraft? = null,
    val pendingPhotoImport: PendingPhotoImport? = null,
    val showLineartLevelsForPending: Boolean = false,
    val referenceWindow: ReferenceWindowState = ReferenceWindowState(),
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val zoomScale: Float = 1f,
    val panOffsetX: Float = 0f,
    val panOffsetY: Float = 0f,
    val isZoomLocked: Boolean = false,
    val canvasRevision: Long = 0L,
    val isBusy: Boolean = false,
    val busyLabel: String = "Processando..."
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

    private val _editor = MutableStateFlow(
        EditorUiState(stabilizerLevel = storage.loadSettings().defaultStabilizer)
    )
    val editor: StateFlow<EditorUiState> = _editor.asStateFlow()

    private val _cloud = MutableStateFlow(
        CloudUiState(
            isFirebaseAvailable = GoogleAuthHelper.isFirebaseConfigured(appContext) && cloudRepository != null
        )
    )
    val cloud: StateFlow<CloudUiState> = _cloud.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val history = CanvasHistoryManager(maxStates = 16)
    private var autosaveJob: Job? = null
    private var cloudObserverJob: Job? = null
    private var lastSavedProjectId: String? = storage.getLastProjectId()

    // Máscara de seleção ativa (Varinha/Laço), mantida em memória fora da data class para performance
    var selectionMask: BooleanArray? = null
        private set

    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            _cloud.update { it.copy(isOnline = true) }
            if (_cloud.value.userId != null) syncPendingQueue()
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
            if (_editor.value.transformDraft != null) cancelTransformDraft()
            saveCurrentProject(syncIfSignedIn = true, silent = true)
        }
        _screen.value = target
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val updated = transform(_settings.value)
        _settings.value = updated
        storage.saveSettings(updated)
        _editor.update {
            it.copy(
                isZoomLocked = if (updated.lockZoomWhilePainting) true else it.isZoomLocked,
                stabilizerLevel = updated.defaultStabilizer
            )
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
                for (delId in storage.getPendingDeleteIds()) {
                    val res = repo.deleteCloudProject(delId)
                    if (res.isSuccess) storage.removePendingDeleteId(delId) else hadError = true
                }
                for (meta in storage.listLocalProjects()) {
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
        return _localProjects.value.count { it.pendingSync } + storage.getPendingDeleteIds().size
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
        if (targetId != null) openProject(targetId)
        else createNewProject("Meu Desenho", 1080, 1080, BackgroundType.WHITE, Color.WHITE)
    }

    // ==================== PROJECT LIFECYCLE ====================

    fun createNewProject(
        name: String,
        width: Int,
        height: Int,
        backgroundType: BackgroundType,
        backgroundColor: Int
    ) {
        val safeW = width.coerceIn(256, 2560)
        val safeH = height.coerceIn(256, 2560)
        val cleanName = name.trim().ifEmpty { "Meu Desenho" }.take(100)
        val projectId = "nyart_${UUID.randomUUID().toString().take(10)}"
        val now = System.currentTimeMillis()
        val firstLayer = LayerData(
            id = "layer_${UUID.randomUUID().toString().take(8)}",
            name = "Camada 1",
            bitmap = DrawingEngine.createEmptyBitmap(safeW, safeH)
        )
        clearSelectionInternal()
        history.clear()
        val currentRef = _editor.value.referenceWindow
        _editor.value = EditorUiState(
            projectId = projectId,
            projectName = cleanName,
            canvasWidth = safeW,
            canvasHeight = safeH,
            backgroundType = backgroundType,
            backgroundColor = backgroundColor,
            createdAtMillis = now,
            layers = listOf(firstLayer),
            activeLayerId = firstLayer.id,
            stabilizerLevel = _settings.value.defaultStabilizer,
            isZoomLocked = _settings.value.lockZoomWhilePainting,
            referenceWindow = currentRef,
            canvasRevision = 1L
        )
        _screen.value = AppScreen.EDITOR
        saveCurrentProject(syncIfSignedIn = true, silent = true)
    }

    fun openProject(projectId: String) {
        val meta = _projects.value.firstOrNull { it.id == projectId }
        viewModelScope.launch {
            _editor.update { it.copy(isBusy = true, busyLabel = "Abrindo projeto...") }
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
            clearSelectionInternal()
            history.clear()
            storage.setLastProjectId(projectId)
            lastSavedProjectId = projectId
            val currentRef = _editor.value.referenceWindow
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
                stabilizerLevel = _settings.value.defaultStabilizer,
                isZoomLocked = _settings.value.lockZoomWhilePainting,
                referenceWindow = currentRef,
                canvasRevision = 1L,
                isBusy = false
            )
            _screen.value = AppScreen.EDITOR
        }
    }

    fun duplicateProject(projectId: String, openCopy: Boolean = false) {
        viewModelScope.launch {
            _editor.update { it.copy(isBusy = true, busyLabel = "Duplicando projeto...") }
            val newMeta = withContext(Dispatchers.IO) {
                val loaded = storage.loadProject(projectId) ?: return@withContext null
                val newId = "nyart_${UUID.randomUUID().toString().take(10)}"
                val copyName = "${loaded.meta.name} (cópia)".take(100)
                val now = System.currentTimeMillis()
                val clonedLayers = loaded.layers.map { l ->
                    l.copy(id = "layer_${UUID.randomUUID().toString().take(8)}")
                }
                val saved = storage.saveProject(
                    projectId = newId,
                    name = copyName,
                    width = loaded.meta.width,
                    height = loaded.meta.height,
                    backgroundType = loaded.meta.backgroundType,
                    backgroundColor = loaded.meta.backgroundColor,
                    layers = clonedLayers,
                    createdAtMillis = now,
                    pendingSync = _cloud.value.userId != null,
                    syncedToCloud = false
                )
                loaded.layers.forEach { it.bitmap.recycle() }
                saved
            }
            _editor.update { it.copy(isBusy = false) }
            if (newMeta == null) {
                showMessage("Não foi possível duplicar o projeto.")
                return@launch
            }
            refreshLocalProjects()
            if (openCopy) {
                openProject(newMeta.id)
            }
            showMessage("Projeto duplicado: \"${newMeta.name}\"!")
        }
    }

    fun duplicateCurrentProject() {
        val s = _editor.value
        if (s.layers.isEmpty()) return
        viewModelScope.launch {
            _editor.update { it.copy(isBusy = true, busyLabel = "Duplicando projeto...") }
            val newId = "nyart_${UUID.randomUUID().toString().take(10)}"
            val copyName = "${s.projectName} (cópia)".take(100)
            val now = System.currentTimeMillis()
            val clonedLayers = withContext(Dispatchers.Default) {
                s.layers.map { l ->
                    l.copy(
                        id = "layer_${UUID.randomUUID().toString().take(8)}",
                        bitmap = l.bitmap.copy(Bitmap.Config.ARGB_8888, true)
                    )
                }
            }
            withContext(Dispatchers.IO) {
                // Salva o original antes de trocar para a cópia
                storage.saveProject(
                    projectId = s.projectId,
                    name = s.projectName,
                    width = s.canvasWidth,
                    height = s.canvasHeight,
                    backgroundType = s.backgroundType,
                    backgroundColor = s.backgroundColor,
                    layers = s.layers,
                    createdAtMillis = s.createdAtMillis,
                    pendingSync = _cloud.value.userId != null,
                    syncedToCloud = false
                )
                storage.saveProject(
                    projectId = newId,
                    name = copyName,
                    width = s.canvasWidth,
                    height = s.canvasHeight,
                    backgroundType = s.backgroundType,
                    backgroundColor = s.backgroundColor,
                    layers = clonedLayers,
                    createdAtMillis = now,
                    pendingSync = _cloud.value.userId != null,
                    syncedToCloud = false
                )
            }
            history.clear()
            _editor.update {
                it.copy(
                    projectId = newId,
                    projectName = copyName,
                    createdAtMillis = now,
                    layers = clonedLayers,
                    activeLayerId = clonedLayers.last().id,
                    canUndo = false,
                    canRedo = false,
                    canvasRevision = it.canvasRevision + 1L,
                    isBusy = false
                )
            }
            refreshLocalProjects()
            showMessage("Projeto duplicado e aberto como \"$copyName\"!")
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { storage.deleteLocalProject(projectId) }
            val uid = _cloud.value.userId
            if (uid != null && cloudRepository != null) {
                if (checkOnline()) {
                    val res = cloudRepository.deleteCloudProject(projectId)
                    if (res.isFailure) storage.addPendingDeleteId(projectId)
                } else {
                    storage.addPendingDeleteId(projectId)
                }
            }
            if (_editor.value.projectId == projectId && _screen.value == AppScreen.EDITOR) {
                _editor.update { it.copy(projectId = "", layers = emptyList()) }
                _screen.value = AppScreen.HOME
            }
            refreshLocalProjects()
            showMessage("Projeto excluído.")
        }
    }

    fun renameProject(projectId: String, newName: String) {
        val clean = newName.trim().ifEmpty { "Sem título" }.take(100)
        viewModelScope.launch {
            withContext(Dispatchers.IO) { storage.renameLocalProject(projectId, clean) }
            if (_editor.value.projectId == projectId) {
                _editor.update { it.copy(projectName = clean) }
            }
            refreshLocalProjects()
            if (_cloud.value.userId != null) syncPendingQueue()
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
            if (!silent) showMessage("Projeto salvo no aparelho!")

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

    // ==================== FLUXO PRINCIPAL: ADICIONAR FOTO -> EXTRAIR DESENHO DE LINHA? ====================

    /**
     * Ponto único de entrada para foto da Galeria ou Câmera (tanto da tela inicial quanto do editor).
     * Faz downscale seguro <= 2048px fora da thread principal e abre a pergunta:
     * "Extrair desenho de linha?"
     */
    fun preparePhotoImport(uri: Uri, createNewProject: Boolean, sourceLabel: String = "Foto") {
        viewModelScope.launch {
            _editor.update { it.copy(isBusy = true, busyLabel = "Carregando foto...") }
            val decoded = withContext(Dispatchers.IO) { storage.decodeImageFromUri(uri, 2048) }
            if (decoded == null) {
                _editor.update { it.copy(isBusy = false) }
                showMessage("Não foi possível abrir a foto selecionada.")
                return@launch
            }

            if (createNewProject) {
                val w = decoded.width.coerceIn(512, 2048)
                val h = decoded.height.coerceIn(512, 2048)
                val fitted = withContext(Dispatchers.Default) {
                    DrawingEngine.fitBitmapToCanvas(decoded, w, h)
                }
                if (fitted !== decoded) decoded.recycle()

                val projectId = "nyart_${UUID.randomUUID().toString().take(10)}"
                val now = System.currentTimeMillis()
                val baseLayer = LayerData(
                    id = "layer_${UUID.randomUUID().toString().take(8)}",
                    name = "Camada 1",
                    bitmap = DrawingEngine.createEmptyBitmap(w, h)
                )
                clearSelectionInternal()
                history.clear()
                val currentRef = _editor.value.referenceWindow
                _editor.value = EditorUiState(
                    projectId = projectId,
                    projectName = "Desenho de Foto",
                    canvasWidth = w,
                    canvasHeight = h,
                    backgroundType = BackgroundType.WHITE,
                    backgroundColor = Color.WHITE,
                    createdAtMillis = now,
                    layers = listOf(baseLayer),
                    activeLayerId = baseLayer.id,
                    stabilizerLevel = _settings.value.defaultStabilizer,
                    isZoomLocked = _settings.value.lockZoomWhilePainting,
                    pendingPhotoImport = PendingPhotoImport(fitted, sourceLabel, true),
                    showLineartLevelsForPending = false,
                    referenceWindow = currentRef,
                    canvasRevision = 1L,
                    isBusy = false
                )
                _screen.value = AppScreen.EDITOR
            } else {
                val s = _editor.value
                val fitted = withContext(Dispatchers.Default) {
                    DrawingEngine.fitBitmapToCanvas(decoded, s.canvasWidth, s.canvasHeight)
                }
                if (fitted !== decoded) decoded.recycle()
                _editor.update {
                    it.copy(
                        pendingPhotoImport = PendingPhotoImport(fitted, sourceLabel, false),
                        showLineartLevelsForPending = false,
                        isBusy = false
                    )
                }
            }
        }
    }

    fun openLineartExtractorForPendingPhoto() {
        _editor.update { it.copy(showLineartLevelsForPending = true) }
    }

    fun cancelPendingPhotoImport() {
        val pending = _editor.value.pendingPhotoImport
        if (pending != null && !pending.bitmap.isRecycled) {
            pending.bitmap.recycle()
        }
        _editor.update {
            it.copy(pendingPhotoImport = null, showLineartLevelsForPending = false)
        }
    }

    fun confirmImportAsOriginalPhoto() {
        val pending = _editor.value.pendingPhotoImport ?: return
        val s = _editor.value
        pushUndoSnapshot()
        val photoLayer = LayerData(
            id = "layer_${UUID.randomUUID().toString().take(8)}",
            name = "${pending.sourceLabel} ${s.layers.size + 1}",
            bitmap = pending.bitmap
        )
        val mutable = s.layers.toMutableList()
        if (pending.createNewProject && mutable.size == 1) {
            // Substitui a camada vazia inicial pela foto e adiciona camada Pintura acima
            mutable[0] = photoLayer
        } else {
            mutable.add(photoLayer)
        }
        _editor.update {
            it.copy(
                layers = mutable,
                activeLayerId = photoLayer.id,
                pendingPhotoImport = null,
                showLineartLevelsForPending = false,
                canvasRevision = it.canvasRevision + 1L
            )
        }
        scheduleAutosave()
        showMessage("Foto adicionada como camada!")
    }

    /**
     * Confirma a extração de desenho de linha (Branco / Preto / Médio) a partir da foto importada:
     * 1) Cria camada "Linha" NO TOPO apenas com as linhas pretas sobre transparente (papel removido!)
     * 2) Cria e SELECIONA automaticamente a camada transparente "Pintura" logo ABAIXO da "Linha"
     * 3) Configura Balde inteligente para respeitar a camada "Linha"
     * 4) Mostra o aviso curto: "Pinte na camada Pintura, abaixo da Linha"
     */
    fun confirmExtractedLineartFromPendingPhoto(
        whitePercent: Float,
        blackPercent: Float,
        midPercent: Float
    ) {
        val pending = _editor.value.pendingPhotoImport ?: return
        val s = _editor.value
        viewModelScope.launch {
            _editor.update { it.copy(isBusy = true, busyLabel = "Extraindo desenho de linha...") }
            pushUndoSnapshot()
            val lineBitmap = withContext(Dispatchers.Default) {
                ImageFilters.extractLineartLevels(
                    source = pending.bitmap,
                    whitePercent = whitePercent,
                    blackPercent = blackPercent,
                    midPercent = midPercent
                )
            }
            if (!pending.bitmap.isRecycled) pending.bitmap.recycle()

            val paintLayer = LayerData(
                id = "layer_${UUID.randomUUID().toString().take(8)}",
                name = "Pintura",
                bitmap = DrawingEngine.createEmptyBitmap(s.canvasWidth, s.canvasHeight),
                visible = true,
                locked = false,
                opacity = 1f
            )
            val lineLayer = LayerData(
                id = "layer_${UUID.randomUUID().toString().take(8)}",
                name = "Linha",
                bitmap = lineBitmap,
                visible = true,
                locked = false,
                opacity = 1f
            )

            val mutable = if (pending.createNewProject && s.layers.size == 1) {
                mutableListOf(paintLayer, lineLayer)
            } else {
                s.layers.toMutableList().apply {
                    add(paintLayer)
                    add(lineLayer)
                }
            }

            _editor.update {
                it.copy(
                    layers = mutable,
                    activeLayerId = paintLayer.id,
                    selectedTool = ToolType.BRUSH,
                    bucketReferenceMode = BucketReferenceMode.LINE_LAYER,
                    pendingPhotoImport = null,
                    showLineartLevelsForPending = false,
                    canvasRevision = it.canvasRevision + 1L,
                    isBusy = false
                )
            }
            scheduleAutosave()
            showMessage("Pinte na camada Pintura, abaixo da Linha!")
        }
    }

    /**
     * Extrai desenho de linha de uma camada já existente (via menu de Filtros ou botão rápido).
     */
    fun applyExtractLineartOnActiveLayer(
        whitePercent: Float,
        blackPercent: Float,
        midPercent: Float,
        createPaintBelow: Boolean = true
    ) {
        val active = getActiveLayer() ?: return
        val s = _editor.value
        if (s.layers.size >= 30) {
            showMessage("Muitas camadas abertas para extrair linha.")
            return
        }
        viewModelScope.launch {
            _editor.update { it.copy(isBusy = true, busyLabel = "Extraindo desenho de linha...") }
            pushUndoSnapshot()
            val lineBitmap = withContext(Dispatchers.Default) {
                ImageFilters.extractLineartLevels(
                    source = active.bitmap,
                    whitePercent = whitePercent,
                    blackPercent = blackPercent,
                    midPercent = midPercent
                )
            }
            val lineLayer = LayerData(
                id = "layer_${UUID.randomUUID().toString().take(8)}",
                name = "Linha",
                bitmap = lineBitmap,
                visible = true,
                locked = false,
                opacity = 1f
            )
            val mutable = s.layers.toMutableList()
            val nextActiveId = if (createPaintBelow) {
                val paintLayer = LayerData(
                    id = "layer_${UUID.randomUUID().toString().take(8)}",
                    name = "Pintura",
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
                    bucketReferenceMode = BucketReferenceMode.LINE_LAYER,
                    canvasRevision = it.canvasRevision + 1L,
                    isBusy = false
                )
            }
            scheduleAutosave()
            showMessage(
                if (createPaintBelow) "Pinte na camada Pintura, abaixo da Linha!"
                else "Desenho de linha extraído na camada Linha!"
            )
        }
    }

    // ==================== JANELA DE REFERÊNCIA FLUTUANTE ====================

    fun loadReferenceImage(uri: Uri) {
        viewModelScope.launch {
            val decoded = withContext(Dispatchers.IO) { storage.decodeImageFromUri(uri, 1024) }
            if (decoded == null) {
                showMessage("Não foi possível abrir a imagem de referência.")
                return@launch
            }
            val prev = _editor.value.referenceWindow.bitmap
            if (prev != null && !prev.isRecycled) prev.recycle()
            _editor.update {
                it.copy(
                    referenceWindow = ReferenceWindowState(
                        visible = true,
                        collapsed = false,
                        bitmap = decoded,
                        grayscale = false,
                        flippedH = false,
                        zoom = 1f
                    )
                )
            }
            showMessage("Imagem de referência aberta! Ela não entra na arte final.")
        }
    }

    fun toggleReferenceWindowVisible() {
        _editor.update { state ->
            state.copy(
                referenceWindow = state.referenceWindow.copy(
                    visible = !state.referenceWindow.visible,
                    collapsed = false
                )
            )
        }
    }

    fun toggleReferenceCollapsed() {
        _editor.update { state ->
            state.copy(
                referenceWindow = state.referenceWindow.copy(
                    collapsed = !state.referenceWindow.collapsed
                )
            )
        }
    }

    fun toggleReferenceGrayscale() {
        _editor.update { state ->
            state.copy(
                referenceWindow = state.referenceWindow.copy(
                    grayscale = !state.referenceWindow.grayscale
                )
            )
        }
    }

    fun toggleReferenceFlip() {
        _editor.update { state ->
            state.copy(
                referenceWindow = state.referenceWindow.copy(
                    flippedH = !state.referenceWindow.flippedH
                )
            )
        }
    }

    fun setReferenceZoom(zoom: Float) {
        _editor.update { state ->
            state.copy(
                referenceWindow = state.referenceWindow.copy(
                    zoom = zoom.coerceIn(0.6f, 3.5f)
                )
            )
        }
    }

    fun closeReferenceWindow() {
        _editor.update { state ->
            state.copy(referenceWindow = state.referenceWindow.copy(visible = false))
        }
    }

    fun pickColorFromReference(normX: Float, normY: Float) {
        val ref = _editor.value.referenceWindow
        val bmp = ref.bitmap ?: return
        if (bmp.isRecycled) return
        val ux = (if (ref.flippedH) 1f - normX else normX).coerceIn(0f, 1f)
        val uy = normY.coerceIn(0f, 1f)
        val px = (ux * (bmp.width - 1)).roundToInt().coerceIn(0, bmp.width - 1)
        val py = (uy * (bmp.height - 1)).roundToInt().coerceIn(0, bmp.height - 1)
        val c = bmp.getPixel(px, py)
        val opaque = Color.rgb(Color.red(c), Color.green(c), Color.blue(c))
        selectColor(opaque)
        showMessage("Cor capturada da referência!")
    }

    // ==================== FERRAMENTAS, PINCÉIS, OPACIDADE, ESTABILIZADOR ====================

    fun selectTool(tool: ToolType) {
        if (_editor.value.selectedTool == ToolType.TRANSFORM && tool != ToolType.TRANSFORM && _editor.value.transformDraft != null) {
            applyTransformDraft()
        }
        _editor.update {
            it.copy(
                selectedTool = tool,
                transformDraft = if (tool == ToolType.TRANSFORM) (it.transformDraft ?: TransformDraft()) else null
            )
        }
    }

    fun selectBrush(brush: BrushStyle) {
        _editor.update { it.copy(selectedBrush = brush, selectedTool = ToolType.BRUSH) }
    }

    fun selectEraserStyle(style: EraserStyle) {
        _editor.update { it.copy(eraserStyle = style, selectedTool = ToolType.ERASER) }
    }

    fun selectColor(color: Int) {
        val opaque = Color.rgb(Color.red(color), Color.green(color), Color.blue(color))
        _editor.update { state ->
            val updatedRecent = (listOf(opaque) + state.recentColors.filterNot { it == opaque }).take(12)
            state.copy(selectedColor = opaque, recentColors = updatedRecent)
        }
    }

    fun setBrushSize(size: Float) = _editor.update { it.copy(brushSize = size.coerceIn(2f, 140f)) }
    fun setBrushOpacity(opacity: Float) = _editor.update { it.copy(brushOpacity = opacity.coerceIn(0.05f, 1f)) }
    fun setEraserSize(size: Float) = _editor.update { it.copy(eraserSize = size.coerceIn(4f, 160f)) }
    fun setEraserOpacity(opacity: Float) = _editor.update { it.copy(eraserOpacity = opacity.coerceIn(0.05f, 1f)) }
    fun setStabilizerLevel(level: Int) = _editor.update { it.copy(stabilizerLevel = level.coerceIn(0, 10)) }
    fun setSmartShapesEnabled(enabled: Boolean) = _editor.update { it.copy(smartShapesEnabled = enabled) }
    fun setSymmetryMode(mode: SymmetryMode) = _editor.update { it.copy(symmetryMode = mode) }
    fun setBucketReferenceMode(mode: BucketReferenceMode) = _editor.update { it.copy(bucketReferenceMode = mode) }
    fun setBucketTolerance(tol: Int) = _editor.update { it.copy(bucketTolerance = tol.coerceIn(5, 110)) }
    fun setMagicWandTolerance(tol: Int) = _editor.update { it.copy(magicWandTolerance = tol.coerceIn(5, 110)) }
    fun selectShape(shape: ShapeType) = _editor.update { it.copy(selectedShape = shape) }
    fun setShapeFilled(filled: Boolean) = _editor.update { it.copy(shapeFilled = filled) }
    fun selectFrame(frame: FrameStyle) = _editor.update { it.copy(selectedFrame = frame) }
    fun setFrameStrokeWidth(width: Float) = _editor.update { it.copy(frameStrokeWidth = width.coerceIn(2f, 40f)) }
    fun setFrameMargin(margin: Float) = _editor.update { it.copy(frameMargin = margin.coerceIn(0f, 160f)) }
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

    // ==================== HISTÓRICO (DESFAZER / REFAZER) ====================

    fun pushUndoSnapshot() {
        val s = _editor.value
        if (s.layers.isEmpty()) return
        history.pushUndo(
            layers = s.layers,
            activeLayerId = s.activeLayerId,
            canvasWidth = s.canvasWidth,
            canvasHeight = s.canvasHeight,
            backgroundType = s.backgroundType,
            backgroundColor = s.backgroundColor
        )
        _editor.update { it.copy(canUndo = history.canUndo, canRedo = history.canRedo) }
    }

    fun undo() {
        val s = _editor.value
        val prev = history.undo(
            currentLayers = s.layers,
            activeLayerId = s.activeLayerId,
            canvasWidth = s.canvasWidth,
            canvasHeight = s.canvasHeight,
            backgroundType = s.backgroundType,
            backgroundColor = s.backgroundColor
        ) ?: return
        restoreHistoryState(prev)
    }

    fun redo() {
        val s = _editor.value
        val next = history.redo(
            currentLayers = s.layers,
            activeLayerId = s.activeLayerId,
            canvasWidth = s.canvasWidth,
            canvasHeight = s.canvasHeight,
            backgroundType = s.backgroundType,
            backgroundColor = s.backgroundColor
        ) ?: return
        restoreHistoryState(next)
    }

    private fun restoreHistoryState(state: HistoryState) {
        val restoredLayers = state.layers.map { snap ->
            val bmp = BitmapFactory.decodeByteArray(snap.pngBytes, 0, snap.pngBytes.size)
                ?.copy(Bitmap.Config.ARGB_8888, true)
                ?: DrawingEngine.createEmptyBitmap(state.canvasWidth, state.canvasHeight)
            LayerData(
                id = snap.id,
                name = snap.name,
                bitmap = bmp,
                visible = snap.visible,
                locked = snap.locked,
                alphaLock = snap.alphaLock,
                clipping = snap.clipping,
                blendMode = snap.blendMode,
                opacity = snap.opacity,
                revision = System.nanoTime()
            )
        }
        if (state.canvasWidth != _editor.value.canvasWidth || state.canvasHeight != _editor.value.canvasHeight) {
            clearSelectionInternal()
        }
        _editor.update {
            it.copy(
                canvasWidth = state.canvasWidth,
                canvasHeight = state.canvasHeight,
                layers = restoredLayers,
                activeLayerId = state.activeLayerId.takeIf { id -> restoredLayers.any { l -> l.id == id } }
                    ?: restoredLayers.last().id,
                backgroundType = state.backgroundType,
                backgroundColor = state.backgroundColor,
                transformDraft = null,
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

    // ==================== FERRAMENTAS DE TOQUE / AÇÃO NO CANVAS ====================

    fun getActiveLayer(): LayerData? {
        val s = _editor.value
        return s.layers.firstOrNull { it.id == s.activeLayerId }
    }

    fun canDrawOnActiveLayer(): Boolean {
        val active = getActiveLayer() ?: return false
        if (active.locked) {
            showMessage("Camada \"${active.name}\" está travada (destrave o cadeado).")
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
        viewModelScope.launch {
            _editor.update { it.copy(isBusy = true, busyLabel = "Preenchendo...") }
            pushUndoSnapshot()
            val changed = withContext(Dispatchers.Default) {
                val refBitmap: Bitmap
                var recycleRef = false
                when (s.bucketReferenceMode) {
                    BucketReferenceMode.ACTIVE_LAYER -> {
                        refBitmap = active.bitmap
                    }
                    BucketReferenceMode.ALL_LAYERS -> {
                        refBitmap = DrawingEngine.createEmptyBitmap(s.canvasWidth, s.canvasHeight)
                        DrawingEngine.drawLayersWithClipping(Canvas(refBitmap), s.layers, s.canvasWidth, s.canvasHeight)
                        recycleRef = true
                    }
                    BucketReferenceMode.LINE_LAYER -> {
                        val lineLayers = s.layers.filter {
                            it.visible && (it.name.contains("linha", ignoreCase = true) || it.name.contains("line", ignoreCase = true))
                        }
                        if (lineLayers.isNotEmpty()) {
                            refBitmap = DrawingEngine.createEmptyBitmap(s.canvasWidth, s.canvasHeight)
                            val c = Canvas(refBitmap)
                            c.drawBitmap(active.bitmap, 0f, 0f, null)
                            for (ll in lineLayers) {
                                if (ll.id != active.id) c.drawBitmap(ll.bitmap, 0f, 0f, null)
                            }
                            recycleRef = true
                        } else {
                            // Sem camada chamada Linha: usa todas as camadas visíveis para facilitar!
                            refBitmap = DrawingEngine.createEmptyBitmap(s.canvasWidth, s.canvasHeight)
                            DrawingEngine.drawLayersWithClipping(Canvas(refBitmap), s.layers, s.canvasWidth, s.canvasHeight)
                            recycleRef = true
                        }
                    }
                }
                val ok = DrawingEngine.floodFillSmart(
                    targetBitmap = active.bitmap,
                    referenceBitmap = refBitmap,
                    startX = canvasX.roundToInt(),
                    startY = canvasY.roundToInt(),
                    fillColor = s.selectedColor,
                    opacity = s.brushOpacity,
                    tolerance = s.bucketTolerance,
                    expandGapPx = true,
                    alphaLock = active.alphaLock,
                    selectionMask = selectionMask
                )
                if (recycleRef) refBitmap.recycle()
                ok
            }
            _editor.update { it.copy(isBusy = false) }
            if (changed) notifyCanvasMutated()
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
        selectColor(picked)
        showMessage("Cor capturada!")
    }

    fun applyShape(start: PointF, end: PointF) {
        if (!canDrawOnActiveLayer()) return
        val active = getActiveLayer() ?: return
        val s = _editor.value
        pushUndoSnapshot()
        val overlay = DrawingEngine.createEmptyBitmap(s.canvasWidth, s.canvasHeight)
        DrawingEngine.drawShape(
            canvas = Canvas(overlay),
            shapeType = s.selectedShape,
            start = start,
            end = end,
            color = s.selectedColor,
            strokeWidth = s.brushSize,
            opacity = 1f,
            filled = s.shapeFilled
        )
        DrawingEngine.commitOverlayToLayer(
            layerBitmap = active.bitmap,
            overlayBitmap = overlay,
            opacity = s.brushOpacity,
            alphaLock = active.alphaLock,
            selectionMask = selectionMask,
            isEraser = false
        )
        overlay.recycle()
        notifyCanvasMutated()
    }

    fun applyTextAt(canvasX: Float, canvasY: Float) {
        if (!canDrawOnActiveLayer()) return
        val active = getActiveLayer() ?: return
        val s = _editor.value
        if (s.textConfig.text.isBlank()) {
            showMessage("Digite um texto nas opções de Texto antes de tocar na tela.")
            return
        }
        pushUndoSnapshot()
        val overlay = DrawingEngine.createEmptyBitmap(s.canvasWidth, s.canvasHeight)
        DrawingEngine.drawTextStamp(
            canvas = Canvas(overlay),
            config = s.textConfig,
            x = canvasX,
            y = canvasY,
            color = s.selectedColor,
            opacity = 1f
        )
        DrawingEngine.commitOverlayToLayer(
            layerBitmap = active.bitmap,
            overlayBitmap = overlay,
            opacity = s.brushOpacity,
            alphaLock = active.alphaLock,
            selectionMask = selectionMask,
            isEraser = false
        )
        overlay.recycle()
        notifyCanvasMutated()
    }

    fun applyStickerAt(canvasX: Float, canvasY: Float) {
        if (!canDrawOnActiveLayer()) return
        val active = getActiveLayer() ?: return
        val s = _editor.value
        pushUndoSnapshot()
        val overlay = DrawingEngine.createEmptyBitmap(s.canvasWidth, s.canvasHeight)
        DrawingEngine.drawStickerStamp(
            canvas = Canvas(overlay),
            emoji = s.selectedSticker,
            x = canvasX,
            y = canvasY,
            sizePx = s.stickerSize,
            opacity = 1f
        )
        DrawingEngine.commitOverlayToLayer(
            layerBitmap = active.bitmap,
            overlayBitmap = overlay,
            opacity = s.brushOpacity,
            alphaLock = active.alphaLock,
            selectionMask = selectionMask,
            isEraser = false
        )
        overlay.recycle()
        notifyCanvasMutated()
    }

    fun applyFrameStamp() {
        if (!canDrawOnActiveLayer()) return
        val active = getActiveLayer() ?: return
        val s = _editor.value
        pushUndoSnapshot()
        val overlay = DrawingEngine.createEmptyBitmap(s.canvasWidth, s.canvasHeight)
        DrawingEngine.drawFrame(
            canvas = Canvas(overlay),
            style = s.selectedFrame,
            width = s.canvasWidth,
            height = s.canvasHeight,
            color = s.selectedColor,
            strokeWidth = s.frameStrokeWidth,
            marginPx = s.frameMargin,
            opacity = 1f
        )
        DrawingEngine.commitOverlayToLayer(
            layerBitmap = active.bitmap,
            overlayBitmap = overlay,
            opacity = s.brushOpacity,
            alphaLock = active.alphaLock,
            selectionMask = selectionMask,
            isEraser = false
        )
        overlay.recycle()
        notifyCanvasMutated()
        showMessage("Moldura aplicada na camada \"${active.name}\"!")
    }

    // ==================== SELEÇÃO (VARINHA MÁGICA E LAÇO) ====================

    fun applyMagicWand(canvasX: Float, canvasY: Float) {
        val s = _editor.value
        val active = getActiveLayer() ?: return
        viewModelScope.launch {
            _editor.update { it.copy(isBusy = true, busyLabel = "Selecionando área...") }
            val result = withContext(Dispatchers.Default) {
                val ref = if (s.bucketReferenceMode == BucketReferenceMode.ACTIVE_LAYER) {
                    active.bitmap
                } else {
                    DrawingEngine.createEmptyBitmap(s.canvasWidth, s.canvasHeight).also {
                        DrawingEngine.drawLayersWithClipping(Canvas(it), s.layers, s.canvasWidth, s.canvasHeight)
                    }
                }
                val mask = ImageFilters.magicWandSelect(
                    reference = ref,
                    startX = canvasX.roundToInt(),
                    startY = canvasY.roundToInt(),
                    tolerance = s.magicWandTolerance
                )
                if (ref !== active.bitmap) ref.recycle()
                val any = mask.any { it }
                val overlay = if (any) ImageFilters.buildSelectionOverlayBitmap(mask, s.canvasWidth, s.canvasHeight) else null
                Pair(if (any) mask else null, overlay)
            }
            val oldOverlay = _editor.value.selectionOverlayBitmap
            selectionMask = result.first
            _editor.update {
                it.copy(
                    hasSelection = result.first != null,
                    selectionOverlayBitmap = result.second,
                    canvasRevision = it.canvasRevision + 1L,
                    isBusy = false
                )
            }
            if (oldOverlay != null && oldOverlay !== result.second && !oldOverlay.isRecycled) oldOverlay.recycle()
            showMessage(if (result.first != null) "Área selecionada! Agora você só pinta dentro dela." else "Nenhuma área selecionada.")
        }
    }

    fun applyLassoSelection(points: List<PointF>) {
        if (points.size < 3) return
        val s = _editor.value
        viewModelScope.launch {
            _editor.update { it.copy(isBusy = true, busyLabel = "Criando seleção por laço...") }
            val result = withContext(Dispatchers.Default) {
                val mask = ImageFilters.lassoPolygonSelect(s.canvasWidth, s.canvasHeight, points)
                val any = mask.any { it }
                val overlay = if (any) ImageFilters.buildSelectionOverlayBitmap(mask, s.canvasWidth, s.canvasHeight) else null
                Pair(if (any) mask else null, overlay)
            }
            val oldOverlay = _editor.value.selectionOverlayBitmap
            selectionMask = result.first
            _editor.update {
                it.copy(
                    hasSelection = result.first != null,
                    selectionOverlayBitmap = result.second,
                    canvasRevision = it.canvasRevision + 1L,
                    isBusy = false
                )
            }
            if (oldOverlay != null && oldOverlay !== result.second && !oldOverlay.isRecycled) oldOverlay.recycle()
            showMessage(if (result.first != null) "Seleção por laço criada!" else "Desenhe uma área fechada com o laço.")
        }
    }

    fun clearSelection() {
        clearSelectionInternal()
        _editor.update { it.copy(hasSelection = false, selectionOverlayBitmap = null, canvasRevision = it.canvasRevision + 1L) }
        showMessage("Seleção limpa.")
    }

    private fun clearSelectionInternal() {
        selectionMask = null
        val old = _editor.value.selectionOverlayBitmap
        if (old != null && !old.isRecycled) old.recycle()
    }

    fun invertSelection() {
        val current = selectionMask ?: return
        val s = _editor.value
        viewModelScope.launch {
            val inv = BooleanArray(current.size) { !current[it] }
            val overlay = withContext(Dispatchers.Default) {
                ImageFilters.buildSelectionOverlayBitmap(inv, s.canvasWidth, s.canvasHeight)
            }
            val old = _editor.value.selectionOverlayBitmap
            selectionMask = inv
            _editor.update {
                it.copy(hasSelection = true, selectionOverlayBitmap = overlay, canvasRevision = it.canvasRevision + 1L)
            }
            if (old != null && old !== overlay && !old.isRecycled) old.recycle()
            showMessage("Seleção invertida!")
        }
    }

    fun fillSelection() {
        val mask = selectionMask ?: return
        if (!canDrawOnActiveLayer()) return
        val active = getActiveLayer() ?: return
        val s = _editor.value
        pushUndoSnapshot()
        val overlay = DrawingEngine.createFilledBitmap(s.canvasWidth, s.canvasHeight, s.selectedColor)
        DrawingEngine.commitOverlayToLayer(
            layerBitmap = active.bitmap,
            overlayBitmap = overlay,
            opacity = s.brushOpacity,
            alphaLock = active.alphaLock,
            selectionMask = mask,
            isEraser = false
        )
        overlay.recycle()
        notifyCanvasMutated()
        showMessage("Seleção preenchida!")
    }

    fun eraseSelection() {
        val mask = selectionMask ?: return
        if (!canDrawOnActiveLayer()) return
        val active = getActiveLayer() ?: return
        val s = _editor.value
        pushUndoSnapshot()
        val overlay = DrawingEngine.createFilledBitmap(s.canvasWidth, s.canvasHeight, Color.BLACK)
        DrawingEngine.commitOverlayToLayer(
            layerBitmap = active.bitmap,
            overlayBitmap = overlay,
            opacity = 1f,
            alphaLock = false,
            selectionMask = mask,
            isEraser = true
        )
        overlay.recycle()
        notifyCanvasMutated()
        showMessage("Conteúdo dentro da seleção apagado!")
    }

    // ==================== TRANSFORMAR CAMADA ====================

    fun updateTransformDraft(transform: (TransformDraft) -> TransformDraft) {
        _editor.update { state ->
            val current = state.transformDraft ?: TransformDraft()
            state.copy(transformDraft = transform(current))
        }
    }

    fun applyTransformDraft() {
        val draft = _editor.value.transformDraft ?: return
        val active = getActiveLayer() ?: return
        if (active.locked) {
            showMessage("Destrave a camada antes de transformar.")
            return
        }
        val unchanged = draft.offsetX == 0f && draft.offsetY == 0f && draft.scale == 1f && draft.rotationDeg == 0f
        if (unchanged) {
            _editor.update { it.copy(transformDraft = null, selectedTool = ToolType.BRUSH) }
            return
        }
        pushUndoSnapshot()
        val transformed = DrawingEngine.transformBitmap(active.bitmap, draft)
        _editor.update { state ->
            state.copy(
                layers = state.layers.map {
                    if (it.id == active.id) it.copy(bitmap = transformed, revision = it.revision + 1L) else it
                },
                transformDraft = null,
                selectedTool = ToolType.BRUSH,
                canvasRevision = state.canvasRevision + 1L
            )
        }
        scheduleAutosave()
        showMessage("Transformação aplicada!")
    }

    fun cancelTransformDraft() {
        _editor.update { it.copy(transformDraft = null, selectedTool = ToolType.BRUSH) }
    }

    // ==================== GERENCIAMENTO COMPLETO DE CAMADAS ====================

    fun selectLayer(layerId: String) {
        if (_editor.value.transformDraft != null) applyTransformDraft()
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
            it.copy(layers = mutable, activeLayerId = newLayer.id, canvasRevision = it.canvasRevision + 1L)
        }
        scheduleAutosave()
    }

    
    fun setLayerBackgroundColor(id: String, color: Int) {
        val layer = _editor.value.layers.firstOrNull { it.id == id } ?: return
        if (layer.isLocked) { showMessage("Camada travada 🔒"); return }
        pushUndoSnapshot()
        val bmp = Bitmap.createBitmap(layer.bitmap.width, layer.bitmap.height, Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(bmp)
        c.drawColor(color)
        c.drawBitmap(layer.bitmap, 0f, 0f, android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG))
        _editor.update { st -> st.copy(layers = st.layers.map { if (it.id == id) it.copy(bitmap = bmp) else it }) }
        scheduleAutosave()
        showMessage("Fundo da camada pintado 💗")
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
            it.copy(layers = mutable, activeLayerId = newLayer.id, canvasRevision = it.canvasRevision + 1L)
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
        val mutable = s.layers.filterNot { it.id == layerId }.toMutableList()
        // Garante que a camada da base nunca fique com clipping ligado
        if (mutable.isNotEmpty() && mutable[0].clipping) {
            mutable[0] = mutable[0].copy(clipping = false)
        }
        val nextActive = if (s.activeLayerId == layerId) mutable.last().id else s.activeLayerId
        _editor.update {
            it.copy(layers = mutable, activeLayerId = nextActive, canvasRevision = it.canvasRevision + 1L)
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
            alphaLock = orig.alphaLock,
            clipping = orig.clipping,
            blendMode = orig.blendMode,
            opacity = orig.opacity
        )
        val mutable = s.layers.toMutableList()
        mutable.add(idx + 1, copy)
        _editor.update {
            it.copy(layers = mutable, activeLayerId = copy.id, canvasRevision = it.canvasRevision + 1L)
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
        if (mutable[0].clipping) mutable[0] = mutable[0].copy(clipping = false)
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
        if (mutable[0].clipping) mutable[0] = mutable[0].copy(clipping = false)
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

    fun toggleLayerAlphaLock(layerId: String) {
        var nowOn = false
        _editor.update { state ->
            state.copy(
                layers = state.layers.map {
                    if (it.id == layerId) {
                        nowOn = !it.alphaLock
                        it.copy(alphaLock = nowOn)
                    } else it
                }
            )
        }
        scheduleAutosave()
        showMessage(if (nowOn) "Bloqueio Alfa ativado: pinta apenas onde já existe cor!" else "Bloqueio Alfa desativado.")
    }

    fun toggleLayerClipping(layerId: String) {
        val s = _editor.value
        val idx = s.layers.indexOfFirst { it.id == layerId }
        if (idx <= 0) {
            showMessage("Recorte (Clipping) precisa de uma camada logo abaixo.")
            return
        }
        var nowOn = false
        _editor.update { state ->
            state.copy(
                layers = state.layers.map {
                    if (it.id == layerId) {
                        nowOn = !it.clipping
                        it.copy(clipping = nowOn)
                    } else it
                },
                canvasRevision = state.canvasRevision + 1L
            )
        }
        scheduleAutosave()
        showMessage(if (nowOn) "Recorte (Clipping) ativado sobre a camada de baixo!" else "Recorte desativado.")
    }

    fun setLayerBlendMode(layerId: String, mode: LayerBlendMode) {
        _editor.update { state ->
            state.copy(
                layers = state.layers.map { if (it.id == layerId) it.copy(blendMode = mode) else it },
                canvasRevision = state.canvasRevision + 1L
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
            state.copy(layers = state.layers.map { if (it.id == layerId) it.copy(name = clean) else it })
        }
        scheduleAutosave()
    }

    fun flipActiveLayer(horizontal: Boolean) {
        val active = getActiveLayer() ?: return
        if (active.locked) {
            showMessage("Camada \"${active.name}\" está travada.")
            return
        }
        pushUndoSnapshot()
        val flipped = DrawingEngine.flipBitmap(active.bitmap, horizontal)
        _editor.update { state ->
            state.copy(
                layers = state.layers.map {
                    if (it.id == active.id) it.copy(bitmap = flipped, revision = it.revision + 1L) else it
                },
                canvasRevision = state.canvasRevision + 1L
            )
        }
        scheduleAutosave()
        showMessage(if (horizontal) "Camada espelhada na horizontal!" else "Camada espelhada na vertical!")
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
        val mergedBmp = DrawingEngine.createEmptyBitmap(s.canvasWidth, s.canvasHeight)
        DrawingEngine.drawLayersWithClipping(
            canvas = Canvas(mergedBmp),
            layers = listOf(bottom.copy(opacity = 1f, visible = true), top),
            width = s.canvasWidth,
            height = s.canvasHeight
        )
        val updatedBottom = bottom.copy(bitmap = mergedBmp, revision = bottom.revision + 1L)
        val mutable = s.layers.toMutableList()
        mutable[idx - 1] = updatedBottom
        mutable.removeAt(idx)
        _editor.update {
            it.copy(layers = mutable, activeLayerId = updatedBottom.id, canvasRevision = it.canvasRevision + 1L)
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
        DrawingEngine.drawLayersWithClipping(Canvas(flatBmp), s.layers, s.canvasWidth, s.canvasHeight)
        val flattened = LayerData(
            id = "layer_${UUID.randomUUID().toString().take(8)}",
            name = "Camada achatada",
            bitmap = flatBmp
        )
        _editor.update {
            it.copy(layers = listOf(flattened), activeLayerId = flattened.id, canvasRevision = it.canvasRevision + 1L)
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
            it.copy(backgroundType = type, backgroundColor = color, canvasRevision = it.canvasRevision + 1L)
        }
        scheduleAutosave()
    }

    // ==================== TELA (REDIMENSIONAR / GIRAR / ESPELHAR TELA INTEIRA) ====================

    fun resizeCanvas(newWidth: Int, newHeight: Int, scaleContent: Boolean) {
        val safeW = newWidth.coerceIn(256, 2560)
        val safeH = newHeight.coerceIn(256, 2560)
        val s = _editor.value
        if (safeW == s.canvasWidth && safeH == s.canvasHeight) return
        viewModelScope.launch {
            _editor.update { it.copy(isBusy = true, busyLabel = "Redimensionando tela...") }
            pushUndoSnapshot()
            clearSelectionInternal()
            val resized = withContext(Dispatchers.Default) {
                s.layers.map { layer ->
                    layer.copy(
                        bitmap = DrawingEngine.resizeCanvasBitmap(layer.bitmap, safeW, safeH, scaleContent),
                        revision = layer.revision + 1L
                    )
                }
            }
            _editor.update {
                it.copy(
                    canvasWidth = safeW,
                    canvasHeight = safeH,
                    layers = resized,
                    hasSelection = false,
                    selectionOverlayBitmap = null,
                    zoomScale = 1f,
                    panOffsetX = 0f,
                    panOffsetY = 0f,
                    canvasRevision = it.canvasRevision + 1L,
                    isBusy = false
                )
            }
            scheduleAutosave()
            showMessage("Tela alterada para ${safeW} × ${safeH}px!")
        }
    }

    fun rotateEntireCanvas(clockwise: Boolean) {
        val s = _editor.value
        viewModelScope.launch {
            _editor.update { it.copy(isBusy = true, busyLabel = "Girando tela...") }
            pushUndoSnapshot()
            clearSelectionInternal()
            val rotated = withContext(Dispatchers.Default) {
                s.layers.map { layer ->
                    layer.copy(
                        bitmap = DrawingEngine.rotateBitmap90(layer.bitmap, clockwise),
                        revision = layer.revision + 1L
                    )
                }
            }
            _editor.update {
                it.copy(
                    canvasWidth = s.canvasHeight,
                    canvasHeight = s.canvasWidth,
                    layers = rotated,
                    hasSelection = false,
                    selectionOverlayBitmap = null,
                    zoomScale = 1f,
                    panOffsetX = 0f,
                    panOffsetY = 0f,
                    canvasRevision = it.canvasRevision + 1L,
                    isBusy = false
                )
            }
            scheduleAutosave()
            showMessage(if (clockwise) "Tela girada 90° para a direita!" else "Tela girada 90° para a esquerda!")
        }
    }

    fun flipEntireCanvas(horizontal: Boolean) {
        val s = _editor.value
        viewModelScope.launch {
            _editor.update { it.copy(isBusy = true, busyLabel = "Espelhando tela...") }
            pushUndoSnapshot()
            val flipped = withContext(Dispatchers.Default) {
                s.layers.map { layer ->
                    layer.copy(
                        bitmap = DrawingEngine.flipBitmap(layer.bitmap, horizontal),
                        revision = layer.revision + 1L
                    )
                }
            }
            _editor.update {
                it.copy(layers = flipped, canvasRevision = it.canvasRevision + 1L, isBusy = false)
            }
            scheduleAutosave()
            showMessage(if (horizontal) "Tela inteira espelhada na horizontal!" else "Tela inteira espelhada na vertical!")
        }
    }

    // ==================== FILTROS DA CAMADA ATIVA ====================

    fun applyHslFilter(brightness: Float, contrast: Float, saturation: Float, hueShift: Float) {
        runLayerFilter("Ajustando cor...") { src ->
            ImageFilters.adjustColorHsl(src, brightness, contrast, saturation, hueShift)
        }
    }

    fun applyBlurFilter(radius: Int) {
        runLayerFilter("Aplicando desfoque...") { src ->
            ImageFilters.applyBoxBlur(src, radius)
        }
    }

    fun applyOutlineFilter(outlineColor: Int, thicknessPx: Int) {
        runLayerFilter("Criando contorno...") { src ->
            ImageFilters.applyOutlineFilter(src, outlineColor, thicknessPx)
        }
    }

    fun applyPixelateFilter(blockSize: Int) {
        runLayerFilter("Pixelizando...") { src ->
            ImageFilters.applyPixelate(src, blockSize)
        }
    }

    fun applyInvertFilter() {
        runLayerFilter("Invertendo cores...") { src ->
            ImageFilters.invertColors(src)
        }
    }

    fun applyRemoveBackground(tolerance: Int, softEdge: Boolean) {
        runLayerFilter("Removendo fundo...") { src ->
            ImageFilters.removeBackgroundFromBorders(src, tolerance, softEdge)
        }
    }

    private fun runLayerFilter(label: String, processor: (Bitmap) -> Bitmap) {
        val active = getActiveLayer() ?: return
        if (active.locked) {
            showMessage("Destrave a camada \"${active.name}\" antes de aplicar filtros.")
            return
        }
        viewModelScope.launch {
            _editor.update { it.copy(isBusy = true, busyLabel = label) }
            pushUndoSnapshot()
            val updatedBmp = withContext(Dispatchers.Default) { processor(active.bitmap) }
            _editor.update { state ->
                state.copy(
                    layers = state.layers.map {
                        if (it.id == active.id) it.copy(bitmap = updatedBmp, revision = it.revision + 1L) else it
                    },
                    canvasRevision = state.canvasRevision + 1L,
                    isBusy = false
                )
            }
            scheduleAutosave()
            showMessage("Filtro aplicado em \"${active.name}\"!")
        }
    }

    // ==================== SALVAR COMO / EXPORTAR / COMPARTILHAR ====================

    fun saveProjectAs(newName: String) {
        val s = _editor.value
        if (s.layers.isEmpty()) return
        val clean = newName.trim().ifEmpty { "Sem título" }.take(100)
        val isDifferentName = !clean.equals(s.projectName, ignoreCase = true)
        val targetId = if (isDifferentName) "nyart_${UUID.randomUUID().toString().take(10)}" else s.projectId
        val targetCreated = if (isDifferentName) System.currentTimeMillis() else s.createdAtMillis
        _editor.update {
            it.copy(projectId = targetId, projectName = clean, createdAtMillis = targetCreated)
        }
        saveCurrentProject(syncIfSignedIn = true, silent = false)
    }

    fun exportImageToUri(uri: Uri, asJpg: Boolean) {
        val s = _editor.value
        if (s.layers.isEmpty()) return
        viewModelScope.launch {
            _editor.update { it.copy(isBusy = true, busyLabel = "Salvando imagem...") }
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
                        !asJpg && s.backgroundType == BackgroundType.TRANSPARENT -> " (transparência preservada!)"
                        else -> ""
                    }
                    showMessage("Imagem salva em $ext$extra!")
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
            _editor.update { it.copy(isBusy = true, busyLabel = "Guardando na Galeria...") }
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
                        asJpg && s.backgroundType == BackgroundType.TRANSPARENT -> " (fundo achatado em branco)"
                        !asJpg && s.backgroundType == BackgroundType.TRANSPARENT -> " (transparência preservada)"
                        else -> ""
                    }
                    showMessage("Imagem guardada em $ext na Galeria/Nyart ($name)$extra!")
                },
                onFailure = { err ->
                    showMessage("Falha ao guardar imagem: ${err.localizedMessage ?: "erro desconhecido"}")
                }
            )
        }
    }

    fun prepareShareIntent(onIntentReady: (Intent) -> Unit) {
        val s = _editor.value
        if (s.layers.isEmpty()) return
        viewModelScope.launch {
            _editor.update { it.copy(isBusy = true, busyLabel = "Preparando compartilhamento...") }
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
            } else null
            return NyartViewModel(appContext, storage, repo)
        }
    }
}
