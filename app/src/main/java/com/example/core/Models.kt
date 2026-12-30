package com.example.core

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class GolaTab(val route: String, val label: String) {
    CHAT("chat", "GOLA"),
    ORCHESTRATOR("orquestradora", "Orquestra"),
    MEMORY("memoria", "Memória"),
    STUDIO("estudio", "Estúdio"),
    SETTINGS("config", "Ajustes")
}

enum class GolaModule(
    val id: String,
    val label: String,
    val shortLabel: String,
    val description: String,
    val samplePrompt: String
) {
    CHAT(
        id = "chat",
        label = "Conversa Estratégica",
        shortLabel = "Chat",
        description = "Diálogo natural, raciocínio avançado, visão computacional e voz em português brasileiro.",
        samplePrompt = "Analise meu dia e sugira três prioridades estratégicas de alto impacto."
    ),
    ORCHESTRATOR(
        id = "orquestradora",
        label = "GOLA Orquestradora",
        shortLabel = "Orquestra",
        description = "Decompõe objetivos complexos em etapas, executa cada fase e revisa a qualidade final.",
        samplePrompt = "Quero criar uma empresa de tecnologia B2B com foco em PMEs brasileiras."
    ),
    RESEARCH(
        id = "pesquisa",
        label = "Pesquisa & Relatórios",
        shortLabel = "Pesquisa",
        description = "Análise comparativa, diferenciação entre fatos e hipóteses e relatórios estruturados.",
        samplePrompt = "Monte um relatório comparativo sobre estratégias de retenção em SaaS e principais indicadores."
    ),
    BUSINESS(
        id = "empresarial",
        label = "Módulo Empresarial",
        shortLabel = "Negócios",
        description = "Estratégia comercial, marketing digital, precificação, concorrência e finanças.",
        samplePrompt = "Estruture uma estratégia de precificação e aquisição para um produto digital de R$ 97/mês."
    ),
    MATH(
        id = "matematica",
        label = "Matemática & Dados",
        shortLabel = "Dados",
        description = "Cálculos avançados, estatística, probabilidade, análise combinatória e leitura de CSV.",
        samplePrompt = "Explique a diferença entre probabilidade esperada e previsão em eventos aleatórios com um exemplo."
    ),
    CODING(
        id = "programacao",
        label = "Programação & APIs",
        shortLabel = "Código",
        description = "Arquitetura de software, algoritmos, revisão de bugs, APIs e bancos de dados.",
        samplePrompt = "Projete uma arquitetura limpa em Kotlin para um serviço de filas assíncronas resiliente."
    ),
    MULTIMEDIA(
        id = "multimidia",
        label = "Criação Multimídia",
        shortLabel = "Mídia",
        description = "Geração real de imagens (Nano Banana), roteiros, textos publicitários, apresentações e exportação.",
        samplePrompt = "Crie um roteiro de apresentação executiva de 60 segundos para um produto inovador de IA."
    ),
    VOICE(
        id = "voz",
        label = "Conversação por Voz",
        shortLabel = "Voz",
        description = "Microfone em português brasileiro com respostas faladas e seleção de vozes do aparelho.",
        samplePrompt = "Me ajude a treinar uma apresentação de vendas por voz."
    );

    companion object {
        fun fromId(raw: String): GolaModule =
            entries.firstOrNull { it.id == raw } ?: CHAT
    }
}

enum class GolaModelProfile(
    val modelId: String,
    val displayName: String,
    val shortBadge: String,
    val description: String,
    val isImageModel: Boolean = false
) {
    HYDROGEN(
        modelId = "gemini-4-hydrogen",
        displayName = "Gemini 4 Hydrogen",
        shortBadge = "4 Hydrogen",
        description = "Padrão de alta inteligência para raciocínio, código, visão, negócios e matemática."
    ),
    FLASH_38(
        modelId = "gemini-3.8-flash",
        displayName = "Gemini 3.8 Flash",
        shortBadge = "3.8 Flash",
        description = "Alternativa versátil para análises longas e tarefas multimodais."
    ),
    FLASH_LITE(
        modelId = "gemini-3.5-flash-lite",
        displayName = "Gemini 3.5 Flash-Lite",
        shortBadge = "3.5 Lite",
        description = "Ultrarrápido para conversas ágeis, resumos e interações imediatas."
    ),
    NANO_BANANA(
        modelId = "gemini-nano-banana-2.1",
        displayName = "Nano Banana 2.1",
        shortBadge = "Nano Banana",
        description = "Geração e edição de imagens em tempo real (requer plano Firebase Blaze).",
        isImageModel = true
    );

    companion object {
        fun chatModels(): List<GolaModelProfile> = entries.filter { !it.isImageModel }

        fun fromId(raw: String): GolaModelProfile =
            entries.firstOrNull { it.modelId == raw && !it.isImageModel } ?: HYDROGEN
    }
}

enum class MemoryCategory(val id: String, val label: String) {
    PREFERENCIA("preferencia", "Preferência"),
    PROJETO("projeto", "Projeto"),
    META("meta", "Meta"),
    DECISAO("decisao", "Decisão"),
    APRENDIZADO("aprendizado", "Aprendizado");

    companion object {
        fun fromId(raw: String): MemoryCategory =
            entries.firstOrNull { it.id == raw } ?: PREFERENCIA
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val assistantName: String = "GOLA.IA",
    val personality: String = "Estratégica, comunicativa, criativa e objetiva",
    val tone: String = "Natural, educado e confiante",
    val detailLevel: String = "equilibrado",
    val language: String = "pt-BR",
    val modelId: String = GolaModelProfile.HYDROGEN.modelId,
    val voiceName: String = "",
    val memoryEnabled: Boolean = true,
    val autoSpeak: Boolean = false,
    val activityLogEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GolaConversation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "Nova conversa",
    val module: String = GolaModule.CHAT.id,
    val modelId: String = GolaModelProfile.HYDROGEN.modelId,
    val lastPreview: String = "",
    val messageCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GolaMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "user",
    val content: String = "",
    val modelUsed: String = "",
    val confidence: String = "",
    val sources: List<String> = emptyList(),
    val hasAttachment: Boolean = false,
    val attachmentLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MemoryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = MemoryCategory.PREFERENCIA.id,
    val title: String = "",
    val content: String = "",
    val source: String = "usuário",
    val enabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OrchestrationStep(
    val stepId: String = "",
    val title: String = "",
    val description: String = "",
    val tool: String = "",
    val status: String = "pending",
    val output: String = ""
)

@Keep
@IgnoreExtraProperties
data class OrchestrationTask(
    @DocumentId val id: String = "",
    val userId: String = "",
    val goal: String = "",
    val status: String = "planning",
    val summary: String = "",
    val qualityScore: Long = 0L,
    val confidence: String = "pendente",
    val verificationNotes: String = "",
    val improvements: List<String> = emptyList(),
    val steps: List<OrchestrationStep> = emptyList(),
    val modelUsed: String = GolaModelProfile.HYDROGEN.modelId,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ActivityLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val action: String = "",
    val module: String = "",
    val detail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class MemorySuggestion(
    val category: MemoryCategory,
    val title: String,
    val content: String
)

data class IntegrationStatus(
    val name: String,
    val statusLabel: String,
    val detail: String,
    val active: Boolean
)
