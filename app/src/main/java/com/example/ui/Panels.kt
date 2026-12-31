package com.example.ui

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MergeType
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.DrawingEngine
import com.example.model.BackgroundType
import com.example.model.CanvasPreset
import com.example.model.LayerData
import com.example.model.NyartPalettes
import com.example.model.ShapeType
import com.example.model.TextFontStyle
import com.example.model.TextStampConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * Painel de Cores (Paleta fofa + Seletor HSV/RGB) + Espessura e Opacidade com prévia ao vivo.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorAndBrushPanel(
    selectedColor: Int,
    brushSize: Float,
    brushOpacity: Float,
    onColorChanged: (Int) -> Unit,
    onBrushSizeChanged: (Float) -> Unit,
    onBrushOpacityChanged: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var modeTab by remember { mutableIntStateOf(0) } // 0 = Paleta, 1 = HSV, 2 = RGB

    val hsv = remember(selectedColor) {
        FloatArray(3).also { AndroidColor.colorToHSV(selectedColor, it) }
    }
    var hue by remember(selectedColor) { mutableFloatStateOf(hsv[0]) }
    var sat by remember(selectedColor) { mutableFloatStateOf(hsv[1]) }
    var value by remember(selectedColor) { mutableFloatStateOf(hsv[2]) }

    val r = AndroidColor.red(selectedColor)
    val g = AndroidColor.green(selectedColor)
    val b = AndroidColor.blue(selectedColor)
    val hexString = remember(selectedColor) {
        String.format("#%02X%02X%02X", r, g, b)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Cabeçalho com prévia do traço e cor atual
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color(selectedColor))
                    .border(2.dp, MaterialTheme.colorScheme.outline, CircleShape)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text("Cor & Pincel", style = MaterialTheme.typography.titleMedium)
                Text(
                    "$hexString • ${brushSize.roundToInt()} px • ${(brushOpacity * 100).roundToInt()}%",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Prévia visual do traço
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Canvas(modifier = Modifier.fillMaxWidth().height(54.dp)) {
                val p = Path().apply {
                    moveTo(28f, size.height * 0.62f)
                    quadraticTo(size.width * 0.35f, size.height * 0.15f, size.width * 0.55f, size.height * 0.55f)
                    quadraticTo(size.width * 0.75f, size.height * 0.88f, size.width - 28f, size.height * 0.35f)
                }
                drawPath(
                    path = p,
                    color = Color(selectedColor).copy(alpha = brushOpacity),
                    style = Stroke(
                        width = brushSize.coerceIn(2f, 44f),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }
        }

        // Sliders de espessura e opacidade
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Espessura", style = MaterialTheme.typography.labelLarge)
                Text("${brushSize.roundToInt()} px", style = MaterialTheme.typography.labelMedium)
            }
            Slider(
                value = brushSize,
                onValueChange = onBrushSizeChanged,
                valueRange = 2f..110f,
                modifier = Modifier.testTag("brush_size_slider")
            )

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Opacidade", style = MaterialTheme.typography.labelLarge)
                Text("${(brushOpacity * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium)
            }
            Slider(
                value = brushOpacity,
                onValueChange = onBrushOpacityChanged,
                valueRange = 0.05f..1f,
                modifier = Modifier.testTag("brush_opacity_slider")
            )
        }

        HorizontalDivider()

        TabRow(selectedTabIndex = modeTab) {
            Tab(selected = modeTab == 0, onClick = { modeTab = 0 }, text = { Text("Paleta") })
            Tab(selected = modeTab == 1, onClick = { modeTab = 1 }, text = { Text("HSV") })
            Tab(selected = modeTab == 2, onClick = { modeTab = 2 }, text = { Text("RGB") })
        }

        when (modeTab) {
            0 -> {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NyartPalettes.cuteSwatches.forEach { swatch ->
                        val selected = swatch == selectedColor
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(swatch))
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    shape = CircleShape
                                )
                                .clickable { onColorChanged(swatch) }
                        )
                    }
                }
            }

            1 -> {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Matiz (${hue.roundToInt()}°)", style = MaterialTheme.typography.labelMedium)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color.Red, Color.Yellow, Color.Green,
                                        Color.Cyan, Color.Blue, Color.Magenta, Color.Red
                                    )
                                )
                            )
                    )
                    Slider(
                        value = hue,
                        onValueChange = {
                            hue = it
                            onColorChanged(AndroidColor.HSVToColor(floatArrayOf(hue, sat, value)))
                        },
                        valueRange = 0f..360f
                    )

                    Text("Saturação (${(sat * 100).roundToInt()}%)", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = sat,
                        onValueChange = {
                            sat = it
                            onColorChanged(AndroidColor.HSVToColor(floatArrayOf(hue, sat, value)))
                        },
                        valueRange = 0f..1f
                    )

                    Text("Brilho (${(value * 100).roundToInt()}%)", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = value,
                        onValueChange = {
                            value = it
                            onColorChanged(AndroidColor.HSVToColor(floatArrayOf(hue, sat, value)))
                        },
                        valueRange = 0f..1f
                    )
                }
            }

            2 -> {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Vermelho (R: $r)", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = r.toFloat(),
                        onValueChange = { onColorChanged(AndroidColor.rgb(it.roundToInt(), g, b)) },
                        valueRange = 0f..255f
                    )
                    Text("Verde (G: $g)", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = g.toFloat(),
                        onValueChange = { onColorChanged(AndroidColor.rgb(r, it.roundToInt(), b)) },
                        valueRange = 0f..255f
                    )
                    Text("Azul (B: $b)", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = b.toFloat(),
                        onValueChange = { onColorChanged(AndroidColor.rgb(r, g, it.roundToInt())) },
                        valueRange = 0f..255f
                    )
                }
            }
        }
    }
}

