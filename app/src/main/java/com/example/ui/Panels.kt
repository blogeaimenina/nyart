package com.example.ui

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixNormal
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BackgroundType
import com.example.model.BrushStyle
import com.example.model.BucketReferenceMode
import com.example.model.CanvasPreset
import com.example.model.EraserStyle
import com.example.model.FrameStyle
import com.example.model.NyartPalettes
import com.example.model.ShapeType
import com.example.model.SymmetryMode
import com.example.model.TextFontStyle
import com.example.model.TextStampConfig
import com.example.model.ToolType
import com.example.model.TransformDraft
import com.example.viewmodel.EditorUiState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

// ==================== PINCÉIS & BORRACHA COM MINIATURA REAL DO TRAÇO ====================

@Composable
fun BrushPickerPanel(
    selectedTool: ToolType,
    selectedBrush: BrushStyle,
    eraserStyle: EraserStyle,
    selectedColor: Int,
    brushSize: Float,
    brushOpacity: Float,
    eraserSize: Float,
    eraserOpacity: Float,
    stabilizerLevel: Int,
    smartShapesEnabled: Boolean,
    onSelectBrush: (BrushStyle) -> Unit,
    onSelectEraserStyle: (EraserStyle) -> Unit,
    onBrushSizeChange: (Float) -> Unit,
    onBrushOpacityChange: (Float) -> Unit,
    onEraserSizeChange: (Float) -> Unit,
    onEraserOpacityChange: (Float) -> Unit,
    onStabilizerChange: (Int) -> Unit,
    onSmartShapesChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val isEraser = selectedTool == ToolType.ERASER
    val previewInk = Color(selectedColor)
    var selectedPresetName by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = if (isEraser) "Borracha & Ajustes" else "Pincéis (prévia do traço)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )

        // Controles sempre visíveis: Espessura, Opacidade, Estabilizador e Formas Inteligentes
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (isEraser) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Tamanho da borracha", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text("${eraserSize.roundToInt()} px", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(value = eraserSize, onValueChange = onEraserSizeChange, valueRange = 4f..160f)

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Opacidade da borracha", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text("${(eraserOpacity * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(value = eraserOpacity, onValueChange = onEraserOpacityChange, valueRange = 0.05f..1f)
                } else {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Espessura do traço", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text("${brushSize.roundToInt()} px", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(value = brushSize, onValueChange = onBrushSizeChange, valueRange = 2f..140f, modifier = Modifier.testTag("brush_size_slider"))

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Opacidade / Transparência", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text("${(brushOpacity * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(value = brushOpacity, onValueChange = onBrushOpacityChange, valueRange = 0.05f..1f, modifier = Modifier.testTag("brush_opacity_slider"))
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Estabilizador de traço", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Text("$stabilizerLevel / 10", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.secondary)
                }
                Slider(
                    value = stabilizerLevel.toFloat(),
                    onValueChange = { onStabilizerChange(it.roundToInt()) },
                    valueRange = 0f..10f,
                    steps = 9,
                    modifier = Modifier.testTag("stabilizer_slider")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Formas inteligentes", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text("Segure o traço para virar linha/círculo/retângulo", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = smartShapesEnabled,
                        onCheckedChange = onSmartShapesChange,
                        modifier = Modifier.testTag("smart_shapes_switch")
                    )
                }
            }
        }

        // Lista de Borrachas (Dura / Suave)
        Text("Borrachas", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            EraserStyle.entries.forEach { style ->
                val active = isEraser && eraserStyle == style
                Surface(
                    onClick = { onSelectEraserStyle(style) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        if (active) 2.dp else 1.dp,
                        if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.weight(1f).testTag("eraser_style_${style.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.AutoFixNormal, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                        Text(style.label.removePrefix("Borracha ").replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

                Text("Tipos de caneta", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        brushPresetsUi.groupBy { it.category }.forEach { (category, items) ->
            Text(category, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 10.dp, bottom = 2.dp))
            items.forEach { preset ->
                val isActive = selectedPresetName == preset.name && selectedBrush == preset.style
                Surface(
                    onClick = { selectedPresetName = preset.name; onSelectBrush(preset.style); onBrushSizeChange(preset.size); onBrushOpacityChange(preset.opacity) },
                    shape = RoundedCornerShape(16.dp),
                    color = if (isActive) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = if (isActive) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(preset.name, style = MaterialTheme.typography.bodyMedium, fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.weight(1f))
                            Text("${preset.size.roundToInt()}px • ${(preset.opacity * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        BrushStrokeThumbnail(brushStyle = preset.style, color = previewInk.copy(alpha = preset.opacity), modifier = Modifier.fillMaxWidth().height(34.dp))
                    }
                }
            }
        }
    }
}

/**
 * Desenha uma miniatura REAL do traço característico de cada um dos 12 pincéis.
 */
@Composable
fun BrushStrokeThumbnail(
    brushStyle: BrushStyle,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val padX = 14f
        val steps = 36
        fun wavePt(t: Float): Offset {
            val x = padX + (w - padX * 2f) * t
            val y = h * 0.5f + sin(t * 2.0 * PI).toFloat() * (h * 0.28f)
            return Offset(x, y)
        }
        val rng = Random(brushStyle.ordinal * 91 + 7)
        when (brushStyle) {
            BrushStyle.DIP_PEN -> {
                for (i in 0 until steps) {
                    val t0 = i / steps.toFloat()
                    val t1 = (i + 1) / steps.toFloat()
                    val taper = sin(t0 * PI).toFloat().coerceIn(0.2f, 1f)
                    drawLine(color, wavePt(t0), wavePt(t1), strokeWidth = 2f + 7f * taper, cap = StrokeCap.Round)
                }
            }
            BrushStyle.DIGITAL_PEN -> {
                val p = Path().apply {
                    val s = wavePt(0f); moveTo(s.x, s.y)
                    for (i in 1..steps) { val pt = wavePt(i / steps.toFloat()); lineTo(pt.x, pt.y) }
                }
                drawPath(p, color, style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            BrushStyle.PENCIL -> {
                for (i in 0..steps * 3) {
                    val t = i / (steps * 3f)
                    val pt = wavePt(t)
                    repeat(3) {
                        val ox = (rng.nextFloat() - 0.5f) * 5.5f
                        val oy = (rng.nextFloat() - 0.5f) * 5.5f
                        drawCircle(color.copy(alpha = 0.45f), radius = 1.4f, center = Offset(pt.x + ox, pt.y + oy))
                    }
                }
            }
            BrushStyle.SOFT_BRUSH -> {
                for (i in 0..steps) {
                    val pt = wavePt(i / steps.toFloat())
                    drawCircle(color.copy(alpha = 0.14f), radius = 11f, center = pt)
                    drawCircle(color.copy(alpha = 0.28f), radius = 7f, center = pt)
                    drawCircle(color.copy(alpha = 0.45f), radius = 4f, center = pt)
                }
            }
            BrushStyle.OIL_BRUSH -> {
                val offsets = floatArrayOf(-4f, -1.5f, 1.5f, 4f)
                offsets.forEachIndexed { idx, oy ->
                    val p = Path().apply {
                        val s = wavePt(0f); moveTo(s.x, s.y + oy)
                        for (i in 1..steps) { val pt = wavePt(i / steps.toFloat()); lineTo(pt.x, pt.y + oy) }
                    }
                    drawPath(p, color.copy(alpha = if (idx % 2 == 0) 0.72f else 0.92f), style = Stroke(width = 2.6f, cap = StrokeCap.Round))
                }
            }
            BrushStyle.CHARCOAL -> {
                for (i in 0..steps * 2) {
                    val pt = wavePt(i / (steps * 2f))
                    repeat(5) {
                        val ox = (rng.nextFloat() - 0.5f) * 11f
                        val oy = (rng.nextFloat() - 0.5f) * 11f
                        drawCircle(color.copy(alpha = 0.28f + rng.nextFloat() * 0.4f), radius = 1.2f + rng.nextFloat() * 2.2f, center = Offset(pt.x + ox, pt.y + oy))
                    }
                }
            }
            BrushStyle.CHALK -> {
                for (i in 0..steps * 2) {
                    val pt = wavePt(i / (steps * 2f))
                    repeat(4) {
                        val ox = (rng.nextFloat() - 0.5f) * 12f
                        val oy = (rng.nextFloat() - 0.5f) * 8f
                        drawRect(color.copy(alpha = 0.35f), topLeft = Offset(pt.x + ox, pt.y + oy), size = Size(3f, 2.2f))
                    }
                }
            }
            BrushStyle.MARKER -> {
                val p = Path().apply {
                    val s = wavePt(0f); moveTo(s.x, s.y)
                    for (i in 1..steps) { val pt = wavePt(i / steps.toFloat()); lineTo(pt.x, pt.y) }
                }
                drawPath(p, color.copy(alpha = 0.52f), style = Stroke(width = 13f, cap = StrokeCap.Butt, join = StrokeJoin.Miter))
            }
            BrushStyle.AIRBRUSH -> {
                for (i in 0..steps) {
                    val pt = wavePt(i / steps.toFloat())
                    repeat(7) {
                        val ang = rng.nextFloat() * 2f * PI.toFloat()
                        val rad = rng.nextFloat() * 12f
                        drawCircle(color.copy(alpha = 0.28f), radius = 1.3f, center = Offset(pt.x + cos(ang) * rad, pt.y + sin(ang) * rad))
                    }
                }
            }
            BrushStyle.STAMP_HEART -> {
                for (i in 0..5) {
                    val pt = wavePt(i / 5f)
                    drawMiniShape(ShapeType.HEART, pt, 7f, color, filled = true)
                }
            }
            BrushStyle.STAMP_STAR -> {
                for (i in 0..5) {
                    val pt = wavePt(i / 5f)
                    drawMiniShape(ShapeType.STAR, pt, 7.5f, color, filled = true)
                }
            }
            BrushStyle.STAMP_FLOWER -> {
                for (i in 0..5) {
                    val pt = wavePt(i / 5f)
                    for (k in 0 until 5) {
                        val a = 2.0 * PI * k / 5.0
                        drawCircle(color.copy(alpha = 0.85f), radius = 3.2f, center = Offset(pt.x + (cos(a) * 4.5f).toFloat(), pt.y + (sin(a) * 4.5f).toFloat()))
                    }
                    drawCircle(Color(0xFFFFE082), radius = 2.4f, center = pt)
                }
            }
        }
    }
}

// ==================== PAINEL DE COR (COR ATUAL + RECENTES + PALETA/HSV/RGB) ====================

@Composable
fun ColorAndBrushPanel(
    selectedColor: Int,
    recentColors: List<Int>,
    brushSize: Float,
    brushOpacity: Float,
    onColorSelected: (Int) -> Unit,
    onBrushSizeChange: (Float) -> Unit,
    onBrushOpacityChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var modeTab by remember { mutableIntStateOf(0) } // 0 = Paleta, 1 = HSV, 2 = RGB
    val hsv = remember(selectedColor) {
        FloatArray(3).also { AndroidColor.colorToHSV(selectedColor, it) }
    }
    var hue by remember(selectedColor) { mutableFloatStateOf(hsv[0]) }
    var sat by remember(selectedColor) { mutableFloatStateOf(hsv[1]) }
    var value by remember(selectedColor) { mutableFloatStateOf(hsv[2]) }
    var r by remember(selectedColor) { mutableIntStateOf(AndroidColor.red(selectedColor)) }
    var g by remember(selectedColor) { mutableIntStateOf(AndroidColor.green(selectedColor)) }
    var b by remember(selectedColor) { mutableIntStateOf(AndroidColor.blue(selectedColor)) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Cor atual grande + código hex
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(selectedColor))
                    .border(2.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
            )
            Column(Modifier.weight(1f)) {
                Text("Cor atual", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                Text(
                    text = String.format("#%06X • Opacidade ${(brushOpacity * 100).roundToInt()}%%", 0xFFFFFF and selectedColor),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Cores recentes
        if (recentColors.isNotEmpty()) {
            Text("Cores recentes", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                recentColors.forEach { swatch ->
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(swatch))
                            .border(
                                if (swatch == selectedColor) 3.dp else 1.dp,
                                if (swatch == selectedColor) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                CircleShape
                            )
                            .clickable { onColorSelected(swatch) }
                    )
                }
            }
        }

        // Abas Paleta / HSV / RGB
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Paleta", "HSV", "RGB").forEachIndexed { idx, label ->
                FilterChip(
                    selected = modeTab == idx,
                    onClick = { modeTab = idx },
                    label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        when (modeTab) {
            0 -> {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    NyartPalettes.cuteSwatches.chunked(6).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            row.forEach { swatch ->
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(Color(swatch))
                                        .border(
                                            if (swatch == selectedColor) 3.dp else 1.dp,
                                            if (swatch == selectedColor) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                            CircleShape
                                        )
                                        .clickable { onColorSelected(swatch) }
                                )
                            }
                        }
                    }
                }
            }
            1 -> {
                Text("Matiz: ${hue.roundToInt()}°", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Slider(value = hue, onValueChange = { hue = it; onColorSelected(AndroidColor.HSVToColor(floatArrayOf(hue, sat, value))) }, valueRange = 0f..360f)
                Text("Saturação: ${(sat * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Slider(value = sat, onValueChange = { sat = it; onColorSelected(AndroidColor.HSVToColor(floatArrayOf(hue, sat, value))) }, valueRange = 0f..1f)
                Text("Brilho: ${(value * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Slider(value = value, onValueChange = { value = it; onColorSelected(AndroidColor.HSVToColor(floatArrayOf(hue, sat, value))) }, valueRange = 0f..1f)
            }
            2 -> {
                Text("Vermelho (R): $r", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Slider(value = r.toFloat(), onValueChange = { r = it.roundToInt(); onColorSelected(AndroidColor.rgb(r, g, b)) }, valueRange = 0f..255f)
                Text("Verde (G): $g", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Slider(value = g.toFloat(), onValueChange = { g = it.roundToInt(); onColorSelected(AndroidColor.rgb(r, g, b)) }, valueRange = 0f..255f)
                Text("Azul (B): $b", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Slider(value = b.toFloat(), onValueChange = { b = it.roundToInt(); onColorSelected(AndroidColor.rgb(r, g, b)) }, valueRange = 0f..255f)
            }
        }

        HorizontalDivider()
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Espessura", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            Text("${brushSize.roundToInt()} px", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
        }
        Slider(value = brushSize, onValueChange = onBrushSizeChange, valueRange = 2f..140f)

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Opacidade", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            Text("${(brushOpacity * 100).roundToInt()}%", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
        }
        Slider(value = brushOpacity, onValueChange = onBrushOpacityChange, valueRange = 0.05f..1f)
    }
}

// ==================== PAINEL DE OPÇÕES DA FERRAMENTA ATIVA ====================

@Composable
fun ToolOptionsPanel(
    state: EditorUiState,
    onSelectShape: (ShapeType) -> Unit,
    onSetShapeFilled: (Boolean) -> Unit,
    onUpdateTextConfig: ((TextStampConfig) -> TextStampConfig) -> Unit,
    onSelectSticker: (String) -> Unit,
    onStickerSizeChange: (Float) -> Unit,
    onSetBucketRef: (BucketReferenceMode) -> Unit,
    onSetBucketTolerance: (Int) -> Unit,
    onSetMagicWandTolerance: (Int) -> Unit,
    onInvertSelection: () -> Unit,
    onFillSelection: () -> Unit,
    onEraseSelection: () -> Unit,
    onClearSelection: () -> Unit,
    onSelectFrame: (FrameStyle) -> Unit,
    onFrameStrokeChange: (Float) -> Unit,
    onFrameMarginChange: (Float) -> Unit,
    onApplyFrame: () -> Unit,
    onUpdateTransform: ((TransformDraft) -> TransformDraft) -> Unit,
    onApplyTransform: () -> Unit,
    onCancelTransform: () -> Unit,
    onSetSymmetry: (SymmetryMode) -> Unit,
    onSmartShapesChange: (Boolean) -> Unit,
    onBrushSizeChange: (Float) -> Unit,
    onBrushOpacityChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Opções — ${state.selectedTool.label}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )

        when (state.selectedTool) {
            ToolType.SHAPE -> {
                Text("Toque e arraste na tela para desenhar a forma.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                ShapeType.entries.chunked(3).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { shape ->
                            val selected = shape == state.selectedShape
                            Surface(
                                onClick = { onSelectShape(shape) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.weight(1f).height(76.dp).testTag("shape_thumb_${shape.name.lowercase()}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Canvas(modifier = Modifier.size(34.dp)) {
                                        drawMiniShape(
                                            shapeType = shape,
                                            center = Offset(size.width * 0.5f, size.height * 0.5f),
                                            radius = size.minDimension * 0.38f,
                                            color = Color(state.selectedColor),
                                            filled = state.shapeFilled
                                        )
                                    }
                                    Spacer(Modifier.height(3.dp))
                                    Text(shape.label, style = MaterialTheme.typography.labelSmall, fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium, maxLines = 1)
                                }
                            }
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Forma preenchida", fontWeight = FontWeight.Bold)
                    Switch(checked = state.shapeFilled, onCheckedChange = onSetShapeFilled)
                }
                OpacityAndSizeSliders(state.brushSize, state.brushOpacity, onBrushSizeChange, onBrushOpacityChange)
            }

            ToolType.TEXT -> {
                Text("Configure e toque na tela para posicionar o texto.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(
                    value = state.textConfig.text,
                    onValueChange = { txt -> onUpdateTextConfig { it.copy(text = txt.take(120)) } },
                    label = { Text("Texto") },
                    modifier = Modifier.fillMaxWidth().testTag("text_tool_input")
                )
                Text("Fonte", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextFontStyle.entries.forEach { font ->
                        FilterChip(
                            selected = state.textConfig.fontStyle == font,
                            onClick = { onUpdateTextConfig { it.copy(fontStyle = font) } },
                            label = { Text(font.label) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = state.textConfig.bold,
                        onClick = { onUpdateTextConfig { it.copy(bold = !it.bold) } },
                        label = { Text("Negrito") },
                        leadingIcon = { Icon(Icons.Rounded.FormatBold, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                    FilterChip(
                        selected = state.textConfig.italic,
                        onClick = { onUpdateTextConfig { it.copy(italic = !it.italic) } },
                        label = { Text("Itálico") },
                        leadingIcon = { Icon(Icons.Rounded.FormatItalic, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                }
                Text("Tamanho: ${state.textConfig.sizeSp.roundToInt()} px", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Slider(value = state.textConfig.sizeSp, onValueChange = { sz -> onUpdateTextConfig { it.copy(sizeSp = sz) } }, valueRange = 20f..180f)

                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Contorno no texto", fontWeight = FontWeight.Bold)
                    Switch(checked = state.textConfig.outlineEnabled, onCheckedChange = { en -> onUpdateTextConfig { it.copy(outlineEnabled = en) } })
                }
                if (state.textConfig.outlineEnabled) {
                    Text("Espessura do contorno: ${state.textConfig.outlineWidth.roundToInt()} px", style = MaterialTheme.typography.labelSmall)
                    Slider(value = state.textConfig.outlineWidth, onValueChange = { w -> onUpdateTextConfig { it.copy(outlineWidth = w) } }, valueRange = 2f..22f)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        NyartPalettes.cuteSwatches.take(10).forEach { sw ->
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color(sw))
                                    .border(if (sw == state.textConfig.outlineColor) 3.dp else 1.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                    .clickable { onUpdateTextConfig { it.copy(outlineColor = sw) } }
                            )
                        }
                    }
                }
                Text("Opacidade: ${(state.brushOpacity * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Slider(value = state.brushOpacity, onValueChange = onBrushOpacityChange, valueRange = 0.05f..1f)
            }

            ToolType.STICKER -> {
                Text("Escolha um adesivo e toque na tela para carimbar.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                NyartPalettes.stickers.chunked(6).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        row.forEach { emoji ->
                            val selected = emoji == state.selectedSticker
                            Surface(
                                onClick = { onSelectSticker(emoji) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(emoji, fontSize = 22.sp)
                                }
                            }
                        }
                    }
                }
                Text("Tamanho: ${state.stickerSize.roundToInt()} px", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Slider(value = state.stickerSize, onValueChange = onStickerSizeChange, valueRange = 36f..260f)
                Text("Opacidade: ${(state.brushOpacity * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Slider(value = state.brushOpacity, onValueChange = onBrushOpacityChange, valueRange = 0.05f..1f)
            }

            ToolType.BUCKET -> {
                Text("Balde Inteligente: preenche áreas fechadas respeitando a camada Linha!", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Referência de limite", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                BucketReferenceMode.entries.forEach { mode ->
                    val selected = state.bucketReferenceMode == mode
                    Surface(
                        onClick = { onSetBucketRef(mode) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth().testTag("bucket_ref_${mode.name.lowercase()}")
                    ) {
                        Text(mode.label, fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium, modifier = Modifier.padding(12.dp))
                    }
                }
                Text("Tolerância: ${state.bucketTolerance}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Slider(value = state.bucketTolerance.toFloat(), onValueChange = { onSetBucketTolerance(it.roundToInt()) }, valueRange = 5f..100f)
                Text("Opacidade do preenchimento: ${(state.brushOpacity * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Slider(value = state.brushOpacity, onValueChange = onBrushOpacityChange, valueRange = 0.05f..1f)
            }

            ToolType.MAGIC_WAND, ToolType.LASSO -> {
                Text(
                    text = if (state.selectedTool == ToolType.MAGIC_WAND) {
                        "Toque numa área para selecionar por cor. Depois pinte ou preencha só dentro dela!"
                    } else {
                        "Desenhe à mão livre em volta da área que quer selecionar."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (state.selectedTool == ToolType.MAGIC_WAND) {
                    Text("Tolerância da Varinha: ${state.magicWandTolerance}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Slider(value = state.magicWandTolerance.toFloat(), onValueChange = { onSetMagicWandTolerance(it.roundToInt()) }, valueRange = 5f..100f)
                }
                if (state.hasSelection) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onFillSelection, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) { Text("Preencher") }
                        OutlinedButton(onClick = onEraseSelection, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) { Text("Apagar") }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onInvertSelection, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) { Text("Inverter") }
                        OutlinedButton(onClick = onClearSelection, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) { Text("Limpar") }
                    }
                } else {
                    Text("Nenhuma área selecionada no momento.", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            ToolType.FRAME -> {
                Text("Escolha uma moldura ou divisão de quadrinhos e toque em Aplicar.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FrameStyle.entries.chunked(2).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { style ->
                            val selected = style == state.selectedFrame
                            Surface(
                                onClick = { onSelectFrame(style) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.weight(1f).height(76.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Canvas(modifier = Modifier.size(34.dp)) {
                                        drawMiniFrame(style, Color(state.selectedColor))
                                    }
                                    Spacer(Modifier.height(3.dp))
                                    Text(style.label, style = MaterialTheme.typography.labelSmall, fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium, maxLines = 1)
                                }
                            }
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
                Text("Espessura: ${state.frameStrokeWidth.roundToInt()} px", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Slider(value = state.frameStrokeWidth, onValueChange = onFrameStrokeChange, valueRange = 2f..36f)
                Text("Margem: ${state.frameMargin.roundToInt()} px", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Slider(value = state.frameMargin, onValueChange = onFrameMarginChange, valueRange = 0f..140f)
                Text("Opacidade: ${(state.brushOpacity * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Slider(value = state.brushOpacity, onValueChange = onBrushOpacityChange, valueRange = 0.05f..1f)
                Button(onClick = onApplyFrame, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().height(50.dp).testTag("apply_frame_button")) {
                    Icon(Icons.Rounded.Check, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Aplicar moldura na camada", fontWeight = FontWeight.Bold)
                }
            }

            ToolType.TRANSFORM -> {
                val draft = state.transformDraft ?: TransformDraft()
                Text("Arraste na tela para mover, use 2 dedos para girar/escalar ou ajuste abaixo:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Escala: ${(draft.scale * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Slider(value = draft.scale, onValueChange = { sc -> onUpdateTransform { it.copy(scale = sc) } }, valueRange = 0.2f..3.5f)
                Text("Rotação: ${draft.rotationDeg.roundToInt()}°", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Slider(value = draft.rotationDeg, onValueChange = { rot -> onUpdateTransform { it.copy(rotationDeg = rot) } }, valueRange = -180f..180f)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onCancelTransform, modifier = Modifier.weight(1f).height(48.dp), shape = RoundedCornerShape(14.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Cancelar")
                    }
                    Button(onClick = onApplyTransform, modifier = Modifier.weight(1.2f).height(48.dp), shape = RoundedCornerShape(14.dp)) {
                        Icon(Icons.Rounded.Check, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Aplicar ✓", fontWeight = FontWeight.Bold)
                    }
                }
            }

            else -> {
                Text("Régua & Simetria", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                SymmetryMode.entries.chunked(2).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { mode ->
                            FilterChip(
                                selected = state.symmetryMode == mode,
                                onClick = { onSetSymmetry(mode) },
                                label = { Text(mode.label, maxLines = 1, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text("Formas inteligentes", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text("Segure o traço para virar linha/círculo/retângulo", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = state.smartShapesEnabled, onCheckedChange = onSmartShapesChange)
                }
                OpacityAndSizeSliders(state.brushSize, state.brushOpacity, onBrushSizeChange, onBrushOpacityChange)
            }
        }
    }
}

@Composable
private fun OpacityAndSizeSliders(
    size: Float,
    opacity: Float,
    onSizeChange: (Float) -> Unit,
    onOpacityChange: (Float) -> Unit
) {
    Text("Espessura: ${size.roundToInt()} px", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
    Slider(value = size, onValueChange = onSizeChange, valueRange = 2f..140f)
    Text("Opacidade: ${(opacity * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
    Slider(value = opacity, onValueChange = onOpacityChange, valueRange = 0.05f..1f)
}

private fun DrawScope.drawMiniShape(
    shapeType: ShapeType,
    center: Offset,
    radius: Float,
    color: Color,
    filled: Boolean
) {
    val style = if (filled) Fill else Stroke(width = 3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    when (shapeType) {
        ShapeType.LINE -> drawLine(color, Offset(center.x - radius, center.y + radius * 0.7f), Offset(center.x + radius, center.y - radius * 0.7f), strokeWidth = 3.6f, cap = StrokeCap.Round)
        ShapeType.RECTANGLE -> drawRoundRect(color, Offset(center.x - radius, center.y - radius * 0.8f), Size(radius * 2f, radius * 1.6f), CornerRadius(3f), style = style)
        ShapeType.ELLIPSE -> drawOval(color, Offset(center.x - radius, center.y - radius * 0.82f), Size(radius * 2f, radius * 1.64f), style = style)
        ShapeType.TRIANGLE -> {
            val p = Path().apply {
                moveTo(center.x, center.y - radius)
                lineTo(center.x + radius, center.y + radius * 0.85f)
                lineTo(center.x - radius, center.y + radius * 0.85f)
                close()
            }
            drawPath(p, color, style = style)
        }
        ShapeType.STAR -> {
            val p = Path()
            for (i in 0 until 10) {
                val r = if (i % 2 == 0) radius else radius * 0.44f
                val a = -PI / 2.0 + i * PI / 5.0
                val x = center.x + (cos(a) * r).toFloat()
                val y = center.y + (sin(a) * r).toFloat()
                if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
            }
            p.close()
            drawPath(p, color, style = style)
        }
        ShapeType.HEART -> {
            val p = Path().apply {
                moveTo(center.x, center.y + radius * 0.9f)
                cubicTo(center.x - radius * 1.35f, center.y + radius * 0.1f, center.x - radius * 0.9f, center.y - radius * 1.05f, center.x, center.y - radius * 0.25f)
                cubicTo(center.x + radius * 0.9f, center.y - radius * 1.05f, center.x + radius * 1.35f, center.y + radius * 0.1f, center.x, center.y + radius * 0.9f)
                close()
            }
            drawPath(p, color, style = style)
        }
        ShapeType.ARROW -> {
            val p = Path().apply {
                moveTo(center.x - radius, center.y)
                lineTo(center.x + radius * 0.85f, center.y)
                moveTo(center.x + radius * 0.25f, center.y - radius * 0.6f)
                lineTo(center.x + radius * 0.9f, center.y)
                lineTo(center.x + radius * 0.25f, center.y + radius * 0.6f)
            }
            drawPath(p, color, style = Stroke(width = 3.4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

private fun DrawScope.drawMiniFrame(style: FrameStyle, color: Color) {
    val stroke = Stroke(width = 2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val pad = 4f
    val w = size.width - pad * 2f
    val h = size.height - pad * 2f
    when (style) {
        FrameStyle.SIMPLE_BORDER -> drawRect(color, Offset(pad, pad), Size(w, h), style = stroke)
        FrameStyle.ROUNDED_CUTE -> {
            drawRoundRect(color, Offset(pad, pad), Size(w, h), CornerRadius(7f), style = stroke)
            drawRoundRect(color.copy(alpha = 0.45f), Offset(pad + 4f, pad + 4f), Size(w - 8f, h - 8f), CornerRadius(4f), style = Stroke(1.5f))
        }
        FrameStyle.COMIC_2H -> {
            val half = (w - 3f) / 2f
            drawRect(color, Offset(pad, pad), Size(half, h), style = stroke)
            drawRect(color, Offset(pad + half + 3f, pad), Size(half, h), style = stroke)
        }
        FrameStyle.COMIC_2X2 -> {
            val hw = (w - 3f) / 2f
            val hh = (h - 3f) / 2f
            drawRect(color, Offset(pad, pad), Size(hw, hh), style = stroke)
            drawRect(color, Offset(pad + hw + 3f, pad), Size(hw, hh), style = stroke)
            drawRect(color, Offset(pad, pad + hh + 3f), Size(hw, hh), style = stroke)
            drawRect(color, Offset(pad + hw + 3f, pad + hh + 3f), Size(hw, hh), style = stroke)
        }
        FrameStyle.COMIC_3V -> {
            val sh = (h - 6f) / 3f
            for (i in 0 until 3) drawRect(color, Offset(pad, pad + i * (sh + 3f)), Size(w, sh), style = stroke)
        }
    }
}

// ==================== DIÁLOGO DE RÉGUAS & SIMETRIA ====================

@Composable
fun SymmetrySelectorDialog(
    currentMode: SymmetryMode,
    smartShapesEnabled: Boolean,
    onSelectMode: (SymmetryMode) -> Unit,
    onToggleSmartShapes: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        icon = { Icon(Icons.Rounded.Straighten, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Réguas, Simetria & Formas Inteligentes", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SymmetryMode.entries.forEach { mode ->
                    val active = mode == currentMode
                    Surface(
                        onClick = { onSelectMode(mode); onDismiss() },
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(if (active) 2.dp else 1.dp, if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(mode.label, fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium, modifier = Modifier.padding(12.dp))
                    }
                }
                HorizontalDivider()
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text("Formas inteligentes", fontWeight = FontWeight.Bold)
                        Text("Segure o traço parado para encaixar linha, círculo ou retângulo perfeito", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = smartShapesEnabled, onCheckedChange = onToggleSmartShapes)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Fechar") }
        }
    )
}

// ==================== DIÁLOGO NOVO PROJETO (COM TAMANHO PERSONALIZADO + 3 CARDS DE FUNDO) ====================

@Composable
fun NewProjectDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, width: Int, height: Int, bgType: BackgroundType, bgColor: Int) -> Unit
) {
    var name by remember { mutableStateOf("Meu Desenho") }
    var useCustomSize by remember { mutableStateOf(false) }
    var selectedPreset by remember { mutableStateOf(CanvasPreset.SQUARE_1080) }
    var customWidth by remember { mutableStateOf("1080") }
    var customHeight by remember { mutableStateOf("1080") }
    var bgType by remember { mutableStateOf(BackgroundType.TRANSPARENT) }
    var bgColor by remember { mutableIntStateOf(0xFFFFF0F6.toInt()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = { Text("Nova tela Nyart", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(80) },
                    label = { Text("Nome do desenho") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("new_project_name_input")
                )

                Text("Tamanho da tela", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CanvasPreset.entries.chunked(2).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            row.forEach { preset ->
                                val active = !useCustomSize && selectedPreset == preset
                                Surface(
                                    onClick = {
                                        useCustomSize = false
                                        selectedPreset = preset
                                        customWidth = preset.width.toString()
                                        customHeight = preset.height.toString()
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    border = BorderStroke(if (active) 2.dp else 1.dp, if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(Modifier.padding(8.dp)) {
                                        Text(preset.label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                                        Text(preset.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }

                    // Opção Personalizado (largura × altura)
                    Surface(
                        onClick = { useCustomSize = true },
                        shape = RoundedCornerShape(14.dp),
                        color = if (useCustomSize) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(if (useCustomSize) 2.dp else 1.dp, if (useCustomSize) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth().testTag("new_project_custom_size")
                    ) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Personalizado (largura × altura)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            if (useCustomSize) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = customWidth,
                                        onValueChange = { customWidth = it.filter(Char::isDigit).take(4) },
                                        label = { Text("Largura") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = customHeight,
                                        onValueChange = { customHeight = it.filter(Char::isDigit).take(4) },
                                        label = { Text("Altura") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                // 3 Cards Grandes e Visuais de Fundo (Transparente com xadrez, Branco, Colorido)
                Text("Fundo inicial", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NewProjectBgCard(
                        label = "Transparente",
                        selected = bgType == BackgroundType.TRANSPARENT,
                        isChecker = true,
                        color = Color.Transparent,
                        onClick = { bgType = BackgroundType.TRANSPARENT },
                        modifier = Modifier.weight(1f).testTag("new_project_bg_transparent")
                    )
                    NewProjectBgCard(
                        label = "Branco",
                        selected = bgType == BackgroundType.WHITE,
                        isChecker = false,
                        color = Color.White,
                        onClick = { bgType = BackgroundType.WHITE },
                        modifier = Modifier.weight(1f).testTag("new_project_bg_white")
                    )
                    NewProjectBgCard(
                        label = "Colorido",
                        selected = bgType == BackgroundType.COLOR,
                        isChecker = false,
                        color = Color(bgColor),
                        onClick = { bgType = BackgroundType.COLOR },
                        modifier = Modifier.weight(1f).testTag("new_project_bg_color")
                    )
                }

                if (bgType == BackgroundType.COLOR) {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NyartPalettes.cuteSwatches.take(12).forEach { swatch ->
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(swatch))
                                    .border(if (swatch == bgColor) 3.dp else 1.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                    .clickable { bgColor = swatch }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val w = if (useCustomSize) (customWidth.toIntOrNull() ?: 1080).coerceIn(256, 2560) else selectedPreset.width
                    val h = if (useCustomSize) (customHeight.toIntOrNull() ?: 1080).coerceIn(256, 2560) else selectedPreset.height
                    val finalColor = if (bgType == BackgroundType.WHITE) AndroidColor.WHITE else bgColor
                    onCreate(name, w, h, bgType, finalColor)
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("create_project_confirm_button")
            ) {
                Text("Criar tela", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun NewProjectBgCard(
    label: String,
    selected: Boolean,
    isChecker: Boolean,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.height(74.dp)
    ) {
        Column(
            modifier = Modifier.padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
            ) {
                if (isChecker) CheckerboardBackground(Modifier.fillMaxSize())
                else Box(Modifier.fillMaxSize().background(color))
            }
            Spacer(Modifier.height(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium, maxLines = 1, textAlign = TextAlign.Center)
        }
    }
}

private data class BrushPresetUi(val name: String, val category: String, val style: BrushStyle, val size: Float, val opacity: Float)
private val brushPresetsUi = listOf(
    BrushPresetUi("Tinta macia", "Canetas", BrushStyle.DIP_PEN, 5f, 1f),
    BrushPresetUi("Tinta dura", "Canetas", BrushStyle.DIP_PEN, 8f, 0.95f),
    BrushPresetUi("Caneta digital", "Canetas", BrushStyle.DIGITAL_PEN, 7f, 1f),
    BrushPresetUi("Feltro fino", "Canetas", BrushStyle.MARKER, 5f, 0.9f),
    BrushPresetUi("Feltro grosso", "Canetas", BrushStyle.MARKER, 16f, 0.85f),
    BrushPresetUi("Caneta de gel", "Canetas", BrushStyle.DIGITAL_PEN, 6f, 0.95f),
    BrushPresetUi("Esferográfica", "Canetas", BrushStyle.DIP_PEN, 4f, 0.8f),
    BrushPresetUi("Caligrafia", "Canetas", BrushStyle.DIP_PEN, 14f, 1f),
    BrushPresetUi("Lápis HB", "Lápis e giz", BrushStyle.PENCIL, 5f, 0.75f),
    BrushPresetUi("Lápis macio", "Lápis e giz", BrushStyle.PENCIL, 9f, 0.6f),
    BrushPresetUi("Lápis de cor", "Lápis e giz", BrushStyle.PENCIL, 8f, 0.7f),
    BrushPresetUi("Carvão", "Lápis e giz", BrushStyle.CHARCOAL, 18f, 0.65f),
    BrushPresetUi("Giz pastel", "Lápis e giz", BrushStyle.SOFT_BRUSH, 20f, 0.55f),
    BrushPresetUi("Pincel macio", "Pintura", BrushStyle.SOFT_BRUSH, 28f, 0.7f),
    BrushPresetUi("Pincel duro", "Pintura", BrushStyle.OIL_BRUSH, 22f, 0.95f),
    BrushPresetUi("Aquarela", "Pintura", BrushStyle.SOFT_BRUSH, 30f, 0.45f),
    BrushPresetUi("Guache", "Pintura", BrushStyle.OIL_BRUSH, 26f, 0.9f),
    BrushPresetUi("Acrílica", "Pintura", BrushStyle.OIL_BRUSH, 20f, 1f),
    BrushPresetUi("Aerógrafo suave", "Aerógrafo e spray", BrushStyle.AIRBRUSH, 60f, 0.35f),
    BrushPresetUi("Aerógrafo forte", "Aerógrafo e spray", BrushStyle.AIRBRUSH, 45f, 0.65f),
    BrushPresetUi("Spray", "Aerógrafo e spray", BrushStyle.AIRBRUSH, 70f, 0.5f),
    BrushPresetUi("Brilho", "Efeitos", BrushStyle.STAMP_STAR, 18f, 0.9f),
    BrushPresetUi("Néon", "Efeitos", BrushStyle.DIGITAL_PEN, 12f, 1f),
    BrushPresetUi("Carimbo coração", "Efeitos", BrushStyle.STAMP_HEART, 28f, 1f), BrushPresetUi("Carimbo flor", "Efeitos", BrushStyle.STAMP_FLOWER, 28f, 1f), BrushPresetUi("Giz colorido", "Lápis e giz", BrushStyle.CHALK, 16f, 0.8f),
)
