package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddComment
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.CloseFullscreen
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.GolaConversation
import com.example.core.GolaModelProfile
import com.example.core.GolaTab
import com.example.core.UiState
import com.example.core.UserProfile
import com.example.core.signOutFromGola
import com.example.ui.components.GolaOrbAvatar
import com.example.ui.components.ModelStatusPill
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.MemoryScreen
import com.example.ui.screens.OrchestratorScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueDim
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.IceSilver
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SlateMuted
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

@Composable
fun GolaApp() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedGolaShell(
                currentUserId = user.uid,
                userEmail = user.email
            )
        }
    }
}

@Composable
private fun AuthenticatedGolaShell(
    currentUserId: String,
    userEmail: String?
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val viewModel: GolaViewModel = viewModel(
        key = currentUserId,
        factory = GolaViewModel.provideFactory(appContext, currentUserId)
    )
    val credentialManager = remember { CredentialManager.create(context) }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var isFullScreen by remember { mutableStateOf(false) }

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val activeModule by viewModel.activeModule.collectAsStateWithLifecycle()
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val conversationsState by viewModel.conversationsState.collectAsStateWithLifecycle()
    val activeConversationId by viewModel.activeConversationId.collectAsStateWithLifecycle()
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val memoriesState by viewModel.memoriesState.collectAsStateWithLifecycle()
    val orchestrationsState by viewModel.orchestrationsState.collectAsStateWithLifecycle()
    val activeOrchestrationId by viewModel.activeOrchestrationId.collectAsStateWithLifecycle()
    val activityLogsState by viewModel.activityLogsState.collectAsStateWithLifecycle()
    val streamingReply by viewModel.streamingReply.collectAsStateWithLifecycle()
    val isGenerating by viewModel.isGenerating.collectAsStateWithLifecycle()
    val chatError by viewModel.chatError.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val pendingMemorySuggestion by viewModel.pendingMemorySuggestion.collectAsStateWithLifecycle()
    val orchestratorRunning by viewModel.orchestratorRunning.collectAsStateWithLifecycle()
    val orchestratorLiveStepId by viewModel.orchestratorLiveStepId.collectAsStateWithLifecycle()
    val orchestratorLiveOutput by viewModel.orchestratorLiveOutput.collectAsStateWithLifecycle()
    val orchestratorError by viewModel.orchestratorError.collectAsStateWithLifecycle()
    val imageGenState by viewModel.imageGenState.collectAsStateWithLifecycle()

    val isListening by viewModel.voiceManager.isListening.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.voiceManager.isSpeaking.collectAsStateWithLifecycle()
    val partialTranscript by viewModel.voiceManager.partialTranscript.collectAsStateWithLifecycle()
    val voiceError by viewModel.voiceManager.voiceError.collectAsStateWithLifecycle()
    val availableVoices by viewModel.voiceManager.availableVoices.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data ?: UserProfile(userId = currentUserId)
    val conversations = (conversationsState as? UiState.Success)?.data.orEmpty()
    val modelProfile = GolaModelProfile.fromId(profile.modelId)

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    // Back navigation closes drawer / exits full-screen / returns from secondary tabs to Chat
    BackHandler(enabled = isFullScreen || selectedTab != GolaTab.CHAT || drawerState.isOpen) {
        when {
            drawerState.isOpen -> scope.launch { drawerState.close() }
            isFullScreen -> isFullScreen = false
            selectedTab != GolaTab.CHAT -> viewModel.selectTab(GolaTab.CHAT)
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            HistoryDrawerContent(
                assistantName = profile.assistantName,
                conversations = conversations,
                activeConversationId = activeConversationId,
                onNewChat = {
                    viewModel.startNewConversation()
                    viewModel.selectTab(GolaTab.CHAT)
                    scope.launch { drawerState.close() }
                },
                onSelectConversation = { conv ->
                    viewModel.openConversation(conv)
                    scope.launch { drawerState.close() }
                },
                onDeleteConversation = { convId ->
                    viewModel.deleteConversation(convId)
                }
            )
        }
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF071124), ObsidianVoid, ObsidianVoid)
                    )
                )
        ) {
            val useRail = maxWidth >= 600.dp
            val showModelPill = maxWidth >= 440.dp
            val isImeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
            val showTopBar = !isFullScreen
            val showBottomBar = !useRail && !isFullScreen && !isImeVisible
            val showRail = useRail && !isFullScreen

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = {
                    SnackbarHost(snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = ObsidianGlass,
                            contentColor = PureWhite,
                            shape = RoundedCornerShape(14.dp)
                        )
                    }
                },
                topBar = {
                    if (showTopBar) {
                        GolaTopBar(
                            assistantName = profile.assistantName,
                            modelLabel = modelProfile.shortBadge,
                            showModelPill = showModelPill,
                            onOpenHistory = { scope.launch { drawerState.open() } },
                            onToggleFullScreen = { isFullScreen = true },
                            onNewChat = {
                                viewModel.startNewConversation()
                                viewModel.selectTab(GolaTab.CHAT)
                            }
                        )
                    }
                },
                bottomBar = {
                    if (showBottomBar) {
                        GolaBottomNavBar(
                            selectedTab = selectedTab,
                            onSelectTab = viewModel::selectTab
                        )
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding)
                ) {
                    if (showRail) {
                        GolaNavRail(
                            selectedTab = selectedTab,
                            onSelectTab = viewModel::selectTab
                        )
                    }

                    val screenInsetsModifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .then(if (isFullScreen) Modifier.statusBarsPadding() else Modifier)
                        .then(
                            if (!showBottomBar && selectedTab != GolaTab.CHAT) {
                                Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                            } else {
                                Modifier
                            }
                        )

                    Box(modifier = screenInsetsModifier) {
                        when (selectedTab) {
                            GolaTab.CHAT -> ChatScreen(
                                profile = profile,
                                activeModule = activeModule,
                                messagesState = messagesState,
                                streamingReply = streamingReply,
                                isGenerating = isGenerating,
                                chatError = chatError,
                                pendingMemorySuggestion = pendingMemorySuggestion,
                                isListening = isListening,
                                isSpeaking = isSpeaking,
                                partialTranscript = partialTranscript,
                                voiceError = voiceError,
                                isFullScreen = isFullScreen,
                                isImeVisible = isImeVisible,
                                bottomInsetHandled = showBottomBar,
                                onSelectModule = viewModel::selectModule,
                                onSendMessage = { text, bmp, label, fileText ->
                                    viewModel.sendMessage(text, bmp, label, fileText)
                                },
                                onStopGeneration = viewModel::stopChatGeneration,
                                onClearError = viewModel::clearChatError,
                                onStartOrchestratorWithGoal = { goal ->
                                    viewModel.selectTab(GolaTab.ORCHESTRATOR)
                                    viewModel.startOrchestration(goal)
                                },
                                onAcceptMemory = viewModel::acceptMemorySuggestion,
                                onDismissMemory = viewModel::dismissMemorySuggestion,
                                onStartVoiceInput = { callback ->
                                    viewModel.voiceManager.startListening(callback)
                                },
                                onStopVoiceInput = viewModel.voiceManager::stopListening,
                                onSpeakText = viewModel.voiceManager::speak,
                                onStopSpeaking = viewModel.voiceManager::stopSpeaking,
                                onClearVoiceError = viewModel.voiceManager::clearError
                            )

                            GolaTab.ORCHESTRATOR -> OrchestratorScreen(
                                orchestrationsState = orchestrationsState,
                                activeTaskId = activeOrchestrationId,
                                isRunning = orchestratorRunning,
                                liveStepId = orchestratorLiveStepId,
                                liveOutput = orchestratorLiveOutput,
                                errorMessage = orchestratorError,
                                onStartTask = viewModel::startOrchestration,
                                onCancelTask = viewModel::cancelOrchestration,
                                onSelectTask = viewModel::selectOrchestration,
                                onDeleteTask = viewModel::deleteOrchestration,
                                onClearError = viewModel::clearOrchestratorError
                            )

                            GolaTab.MEMORY -> MemoryScreen(
                                profile = profile,
                                memoriesState = memoriesState,
                                onToggleGlobalMemory = { enabled ->
                                    viewModel.updateProfile(profile.copy(memoryEnabled = enabled))
                                },
                                onSaveMemory = { cat, title, content ->
                                    viewModel.saveMemory(cat, title, content)
                                },
                                onUpdateMemory = viewModel::updateMemory,
                                onDeleteMemory = viewModel::deleteMemory
                            )

                            GolaTab.STUDIO -> StudioScreen(
                                imageGenState = imageGenState,
                                onGenerateImage = viewModel::generateImage,
                                onResetImageGen = viewModel::resetImageGen,
                                onOpenModuleInChat = viewModel::openModuleInChat
                            )

                            GolaTab.SETTINGS -> SettingsScreen(
                                profile = profile,
                                userEmail = userEmail,
                                availableVoices = availableVoices,
                                integrations = viewModel.integrationStatuses(),
                                activityLogsState = activityLogsState,
                                onSaveProfile = viewModel::updateProfile,
                                onTestVoice = viewModel.voiceManager::speak,
                                onClearConversations = viewModel::clearAllConversations,
                                onSignOut = {
                                    signOutFromGola(credentialManager, scope)
                                }
                            )
                        }

                        if (isFullScreen) {
                            Surface(
                                onClick = { isFullScreen = false },
                                shape = RoundedCornerShape(50.dp),
                                color = ObsidianGlass.copy(alpha = 0.90f),
                                border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.65f)),
                                shadowElevation = 4.dp,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 6.dp, end = 8.dp)
                                    .testTag("exit_fullscreen_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CloseFullscreen,
                                        contentDescription = "Sair da tela cheia",
                                        tint = CyberCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Menu",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = PureWhite
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GolaTopBar(
    assistantName: String,
    modelLabel: String,
    showModelPill: Boolean,
    onOpenHistory: () -> Unit,
    onToggleFullScreen: () -> Unit,
    onNewChat: () -> Unit
) {
    Surface(
        color = ObsidianSurface.copy(alpha = 0.90f),
        border = BorderStroke(0.5.dp, ObsidianBorder.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f, fill = false)
            ) {
                IconButton(
                    onClick = onOpenHistory,
                    modifier = Modifier.testTag("open_history_drawer_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.History,
                        contentDescription = "Abrir histórico de conversas",
                        tint = PureWhite,
                        modifier = Modifier.size(24.dp)
                    )
                }
                GolaOrbAvatar(size = 26.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = assistantName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (showModelPill) {
                    ModelStatusPill(modelLabel = modelLabel, isOnline = true)
                }
                IconButton(
                    onClick = onToggleFullScreen,
                    modifier = Modifier.testTag("toggle_fullscreen_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.OpenInFull,
                        contentDescription = "Expandir tela cheia",
                        tint = IceSilver,
                        modifier = Modifier.size(21.dp)
                    )
                }
                IconButton(
                    onClick = onNewChat,
                    modifier = Modifier.testTag("new_conversation_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AddComment,
                        contentDescription = "Nova conversa",
                        tint = CyberCyan,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }
    }
}

private fun tabIcon(tab: GolaTab): ImageVector = when (tab) {
    GolaTab.CHAT -> Icons.Outlined.ChatBubbleOutline
    GolaTab.ORCHESTRATOR -> Icons.Outlined.Psychology
    GolaTab.MEMORY -> Icons.Outlined.Memory
    GolaTab.STUDIO -> Icons.Outlined.Widgets
    GolaTab.SETTINGS -> Icons.Outlined.Settings
}

@Composable
private fun GolaBottomNavBar(
    selectedTab: GolaTab,
    onSelectTab: (GolaTab) -> Unit
) {
    NavigationBar(
        containerColor = ObsidianSurface,
        windowInsets = WindowInsets.navigationBars,
        tonalElevation = 4.dp
    ) {
        GolaTab.entries.forEach { tab ->
            NavigationBarItem(
                selected = selectedTab == tab,
                onClick = { onSelectTab(tab) },
                icon = {
                    Icon(
                        imageVector = tabIcon(tab),
                        contentDescription = tab.label,
                        modifier = Modifier.size(22.dp)
                    )
                },
                label = {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = CyberCyan,
                    selectedTextColor = CyberCyan,
                    indicatorColor = ElectricBlueDim,
                    unselectedIconColor = SlateMuted,
                    unselectedTextColor = SlateMuted
                ),
                modifier = Modifier.testTag("nav_tab_${tab.route}")
            )
        }
    }
}

@Composable
private fun GolaNavRail(
    selectedTab: GolaTab,
    onSelectTab: (GolaTab) -> Unit
) {
    NavigationRail(
        containerColor = ObsidianSurface,
        windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start),
        modifier = Modifier.fillMaxHeight()
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        GolaTab.entries.forEach { tab ->
            NavigationRailItem(
                selected = selectedTab == tab,
                onClick = { onSelectTab(tab) },
                icon = { Icon(tabIcon(tab), contentDescription = tab.label) },
                label = {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = CyberCyan,
                    selectedTextColor = CyberCyan,
                    indicatorColor = ElectricBlueDim,
                    unselectedIconColor = SlateMuted,
                    unselectedTextColor = SlateMuted
                )
            )
        }
    }
}

@Composable
private fun HistoryDrawerContent(
    assistantName: String,
    conversations: List<GolaConversation>,
    activeConversationId: String?,
    onNewChat: () -> Unit,
    onSelectConversation: (GolaConversation) -> Unit,
    onDeleteConversation: (String) -> Unit
) {
    ModalDrawerSheet(
        drawerContainerColor = ObsidianSurface,
        drawerContentColor = PureWhite,
        modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .width(300.dp)
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GolaOrbAvatar(size = 36.dp)
                Column {
                    Text(assistantName, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                    Text("Histórico de conversas", style = MaterialTheme.typography.bodySmall, color = IceSilver)
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = onNewChat,
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("drawer_new_chat_button")
            ) {
                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Nova conversa")
            }
            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = ObsidianBorder)
            Spacer(modifier = Modifier.height(10.dp))

            if (conversations.isEmpty()) {
                Text(
                    text = "Suas conversas aparecerão aqui e ficarão salvas na sua conta Google.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted,
                    modifier = Modifier.padding(8.dp)
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(conversations, key = { it.id }) { conv ->
                        val active = conv.id == activeConversationId
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) ElectricBlueDim else ObsidianElevated,
                            border = BorderStroke(1.dp, if (active) CyberCyan.copy(alpha = 0.5f) else ObsidianBorder.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectConversation(conv) }
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = conv.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = PureWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = conv.lastPreview.ifBlank { conv.module },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = IceSilver,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { onDeleteConversation(conv.id) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Excluir conversa",
                                        tint = ErrorCoral,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