/**
 * Painel de Camadas completo com miniaturas reais em Bitmap, opacidade,
 * visibilidade, trava, duplicar, reordenar, renomear, mesclar, achatar e fundo.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LayersPanel(
    layers: List<LayerData>,
    activeLayerId: String,
    backgroundType: BackgroundType,
    backgroundColor: Int,
    selectedBrushColor: Int,
    onSelectLayer: (String) -> Unit,
    onAddTransparent: () -> Unit,
    onAddColored: (Int) -> Unit,
    onDeleteLayer: (String) -> Unit,
    onDuplicateLayer: (String) -> Unit,
    onMoveUp: (String) -> Unit,
    onMoveDown: (String) -> Unit,
    onToggleVisible: (String) -> Unit,
    onToggleLock: (String) -> Unit,
    onOpacityChange: (String, Float) -> Unit,
    onRenameLayer: (String, String) -> Unit,
    onMergeDown: (String) -> Unit,
    onFlattenAll: () -> Unit,
    onBackgroundChange: (BackgroundType, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var renamingLayer by remember { mutableStateOf<LayerData?>(null) }
    var renameText by remember { mutableStateOf("") }
    var showFlattenConfirm by remember { mutableStateOf(false) }

    val activeLayer = layers.firstOrNull { it.id == activeLayerId }
    // Exibe topo primeiro (como editores profissionais)
    val reversedLayers = remember(layers) { layers.reversed() }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Cabeçalho e botões de adicionar camada
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.Layers, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Camadas (${layers.size})", style = MaterialTheme.typography.titleMedium)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                OutlinedButton(
                    onClick = onAddTransparent,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("add_transparent_layer_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Vazia", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = { onAddColored(selectedBrushColor) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("add_colored_layer_btn")
                ) {
                    Icon(Icons.Default.Palette, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Cor", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // Opacidade da camada ativa + ações rápidas
        if (activeLayer != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Opacidade: ${activeLayer.name}",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            "${(activeLayer.opacity * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    Slider(
                        value = activeLayer.opacity,
                        onValueChange = { onOpacityChange(activeLayer.id, it) },
                        valueRange = 0f..1f
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        TextButton(onClick = { onMergeDown(activeLayer.id) }) {
                            Icon(Icons.Default.MergeType, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Mesclar abaixo")
                        }
                        TextButton(onClick = { showFlattenConfirm = true }) {
                            Text("Achatar tudo")
                        }
                    }
                }
            }
        }

        // Lista de camadas com miniaturas
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .heightIn(max = 320.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(reversedLayers, key = { _, l -> l.id }) { revIndex, layer ->
                val isSelected = layer.id == activeLayerId
                val originalIndex = layers.size - 1 - revIndex
                val thumbBitmap = remember(layer.id, layer.revision) {
                    val scale = minOf(72f / layer.bitmap.width, 72f / layer.bitmap.height, 1f)
                    val tw = (layer.bitmap.width * scale).roundToInt().coerceAtLeast(1)
                    val th = (layer.bitmap.height * scale).roundToInt().coerceAtLeast(1)
                    Bitmap.createScaledBitmap(layer.bitmap, tw, th, true)
                }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectLayer(layer.id) },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                    ),
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Miniatura sobre fundo xadrez
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFF0EAF2))
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    bitmap = thumbBitmap.asImageBitmap(),
                                    contentDescription = "Miniatura da camada ${layer.name}",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(44.dp)
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = layer.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${(layer.opacity * 100).roundToInt()}%${if (layer.locked) " • Travada" else ""}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            IconButton(onClick = { onToggleVisible(layer.id) }) {
                                Icon(
                                    imageVector = if (layer.visible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                    contentDescription = if (layer.visible) "Ocultar camada" else "Mostrar camada",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(onClick = { onToggleLock(layer.id) }) {
                                Icon(
                                    imageVector = if (layer.locked) Icons.Default.Lock else Icons.Default.LockOpen,
                                    contentDescription = if (layer.locked) "Destravar camada" else "Travar camada",
                                    modifier = Modifier.size(20.dp),
                                    tint = if (layer.locked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Ações de reordenar, renomear, duplicar, excluir
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(
                                onClick = { onMoveUp(layer.id) },
                                enabled = originalIndex < layers.lastIndex
                            ) {
                                Icon(Icons.Default.ArrowUpward, contentDescription = "Subir camada", modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = { onMoveDown(layer.id) },
                                enabled = originalIndex > 0
                            ) {
                                Icon(Icons.Default.ArrowDownward, contentDescription = "Descer camada", modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = {
                                renamingLayer = layer
                                renameText = layer.name
                            }) {
                                Icon(Icons.Default.Edit, contentDescription = "Renomear camada", modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onDuplicateLayer(layer.id) }) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Duplicar camada", modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = { onDeleteLayer(layer.id) },
                                enabled = layers.size > 1
                            ) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "Excluir camada",
                                    modifier = Modifier.size(18.dp),
                                    tint = if (layers.size > 1) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline
                                )
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider()

        // Seletor de Fundo (Branco, Transparente, Colorido)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Fundo da página", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BackgroundType.entries.forEach { bg ->
                    FilterChip(
                        selected = backgroundType == bg,
                        onClick = {
                            val colorToUse = if (bg == BackgroundType.COLOR && backgroundColor == AndroidColor.WHITE) {
                                0xFFFFEEF6.toInt()
                            } else {
                                backgroundColor
                            }
                            onBackgroundChange(bg, colorToUse)
                        },
                        label = { Text(bg.label, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            if (backgroundType == BackgroundType.COLOR) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val bgSwatches = listOf(
                        0xFFFFF4F8.toInt(), 0xFFF3EBFF.toInt(), 0xFFE6FBF4.toInt(),
                        0xFFFFF8E1.toInt(), 0xFFE3F2FD.toInt(), 0xFF211A29.toInt(),
                        selectedBrushColor
                    )
                    bgSwatches.forEach { c ->
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(c))
                                .border(
                                    if (c == backgroundColor) 2.5.dp else 1.dp,
                                    if (c == backgroundColor) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    CircleShape
                                )
                                .clickable { onBackgroundChange(BackgroundType.COLOR, c) }
                        )
                    }
                }
            }
        }
    }

    // Diálogo de renomear camada
    val targetRename = renamingLayer
    if (targetRename != null) {
        AlertDialog(
            onDismissRequest = { renamingLayer = null },
            title = { Text("Renomear camada") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it.take(80) },
                    label = { Text("Nome da camada") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    onRenameLayer(targetRename.id, renameText)
                    renamingLayer = null
                }) { Text("Salvar") }
            },
            dismissButton = {
                TextButton(onClick = { renamingLayer = null }) { Text("Cancelar") }
            }
        )
    }

    if (showFlattenConfirm) {
        AlertDialog(
            onDismissRequest = { showFlattenConfirm = false },
            title = { Text("Achatar todas as camadas?") },
            text = { Text("Todas as camadas visíveis serão combinadas em uma única camada (você pode desfazer depois).") },
            confirmButton = {
                Button(onClick = {
                    onFlattenAll()
                    showFlattenConfirm = false
                }) { Text("Achatar") }
            },
            dismissButton = {
                TextButton(onClick = { showFlattenConfirm = false }) { Text("Cancelar") }
            }
        )
    }
}

/**
 * Painel de opções de Formas, Texto e Adesivos.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShapeOptionsPanel(
    selectedShape: ShapeType,
    filled: Boolean,
    onSelectShape: (ShapeType) -> Unit,
    onFilledChange: (Boolean) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Formas (arraste na tela para desenhar)", style = MaterialTheme.typography.titleMedium)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ShapeType.entries.forEach { shape ->
                FilterChip(
                    selected = selectedShape == shape,
                    onClick = { onSelectShape(shape) },
                    label = { Text(shape.label) }
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Preencher forma (ou só contorno)", style = MaterialTheme.typography.bodyLarge)
            Switch(checked = filled, onCheckedChange = onFilledChange)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TextOptionsPanel(
    config: TextStampConfig,
    onUpdate: ((TextStampConfig) -> TextStampConfig) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Texto (toque na tela para posicionar)", style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = config.text,
            onValueChange = { txt -> onUpdate { it.copy(text = txt) } },
            label = { Text("Digite seu texto") },
            modifier = Modifier.fillMaxWidth().testTag("text_tool_input")
        )
        Text("Fonte do sistema", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextFontStyle.entries.forEach { style ->
                FilterChip(
                    selected = config.fontStyle == style,
                    onClick = { onUpdate { it.copy(fontStyle = style) } },
                    label = { Text(style.label) }
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = config.bold,
                onClick = { onUpdate { it.copy(bold = !it.bold) } },
                label = { Text("Negrito") },
                leadingIcon = { Icon(Icons.Default.FormatBold, contentDescription = null, modifier = Modifier.size(18.dp)) }
            )
            FilterChip(
                selected = config.italic,
                onClick = { onUpdate { it.copy(italic = !it.italic) } },
                label = { Text("Itálico") },
                leadingIcon = { Icon(Icons.Default.FormatItalic, contentDescription = null, modifier = Modifier.size(18.dp)) }
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Tamanho da fonte", style = MaterialTheme.typography.labelLarge)
            Text("${config.sizeSp.roundToInt()} px", style = MaterialTheme.typography.labelMedium)
        }
        Slider(
            value = config.sizeSp,
            onValueChange = { v -> onUpdate { it.copy(sizeSp = v) } },
            valueRange = 20f..200f
        )
    }
}

@Composable
fun StickerPickerPanel(
    selectedSticker: String,
    stickerSize: Float,
    onSelectSticker: (String) -> Unit,
    onSizeChange: (Float) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Adesivos & Emojis (toque na tela para carimbar)", style = MaterialTheme.typography.titleMedium)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Tamanho do adesivo", style = MaterialTheme.typography.labelLarge)
            Text("${stickerSize.roundToInt()} px", style = MaterialTheme.typography.labelMedium)
        }
        Slider(
            value = stickerSize,
            onValueChange = onSizeChange,
            valueRange = 36f..240f
        )
        LazyVerticalGrid(
            columns = GridCells.Adaptive(56.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 260.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(NyartPalettes.stickers) { emoji ->
                val isSelected = emoji == selectedSticker
                Surface(
                    onClick = { onSelectSticker(emoji) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = if (isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
                ) {
                    Box(
                        modifier = Modifier.size(52.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(emoji, fontSize = 26.sp)
                    }
                }
            }
        }
    }
}

/**
 * Diálogo de Novo Projeto com todos os 6 tamanhos de tela obrigatórios + fundo.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewProjectDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, preset: CanvasPreset, bgType: BackgroundType, bgColor: Int) -> Unit
) {
    var name by remember { mutableStateOf("Meu Desenho") }
    var preset by remember { mutableStateOf(CanvasPreset.SQUARE_1080) }
    var bgType by remember { mutableStateOf(BackgroundType.WHITE) }
    var bgColor by remember { mutableIntStateOf(0xFFFFEEF6.toInt()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Novo projeto") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(100) },
                    label = { Text("Nome do projeto") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_project_name_input")
                )

                Text("Tamanho da tela", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CanvasPreset.entries.forEach { p ->
                        FilterChip(
                            selected = preset == p,
                            onClick = { preset = p },
                            label = {
                                Column {
                                    Text(p.label, style = MaterialTheme.typography.labelMedium)
                                    Text(p.subtitle, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        )
                    }
                }

                Text("Fundo inicial", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BackgroundType.entries.forEach { bg ->
                        FilterChip(
                            selected = bgType == bg,
                            onClick = { bgType = bg },
                            label = { Text(bg.label) }
                        )
                    }
                }

                if (bgType == BackgroundType.COLOR) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            0xFFFFEEF6.toInt(),
                            0xFFF2EAFF.toInt(),
                            0xFFE4FAF3.toInt(),
                            0xFFFFF7DC.toInt(),
                            0xFF201929.toInt()
                        ).forEach { c ->
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color(c))
                                    .border(
                                        if (c == bgColor) 3.dp else 1.dp,
                                        if (c == bgColor) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                        CircleShape
                                    )
                                    .clickable { bgColor = c }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(name, preset, bgType, bgColor) },
                modifier = Modifier.testTag("confirm_create_project_btn")
            ) {
                Text("Criar tela")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

/**
 * Diálogo interativo "Tirar fundo" com prévia ao vivo e tolerância ajustável.
 */
