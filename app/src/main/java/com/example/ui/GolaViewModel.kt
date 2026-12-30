package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.core.ActivityLog
import com.example.core.GolaAiService
import com.example.core.GolaConversation
import com.example.core.GolaMessage
import com.example.core.GolaModelProfile
import com.example.core.GolaModule
import com.example.core.GolaRepository
import com.example.core.GolaTab
import com.example.core.IntegrationStatus
import com.example.core.MemoryCategory
import com.example.core.MemoryItem
import com.example.core.MemorySuggestion
import com.example.core.OrchestrationStep
import com.example.core.OrchestrationTask
import com.example.core.UiState
import com.example.core.UserProfile
import com.example.core.VoiceManager
import com.example.core.friendlyFirestoreMessage
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface ImageGenState {
    data object Idle : ImageGenState
    data object Loading : ImageGenState
    data class Success(val bitmap: Bitmap, val promptUsed: String) : ImageGenState
    data class Error(val message: String) : ImageGenState
}

@OptIn(ExperimentalCoroutinesApi::class)
class GolaViewModel(
    private val repository: GolaRepository,
    private val aiService: GolaAiService,
    val voiceManager: VoiceManager,
    val currentUserId: String
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(GolaTab.CHAT)
    val selectedTab: StateFlow<GolaTab> = _selectedTab.asStateFlow()

    private val _activeModule = MutableStateFlow(GolaModule.CHAT)
    val activeModule: StateFlow<GolaModule> = _activeModule.asStateFlow()

    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

    private val _streamingReply = MutableStateFlow("")
    val streamingReply: StateFlow<String> = _streamingReply.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _pendingMemorySuggestion = MutableStateFlow<MemorySuggestion?>(null)
    val pendingMemorySuggestion: StateFlow<MemorySuggestion?> = _pendingMemorySuggestion.asStateFlow()

    private val _orchestratorRunning = MutableStateFlow(false)
    val orchestratorRunning: StateFlow<Boolean> = _orchestratorRunning.asStateFlow()

    private val _orchestratorLiveStepId = MutableStateFlow<String?>(null)
    val orchestratorLiveStepId: StateFlow<String?> = _orchestratorLiveStepId.asStateFlow()

    private val _orchestratorLiveOutput = MutableStateFlow("")
    val orchestratorLiveOutput: StateFlow<String> = _orchestratorLiveOutput.asStateFlow()

    private val _orchestratorError = MutableStateFlow<String?>(null)
    val orchestratorError: StateFlow<String?> = _orchestratorError.asStateFlow()

    private val _activeOrchestrationId = MutableStateFlow<String?>(null)
    val activeOrchestrationId: StateFlow<String?> = _activeOrchestrationId.asStateFlow()

    private val _imageGenState = MutableStateFlow<ImageGenState>(ImageGenState.Idle)
    val imageGenState: StateFlow<ImageGenState> = _imageGenState.asStateFlow()

    private var chatJob: Job? = null
    private var orchestratorJob: Job? = null

    val profileState: StateFlow<UiState<UserProfile>> = repository.observeProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile>> { profile ->
            UiState.Success(profile ?: UserProfile(userId = currentUserId))
        }
        .catch { error ->
            unwrapOrThrow(error, "observeProfile") { emit(UiState.Error(it)) }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val conversationsState: StateFlow<UiState<List<GolaConversation>>> =
        repository.observeConversations(currentUserId)
            .map<List<GolaConversation>, UiState<List<GolaConversation>>> { UiState.Success(it) }
            .catch { error ->
                unwrapOrThrow(error, "observeConversations") { emit(UiState.Error(it)) }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val messagesState: StateFlow<UiState<List<GolaMessage>>> = _activeConversationId
        .flatMapLatest { convId ->
            if (convId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeMessages(currentUserId, convId)
        }
        .map<List<GolaMessage>, UiState<List<GolaMessage>>> { UiState.Success(it) }
        .catch { error ->
            unwrapOrThrow(error, "observeMessages") { emit(UiState.Error(it)) }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Success(emptyList())
        )

    val memoriesState: StateFlow<UiState<List<MemoryItem>>> = repository.observeMemories(currentUserId)
        .map<List<MemoryItem>, UiState<List<MemoryItem>>> { UiState.Success(it) }
        .catch { error ->
            unwrapOrThrow(error, "observeMemories") { emit(UiState.Error(it)) }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val orchestrationsState: StateFlow<UiState<List<OrchestrationTask>>> =
        repository.observeOrchestrations(currentUserId)
            .map<List<OrchestrationTask>, UiState<List<OrchestrationTask>>> { UiState.Success(it) }
            .catch { error ->
                unwrapOrThrow(error, "observeOrchestrations") { emit(UiState.Error(it)) }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val activityLogsState: StateFlow<UiState<List<ActivityLog>>> =
        repository.observeActivityLogs(currentUserId)
            .map<List<ActivityLog>, UiState<List<ActivityLog>>> { UiState.Success(it) }
            .catch { error ->
                unwrapOrThrow(error, "observeActivityLogs") { emit(UiState.Error(it)) }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUserId)
        }
        viewModelScope.launch {
            profileState.collect { state ->
                if (state is UiState.Success && state.data.voiceName.isNotBlank()) {
                    voiceManager.applyVoice(state.data.voiceName)
                }
            }
        }
    }

    private fun currentProfile(): UserProfile =
        (profileState.value as? UiState.Success)?.data ?: UserProfile(userId = currentUserId)

    private fun currentMemories(): List<MemoryItem> =
        (memoriesState.value as? UiState.Success)?.data.orEmpty()

    private fun currentMessages(): List<GolaMessage> =
        (messagesState.value as? UiState.Success)?.data.orEmpty()

    fun integrationStatuses(): List<IntegrationStatus> = listOf(
        IntegrationStatus(
            name = "Gemini Multi-Modelo (Firebase AI Logic)",
            statusLabel = "Ativo",
            detail = "Modelos gemini-4-hydrogen, gemini-3.8-flash e failover automático para gemini-3.5-flash-lite via App Check.",
            active = true
        ),
        IntegrationStatus(
            name = "Memória Persistente & Histórico (Cloud Firestore)",
            statusLabel = "Ativo",
            detail = "Banco isolado por conta Google com regras de segurança zero-trust.",
            active = true
        ),
        IntegrationStatus(
            name = "Visão Computacional & Arquivos",
            statusLabel = "Ativo",
            detail = "Envio de fotos via Photo Picker e leitura de TXT/CSV via SAF sem permissões amplas.",
            active = true
        ),
        IntegrationStatus(
            name = "Voz em Português Brasileiro",
            statusLabel = "Ativo",
            detail = "Reconhecimento SpeechRecognizer (pt-BR) e síntese TextToSpeech nativa com seleção de vozes.",
            active = true
        ),
        IntegrationStatus(
            name = "Geração de Imagens (Nano Banana 2.1)",
            statusLabel = "Requer Blaze",
            detail = "Integrado em código real via gemini-nano-banana-2.1; o retorno depende do plano Firebase Blaze ativo.",
            active = false
        ),
        IntegrationStatus(
            name = "Pesquisa Web em Tempo Real",
            statusLabel = "Requer Grounding",
            detail = "O módulo de Pesquisa produz relatórios comparativos e separa fatos de hipóteses, mas busca ao vivo na internet depende de conector/grounding no servidor.",
            active = false
        ),
        IntegrationStatus(
            name = "Geração de Vídeo & Ações Externas",
            statusLabel = "Não conectado",
            detail = "Geração de vídeo, envio de e-mails ou pagamentos exigem integrações externas e autorização explícita.",
            active = false
        )
    )

    fun selectTab(tab: GolaTab) {
        _selectedTab.value = tab
    }

    fun selectModule(module: GolaModule) {
        _activeModule.value = module
    }

    fun startNewConversation(module: GolaModule = _activeModule.value) {
        _activeConversationId.value = null
        _activeModule.value = module
        _chatError.value = null
        _streamingReply.value = ""
        _pendingMemorySuggestion.value = null
    }

    fun openConversation(conversation: GolaConversation) {
        _activeConversationId.value = conversation.id
        _activeModule.value = GolaModule.fromId(conversation.module)
        _selectedTab.value = GolaTab.CHAT
        _chatError.value = null
    }

    fun openModuleInChat(module: GolaModule, prefillPrompt: String? = null) {
        startNewConversation(module)
        _selectedTab.value = GolaTab.CHAT
        if (!prefillPrompt.isNullOrBlank()) {
            sendMessage(prefillPrompt)
        }
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun clearChatError() {
        _chatError.value = null
    }

    fun clearOrchestratorError() {
        _orchestratorError.value = null
    }

    fun dismissMemorySuggestion() {
        _pendingMemorySuggestion.value = null
    }

    fun acceptMemorySuggestion() {
        val suggestion = _pendingMemorySuggestion.value ?: return
        _pendingMemorySuggestion.value = null
        saveMemory(
            category = suggestion.category,
            title = suggestion.title,
            content = suggestion.content,
            source = "aprendizado assistido"
        )
    }

    fun stopChatGeneration() {
        chatJob?.cancel()
        _isGenerating.value = false
        _streamingReply.value = ""
    }

    fun sendMessage(
        text: String,
        imageBitmap: Bitmap? = null,
        attachmentLabel: String? = null,
        attachedFileText: String? = null,
        moduleOverride: GolaModule? = null
    ) {
        val cleanText = text.trim()
        if (cleanText.isEmpty() && imageBitmap == null && attachedFileText.isNullOrBlank()) return
        if (_isGenerating.value) return

        val promptToSend = cleanText.ifBlank {
            when {
                imageBitmap != null -> "Analise esta imagem com detalhes, elementos visuais e informações relevantes."
                !attachedFileText.isNullOrBlank() -> "Analise o documento anexado e apresente os principais pontos e recomendações."
                else -> ""
            }
        }
        val module = moduleOverride ?: _activeModule.value
        val profile = currentProfile()
        val memories = currentMemories()
        val historySnapshot = currentMessages()

        chatJob?.cancel()
        chatJob = viewModelScope.launch {
            _isGenerating.value = true
            _chatError.value = null
            _streamingReply.value = ""
            _pendingMemorySuggestion.value = null

            try {
                var convId = _activeConversationId.value
                if (convId.isNullOrBlank()) {
                    val title = promptToSend.take(54).ifBlank { "Nova conversa" }
                    val createResult = repository.createConversation(
                        userId = currentUserId,
                        title = title,
                        module = module,
                        modelId = profile.modelId
                    )
                    convId = createResult.getOrElse { err ->
                        _chatError.value = friendlyFirestoreMessage(err, "Erro ao criar conversa.")
                        _isGenerating.value = false
                        return@launch
                    }
                    _activeConversationId.value = convId
                }

                val hasAttach = imageBitmap != null || !attachedFileText.isNullOrBlank()
                val userMsgResult = repository.addMessage(
                    userId = currentUserId,
                    conversationId = convId,
                    role = "user",
                    content = promptToSend,
                    modelUsed = profile.modelId,
                    hasAttachment = hasAttach,
                    attachmentLabel = attachmentLabel
                )
                if (userMsgResult.isFailure) {
                    _chatError.value = "Não foi possível salvar a mensagem no banco."
                }

                repository.updateConversationMeta(
                    userId = currentUserId,
                    conversationId = convId,
                    lastPreview = promptToSend.take(120),
                    incrementMessages = 1L,
                    modelId = profile.modelId
                )

                val aiResult = aiService.streamChat(
                    profile = profile,
                    module = module,
                    memories = memories,
                    historyMessages = historySnapshot,
                    userPrompt = promptToSend,
                    imageBitmap = imageBitmap,
                    attachedFileText = attachedFileText,
                    attachedFileName = attachmentLabel,
                    onChunk = { partial ->
                        _streamingReply.value = partial
                    }
                )

                repository.addMessage(
                    userId = currentUserId,
                    conversationId = convId,
                    role = "assistant",
                    content = aiResult.text,
                    modelUsed = aiResult.modelUsed,
                    confidence = aiResult.confidence
                )

                repository.updateConversationMeta(
                    userId = currentUserId,
                    conversationId = convId,
                    lastPreview = aiResult.text.take(120),
                    incrementMessages = 1L,
                    modelId = aiResult.modelUsed
                )

                if (profile.activityLogEnabled) {
                    repository.logActivity(
                        userId = currentUserId,
                        action = "Resposta gerada (${aiResult.modelUsed})",
                        module = module.id,
                        detail = promptToSend.take(90)
                    )
                }

                if (profile.autoSpeak) {
                    voiceManager.speak(aiResult.text)
                }

                _streamingReply.value = ""

                // Optional smart memory suggestion (never auto-saved without explicit approval!)
                val suggestion = aiService.suggestMemoryFromTurn(profile, promptToSend, aiResult.text)
                if (suggestion != null) {
                    _pendingMemorySuggestion.value = suggestion
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat turn failed", e)
                _chatError.value = aiService.readableAiError(e)
            } finally {
                _isGenerating.value = false
                _streamingReply.value = ""
            }
        }
    }

    fun deleteConversation(conversationId: String) {
        viewModelScope.launch {
            val result = repository.deleteConversation(currentUserId, conversationId)
            if (result.isSuccess) {
                if (_activeConversationId.value == conversationId) {
                    _activeConversationId.value = null
                }
                _statusBanner.value = "Conversa excluída."
            } else {
                _statusBanner.value = "Não foi possível excluir a conversa."
            }
        }
    }

    fun clearAllConversations() {
        viewModelScope.launch {
            val result = repository.clearAllConversations(currentUserId)
            if (result.isSuccess) {
                _activeConversationId.value = null
                _statusBanner.value = "Todas as conversas foram apagadas."
                if (currentProfile().activityLogEnabled) {
                    repository.logActivity(currentUserId, "Conversas apagadas", "privacidade", "Limpeza solicitada pelo usuário.")
                }
            } else {
                _statusBanner.value = "Falha ao limpar conversas."
            }
        }
    }

    // --- GOLA ORQUESTRADORA ---
    fun selectOrchestration(taskId: String) {
        _activeOrchestrationId.value = taskId
    }

    fun startOrchestration(goal: String) {
        val cleanGoal = goal.trim()
        if (cleanGoal.length < 5) {
            _orchestratorError.value = "Descreva seu objetivo com pelo menos 5 caracteres."
            return
        }
        if (_orchestratorRunning.value) return

        val profile = currentProfile()
        val memories = currentMemories()

        orchestratorJob?.cancel()
        orchestratorJob = viewModelScope.launch {
            _orchestratorRunning.value = true
            _orchestratorError.value = null
            _orchestratorLiveOutput.value = ""
            _orchestratorLiveStepId.value = null

            var taskId: String? = null
            var workingSteps: List<OrchestrationStep> = emptyList()
            var usedModel = profile.modelId

            try {
                val created = repository.createOrchestration(currentUserId, cleanGoal, profile.modelId)
                taskId = created.getOrElse { err ->
                    _orchestratorError.value = friendlyFirestoreMessage(err, "Erro ao iniciar tarefa na Orquestradora.")
                    _orchestratorRunning.value = false
                    return@launch
                }
                _activeOrchestrationId.value = taskId

                val plan = aiService.planOrchestration(profile, memories, cleanGoal)
                workingSteps = plan.steps
                usedModel = plan.modelUsed

                repository.updateOrchestration(
                    userId = currentUserId,
                    taskId = taskId,
                    status = "running",
                    summary = plan.strategySummary,
                    qualityScore = 0,
                    confidence = "em_execucao",
                    verificationNotes = "Executando etapas planejadas...",
                    improvements = emptyList(),
                    steps = workingSteps,
                    modelUsed = usedModel
                )

                val accumulatedOutputs = StringBuilder()

                for (index in workingSteps.indices) {
                    val step = workingSteps[index]
                    _orchestratorLiveStepId.value = step.stepId
                    _orchestratorLiveOutput.value = ""

                    workingSteps = workingSteps.mapIndexed { i, s ->
                        if (i == index) s.copy(status = "running") else s
                    }
                    repository.updateOrchestration(
                        userId = currentUserId,
                        taskId = taskId,
                        status = "running",
                        summary = plan.strategySummary,
                        qualityScore = 0,
                        confidence = "em_execucao",
                        verificationNotes = "Executando etapa ${index + 1} de ${workingSteps.size}: ${step.title}",
                        improvements = emptyList(),
                        steps = workingSteps,
                        modelUsed = usedModel
                    )

                    val (output, stepModel) = aiService.executeOrchestrationStep(
                        profile = profile,
                        memories = memories,
                        goal = cleanGoal,
                        step = step,
                        previousOutputs = accumulatedOutputs.toString(),
                        onChunk = { partial ->
                            _orchestratorLiveOutput.value = partial
                        }
                    )
                    usedModel = stepModel
                    accumulatedOutputs.appendLine("## ${step.title}\n$output\n")

                    workingSteps = workingSteps.mapIndexed { i, s ->
                        if (i == index) s.copy(status = "completed", output = output) else s
                    }
                    repository.updateOrchestration(
                        userId = currentUserId,
                        taskId = taskId,
                        status = "running",
                        summary = plan.strategySummary,
                        qualityScore = 0,
                        confidence = "em_execucao",
                        verificationNotes = "Etapa ${index + 1} concluída. Avançando...",
                        improvements = emptyList(),
                        steps = workingSteps,
                        modelUsed = usedModel
                    )
                }

                // Self-verification & quality audit
                _orchestratorLiveStepId.value = "audit"
                _orchestratorLiveOutput.value = "Verificando consistência, aderência e possíveis melhorias..."

                val audit = aiService.auditOrchestration(profile, cleanGoal, workingSteps)

                repository.updateOrchestration(
                    userId = currentUserId,
                    taskId = taskId,
                    status = "completed",
                    summary = plan.strategySummary,
                    qualityScore = audit.qualityScore,
                    confidence = audit.confidence,
                    verificationNotes = audit.notes,
                    improvements = audit.improvements,
                    steps = workingSteps,
                    modelUsed = usedModel
                )

                if (profile.activityLogEnabled) {
                    repository.logActivity(
                        userId = currentUserId,
                        action = "Orquestração concluída (${audit.qualityScore}/100)",
                        module = GolaModule.ORCHESTRATOR.id,
                        detail = cleanGoal.take(100)
                    )
                }
                _statusBanner.value = "GOLA Orquestradora concluiu todas as ${workingSteps.size} etapas."
            } catch (e: CancellationException) {
                if (taskId != null) {
                    repository.updateOrchestration(
                        userId = currentUserId,
                        taskId = taskId,
                        status = "cancelled",
                        summary = "Tarefa cancelada pelo usuário.",
                        qualityScore = 0,
                        confidence = "cancelado",
                        verificationNotes = "Execução interrompida antes da conclusão.",
                        improvements = emptyList(),
                        steps = workingSteps,
                        modelUsed = usedModel
                    )
                }
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Orchestration failed", e)
                val msg = aiService.readableAiError(e)
                _orchestratorError.value = msg
                if (taskId != null) {
                    repository.updateOrchestration(
                        userId = currentUserId,
                        taskId = taskId,
                        status = "error",
                        summary = "Execução interrompida por erro.",
                        qualityScore = 0,
                        confidence = "erro",
                        verificationNotes = msg,
                        improvements = emptyList(),
                        steps = workingSteps,
                        modelUsed = usedModel
                    )
                }
            } finally {
                _orchestratorRunning.value = false
                _orchestratorLiveStepId.value = null
                _orchestratorLiveOutput.value = ""
            }
        }
    }

    fun cancelOrchestration() {
        orchestratorJob?.cancel()
    }

    fun deleteOrchestration(taskId: String) {
        viewModelScope.launch {
            repository.deleteOrchestration(currentUserId, taskId)
            if (_activeOrchestrationId.value == taskId) {
                _activeOrchestrationId.value = null
            }
        }
    }

    // --- Memory Center ---
    fun saveMemory(
        category: MemoryCategory,
        title: String,
        content: String,
        source: String = "usuário"
    ) {
        viewModelScope.launch {
            val res = repository.saveMemory(currentUserId, category, title, content, source, enabled = true)
            if (res.isSuccess) {
                _statusBanner.value = "Memória salva com sucesso."
                if (currentProfile().activityLogEnabled) {
                    repository.logActivity(currentUserId, "Memória criada", "memoria", title.take(80))
                }
            } else {
                _statusBanner.value = "Erro ao salvar memória."
            }
        }
    }

    fun updateMemory(
        item: MemoryItem,
        category: MemoryCategory,
        title: String,
        content: String,
        enabled: Boolean
    ) {
        viewModelScope.launch {
            val res = repository.updateMemory(currentUserId, item.id, category, title, content, enabled)
            if (res.isSuccess) {
                _statusBanner.value = "Memória atualizada."
            } else {
                _statusBanner.value = "Erro ao atualizar memória."
            }
        }
    }

    fun deleteMemory(memoryId: String) {
        viewModelScope.launch {
            val res = repository.deleteMemory(currentUserId, memoryId)
            if (res.isSuccess) {
                _statusBanner.value = "Memória removida."
                if (currentProfile().activityLogEnabled) {
                    repository.logActivity(currentUserId, "Memória excluída", "memoria", "Registro removido pelo usuário.")
                }
            } else {
                _statusBanner.value = "Erro ao remover memória."
            }
        }
    }

    // --- Settings / Personalization ---
    fun updateProfile(updated: UserProfile) {
        viewModelScope.launch {
            val res = repository.updateProfile(currentUserId, updated)
            if (res.isSuccess) {
                voiceManager.applyVoice(updated.voiceName)
                _statusBanner.value = "Configurações salvas."
            } else {
                _statusBanner.value = "Não foi possível salvar as configurações."
            }
        }
    }

    // --- Real Image Generation (Nano Banana 2.1) ---
    fun generateImage(prompt: String, referenceBitmap: Bitmap? = null) {
        val clean = prompt.trim()
        if (clean.length < 4) {
            _imageGenState.value = ImageGenState.Error("Descreva a imagem que deseja criar.")
            return
        }
        viewModelScope.launch {
            _imageGenState.value = ImageGenState.Loading
            try {
                val bmp = aiService.generateImageReal(clean, referenceBitmap)
                _imageGenState.value = ImageGenState.Success(bmp, clean)
                if (currentProfile().activityLogEnabled) {
                    repository.logActivity(
                        currentUserId,
                        "Imagem gerada (Nano Banana)",
                        GolaModule.MULTIMEDIA.id,
                        clean.take(90)
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Image generation failed", e)
                _imageGenState.value = ImageGenState.Error(aiService.readableAiError(e))
            }
        }
    }

    fun resetImageGen() {
        _imageGenState.value = ImageGenState.Idle
    }

    private suspend fun unwrapOrThrow(
        error: Throwable,
        source: String,
        emitError: suspend (String) -> Unit
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        Log.w(TAG, "Stream error in $source", root)
        emitError(friendlyFirestoreMessage(root))
    }

    override fun onCleared() {
        super.onCleared()
        chatJob?.cancel()
        orchestratorJob?.cancel()
        voiceManager.release()
    }

    companion object {
        private const val TAG = "GolaViewModel"

        fun provideFactory(appContext: Context, userId: String): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    val databaseId = appContext.getString(R.string.firestore_database_id)
                    val db = FirebaseFirestore.getInstance(databaseId)
                    GolaViewModel(
                        repository = GolaRepository(db),
                        aiService = GolaAiService(),
                        voiceManager = VoiceManager(appContext),
                        currentUserId = userId
                    )
                }
            }
    }
}
