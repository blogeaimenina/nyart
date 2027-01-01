package com.example.ui

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.FormatColorFill
import androidx.compose.material.icons.rounded.InvertColors
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MergeType
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.SubdirectoryArrowRight
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.BackgroundType
import com.example.model.LayerBlendMode
import com.example.model.LayerData
import com.example.model.NyartPalettes
import kotlin.math.roundToInt

/**
 * Painel completo de Camadas estilo ibisPaint:
 * - Miniaturas com xadrez transparente real
 * - Cadeado óbvio (Travada/Livre), Bloqueio Alfa óbvio (α Lock), Recorte/Clipping (↴),
 *   Modos de mistura (Normal, Multiplicar, Tela, Sobrepor, Escurecer, Iluminar),
 *   Opacidade, Reordenar subir/descer, Duplicar, Importar foto, Espelhar H/V,
 *   Inverter cores, Transformar, Limpar, Mesclar, Achatar, Excluir e Fundo (Transparente/Branco/Colorido).
 */
@Composable
fun LayersPanel(
    layers: List<LayerData>,
    activeLayerId: String,
    backgroundType: BackgroundType,
    backgroundColor: Int,
    selectedColor: Int,
    onSelectLayer: (String) -> Unit,
    onAddTransparentLayer: () -> Unit,
    onAddColoredLayer: (Int) -> Unit,
    onImportPhotoLayer: () -> Unit,
    onDuplicateLayer: (String) -> Unit,
    onDeleteLayer: (String) -> Unit,
    onMoveUp: (String) -> Unit,
    onMoveDown: (String) -> Unit,
    onToggleVisible: (String) -> Unit,
    onToggleLock: (String) -> Unit,
    onToggleAlphaLock: (String) -> Unit,
    onToggleClipping: (String) -> Unit,
    onSetBlendMode: (String, LayerBlendMode) -> Unit,
    onOpacityChange: (String, Float) -> Unit,
    onRenameLayer: (String, String) -> Unit,
    onFlipLayer: (Boolean) -> Unit,
    onInvertLayer: () -> Unit,
    onTransformLayer: () -> Unit,
    onMergeDown: (String) -> Unit,
    onFlattenAll: () -> Unit,
    onClearActive: () -> Unit,
    onSetBackground: (BackgroundType, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var renamingLayer by remember { mutableStateOf<LayerData?>(null) }
    var showBgColorDialog by remember { mutableStateOf(false) }
    var showBlendMenu by remember { mutableStateOf(false) }

    val activeLayer = layers.firstOrNull { it.id == activeLayerId }
    val activeIdx = layers.indexOfFirst { it.id == activeLayerId }
    val displayLayers = remember(layers) { layers.reversed() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Cabeçalho + botões principais de adicionar camada / foto
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Layers, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    "Camadas (${layers.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Text(
                text = "Topo ↑",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Botões óbvios para criar camada transparente, colorida ou importar foto
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Button(
                onClick = onAddTransparentLayer,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                modifier = Modifier
                    .weight(1.1f)
                    .height(48.dp)
                    .testTag("add_transparent_layer_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(3.dp))
                Text("Transparente", maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelMedium)
            }
            FilledTonalButton(
                onClick = { onAddColoredLayer(selectedColor) },
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                modifier = Modifier
                    .weight(0.95f)
                    .height(48.dp)
                    .testTag("add_colored_layer_button")
            ) {
                Icon(Icons.Rounded.FormatColorFill, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(3.dp))
                Text("Cor", maxLines = 1, style = MaterialTheme.typography.labelMedium)
            }
            FilledTonalButton(
                onClick = onImportPhotoLayer,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("layers_import_photo_button")
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = "Importar foto como camada", modifier = Modifier.size(19.dp))
            }
        }

        // Controles ÓBVIOS da camada ativa (Travar, Alpha Lock, Clipping, Modo de mistura, Opacidade)
        if (activeLayer != null) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Ativa: ${activeLayer.name}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        // Seletor de Modo de Mistura
                        Box {
                            Surface(
                                onClick = { showBlendMenu = true },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.testTag("layer_blend_mode_button")
                            ) {
                                Text(
                                    text = activeLayer.blendMode.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            DropdownMenu(expanded = showBlendMenu, onDismissRequest = { showBlendMenu = false }) {
                                LayerBlendMode.entries.forEach { mode ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                mode.label,
                                                fontWeight = if (mode == activeLayer.blendMode) FontWeight.ExtraBold else FontWeight.Normal
                                            )
                                        },
                                        onClick = {
                                            onSetBlendMode(activeLayer.id, mode)
                                            showBlendMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // 3 Botões grandes e óbvios: Travar | α Lock | Clipping (Recorte)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = activeLayer.locked,
                            onClick = { onToggleLock(activeLayer.id) },
                            label = { Text(if (activeLayer.locked) "Travada" else "Travar", maxLines = 1, style = MaterialTheme.typography.labelSmall) },
                            leadingIcon = {
                                Icon(
                                    if (activeLayer.locked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            },
                            modifier = Modifier.weight(1f).testTag("active_layer_lock_toggle")
                        )
                        FilterChip(
                            selected = activeLayer.alphaLock,
                            onClick = { onToggleAlphaLock(activeLayer.id) },
                            label = { Text("α Lock", maxLines = 1, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) },
                            modifier = Modifier.weight(1f).testTag("active_layer_alphalock_toggle")
                        )
                        FilterChip(
                            selected = activeLayer.clipping,
                            enabled = activeIdx > 0,
                            onClick = { onToggleClipping(activeLayer.id) },
                            label = { Text("Recorte", maxLines = 1, style = MaterialTheme.typography.labelSmall) },
                            leadingIcon = {
                                Icon(Icons.Rounded.SubdirectoryArrowRight, contentDescription = null, modifier = Modifier.size(15.dp))
                            },
                            modifier = Modifier.weight(1f).testTag("active_layer_clipping_toggle")
                        )
                    }

                    // Opacidade da camada
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Opacidade", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text("${(activeLayer.opacity * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(
                        value = activeLayer.opacity,
                        onValueChange = { onOpacityChange(activeLayer.id, it) },
                        valueRange = 0f..1f,
                        modifier = Modifier.testTag("active_layer_opacity_slider")
                    )

                    // Ações rápidas da camada ativa (rolável horizontalmente com alvos confortáveis)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        LayerMiniAction(Icons.Rounded.ArrowUpward, "Subir") { onMoveUp(activeLayer.id) }
                        LayerMiniAction(Icons.Rounded.ArrowDownward, "Descer") { onMoveDown(activeLayer.id) }
                        LayerMiniAction(Icons.Rounded.ContentCopy, "Duplicar") { onDuplicateLayer(activeLayer.id) }
                        LayerMiniAction(Icons.Rounded.OpenWith, "Mover") { onTransformLayer() }
                        LayerMiniAction(Icons.Rounded.Flip, "Esp. H") { onFlipLayer(true) }
                        LayerMiniAction(Icons.Rounded.Flip, "Esp. V") { onFlipLayer(false) }
                        LayerMiniAction(Icons.Rounded.InvertColors, "Inverter") { onInvertLayer() }
                        LayerMiniAction(Icons.Rounded.MergeType, "Mesclar") { onMergeDown(activeLayer.id) }
                        LayerMiniAction(Icons.Rounded.CleaningServices, "Limpar") { onClearActive() }
                        LayerMiniAction(Icons.Rounded.DeleteOutline, "Excluir") { onDeleteLayer(activeLayer.id) }
                    }
                }
            }
        }

        // Lista de camadas (com miniatura sobre xadrez)
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(displayLayers, key = { it.id }) { layer ->
                val isSelected = layer.id == activeLayerId
                LayerItemCard(
                    layer = layer,
                    isSelected = isSelected,
                    onClick = { onSelectLayer(layer.id) },
                    onToggleVisible = { onToggleVisible(layer.id) },
                    onToggleLock = { onToggleLock(layer.id) },
                    onRename = { renamingLayer = layer },
                        onDelete = { onDeleteLayer(layer.id) }
                )
            }
        }

        // Achatar tudo
        if (layers.size > 1) {
            OutlinedButton(
                onClick = onFlattenAll,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(42.dp).testTag("flatten_layers_button")
            ) {
                Text("Achatar todas as camadas", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
        }

        HorizontalDivider()

        // Fundo da tela: Transparente (xadrez) | Branco | Colorido — sempre óbvio!
        Text("Fundo da tela", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BackgroundMiniOption(
                label = "Transparente",
                selected = backgroundType == BackgroundType.TRANSPARENT,
                isChecker = true,
                fillColor = Color.Transparent,
                onClick = { onSetBackground(BackgroundType.TRANSPARENT, backgroundColor) },
                modifier = Modifier.weight(1f).testTag("layers_bg_transparent")
            )
            BackgroundMiniOption(
                label = "Branco",
                selected = backgroundType == BackgroundType.WHITE,
                isChecker = false,
                fillColor = Color.White,
                onClick = { onSetBackground(BackgroundType.WHITE, AndroidColor.WHITE) },
                modifier = Modifier.weight(1f).testTag("layers_bg_white")
            )
            BackgroundMiniOption(
                label = "Colorido",
                selected = backgroundType == BackgroundType.COLOR,
                isChecker = false,
                fillColor = Color(backgroundColor),
                onClick = { showBgColorDialog = true },
                modifier = Modifier.weight(1f).testTag("layers_bg_color")
            )
        }
    }

    // Diálogo renomear camada
    renamingLayer?.let { target ->
        var text by remember(target.id) { mutableStateOf(target.name) }
        AlertDialog(
            onDismissRequest = { renamingLayer = null },
            shape = RoundedCornerShape(24.dp),
            title = { Text("Renomear camada", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.take(60) },
                    label = { Text("Nome da camada") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = { onRenameLayer(target.id, text); renamingLayer = null }) { Text("Salvar") }
            },
            dismissButton = {
                TextButton(onClick = { renamingLayer = null }) { Text("Cancelar") }
            }
        )
    }

    // Diálogo cor do fundo
    if (showBgColorDialog) {
        AlertDialog(
            onDismissRequest = { showBgColorDialog = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text("Cor do fundo", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    NyartPalettes.cuteSwatches.chunked(6).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            row.forEach { swatch ->
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(Color(swatch))
                                        .border(
                                            if (swatch == backgroundColor && backgroundType == BackgroundType.COLOR) 3.dp else 1.dp,
                                            if (swatch == backgroundColor) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                            CircleShape
                                        )
                                        .clickable {
                                            onSetBackground(BackgroundType.COLOR, swatch)
                                            showBgColorDialog = false
                                        }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBgColorDialog = false }) { Text("Fechar") }
            }
        )
    }
}

@Composable
private fun LayerMiniAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(icon, contentDescription = label, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
    }
}

@Composable
private fun LayerItemCard(
    layer: LayerData,
    isSelected: Boolean,
    onClick: () -> Unit,
    onToggleVisible: () -> Unit,
    onToggleLock: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    // Miniatura leve em memória para evitar travar a lista com bitmaps 2K
    val thumb = remember(layer.id, layer.revision) {
        val src = layer.bitmap
        if (src.isRecycled) null else {
            val scale = minOf(88f / src.width, 88f / src.height, 1f)
            val nw = (src.width * scale).toInt().coerceAtLeast(1)
            val nh = (src.height * scale).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(src, nw, nh, true)
        }
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("layer_card_${layer.id}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (layer.clipping) {
                Icon(
                    Icons.Rounded.SubdirectoryArrowRight,
                    contentDescription = "Recortada na camada de baixo",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }

            // Miniatura sobre xadrez transparente!
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                CheckerboardBackground(modifier = Modifier.fillMaxSize())
                thumb?.let {
                    Image(
                        bitmap = it.asImageBitmap(),
                        contentDescription = "Miniatura da camada ${layer.name}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = layer.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isSelected) {
                        Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.primary) {
                            Text(
                                "ATIVA",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${layer.blendMode.label} • ${(layer.opacity * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    if (layer.alphaLock) {
                        Surface(shape = RoundedCornerShape(5.dp), color = MaterialTheme.colorScheme.tertiaryContainer) {
                            Text("α", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(horizontal = 4.dp))
                        }
                    }
                }
            }

            IconButton(onClick = onRename) {
                Icon(Icons.Rounded.Edit, contentDescription = "Renomear ${layer.name}", modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onToggleLock) {
                Icon(
                    if (layer.locked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                    contentDescription = if (layer.locked) "Destravar ${layer.name}" else "Travar ${layer.name}",
                    tint = if (layer.locked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp)
                )
            }
            IconButton(onClick = onToggleVisible) {
                Icon(
                    if (layer.visible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                    contentDescription = if (layer.visible) "Ocultar ${layer.name}" else "Mostrar ${layer.name}",
                    tint = if (layer.visible) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp)
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Excluir ${layer.name}", tint = Color(0xFFE5487A), modifier = Modifier.size(19.dp))
            }
        }
    }
}

@Composable
private fun BackgroundMiniOption(
    label: String,
    selected: Boolean,
    isChecker: Boolean,
    fillColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            if (selected) 2.dp else 1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier.height(54.dp)
    ) {
        Column(
            modifier = Modifier.padding(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(6.dp))
            ) {
                if (isChecker) CheckerboardBackground(Modifier.fillMaxSize())
                else Box(Modifier.fillMaxSize().background(fillColor))
            }
            Spacer(Modifier.height(2.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium, maxLines = 1)
        }
    }
}