@Composable
fun RemoveBackgroundDialog(
    sourceBitmap: Bitmap?,
    onDismiss: () -> Unit,
    onApply: (tolerance: Int, softEdge: Boolean) -> Unit
) {
    var tolerance by remember { mutableFloatStateOf(36f) }
    var softEdge by remember { mutableStateOf(true) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val smallSource = remember(sourceBitmap) {
        if (sourceBitmap == null) null
        else {
            val scale = minOf(320f / sourceBitmap.width, 320f / sourceBitmap.height, 1f)
            Bitmap.createScaledBitmap(
                sourceBitmap,
                (sourceBitmap.width * scale).roundToInt().coerceAtLeast(1),
                (sourceBitmap.height * scale).roundToInt().coerceAtLeast(1),
                true
            )
        }
    }

    LaunchedEffect(smallSource, tolerance.roundToInt(), softEdge) {
        if (smallSource != null) {
            previewBitmap = withContext(Dispatchers.Default) {
                DrawingEngine.removeBackgroundFromBorders(smallSource, tolerance.roundToInt(), softEdge)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tirar fundo") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Remove o fundo a partir das bordas da camada atual, gerando transparência real.",
                    style = MaterialTheme.typography.bodySmall
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFFE7DCE9))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = previewBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Prévia sem fundo",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxWidth().height(166.dp)
                        )
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Tolerância de cor", style = MaterialTheme.typography.labelLarge)
                    Text("${tolerance.roundToInt()}", style = MaterialTheme.typography.labelMedium)
                }
                Slider(value = tolerance, onValueChange = { tolerance = it }, valueRange = 8f..120f)
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Suavizar bordas", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = softEdge, onCheckedChange = { softEdge = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onApply(tolerance.roundToInt(), softEdge) },
                modifier = Modifier.testTag("confirm_remove_bg_btn")
            ) {
                Text("Aplicar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

/**
 * Diálogo interativo "Extrair linha" (Lineart) com limiar de luminância,
 * suavização, prévia e opção de criar camada de pintura abaixo automaticamente.
 */
@Composable
fun ExtractLineartDialog(
    sourceBitmap: Bitmap?,
    onDismiss: () -> Unit,
    onApply: (threshold: Int, smooth: Boolean, createPaintLayerBelow: Boolean) -> Unit
) {
    var threshold by remember { mutableFloatStateOf(155f) }
    var smooth by remember { mutableStateOf(true) }
    var createPaintBelow by remember { mutableStateOf(true) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val smallSource = remember(sourceBitmap) {
        if (sourceBitmap == null) null
        else {
            val scale = minOf(320f / sourceBitmap.width, 320f / sourceBitmap.height, 1f)
            Bitmap.createScaledBitmap(
                sourceBitmap,
                (sourceBitmap.width * scale).roundToInt().coerceAtLeast(1),
                (sourceBitmap.height * scale).roundToInt().coerceAtLeast(1),
                true
            )
        }
    }

    LaunchedEffect(smallSource, threshold.roundToInt(), smooth) {
        if (smallSource != null) {
            previewBitmap = withContext(Dispatchers.Default) {
                DrawingEngine.extractLineart(smallSource, threshold.roundToInt(), smooth)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Extrair linha (Lineart)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Extrai os traços escuros para uma nova camada transparente no topo, permitindo pintar por baixo sem cobrir as linhas!",
                    style = MaterialTheme.typography.bodySmall
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White)
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = previewBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Prévia da linha extraída",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxWidth().height(166.dp)
                        )
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Limiar de luminância", style = MaterialTheme.typography.labelLarge)
                    Text("${threshold.roundToInt()}", style = MaterialTheme.typography.labelMedium)
                }
                Slider(value = threshold, onValueChange = { threshold = it }, valueRange = 40f..230f)
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Suavizar ruído da foto", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = smooth, onCheckedChange = { smooth = it })
                }
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Criar camada de pintura abaixo",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(checked = createPaintBelow, onCheckedChange = { createPaintBelow = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onApply(threshold.roundToInt(), smooth, createPaintBelow) },
                modifier = Modifier.testTag("confirm_extract_lineart_btn")
            ) {
                Text("Extrair")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
