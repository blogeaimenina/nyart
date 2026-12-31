package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BorderColor
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.FormatColorFill
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AppSettings
import com.example.model.ToolType
import com.example.viewmodel.EditorUiState
import com.example.viewmodel.NyartViewModel
import kotlin.math.roundToInt

private enum class ActiveSidePanel {
    NONE,
    COLOR,
    LAYERS,
    TOOL_OPTIONS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    editorState: EditorUiState,
    settings: AppSettings,
    isDarkTheme: Boolean,
    viewModel: NyartViewModel,
    onBackHome: () -> Unit,
    onOpenSettings: () -> Unit,
    onPickGalleryImage: () -> Unit,
    onCaptureCameraImage: () -> Unit,
    onShareImage: () -> Unit
) {
    BackHandler(onBack = onBackHome)

    var activePanel by remember { mutableStateOf(ActiveSidePanel.NONE) }
    var showImageMenu by remember { mutableStateOf(false) }
    var showExportMenu by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var showRemoveBgDialog by remember { mutableStateOf(false) }
    var showExtractLineartDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameText by remember(editorState.projectName) { mutableStateOf(editorState.projectName) }

    val activeLayer = editorState.layers.firstOrNull { it.id == editorState.activeLayerId }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                tonalElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = onBackHome,
                        modifier = Modifier.testTag("editor_back_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar para início")
                    }

                    // Nome do projeto (tocável para renomear)
                    Surface(
                        onClick = {
                            renameText = editorState.projectName
                            showRenameDialog = true
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = editorState.projectName,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(Icons.Default.Edit, contentDescription = "Renomear", modifier = Modifier.size(14.dp))
                        }
                    }

                    Spacer(Modifier.width(4.dp))

                    // Undo / Redo
                    IconButton(
                        onClick = { viewModel.undo() },
                        enabled = editorState.canUndo,
                        modifier = Modifier.testTag("editor_undo_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Desfazer")
                    }
                    IconButton(
                        onClick = { viewModel.redo() },
                        enabled = editorState.canRedo,
                        modifier = Modifier.testTag("editor_redo_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Refazer")
                    }

                    // Controles de Zoom (-, %, +, Ajustar, Travar zoom)
                    IconButton(
                        onClick = { viewModel.zoomOut() },
                        modifier = Modifier.testTag("editor_zoom_out_btn")
                    ) {
                        Icon(Icons.Default.ZoomOut, contentDescription = "Diminuir zoom")
                    }
                    TextButton(
                        onClick = { viewModel.resetZoomFit() },
                        modifier = Modifier.testTag("editor_zoom_fit_btn")
                    ) {
                        Text("${(editorState.zoomScale * 100).roundToInt()}%")
                    }
                    IconButton(
                        onClick = { viewModel.zoomIn() },
                        modifier = Modifier.testTag("editor_zoom_in_btn")
                    ) {
                        Icon(Icons.Default.ZoomIn, contentDescription = "Aumentar zoom")
                    }
                    IconButton(
                        onClick = { viewModel.resetZoomFit() },
                        modifier = Modifier.testTag("editor_fit_btn")
                    ) {
                        Icon(Icons.Default.FitScreen, contentDescription = "Ajustar à tela")
                    }

                    // Botão Travar Zoom destacado
                    Surface(
                        onClick = { viewModel.toggleZoomLock() },
                        shape = RoundedCornerShape(14.dp),
                        color = if (editorState.isZoomLocked) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            Color.Transparent
                        },
                        border = if (editorState.isZoomLocked) {
                            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                        } else null,
                        modifier = Modifier.testTag("editor_lock_zoom_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (editorState.isZoomLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                                contentDescription = if (editorState.isZoomLocked) "Zoom travado" else "Travar zoom",
                                tint = if (editorState.isZoomLocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (editorState.isZoomLocked) "Travado" else "Travar",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (editorState.isZoomLocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    // Menu de Imagem / Mágica (Importar, Câmera, Tirar fundo, Extrair linha, Limpar camada)
                    Box {
                        IconButton(
                            onClick = { showImageMenu = true },
                            modifier = Modifier.testTag("editor_image_tools_btn")
                        ) {
                            Icon(Icons.Default.AutoFixHigh, contentDescription = "Ferramentas de imagem e recorte")
                        }
                        DropdownMenu(expanded = showImageMenu, onDismissRequest = { showImageMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("Importar foto da galeria") },
                                leadingIcon = { Icon(Icons.Default.AddPhotoAlternate, contentDescription = null) },
                                onClick = {
                                    showImageMenu = false
                                    onPickGalleryImage()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Importar foto da câmera") },
                                leadingIcon = { Icon(Icons.Default.CameraAlt, contentDescription = null) },
                                onClick = {
                                    showImageMenu = false
                                    onCaptureCameraImage()
                                }
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Tirar fundo (transparência)") },
                                leadingIcon = { Icon(Icons.Default.ContentCut, contentDescription = null) },
                                onClick = {
                                    showImageMenu = false
                                    showRemoveBgDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Extrair linha (Lineart)") },
                                leadingIcon = { Icon(Icons.Default.AutoFixHigh, contentDescription = null) },
                                onClick = {
                                    showImageMenu = false
                                    showExtractLineartDialog = true
                                }
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Limpar camada atual") },
                                leadingIcon = { Icon(Icons.Default.DeleteSweep, contentDescription = null) },
                                onClick = {
                                    showImageMenu = false
                                    showClearConfirm = true
                                }
                            )
                        }
                    }

                    // Botão Camadas com contador
                    IconButton(
                        onClick = {
                            activePanel = if (activePanel == ActiveSidePanel.LAYERS) ActiveSidePanel.NONE else ActiveSidePanel.LAYERS
                        },
                        modifier = Modifier.testTag("editor_layers_btn")
                    ) {
                        BadgedBox(
                            badge = { Badge { Text("${editorState.layers.size}") } }
                        ) {
                            Icon(
                                Icons.Default.Layers,
                                contentDescription = "Painel de camadas",
                                tint = if (activePanel == ActiveSidePanel.LAYERS) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    // Menu Salvar / Exportar / Compartilhar
                    Box {
                        IconButton(
                            onClick = { showExportMenu = true },
                            modifier = Modifier.testTag("editor_save_export_btn")
                        ) {
                            Icon(Icons.Default.Save, contentDescription = "Salvar e exportar")
                        }
                        DropdownMenu(expanded = showExportMenu, onDismissRequest = { showExportMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("Salvar projeto agora") },
                                leadingIcon = { Icon(Icons.Default.Save, contentDescription = null) },
                                onClick = {
                                    showExportMenu = false
                                    viewModel.saveCurrentProject(syncIfSignedIn = true, silent = false)
                                }
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Exportar PNG (Galeria)") },
                                leadingIcon = { Icon(Icons.Default.Download, contentDescription = null) },
                                onClick = {
                                    showExportMenu = false
                                    viewModel.exportImage(asJpg = false)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Exportar JPG (Galeria)") },
                                leadingIcon = { Icon(Icons.Default.Download, contentDescription = null) },
                                onClick = {
                                    showExportMenu = false
                                    viewModel.exportImage(asJpg = true)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Compartilhar imagem") },
                                leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                                onClick = {
                                    showExportMenu = false
                                    onShareImage()
                                }
                            )
                        }
                    }

                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("editor_settings_btn")
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = "Configurações")
                    }
                }
            }
        }
    ) { padding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            val isWideTablet = maxWidth >= 720.dp

            if (isWideTablet) {
                // ===== LAYOUT PAISAGEM / TABLET (Redmi Pad 2 Landscape) =====
                Row(modifier = Modifier.fillMaxSize()) {
                    // Barra lateral esquerda rolável com todas as ferramentas
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        tonalElevation = 1.dp,
                        modifier = Modifier
                            .width(84.dp)
                            .fillMaxHeight()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                                .padding(vertical = 8.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // Botão de Cor ativa
                            ColorSwatchToolButton(
                                color = editorState.selectedColor,
                                selected = activePanel == ActiveSidePanel.COLOR,
                                onClick = {
                                    activePanel = if (activePanel == ActiveSidePanel.COLOR) ActiveSidePanel.NONE else ActiveSidePanel.COLOR
                                }
                            )

                            HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))

                            ToolType.entries.forEach { tool ->
                                ToolRailItem(
                                    tool = tool,
                                    selected = editorState.selectedTool == tool,
                                    onClick = {
                                        viewModel.selectTool(tool)
                                        if (tool == ToolType.SHAPE || tool == ToolType.TEXT || tool == ToolType.STICKER) {
                                            activePanel = ActiveSidePanel.TOOL_OPTIONS
                                        }
                                    }
                                )
                            }
                        }
                    }

                    VerticalDivider()

                    // Área central do Canvas
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        NyartDrawingSurface(
                            editorState = editorState,
                            settings = settings,
                            isDarkTheme = isDarkTheme,
                            onPushUndo = { viewModel.pushUndoSnapshot() },
                            onStrokeCommitted = { viewModel.notifyCanvasMutated() },
                            onZoomPanChanged = { s, px, py -> viewModel.setZoomAndPan(s, px, py) },
                            onBucketTap = { x, y -> viewModel.applyBucketFill(x, y) },
                            onEyedropperTap = { x, y -> viewModel.applyEyedropper(x, y) },
                            onShapeCommitted = { a, b -> viewModel.applyShape(a, b) },
                            onTextTap = { x, y -> viewModel.applyTextAt(x, y) },
                            onStickerTap = { x, y -> viewModel.applyStickerAt(x, y) },
                            onLayerBlocked = { msg -> viewModel.showMessage(msg) }
                        )

                        EditorStatusChip(
                            editorState = editorState,
                            activeLayerName = activeLayer?.name ?: "Camada",
                            settings = settings,
                            onOpenToolOptions = {
                                activePanel = if (
                                    editorState.selectedTool == ToolType.SHAPE ||
                                    editorState.selectedTool == ToolType.TEXT ||
                                    editorState.selectedTool == ToolType.STICKER
                                ) ActiveSidePanel.TOOL_OPTIONS else ActiveSidePanel.COLOR
                            },
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(12.dp)
                        )

                        if (editorState.isBusy) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.25f)),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    }

                    // Painel lateral direito recolhível (Cores / Camadas / Opções de Forma-Texto-Adesivo)
                    if (activePanel != ActiveSidePanel.NONE) {
                        VerticalDivider()
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp,
                            modifier = Modifier
                                .width(320.dp)
                                .fillMaxHeight()
                        ) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = when (activePanel) {
                                            ActiveSidePanel.COLOR -> "Cores & Pincel"
                                            ActiveSidePanel.LAYERS -> "Camadas"
                                            ActiveSidePanel.TOOL_OPTIONS -> editorState.selectedTool.label
                                            ActiveSidePanel.NONE -> ""
                                        },
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    IconButton(onClick = { activePanel = ActiveSidePanel.NONE }) {
                                        Icon(Icons.Default.Close, contentDescription = "Fechar painel")
                                    }
                                }
                                HorizontalDivider()
                                PanelContent(
                                    activePanel = activePanel,
                                    editorState = editorState,
                                    viewModel = viewModel
                                )
                            }
                        }
                    }
                }
            } else {
                // ===== LAYOUT RETRATO (Celular / Tablet Retrato) =====
                Column(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        NyartDrawingSurface(
                            editorState = editorState,
                            settings = settings,
                            isDarkTheme = isDarkTheme,
                            onPushUndo = { viewModel.pushUndoSnapshot() },
                            onStrokeCommitted = { viewModel.notifyCanvasMutated() },
                            onZoomPanChanged = { s, px, py -> viewModel.setZoomAndPan(s, px, py) },
                            onBucketTap = { x, y -> viewModel.applyBucketFill(x, y) },
                            onEyedropperTap = { x, y -> viewModel.applyEyedropper(x, y) },
                            onShapeCommitted = { a, b -> viewModel.applyShape(a, b) },
                            onTextTap = { x, y -> viewModel.applyTextAt(x, y) },
                            onStickerTap = { x, y -> viewModel.applyStickerAt(x, y) },
                            onLayerBlocked = { msg -> viewModel.showMessage(msg) }
                        )

                        EditorStatusChip(
                            editorState = editorState,
                            activeLayerName = activeLayer?.name ?: "Camada",
                            settings = settings,
                            onOpenToolOptions = {
                                activePanel = if (
                                    editorState.selectedTool == ToolType.SHAPE ||
                                    editorState.selectedTool == ToolType.TEXT ||
                                    editorState.selectedTool == ToolType.STICKER
                                ) ActiveSidePanel.TOOL_OPTIONS else ActiveSidePanel.COLOR
                            },
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(10.dp)
                        )

                        if (editorState.isBusy) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.25f)),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    }

                    // Barra inferior rolável de ferramentas (respeitando navigationBarsPadding)
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        tonalElevation = 3.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ColorSwatchToolButton(
                                color = editorState.selectedColor,
                                selected = activePanel == ActiveSidePanel.COLOR,
                                onClick = { activePanel = ActiveSidePanel.COLOR }
                            )

                            ToolType.entries.forEach { tool ->
                                ToolRailItem(
                                    tool = tool,
                                    selected = editorState.selectedTool == tool,
                                    onClick = {
                                        viewModel.selectTool(tool)
                                        if (tool == ToolType.SHAPE || tool == ToolType.TEXT || tool == ToolType.STICKER) {
                                            activePanel = ActiveSidePanel.TOOL_OPTIONS
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                // Bottom Sheet em retrato para Cores, Camadas e Opções da ferramenta
                if (activePanel != ActiveSidePanel.NONE) {
                    ModalBottomSheet(
                        onDismissRequest = { activePanel = ActiveSidePanel.NONE },
                        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                    ) {
                        PanelContent(
                            activePanel = activePanel,
                            editorState = editorState,
                            viewModel = viewModel
                        )
                        Spacer(Modifier.height(16.dp))
                    }
                }
            }
        }
    }

    // Diálogos auxiliares do editor
    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Limpar camada atual?") },
            text = { Text("Todo o conteúdo da camada \"${activeLayer?.name ?: "atual"}\" será apagado (você pode desfazer).") },
            confirmButton = {
                Button(onClick = {
                    viewModel.clearActiveLayer()
                    showClearConfirm = false
                }) { Text("Limpar") }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("Cancelar") }
            }
        )
    }

    if (showRemoveBgDialog) {
        RemoveBackgroundDialog(
            sourceBitmap = activeLayer?.bitmap,
            onDismiss = { showRemoveBgDialog = false },
            onApply = { tolerance, softEdge ->
                showRemoveBgDialog = false
                viewModel.applyRemoveBackground(tolerance, softEdge)
            }
        )
    }

    if (showExtractLineartDialog) {
        ExtractLineartDialog(
            sourceBitmap = activeLayer?.bitmap,
            onDismiss = { showExtractLineartDialog = false },
            onApply = { threshold, smooth, createPaintBelow ->
                showExtractLineartDialog = false
                viewModel.applyExtractLineart(threshold, smooth, createPaintBelow)
            }
        )
    }

    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("Renomear projeto") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it.take(100) },
                    label = { Text("Nome") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.renameProject(editorState.projectId, renameText)
                    showRenameDialog = false
                }) { Text("Salvar") }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun PanelContent(
    activePanel: ActiveSidePanel,
    editorState: EditorUiState,
    viewModel: NyartViewModel
) {
    when (activePanel) {
        ActiveSidePanel.COLOR -> ColorAndBrushPanel(
            selectedColor = editorState.selectedColor,
            brushSize = editorState.brushSize,
            brushOpacity = editorState.brushOpacity,
            onColorChanged = { viewModel.selectColor(it) },
            onBrushSizeChanged = { viewModel.setBrushSize(it) },
            onBrushOpacityChanged = { viewModel.setBrushOpacity(it) }
        )

        ActiveSidePanel.LAYERS -> LayersPanel(
            layers = editorState.layers,
            activeLayerId = editorState.activeLayerId,
            backgroundType = editorState.backgroundType,
            backgroundColor = editorState.backgroundColor,
            selectedBrushColor = editorState.selectedColor,
            onSelectLayer = { viewModel.selectLayer(it) },
            onAddTransparent = { viewModel.addTransparentLayer() },
            onAddColored = { viewModel.addColoredLayer(it) },
            onDeleteLayer = { viewModel.deleteLayer(it) },
            onDuplicateLayer = { viewModel.duplicateLayer(it) },
            onMoveUp = { viewModel.moveLayerUp(it) },
            onMoveDown = { viewModel.moveLayerDown(it) },
            onToggleVisible = { viewModel.toggleLayerVisibility(it) },
            onToggleLock = { viewModel.toggleLayerLock(it) },
            onOpacityChange = { id, op -> viewModel.setLayerOpacity(id, op) },
            onRenameLayer = { id, name -> viewModel.renameLayer(id, name) },
            onMergeDown = { viewModel.mergeLayerDown(it) },
            onFlattenAll = { viewModel.flattenAllLayers() },
            onBackgroundChange = { type, color -> viewModel.setBackground(type, color) }
        )

        ActiveSidePanel.TOOL_OPTIONS -> when (editorState.selectedTool) {
            ToolType.SHAPE -> ShapeOptionsPanel(
                selectedShape = editorState.selectedShape,
                filled = editorState.shapeFilled,
                onSelectShape = { viewModel.selectShape(it) },
                onFilledChange = { viewModel.setShapeFilled(it) }
            )
            ToolType.TEXT -> TextOptionsPanel(
                config = editorState.textConfig,
                onUpdate = { viewModel.updateTextConfig(it) }
            )
            ToolType.STICKER -> StickerPickerPanel(
                selectedSticker = editorState.selectedSticker,
                stickerSize = editorState.stickerSize,
                onSelectSticker = { viewModel.selectSticker(it) },
                onSizeChange = { viewModel.setStickerSize(it) }
            )
            else -> ColorAndBrushPanel(
                selectedColor = editorState.selectedColor,
                brushSize = editorState.brushSize,
                brushOpacity = editorState.brushOpacity,
                onColorChanged = { viewModel.selectColor(it) },
                onBrushSizeChanged = { viewModel.setBrushSize(it) },
                onBrushOpacityChanged = { viewModel.setBrushOpacity(it) }
            )
        }

        ActiveSidePanel.NONE -> Unit
    }
}

