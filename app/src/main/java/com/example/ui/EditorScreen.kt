package com.example.ui

import androidx.compose.ui.platform.LocalUriHandler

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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SaveAs
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppSettings
import com.example.model.SymmetryMode
import com.example.model.ToolType
import com.example.viewmodel.EditorUiState
import com.example.viewmodel.NyartViewModel
import kotlin.math.roundToInt

private enum class DockTab(val label: String) {
    LAYERS("Camadas"),
    BRUSHES("Pincéis"),
    COLOR("Cor"),
    OPTIONS("Opções")
}

private enum class ActiveSheet {
    NONE,
    LAYERS,
    BRUSHES,
    COLOR,
    OPTIONS,
    ALL_TOOLS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreenContent(
    editorState: EditorUiState,
    settings: AppSettings,
    isDarkTheme: Boolean,
    viewModel: NyartViewModel,
    onBackHome: () -> Unit,
    onOpenSettings: () -> Unit,
    onPickGalleryImage: () -> Unit,
    onCaptureCameraImage: () -> Unit,
    onPickReferenceImage: () -> Unit,
    onSaveAsDocument: (fileName: String, asJpg: Boolean) -> Unit,
    onShareImage: () -> Unit
) {
    var activeDockTab by remember { mutableStateOf(DockTab.LAYERS) }
    var showDockPanel by remember { mutableStateOf(false) }
    var activeSheet by remember { mutableStateOf(ActiveSheet.NONE) }
    var showMainMenu by remember { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current
    var showSaveAsDialog by remember { mutableStateOf(false) }
    var showFiltersDialog by remember { mutableStateOf(false) }
    var filtersStartRemoveBg by remember { mutableStateOf(false) }
    var showExtractActiveLayerDialog by remember { mutableStateOf(false) }
    var showSymmetryDialog by remember { mutableStateOf(false) }
    var showCanvasDialog by remember { mutableStateOf(false) }
    var showDeleteProjectConfirm by remember { mutableStateOf(false) }

    BackHandler { onBackHome() }

    val activeLayer = editorState.layers.firstOrNull { it.id == editorState.activeLayerId }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        val isWideTablet = maxWidth >= 700.dp

        fun openPanel(tab: DockTab) {
            if (isWideTablet && showDockPanel && activeDockTab == tab) showDockPanel = false else { showDockPanel = true; activeDockTab = tab }
            if (!isWideTablet) {
                activeSheet = when (tab) {
                    DockTab.LAYERS -> ActiveSheet.LAYERS
                    DockTab.BRUSHES -> ActiveSheet.BRUSHES
                    DockTab.COLOR -> ActiveSheet.COLOR
                    DockTab.OPTIONS -> ActiveSheet.OPTIONS
                }
            }
        }

        Column(modifier = Modifier.fillMaxSize()) {
            // ==================== BARRA SUPERIOR PRINCIPAL ====================
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Voltar à galeria
                    IconButton(onClick = onBackHome, modifier = Modifier.testTag("editor_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar para Minha Galeria")
                    }

                    // Nome do projeto + tamanho
                    Column(modifier = Modifier.width(if (isWideTablet) 148.dp else 96.dp)) {
                        Text(
                            text = editorState.projectName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${editorState.canvasWidth}×${editorState.canvasHeight}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // DESFAZER e REFAZER BEM VISÍVEIS na barra principal!
                    FilledTonalIconButton(
                        onClick = { viewModel.undo() },
                        enabled = editorState.canUndo,
                        modifier = Modifier.size(48.dp).testTag("editor_undo_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Desfazer")
                    }
                    FilledTonalIconButton(
                        onClick = { viewModel.redo() },
                        enabled = editorState.canRedo,
                        modifier = Modifier.size(48.dp).testTag("editor_redo_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Refazer")
                    }

                    // Faixa rolável com ações principais (Zoom, Ferramentas, Régua, Filtros, Referência, Camadas, Salvar)
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Zoom + Trava
                        Surface(
                            onClick = { viewModel.resetZoomFit() },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = "${(editorState.zoomScale * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                            )
                        }
                        IconButton(onClick = { viewModel.toggleZoomLock() }, modifier = Modifier.testTag("editor_zoom_lock")) {
                            Icon(
                                if (editorState.isZoomLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                contentDescription = if (editorState.isZoomLocked) "Destravar zoom" else "Travar zoom",
                                tint = if (editorState.isZoomLocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Botão Ferramentas
                        TopChipButton(
                            icon = Icons.Rounded.Apps,
                            label = "Ferramentas",
                            highlighted = false,
                            onClick = { activeSheet = ActiveSheet.ALL_TOOLS },
                            testTag = "editor_tools_button"
                        )

                        // Botão Réguas & Simetria
                        TopChipButton(
                            icon = Icons.Rounded.Straighten,
                            label = if (editorState.symmetryMode == SymmetryMode.NONE) "Réguas" else editorState.symmetryMode.label,
                            highlighted = editorState.symmetryMode != SymmetryMode.NONE,
                            onClick = { showSymmetryDialog = true },
                            testTag = "editor_symmetry_button"
                        )

                        // Botão Filtros
                        TopChipButton(
                            icon = Icons.Rounded.Tune,
                            label = "Filtros",
                            highlighted = false,
                            onClick = {
                                filtersStartRemoveBg = false
                                showFiltersDialog = true
                            },
                            testTag = "editor_filters_button"
                        )

                        // Botão Referência flutuante
                        TopChipButton(
                            icon = Icons.Rounded.PictureInPictureAlt,
                            label = "Referência",
                            highlighted = editorState.referenceWindow.visible,
                            onClick = { viewModel.toggleReferenceWindowVisible() },
                            testTag = "editor_reference_button"
                        )

                        // Botão Camadas grande (em retrato abre o sheet; em tablet foca aba Camadas)
                        TopChipButton(
                            icon = Icons.Rounded.Layers,
                            label = "Camadas (${editorState.layers.size})",
                            highlighted = isWideTablet && showDockPanel && activeDockTab == DockTab.LAYERS,
                            onClick = { openPanel(DockTab.LAYERS) },
                            testTag = "editor_layers_button"
                        )

                        // Salvar como rápido
                        TopChipButton(
                            icon = Icons.Rounded.SaveAs,
                            label = "Salvar como",
                            highlighted = false,
                            onClick = { showSaveAsDialog = true },
                            testTag = "editor_save_as_button"
                        )
                    }

                    // MENU ORGANIZADO (Guardar imagem, Salvar, Salvar como, Adicionar foto, Duplicar, Excluir, etc.)
                    Box {
                        Surface(
                            onClick = { showMainMenu = true },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("editor_main_menu_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(Icons.Rounded.Menu, contentDescription = "Menu do projeto", tint = MaterialTheme.colorScheme.primary)
                                Text("Menu", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        DropdownMenu(
                            expanded = showMainMenu,
                            onDismissRequest = { showMainMenu = false }
                        ) {
        DropdownMenuItem(text = { Text("🔄 Atualizar aplicativo") }, onClick = { showMainMenu = false; uriHandler.openUri("https://github.com/blogeaimenina/nyart/releases/download/v2.3.1/Nyart-v2.3.1.apk") })
        HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Guardar imagem (PNG transparente)", fontWeight = FontWeight.SemiBold) },
                                leadingIcon = { Icon(Icons.Rounded.Download, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                onClick = { showMainMenu = false; viewModel.exportImage(asJpg = false) }
                            )
                            DropdownMenuItem(
                                text = { Text("Guardar imagem (JPG)") },
                                leadingIcon = { Icon(Icons.Rounded.Download, contentDescription = null) },
                                onClick = { showMainMenu = false; viewModel.exportImage(asJpg = true) }
                            )
                            DropdownMenuItem(
                                text = { Text("Salvar projeto", fontWeight = FontWeight.SemiBold) },
                                leadingIcon = { Icon(Icons.Rounded.Save, contentDescription = null) },
                                onClick = { showMainMenu = false; viewModel.saveCurrentProject(syncIfSignedIn = true, silent = false) }
                            )
                            DropdownMenuItem(
                                text = { Text("Salvar como...") },
                                leadingIcon = { Icon(Icons.Rounded.SaveAs, contentDescription = null) },
                                onClick = { showMainMenu = false; showSaveAsDialog = true }
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Adicionar foto (Galeria)") },
                                leadingIcon = { Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                onClick = { showMainMenu = false; onPickGalleryImage() }
                            )
                            DropdownMenuItem(
                                text = { Text("Adicionar foto (Câmera)") },
                                leadingIcon = { Icon(Icons.Rounded.PhotoCamera, contentDescription = null) },
                                onClick = { showMainMenu = false; onCaptureCameraImage() }
                            )
                            DropdownMenuItem(
                                text = { Text("Janela de Referência") },
                                leadingIcon = { Icon(Icons.Rounded.PictureInPictureAlt, contentDescription = null) },
                                onClick = { showMainMenu = false; viewModel.toggleReferenceWindowVisible() }
                            )
                            DropdownMenuItem(
                                text = { Text("Tela (Tamanho / Girar / Espelhar)") },
                                leadingIcon = { Icon(Icons.Rounded.Crop, contentDescription = null) },
                                onClick = { showMainMenu = false; showCanvasDialog = true }
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Duplicar projeto") },
                                leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                                onClick = { showMainMenu = false; viewModel.duplicateCurrentProject() }
                            )
                            DropdownMenuItem(
                                text = { Text("Compartilhar arte") },
                                leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                                onClick = { showMainMenu = false; onShareImage() }
                            )
                            DropdownMenuItem(
                                text = { Text("Configurações") },
                                leadingIcon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                                onClick = { showMainMenu = false; onOpenSettings() }
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Excluir projeto", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold) },
                                leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                                onClick = { showMainMenu = false; showDeleteProjectConfirm = true }
                            )
                        }
                    }
                }
            }

            // ==================== FAIXA RÁPIDA DE ESTÚDIO (FOTO, EXTRAIR LINHA, REMOVER FUNDO, TELA, SELEÇÃO/TRANSFORM) ====================
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                tonalElevation = 1.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickPill(Icons.Rounded.AddPhotoAlternate, "Adicionar foto", "quick_add_photo") { onPickGalleryImage() }
                    QuickPill(Icons.Rounded.PhotoCamera, "Câmera", "quick_camera") { onCaptureCameraImage() }
                    QuickPill(Icons.Rounded.Draw, "Extrair linha", "quick_extract_lineart", highlight = true) {
                        showExtractActiveLayerDialog = true
                    }
                    QuickPill(Icons.Rounded.AutoFixHigh, "Remover fundo", "quick_remove_bg") {
                        filtersStartRemoveBg = true
                        showFiltersDialog = true
                    }
                    QuickPill(Icons.Rounded.Crop, "Tela", "quick_canvas_btn") { showCanvasDialog = true }

                    if (editorState.hasSelection) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("Seleção:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold)
                                TextButton(onClick = { viewModel.fillSelection() }) { Text("Preencher", style = MaterialTheme.typography.labelSmall) }
                                TextButton(onClick = { viewModel.invertSelection() }) { Text("Inverter", style = MaterialTheme.typography.labelSmall) }
                                TextButton(onClick = { viewModel.clearSelection() }) { Text("Limpar", style = MaterialTheme.typography.labelSmall) }
                            }
                        }
                    }

                    if (editorState.transformDraft != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("Transformando:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold)
                                Button(onClick = { viewModel.applyTransformDraft() }, shape = RoundedCornerShape(10.dp)) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Aplicar ✓", style = MaterialTheme.typography.labelSmall)
                                }
                                OutlinedButton(onClick = { viewModel.cancelTransformDraft() }, shape = RoundedCornerShape(10.dp)) {
                                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Cancelar", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }

            // ==================== ÁREA CENTRAL: TRILHO ESQUERDO + CANVAS + DOCK DIREITO ====================
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                // TRILHO ESQUERDO SEMPRE VISÍVEL (13 ferramentas com ícone + nome em português)
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier
                        .width(if (isWideTablet) 84.dp else 68.dp)
                        .fillMaxHeight()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 8.dp, horizontal = 5.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        ToolType.entries.forEach { tool ->
                            val selected = editorState.selectedTool == tool
                            Surface(
                                onClick = {
                                    viewModel.selectTool(tool)
                                    if (tool in listOf(ToolType.SHAPE, ToolType.TEXT, ToolType.STICKER, ToolType.BUCKET, ToolType.FRAME, ToolType.TRANSFORM, ToolType.MAGIC_WAND, ToolType.LASSO)) {
                                        if (isWideTablet) activeDockTab = DockTab.OPTIONS
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .testTag("rail_tool_${tool.name.lowercase()}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = toolIconFor(tool),
                                        contentDescription = tool.label,
                                        tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(21.dp)
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = tool.label,
                                        fontSize = 10.sp,
                                        lineHeight = 11.sp,
                                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                VerticalDivider()

                // CANVAS CENTRAL + JANELA DE REFERÊNCIA FLUTUANTE
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(if (isDarkTheme) Color(0xFF1A1622) else Color(0xFFEEE8F6))
                ) {
                    NyartCanvasHost(
                        editorState = editorState,
                        settings = settings,
                        selectionMask = viewModel.selectionMask,
                        onRequestUndoSnapshot = { viewModel.pushUndoSnapshot() },
                        onCheckCanDraw = { viewModel.canDrawOnActiveLayer() },
                        onStrokeCompleted = { viewModel.notifyCanvasMutated() },
                        onSmartShapeSnapped = { msg -> viewModel.showMessage(msg) },
                        onApplyBucket = { x, y -> viewModel.applyBucketFill(x, y) },
                        onApplyEyedropper = { x, y -> viewModel.applyEyedropper(x, y) },
                        onApplyShape = { s, e -> viewModel.applyShape(s, e) },
                        onApplyText = { x, y -> viewModel.applyTextAt(x, y) },
                        onApplySticker = { x, y -> viewModel.applyStickerAt(x, y) },
                        onApplyMagicWand = { x, y -> viewModel.applyMagicWand(x, y) },
                        onLassoCompleted = { pts -> viewModel.applyLassoSelection(pts) },
                        onUpdateTransformDraft = { tr -> viewModel.updateTransformDraft(tr) },
                        onZoomPanChanged = { sc, px, py -> viewModel.setZoomAndPan(sc, px, py) }
                    )

                    // Janela de Referência Flutuante (não entra na arte!)
                    ReferenceWindowOverlay(
                        state = editorState.referenceWindow,
                        onPickReferenceImage = onPickReferenceImage,
                        onToggleCollapse = { viewModel.toggleReferenceCollapsed() },
                        onToggleGrayscale = { viewModel.toggleReferenceGrayscale() },
                        onToggleFlip = { viewModel.toggleReferenceFlip() },
                        onZoomIn = { viewModel.setReferenceZoom(editorState.referenceWindow.zoom * 1.25f) },
                        onZoomOut = { viewModel.setReferenceZoom(editorState.referenceWindow.zoom / 1.25f) },
                        onPickColorAt = { nx, ny -> viewModel.pickColorFromReference(nx, ny) },
                        onClose = { viewModel.closeReferenceWindow() },
                        modifier = Modifier.align(Alignment.TopStart)
                    )

                    if (editorState.isBusy) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                            shadowElevation = 6.dp,
                            modifier = Modifier.align(Alignment.Center)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                                Text(editorState.busyLabel, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // DOCK LATERAL DIREITO SEMPRE VISÍVEL EM TABLET/PAISAGEM (Camadas por padrão!)
                if (isWideTablet && showDockPanel) {
                    VerticalDivider()
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        modifier = Modifier
                            .width(324.dp)
                            .fillMaxHeight()
                    ) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            // Abas claras no topo do dock: Camadas | Pincéis | Cor | Opções
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                DockTab.entries.forEach { tab ->
                                    val selected = activeDockTab == tab
                                    Surface(
                                        onClick = { activeDockTab = tab },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(42.dp)
                                            .testTag("dock_tab_${tab.name.lowercase()}")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = tab.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                            HorizontalDivider()
                            Box(modifier = Modifier.weight(1f)) {
                                DockPanelContent(
                                    tab = activeDockTab,
                                    editorState = editorState,
                                    viewModel = viewModel,
                                    onPickGalleryImage = onPickGalleryImage
                                )
                            }
                        }
                    }
                }
            }

            // ==================== BARRA INFERIOR COM TOQUES SEPARADOS (FERRAMENTA | COR/TAMANHO | CAMADA ATIVA) ====================
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp,
                shadowElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // 1) Toque na Ferramenta/Pincel -> abre Pincéis (ou Opções)
                    Surface(
                        onClick = {
                            if (editorState.selectedTool == ToolType.BRUSH || editorState.selectedTool == ToolType.ERASER) {
                                openPanel(DockTab.BRUSHES)
                            } else {
                                openPanel(DockTab.OPTIONS)
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        modifier = Modifier
                            .weight(1.1f)
                            .height(48.dp)
                            .testTag("bottom_tool_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(toolIconFor(editorState.selectedTool), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(19.dp))
                            Text(
                                text = when (editorState.selectedTool) {
                                    ToolType.BRUSH -> editorState.selectedBrush.label
                                    ToolType.ERASER -> editorState.eraserStyle.label
                                    else -> editorState.selectedTool.label
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // 2) Toque na Cor + Espessura + Opacidade -> abre Cor
                    Surface(
                        onClick = { openPanel(DockTab.COLOR) },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .weight(1.1f)
                            .height(48.dp)
                            .testTag("bottom_color_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(Color(editorState.selectedColor))
                                    .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape)
                            )
                            val sizeLabel = if (editorState.selectedTool == ToolType.ERASER) editorState.eraserSize else editorState.brushSize
                            val opLabel = if (editorState.selectedTool == ToolType.ERASER) editorState.eraserOpacity else editorState.brushOpacity
                            Text(
                                text = "${sizeLabel.roundToInt()}px • ${(opLabel * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }

                    // 3) Toque no nome da Camada -> SEMPRE abre o painel de Camadas!
                    Surface(
                        onClick = { openPanel(DockTab.LAYERS) },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier
                            .weight(1.15f)
                            .height(48.dp)
                            .testTag("bottom_layer_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Layers, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(19.dp))
                            Text(
                                text = activeLayer?.name ?: "Camada",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }

    // ==================== SHEETS (TELAS ESTREITAS / FERRAMENTAS) ====================
    if (activeSheet != ActiveSheet.NONE) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { activeSheet = ActiveSheet.NONE },
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Box(modifier = Modifier.fillMaxWidth().heightIn(max = 620.dp)) {
                when (activeSheet) {
                    ActiveSheet.LAYERS -> DockPanelContent(DockTab.LAYERS, editorState, viewModel, onPickGalleryImage)
                    ActiveSheet.BRUSHES -> DockPanelContent(DockTab.BRUSHES, editorState, viewModel, onPickGalleryImage)
                    ActiveSheet.COLOR -> DockPanelContent(DockTab.COLOR, editorState, viewModel, onPickGalleryImage)
                    ActiveSheet.OPTIONS -> DockPanelContent(DockTab.OPTIONS, editorState, viewModel, onPickGalleryImage)
                    ActiveSheet.ALL_TOOLS -> AllToolsPanel(
                        selectedTool = editorState.selectedTool,
                        onSelectTool = { viewModel.selectTool(it) },
                        onPickGallery = onPickGalleryImage,
                        onCaptureCamera = onCaptureCameraImage,
                        onOpenExtractLineart = { showExtractActiveLayerDialog = true },
                        onOpenRemoveBg = { filtersStartRemoveBg = true; showFiltersDialog = true },
                        onOpenFilters = { filtersStartRemoveBg = false; showFiltersDialog = true },
                        onOpenSymmetry = { showSymmetryDialog = true },
                        onOpenCanvasDialog = { showCanvasDialog = true },
                        onToggleReferenceWindow = { viewModel.toggleReferenceWindowVisible() },
                        onClose = { activeSheet = ActiveSheet.NONE }
                    )
                    ActiveSheet.NONE -> Unit
                }
            }
        }
    }

    // ==================== FLUXO PRINCIPAL: FOTO IMPORTADA -> "EXTRAIR DESENHO DE LINHA?" ====================
    editorState.pendingPhotoImport?.let { pending ->
        if (!editorState.showLineartLevelsForPending) {
            AskExtractLineartDialog(
                photoBitmap = pending.bitmap,
                onYesExtractLines = { viewModel.openLineartExtractorForPendingPhoto() },
                onNoKeepOriginal = { viewModel.confirmImportAsOriginalPhoto() },
                onDismiss = { viewModel.cancelPendingPhotoImport() }
            )
        } else {
            ExtractLineartLevelsDialog(
                sourceBitmap = pending.bitmap,
                title = "Extrair desenho de linha",
                showPaintBelowToggle = false,
                onDismiss = { viewModel.cancelPendingPhotoImport() },
                onConfirm = { w, b, m, _ ->
                    viewModel.confirmExtractedLineartFromPendingPhoto(w, b, m)
                }
            )
        }
    }

    // Extrair linha de camada já existente (via Filtros ou botão rápido)
    if (showExtractActiveLayerDialog && activeLayer != null) {
        ExtractLineartLevelsDialog(
            sourceBitmap = activeLayer.bitmap,
            title = "Extrair linha de \"${activeLayer.name}\"",
            showPaintBelowToggle = true,
            onDismiss = { showExtractActiveLayerDialog = false },
            onConfirm = { w, b, m, paintBelow ->
                showExtractActiveLayerDialog = false
                viewModel.applyExtractLineartOnActiveLayer(w, b, m, paintBelow)
            }
        )
    }

    // Filtros
    if (showFiltersDialog && activeLayer != null) {
        FiltersDialog(
            activeLayerBitmap = activeLayer.bitmap,
            activeLayerName = activeLayer.name,
            initialTabRemoveBg = filtersStartRemoveBg,
            onOpenExtractLineart = { showExtractActiveLayerDialog = true },
            onApplyHsl = { br, ct, st, hu -> viewModel.applyHslFilter(br, ct, st, hu) },
            onApplyBlur = { r -> viewModel.applyBlurFilter(r) },
            onApplyOutline = { col, th -> viewModel.applyOutlineFilter(col, th) },
            onApplyPixelate = { sz -> viewModel.applyPixelateFilter(sz) },
            onApplyRemoveBg = { tol, soft -> viewModel.applyRemoveBackground(tol, soft) },
            onApplyInvert = { viewModel.applyInvertFilter() },
            onDismiss = { showFiltersDialog = false }
        )
    }

    // Réguas & Simetria
    if (showSymmetryDialog) {
        SymmetrySelectorDialog(
            currentMode = editorState.symmetryMode,
            smartShapesEnabled = editorState.smartShapesEnabled,
            onSelectMode = { viewModel.setSymmetryMode(it) },
            onToggleSmartShapes = { viewModel.setSmartShapesEnabled(it) },
            onDismiss = { showSymmetryDialog = false }
        )
    }

    // Tela (Redimensionar / Girar / Espelhar)
    if (showCanvasDialog) {
        CanvasTransformDialog(
            currentWidth = editorState.canvasWidth,
            currentHeight = editorState.canvasHeight,
            onResize = { w, h, sc -> viewModel.resizeCanvas(w, h, sc) },
            onRotate90 = { cw -> viewModel.rotateEntireCanvas(cw) },
            onFlipAll = { horiz -> viewModel.flipEntireCanvas(horiz) },
            onDismiss = { showCanvasDialog = false }
        )
    }

    // Salvar como
    if (showSaveAsDialog) {
        SaveAsDialog(
            initialName = editorState.projectName,
            backgroundType = editorState.backgroundType,
            onDismiss = { showSaveAsDialog = false },
            onSaveProjectAs = { name -> viewModel.saveProjectAs(name) },
            onExportDocument = { fileName, asJpg -> onSaveAsDocument(fileName, asJpg) }
        )
    }

    // Confirmar exclusão do projeto atual
    if (showDeleteProjectConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteProjectConfirm = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text("Excluir projeto?", fontWeight = FontWeight.Bold) },
            text = { Text("Tem certeza que deseja excluir \"${editorState.projectName}\"? Essa ação não pode ser desfeita.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteProjectConfirm = false
                        viewModel.deleteProject(editorState.projectId)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Excluir") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteProjectConfirm = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun DockPanelContent(
    tab: DockTab,
    editorState: EditorUiState,
    viewModel: NyartViewModel,
    onPickGalleryImage: () -> Unit
) {
    when (tab) {
        DockTab.LAYERS -> LayersPanel(
            layers = editorState.layers,
            activeLayerId = editorState.activeLayerId,
            backgroundType = editorState.backgroundType,
            backgroundColor = editorState.backgroundColor,
            selectedColor = editorState.selectedColor,
            onSelectLayer = { viewModel.selectLayer(it) },
            onAddTransparentLayer = { viewModel.addTransparentLayer() },
            onAddColoredLayer = { viewModel.addColoredLayer(it) },
            onImportPhotoLayer = onPickGalleryImage,
            onDuplicateLayer = { viewModel.duplicateLayer(it) },
            onDeleteLayer = { viewModel.deleteLayer(it) },
            onMoveUp = { viewModel.moveLayerUp(it) },
            onMoveDown = { viewModel.moveLayerDown(it) },
            onToggleVisible = { viewModel.toggleLayerVisibility(it) },
            onToggleLock = { viewModel.toggleLayerLock(it) },
            onToggleAlphaLock = { viewModel.toggleLayerAlphaLock(it) },
            onToggleClipping = { viewModel.toggleLayerClipping(it) },
            onSetBlendMode = { id, m -> viewModel.setLayerBlendMode(id, m) },
            onOpacityChange = { id, op -> viewModel.setLayerOpacity(id, op) },
            onRenameLayer = { id, n -> viewModel.renameLayer(id, n) },
            onFlipLayer = { horiz -> viewModel.flipActiveLayer(horiz) },
            onInvertLayer = { viewModel.applyInvertFilter() },
            onTransformLayer = { viewModel.selectTool(ToolType.TRANSFORM) },
            onMergeDown = { viewModel.mergeLayerDown(it) },
            onFlattenAll = { viewModel.flattenAllLayers() },
            onClearActive = { viewModel.clearActiveLayer() },
            onSetBackground = { t, c -> viewModel.setBackground(t, c) }
        )

        DockTab.BRUSHES -> BrushPickerPanel(
            selectedTool = editorState.selectedTool,
            selectedBrush = editorState.selectedBrush,
            eraserStyle = editorState.eraserStyle,
            selectedColor = editorState.selectedColor,
            brushSize = editorState.brushSize,
            brushOpacity = editorState.brushOpacity,
            eraserSize = editorState.eraserSize,
            eraserOpacity = editorState.eraserOpacity,
            stabilizerLevel = editorState.stabilizerLevel,
            smartShapesEnabled = editorState.smartShapesEnabled,
            onSelectBrush = { viewModel.selectBrush(it) },
            onSelectEraserStyle = { viewModel.selectEraserStyle(it) },
            onBrushSizeChange = { viewModel.setBrushSize(it) },
            onBrushOpacityChange = { viewModel.setBrushOpacity(it) },
            onEraserSizeChange = { viewModel.setEraserSize(it) },
            onEraserOpacityChange = { viewModel.setEraserOpacity(it) },
            onStabilizerChange = { viewModel.setStabilizerLevel(it) },
            onSmartShapesChange = { viewModel.setSmartShapesEnabled(it) }
        )

        DockTab.COLOR -> ColorAndBrushPanel(
            selectedColor = editorState.selectedColor,
            recentColors = editorState.recentColors,
            brushSize = editorState.brushSize,
            brushOpacity = editorState.brushOpacity,
            onColorSelected = { viewModel.selectColor(it) },
            onBrushSizeChange = { viewModel.setBrushSize(it) },
            onBrushOpacityChange = { viewModel.setBrushOpacity(it) }
        )

        DockTab.OPTIONS -> ToolOptionsPanel(
            state = editorState,
            onSelectShape = { viewModel.selectShape(it) },
            onSetShapeFilled = { viewModel.setShapeFilled(it) },
            onUpdateTextConfig = { viewModel.updateTextConfig(it) },
            onSelectSticker = { viewModel.selectSticker(it) },
            onStickerSizeChange = { viewModel.setStickerSize(it) },
            onSetBucketRef = { viewModel.setBucketReferenceMode(it) },
            onSetBucketTolerance = { viewModel.setBucketTolerance(it) },
            onSetMagicWandTolerance = { viewModel.setMagicWandTolerance(it) },
            onInvertSelection = { viewModel.invertSelection() },
            onFillSelection = { viewModel.fillSelection() },
            onEraseSelection = { viewModel.eraseSelection() },
            onClearSelection = { viewModel.clearSelection() },
            onSelectFrame = { viewModel.selectFrame(it) },
            onFrameStrokeChange = { viewModel.setFrameStrokeWidth(it) },
            onFrameMarginChange = { viewModel.setFrameMargin(it) },
            onApplyFrame = { viewModel.applyFrameStamp() },
            onUpdateTransform = { viewModel.updateTransformDraft(it) },
            onApplyTransform = { viewModel.applyTransformDraft() },
            onCancelTransform = { viewModel.cancelTransformDraft() },
            onSetSymmetry = { viewModel.setSymmetryMode(it) },
            onSmartShapesChange = { viewModel.setSmartShapesEnabled(it) },
            onBrushSizeChange = { viewModel.setBrushSize(it) },
            onBrushOpacityChange = { viewModel.setBrushOpacity(it) }
        )
    }
}

@Composable
private fun TopChipButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (highlighted) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        border = if (highlighted) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = Modifier
            .height(48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                icon,
                contentDescription = label,
                tint = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (highlighted) FontWeight.ExtraBold else FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun QuickPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    testTag: String,
    highlight: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (highlight) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .height(40.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}






@Composable
fun EditorScreen(
    editorState: EditorUiState,
    settings: AppSettings, isDarkTheme: Boolean,
    viewModel: NyartViewModel,
    onBackHome: () -> Unit, onOpenSettings: () -> Unit,
    onPickGalleryImage: () -> Unit, onCaptureCameraImage: () -> Unit, onPickReferenceImage: () -> Unit,
    onSaveAsDocument: (String, Boolean) -> Unit, onShareImage: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        EditorScreenContent(editorState, settings, isDarkTheme, viewModel, onBackHome, onOpenSettings, onPickGalleryImage, onCaptureCameraImage, onPickReferenceImage, onSaveAsDocument, onShareImage)
    }
}
