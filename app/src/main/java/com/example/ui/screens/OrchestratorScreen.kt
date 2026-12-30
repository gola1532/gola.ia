package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.OrchestrationStep
import com.example.core.OrchestrationTask
import com.example.core.UiState
import com.example.ui.components.ConfidenceBadge
import com.example.ui.components.GolaGlassCard
import com.example.ui.components.GolaVerticalScrollbar
import com.example.ui.components.RichGolaText
import com.example.ui.components.golaMouseWheelScroll
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.ErrorCoralContainer
import com.example.ui.theme.IceSilver
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.WarningAmber

@Composable
fun OrchestratorScreen(
    orchestrationsState: UiState<List<OrchestrationTask>>,
    activeTaskId: String?,
    isRunning: Boolean,
    liveStepId: String?,
    liveOutput: String,
    errorMessage: String?,
    onStartTask: (String) -> Unit,
    onCancelTask: () -> Unit,
    onSelectTask: (String) -> Unit,
    onDeleteTask: (String) -> Unit,
    onClearError: () -> Unit
) {
    var goalText by remember { mutableStateOf("") }
    var expandedStepId by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val tasks = (orchestrationsState as? UiState.Success)?.data.orEmpty()
    val activeTask = tasks.firstOrNull { it.id == activeTaskId } ?: tasks.firstOrNull()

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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Psychology,
                            contentDescription = null,
                            tint = CyberCyan,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = "GOLA ORQUESTRADORA",
                            style = MaterialTheme.typography.headlineSmall,
                            color = PureWhite
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Divide metas complexas em etapas executáveis, produz os materiais reais e executa autoverificação de qualidade.",
                        style = MaterialTheme.typography.bodySmall,
                        color = IceSilver
                    )
                }
            }

            item {
                GolaGlassCard(
                    borderColor = ElectricBlue.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = goalText,
                            onValueChange = { goalText = it },
                            label = { Text("Descreva seu objetivo complexo") },
                            placeholder = { Text("Ex: Quero criar uma empresa de sucesso em software B2B...") },
                            minLines = 2,
                            maxLines = 4,
                            enabled = !isRunning,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CyberCyan,
                                unfocusedBorderColor = ObsidianBorder,
                                focusedTextColor = PureWhite,
                                unfocusedTextColor = PureWhite
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("orchestrator_goal_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isRunning) {
                                Button(
                                    onClick = onCancelTask,
                                    colors = ButtonDefaults.buttonColors(containerColor = ErrorCoralContainer),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("orchestrator_cancel_button")
                                ) {
                                    Icon(Icons.Outlined.StopCircle, contentDescription = null, tint = ErrorCoral)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Interromper execução", color = ErrorCoral)
                                }
                            } else {
                                Button(
                                    onClick = {
                                        if (goalText.isNotBlank()) {
                                            onStartTask(goalText)
                                            goalText = ""
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("orchestrator_start_button")
                                ) {
                                    Icon(Icons.Outlined.PlayArrow, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Planejar, Executar e Auditar")
                                }
                            }
                        }

                        if (!isRunning && goalText.isBlank()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    onClick = { goalText = "Criar um plano completo para lançar uma empresa digital lucrativa em 90 dias." },
                                    shape = RoundedCornerShape(50.dp),
                                    color = ObsidianGlass,
                                    border = BorderStroke(1.dp, ObsidianBorder)
                                ) {
                                    Text(
                                        text = "Criar empresa",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CyberCyan,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                    )
                                }
                                Surface(
                                    onClick = { goalText = "Arquitetar e planejar o MVP de um aplicativo de gestão financeira para autônomos." },
                                    shape = RoundedCornerShape(50.dp),
                                    color = ObsidianGlass,
                                    border = BorderStroke(1.dp, ObsidianBorder)
                                ) {
                                    Text(
                                        text = "MVP de App",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CyberCyan,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (errorMessage != null) {
                item {
                    Surface(
                        color = ErrorCoralContainer,
                        border = BorderStroke(1.dp, ErrorCoral.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(errorMessage, color = ErrorCoral, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            IconButton(onClick = onClearError) {
                                Icon(Icons.Outlined.Close, contentDescription = "Fechar erro", tint = ErrorCoral, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            if (activeTask != null) {
                item {
                    OrchestrationDashboardCard(
                        task = activeTask,
                        liveStepId = liveStepId,
                        liveOutput = liveOutput,
                        expandedStepId = expandedStepId,
                        onToggleStep = { id ->
                            expandedStepId = if (expandedStepId == id) null else id
                        }
                    )
                }
            }

            if (tasks.size > 1) {
                item {
                    Text(
                        text = "Execuções anteriores",
                        style = MaterialTheme.typography.titleSmall,
                        color = SlateMuted,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                items(tasks.filter { it.id != activeTask?.id }, key = { it.id }) { task ->
                    GolaGlassCard(
                        onClick = { onSelectTask(task.id) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = task.goal,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = PureWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${statusLabel(task.status)} · ${task.steps.count { it.status == "completed" }}/${task.steps.size} etapas · Nota ${task.qualityScore}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = IceSilver
                                )
                            }
                            IconButton(onClick = { onDeleteTask(task.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Excluir execução", tint = ErrorCoral, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }
        GolaVerticalScrollbar(
            listState = listState,
            modifier = Modifier.align(Alignment.CenterEnd)
        )
    }
}

@Composable
private fun OrchestrationDashboardCard(
    task: OrchestrationTask,
    liveStepId: String?,
    liveOutput: String,
    expandedStepId: String?,
    onToggleStep: (String) -> Unit
) {
    val completedCount = task.steps.count { it.status == "completed" }
    val progress = if (task.steps.isNotEmpty()) completedCount.toFloat() / task.steps.size else 0f

    GolaGlassCard(
        borderColor = when (task.status) {
            "completed" -> SuccessEmerald.copy(alpha = 0.55f)
            "running", "planning" -> ElectricBlue.copy(alpha = 0.7f)
            "error" -> ErrorCoral.copy(alpha = 0.5f)
            else -> ObsidianBorder
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = statusLabel(task.status),
                        style = MaterialTheme.typography.labelMedium,
                        color = when (task.status) {
                            "completed" -> SuccessEmerald
                            "error" -> ErrorCoral
                            else -> CyberCyan
                        }
                    )
                    Text(
                        text = task.goal,
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhite
                    )
                }
                if (task.qualityScore > 0) {
                    QualityScoreRing(score = task.qualityScore.toInt())
                }
            }

            LinearProgressIndicator(
                progress = { if (task.status == "completed") 1f else progress },
                color = if (task.status == "completed") SuccessEmerald else ElectricBlue,
                trackColor = ObsidianGlass,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50.dp))
            )

            if (task.summary.isNotBlank()) {
                Text(
                    text = task.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = IceSilver
                )
            }

            if (task.steps.isEmpty() && task.status == "planning") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = CyberCyan)
                    Text("Analisando objetivo e criando plano de etapas...", style = MaterialTheme.typography.bodySmall, color = CyberCyan)
                }
            }

            // Steps list
            task.steps.forEachIndexed { idx, step ->
                val isLive = step.stepId == liveStepId
                val isExpanded = expandedStepId == step.stepId || isLive
                OrchestrationStepRow(
                    index = idx + 1,
                    step = step,
                    isLive = isLive,
                    liveOutput = if (isLive) liveOutput else "",
                    expanded = isExpanded,
                    onToggle = { onToggleStep(step.stepId) }
                )
            }

            // Quality Verification Report
            if (task.status == "completed" || task.verificationNotes.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ObsidianVoid.copy(alpha = 0.75f),
                    border = BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Outlined.Verified, contentDescription = null, tint = SuccessEmerald, modifier = Modifier.size(18.dp))
                                Text("Autoverificação de Qualidade", style = MaterialTheme.typography.titleSmall, color = PureWhite)
                            }
                            ConfidenceBadge(task.confidence)
                        }
                        Text(
                            text = if (liveStepId == "audit") liveOutput else task.verificationNotes,
                            style = MaterialTheme.typography.bodySmall,
                            color = IceSilver
                        )
                        if (task.improvements.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Melhorias sugeridas:",
                                style = MaterialTheme.typography.labelMedium,
                                color = CyberCyan
                            )
                            task.improvements.forEach { imp ->
                                Text(
                                    text = "• $imp",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PureWhite.copy(alpha = 0.9f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OrchestrationStepRow(
    index: Int,
    step: OrchestrationStep,
    isLive: Boolean,
    liveOutput: String,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isLive) ObsidianGlass else ObsidianElevated,
        border = BorderStroke(1.dp, if (isLive) CyberCyan.copy(alpha = 0.6f) else ObsidianBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when {
                    step.status == "completed" -> Icon(
                        Icons.Outlined.CheckCircle,
                        contentDescription = "Etapa concluída",
                        tint = SuccessEmerald,
                        modifier = Modifier.size(20.dp)
                    )
                    isLive || step.status == "running" -> CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = CyberCyan
                    )
                    else -> Icon(
                        Icons.Outlined.RadioButtonUnchecked,
                        contentDescription = "Etapa pendente",
                        tint = SlateMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$index. ${step.title}",
                        style = MaterialTheme.typography.titleSmall,
                        color = PureWhite
                    )
                    Text(
                        text = "Ferramenta: ${step.tool}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyberCyan
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (expanded) "Recolher etapa" else "Expandir etapa",
                    tint = IceSilver
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 10.dp)) {
                    if (step.description.isNotBlank()) {
                        Text(
                            text = step.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateMuted
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                    val displayText = if (isLive && liveOutput.isNotBlank()) liveOutput else step.output
                    if (displayText.isNotBlank()) {
                        RichGolaText(content = displayText)
                    }
                }
            }
        }
    }
}

@Composable
private fun QualityScoreRing(score: Int) {
    val ringColor = when {
        score >= 80 -> SuccessEmerald
        score >= 60 -> WarningAmber
        else -> ErrorCoral
    }
    Box(
        modifier = Modifier.size(54.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(54.dp)) {
            drawArc(
                color = ObsidianGlass,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = 360f * (score.coerceIn(0, 100) / 100f),
                useCenter = false,
                style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
            )
        }
        Text(
            text = "$score",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = PureWhite
        )
    }
}

private fun statusLabel(status: String): String = when (status) {
    "planning" -> "PLANEJANDO ETAPAS"
    "running" -> "EXECUTANDO EM TEMPO REAL"
    "completed" -> "CONCLUÍDO E VERIFICADO"
    "cancelled" -> "CANCELADO"
    "error" -> "ERRO NA EXECUÇÃO"
    else -> status.uppercase()
}
