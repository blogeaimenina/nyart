package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.viewmodel.ReferenceWindowState
import kotlin.math.roundToInt

/**
 * Janela de Referência Flutuante (arrastável, minimizável e independente da arte):
 * Permite abrir uma foto de estudo/referência para copiar enquanto desenha,
 * SEM entrar nas camadas ou na imagem exportada.
 * Tocar na imagem captura a cor diretamente para o pincel!
 */
@Composable
fun ReferenceWindowOverlay(
    state: ReferenceWindowState,
    onPickReferenceImage: () -> Unit,
    onToggleCollapse: () -> Unit,
    onToggleGrayscale: () -> Unit,
    onToggleFlip: () -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onPickColorAt: (Float, Float) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!state.visible) return

    var offsetX by remember { mutableFloatStateOf(20f) }
    var offsetY by remember { mutableFloatStateOf(20f) }

    val grayscaleFilter = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        shadowElevation = 10.dp,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
        modifier = modifier
            .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
            .width(if (state.collapsed) 210.dp else 256.dp)
            .testTag("reference_window_card")
    ) {
        Column {
            // Barra arrastável
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f))
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            offsetX = (offsetX + dragAmount.x).coerceIn(-120f, 1200f)
                            offsetY = (offsetY + dragAmount.y).coerceIn(-40f, 900f)
                        }
                    }
                    .padding(start = 8.dp, end = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Rounded.DragIndicator,
                    contentDescription = "Arrastar referência",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Referência",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onToggleCollapse) {
                    Icon(
                        if (state.collapsed) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                        contentDescription = if (state.collapsed) "Expandir referência" else "Minimizar referência",
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = onClose, modifier = Modifier.testTag("reference_window_close")) {
                    Icon(Icons.Rounded.Close, contentDescription = "Fechar referência", modifier = Modifier.size(18.dp))
                }
            }

            if (!state.collapsed) {
                val bmp = state.bitmap
                if (bmp == null || bmp.isRecycled) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Abra uma imagem para estudar ou copiar. Ela nunca entra na arte salva!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onPickReferenceImage,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("reference_pick_image_button")
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Escolher imagem")
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(185.dp)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clipToBounds()
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .pointerInput(bmp, state.flippedH) {
                                detectTapGestures { offset ->
                                    val nx = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                    val ny = (offset.y / size.height.toFloat()).coerceIn(0f, 1f)
                                    onPickColorAt(nx, ny)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Imagem de referência (toque para capturar cor)",
                            contentScale = ContentScale.Fit,
                            colorFilter = if (state.grayscale) grayscaleFilter else null,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = state.zoom * (if (state.flippedH) -1f else 1f)
                                    scaleY = state.zoom
                                }
                        )
                    }
                    Text(
                        text = "Toque na foto para pegar a cor • Arraste o topo",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onPickReferenceImage) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = "Trocar foto", modifier = Modifier.size(19.dp))
                        }
                        IconButton(onClick = onZoomOut) {
                            Icon(Icons.Rounded.ZoomOut, contentDescription = "Afastar referência", modifier = Modifier.size(19.dp))
                        }
                        IconButton(onClick = onZoomIn) {
                            Icon(Icons.Rounded.ZoomIn, contentDescription = "Aproximar referência", modifier = Modifier.size(19.dp))
                        }
                        IconButton(onClick = onToggleFlip) {
                            Icon(
                                Icons.Rounded.Flip,
                                contentDescription = "Espelhar referência",
                                tint = if (state.flippedH) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        IconButton(onClick = onToggleGrayscale) {
                            Icon(
                                Icons.Rounded.Contrast,
                                contentDescription = "Preto e branco (valores)",
                                tint = if (state.grayscale) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
