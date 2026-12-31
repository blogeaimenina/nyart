package com.example

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.GoogleAuthHelper
import com.example.model.ThemeMode
import com.example.ui.EditorScreen
import com.example.ui.HomeScreen
import com.example.ui.SettingsScreen
import com.example.ui.theme.NyartTheme
import com.example.viewmodel.AppScreen
import com.example.viewmodel.NyartViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NyartRootApp()
        }
    }
}

@Composable
fun NyartRootApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: NyartViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                NyartViewModel.create(app.applicationContext)
            }
        }
    )

    val screen by viewModel.screen.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val editorState by viewModel.editor.collectAsStateWithLifecycle()
    val cloudState by viewModel.cloud.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()

    val currentUser by remember(context) {
        GoogleAuthHelper.authStateFlow(context)
    }.collectAsStateWithLifecycle(initialValue = GoogleAuthHelper.currentUserOrNull(context))

    var isSigningIn by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        GoogleAuthHelper.attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = {},
            onUnauthenticated = {}
        )
    }

    LaunchedEffect(currentUser?.uid) {
        viewModel.onAuthUserChanged(
            uid = currentUser?.uid,
            displayName = currentUser?.displayName,
            email = currentUser?.email
        )
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(message) {
        val m = message
        if (!m.isNullOrBlank()) {
            snackbarHostState.showSnackbar(m)
            viewModel.clearMessage()
        }
    }

    // Launchers de Photo Picker (zero permissão) e Câmera -> entram no fluxo "Extrair desenho de linha?"
    var importTargetIsHome by remember { mutableStateOf(true) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.preparePhotoImport(
                uri = uri,
                createNewProject = importTargetIsHome,
                sourceLabel = "Foto"
            )
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            viewModel.preparePhotoImport(
                uri = uri,
                createNewProject = importTargetIsHome,
                sourceLabel = "Câmera"
            )
        }
    }

    // Photo Picker dedicado para a Janela de Referência Flutuante (não entra na arte!)
    val referenceImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.loadReferenceImage(uri)
        }
    }

    fun launchGallery(fromHome: Boolean) {
        importTargetIsHome = fromHome
        galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    fun launchCamera(fromHome: Boolean) {
        importTargetIsHome = fromHome
        try {
            val uri = viewModel.createCameraUri()
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        } catch (_: Exception) {
            viewModel.showMessage("Não foi possível abrir a câmera neste aparelho.")
        }
    }

    fun launchReferencePicker() {
        referenceImageLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    val createPngLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        if (uri != null) viewModel.exportImageToUri(uri, asJpg = false)
    }

    val createJpgLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/jpeg")
    ) { uri ->
        if (uri != null) viewModel.exportImageToUri(uri, asJpg = true)
    }

    fun launchSaveAsDocument(fileName: String, asJpg: Boolean) {
        val safeBase = fileName.trim().ifEmpty { "Nyart" }
            .replace(Regex("[^a-zA-Z0-9À-ÿ _-]"), "_")
            .take(80)
        if (asJpg) {
            val full = if (safeBase.endsWith(".jpg", ignoreCase = true) || safeBase.endsWith(".jpeg", ignoreCase = true)) {
                safeBase
            } else "$safeBase.jpg"
            createJpgLauncher.launch(full)
        } else {
            val full = if (safeBase.endsWith(".png", ignoreCase = true)) safeBase else "$safeBase.png"
            createPngLauncher.launch(full)
        }
    }

    fun triggerGoogleSignIn() {
        isSigningIn = true
        GoogleAuthHelper.signInWithGoogle(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = {
                isSigningIn = false
                viewModel.showMessage("Conectado com Google! Sincronizando projetos...")
            },
            onAuthError = { err ->
                isSigningIn = false
                viewModel.showMessage(err)
            },
            onAuthCancelled = { isSigningIn = false }
        )
    }

    fun triggerGoogleSignOut() {
        GoogleAuthHelper.signOut(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onBeforeSignOut = { viewModel.stopCloudListenerBeforeSignOut() },
            onSignOutComplete = { viewModel.showMessage("Desconectado. Seus projetos locais continuam salvos!") }
        )
    }

    val isDarkTheme = when (settings.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.AUTO -> isSystemInDarkTheme()
    }

    NyartTheme(darkTheme = isDarkTheme) {
        Box(modifier = Modifier.fillMaxSize()) {
            when (screen) {
                AppScreen.HOME -> HomeScreen(
                    projects = projects,
                    hasContinuable = viewModel.hasContinuableProject(),
                    cloudState = cloudState,
                    themeMode = settings.themeMode,
                    isDarkTheme = isDarkTheme,
                    isSigningIn = isSigningIn,
                    onCreateProject = { name, w, h, bgType, bgColor ->
                        viewModel.createNewProject(name, w, h, bgType, bgColor)
                    },
                    onContinueLast = { viewModel.continueLastProject() },
                    onOpenProject = { id -> viewModel.openProject(id) },
                    onRenameProject = { id, name -> viewModel.renameProject(id, name) },
                    onDuplicateProject = { id -> viewModel.duplicateProject(id, openCopy = false) },
                    onDeleteProject = { id -> viewModel.deleteProject(id) },
                    onImportFromGallery = { launchGallery(fromHome = true) },
                    onImportFromCamera = { launchCamera(fromHome = true) },
                    onOpenSettings = { viewModel.navigateTo(AppScreen.SETTINGS) },
                    onToggleTheme = {
                        viewModel.updateSettings {
                            it.copy(themeMode = if (isDarkTheme) ThemeMode.LIGHT else ThemeMode.DARK)
                        }
                    },
                    onGoogleSignIn = { triggerGoogleSignIn() },
                    onGoogleSignOut = { triggerGoogleSignOut() },
                    onSyncNow = { viewModel.syncPendingQueue() }
                )

                AppScreen.EDITOR -> EditorScreen(
                    editorState = editorState,
                    settings = settings,
                    isDarkTheme = isDarkTheme,
                    viewModel = viewModel,
                    onBackHome = { viewModel.navigateTo(AppScreen.HOME) },
                    onOpenSettings = { viewModel.navigateTo(AppScreen.SETTINGS) },
                    onPickGalleryImage = { launchGallery(fromHome = false) },
                    onCaptureCameraImage = { launchCamera(fromHome = false) },
                    onPickReferenceImage = { launchReferencePicker() },
                    onSaveAsDocument = { fileName, asJpg -> launchSaveAsDocument(fileName, asJpg) },
                    onShareImage = {
                        viewModel.prepareShareIntent { shareIntent ->
                            context.startActivity(shareIntent)
                        }
                    }
                )

                AppScreen.SETTINGS -> SettingsScreen(
                    settings = settings,
                    cloudState = cloudState,
                    isSigningIn = isSigningIn,
                    onUpdateSettings = { viewModel.updateSettings(it) },
                    onGoogleSignIn = { triggerGoogleSignIn() },
                    onGoogleSignOut = { triggerGoogleSignOut() },
                    onSyncNow = { viewModel.syncPendingQueue() },
                    onBack = {
                        val dest = if (editorState.projectId.isNotBlank()) AppScreen.EDITOR else AppScreen.HOME
                        viewModel.navigateTo(dest)
                    }
                )
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(12.dp)
            )
        }
    }
}
