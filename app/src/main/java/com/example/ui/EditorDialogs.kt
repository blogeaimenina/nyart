package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.AutoFixNormal
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FormatColorFill
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.SaveAs
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.BackgroundType
import com.example.model.ToolType

fun toolIconFor(tool: ToolType): ImageVector = when (tool) {
    ToolType.BRUSH -> Icons.Rounded.Brush
    ToolType.ERASER -> Icons.Rounded.AutoFixNormal
    ToolType.SMUDGE -> Icons.Rounded.TouchApp
    ToolType.BLUR -> Icons.Rounded.BlurOn
    ToolType.BUCKET -> Icons.Rounded.FormatColorFill
    ToolType.EYEDROPPER -> Icons.Rounded.Colorize
    ToolType.MAGIC_WAND -> Icons.Rounded.AutoFixHigh
    ToolType.LASSO -> Icons.Rounded.Gesture
    ToolType.TRANSFORM -> Icons.Rounded.OpenWith
    ToolType.TEXT -> Icons.Rounded.TextFields
    ToolType.SHAPE -> Icons.Rounded.Category
    ToolType.STICKER -> Icons.Rounded.EmojiEmotions
    ToolType.FRAME -> Icons.Rounded.CropSquare
}

/**
 * Painel organizado "Todas as Ferramentas" (13 ferramentas + atalhos de Foto, Filtros, Réguas, Tela e Referência).
 */
@Composable
fun AllToolsPanel(
    selectedTool: ToolType,
    onSelectTool: (ToolType) -> Unit,
    onPickGallery: () -> Unit,
    onCaptureCamera: () -> Unit,
    onOpenExtractLineart: () -> Unit,
    onOpenRemoveBg: () -> Unit,
    onOpenFilters: () -> Unit,
    onOpenSymmetry: () -> Unit,
    onOpenCanvasDialog: () -> Unit,
    onToggleReferenceWindow: () -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Todas as Ferramentas",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold
        )

        val rows = ToolType.entries.chunked(3)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            rows.forEach { rowTools ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowTools.forEach { tool ->
                        val active = tool == selectedTool
                        Surface(
                            onClick = {
                                onSelectTool(tool)
                                onClose()
                            },
                            shape = RoundedCornerShape(18.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            border = BorderStroke(
                                if (active) 2.dp else 1.dp,
                                if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(72.dp)
                                .testTag("all_tools_${tool.name.lowercase()}")
                        ) {
                            Column(
                                modifier = Modifier.padding(6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = toolIconFor(tool),
                                    contentDescription = tool.label,
                                    tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = tool.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    repeat(3 - rowTools.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }

        HorizontalDivider()
        Text("Estúdio: Foto, Filtros, Réguas & Referência", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilledTonalButton(onClick = { onClose(); onPickGallery() }, modifier = Modifier.weight(1f).height(50.dp), shape = RoundedCornerShape(16.dp)) {
                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Adicionar foto", maxLines = 1)
            }
            FilledTonalButton(onClick = { onClose(); onCaptureCamera() }, modifier = Modifier.weight(1f).height(50.dp), shape = RoundedCornerShape(16.dp)) {
                Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Câmera", maxLines = 1)
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilledTonalButton(onClick = { onClose(); onOpenExtractLineart() }, modifier = Modifier.weight(1f).height(50.dp), shape = RoundedCornerShape(16.dp)) {
                Icon(Icons.Rounded.Draw, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Extrair linha", maxLines = 1)
            }
            FilledTonalButton(onClick = { onClose(); onOpenRemoveBg() }, modifier = Modifier.weight(1f).height(50.dp), shape = RoundedCornerShape(16.dp)) {
                Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Remover fundo", maxLines = 1)
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = { onClose(); onOpenFilters() }, modifier = Modifier.weight(1f).height(48.dp), shape = RoundedCornerShape(16.dp)) {
                Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(5.dp))
                Text("Filtros", maxLines = 1)
            }
            OutlinedButton(onClick = { onClose(); onOpenSymmetry() }, modifier = Modifier.weight(1f).height(48.dp), shape = RoundedCornerShape(16.dp)) {
                Icon(Icons.Rounded.Straighten, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(5.dp))
                Text("Réguas", maxLines = 1)
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = { onClose(); onOpenCanvasDialog() }, modifier = Modifier.weight(1f).height(48.dp), shape = RoundedCornerShape(16.dp)) {
                Icon(Icons.Rounded.Crop, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(5.dp))
                Text("Tela (Giro/Tam.)", maxLines = 1)
            }
            OutlinedButton(onClick = { onClose(); onToggleReferenceWindow() }, modifier = Modifier.weight(1f).height(48.dp), shape = RoundedCornerShape(16.dp)) {
                Icon(Icons.Rounded.PictureInPictureAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(5.dp))
                Text("Referência", maxLines = 1)
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

enum class SaveAsFormat(val title: String, val subtitle: String) {
    NYART_PROJECT("Projeto Nyart (com camadas)", "Salva editável na Galeria do Nyart com todas as camadas."),
    PNG_TRANSPARENT("Imagem PNG (mantém transparência)", "Escolhe pasta/nome no aparelho preservando fundo transparente."),
    JPG_IMAGE("Imagem JPG (fundo branco)", "Arquivo leve para redes sociais (transparência vira branco).")
}

@Composable
fun SaveAsDialog(
    initialName: String,
    backgroundType: BackgroundType,
    onDismiss: () -> Unit,
    onSaveProjectAs: (String) -> Unit,
    onExportDocument: (fileName: String, asJpg: Boolean) -> Unit
) {
    var fileName by remember(initialName) { mutableStateOf(initialName) }
    var format by remember { mutableStateOf(SaveAsFormat.PNG_TRANSPARENT) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        icon = { Icon(Icons.Rounded.SaveAs, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Salvar como", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = fileName,
                    onValueChange = { fileName = it.take(80) },
                    label = { Text("Nome do arquivo ou projeto") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("save_as_name_input")
                )

                Text("Formato", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)

                SaveAsFormat.entries.forEach { option ->
                    val selected = format == option
                    val icon = when (option) {
                        SaveAsFormat.NYART_PROJECT -> Icons.Rounded.Folder
                        SaveAsFormat.PNG_TRANSPARENT -> Icons.Rounded.Image
                        SaveAsFormat.JPG_IMAGE -> Icons.Rounded.Image
                    }
                    Surface(
                        onClick = { format = option },
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(
                            if (selected) 2.dp else 1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("save_as_format_${option.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(icon, contentDescription = null, tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                            Column(Modifier.weight(1f)) {
                                Text(option.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                Text(option.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                if (backgroundType == BackgroundType.TRANSPARENT && format == SaveAsFormat.PNG_TRANSPARENT) {
                    Text(
                        "✨ PNG mantém o fundo transparente sem pintar branco por trás.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = fileName.trim().ifEmpty { "Nyart" }
                    when (format) {
                        SaveAsFormat.NYART_PROJECT -> onSaveProjectAs(clean)
                        SaveAsFormat.PNG_TRANSPARENT -> onExportDocument(clean, false)
                        SaveAsFormat.JPG_IMAGE -> onExportDocument(clean, true)
                    }
                    onDismiss()
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("save_as_confirm_button")
            ) {
                Text("Salvar agora")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
