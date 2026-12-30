package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.ActivityLog
import com.example.core.GolaModelProfile
import com.example.core.IntegrationStatus
import com.example.core.UiState
import com.example.core.UserProfile
import com.example.core.VoiceOption
import com.example.ui.components.GolaGlassCard
import com.example.ui.components.GolaVerticalScrollbar
import com.example.ui.components.golaMouseWheelScroll
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.ErrorCoralContainer
import com.example.ui.theme.IceSilver
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.WarningAmber

@Composable
fun SettingsScreen(
    profile: UserProfile,
    userEmail: String?,
    availableVoices: List<VoiceOption>,
    integrations: List<IntegrationStatus>,
    activityLogsState: UiState<List<ActivityLog>>,
    onSaveProfile: (UserProfile) -> Unit,
    onTestVoice: (String) -> Unit,
    onClearConversations: () -> Unit,
    onSignOut: () -> Unit
) {
    var name by remember(profile.assistantName) { mutableStateOf(profile.assistantName) }
    var personality by remember(profile.personality) { mutableStateOf(profile.personality) }
    var tone by remember(profile.tone) { mutableStateOf(profile.tone) }
    var detailLevel by remember(profile.detailLevel) { mutableStateOf(profile.detailLevel) }
    var selectedModel by remember(profile.modelId) { mutableStateOf(profile.modelId) }
    var selectedVoice by remember(profile.voiceName) { mutableStateOf(profile.voiceName) }
    var showClearConfirm by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(start = 10.dp, end = 26.dp, top = 8.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .align(Alignment.TopCenter)
                .golaMouseWheelScroll(listState, coroutineScope)
        ) {
            item {
                Column {
                    Text("Configurações & Segurança", style = MaterialTheme.typography.headlineLarge, color = PureWhite)
                    Text(
                        text = userEmail ?: "Conta Google conectada",
                        style = MaterialTheme.typography.bodySmall,
                        color = CyberCyan
                    )
                }
            }

            // Personalization
            item {
                GolaGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.Tune, contentDescription = null, tint = CyberCyan)
                            Text("Personalização da Assistente", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                        }
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Nome da assistente") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = personality,
                            onValueChange = { personality = it },
                            label = { Text("Personalidade") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = tone,
                            onValueChange = { tone = it },
                            label = { Text("Tom de voz") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text("Nível de detalhamento", style = MaterialTheme.typography.labelMedium, color = IceSilver)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf("objetivo" to "Objetivo", "equilibrado" to "Equilibrado", "aprofundado" to "Aprofundado")) { (id, label) ->
                                FilterChip(
                                    selected = detailLevel == id,
                                    onClick = { detailLevel = id },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ElectricBlue,
                                        selectedLabelColor = PureWhite
                                    )
                                )
                            }
                        }

                        Text("Roteador de Modelo Ativo", style = MaterialTheme.typography.labelMedium, color = IceSilver)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            GolaModelProfile.chatModels().forEach { model ->
                                Surface(
                                    onClick = { selectedModel = model.modelId },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selectedModel == model.modelId) ObsidianGlass else ObsidianElevated,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selectedModel == model.modelId) CyberCyan else ObsidianBorder
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(model.displayName, style = MaterialTheme.typography.titleSmall, color = PureWhite)
                                            Text(model.description, style = MaterialTheme.typography.bodySmall, color = IceSilver)
                                        }
                                        if (selectedModel == model.modelId) {
                                            Icon(Icons.Outlined.CheckCircle, contentDescription = "Modelo selecionado", tint = CyberCyan)
                                        }
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = {
                                onSaveProfile(
                                    profile.copy(
                                        assistantName = name,
                                        personality = personality,
                                        tone = tone,
                                        detailLevel = detailLevel,
                                        modelId = selectedModel,
                                        voiceName = selectedVoice
                                    )
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("save_settings_button")
                        ) {
                            Text("Salvar personalização")
                        }
                    }
                }
            }

            // Voice & Privacy toggles
            item {
                GolaGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.VolumeUp, contentDescription = null, tint = CyberCyan)
                            Text("Voz & Privacidade", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                        }

                        ToggleRow(
                            title = "Leitura automática das respostas",
                            subtitle = "Reproduz em voz alta em português ao finalizar cada resposta.",
                            checked = profile.autoSpeak,
                            onChange = { onSaveProfile(profile.copy(autoSpeak = it)) }
                        )
                        ToggleRow(
                            title = "Memória persistente",
                            subtitle = "Usa apenas memórias explicitamente salvas por você.",
                            checked = profile.memoryEnabled,
                            onChange = { onSaveProfile(profile.copy(memoryEnabled = it)) }
                        )
                        ToggleRow(
                            title = "Histórico de auditoria",
                            subtitle = "Registra atividades importantes na sua conta isolada.",
                            checked = profile.activityLogEnabled,
                            onChange = { onSaveProfile(profile.copy(activityLogEnabled = it)) }
                        )

                        if (availableVoices.isNotEmpty()) {
                            Text("Vozes disponíveis no aparelho (PT)", style = MaterialTheme.typography.labelMedium, color = IceSilver)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(availableVoices, key = { it.id }) { voice ->
                                    FilterChip(
                                        selected = selectedVoice == voice.id,
                                        onClick = {
                                            selectedVoice = voice.id
                                            onSaveProfile(profile.copy(voiceName = voice.id))
                                        },
                                        label = { Text(voice.label) }
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = { onTestVoice("Olá! Eu sou a ${name.ifBlank { "GOLA" }}, sua inteligência artificial pessoal.") }
                            ) {
                                Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Testar voz")
                            }
                        }
                    }
                }
            }

            // Honest Integration Status Board
            item {
                GolaGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.Security, contentDescription = null, tint = CyberCyan)
                            Text("Status Real das Integrações", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                        }
                        integrations.forEach { st ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ObsidianElevated,
                                border = BorderStroke(1.dp, if (st.active) SuccessEmerald.copy(alpha = 0.35f) else WarningAmber.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = if (st.active) Icons.Outlined.CheckCircle else Icons.Outlined.Info,
                                        contentDescription = null,
                                        tint = if (st.active) SuccessEmerald else WarningAmber,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "${st.name} · ${st.statusLabel}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = PureWhite
                                        )
                                        Text(st.detail, style = MaterialTheme.typography.bodySmall, color = IceSilver)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Recent Audit Activity
            item {
                val logs = (activityLogsState as? UiState.Success)?.data.orEmpty()
                if (logs.isNotEmpty()) {
                    GolaGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Atividade Recente", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                            logs.take(8).forEach { log ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(log.action, style = MaterialTheme.typography.bodySmall, color = PureWhite)
                                        Text(log.detail, style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                                    }
                                    Text(log.module, style = MaterialTheme.typography.labelSmall, color = CyberCyan)
                                }
                            }
                        }
                    }
                }
            }

            // Danger Zone & Sign Out
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showClearConfirm = true },
                        border = BorderStroke(1.dp, ErrorCoral.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("clear_conversations_button")
                    ) {
                        Icon(Icons.Outlined.DeleteForever, contentDescription = null, tint = ErrorCoral, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Apagar conversas", color = ErrorCoral)
                    }
                    Button(
                        onClick = onSignOut,
                        colors = ButtonDefaults.buttonColors(containerColor = ObsidianGlass),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, tint = PureWhite, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sair", color = PureWhite)
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
        GolaVerticalScrollbar(
            listState = listState,
            modifier = Modifier.align(Alignment.CenterEnd)
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = ObsidianElevated,
            title = { Text("Apagar todas as conversas?", color = PureWhite) },
            text = {
                Text(
                    "Esta ação remove permanentemente seu histórico de conversas. Suas memórias salvas não serão afetadas.",
                    color = IceSilver
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearConfirm = false
                        onClearConversations()
                    }
                ) {
                    Text("Apagar", color = ErrorCoral)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("Cancelar", color = PureWhite)
                }
            }
        )
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = PureWhite)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = IceSilver)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
