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
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SaveAs
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.OutlinedButton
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
import com.example.model.BackgroundType
import com.example.model.ToolType
import com.example.viewmodel.EditorUiState
import com.example.viewmodel.NyartViewModel
import kotlin.math.roundToInt

private enum class ActiveSidePanel {
    NONE,
    COLOR,
    LAYERS,
    TOOL_OPTIONS,
    ALL_TOOLS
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
    onSaveAsDocument: (fileName: String, asJpg: Boolean) -> Unit,
    onShareImage: () -> Unit
) {
    BackHandler(onBack = onBackHome)

    // Tablet/paisagem: painel lateral direito inicia ABERTO em Camadas para fácil acesso imediato!
    var tabletDockOpen by remember { mutableStateOf(true) }
    var tabletDockPanel by remember { mutableStateOf(ActiveSidePanel.LAYERS) }

    // Retrato/telas estreitas: BottomSheet abre sob demanda ao tocar em Camadas, Ferramentas, Cor ou Opções
    var portraitSheetPanel by remember { mutableStateOf(ActiveSidePanel.NONE) }

    var showExportMenu by remember { mutableStateOf(false) }
    var showSaveAsDialog by remember { mutableStateOf(false) }
    var showJpgTransparencyWarning by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var showRemoveBgDialog by remember { mutableStateOf(false) }
    var showExtractLineartDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameText by remember(editorState.projectName) { mutableStateOf(editorState.projectName) }

    val activeLayer = editorState.layers.firstOrNull { it.id == editorState.activeLayerId }
    val hasContextualOptions = editorState.selectedTool == ToolType.SHAPE ||
        editorState.selectedTool == ToolType.TEXT ||
        editorState.selectedTool == ToolType.STICKER

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideTablet = maxWidth >= 720.dp

        fun openPanel(panel: ActiveSidePanel, toggleIfSame: Boolean = false) {
            if (isWideTablet) {
                if (toggleIfSame && tabletDockOpen && tabletDockPanel == panel) {
                    tabletDockOpen = false
                } else {
                    tabletDockPanel = panel
                    tabletDockOpen = true
                }
            } else {
                portraitSheetPanel = if (toggleIfSame && portraitSheetPanel == panel) {
                    ActiveSidePanel.NONE
                } else {
                    panel
                }
            }
        }

        fun isPanelActive(panel: ActiveSidePanel): Boolean =
            if (isWideTablet) tabletDockOpen && tabletDockPanel == panel
            else portraitSheetPanel == panel

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.surface,
            topBar = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // ===== BARRA SUPERIOR PRINCIPAL (espaçamento confortável) =====
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        tonalElevation = 2.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = editorState.projectName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Icon(Icons.Default.Edit, contentDescription = "Renomear projeto", modifier = Modifier.size(16.dp))
                                }
                            }

                            // Undo / Redo com respiro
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

                            // Botão claro "Ferramentas" (ícone + nome)
                            TopBarActionPill(
                                icon = Icons.Default.Brush,
                                label = "Ferramentas",
                                selected = isPanelActive(ActiveSidePanel.ALL_TOOLS),
                                onClick = { openPanel(ActiveSidePanel.ALL_TOOLS, toggleIfSame = true) },
                                tag = "editor_all_tools_btn"
                            )

                            // Botão claro "Camadas (N)" (ícone + nome)
                            TopBarActionPill(
                                icon = Icons.Default.Layers,
                                label = "Camadas (${editorState.layers.size})",
                                selected = isPanelActive(ActiveSidePanel.LAYERS),
                                onClick = { openPanel(ActiveSidePanel.LAYERS, toggleIfSame = true) },
                                tag = "editor_layers_btn"
                            )

                            // Controles de Zoom (-, %, +, Ajustar, Travar zoom)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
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
                                        Text("${(editorState.zoomScale * 100).roundToInt()}%", fontWeight = FontWeight.Bold)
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
                                }
                            }

                            // Botão Travar Zoom destacado
                            TopBarActionPill(
                                icon = if (editorState.isZoomLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                                label = if (editorState.isZoomLocked) "Zoom travado" else "Travar zoom",
                                selected = editorState.isZoomLocked,
                                onClick = { viewModel.toggleZoomLock() },
                                tag = "editor_lock_zoom_btn"
                            )

                            // Botão bem visível "Salvar como" (nome + formato PNG/JPG/Projeto)
                            TopBarActionPill(
                                icon = Icons.Default.SaveAs,
                                label = "Salvar como",
                                selected = false,
                                highlighted = true,
                                onClick = { showSaveAsDialog = true },
                                tag = "editor_save_as_btn"
                            )

                            // Menu rápido Salvar / Galeria / Compartilhar
                            Box {
                                TopBarActionPill(
                                    icon = Icons.Default.Save,
                                    label = "Salvar",
                                    selected = showExportMenu,
                                    onClick = { showExportMenu = true },
                                    tag = "editor_save_export_btn"
                                )
                                DropdownMenu(expanded = showExportMenu, onDismissRequest = { showExportMenu = false }) {
                                    DropdownMenuItem(
                                        text = { Text("Salvar projeto agora") },
                                        leadingIcon = { Icon(Icons.Default.Save, contentDescription = null) },
                                        onClick = {
                                            showExportMenu = false
                                            viewModel.saveCurrentProject(syncIfSignedIn = true, silent = false)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Salvar como... (nome e formato)") },
                                        leadingIcon = { Icon(Icons.Default.SaveAs, contentDescription = null) },
                                        onClick = {
                                            showExportMenu = false
                                            showSaveAsDialog = true
                                        }
                                    )
                                    HorizontalDivider()
                                    DropdownMenuItem(
                                        text = { Text("Exportar PNG na Galeria (mantém transparência)") },
                                        leadingIcon = { Icon(Icons.Default.Download, contentDescription = null) },
                                        onClick = {
                                            showExportMenu = false
                                            viewModel.exportImage(asJpg = false)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Exportar JPG na Galeria") },
                                        leadingIcon = { Icon(Icons.Default.Download, contentDescription = null) },
                                        onClick = {
                                            showExportMenu = false
                                            if (editorState.backgroundType == BackgroundType.TRANSPARENT) {
                                                showJpgTransparencyWarning = true
                                            } else {
                                                viewModel.exportImage(asJpg = true)
                                            }
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Compartilhar PNG (mantém transparência)") },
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

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

                    // ===== SEÇÃO "FOTO" SEMPRE VISÍVEL (Adicionar foto, Câmera, Extrair linha, Remover fundo) =====
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        tonalElevation = 1.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(end = 2.dp)
                            ) {
                                Icon(
                                    Icons.Default.PhotoLibrary,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Foto:",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            PhotoRibbonButton(
                                icon = Icons.Default.AddPhotoAlternate,
                                label = "Adicionar foto",
                                onClick = onPickGalleryImage,
                                tag = "ribbon_add_photo_gallery_btn"
                            )
                            PhotoRibbonButton(
                                icon = Icons.Default.CameraAlt,
                                label = "Câmera",
                                onClick = onCaptureCameraImage,
                                tag = "ribbon_add_photo_camera_btn"
                            )
                            PhotoRibbonButton(
                                icon = Icons.Default.AutoFixHigh,
                                label = "Extrair linha",
                                accent = true,
                                onClick = { showExtractLineartDialog = true },
                                tag = "ribbon_extract_line_btn"
                            )
                            PhotoRibbonButton(
                                icon = Icons.Default.ContentCut,
                                label = "Remover fundo",
                                accent = true,
                                onClick = { showRemoveBgDialog = true },
                                tag = "ribbon_remove_bg_btn"
                            )
                            PhotoRibbonButton(
                                icon = Icons.Default.DeleteSweep,
                                label = "Limpar camada",
                                onClick = { showClearConfirm = true },
                                tag = "ribbon_clear_layer_btn"
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                }
            }
        ) { padding ->
            if (isWideTablet) {
                // ===== LAYOUT PAISAGEM / TABLET (Redmi Pad 2 Landscape) =====
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                ) {
                    // Barra lateral esquerda SEMPRE VISÍVEL com ícone + nome em português de todas as canetas
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        tonalElevation = 1.dp,
                        modifier = Modifier
                            .width(98.dp)
                            .fillMaxHeight()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                                .padding(vertical = 10.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ColorSwatchToolButton(
                                color = editorState.selectedColor,
                                selected = isPanelActive(ActiveSidePanel.COLOR),
                                onClick = { openPanel(ActiveSidePanel.COLOR, toggleIfSame = false) }
                            )

                            HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))

                            ToolType.entries.forEach { tool ->
                                ToolRailItem(
                                    tool = tool,
                                    selected = editorState.selectedTool == tool,
                                    onClick = {
                                        viewModel.selectTool(tool)
                                        if (tool == ToolType.SHAPE || tool == ToolType.TEXT || tool == ToolType.STICKER) {
                                            openPanel(ActiveSidePanel.TOOL_OPTIONS, toggleIfSame = false)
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

                        // Barra inferior com 3 toques SEPARADOS: Ferramenta | Espessura/Cor | Camada ativa
                        EditorSeparatedStatusBar(
                            editorState = editorState,
                            activeLayerName = activeLayer?.name ?: "Camada",
                            settings = settings,
                            onTapTool = {
                                if (hasContextualOptions) {
                                    openPanel(ActiveSidePanel.TOOL_OPTIONS, toggleIfSame = false)
                                } else {
                                    openPanel(ActiveSidePanel.ALL_TOOLS, toggleIfSame = false)
                                }
                            },
                            onTapBrushSize = { openPanel(ActiveSidePanel.COLOR, toggleIfSame = false) },
                            onTapLayerName = { openPanel(ActiveSidePanel.LAYERS, toggleIfSame = false) },
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(14.dp)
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

                    // Painel lateral direito FIXO em tablet/paisagem (inicia aberto em Camadas!)
                    if (tabletDockOpen) {
                        VerticalDivider()
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp,
                            modifier = Modifier
                                .width(342.dp)
                                .fillMaxHeight()
                        ) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                // Abas claras no topo do painel lateral para alternar entre Camadas, Cor & Pincel e Opções
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    DockTabPill(
                                        icon = Icons.Default.Layers,
                                        label = "Camadas",
                                        selected = tabletDockPanel == ActiveSidePanel.LAYERS,
                                        onClick = { tabletDockPanel = ActiveSidePanel.LAYERS },
                                        modifier = Modifier.weight(1f),
                                        tag = "dock_tab_layers"
                                    )
                                    DockTabPill(
                                        icon = Icons.Default.Palette,
                                        label = "Cor",
                                        selected = tabletDockPanel == ActiveSidePanel.COLOR,
                                        onClick = { tabletDockPanel = ActiveSidePanel.COLOR },
                                        modifier = Modifier.weight(1f),
                                        tag = "dock_tab_color"
                                    )
                                    if (hasContextualOptions || tabletDockPanel == ActiveSidePanel.ALL_TOOLS || tabletDockPanel == ActiveSidePanel.TOOL_OPTIONS) {
                                        DockTabPill(
                                            icon = Icons.Default.Tune,
                                            label = if (tabletDockPanel == ActiveSidePanel.ALL_TOOLS) "Todas" else "Opções",
                                            selected = tabletDockPanel == ActiveSidePanel.TOOL_OPTIONS || tabletDockPanel == ActiveSidePanel.ALL_TOOLS,
                                            onClick = {
                                                tabletDockPanel = if (hasContextualOptions) ActiveSidePanel.TOOL_OPTIONS else ActiveSidePanel.ALL_TOOLS
                                            },
                                            modifier = Modifier.weight(1f),
                                            tag = "dock_tab_options"
                                        )
                                    }
                                    IconButton(
                                        onClick = { tabletDockOpen = false },
                                        modifier = Modifier.testTag("dock_close_btn")
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "Recolher painel lateral")
                                    }
                                }
                                HorizontalDivider()
                                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                    PanelContent(
                                        activePanel = tabletDockPanel,
                                        editorState = editorState,
                                        viewModel = viewModel,
                                        onSelectToolFromPicker = { tool ->
                                            viewModel.selectTool(tool)
                                            if (tool == ToolType.SHAPE || tool == ToolType.TEXT || tool == ToolType.STICKER) {
                                                tabletDockPanel = ActiveSidePanel.TOOL_OPTIONS
                                            }
                                        },
                                        onPickGallery = onPickGalleryImage,
                                        onCaptureCamera = onCaptureCameraImage,
                                        onExtractLineart = { showExtractLineartDialog = true },
                                        onRemoveBackground = { showRemoveBgDialog = true }
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // ===== LAYOUT RETRATO (Celular / Tablet Retrato) =====
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                ) {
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

                        // Barra inferior com 3 toques SEPARADOS: Ferramenta | Espessura/Cor | Camada ativa
                        EditorSeparatedStatusBar(
                            editorState = editorState,
                            activeLayerName = activeLayer?.name ?: "Camada",
                            settings = settings,
                            onTapTool = {
                                if (hasContextualOptions) {
                                    openPanel(ActiveSidePanel.TOOL_OPTIONS, toggleIfSame = false)
                                } else {
                                    openPanel(ActiveSidePanel.ALL_TOOLS, toggleIfSame = false)
                                }
                            },
                            onTapBrushSize = { openPanel(ActiveSidePanel.COLOR, toggleIfSame = false) },
                            onTapLayerName = { openPanel(ActiveSidePanel.LAYERS, toggleIfSame = false) },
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

                    // Barra inferior rolável de ferramentas com botão grande "Camadas" + "Cor" + todas as canetas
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
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Botão grande e claro "Camadas" na barra inferior em telas estreitas
                            Surface(
                                onClick = { portraitSheetPanel = ActiveSidePanel.LAYERS },
                                shape = RoundedCornerShape(16.dp),
                                color = if (portraitSheetPanel == ActiveSidePanel.LAYERS) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                                },
                                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                                modifier = Modifier.testTag("portrait_bottom_layers_btn")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Layers,
                                        contentDescription = "Abrir camadas",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Text(
                                        text = "Camadas (${editorState.layers.size})",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }

                            ColorSwatchToolButton(
                                color = editorState.selectedColor,
                                selected = portraitSheetPanel == ActiveSidePanel.COLOR,
                                onClick = { portraitSheetPanel = ActiveSidePanel.COLOR }
                            )

                            ToolType.entries.forEach { tool ->
                                ToolRailItem(
                                    tool = tool,
                                    selected = editorState.selectedTool == tool,
                                    onClick = {
                                        viewModel.selectTool(tool)
                                        if (tool == ToolType.SHAPE || tool == ToolType.TEXT || tool == ToolType.STICKER) {
                                            portraitSheetPanel = ActiveSidePanel.TOOL_OPTIONS
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                // Bottom Sheet em retrato para Camadas, Cor & Pincel, Ferramentas e Opções
                if (portraitSheetPanel != ActiveSidePanel.NONE) {
                    ModalBottomSheet(
                        onDismissRequest = { portraitSheetPanel = ActiveSidePanel.NONE },
                        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                    ) {
                        PanelContent(
                            activePanel = portraitSheetPanel,
                            editorState = editorState,
                            viewModel = viewModel,
                            onSelectToolFromPicker = { tool ->
                                viewModel.selectTool(tool)
                                portraitSheetPanel = if (tool == ToolType.SHAPE || tool == ToolType.TEXT || tool == ToolType.STICKER) {
                                    ActiveSidePanel.TOOL_OPTIONS
                                } else {
                                    ActiveSidePanel.NONE
                                }
                            },
                            onPickGallery = {
                                portraitSheetPanel = ActiveSidePanel.NONE
                                onPickGalleryImage()
                            },
                            onCaptureCamera = {
                                portraitSheetPanel = ActiveSidePanel.NONE
                                onCaptureCameraImage()
                            },
                            onExtractLineart = {
                                portraitSheetPanel = ActiveSidePanel.NONE
                                showExtractLineartDialog = true
                            },
                            onRemoveBackground = {
                                portraitSheetPanel = ActiveSidePanel.NONE
                                showRemoveBgDialog = true
                            }
                        )
                        Spacer(Modifier.height(16.dp))
                    }
                }
            }
        }
    }

    // ===== DIÁLOGOS DO EDITOR =====
    if (showSaveAsDialog) {
        SaveAsDialog(
            initialName = editorState.projectName,
            backgroundType = editorState.backgroundType,
            onDismiss = { showSaveAsDialog = false },
            onSaveProjectAs = { chosenName ->
                showSaveAsDialog = false
                viewModel.saveProjectAs(chosenName)
            },
            onExportDocument = { chosenName, asJpg ->
                showSaveAsDialog = false
                onSaveAsDocument(chosenName, asJpg)
            }
        )
    }

    if (showJpgTransparencyWarning) {
        AlertDialog(
            onDismissRequest = { showJpgTransparencyWarning = false },
            title = { Text("Fundo transparente no JPG") },
            text = {
                Text(
                    "Seu desenho usa fundo transparente (xadrez). O formato JPG não suporta transparência e preencherá o fundo de branco. Para manter a transparência de verdade, exporte em PNG."
                )
            },
            confirmButton = {
                Button(onClick = {
                    showJpgTransparencyWarning = false
                    viewModel.exportImage(asJpg = false)
                }) {
                    Text("Exportar PNG (transparente)")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = {
                    showJpgTransparencyWarning = false
                    viewModel.exportImage(asJpg = true)
                }) {
                    Text("Continuar JPG (branco)")
                }
            }
        )
    }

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
    viewModel: NyartViewModel,
    onSelectToolFromPicker: (ToolType) -> Unit,
    onPickGallery: () -> Unit,
    onCaptureCamera: () -> Unit,
    onExtractLineart: () -> Unit,
    onRemoveBackground: () -> Unit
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

        ActiveSidePanel.ALL_TOOLS -> AllToolsPanel(
            selectedTool = editorState.selectedTool,
            onSelectTool = onSelectToolFromPicker,
            onPickGallery = onPickGallery,
            onCaptureCamera = onCaptureCamera,
            onExtractLineart = onExtractLineart,
            onRemoveBackground = onRemoveBackground
        )

        ActiveSidePanel.TOOL_OPTIONS -> when (editorState.selectedTool) {
            ToolType.SHAPE -> ShapeOptionsPanel(
                selectedShape = editorState.selectedShape,
                filled = editorState.shapeFilled,
                previewColor = editorState.selectedColor,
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
private fun TopBarActionPill(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    highlighted: Boolean = false,
    onClick: () -> Unit,
    tag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = when {
            selected -> MaterialTheme.colorScheme.primaryContainer
            highlighted -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.surface
        },
        border = when {
            selected -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
            highlighted -> null
            else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        },
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = when {
                    highlighted -> MaterialTheme.colorScheme.onPrimary
                    selected -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.onSurface
                },
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = when {
                    highlighted -> MaterialTheme.colorScheme.onPrimary
                    selected -> MaterialTheme.colorScheme.onPrimaryContainer
                    else -> MaterialTheme.colorScheme.onSurface
                }
            )
        }
    }
}

@Composable
private fun PhotoRibbonButton(
    icon: ImageVector,
    label: String,
    accent: Boolean = false,
    onClick: () -> Unit,
    tag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (accent) {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (accent) MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (accent) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (accent) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun DockTabPill(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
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
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("editor_color_panel_btn")
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(Color(color))
                .border(
                    width = if (selected) 3.dp else 2.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    shape = CircleShape
                )
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "Cor",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
        )
    }
}

@Composable
private fun ToolRailItem(
    tool: ToolType,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("tool_${tool.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier
                .width(78.dp)
                .padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = toolIconVector(tool),
                contentDescription = tool.label,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(23.dp)
            )
            Text(
                text = tool.label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Barra flutuante inferior com 3 toques SEPARADOS:
 * 1) Nome da ferramenta -> abre Ferramentas/Opções
 * 2) Cor + Espessura -> abre Cor & Pincel
 * 3) Nome da camada ativa -> SEMPRE abre o painel de Camadas
 */
@Composable
private fun EditorSeparatedStatusBar(
    editorState: EditorUiState,
    activeLayerName: String,
    settings: AppSettings,
    onTapTool: () -> Unit,
    onTapBrushSize: () -> Unit,
    onTapLayerName: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 1) Ferramenta ativa -> abre ferramentas
        Surface(
            onClick = onTapTool,
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 2.dp,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("status_tool_btn")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = toolIconVector(editorState.selectedTool),
                    contentDescription = "Abrir ferramentas",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = editorState.selectedTool.label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // 2) Cor + Espessura -> abre ajustes de Cor & Pincel
        Surface(
            onClick = onTapBrushSize,
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 2.dp,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("status_brush_btn")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(Color(editorState.selectedColor))
                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                )
                Text(
                    text = "${editorState.brushSize.roundToInt()}px",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // 3) Nome da camada ativa -> SEMPRE abre o painel de Camadas
        Surface(
            onClick = onTapLayerName,
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.95f),
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
            shadowElevation = 2.dp,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("status_layer_btn")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Layers,
                    contentDescription = "Abrir painel de camadas",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = activeLayerName,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (settings.stylusOnly) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.94f),
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Default.Gesture,
                        contentDescription = "Modo só caneta ativo",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text("Só caneta", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
