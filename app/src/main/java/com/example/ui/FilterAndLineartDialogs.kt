package com.example.ui

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.BorderOuter
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.InvertColors
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material.icons.rounded.Rotate90DegreesCcw
import androidx.compose.material.icons.rounded.Rotate90DegreesCw
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.engine.ImageFilters
import com.example.model.NyartPalettes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Desenha um fundo xadrez para deixar óbvio o que é transparente na prévia ao vivo.
 */
@Composable
fun CheckerboardBackground(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val tile = 10.dp.toPx()
        val cols = (size.width / tile).toInt() + 1
        val rows = (size.height / tile).toInt() + 1
        val c1 = Color(0xFFF6F3FA)
        val c2 = Color(0xFFDAD3E6)
        for (r in 0..rows) {
            for (c in 0..cols) {
                drawRect(
                    color = if ((r + c) % 2 == 0) c1 else c2,
                    topLeft = Offset(c * tile, r * tile),
                    size = Size(tile, tile)
                )
            }
        }
    }
}

private fun makePreviewBitmap(source: Bitmap, maxSide: Int = 460): Bitmap {
    val maxDim = maxOf(source.width, source.height)
    if (maxDim <= maxSide) return source.copy(Bitmap.Config.ARGB_8888, false)
    val scale = maxSide.toFloat() / maxDim.toFloat()
    val nw = (source.width * scale).toInt().coerceAtLeast(1)
    val nh = (source.height * scale).toInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(source, nw, nh, true)
}

/**
 * FLUXO PRINCIPAL v2.0.0:
 * Ao adicionar foto (galeria ou câmera), pergunta imediatamente:
 * "Extrair desenho de linha?" com opções grandes e óbvias.
 */
