
package com.example.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BrushStyle
import com.example.model.ToolType
import com.example.viewmodel.EditorUiState
import com.example.viewmodel.NyartViewModel

private val RosaFofo = Color(0xFFFFF0F7)
private val RosaForte = Color(0xFFEC4899)
private val RoxoFofo = Color(0xFF8B5CF6)
private val TintaRoxa = Color(0xFF5B21B6)

private fun nomeFerramenta(t: ToolType): String = when (t.name) {
    "BRUSH" -> "\uD83D\uDD8C\uFE0F Pincel"
    "ERASER" -> "\uD83E\uDDFD Borracha"
    "FILL" -> "\uD83E\uDEA3 Tinteiro"
    "EYEDROPPER" -> "\uD83D\uDCA7 Conta-gotas"
    "SMUDGE" -> "\uD83C\uDF2B\uFE0F Desfoque"
    "BLUR" -> "\uD83C\uDF2B\uFE0F Desfoque"
    "LINE" -> "\uD83D\uDCCF Linha"
    "RECTANGLE" -> "\u2B1B Ret\u00E2ngulo"
    "CIRCLE" -> "\u2B55 C\u00EDrculo"
    "TEXT" -> "\uD83D\uDD24 Texto"
    "MOVE" -> "\u270B Mover"
    "SELECT" -> "\u2702\uFE0F Sele\u00E7\u00E3o"
    else -> t.name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }
}

private fun nomePincel(b: BrushStyle): String = when (b.name) {
    "PENCIL" -> "\u270F\uFE0F L\u00E1pis"
    "MECHANICAL_PENCIL" -> "\u270F\uFE0F Lapiseira"
    "COLORED_PENCIL" -> "\uD83C\uDF08 L\u00E1pis de cor"
    "PEN" -> "\uD83D\uDD8A\uFE0F Caneta"
    "BALLPOINT" -> "\uD83D\uDD8A\uFE0F Esferogr\u00E1fica"
    "GEL_PEN" -> "\u2728 Caneta gel"
    "FOUNTAIN_PEN" -> "\uD83E\uDEB6 Tinteiro"
    "BRUSH_PEN" -> "\uD83D\uDD8C\uFE0F Brush pen"
    "CALLIGRAPHY" -> "\uD83D\uDCDC Caligrafia"
    "MARKER" -> "\uD83D\uDD8D\uFE0F Marcador"
    "HIGHLIGHTER" -> "\uD83D\uDCA1 Marca-texto"
    "BRUSH" -> "\uD83D\uDD8C\uFE0F Pincel"
    "WATERCOLOR" -> "\uD83D\uDCA7 Aquarela"
    "OIL_PAINT" -> "\uD83C\uDFA8 \u00D3leo"
    "ACRYLIC" -> "\uD83C\uDFA8 Acr\u00EDlica"
    "GOUACHE" -> "\uD83C\uDFA8 Guache"
    "AIRBRUSH" -> "\uD83D\uDCA8 Aer\u00F3grafo"
    "SPRAY" -> "\uD83D\uDCA8 Spray"
    "CHARCOAL" -> "\uD83D\uDDA4 Carv\u00E3o"
    "PASTEL" -> "\uD83C\uDF38 Pastel"
    "CRAYON" -> "\uD83D\uDD8D\uFE0F Giz de cera"
    "GLITTER" -> "\u2728 Glitter"
    "NEON" -> "\uD83D\uDC9C Neon"
    "PIXEL" -> "\uD83D\uDC7E Pixel"
    else -> b.name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }
}

