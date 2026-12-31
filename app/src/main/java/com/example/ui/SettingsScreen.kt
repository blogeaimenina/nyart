package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppSettings
import com.example.model.SyncStatus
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
    BackHandler(onBack = onBack)

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text("Configurações do Nyart") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Aparência / Tema
                SettingsSectionCard(
                    title = "Aparência",
                    icon = { Icon(Icons.Default.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                ) {
                    Text("Tema do aplicativo", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.themeMode == mode,
                                onClick = { onUpdateSettings { it.copy(themeMode = mode) } },
                                label = { Text(mode.label) },
                                modifier = Modifier.weight(1f).testTag("theme_mode_${mode.name.lowercase()}")
                            )
                        }
                    }
                }

                // 2. Caneta & Rejeição de Palma
                SettingsSectionCard(
                    title = "Caneta & Rejeição de Palma",
                    icon = { Icon(Icons.Default.PanTool, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) }
                ) {
                    SettingSwitchRow(
                        title = "Modo \"Só caneta\"",
                        subtitle = "Aceita apenas toques de caneta (STYLUS/ERASER) para desenhar",
                        checked = settings.stylusOnly,
                        testTag = "switch_stylus_only",
                        onCheckedChange = { v -> onUpdateSettings { it.copy(stylusOnly = v) } }
                    )

                    SettingSwitchRow(
                        title = "Ignorar palma da mão",
                        subtitle = "Ignora toques com área grande e bloqueia toques extras durante o traço",
                        checked = settings.palmRejection,
                        testTag = "switch_palm_rejection",
                        onCheckedChange = { v -> onUpdateSettings { it.copy(palmRejection = v) } }
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Sensibilidade da rejeição de palma", style = MaterialTheme.typography.labelLarge)
                            Text("${(settings.palmSensitivity * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium)
                        }
                        Slider(
                            value = settings.palmSensitivity,
                            onValueChange = { v -> onUpdateSettings { it.copy(palmSensitivity = v) } },
                            valueRange = 0f..1f,
                            enabled = settings.palmRejection,
                            modifier = Modifier.testTag("slider_palm_sensitivity")
                        )
                    }

                    SettingSwitchRow(
                        title = "Travar zoom ao pintar",
                        subtitle = "Inicia projetos com o zoom congelado para a página nunca se mexer",
                        checked = settings.lockZoomWhilePainting,
                        testTag = "switch_lock_zoom_painting",
                        onCheckedChange = { v -> onUpdateSettings { it.copy(lockZoomWhilePainting = v) } }
                    )

                    // Aviso honesto obrigatório sobre caneta nativa
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                Icons.Default.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                            Text(
                                text = stringResource(R.string.palm_honest_notice),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }

                // 3. Nuvem Gratuita & Sincronização (Firebase Auth + Firestore)
                SettingsSectionCard(
                    title = "Nuvem & Sincronização (PC + Tablet)",
                    icon = { Icon(Icons.Default.CloudSync, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary) }
                ) {
                    if (cloudState.userId == null) {
                        Text(
                            "O Nyart funciona 100% offline sem login. Se quiser sincronizar seus desenhos entre o tablet/celular e a versão web no PC, entre com sua conta Google.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = onGoogleSignIn,
                            enabled = !isSigningIn,
                            modifier = Modifier.fillMaxWidth().testTag("settings_google_sign_in_btn")
                        ) {
                            Text(if (isSigningIn) "Conectando..." else "Entrar com Google")
                        }
                    } else {
                        Text(
                            text = "Conectado como ${cloudState.userName ?: "Artista"}",
                            style = MaterialTheme.typography.titleSmall
                        )
                        if (!cloudState.userEmail.isNullOrBlank()) {
                            Text(
                                text = cloudState.userEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        val statusLabel = when (cloudState.syncStatus) {
                            SyncStatus.SYNCING -> "Status: Sincronizando..."
                            SyncStatus.SYNCED -> "Status: Tudo sincronizado na nuvem"
                            SyncStatus.PENDING_OFFLINE -> "Status: Fila offline (${cloudState.pendingCount} pendente(s))"
                            SyncStatus.ERROR -> "Erro: ${cloudState.cloudError ?: "tente novamente"}"
                            SyncStatus.LOCAL_ONLY -> "Status: Local"
                        }
                        Text(statusLabel, style = MaterialTheme.typography.bodySmall)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onSyncNow,
                                modifier = Modifier.weight(1f).testTag("settings_sync_now_btn")
                            ) {
                                Icon(Icons.Default.Sync, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Sincronizar")
                            }
                            OutlinedButton(
                                onClick = onGoogleSignOut,
                                modifier = Modifier.weight(1f).testTag("settings_sign_out_btn")
                            ) {
                                Icon(Icons.Default.Logout, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Sair")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    icon: @Composable () -> Unit,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                icon()
                Text(title, style = MaterialTheme.typography.titleMedium)
            }
            content()
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
