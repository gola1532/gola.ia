package com.example.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.MemoryCategory
import com.example.core.MemoryItem
import com.example.core.UiState
import com.example.core.UserProfile
import com.example.ui.components.GolaGlassCard
import com.example.ui.components.GolaVerticalScrollbar
import com.example.ui.components.golaMouseWheelScroll
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.IceSilver
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SuccessEmerald

@Composable
fun MemoryScreen(
    profile: UserProfile,
    memoriesState: UiState<List<MemoryItem>>,
    onToggleGlobalMemory: (Boolean) -> Unit,
    onSaveMemory: (MemoryCategory, String, String) -> Unit,
    onUpdateMemory: (MemoryItem, MemoryCategory, String, String, Boolean) -> Unit,
    onDeleteMemory: (String) -> Unit
) {
    var selectedCategory by remember { mutableStateOf<MemoryCategory?>(null) }
    var showEditorDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<MemoryItem?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .align(Alignment.TopCenter)
                .padding(horizontal = 10.dp)
        ) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Central de Memória",
                style = MaterialTheme.typography.headlineLarge,
                color = PureWhite
            )
            Text(
                text = "Informações autorizadas para continuidade inteligente entre conversas.",
                style = MaterialTheme.typography.bodySmall,
                color = IceSilver
            )
            Spacer(modifier = Modifier.height(14.dp))

            GolaGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (profile.memoryEnabled) "Memória inteligente ativa" else "Memória pausada",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (profile.memoryEnabled) SuccessEmerald else SlateMuted
                        )
                        Text(
                            text = "Dados sensíveis nunca são salvos sem sua autorização explícita.",
                            style = MaterialTheme.typography.bodySmall,
                            color = IceSilver
                        )
                    }
                    Switch(
                        checked = profile.memoryEnabled,
                        onCheckedChange = onToggleGlobalMemory,
                        modifier = Modifier.testTag("memory_global_switch")
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("Todas") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricBlue,
                            selectedLabelColor = PureWhite
                        )
                    )
                }
                items(MemoryCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricBlue,
                            selectedLabelColor = PureWhite
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            when (memoriesState) {
                is UiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = ElectricBlue)
                    }
                }
                is UiState.Error -> {
                    Text(
                        text = memoriesState.message,
                        color = ErrorCoral,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(16.dp)
                    )
                }
                is UiState.Success -> {
                    val filtered = if (selectedCategory == null) memoriesState.data
                    else memoriesState.data.filter { it.category == selectedCategory?.id }

                    if (filtered.isEmpty()) {
                        GolaGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Memory,
                                    contentDescription = null,
                                    tint = CyberCyan,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    text = "Nenhuma memória salva ainda",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PureWhite
                                )
                                Text(
                                    text = "Adicione suas metas, preferências ou projetos usando o botão + para que a GOLA personalize cada resposta.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = IceSilver
                                )
                            }
                        }
                    } else {
                        val listState = rememberLazyListState()
                        val coroutineScope = rememberCoroutineScope()
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            LazyColumn(
                                state = listState,
                                contentPadding = PaddingValues(start = 0.dp, end = 24.dp, bottom = 96.dp, top = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .golaMouseWheelScroll(listState, coroutineScope)
                            ) {
                                items(filtered, key = { it.id }) { item ->
                                    MemoryCard(
                                        item = item,
                                        onToggleEnabled = { checked ->
                                            onUpdateMemory(
                                                item,
                                                MemoryCategory.fromId(item.category),
                                                item.title,
                                                item.content,
                                                checked
                                            )
                                        },
                                        onEdit = {
                                            editingItem = item
                                            showEditorDialog = true
                                        },
                                        onDelete = { onDeleteMemory(item.id) }
                                    )
                                }
                            }
                            GolaVerticalScrollbar(
                                listState = listState,
                                modifier = Modifier.align(Alignment.CenterEnd)
                            )
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                editingItem = null
                showEditorDialog = true
            },
            containerColor = ElectricBlue,
            contentColor = PureWhite,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(18.dp)
                .testTag("add_memory_fab")
        ) {
            Icon(Icons.Outlined.Add, contentDescription = "Adicionar memória")
        }
    }

    if (showEditorDialog) {
        MemoryEditorDialog(
            existing = editingItem,
            onDismiss = { showEditorDialog = false },
            onSave = { cat, title, content ->
                val item = editingItem
                if (item == null) {
                    onSaveMemory(cat, title, content)
                } else {
                    onUpdateMemory(item, cat, title, content, item.enabled)
                }
                showEditorDialog = false
            }
        )
    }
}

@Composable
private fun MemoryCard(
    item: MemoryItem,
    onToggleEnabled: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val category = MemoryCategory.fromId(item.category)
    GolaGlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = ObsidianGlass
                ) {
                    Text(
                        text = category.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = CyberCyan,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Switch(
                    checked = item.enabled,
                    onCheckedChange = onToggleEnabled
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (item.enabled) PureWhite else SlateMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = item.content,
                style = MaterialTheme.typography.bodyMedium,
                color = if (item.enabled) IceSilver else SlateMuted
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Origem: ${item.source}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateMuted
                )
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Editar memória",
                            tint = IceSilver,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Excluir memória",
                            tint = ErrorCoral,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MemoryEditorDialog(
    existing: MemoryItem?,
    onDismiss: () -> Unit,
    onSave: (MemoryCategory, String, String) -> Unit
) {
    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var content by remember { mutableStateOf(existing?.content.orEmpty()) }
    var category by remember {
        mutableStateOf(
            existing?.let { MemoryCategory.fromId(it.category) } ?: MemoryCategory.PREFERENCIA
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        title = {
            Text(
                text = if (existing == null) "Nova memória" else "Editar memória",
                color = PureWhite
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(MemoryCategory.entries) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Título curto") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Informação para lembrar") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (title.isNotBlank() && content.isNotBlank()) {
                        onSave(category, title, content)
                    }
                },
                modifier = Modifier.testTag("save_memory_confirm_button")
            ) {
                Text("Salvar", color = CyberCyan)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = IceSilver)
            }
        }
    )
}
