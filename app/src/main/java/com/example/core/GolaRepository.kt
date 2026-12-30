package com.example.core

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class GolaRepository(
    private val db: FirebaseFirestore
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(expectedUserId: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Usuário precisa estar autenticado com o Google.")
        check(uid == expectedUserId) { "Sessão alterada; operação cancelada por segurança." }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)
    private fun conversationsCol(uid: String) = userDoc(uid).collection("conversations")
    private fun messagesCol(uid: String, conversationId: String) =
        conversationsCol(uid).document(conversationId).collection("messages")
    private fun memoriesCol(uid: String) = userDoc(uid).collection("memories")
    private fun orchestrationsCol(uid: String) = userDoc(uid).collection("orchestrations")
    private fun activityCol(uid: String) = userDoc(uid).collection("activity")

    // --- Profile & Settings ---
    fun observeProfile(userId: String): Flow<UserProfile?> =
        userDoc(userId)
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                logIfActiveError(error, OperationType.GET, "users/$userId", userId)
                throw error
            }

    suspend fun ensureUserProfile(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val snap = userDoc(uid).get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "assistantName" to "GOLA.IA",
                    "personality" to "Estratégica, comunicativa, criativa e objetiva",
                    "tone" to "Natural, educado e confiante",
                    "detailLevel" to "equilibrado",
                    "language" to "pt-BR",
                    "modelId" to GolaModelProfile.HYDROGEN.modelId,
                    "voiceName" to "",
                    "memoryEnabled" to true,
                    "autoSpeak" to false,
                    "activityLogEnabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userDoc(uid).set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(userId: String, profile: UserProfile): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val cleanName = profile.assistantName.trim().take(40).ifBlank { "GOLA.IA" }
            val cleanPersonality = profile.personality.trim().take(120).ifBlank { "Estratégica e objetiva" }
            val cleanTone = profile.tone.trim().take(80).ifBlank { "Natural e confiante" }
            val validDetail = profile.detailLevel.takeIf { it in listOf("objetivo", "equilibrado", "aprofundado") } ?: "equilibrado"
            val payload = mapOf(
                "assistantName" to cleanName,
                "personality" to cleanPersonality,
                "tone" to cleanTone,
                "detailLevel" to validDetail,
                "language" to profile.language.trim().take(20).ifBlank { "pt-BR" },
                "modelId" to profile.modelId.trim().take(80).ifBlank { GolaModelProfile.HYDROGEN.modelId },
                "voiceName" to profile.voiceName.take(120),
                "memoryEnabled" to profile.memoryEnabled,
                "autoSpeak" to profile.autoSpeak,
                "activityLogEnabled" to profile.activityLogEnabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val snap = userDoc(uid).get().await()
            if (!snap.exists()) {
                val createPayload = payload + mapOf(
                    "userId" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                userDoc(uid).set(createPayload).await()
            } else {
                userDoc(uid).update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Conversations ---
    fun observeConversations(userId: String): Flow<List<GolaConversation>> =
        conversationsCol(userId)
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .limit(80)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(GolaConversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                logIfActiveError(error, OperationType.LIST, "users/$userId/conversations", userId)
                throw error
            }

    suspend fun createConversation(
        userId: String,
        title: String,
        module: GolaModule,
        modelId: String
    ): Result<String> {
        val path = "users/$userId/conversations"
        return try {
            val uid = requireUserId(userId)
            val ref = conversationsCol(uid).document()
            val payload = mapOf(
                "userId" to uid,
                "title" to title.trim().take(140).ifBlank { "Nova conversa" },
                "module" to module.id,
                "modelId" to modelId.take(80).ifBlank { GolaModelProfile.HYDROGEN.modelId },
                "lastPreview" to "",
                "messageCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateConversationMeta(
        userId: String,
        conversationId: String,
        title: String? = null,
        lastPreview: String? = null,
        incrementMessages: Long = 0L,
        modelId: String? = null
    ): Result<Unit> {
        val path = "users/$userId/conversations/$conversationId"
        return try {
            val uid = requireUserId(userId)
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (title != null) updates["title"] = title.trim().take(140).ifBlank { "Nova conversa" }
            if (lastPreview != null) updates["lastPreview"] = lastPreview.trim().take(280)
            if (modelId != null) updates["modelId"] = modelId.take(80)
            if (incrementMessages != 0L) updates["messageCount"] = FieldValue.increment(incrementMessages)
            conversationsCol(uid).document(conversationId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteConversation(userId: String, conversationId: String): Result<Unit> {
        val path = "users/$userId/conversations/$conversationId"
        return try {
            val uid = requireUserId(userId)
            val msgs = messagesCol(uid, conversationId).limit(200).get().await()
            msgs.documents.chunked(400).forEach { batchDocs ->
                val batch = db.batch()
                batchDocs.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            conversationsCol(uid).document(conversationId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun clearAllConversations(userId: String): Result<Unit> {
        val path = "users/$userId/conversations"
        return try {
            val uid = requireUserId(userId)
            val convs = conversationsCol(uid).get().await()
            for (conv in convs.documents) {
                deleteConversation(uid, conv.id)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Messages ---
    fun observeMessages(userId: String, conversationId: String): Flow<List<GolaMessage>> =
        messagesCol(userId, conversationId)
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .limit(200)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(GolaMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                logIfActiveError(error, OperationType.LIST, "users/$userId/conversations/$conversationId/messages", userId)
                throw error
            }

    suspend fun addMessage(
        userId: String,
        conversationId: String,
        role: String,
        content: String,
        modelUsed: String,
        confidence: String? = null,
        sources: List<String> = emptyList(),
        hasAttachment: Boolean = false,
        attachmentLabel: String? = null
    ): Result<String> {
        val path = "users/$userId/conversations/$conversationId/messages"
        return try {
            val uid = requireUserId(userId)
            val ref = messagesCol(uid, conversationId).document()
            val rawMap = mapOf<String, Any?>(
                "userId" to uid,
                "role" to if (role == "assistant") "assistant" else "user",
                "content" to content.take(58000).ifBlank { "(sem conteúdo)" },
                "modelUsed" to modelUsed.take(80),
                "confidence" to confidence?.take(40)?.ifBlank { null },
                "sources" to sources.take(20).takeIf { it.isNotEmpty() },
                "hasAttachment" to hasAttachment,
                "attachmentLabel" to attachmentLabel?.take(160)?.ifBlank { null },
                "createdAt" to FieldValue.serverTimestamp()
            )
            @Suppress("UNCHECKED_CAST")
            val payload = rawMap.filterValues { it != null } as Map<String, Any>
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Persistent Memories ---
    fun observeMemories(userId: String): Flow<List<MemoryItem>> =
        memoriesCol(userId)
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .limit(150)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(MemoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                logIfActiveError(error, OperationType.LIST, "users/$userId/memories", userId)
                throw error
            }

    suspend fun saveMemory(
        userId: String,
        category: MemoryCategory,
        title: String,
        content: String,
        source: String = "usuário",
        enabled: Boolean = true
    ): Result<String> {
        val path = "users/$userId/memories"
        return try {
            val uid = requireUserId(userId)
            val ref = memoriesCol(uid).document()
            val payload = mapOf(
                "userId" to uid,
                "category" to category.id,
                "title" to title.trim().take(120).ifBlank { "Memória" },
                "content" to content.trim().take(3800).ifBlank { "Detalhe salvo" },
                "source" to source.trim().take(120).ifBlank { "usuário" },
                "enabled" to enabled,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMemory(
        userId: String,
        memoryId: String,
        category: MemoryCategory,
        title: String,
        content: String,
        enabled: Boolean
    ): Result<Unit> {
        val path = "users/$userId/memories/$memoryId"
        return try {
            val uid = requireUserId(userId)
            val payload = mapOf(
                "category" to category.id,
                "title" to title.trim().take(120).ifBlank { "Memória" },
                "content" to content.trim().take(3800).ifBlank { "Detalhe salvo" },
                "enabled" to enabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            memoriesCol(uid).document(memoryId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMemory(userId: String, memoryId: String): Result<Unit> {
        val path = "users/$userId/memories/$memoryId"
        return try {
            val uid = requireUserId(userId)
            memoriesCol(uid).document(memoryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- GOLA Orquestradora Tasks ---
    fun observeOrchestrations(userId: String): Flow<List<OrchestrationTask>> =
        orchestrationsCol(userId)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(40)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(OrchestrationTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                logIfActiveError(error, OperationType.LIST, "users/$userId/orchestrations", userId)
                throw error
            }

    suspend fun createOrchestration(
        userId: String,
        goal: String,
        modelUsed: String
    ): Result<String> {
        val path = "users/$userId/orchestrations"
        return try {
            val uid = requireUserId(userId)
            val ref = orchestrationsCol(uid).document()
            val payload = mapOf(
                "userId" to uid,
                "goal" to goal.trim().take(1950),
                "status" to "planning",
                "summary" to "",
                "qualityScore" to 0L,
                "confidence" to "pendente",
                "verificationNotes" to "",
                "improvements" to emptyList<String>(),
                "steps" to emptyList<Map<String, Any>>(),
                "modelUsed" to modelUsed.take(80),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOrchestration(
        userId: String,
        taskId: String,
        status: String,
        summary: String,
        qualityScore: Int,
        confidence: String,
        verificationNotes: String,
        improvements: List<String>,
        steps: List<OrchestrationStep>,
        modelUsed: String
    ): Result<Unit> {
        val path = "users/$userId/orchestrations/$taskId"
        return try {
            val uid = requireUserId(userId)
            val validStatus = status.takeIf { it in listOf("planning", "running", "completed", "error", "cancelled") } ?: "running"
            val stepMaps = steps.take(15).map { step ->
                mapOf(
                    "stepId" to step.stepId.take(40),
                    "title" to step.title.take(140),
                    "description" to step.description.take(400),
                    "tool" to step.tool.take(80),
                    "status" to step.status.take(30),
                    "output" to step.output.take(4500)
                )
            }
            val payload = mapOf(
                "status" to validStatus,
                "summary" to summary.take(11500),
                "qualityScore" to qualityScore.coerceIn(0, 100).toLong(),
                "confidence" to confidence.take(40),
                "verificationNotes" to verificationNotes.take(5800),
                "improvements" to improvements.take(15).map { it.take(300) },
                "steps" to stepMaps,
                "modelUsed" to modelUsed.take(80),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            orchestrationsCol(uid).document(taskId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteOrchestration(userId: String, taskId: String): Result<Unit> {
        val path = "users/$userId/orchestrations/$taskId"
        return try {
            val uid = requireUserId(userId)
            orchestrationsCol(uid).document(taskId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Activity Audit Log ---
    fun observeActivityLogs(userId: String): Flow<List<ActivityLog>> =
        activityCol(userId)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(50)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(ActivityLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                logIfActiveError(error, OperationType.LIST, "users/$userId/activity", userId)
                throw error
            }

    suspend fun logActivity(
        userId: String,
        action: String,
        module: String,
        detail: String
    ): Result<Unit> {
        val path = "users/$userId/activity"
        return try {
            val uid = requireUserId(userId)
            val payload = mapOf(
                "userId" to uid,
                "action" to action.trim().take(120).ifBlank { "Ação" },
                "module" to module.trim().take(60).ifBlank { "sistema" },
                "detail" to detail.trim().take(480),
                "createdAt" to FieldValue.serverTimestamp()
            )
            activityCol(uid).document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private fun logIfActiveError(error: Throwable, op: OperationType, path: String, expectedUid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val ex = firestoreError ?: (error as? Exception)
        if (ex != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(ex, op, path)
        }
    }
}
