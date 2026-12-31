package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AppSettings
import com.example.model.InputMode
import com.example.model.ThemeMode
import com.example.viewmodel.CloudUiState
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    cloudState: CloudUiState,
    isSigningIn: Boolean,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onGoogleSignIn: () -> Unit,
    onGoogleSignOut: () -> Unit,
    onSyncNow: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Configurações do Nyart", fontWeight = FontWeight.ExtraBold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 680.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Aparência
                SettingsCard(title = "Aparência", icon = Icons.Rounded.Palette) {
                    Text("Tema do aplicativo", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.themeMode == mode,
                                onClick = { onUpdateSettings { it.copy(themeMode = mode) } },
                                label = { Text(mode.label) },
                                modifier = Modifier.weight(1f).testTag("settings_theme_${mode.name.lowercase()}")
                            )
                        }
                    }
                }

                // Caneta, Toque, Estabilizador e Palma (otimizado para Redmi Pad 2)
                SettingsCard(title = "Caneta, Toque & Tablet", icon = Icons.Rounded.TouchApp) {
                    Text("Modo de entrada para desenhar", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        InputMode.entries.forEach { mode ->
                            val selected = settings.inputMode == mode
                            Surface(
                                onClick = { onUpdateSettings { it.copy(inputMode = mode) } },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                border = BorderStroke(
                                    if (selected) 2.dp else 1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier.fillMaxWidth().testTag("settings_input_${mode.name.lowercase()}")
                            ) {
                                Column(Modifier.padding(12.dp)) {
                                    Text(mode.label, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                    Text(mode.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }

                    HorizontalDivider()

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Estabilizador padrão do traço", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                        Text("${settings.defaultStabilizer} / 10", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(
                        value = settings.defaultStabilizer.toFloat(),
                        onValueChange = { v -> onUpdateSettings { it.copy(defaultStabilizer = v.roundToInt()) } },
                        valueRange = 0f..10f,
                        steps = 9
                    )

                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text("Rejeição de palma por software", fontWeight = FontWeight.Bold)
                            Text("Ignora toques largos acidentais ao apoiar a mão no tablet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = settings.palmRejection,
                            onCheckedChange = { on -> onUpdateSettings { it.copy(palmRejection = on) } }
                        )
                    }

                    if (settings.palmRejection) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Sensibilidade da rejeição", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            Text("${(settings.palmSensitivity * 100).roundToInt()}%", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                        }
                        Slider(
                            value = settings.palmSensitivity,
                            onValueChange = { v -> onUpdateSettings { it.copy(palmSensitivity = v) } },
                            valueRange = 0.1f..0.95f
                        )
                    }

                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text("Travar zoom ao abrir desenho", fontWeight = FontWeight.Bold)
                            Text("Evita mover ou girar a página sem querer enquanto pinta.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = settings.lockZoomWhilePainting,
                            onCheckedChange = { on -> onUpdateSettings { it.copy(lockZoomWhilePainting = on) } }
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(20.dp))
                            Text(
                                text = "Aviso sobre canetas: canetas capacitivas genéricas (sem Bluetooth/ponta ativa) são reconhecidas pelo Android como dedo, então a rejeição perfeita de palma e o modo \"Só caneta\" dependem de uma caneta ativa nativa compatível com o tablet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }

                // Backup opcional em nuvem
                if (cloudState.isFirebaseAvailable) {
                    SettingsCard(
                        title = "Backup opcional (Firebase)",
                        icon = if (cloudState.userId != null) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff
                    ) {
                        Text(
                            text = "O Nyart funciona 100% offline e salva seus projetos no aparelho. A sincronização opcional com Google/Firebase depende de o projeto Firebase estar configurado e conectado à internet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (cloudState.userId != null) {
                            Text("Conectado como: ${cloudState.userName ?: "Artista"} (${cloudState.userEmail ?: ""})", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(onClick = onSyncNow, shape = RoundedCornerShape(14.dp)) {
                                    Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Sincronizar agora")
                                }
                                OutlinedButton(onClick = onGoogleSignOut, shape = RoundedCornerShape(14.dp)) {
                                    Text("Sair")
                                }
                            }
                        } else {
                            Button(onClick = onGoogleSignIn, enabled = !isSigningIn, shape = RoundedCornerShape(14.dp)) {
                                Text(if (isSigningIn) "Conectando..." else "Entrar com Google (opcional)")
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Nyart v2.0.0 • 100% gratuito e offline • Feito para pintar e aprender a desenhar ✨",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
            }
            content()
        }
    }
}