@Composable
private fun PilhaFofa(texto: String, selecionado: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .background(if (selecionado) RosaForte else Color.White)
            .border(1.dp, Color(0xFFF9A8D4), RoundedCornerShape(14.dp))
            .clickable { onClick() }.padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Text(texto, fontSize = 12.sp, fontWeight = if (selecionado) FontWeight.Bold else FontWeight.Normal,
            color = if (selecionado) Color.White else TintaRoxa, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun NyartSidePanels(editorState: EditorUiState, viewModel: NyartViewModel, onPickGalleryImage: () -> Unit) {
    var ferramentasAbertas by remember { mutableStateOf(false) }
    var camadasAbertas by remember { mutableStateOf(false) }; var tiposAbertos by remember { mutableStateOf<ToolType?>(null) }
    val context = LocalContext.current
    val cores = listOf(0xFF111827, 0xFFFFFFFF, 0xFFEC4899, 0xFFF472B6, 0xFF8B5CF6, 0xFF6366F1, 0xFF38BDF8, 0xFF34D399, 0xFFFBBF24, 0xFFFB923C, 0xFFEF4444, 0xFF92400E).map { Color(it) }
    Box(modifier = Modifier.fillMaxSize()) {
        // Lateral esquerda: ferramentas que encolhe/recolhe
        Column(modifier = Modifier.align(Alignment.CenterStart).padding(start = 6.dp)) {
            if (!ferramentasAbertas) {
                FloatingActionButton(onClick = { ferramentasAbertas = true }, containerColor = RosaForte, contentColor = Color.White, shape = CircleShape) { Text("\uD83C\uDFA8") }
            } else {
                Surface(shape = RoundedCornerShape(22.dp), color = RosaFofo, shadowElevation = 8.dp,
                    modifier = Modifier.width(148.dp).heightIn(max = 560.dp)) {
                    Column(modifier = Modifier.padding(10.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("\uD83C\uDFA8 Ferramentas", fontWeight = FontWeight.Bold, color = TintaRoxa, fontSize = 13.sp, modifier = Modifier.weight(1f))
                            Text("\u25C0", color = RosaForte, modifier = Modifier.clickable { ferramentasAbertas = false }.padding(4.dp))
                        }
                        ToolType.entries.forEach { tool ->
                            PilhaFofa(nomeFerramenta(tool) + " ›", editorState.selectedTool == tool) { viewModel.selectTool(tool); tiposAbertos = if (tiposAbertos == tool) null else tool }
                        }
                        Text("Canetas e pinc\u00E9is \uD83D\uDC97", fontWeight = FontWeight.Bold, color = TintaRoxa, fontSize = 12.sp)
                        BrushStyle.entries.forEach { brush ->
                            PilhaFofa(nomePincel(brush), editorState.selectedBrush == brush) {
                                viewModel.selectBrush(brush)
                                viewModel.selectTool(ToolType.BRUSH)
                            }
                        }
                        Text("Espessura do tra\u00E7o: ${editorState.brushSize.toInt()}", fontSize = 12.sp, color = TintaRoxa)
                        Slider(value = editorState.brushSize, onValueChange = { viewModel.setBrushSize(it) }, valueRange = 1f..120f,
                            colors = SliderDefaults.colors(thumbColor = RosaForte, activeTrackColor = RoxoFofo))
                        Text("Opacidade da caneta: ${(editorState.brushOpacity * 100).toInt()}%", fontSize = 12.sp, color = TintaRoxa)
                        Slider(value = editorState.brushOpacity, onValueChange = { viewModel.setBrushOpacity(it) }, valueRange = 0.05f..1f,
                            colors = SliderDefaults.colors(thumbColor = RosaForte, activeTrackColor = RoxoFofo))
                        Text("Cor \uD83C\uDF08", fontWeight = FontWeight.Bold, color = TintaRoxa, fontSize = 12.sp)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            cores.forEach { cor ->
                                Box(modifier = Modifier.size(30.dp).clip(CircleShape).background(cor)
                                    .border(if (editorState.selectedColor == cor.toArgb()) 3.dp else 1.dp, if (editorState.selectedColor == cor.toArgb()) RosaForte else Color(0xFFF9A8D4), CircleShape)
                                    .clickable { viewModel.selectColor(cor.toArgb()) })
                            }
                        }
                        Button(onClick = {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/blogeaimenina/nyart/releases/latest")))
                        }, colors = ButtonDefaults.buttonColors(containerColor = RoxoFofo), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Text("\u2B06\uFE0F Atualizar app", fontSize = 12.sp)
                        }
                        Text("v2.3.0 \u00B7 abre a p\u00E1gina da vers\u00E3o mais nova; o Android confirma a instala\u00E7\u00E3o.", fontSize = 10.sp, color = TintaRoxa)
                    }
                }
            }
        }
        if (ferramentasAbertas && tiposAbertos != null) { Column(modifier = Modifier.align(Alignment.CenterStart).padding(start = 160.dp).width(168.dp)) { Surface(color = RosaFofo, shape = RoundedCornerShape(18.dp), shadowElevation = 6.dp) { Column(modifier = Modifier.padding(10.dp).heightIn(max = 520.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Text("Tipos: " + nomeFerramenta(tiposAbertos!!), fontWeight = FontWeight.Bold, color = RosaForte, modifier = Modifier.weight(1f)); Text("✕", color = RosaForte, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { tiposAbertos = null }.padding(4.dp)) }; if (tiposAbertos == ToolType.BRUSH) { BrushStyle.values().forEach { style -> PilhaFofa(style.label, editorState.selectedBrush == style) { viewModel.selectBrush(style) } } }; if (tiposAbertos == ToolType.ERASER) { com.example.model.EraserStyle.values().forEach { style -> PilhaFofa(style.label, editorState.eraserStyle == style) { viewModel.selectEraserStyle(style) } } } else { Text("Tamanho ${editorState.brushSize.toInt()}px", fontSize = 12.sp); Slider(value = editorState.brushSize, onValueChange = { viewModel.setBrushSize(it) }, valueRange = 2f..120f, colors = SliderDefaults.colors(thumbColor = RosaForte, activeTrackColor = RosaForte)); Text("Opacidade ${(editorState.brushOpacity * 100).toInt()}%", fontSize = 12.sp); Slider(value = editorState.brushOpacity, onValueChange = { viewModel.setBrushOpacity(it) }, valueRange = 0.05f..1f, colors = SliderDefaults.colors(thumbColor = RosaForte, activeTrackColor = RosaForte)) } } } } }         // Lateral direita: camadas em miniatura que encolhe/recolhe
        Column(modifier = Modifier.align(Alignment.CenterEnd).padding(end = 6.dp), horizontalAlignment = Alignment.End) {
            if (!camadasAbertas) {
                FloatingActionButton(onClick = { camadasAbertas = true }, containerColor = RoxoFofo, contentColor = Color.White, shape = CircleShape) { Text("\uD83D\uDDBC\uFE0F") }
            } else {
                Surface(shape = RoundedCornerShape(22.dp), color = RosaFofo, shadowElevation = 8.dp,
                    modifier = Modifier.width(164.dp).heightIn(max = 560.dp)) {
                    Column(modifier = Modifier.padding(10.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("\uD83D\uDDBC\uFE0F Camadas", fontWeight = FontWeight.Bold, color = TintaRoxa, fontSize = 13.sp, modifier = Modifier.weight(1f))
                            Text("\u25B6", color = RosaForte, modifier = Modifier.clickable { camadasAbertas = false }.padding(4.dp))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(onClick = { viewModel.addTransparentLayer() }, colors = ButtonDefaults.buttonColors(containerColor = RosaForte),
                                shape = RoundedCornerShape(14.dp), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) { Text("+ Camada", fontSize = 12.sp) }
                            Button(onClick = onPickGalleryImage, colors = ButtonDefaults.buttonColors(containerColor = RoxoFofo),
                                shape = RoundedCornerShape(14.dp), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) { Text("\uD83D\uDCF7 Foto", fontSize = 12.sp) }
                        }
                        Text("Ao adicionar desenho/foto, escolha \u201CExtrair linhas\u201D: a linha fica em cima e voc\u00EA pinta na camada de baixo. \uD83D\uDC97", fontSize = 10.sp, color = TintaRoxa)
                        editorState.layers.asReversed().forEach { layer ->
                            val ativa = layer.id == editorState.activeLayerId
                            Surface(shape = RoundedCornerShape(16.dp), color = if (ativa) Color(0xFFFCE7F3) else Color.White,
                                modifier = Modifier.fillMaxWidth().border(if (ativa) 2.dp else 1.dp, if (ativa) RosaForte else Color(0xFFF9A8D4), RoundedCornerShape(16.dp))
                                    .clickable { viewModel.selectLayer(layer.id) }) {
                                Column(modifier = Modifier.padding(7.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Image(bitmap = layer.bitmap.asImageBitmap(), contentDescription = layer.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(10.dp)).background(Color.White))
                                    Text(layer.name, fontSize = 11.sp, fontWeight = if (ativa) FontWeight.Bold else FontWeight.Normal,
                                        color = TintaRoxa, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Text(if (layer.visible) "\uD83D\uDC41\uFE0F" else "\uD83D\uDE48", modifier = Modifier.clickable { viewModel.toggleLayerVisibility(layer.id) }.padding(3.dp))
                                        Text(if (layer.locked) "\uD83D\uDD12" else "\uD83D\uDD13", modifier = Modifier.clickable { viewModel.toggleLayerLock(layer.id) }.padding(3.dp))
                                        Text("\uD83D\uDDD1\uFE0F", modifier = Modifier.clickable { viewModel.deleteLayer(layer.id) }.padding(3.dp))
                                    }
                                    if (ativa) {
                                        Text("Opacidade da camada: ${(layer.opacity * 100).toInt()}%", fontSize = 10.sp, color = TintaRoxa)
                                        Slider(value = layer.opacity, onValueChange = { viewModel.setLayerOpacity(layer.id, it) }, valueRange = 0.05f..1f,
                                            colors = SliderDefaults.colors(thumbColor = RosaForte, activeTrackColor = RoxoFofo))
                                        Text("Cor de fundo da camada \uD83C\uDFA8", fontSize = 10.sp, color = TintaRoxa)
                                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                            cores.forEach { cor ->
                                                Box(modifier = Modifier.size(24.dp).clip(CircleShape).background(cor)
                                                    .border(1.dp, Color(0xFFF9A8D4), CircleShape)
                                                    .clickable { viewModel.setLayerBackgroundColor(layer.id, cor.toArgb()) })
                                            }
                                        }
                                        Button(onClick = { viewModel.addColoredLayer(editorState.selectedColor) },
                                            colors = ButtonDefaults.buttonColors(containerColor = RosaForte), shape = RoundedCornerShape(12.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp), modifier = Modifier.fillMaxWidth()) {
                                            Text("+ Camada colorida", fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
