package com.example.ui

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.BackgroundType
import com.example.model.CanvasPreset
import com.example.model.LocalProjectMeta
import com.example.model.SyncStatus
import com.example.model.ThemeMode
import com.example.viewmodel.CloudUiState
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    projects: List<LocalProjectMeta>,
    hasContinuable: Boolean,
    cloudState: CloudUiState,
    themeMode: ThemeMode,
    isDarkTheme: Boolean,
    isSigningIn: Boolean,
    onCreateProject: (String, CanvasPreset, BackgroundType, Int) -> Unit,
    onContinueLast: () -> Unit,
    onOpenProject: (String) -> Unit,
    onRenameProject: (String, String) -> Unit,
    onDeleteProject: (String) -> Unit,
    onImportFromGallery: () -> Unit,
    onImportFromCamera: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleTheme: () -> Unit,
    onGoogleSignIn: () -> Unit,
    onGoogleSignOut: () -> Unit,
    onSyncNow: () -> Unit
) {
    var showNewDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var renamingProject by remember { mutableStateOf<LocalProjectMeta?>(null) }
    var renameInput by remember { mutableStateOf("") }
    var deletingProject by remember { mutableStateOf<LocalProjectMeta?>(null) }

    val dateFormatter = remember { SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 190.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Cabeçalho Hero fofo em gradiente Rosa / Lilás / Menta
            item(span = { GridItemSpan(maxLineSpan) }) {
                val heroGradient = if (isDarkTheme) {
                    Brush.linearGradient(
                        listOf(
                            Color(0xFF431F3D),
                            Color(0xFF332357),
                            Color(0xFF17443D)
                        )
                    )
                } else {
                    Brush.linearGradient(
                        listOf(
                            Color(0xFFFFD6E8),
                            Color(0xFFEBDFFF),
                            Color(0xFFCEF8EC)
                        )
                    )
                }
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier.fillMaxWidth(),
                    shadowElevation = 2.dp
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(heroGradient)
                            .padding(20.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                                        shadowElevation = 3.dp
                                    ) {
                                        Box(
                                            modifier = Modifier.size(52.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Palette,
                                                contentDescription = "Logo Nyart",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(30.dp)
                                            )
                                        }
                                    }
                                    Column {
                                        Text(
                                            text = "Nyart",
                                            style = MaterialTheme.typography.displaySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Seu ateliê fofo de pintura com camadas",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    IconButton(
                                        onClick = onToggleTheme,
                                        modifier = Modifier.testTag("home_theme_toggle_btn")
                                    ) {
                                        Icon(
                                            imageVector = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                                            contentDescription = "Alternar tema claro/escuro"
                                        )
                                    }
                                    IconButton(
                                        onClick = onOpenSettings,
                                        modifier = Modifier.testTag("home_settings_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Settings,
                                            contentDescription = "Configurações"
                                        )
                                    }
                                }
                            }

                            // 4 ações principais (Novo projeto, Continuar, Abrir salvo, Importar imagem)
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                QuickActionPill(
                                    label = "Novo projeto",
                                    icon = Icons.Default.Add,
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                    testTag = "home_new_project_btn",
                                    onClick = { showNewDialog = true }
                                )
                                QuickActionPill(
                                    label = "Continuar",
                                    icon = Icons.Default.PlayArrow,
                                    containerColor = MaterialTheme.colorScheme.secondary,
                                    contentColor = MaterialTheme.colorScheme.onSecondary,
                                    enabled = hasContinuable,
                                    testTag = "home_continue_btn",
                                    onClick = onContinueLast
                                )
                                QuickActionPill(
                                    label = "Importar imagem",
                                    icon = Icons.Default.Image,
                                    containerColor = MaterialTheme.colorScheme.tertiary,
                                    contentColor = MaterialTheme.colorScheme.onTertiary,
                                    testTag = "home_import_image_btn",
                                    onClick = { showImportDialog = true }
                                )
                            }
                        }
                    }
                }
            }

            // 2. Cartão de Nuvem Gratuita (Login Google Opcional + Fila Offline)
            item(span = { GridItemSpan(maxLineSpan) }) {
                CloudSyncBanner(
                    cloudState = cloudState,
                    isSigningIn = isSigningIn,
                    onSignIn = onGoogleSignIn,
                    onSignOut = onGoogleSignOut,
                    onSyncNow = onSyncNow
                )
            }

            // 3. Título da seção Meus Projetos
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.FolderOpen,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = "Projetos salvos (${projects.size})",
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                    Text(
                        text = if (themeMode == ThemeMode.AUTO) "Tema: Auto" else "Tema: ${themeMode.label}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 4. Estado vazio fofo OU grade de projetos salvos (locais + nuvem)
            if (projects.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Default.Brush,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(44.dp)
                            )
                            Text("Sua galeria ainda está vazia", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Toque em \"Novo projeto\" ou importe uma foto para começar a pintar com camadas!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(4.dp))
                            Button(onClick = { showNewDialog = true }) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Criar primeiro desenho")
                            }
                        }
                    }
                }
            } else {
                items(projects, key = { it.id }) { proj ->
                    ProjectCard(
                        project = proj,
                        formattedDate = dateFormatter.format(Date(proj.updatedAtMillis)),
                        onOpen = { onOpenProject(proj.id) },
                        onRename = {
                            renamingProject = proj
                            renameInput = proj.name
                        },
                        onDelete = { deletingProject = proj }
                    )
                }
            }
        }
    }

    if (showNewDialog) {
        NewProjectDialog(
            onDismiss = { showNewDialog = false },
            onCreate = { name, preset, bgType, bgColor ->
                showNewDialog = false
                onCreateProject(name, preset, bgType, bgColor)
            }
        )
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("Importar imagem") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Escolha de onde deseja trazer a foto para criar uma camada:")
                    Button(
                        onClick = {
                            showImportDialog = false
                            onImportFromGallery()
                        },
                        modifier = Modifier.fillMaxWidth().testTag("import_gallery_btn")
                    ) {
                        Icon(Icons.Default.Image, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Escolher da Galeria (Photo Picker)")
                    }
                    FilledTonalButton(
                        onClick = {
                            showImportDialog = false
                            onImportFromCamera()
                        },
                        modifier = Modifier.fillMaxWidth().testTag("import_camera_btn")
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Tirar foto com a Câmera")
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) { Text("Cancelar") }
            }
        )
    }

    val targetRename = renamingProject
    if (targetRename != null) {
        AlertDialog(
            onDismissRequest = { renamingProject = null },
            title = { Text("Renomear projeto") },
            text = {
                OutlinedTextField(
                    value = renameInput,
                    onValueChange = { renameInput = it.take(100) },
                    label = { Text("Nome do projeto") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    onRenameProject(targetRename.id, renameInput)
                    renamingProject = null
                }) { Text("Salvar") }
            },
            dismissButton = {
                TextButton(onClick = { renamingProject = null }) { Text("Cancelar") }
            }
        )
    }

    val targetDelete = deletingProject
    if (targetDelete != null) {
        AlertDialog(
            onDismissRequest = { deletingProject = null },
            title = { Text("Excluir \"${targetDelete.name}\"?") },
            text = { Text("O projeto será removido do aparelho${if (cloudState.userId != null) " e da sua nuvem" else ""}.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteProject(targetDelete.id)
                        deletingProject = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Excluir") }
            },
            dismissButton = {
                TextButton(onClick = { deletingProject = null }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun QuickActionPill(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    testTag: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        modifier = Modifier.testTag(testTag)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun CloudSyncBanner(
    cloudState: CloudUiState,
    isSigningIn: Boolean,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onSyncNow: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val statusIcon = when {
                cloudState.userId == null -> Icons.Default.CloudOff
                cloudState.syncStatus == SyncStatus.SYNCING -> Icons.Default.CloudSync
                cloudState.syncStatus == SyncStatus.SYNCED -> Icons.Default.CloudDone
                else -> Icons.Default.CloudOff
            }
            val iconTint = when {
                cloudState.userId == null -> MaterialTheme.colorScheme.secondary
                cloudState.syncStatus == SyncStatus.SYNCED -> MaterialTheme.colorScheme.tertiary
                cloudState.syncStatus == SyncStatus.ERROR -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.primary
            }

            Surface(
                shape = CircleShape,
                color = iconTint.copy(alpha = 0.14f)
            ) {
                Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                    if (cloudState.syncStatus == SyncStatus.SYNCING || isSigningIn) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                    } else {
                        Icon(statusIcon, contentDescription = null, tint = iconTint)
                    }
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                if (cloudState.userId == null) {
                    Text("Nuvem gratuita (Opcional)", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = if (cloudState.isFirebaseAvailable) {
                            "Funciona 100% offline. Entre com Google para sincronizar entre tablet e PC."
                        } else {
                            "Modo 100% offline ativo. Adicione google-services.json para ativar a nuvem."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = cloudState.userName ?: cloudState.userEmail ?: "Conectado",
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitle = when (cloudState.syncStatus) {
                        SyncStatus.SYNCING -> "Sincronizando projetos na nuvem..."
                        SyncStatus.SYNCED -> "Sincronizado na nuvem • pronto no tablet e PC"
                        SyncStatus.PENDING_OFFLINE -> "Offline • ${cloudState.pendingCount} item(ns) na fila"
                        SyncStatus.ERROR -> cloudState.cloudError ?: "Erro ao sincronizar"
                        SyncStatus.LOCAL_ONLY -> "Conectado"
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (cloudState.userId == null) {
                Button(
                    onClick = onSignIn,
                    enabled = !isSigningIn,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("google_sign_in_button")
                ) {
                    Text("Entrar com Google")
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = onSyncNow,
                        modifier = Modifier.testTag("cloud_sync_now_btn")
                    ) {
                        Icon(Icons.Default.Sync, contentDescription = "Sincronizar agora")
                    }
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("cloud_sign_out_btn")
                    ) {
                        Icon(Icons.Default.Logout, contentDescription = "Sair da conta Google")
                    }
                }
            }
        }
    }
}

@Composable
private fun ProjectCard(
    project: LocalProjectMeta,
    formattedDate: String,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    val thumbBitmap = remember(project.id, project.updatedAtMillis, project.thumbnailPath, project.cloudThumbnailBase64) {
        when {
            !project.thumbnailPath.isNullOrBlank() && File(project.thumbnailPath).exists() -> {
                BitmapFactory.decodeFile(project.thumbnailPath)
            }
            !project.cloudThumbnailBase64.isNullOrBlank() -> {
                try {
                    val bytes = Base64.decode(project.cloudThumbnailBase64, Base64.DEFAULT)
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                } catch (_: Exception) {
                    null
                }
            }
            else -> null
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .testTag("project_card_${project.id}"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(145.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                if (thumbBitmap != null) {
                    Image(
                        bitmap = thumbBitmap.asImageBitmap(),
                        contentDescription = "Miniatura de ${project.name}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        Icons.Default.Palette,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                        modifier = Modifier.size(44.dp)
                    )
                }

                // Badge de status na nuvem
                val (badgeLabel, badgeIcon) = when {
                    project.cloudOnly -> "Baixar da nuvem" to Icons.Default.CloudDownload
                    project.pendingSync -> "Na fila" to Icons.Default.CloudSync
                    project.syncedToCloud -> "Nuvem" to Icons.Default.CloudDone
                    else -> "Local" to Icons.Default.FolderOpen
                }
                AssistChip(
                    onClick = onOpen,
                    label = { Text(badgeLabel, style = MaterialTheme.typography.labelSmall) },
                    leadingIcon = {
                        Icon(badgeIcon, contentDescription = null, modifier = Modifier.size(14.dp))
                    },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                )
            }

            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = project.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${project.width}×${project.height} • ${project.layerCount} cam. • $formattedDate",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    if (!project.cloudOnly) {
                        IconButton(onClick = onRename) {
                            Icon(Icons.Default.Edit, contentDescription = "Renomear projeto", modifier = Modifier.size(18.dp))
                        }
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Excluir projeto",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
