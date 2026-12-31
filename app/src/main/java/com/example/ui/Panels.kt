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
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.filled.BorderColor
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatColorFill
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MergeType
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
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
import com.example.model.ToolType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Fundo xadrez cinza/branco para representar transparência real em miniaturas, cartões e prévias.
 */
@Composable
fun CheckerboardBackground(
    modifier: Modifier = Modifier,
    tileSizeDp: Dp = 7.dp
) {
    Canvas(modifier = modifier) {
        val step = tileSizeDp.toPx().coerceAtLeast(4f)
        val light = Color(0xFFFFFFFF)
        val dark = Color(0xFFCDC5D4)
        var row = 0
        var y = 0f
        while (y < size.height) {
            var col = 0
            var x = 0f
            while (x < size.width) {
                drawRect(
                    color = if ((row + col) % 2 == 0) light else dark,
                    topLeft = Offset(x, y),
                    size = Size(
                        width = minOf(step, size.width - x),
                        height = minOf(step, size.height - y)
                    )
                )
                x += step
                col++
            }
            y += step
            row++
        }
    }
}

/**
 * Seletor visual grande e claro para o fundo da página:
 * Transparente (xadrez), Branco ou Colorido (com escolha de cor).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BackgroundModeSelector(
    backgroundType: BackgroundType,
    backgroundColor: Int,
    selectedBrushColor: Int,
    onBackgroundChange: (BackgroundType, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val orderedModes = listOf(
        BackgroundType.TRANSPARENT,
        BackgroundType.WHITE,
        BackgroundType.COLOR
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            orderedModes.forEach { bg ->
                val isSelected = backgroundType == bg
                val effectiveColor = if (backgroundColor == AndroidColor.WHITE) 0xFFFFEEF6.toInt() else backgroundColor

                Surface(
                    onClick = {
                        val colorToUse = if (bg == BackgroundType.COLOR) effectiveColor else backgroundColor
                        onBackgroundChange(bg, colorToUse)
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    border = BorderStroke(
                        width = if (isSelected) 2.5.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("bg_option_${bg.name.lowercase()}")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Miniatura visual do tipo de fundo
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                        ) {
                            when (bg) {
                                BackgroundType.TRANSPARENT -> {
                                    CheckerboardBackground(
                                        modifier = Modifier.fillMaxSize(),
                                        tileSizeDp = 6.dp
                                    )
                                }
                                BackgroundType.WHITE -> {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color.White)
                                    )
                                }
                                BackgroundType.COLOR -> {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color(effectiveColor))
                                    )
                                }
                            }
                        }

                        Text(
                            text = bg.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        if (backgroundType == BackgroundType.TRANSPARENT) {
            Text(
                text = "Fundo xadrez: transparência real preservada ao exportar ou compartilhar PNG.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (backgroundType == BackgroundType.COLOR) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val bgSwatches = listOf(
                    0xFFFFEEF6.toInt(),
                    0xFFF2EAFF.toInt(),
                    0xFFE4FAF3.toInt(),
                    0xFFFFF8E1.toInt(),
                    0xFFE3F2FD.toInt(),
                    0xFF211A29.toInt(),
                    selectedBrushColor
                ).distinct()
                bgSwatches.forEach { c ->
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(c))
                            .border(
                                if (c == backgroundColor) 3.dp else 1.dp,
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

/**
 * Miniatura desenhada de verdade para cada forma geométrica/fofa.
 */
