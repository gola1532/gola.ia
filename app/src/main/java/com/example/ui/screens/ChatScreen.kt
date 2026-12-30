package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BusinessCenter
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MicOff
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch
import com.example.core.GolaMessage
import com.example.core.GolaModule
import com.example.core.MemorySuggestion
import com.example.core.UiState
import com.example.core.UserProfile
import com.example.ui.components.ConfidenceBadge
import com.example.ui.components.GolaGlassCard
import com.example.ui.components.GolaOrbAvatar
import com.example.ui.components.GolaScrollStepButtons
import com.example.ui.components.GolaVerticalScrollbar
import com.example.ui.components.HeroBannerBackground
import com.example.ui.components.RichGolaText
import com.example.ui.components.copyTextToClipboard
import com.example.ui.components.decodeSampledBitmap
import com.example.ui.components.golaMouseWheelScroll
import com.example.ui.components.readTextFromUri
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueDim
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.ErrorCoralContainer
import com.example.ui.theme.IceSilver
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SuccessEmerald

@Composable
fun ChatScreen(
    profile: UserProfile,
    activeModule: GolaModule,
    messagesState: UiState<List<GolaMessage>>,
    streamingReply: String,
    isGenerating: Boolean,
    chatError: String?,
    pendingMemorySuggestion: MemorySuggestion?,
    isListening: Boolean,
    isSpeaking: Boolean,
    partialTranscript: String,
    voiceError: String?,
    isFullScreen: Boolean = false,
    isImeVisible: Boolean = false,
    bottomInsetHandled: Boolean = true,
    onSelectModule: (GolaModule) -> Unit,
    onSendMessage: (String, Bitmap?, String?, String?) -> Unit,
    onStopGeneration: () -> Unit,
    onClearError: () -> Unit,
    onStartOrchestratorWithGoal: (String) -> Unit,
    onAcceptMemory: () -> Unit,
    onDismissMemory: () -> Unit,
    onStartVoiceInput: ((String) -> Unit) -> Unit,
    onStopVoiceInput: () -> Unit,
    onSpeakText: (String) -> Unit,
    onStopSpeaking: () -> Unit,
    onClearVoiceError: () -> Unit
) {
    val context = LocalContext.current
    var inputText by remember { mutableStateOf("") }
    var attachedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var attachedLabel by remember { mutableStateOf<String?>(null) }
    var attachedFileText by remember { mutableStateOf<String?>(null) }
    var permissionDeniedNote by remember { mutableStateOf(false) }
    var showToolsMenu by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val isDragged by listState.interactionSource.collectIsDraggedAsState()
    var isScrollbarDragging by remember { mutableStateOf(false) }
    var autoFollowBottom by remember { mutableStateOf(true) }

    val scrollUpDetector = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                // When user drags/scrolls UP to read earlier content, stop forcing scroll to bottom.
                if (source == NestedScrollSource.UserInput && available.y > 0f) {
                    autoFollowBottom = false
                }
                return Offset.Zero
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val bmp = decodeSampledBitmap(context, uri, maxDim = 1024)
            if (bmp != null) {
                attachedBitmap = bmp
                attachedFileText = null
                attachedLabel = "Imagem anexada"
            }
        }
    }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val text = readTextFromUri(context, uri)
            if (!text.isNullOrBlank()) {
                attachedFileText = text
                attachedBitmap = null
                attachedLabel = uri.lastPathSegment?.substringAfterLast('/') ?: "Documento"
            }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDeniedNote = false
            onStartVoiceInput { recognized ->
                autoFollowBottom = true
                inputText = recognized
                onSendMessage(recognized, attachedBitmap, attachedLabel, attachedFileText)
                inputText = ""
                attachedBitmap = null
                attachedFileText = null
                attachedLabel = null
            }
        } else {
            permissionDeniedNote = true
        }
    }

    val messages = (messagesState as? UiState.Success)?.data.orEmpty()
    val lastListIndex = (messages.size + (if (isGenerating) 1 else 0)) // points to bottom_anchor Spacer item

    val isAtBottom by remember {
        derivedStateOf {
            !listState.canScrollForward
        }
    }

    LaunchedEffect(isAtBottom, isDragged, isScrollbarDragging) {
        if (isAtBottom && !isDragged && !isScrollbarDragging) {
            autoFollowBottom = true
        }
    }

    // Scroll to the bottom when a new message arrives ONLY if the user hasn't scrolled up to read.
    LaunchedEffect(messages.size) {
        if (autoFollowBottom && !isDragged && !isScrollbarDragging && messages.isNotEmpty()) {
            listState.animateScrollToItem(lastListIndex)
        }
    }

    // While streaming, follow the output ONLY when autoFollowBottom is active and user isn't dragging.
    LaunchedEffect(streamingReply, isGenerating) {
        if (isGenerating && autoFollowBottom && !isDragged && !isScrollbarDragging && messages.isNotEmpty()) {
            listState.scrollToItem(lastListIndex)
        }
    }

    val bottomInsets = if (bottomInsetHandled) {
        WindowInsets.ime
    } else {
        WindowInsets.navigationBars.union(WindowInsets.ime)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(bottomInsets)
    ) {
        // Active Module Switcher Strip (hidden in full-screen or while typing to maximize reading area)
        AnimatedVisibility(visible = !isFullScreen && !isImeVisible) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val quickModules = listOf(
                    GolaModule.CHAT,
                    GolaModule.RESEARCH,
                    GolaModule.BUSINESS,
                    GolaModule.MATH,
                    GolaModule.CODING,
                    GolaModule.MULTIMEDIA,
                    GolaModule.VOICE
                )
                items(quickModules) { mod ->
                    FilterChip(
                        selected = activeModule == mod,
                        onClick = { onSelectModule(mod) },
                        label = { Text(mod.shortLabel, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = ObsidianSurface,
                            labelColor = IceSilver,
                            selectedContainerColor = ElectricBlueDim,
                            selectedLabelColor = CyberCyan
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = activeModule == mod,
                            borderColor = ObsidianBorder,
                            selectedBorderColor = ElectricBlue
                        )
                    )
                }
            }
        }

        // Main Messages Area
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (messages.isEmpty() && !isGenerating) {
                ChatWelcomeView(
                    assistantName = profile.assistantName,
                    activeModule = activeModule,
                    topPadding = if (isFullScreen) 52.dp else 8.dp,
                    onSelectPrompt = { prompt ->
                        autoFollowBottom = true
                        onSendMessage(prompt, null, null, null)
                    },
                    onOpenOrchestrator = {
                        onStartOrchestratorWithGoal(
                            "Quero criar uma empresa de tecnologia B2B escalável com foco no mercado brasileiro."
                        )
                    }
                )
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(
                        start = 6.dp,
                        end = 26.dp,
                        top = if (isFullScreen) 52.dp else 6.dp,
                        bottom = 6.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .align(Alignment.TopCenter)
                        .nestedScroll(scrollUpDetector)
                        .golaMouseWheelScroll(
                            listState = listState,
                            coroutineScope = coroutineScope,
                            onUserScrollUp = { autoFollowBottom = false }
                        )
                ) {
                    items(messages, key = { it.id }) { msg ->
                        MessageBubble(
                            message = msg,
                            isSpeaking = isSpeaking,
                            onSpeak = { onSpeakText(msg.content) },
                            onStopSpeak = onStopSpeaking,
                            onCopy = { copyTextToClipboard(context, msg.content) }
                        )
                    }

                    if (isGenerating) {
                        item(key = "streaming_bubble") {
                            StreamingAssistantBubble(
                                text = streamingReply,
                                modelLabel = profile.modelId,
                                onStop = onStopGeneration
                            )
                        }
                    }

                    item(key = "bottom_anchor") {
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }

                // Always-reachable interactive vertical scrollbar on the right edge (mouse & touch)
                GolaVerticalScrollbar(
                    listState = listState,
                    onUserScrollUp = { autoFollowBottom = false },
                    onDragStateChange = { dragging -> isScrollbarDragging = dragging },
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(top = if (isFullScreen) 48.dp else 0.dp)
                )

                // Mouse- and touch-friendly Up / Down scroll step buttons
                GolaScrollStepButtons(
                    listState = listState,
                    onUserScrollUp = { autoFollowBottom = false },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(
                            end = 28.dp,
                            bottom = if (!isAtBottom && (messages.isNotEmpty() || isGenerating)) 68.dp else 10.dp
                        )
                )

                // Floating button to jump back down when scrolled up to read earlier messages
                androidx.compose.animation.AnimatedVisibility(
                    visible = !isAtBottom && (messages.isNotEmpty() || isGenerating),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 28.dp, bottom = 10.dp)
                ) {
                    Surface(
                        onClick = {
                            autoFollowBottom = true
                            coroutineScope.launch {
                                listState.animateScrollToItem(lastListIndex)
                            }
                        },
                        shape = RoundedCornerShape(50.dp),
                        color = ElectricBlue,
                        shadowElevation = 6.dp,
                        border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.7f)),
                        modifier = Modifier.testTag("scroll_to_bottom_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ArrowDownward,
                                contentDescription = "Ir para o final da conversa",
                                tint = PureWhite,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = if (isGenerating) "Nova resposta" else "Ir para o final",
                                style = MaterialTheme.typography.labelLarge,
                                color = PureWhite
                            )
                        }
                    }
                }
            }
        }

        // Pending Memory Suggestion (Explicit Authorization Required)
        AnimatedVisibility(visible = pendingMemorySuggestion != null) {
            pendingMemorySuggestion?.let { suggestion ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ObsidianGlass,
                    border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Memory,
                            contentDescription = null,
                            tint = CyberCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Salvar na memória?",
                                style = MaterialTheme.typography.titleSmall,
                                color = PureWhite
                            )
                            Text(
                                text = "${suggestion.title}: ${suggestion.content}",
                                style = MaterialTheme.typography.bodySmall,
                                color = IceSilver,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        TextButton(onClick = onDismissMemory) {
                            Text("Não", color = SlateMuted)
                        }
                        TextButton(onClick = onAcceptMemory) {
                            Text("Salvar", color = CyberCyan)
                        }
                    }
                }
            }
        }

        // Live Voice Transcript Bar
        AnimatedVisibility(visible = isListening || isSpeaking || voiceError != null || permissionDeniedNote) {
            Surface(
                color = if (voiceError != null || permissionDeniedNote) ErrorCoralContainer else ObsidianGlass,
                border = BorderStroke(
                    1.dp,
                    if (voiceError != null || permissionDeniedNote) ErrorCoral.copy(alpha = 0.5f)
                    else ElectricBlue.copy(alpha = 0.5f)
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Outlined.GraphicEq else Icons.Outlined.VolumeUp,
                        contentDescription = null,
                        tint = if (voiceError != null || permissionDeniedNote) ErrorCoral else CyberCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = when {
                            permissionDeniedNote -> "Permissão de microfone negada. Ative nas configurações do aparelho para falar."
                            voiceError != null -> voiceError
                            isListening -> partialTranscript.ifBlank { "Ouvindo você em português..." }
                            else -> "GOLA.IA falando..."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = PureWhite,
                        modifier = Modifier.weight(1f)
                    )
                    if (isSpeaking) {
                        TextButton(onClick = onStopSpeaking) {
                            Text("Parar", color = CyberCyan)
                        }
                    } else if (voiceError != null || permissionDeniedNote) {
                        IconButton(onClick = {
                            permissionDeniedNote = false
                            onClearVoiceError()
                        }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Fechar aviso", tint = PureWhite, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        // Error Banner
        AnimatedVisibility(visible = chatError != null) {
            chatError?.let { err ->
                Surface(
                    color = ErrorCoralContainer,
                    border = BorderStroke(1.dp, ErrorCoral.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = ErrorCoral,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onClearError) {
                            Icon(Icons.Outlined.Close, contentDescription = "Fechar erro", tint = ErrorCoral, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        // Attachment Preview Pill
        AnimatedVisibility(visible = attachedBitmap != null || attachedFileText != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = ObsidianGlass,
                    border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        attachedBitmap?.let { bmp ->
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Prévia da imagem anexada",
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                                contentScale = ContentScale.Crop
                            )
                        }
                        Text(
                            text = attachedLabel ?: "Anexo pronto",
                            style = MaterialTheme.typography.bodySmall,
                            color = PureWhite
                        )
                        IconButton(
                            onClick = {
                                attachedBitmap = null
                                attachedFileText = null
                                attachedLabel = null
                            }
                        ) {
                            Icon(Icons.Outlined.Close, contentDescription = "Remover anexo", tint = IceSilver, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        // Expandable Tools Strip (keeps composer compact until user needs attachments or orchestrator)
        AnimatedVisibility(visible = showToolsMenu) {
            Surface(
                color = ObsidianGlass,
                border = BorderStroke(1.dp, ObsidianBorder),
                shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp)
            ) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = false,
                            onClick = {
                                showToolsMenu = false
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            leadingIcon = {
                                Icon(Icons.Outlined.Image, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(18.dp))
                            },
                            label = { Text("Imagem", style = MaterialTheme.typography.labelMedium, color = PureWhite) },
                            modifier = Modifier.testTag("attach_image_button")
                        )
                    }
                    item {
                        FilterChip(
                            selected = false,
                            onClick = {
                                showToolsMenu = false
                                documentPickerLauncher.launch(
                                    arrayOf("text/*", "application/json", "text/csv")
                                )
                            },
                            leadingIcon = {
                                Icon(Icons.Outlined.AttachFile, contentDescription = null, tint = IceSilver, modifier = Modifier.size(18.dp))
                            },
                            label = { Text("Arquivo", style = MaterialTheme.typography.labelMedium, color = PureWhite) },
                            modifier = Modifier.testTag("attach_file_button")
                        )
                    }
                    item {
                        FilterChip(
                            selected = false,
                            onClick = {
                                showToolsMenu = false
                                val goal = inputText.trim().ifBlank {
                                    "Estruturar um plano completo de crescimento estratégico para o meu negócio."
                                }
                                inputText = ""
                                onStartOrchestratorWithGoal(goal)
                            },
                            leadingIcon = {
                                Icon(Icons.Outlined.Psychology, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(18.dp))
                            },
                            label = { Text("Orquestradora", style = MaterialTheme.typography.labelMedium, color = PureWhite) },
                            modifier = Modifier.testTag("launch_orchestrator_button")
                        )
                    }
                }
            }
        }

        // Compact Single-Row Bottom Composer Surface
        Surface(
            color = ObsidianSurface,
            border = BorderStroke(1.dp, ObsidianBorder.copy(alpha = 0.8f)),
            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = { showToolsMenu = !showToolsMenu },
                    modifier = Modifier.testTag("toggle_tools_button")
                ) {
                    Icon(
                        imageVector = if (showToolsMenu) Icons.Outlined.Close else Icons.Outlined.Add,
                        contentDescription = if (showToolsMenu) "Fechar ferramentas" else "Abrir ferramentas e anexos",
                        tint = if (showToolsMenu) CyberCyan else IceSilver,
                        modifier = Modifier.size(24.dp)
                    )
                }

                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    textStyle = MaterialTheme.typography.bodyLarge,
                    placeholder = {
                        Text(
                            text = "Pergunte à ${profile.assistantName}...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SlateMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    maxLines = 4,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricBlue,
                        unfocusedBorderColor = ObsidianBorder,
                        focusedContainerColor = ObsidianElevated,
                        unfocusedContainerColor = ObsidianElevated,
                        focusedTextColor = PureWhite,
                        unfocusedTextColor = PureWhite
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_message_input")
                )

                IconButton(
                    onClick = {
                        if (isListening) {
                            onStopVoiceInput()
                        } else {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                onStartVoiceInput { recognized ->
                                    autoFollowBottom = true
                                    onSendMessage(recognized, attachedBitmap, attachedLabel, attachedFileText)
                                    attachedBitmap = null
                                    attachedFileText = null
                                    attachedLabel = null
                                }
                            } else {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    },
                    modifier = Modifier.testTag("voice_mic_button")
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Outlined.MicOff else Icons.Outlined.Mic,
                        contentDescription = if (isListening) "Parar microfone" else "Falar por voz",
                        tint = if (isListening) ErrorCoral else ElectricBlue,
                        modifier = Modifier.size(23.dp)
                    )
                }

                if (isGenerating) {
                    IconButton(
                        onClick = onStopGeneration,
                        modifier = Modifier
                            .background(ErrorCoralContainer, CircleShape)
                            .testTag("stop_generation_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.StopCircle,
                            contentDescription = "Parar resposta",
                            tint = ErrorCoral,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                } else {
                    IconButton(
                        onClick = {
                            val textToSend = inputText
                            val bmp = attachedBitmap
                            val label = attachedLabel
                            val fileText = attachedFileText
                            if (textToSend.isNotBlank() || bmp != null || !fileText.isNullOrBlank()) {
                                autoFollowBottom = true
                                showToolsMenu = false
                                inputText = ""
                                attachedBitmap = null
                                attachedLabel = null
                                attachedFileText = null
                                onSendMessage(textToSend, bmp, label, fileText)
                            }
                        },
                        modifier = Modifier
                            .background(ElectricBlue, CircleShape)
                            .testTag("send_message_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Send,
                            contentDescription = "Enviar mensagem",
                            tint = PureWhite,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatWelcomeView(
    assistantName: String,
    activeModule: GolaModule,
    topPadding: Dp = 8.dp,
    onSelectPrompt: (String) -> Unit,
    onOpenOrchestrator: () -> Unit
) {
    val welcomeListState = rememberLazyListState()
    val welcomeScope = rememberCoroutineScope()
    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = welcomeListState,
            contentPadding = PaddingValues(start = 10.dp, end = 26.dp, top = topPadding, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .golaMouseWheelScroll(welcomeListState, welcomeScope)
        ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(ObsidianElevated, Color(0xFF0A1F42), ObsidianVoid)
                        )
                    )
            ) {
                HeroBannerBackground(alpha = 0.42f)
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        GolaOrbAvatar(size = 54.dp, pulsing = true)
                        Column {
                            Text(
                                text = "Olá, eu sou a $assistantName",
                                style = MaterialTheme.typography.headlineSmall,
                                color = PureWhite
                            )
                            Text(
                                text = activeModule.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = CyberCyan
                            )
                        }
                    }
                    Text(
                        text = activeModule.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = IceSilver
                    )
                    OutlinedButton(
                        onClick = onOpenOrchestrator,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.6f)),
                        modifier = Modifier.testTag("welcome_orchestrator_cta")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Psychology,
                            contentDescription = null,
                            tint = CyberCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Abrir GOLA Orquestradora", color = PureWhite)
                    }
                }
            }
        }

        item {
            Text(
                text = "Sugestões inteligentes",
                style = MaterialTheme.typography.titleSmall,
                color = SlateMuted
            )
        }

        val starters = listOf(
            Triple(Icons.Outlined.BusinessCenter, "Estratégia empresarial", GolaModule.BUSINESS.samplePrompt),
            Triple(Icons.Outlined.TravelExplore, "Relatório comparativo", GolaModule.RESEARCH.samplePrompt),
            Triple(Icons.Outlined.Calculate, "Probabilidade e estatística", GolaModule.MATH.samplePrompt),
            Triple(Icons.Outlined.Code, "Arquitetura de software", GolaModule.CODING.samplePrompt)
        )
        items(starters) { (icon, title, prompt) ->
            StarterPromptCard(
                icon = icon,
                title = title,
                prompt = prompt,
                onClick = { onSelectPrompt(prompt) }
            )
        }
        }
        GolaVerticalScrollbar(
            listState = welcomeListState,
            modifier = Modifier.align(Alignment.CenterEnd)
        )
    }
}

@Composable
private fun StarterPromptCard(
    icon: ImageVector,
    title: String,
    prompt: String,
    onClick: () -> Unit
) {
    GolaGlassCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(ObsidianGlass, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = PureWhite)
                Text(
                    prompt,
                    style = MaterialTheme.typography.bodySmall,
                    color = IceSilver,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun MessageBubble(
    message: GolaMessage,
    isSpeaking: Boolean,
    onSpeak: () -> Unit,
    onStopSpeak: () -> Unit,
    onCopy: () -> Unit
) {
    val isUser = message.role == "user"
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        if (isUser) {
            Surface(
                shape = RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp),
                color = ElectricBlueDim,
                border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.55f)),
                modifier = Modifier.padding(start = 24.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    if (message.hasAttachment && message.attachmentLabel.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = ObsidianVoid.copy(alpha = 0.6f),
                            modifier = Modifier.padding(bottom = 6.dp)
                        ) {
                            Text(
                                text = "Anexo: ${message.attachmentLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyberCyan,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(
                        text = message.content,
                        style = MaterialTheme.typography.bodyLarge,
                        color = PureWhite
                    )
                }
            }
        } else {
            GolaGlassCard(
                containerColor = ObsidianElevated.copy(alpha = 0.94f),
                borderColor = ObsidianBorder,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            GolaOrbAvatar(size = 26.dp)
                            Text(
                                text = "GOLA.IA",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = PureWhite,
                                maxLines = 1
                            )
                            if (message.modelUsed.isNotBlank()) {
                                Text(
                                    text = message.modelUsed.removePrefix("gemini-"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SlateMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (message.confidence.isNotBlank()) {
                            Spacer(modifier = Modifier.width(6.dp))
                            ConfidenceBadge(message.confidence)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    RichGolaText(content = message.content)
                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(onClick = if (isSpeaking) onStopSpeak else onSpeak) {
                            Icon(
                                imageVector = if (isSpeaking) Icons.Outlined.StopCircle else Icons.Outlined.VolumeUp,
                                contentDescription = if (isSpeaking) "Interromper leitura" else "Ouvir resposta",
                                tint = CyberCyan,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        IconButton(onClick = onCopy) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = "Copiar resposta",
                                tint = IceSilver,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StreamingAssistantBubble(
    text: String,
    modelLabel: String,
    onStop: () -> Unit
) {
    GolaGlassCard(
        borderColor = ElectricBlue.copy(alpha = 0.6f),
        containerColor = ObsidianElevated,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    GolaOrbAvatar(size = 26.dp, pulsing = true)
                    Text(
                        text = if (text.isBlank()) "Raciocinando..." else "Respondendo...",
                        style = MaterialTheme.typography.titleSmall,
                        color = CyberCyan,
                        maxLines = 1
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = modelLabel.removePrefix("gemini-"),
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            if (text.isBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = CyberCyan
                    )
                    Text(
                        text = "Analisando contexto e estruturando a melhor resposta...",
                        style = MaterialTheme.typography.bodySmall,
                        color = IceSilver
                    )
                }
            } else {
                RichGolaText(content = text)
            }
        }
    }
}
