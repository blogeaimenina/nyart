package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.BackgroundType
import com.example.model.ToolType

enum class SaveAsFormat(val title: String, val subtitle: String) {
    NYART_PROJECT(
        title = "Projeto Nyart (editável)",
        subtitle = "Mantém todas as camadas, opacidade e fundo transparente para continuar depois."
    ),
    PNG(
        title = "PNG (com transparência)",
        subtitle = "Escolhe a pasta e salva imagem .png mantendo transparência real."
    ),
    JPG(
        title = "JPG (arquivo compacto)",
        subtitle = "Escolhe a pasta e salva imagem .jpg (fundo transparente vira branco)."
    )
}

/**
 * Diálogo "Salvar como": permite editar o nome e escolher o formato
 * (Projeto Nyart, PNG com transparência via CreateDocument ou JPG via CreateDocument).
 */
@Composable
fun SaveAsDialog(
    initialName: String,
    backgroundType: BackgroundType,
    onDismiss: () -> Unit,
    onSaveProjectAs: (name: String) -> Unit,
    onExportDocument: (fileName: String, asJpg: Boolean) -> Unit
) {
    var fileName by remember(initialName) { mutableStateOf(initialName) }
    var selectedFormat by remember { mutableStateOf(SaveAsFormat.PNG) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Salvar como", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = fileName,
                    onValueChange = { fileName = it.take(100) },
                    label = { Text("Nome do arquivo ou projeto") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_as_name_input")
                )

                Text(
                    "Escolha o formato",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )

                SaveAsFormat.entries.forEach { format ->
                    val isSelected = selectedFormat == format
                    val icon: ImageVector = when (format) {
                        SaveAsFormat.NYART_PROJECT -> Icons.Default.FolderCopy
                        SaveAsFormat.PNG -> Icons.Default.Image
                        SaveAsFormat.JPG -> Icons.Default.Photo
                    }

                    Surface(
                        onClick = { selectedFormat = format },
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        },
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_as_format_${format.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(24.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = format.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = format.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                if (selectedFormat == SaveAsFormat.JPG && backgroundType == BackgroundType.TRANSPARENT) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.75f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                Icons.Default.WarningAmber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Seu desenho está com fundo transparente. O formato JPG não aceita transparência e preencherá o fundo de branco. Escolha PNG para manter transparente.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = fileName.trim().ifEmpty { "Meu Desenho" }
                    when (selectedFormat) {
                        SaveAsFormat.NYART_PROJECT -> onSaveProjectAs(clean)
                        SaveAsFormat.PNG -> onExportDocument(clean, false)
                        SaveAsFormat.JPG -> onExportDocument(clean, true)
                    }
                },
                modifier = Modifier.testTag("confirm_save_as_btn")
            ) {
                Text(
                    when (selectedFormat) {
                        SaveAsFormat.NYART_PROJECT -> "Salvar projeto"
                        SaveAsFormat.PNG -> "Salvar PNG..."
                        SaveAsFormat.JPG -> "Salvar JPG..."
                    }
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

/**
 * Painel organizado "Ferramentas": reúne todas as canetas, pintura, formas/texto/adesivos
 * e ações de Foto (Adicionar foto, Câmera, Extrair linha, Remover fundo) com ótimo espaçamento.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AllToolsPanel(
    selectedTool: ToolType,
    onSelectTool: (ToolType) -> Unit,
    onPickGallery: () -> Unit,
    onCaptureCamera: () -> Unit,
    onExtractLineart: () -> Unit,
    onRemoveBackground: () -> Unit,
    modifier: Modifier = Modifier
) {
    val drawTools = listOf(
        ToolType.PEN, ToolType.PENCIL, ToolType.SOFT_BRUSH,
        ToolType.MARKER, ToolType.AIRBRUSH, ToolType.ERASER
    )
    val fillTools = listOf(ToolType.BUCKET, ToolType.EYEDROPPER)
    val stampTools = listOf(ToolType.SHAPE, ToolType.TEXT, ToolType.STICKER)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            "Todas as ferramentas",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        ToolCategorySection(
            title = "Canetas & Pincéis",
            tools = drawTools,
            selectedTool = selectedTool,
            onSelectTool = onSelectTool
        )

        ToolCategorySection(
            title = "Pintura & Cores",
            tools = fillTools,
            selectedTool = selectedTool,
            onSelectTool = onSelectTool
        )

        ToolCategorySection(
            title = "Formas, Texto & Adesivos",
            tools = stampTools,
            selectedTool = selectedTool,
            onSelectTool = onSelectTool
        )

        HorizontalDivider()

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                "Foto & Recorte",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PhotoActionTile(
                    icon = Icons.Default.AddPhotoAlternate,
                    label = "Adicionar foto (Galeria)",
                    onClick = onPickGallery,
                    tag = "alltools_gallery_btn"
                )
                PhotoActionTile(
                    icon = Icons.Default.CameraAlt,
                    label = "Adicionar foto (Câmera)",
                    onClick = onCaptureCamera,
                    tag = "alltools_camera_btn"
                )
                PhotoActionTile(
                    icon = Icons.Default.AutoFixHigh,
                    label = "Extrair linha",
                    onClick = onExtractLineart,
                    tag = "alltools_extract_btn"
                )
                PhotoActionTile(
                    icon = Icons.Default.ContentCut,
                    label = "Remover fundo",
                    onClick = onRemoveBackground,
                    tag = "alltools_removebg_btn"
                )
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ToolCategorySection(
    title: String,
    tools: List<ToolType>,
    selectedTool: ToolType,
    onSelectTool: (ToolType) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            tools.forEach { tool ->
                val selected = tool == selectedTool
                Surface(
                    onClick = { onSelectTool(tool) },
                    shape = RoundedCornerShape(16.dp),
                    color = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    },
                    border = BorderStroke(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.testTag("alltools_${tool.name.lowercase()}")
                ) {
                    Column(
                        modifier = Modifier
                            .width(96.dp)
                            .padding(vertical = 12.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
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
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PhotoActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    tag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