@Composable
fun ShapeThumbnailCanvas(
    shape: ShapeType,
    filled: Boolean,
    tintColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val pad = size.minDimension * 0.14f
        val left = pad
        val top = pad
        val right = size.width - pad
        val bottom = size.height - pad
        val w = right - left
        val h = bottom - top
        val cx = size.width / 2f
        val cy = size.height / 2f
        val stroke = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val drawStyle = if (filled) Fill else stroke

        when (shape) {
            ShapeType.LINE -> {
                drawLine(
                    color = tintColor,
                    start = Offset(left, bottom),
                    end = Offset(right, top),
                    strokeWidth = 3.6.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            ShapeType.RECTANGLE -> {
                drawRect(
                    color = tintColor,
                    topLeft = Offset(left, top + h * 0.08f),
                    size = Size(w, h * 0.84f),
                    style = drawStyle
                )
            }

            ShapeType.CIRCLE -> {
                drawCircle(
                    color = tintColor,
                    radius = minOf(w, h) / 2f,
                    center = Offset(cx, cy),
                    style = drawStyle
                )
            }

            ShapeType.TRIANGLE -> {
                val p = Path().apply {
                    moveTo(cx, top)
                    lineTo(right, bottom)
                    lineTo(left, bottom)
                    close()
                }
                drawPath(path = p, color = tintColor, style = drawStyle)
            }

            ShapeType.STAR -> {
                val outerR = minOf(w, h) / 2f
                val innerR = outerR * 0.44f
                val p = Path()
                for (i in 0 until 10) {
                    val r = if (i % 2 == 0) outerR else innerR
                    val angle = -PI / 2.0 + i * PI / 5.0
                    val px = cx + (cos(angle) * r).toFloat()
                    val py = cy + (sin(angle) * r).toFloat()
                    if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
                }
                p.close()
                drawPath(path = p, color = tintColor, style = drawStyle)
            }

            ShapeType.HEART -> {
                val p = Path().apply {
                    val topCurveY = top + h * 0.30f
                    moveTo(cx, bottom)
                    cubicTo(
                        left - w * 0.10f, top + h * 0.62f,
                        left, top - h * 0.05f,
                        cx, topCurveY
                    )
                    cubicTo(
                        right, top - h * 0.05f,
                        right + w * 0.10f, top + h * 0.62f,
                        cx, bottom
                    )
                    close()
                }
                drawPath(path = p, color = tintColor, style = drawStyle)
            }
        }
    }
}

/**
 * Ícone correspondente a cada ferramenta de desenho (reutilizado na barra e no seletor rápido).
 */
fun toolIconVector(tool: ToolType): ImageVector = when (tool) {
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

/**
 * Grade de ferramentas rápida (aberta ao tocar no nome da ferramenta na barra inferior).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ToolsPickerPanel(
    selectedTool: ToolType,
    onSelectTool: (ToolType) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Escolher ferramenta", style = MaterialTheme.typography.titleMedium)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ToolType.entries.forEach { tool ->
                val selected = tool == selectedTool
                Surface(
                    onClick = { onSelectTool(tool) },
                    shape = RoundedCornerShape(16.dp),
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.testTag("picker_tool_${tool.name.lowercase()}")
                ) {
                    Column(
                        modifier = Modifier
                            .width(92.dp)
                            .padding(vertical = 10.dp, horizontal = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = toolIconVector(tool),
                            contentDescription = tool.label,
                            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = tool.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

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

    LazyColumn(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Cabeçalho + botões grandes e claros de adicionar camada
        item(key = "layers_header") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Layers, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        "Camadas (${layers.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                FilledTonalButton(
                    onClick = onAddTransparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_transparent_layer_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Nova camada transparente", style = MaterialTheme.typography.labelLarge)
                }

                OutlinedButton(
                    onClick = { onAddColored(selectedBrushColor) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_colored_layer_btn")
                ) {
                    Icon(Icons.Default.Palette, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Nova camada colorida", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // Opacidade da camada ativa + mesclar / achatar
        if (activeLayer != null) {
            item(key = "active_layer_controls") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Opacidade: ${activeLayer.name}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                "${(activeLayer.opacity * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Slider(
                            value = activeLayer.opacity,
                            onValueChange = { onOpacityChange(activeLayer.id, it) },
                            valueRange = 0f..1f,
                            modifier = Modifier.testTag("layer_opacity_slider")
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            TextButton(
                                onClick = { onMergeDown(activeLayer.id) },
                                modifier = Modifier.testTag("merge_down_btn")
                            ) {
                                Icon(Icons.Default.MergeType, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Mesclar abaixo")
                            }
                            TextButton(
                                onClick = { showFlattenConfirm = true },
                                modifier = Modifier.testTag("flatten_all_btn")
                            ) {
                                Text("Achatar tudo")
                            }
                        }
                    }
                }
            }
        }

        // Lista de camadas com miniaturas sobre fundo xadrez real
        itemsIndexed(reversedLayers, key = { _, l -> l.id }) { revIndex, layer ->
            val isSelected = layer.id == activeLayerId
            val originalIndex = layers.size - 1 - revIndex
            val thumbBitmap = remember(layer.id, layer.revision) {
                val scale = minOf(84f / layer.bitmap.width, 84f / layer.bitmap.height, 1f)
                val tw = (layer.bitmap.width * scale).roundToInt().coerceAtLeast(1)
                val th = (layer.bitmap.height * scale).roundToInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(layer.bitmap, tw, th, true)
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectLayer(layer.id) }
                    .testTag("layer_card_${layer.id}"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    }
                ),
                border = BorderStroke(
                    width = if (isSelected) 2.5.dp else 1.dp,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                )
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Miniatura sobre fundo xadrez real (mostra transparência!)
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            CheckerboardBackground(
                                modifier = Modifier.fillMaxSize(),
                                tileSizeDp = 6.dp
                            )
                            Image(
                                bitmap = thumbBitmap.asImageBitmap(),
                                contentDescription = "Miniatura da camada ${layer.name}",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(48.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = layer.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (isSelected) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.primary
                                    ) {
                                        Text(
                                            text = "ATIVA",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            fontSize = 9.sp,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "${(layer.opacity * 100).roundToInt()}%${if (layer.locked) " • Travada" else ""}${if (!layer.visible) " • Oculta" else ""}",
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

        // Seletor visual de Fundo (Transparente com xadrez, Branco, Colorido)
        item(key = "background_section") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text(
                    "Fundo",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                BackgroundModeSelector(
                    backgroundType = backgroundType,
                    backgroundColor = backgroundColor,
                    selectedBrushColor = selectedBrushColor,
                    onBackgroundChange = onBackgroundChange
                )
                Spacer(Modifier.height(8.dp))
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
    previewColor: Int,
    onSelectShape: (ShapeType) -> Unit,
    onFilledChange: (Boolean) -> Unit
) {
    val shapeTint = remember(previewColor) {
        val c = Color(previewColor)
        c
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Formas (arraste na tela para desenhar)", style = MaterialTheme.typography.titleMedium)

        // Grade visual 3x2 com miniaturas desenhadas de verdade para cada forma
        val rows = remember { ShapeType.entries.chunked(3) }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            rows.forEach { rowShapes ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowShapes.forEach { shape ->
                        val isSelected = selectedShape == shape
                        val drawColor = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else if (previewColor == AndroidColor.WHITE) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            shapeTint
                        }
                        Surface(
                            onClick = { onSelectShape(shape) },
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            },
                            border = BorderStroke(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("shape_thumb_${shape.name.lowercase()}")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp, horizontal = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ShapeThumbnailCanvas(
                                    shape = shape,
                                    filled = filled,
                                    tintColor = drawColor,
                                    modifier = Modifier.size(40.dp)
                                )
                                Text(
                                    text = shape.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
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
                BackgroundModeSelector(
                    backgroundType = bgType,
                    backgroundColor = bgColor,
                    selectedBrushColor = 0xFFE04C8A.toInt(),
                    onBackgroundChange = { newType, newColor ->
                        bgType = newType
                        bgColor = newColor
                    }
                )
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
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    CheckerboardBackground(
                        modifier = Modifier.fillMaxSize(),
                        tileSizeDp = 8.dp
                    )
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
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    CheckerboardBackground(
                        modifier = Modifier.fillMaxSize(),
                        tileSizeDp = 8.dp
                    )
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
