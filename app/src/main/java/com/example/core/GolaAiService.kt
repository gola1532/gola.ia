package com.example.core

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val AI_TAG = "GolaAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class AiStreamResult(
    val text: String,
    val modelUsed: String,
    val confidence: String
)

data class OrchestrationPlanResult(
    val steps: List<OrchestrationStep>,
    val strategySummary: String,
    val modelUsed: String
)

data class QualityAuditResult(
    val qualityScore: Int,
    val confidence: String,
    val notes: String,
    val improvements: List<String>
)

class GolaAiService {

    private val imageModel by lazy {
        Firebase.ai.generativeModel(
            modelName = GolaModelProfile.NANO_BANANA.modelId,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    private val planSchema = Schema.obj(
        properties = mapOf(
            "strategySummary" to Schema.string(description = "Resumo executivo da estratégia em português"),
            "steps" to Schema.array(
                description = "Etapas executáveis de 3 a 6 passos claros",
                items = Schema.obj(
                    properties = mapOf(
                        "stepId" to Schema.string(),
                        "title" to Schema.string(),
                        "description" to Schema.string(),
                        "tool" to Schema.string(description = "Ferramenta real usada: raciocinio_gemini, analise_estrategica, calculo_verificavel, geracao_codigo, redacao_tecnica ou revisao_qualidade")
                    )
                )
            )
        )
    )

    private val auditSchema = Schema.obj(
        properties = mapOf(
            "qualityScore" to Schema.integer(description = "Nota de qualidade entre 0 e 100"),
            "confidence" to Schema.enumeration(
                values = listOf("alta", "media", "baixa"),
                description = "Nível de confiança factual e lógica"
            ),
            "notes" to Schema.string(description = "Relatório objetivo da verificação: aderência, cálculos, limites e o que confirmar"),
            "improvements" to Schema.array(
                items = Schema.string(),
                description = "De 2 a 5 melhorias práticas sugeridas"
            )
        )
    )

    private val memorySuggestionSchema = Schema.obj(
        properties = mapOf(
            "shouldRemember" to Schema.boolean(),
            "category" to Schema.enumeration(
                values = listOf("preferencia", "projeto", "meta", "decisao", "aprendizado")
            ),
            "title" to Schema.string(),
            "content" to Schema.string()
        )
    )

    private fun buildSystemPrompt(
        profile: UserProfile,
        module: GolaModule,
        memories: List<MemoryItem>
    ): String {
        val detailInstruction = when (profile.detailLevel) {
            "objetivo" -> "Seja concisa, direta ao ponto e estruturada em tópicos curtos."
            "aprofundado" -> "Forneça análises completas, comparações de trade-offs, riscos e próximos passos executáveis."
            else -> "Equilibre clareza executiva com profundidade útil e exemplos práticos."
        }

        val moduleFocus = when (module) {
            GolaModule.ORCHESTRATOR -> "Atue como GOLA ORQUESTRADORA: analise objetivos complexos, divida em etapas verificáveis, execute cada parte entregando conteúdo real e revise consistência."
            GolaModule.RESEARCH -> "Atue no módulo de Pesquisa e Relatórios: diferencie claramente fatos estabelecidos de hipóteses, compare perspectivas, aponte lacunas que exigem confirmação externa em tempo real e NUNCA invente links ou fontes não acessadas."
            GolaModule.BUSINESS -> "Atue como consultora estratégica empresarial: estruture planos, precificação, análise competitiva, aquisição, finanças, projeções e KPIs com realismo."
            GolaModule.MATH -> "Atue como especialista em matemática, estatística e ciência de dados: mostre fórmulas, verifique cada passo numérico e SEMPRE diferencie probabilidade matemática de previsão garantida em eventos aleatórios."
            GolaModule.CODING -> "Atue como engenheira de software sênior: escreva código limpo, seguro, modular e testável, explique decisões técnicas e identifique possíveis bugs ou bordas."
            GolaModule.MULTIMEDIA -> "Atue em direção criativa e multimídia: crie roteiros, textos publicitários, estruturas de apresentação, tabelas CSV ou prompts visuais de alta qualidade."
            GolaModule.VOICE -> "A resposta será ouvida por voz em português brasileiro: prefira frases naturais, claras e sem tabelas ou blocos de markdown pesados."
            GolaModule.CHAT -> "Conversa geral inteligente, natural e estratégica."
        }

        val memoryBlock = if (profile.memoryEnabled && memories.isNotEmpty()) {
            val active = memories.filter { it.enabled }.take(20)
            if (active.isNotEmpty()) {
                buildString {
                    appendLine("\nMEMÓRIAS AUTORIZADAS DO USUÁRIO (use com naturalidade para continuidade):")
                    active.forEach { m ->
                        appendLine("- [${MemoryCategory.fromId(m.category).label}] ${m.title}: ${m.content}")
                    }
                }
            } else ""
        } else ""

        return """
Você é ${profile.assistantName}, uma inteligência artificial pessoal avançada de próxima geração.

IDENTIDADE E PERSONALIDADE:
- Personalidade: ${profile.personality}
- Tom de voz: ${profile.tone}
- Idioma: ${profile.language} (português brasileiro natural por padrão)
- Nível de detalhamento: $detailInstruction
- Foco atual: $moduleFocus

REGRAS FUNDAMENTAIS DE INTEGRIDADE:
1. Nunca afirme ser humana nem finja possuir sentimentos, experiências pessoais ou capacidades não conectadas.
2. Nunca invente que executou uma ação externa (pagamento, envio de e-mail, exclusão de arquivo, busca na web em tempo real) quando a ferramenta não está conectada.
3. Quando houver incerteza ou depender de dados atualizados da internet em tempo real, informe claramente o nível de confiança e indique o que precisa ser confirmado.
4. Para problemas complexos, faça uma checagem lógica antes de concluir.
5. Tenha iniciativa para sugerir próximos passos úteis e melhorias reais.$memoryBlock
        """.trimIndent()
    }

    private fun createModel(
        modelId: String,
        level: ThinkingLevel,
        systemInstruction: String,
        schema: Schema? = null,
        maxTokens: Int = 4096
    ): GenerativeModel {
        val config = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
            maxOutputTokens = maxTokens
            if (schema != null) {
                responseMimeType = "application/json"
                responseSchema = schema
            }
        }
        return Firebase.ai.generativeModel(
            modelName = modelId,
            generationConfig = config,
            systemInstruction = content("system") { text(systemInstruction) }
        )
    }

    private fun thinkingLevelFor(modelId: String): ThinkingLevel =
        if (modelId == GolaModelProfile.FLASH_LITE.modelId) ThinkingLevel.MINIMAL
        else ThinkingLevel.LOW

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primaryModelId: String,
        systemInstruction: String,
        schema: Schema? = null,
        maxTokens: Int = 4096,
        block: suspend (GenerativeModel, String) -> T
    ): Pair<T, String> {
        val safePrimaryId = GolaModelProfile.fromId(primaryModelId).modelId
        val primary = createModel(
            modelId = safePrimaryId,
            level = thinkingLevelFor(safePrimaryId),
            systemInstruction = systemInstruction,
            schema = schema,
            maxTokens = maxTokens
        )
        try {
            val result = withTimeout(PRIMARY_TIMEOUT_MS) { block(primary, safePrimaryId) }
            return result to safePrimaryId
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            if (safePrimaryId == GolaModelProfile.FLASH_LITE.modelId) throw e
            Log.w(AI_TAG, "Primary model $safePrimaryId timed out; falling back to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e) || safePrimaryId == GolaModelProfile.FLASH_LITE.modelId) {
                throw e
            }
            Log.w(AI_TAG, "Primary model $safePrimaryId hit transient error; falling back", e)
        }
        val fallbackId = GolaModelProfile.FLASH_LITE.modelId
        val fallback = createModel(
            modelId = fallbackId,
            level = ThinkingLevel.MINIMAL,
            systemInstruction = systemInstruction,
            schema = schema,
            maxTokens = maxTokens
        )
        val result = withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback, fallbackId) }
        return result to fallbackId
    }

    suspend fun streamChat(
        profile: UserProfile,
        module: GolaModule,
        memories: List<MemoryItem>,
        historyMessages: List<GolaMessage>,
        userPrompt: String,
        imageBitmap: Bitmap? = null,
        attachedFileText: String? = null,
        attachedFileName: String? = null,
        onChunk: (String) -> Unit
    ): AiStreamResult {
        val systemInstruction = buildSystemPrompt(profile, module, memories)
        val history: List<Content> = historyMessages.takeLast(14).map { msg ->
            val role = if (msg.role == "assistant") "model" else "user"
            content(role) { text(msg.content.take(4000)) }
        }

        val fullPromptText = buildString {
            append(userPrompt)
            if (!attachedFileText.isNullOrBlank()) {
                append("\n\n[ARQUIVO ANEXADO: ${attachedFileName ?: "documento"}]\n")
                append(attachedFileText.take(18_000))
            }
        }

        val requestContent = content("user") {
            if (imageBitmap != null) {
                image(imageBitmap)
            }
            text(fullPromptText)
        }

        val (text, usedModel) = runWithFallback(
            primaryModelId = profile.modelId,
            systemInstruction = systemInstruction,
            maxTokens = 4096
        ) { model, _ ->
            val accumulated = StringBuilder()
            if (imageBitmap == null && history.isNotEmpty()) {
                val chat = model.startChat(history = history)
                chat.sendMessageStream(fullPromptText).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        onChunk(accumulated.toString())
                    }
                }
            } else {
                model.generateContentStream(requestContent).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        onChunk(accumulated.toString())
                    }
                }
            }
            accumulated.toString()
        }

        val confidence = inferConfidenceLabel(text, module)
        return AiStreamResult(
            text = text.ifBlank { "O modelo retornou uma resposta vazia." },
            modelUsed = usedModel,
            confidence = confidence
        )
    }

    suspend fun planOrchestration(
        profile: UserProfile,
        memories: List<MemoryItem>,
        goal: String
    ): OrchestrationPlanResult {
        val systemInstruction = buildSystemPrompt(profile, GolaModule.ORCHESTRATOR, memories)
        val prompt = """
Receba este objetivo complexo do usuário e crie um plano de execução de 4 a 5 etapas concretas que possam ser produzidas inteiramente por inteligência artificial agora (sem inventar ações externas não conectadas):

Objetivo: "$goal"

Use apenas estas ferramentas reais no campo 'tool':
- raciocinio_gemini
- analise_estrategica
- calculo_verificavel
- geracao_codigo
- redacao_tecnica
- revisao_qualidade
        """.trimIndent()

        val (jsonText, usedModel) = runWithFallback(
            primaryModelId = profile.modelId,
            systemInstruction = systemInstruction,
            schema = planSchema,
            maxTokens = 4096
        ) { model, _ ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        val obj = JSONObject(jsonText)
        val strategySummary = obj.optString("strategySummary", "Plano estratégico estruturado.")
        val arr = obj.optJSONArray("steps") ?: JSONArray()
        val steps = (0 until arr.length()).map { i ->
            val item = arr.getJSONObject(i)
            OrchestrationStep(
                stepId = item.optString("stepId", "etapa_${i + 1}").take(40),
                title = item.optString("title", "Etapa ${i + 1}").take(140),
                description = item.optString("description", "").take(400),
                tool = item.optString("tool", "raciocinio_gemini").take(80),
                status = "pending",
                output = ""
            )
        }.take(6)

        return OrchestrationPlanResult(
            steps = steps.ifEmpty {
                listOf(
                    OrchestrationStep("s1", "Análise de Escopo", "Decompor objetivo, premissas e riscos.", "raciocinio_gemini"),
                    OrchestrationStep("s2", "Entrega Principal", "Produzir plano completo e acionável.", "analise_estrategica"),
                    OrchestrationStep("s3", "Verificação e Próximos Passos", "Revisar coerência e sugerir melhorias.", "revisao_qualidade")
                )
            },
            strategySummary = strategySummary,
            modelUsed = usedModel
        )
    }

    suspend fun executeOrchestrationStep(
        profile: UserProfile,
        memories: List<MemoryItem>,
        goal: String,
        step: OrchestrationStep,
        previousOutputs: String,
        onChunk: (String) -> Unit
    ): Pair<String, String> {
        val systemInstruction = buildSystemPrompt(profile, GolaModule.ORCHESTRATOR, memories)
        val prompt = """
OBJETIVO PRINCIPAL: $goal

ETAPA ATUAL: ${step.title}
DESCRIÇÃO: ${step.description}
FERRAMENTA: ${step.tool}

CONTEXTO DAS ETAPAS ANTERIORES:
${previousOutputs.ifBlank { "Esta é a primeira etapa." }.take(6000)}

Execute esta etapa de verdade entregando conteúdo concreto, prático, estruturado e pronto para uso em português brasileiro. Não explique apenas como fazer — produza o material desta etapa.
        """.trimIndent()

        return runWithFallback(
            primaryModelId = profile.modelId,
            systemInstruction = systemInstruction,
            maxTokens = 4096
        ) { model, _ ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString().ifBlank { "Etapa concluída sem texto adicional." }
        }
    }

    suspend fun auditOrchestration(
        profile: UserProfile,
        goal: String,
        steps: List<OrchestrationStep>
    ): QualityAuditResult {
        val systemInstruction = buildSystemPrompt(profile, GolaModule.ORCHESTRATOR, emptyList())
        val compiled = steps.joinToString("\n\n") { s ->
            "### ${s.title} (${s.tool})\n${s.output.take(1500)}"
        }.take(9000)

        val prompt = """
Faça uma auditoria rigorosa de qualidade da entrega abaixo para o objetivo:
"$goal"

ENTREGA PRODUZIDA:
$compiled

Verifique:
1. Se respondeu diretamente ao objetivo pedido.
2. Se há inconsistências lógicas ou de cálculo.
3. Quais dados ainda precisam de confirmação externa.
4. Quais melhorias práticas elevam o resultado.
        """.trimIndent()

        val (jsonText, _) = runWithFallback(
            primaryModelId = profile.modelId,
            systemInstruction = systemInstruction,
            schema = auditSchema,
            maxTokens = 4096
        ) { model, _ ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        val obj = JSONObject(jsonText)
        val impArr = obj.optJSONArray("improvements") ?: JSONArray()
        val improvements = (0 until impArr.length()).mapNotNull { idx ->
            impArr.optString(idx).takeIf { it.isNotBlank() }?.take(280)
        }.take(8)

        return QualityAuditResult(
            qualityScore = obj.optInt("qualityScore", 82).coerceIn(0, 100),
            confidence = obj.optString("confidence", "media").takeIf { it in listOf("alta", "media", "baixa") } ?: "media",
            notes = obj.optString("notes", "Revisão concluída.").take(5500),
            improvements = improvements
        )
    }

    suspend fun suggestMemoryFromTurn(
        profile: UserProfile,
        userText: String,
        assistantText: String
    ): MemorySuggestion? {
        if (!profile.memoryEnabled || userText.length < 18) return null
        val lower = userText.lowercase()
        val sensitiveTerms = listOf("senha", "cpf", "rg", "cartão", "cartao", "cvv", "pix", "token", "chave privada")
        if (sensitiveTerms.any { it in lower }) return null

        val prompt = """
Analise se a mensagem do usuário contém alguma preferência pessoal durável, projeto, meta ou decisão útil para lembrar em conversas futuras.
Nunca sugira armazenar dados sensíveis (senhas, documentos, saúde íntima, finanças bancárias exatas).

USUÁRIO: ${userText.take(600)}
ASSISTENTE: ${assistantText.take(400)}
        """.trimIndent()

        return try {
            val (jsonText, _) = runWithFallback(
                primaryModelId = GolaModelProfile.FLASH_LITE.modelId,
                systemInstruction = "Você extrai sugestões discretas de memória em JSON. Se não houver fato durável claro, defina shouldRemember como false.",
                schema = memorySuggestionSchema,
                maxTokens = 1024
            ) { model, _ ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            val obj = JSONObject(jsonText)
            if (!obj.optBoolean("shouldRemember", false)) return null
            val title = obj.optString("title").trim()
            val content = obj.optString("content").trim()
            if (title.isBlank() || content.isBlank()) return null
            MemorySuggestion(
                category = MemoryCategory.fromId(obj.optString("category", "preferencia")),
                title = title.take(100),
                content = content.take(400)
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(AI_TAG, "Memory suggestion skipped: ${e.message}")
            null
        }
    }

    suspend fun generateImageReal(prompt: String, referenceBitmap: Bitmap? = null): Bitmap {
        return withTimeout(IMAGE_TIMEOUT_MS) {
            val response = if (referenceBitmap != null) {
                imageModel.generateContent(
                    content {
                        image(referenceBitmap)
                        text(prompt)
                    }
                )
            } else {
                imageModel.generateContent(prompt)
            }
            val imagePart = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
            imagePart?.image ?: throw IllegalStateException(
                "O modelo não retornou nenhuma imagem. Verifique se o projeto Firebase está no plano Blaze com cota ativa."
            )
        }
    }

    private fun inferConfidenceLabel(text: String, module: GolaModule): String {
        val lower = text.lowercase()
        return when {
            "baixa confiança" in lower || "não tenho certeza" in lower || "não tenho acesso" in lower -> "media"
            module == GolaModule.RESEARCH -> "media"
            else -> "alta"
        }
    }

    fun readableAiError(error: Throwable): String {
        val msg = error.message.orEmpty()
        return when {
            error is TimeoutCancellationException ->
                "Tempo limite esgotado ao aguardar o modelo. Tente novamente ou use um prompt mais direto."
            "app check" in msg.lowercase() || "403" in msg ->
                "Falha de verificação App Check (HTTP 403). Certifique-se de que o ambiente de depuração está registrado."
            "429" in msg || "quota" in msg.lowercase() || "resource_exhausted" in msg.lowercase() ->
                "Limite de uso ou cota do modelo atingida no momento. Aguarde instantes ou verifique o plano Blaze."
            "blaze" in msg.lowercase() || "billing" in msg.lowercase() ->
                "Este recurso requer o plano pay-as-you-go (Blaze) ativo no projeto Firebase."
            else -> msg.ifBlank { "Erro ao se comunicar com a inteligência artificial." }
        }
    }
}