@Composable
fun AskExtractLineartDialog(
    photoBitmap: Bitmap,
    onYesExtractLines: () -> Unit,
    onNoKeepOriginal: () -> Unit,
    onDismiss: () -> Unit
) {
    val thumb = remember(photoBitmap) { makePreviewBitmap(photoBitmap, 380) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        icon = {
            Icon(
                Icons.Rounded.Draw,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp)
            )
        },
        title = {
            Text(
                text = "Extrair desenho de linha?",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(175.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    CheckerboardBackground(modifier = Modifier.fillMaxSize())
                    Image(
                        bitmap = thumb.asImageBitmap(),
                        contentDescription = "Prévia da foto importada",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Text(
                    text = "Se você fotografou um desenho no papel, escolha \"Sim, extrair linhas\" para remover o papel branco e criar automaticamente a camada \"Pintura\" abaixo da \"Linha\"!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = onYesExtractLines,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("ask_extract_yes_button")
                ) {
                    Icon(Icons.Rounded.Draw, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Sim, extrair linhas", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onNoKeepOriginal,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("ask_extract_no_button")
                ) {
                    Icon(Icons.Rounded.Photo, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Não, manter foto original", fontWeight = FontWeight.SemiBold)
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text("Cancelar")
                }
            }
        }
    )
}

/**
 * TELA DE EXTRAÇÃO DE DESENHO DE LINHA estilo ibisPaint:
 * Prévia ao vivo sobre xadrez + 3 controles deslizantes (Branco, Preto e Médio ~50%)
 * + texto de ajuda curto + botão ✓ grande para confirmar e ✕ para cancelar.
 */
@Composable
fun ExtractLineartLevelsDialog(
    sourceBitmap: Bitmap,
    title: String = "Extrair desenho de linha",
    showPaintBelowToggle: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (whitePercent: Float, blackPercent: Float, midPercent: Float, createPaintBelow: Boolean) -> Unit
) {
    var whitePct by remember { mutableFloatStateOf(78f) }
    var blackPct by remember { mutableFloatStateOf(20f) }
    var midPct by remember { mutableFloatStateOf(50f) }
    var createPaintBelow by remember { mutableStateOf(true) }

    val smallSource = remember(sourceBitmap) { makePreviewBitmap(sourceBitmap, 520) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(smallSource, whitePct, blackPct, midPct) {
        val out = withContext(Dispatchers.Default) {
            ImageFilters.extractLineartLevels(
                source = smallSource,
                whitePercent = whitePct,
                blackPercent = blackPct,
                midPercent = midPct
            )
        }
        val old = previewBitmap
        previewBitmap = out
        if (old != null && !old.isRecycled) old.recycle()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 760.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Cabeçalho com botão ✕ e título
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Draw,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Surface(
                        onClick = onDismiss,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("extract_lineart_cancel_x")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Close, contentDescription = "Cancelar")
                        }
                    }
                }

                // Prévia ao vivo sobre fundo xadrez (mostra transparência real!)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .border(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), RoundedCornerShape(20.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    CheckerboardBackground(modifier = Modifier.fillMaxSize())
                    previewBitmap?.let { bmp ->
                        if (!bmp.isRecycled) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Prévia das linhas extraídas",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "Xadrez = transparente (papel removido)",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                // Texto de ajuda curto e claro
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                ) {
                    Text(
                        text = "Diminua o Branco até o papel ficar branco puro; aumente o Preto se a linha estiver fraca.",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }

                // 3 Controles deslizantes: Branco, Preto e Médio
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Branco (remove papel)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                        Text("${whitePct.roundToInt()}%", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(
                        value = whitePct,
                        onValueChange = { whitePct = it.coerceAtLeast(blackPct + 5f) },
                        valueRange = 15f..100f,
                        modifier = Modifier.testTag("extract_slider_white")
                    )

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Preto (reforça linha)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                        Text("${blackPct.roundToInt()}%", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(
                        value = blackPct,
                        onValueChange = { blackPct = it.coerceAtMost(whitePct - 5f) },
                        valueRange = 0f..85f,
                        modifier = Modifier.testTag("extract_slider_black")
                    )

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Médio (equilíbrio)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                        Text("${midPct.roundToInt()}%", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.secondary)
                    }
                    Slider(
                        value = midPct,
                        onValueChange = { midPct = it },
                        valueRange = 10f..90f,
                        modifier = Modifier.testTag("extract_slider_mid")
                    )
                }

                if (showPaintBelowToggle) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Criar camada \"Pintura\" abaixo da \"Linha\"",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(checked = createPaintBelow, onCheckedChange = { createPaintBelow = it })
                    }
                }

                // Botões grandes ✕ e ✓
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .testTag("extract_cancel_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Cancelar", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { onConfirm(whitePct, blackPct, midPct, createPaintBelow) },
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(54.dp)
                            .testTag("extract_confirm_check_button")
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Confirmar ✓", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

private enum class FilterTab(val label: String) {
    COLOR("Cor"),
    BLUR("Desfoque"),
    OUTLINE("Contorno"),
    PIXELATE("Pixelizar"),
    REMOVE_BG("Tirar fundo"),
    INVERT("Inverter")
}

/**
 * Estúdio completo de Filtros (Brilho/Contraste/Saturação/Matiz, Desfoque, Contorno,
 * Pixelizar, Remover fundo, Inverter + atalho direto para Extrair Linha 3 controles).
 */
@Composable
fun FiltersDialog(
    activeLayerBitmap: Bitmap,
    activeLayerName: String,
    initialTabRemoveBg: Boolean = false,
    onOpenExtractLineart: () -> Unit,
    onApplyHsl: (Float, Float, Float, Float) -> Unit,
    onApplyBlur: (Int) -> Unit,
    onApplyOutline: (Int, Int) -> Unit,
    onApplyPixelate: (Int) -> Unit,
    onApplyRemoveBg: (Int, Boolean) -> Unit,
    onApplyInvert: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableStateOf(if (initialTabRemoveBg) FilterTab.REMOVE_BG else FilterTab.COLOR) }
    var brightness by remember { mutableFloatStateOf(0f) }
    var contrast by remember { mutableFloatStateOf(0f) }
    var saturation by remember { mutableFloatStateOf(0f) }
    var hueShift by remember { mutableFloatStateOf(0f) }
    var blurRadius by remember { mutableIntStateOf(6) }
    var outlineThickness by remember { mutableIntStateOf(6) }
    var outlineColor by remember { mutableIntStateOf(0xFF1F1626.toInt()) }
    var pixelSize by remember { mutableIntStateOf(10) }
    var bgTolerance by remember { mutableIntStateOf(40) }
    var bgSoftEdge by remember { mutableStateOf(true) }

    val smallSource = remember(activeLayerBitmap) { makePreviewBitmap(activeLayerBitmap, 380) }
    var previewBmp by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(
        smallSource, selectedTab, brightness, contrast, saturation, hueShift,
        blurRadius, outlineThickness, outlineColor, pixelSize, bgTolerance, bgSoftEdge
    ) {
        val result = withContext(Dispatchers.Default) {
            when (selectedTab) {
                FilterTab.COLOR -> ImageFilters.adjustColorHsl(smallSource, brightness, contrast, saturation, hueShift)
                FilterTab.BLUR -> ImageFilters.applyBoxBlur(smallSource, blurRadius)
                FilterTab.OUTLINE -> ImageFilters.applyOutlineFilter(smallSource, outlineColor, outlineThickness)
                FilterTab.PIXELATE -> ImageFilters.applyPixelate(smallSource, pixelSize)
                FilterTab.REMOVE_BG -> ImageFilters.removeBackgroundFromBorders(smallSource, bgTolerance, bgSoftEdge)
                FilterTab.INVERT -> ImageFilters.invertColors(smallSource)
            }
        }
        val old = previewBmp
        previewBmp = result
        if (old != null && !old.isRecycled) old.recycle()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 760.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Filtros — $activeLayerName", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                        Text("Prévia ao vivo antes de aplicar", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Surface(onClick = onDismiss, shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.size(48.dp)) {
                        Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Close, contentDescription = "Fechar") }
                    }
                }

                // Atalho bem visível para Extrair Linha de camada existente
                Surface(
                    onClick = {
                        onDismiss()
                        onOpenExtractLineart()
                    },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("filter_open_extract_lineart")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Draw, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(Modifier.weight(1f)) {
                            Text("Extrair desenho de linha (Branco / Preto / Médio)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                            Text("Transforma esta camada em linhas pretas sobre transparente", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                // Abas de filtro
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterTab.entries.forEach { tab ->
                        val icon = when (tab) {
                            FilterTab.COLOR -> Icons.Rounded.Tune
                            FilterTab.BLUR -> Icons.Rounded.BlurOn
                            FilterTab.OUTLINE -> Icons.Rounded.BorderOuter
                            FilterTab.PIXELATE -> Icons.Rounded.GridOn
                            FilterTab.REMOVE_BG -> Icons.Rounded.AutoFixHigh
                            FilterTab.INVERT -> Icons.Rounded.InvertColors
                        }
                        FilterChip(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            label = { Text(tab.label) },
                            leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )
                    }
                }

                // Prévia ao vivo sobre xadrez
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    CheckerboardBackground(modifier = Modifier.fillMaxSize())
                    previewBmp?.let { bmp ->
                        if (!bmp.isRecycled) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Prévia do filtro",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }

                // Controles do filtro selecionado
                when (selectedTab) {
                    FilterTab.COLOR -> {
                        Text("Brilho: ${brightness.roundToInt()}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Slider(value = brightness, onValueChange = { brightness = it }, valueRange = -80f..80f)
                        Text("Contraste: ${contrast.roundToInt()}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Slider(value = contrast, onValueChange = { contrast = it }, valueRange = -80f..80f)
                        Text("Saturação: ${saturation.roundToInt()}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Slider(value = saturation, onValueChange = { saturation = it }, valueRange = -100f..100f)
                        Text("Matiz: ${hueShift.roundToInt()}°", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Slider(value = hueShift, onValueChange = { hueShift = it }, valueRange = -180f..180f)
                    }
                    FilterTab.BLUR -> {
                        Text("Força do desfoque: ${blurRadius}px", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Slider(value = blurRadius.toFloat(), onValueChange = { blurRadius = it.roundToInt() }, valueRange = 1f..24f)
                    }
                    FilterTab.OUTLINE -> {
                        Text("Espessura do contorno: ${outlineThickness}px", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Slider(value = outlineThickness.toFloat(), onValueChange = { outlineThickness = it.roundToInt() }, valueRange = 1f..24f)
                        Text("Cor do contorno", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NyartPalettes.cuteSwatches.take(12).forEach { swatch ->
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color(swatch))
                                        .border(
                                            if (swatch == outlineColor) 3.dp else 1.dp,
                                            if (swatch == outlineColor) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                            CircleShape
                                        )
                                        .clickable { outlineColor = swatch }
                                )
                            }
                        }
                    }
                    FilterTab.PIXELATE -> {
                        Text("Tamanho do bloco: ${pixelSize}px", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Slider(value = pixelSize.toFloat(), onValueChange = { pixelSize = it.roundToInt() }, valueRange = 3f..36f)
                    }
                    FilterTab.REMOVE_BG -> {
                        Text("Remove o fundo pelas bordas mantendo transparência.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Tolerância: $bgTolerance", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Slider(value = bgTolerance.toFloat(), onValueChange = { bgTolerance = it.roundToInt() }, valueRange = 8f..120f)
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Suavizar bordas", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = bgSoftEdge, onCheckedChange = { bgSoftEdge = it })
                        }
                    }
                    FilterTab.INVERT -> {
                        Text("Inverte todas as cores da camada ativa (mantendo a transparência).", style = MaterialTheme.typography.bodyMedium)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(1f).height(50.dp)) {
                        Text("Cancelar")
                    }
                    Button(
                        onClick = {
                            when (selectedTab) {
                                FilterTab.COLOR -> onApplyHsl(brightness, contrast, saturation, hueShift)
                                FilterTab.BLUR -> onApplyBlur(blurRadius)
                                FilterTab.OUTLINE -> onApplyOutline(outlineColor, outlineThickness)
                                FilterTab.PIXELATE -> onApplyPixelate(pixelSize)
                                FilterTab.REMOVE_BG -> onApplyRemoveBg(bgTolerance, bgSoftEdge)
                                FilterTab.INVERT -> onApplyInvert()
                            }
                            onDismiss()
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1.3f).height(50.dp).testTag("apply_filter_button")
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Aplicar ✓", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/**
 * Diálogo de Tela (Redimensionar largura/altura, girar tela 90° e espelhar tela inteira).
 */
@Composable
fun CanvasTransformDialog(
    currentWidth: Int,
    currentHeight: Int,
    onResize: (Int, Int, Boolean) -> Unit,
    onRotate90: (Boolean) -> Unit,
    onFlipAll: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var widthText by remember { mutableStateOf(currentWidth.toString()) }
    var heightText by remember { mutableStateOf(currentHeight.toString()) }
    var scaleContent by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        icon = { Icon(Icons.Rounded.Crop, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Tela (Tamanho e Giro)", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Ações rápidas na tela inteira", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onRotate90(false); onDismiss() }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                        Icon(Icons.Rounded.Rotate90DegreesCcw, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Girar -90°", maxLines = 1)
                    }
                    OutlinedButton(onClick = { onRotate90(true); onDismiss() }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                        Icon(Icons.Rounded.Rotate90DegreesCw, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Girar +90°", maxLines = 1)
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onFlipAll(true); onDismiss() }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                        Icon(Icons.Rounded.Flip, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Espelhar H", maxLines = 1)
                    }
                    OutlinedButton(onClick = { onFlipAll(false); onDismiss() }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                        Icon(Icons.Rounded.Flip, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Espelhar V", maxLines = 1)
                    }
                }

                HorizontalDivider()
                Text("Redimensionar tela (256 a 2560 px)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = widthText,
                        onValueChange = { widthText = it.filter(Char::isDigit).take(4) },
                        label = { Text("Largura") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = heightText,
                        onValueChange = { heightText = it.filter(Char::isDigit).take(4) },
                        label = { Text("Altura") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Redimensionar o desenho junto", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Switch(checked = scaleContent, onCheckedChange = { scaleContent = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val nw = (widthText.toIntOrNull() ?: currentWidth).coerceIn(256, 2560)
                    val nh = (heightText.toIntOrNull() ?: currentHeight).coerceIn(256, 2560)
                    onResize(nw, nh, scaleContent)
                    onDismiss()
                },
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Aplicar tamanho")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Fechar") }
        }
    )
}