@Composable
private fun ColorSwatchToolButton(
    color: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(6.dp)
            .testTag("editor_color_panel_btn")
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(Color(color))
                .border(
                    width = if (selected) 3.dp else 2.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    shape = CircleShape
                )
        )
        Spacer(Modifier.height(2.dp))
        Text("Cor", style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun ToolRailItem(
    tool: ToolType,
    selected: Boolean,
    onClick: () -> Unit
) {
    val icon: ImageVector = when (tool) {
        ToolType.PEN -> Icons.Default.Create
        ToolType.PENCIL -> Icons.Default.Edit
        ToolType.SOFT_BRUSH -> Icons.Default.Brush
        ToolType.MARKER -> Icons.Default.BorderColor
        ToolType.AIRBRUSH -> Icons.Default.Grain
        ToolType.ERASER -> Icons.Default.CleaningServices
        ToolType.BUCKET -> Icons.Default.FormatColorFill
        ToolType.EYEDROPPER -> Icons.Default.Colorize
        ToolType.SHAPE -> Icons.Default.Category
        ToolType.TEXT -> Icons.Default.TextFields
        ToolType.STICKER -> Icons.Default.EmojiEmotions
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = Modifier.testTag("tool_${tool.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier
                .width(68.dp)
                .padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = tool.label,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = tool.label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EditorStatusChip(
    editorState: EditorUiState,
    activeLayerName: String,
    settings: AppSettings,
    onOpenToolOptions: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onOpenToolOptions,
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 2.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
            Text(
                text = "${editorState.selectedTool.label} • ${editorState.brushSize.roundToInt()}px • $activeLayerName",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (settings.stylusOnly) {
                Icon(
                    Icons.Default.Gesture,
                    contentDescription = "Modo só caneta ativo",
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
