package com.example.data

import com.example.core.AppLanguage
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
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
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) { "User must be signed in with Google before accessing Firestore." }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    // --- USER PREFERENCES ---

    fun observeUserPreferences(uid: String): Flow<UserPreferences?> = flow {
        val path = "users/$uid"
        emitAll(
            userDoc(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserPreferences::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    logIfAuthenticatedFirestoreError(error, uid, OperationType.GET, path)
                    throw error
                }
        )
    }

    suspend fun ensureUserPreferences(displayName: String?): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val docRef = userDoc(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val safeName = displayName?.trim()?.take(100)?.takeIf { it.isNotEmpty() }
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    if (safeName != null) put("displayName", safeName)
                    put("language", AppLanguage.GUJARATI.name)
                    put("autoSpeak", false)
                    put("speechRate", 1.0)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserPreferences(
        language: AppLanguage? = null,
        autoSpeak: Boolean? = null,
        speechRate: Double? = null
    ): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val docRef = userDoc(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    auth.currentUser?.displayName?.trim()?.take(100)?.takeIf { it.isNotEmpty() }
                        ?.let { put("displayName", it) }
                    put("language", (language ?: AppLanguage.GUJARATI).name)
                    put("autoSpeak", autoSpeak ?: false)
                    put("speechRate", (speechRate ?: 1.0).coerceIn(0.5, 2.0))
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            } else {
                val updates = buildMap<String, Any> {
                    language?.let { put("language", it.name) }
                    autoSpeak?.let { put("autoSpeak", it) }
                    speechRate?.let { put("speechRate", it.coerceIn(0.5, 2.0)) }
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- CONVERSATIONS & MESSAGES ---

    fun observeConversations(uid: String): Flow<List<ChatConversation>> = flow {
        val path = "users/$uid/conversations"
        emitAll(
            userDoc(uid).collection("conversations")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChatConversation::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logIfAuthenticatedFirestoreError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeMessages(uid: String, conversationId: String): Flow<List<ChatMessage>> = flow {
        val path = "users/$uid/conversations/$conversationId/messages"
        emitAll(
            userDoc(uid).collection("conversations")
                .document(conversationId)
                .collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logIfAuthenticatedFirestoreError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun createConversation(
        title: String,
        persona: AgentPersona,
        language: AppLanguage,
        initialPreview: String
    ): Result<String> {
        var path = "users/unauthenticated/conversations"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("conversations").document()
            path = docRef.path
            val safeTitle = title.trim().ifBlank { persona.title(language) }.take(160)
            val safePreview = initialPreview.trim().take(300)
            val payload = mapOf(
                "userId" to uid,
                "title" to safeTitle,
                "agentType" to persona.name,
                "language" to language.name,
                "lastMessagePreview" to safePreview,
                "messageCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun appendMessage(
        conversationId: String,
        role: String,
        content: String,
        language: AppLanguage,
        newMessageCount: Long
    ): Result<String> {
        var path = "users/unauthenticated/conversations/$conversationId/messages"
        return try {
            val uid = requireUserId()
            require(conversationId.isNotBlank()) { "Conversation ID must not be blank" }
            val safeContent = content.trim().take(30000)
            require(safeContent.isNotEmpty()) { "Message content cannot be blank" }
            require(role == "USER" || role == "MODEL") { "Invalid message role" }

            val convRef = userDoc(uid).collection("conversations").document(conversationId)
            val msgRef = convRef.collection("messages").document()
            path = msgRef.path

            val msgPayload = mapOf(
                "userId" to uid,
                "conversationId" to conversationId,
                "role" to role,
                "content" to safeContent,
                "language" to language.name,
                "createdAt" to FieldValue.serverTimestamp()
            )
            val convUpdate = mapOf(
                "lastMessagePreview" to safeContent.replace("\n", " ").take(300),
                "messageCount" to newMessageCount.coerceIn(0L, 10000L),
                "language" to language.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            db.runBatch { batch ->
                batch.set(msgRef, msgPayload)
                batch.update(convRef, convUpdate)
            }.await()

            Result.success(msgRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteConversation(conversationId: String): Result<Unit> {
        var path = "users/unauthenticated/conversations/$conversationId"
        return try {
            val uid = requireUserId()
            require(conversationId.isNotBlank()) { "Conversation ID must not be blank" }
            val convRef = userDoc(uid).collection("conversations").document(conversationId)
            path = convRef.path

            val messages = convRef.collection("messages").get().await()
            messages.documents.chunked(400).forEach { chunk ->
                db.runBatch { batch ->
                    chunk.forEach { batch.delete(it.reference) }
                }.await()
            }
            convRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun clearAllConversations(): Result<Unit> {
        var path = "users/unauthenticated/conversations"
        return try {
            val uid = requireUserId()
            path = "users/$uid/conversations"
            val convs = userDoc(uid).collection("conversations").get().await()
            for (convDoc in convs.documents) {
                val msgs = convDoc.reference.collection("messages").get().await()
                msgs.documents.chunked(400).forEach { chunk ->
                    db.runBatch { batch ->
                        chunk.forEach { batch.delete(it.reference) }
                    }.await()
                }
                convDoc.reference.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- PERSONAL NOTES, REMINDERS & TASKS ---

    fun observePersonalItems(uid: String): Flow<List<PersonalItem>> = flow {
        val path = "users/$uid/personal_items"
        emitAll(
            userDoc(uid).collection("personal_items")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PersonalItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logIfAuthenticatedFirestoreError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun savePersonalItem(
        itemId: String? = null,
        itemType: PersonalItemType,
        category: TaskCategory = TaskCategory.PERSONAL,
        title: String,
        content: String,
        completed: Boolean,
        dueDateText: String?,
        priority: PriorityLevel
    ): Result<Unit> {
        var path = "users/unauthenticated/personal_items"
        return try {
            val uid = requireUserId()
            val safeTitle = title.trim().take(200)
            require(safeTitle.isNotEmpty()) { "Title cannot be empty" }
            val safeContent = content.trim().take(10000)
            val safeDue = dueDateText?.trim()?.take(100)?.takeIf { it.isNotEmpty() }

            if (itemId.isNullOrBlank()) {
                val docRef = userDoc(uid).collection("personal_items").document()
                path = docRef.path
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("itemType", itemType.name)
                    put("category", category.name)
                    put("title", safeTitle)
                    put("content", safeContent)
                    put("completed", completed)
                    if (safeDue != null) put("dueDateText", safeDue)
                    put("priority", priority.name)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            } else {
                val docRef = userDoc(uid).collection("personal_items").document(itemId)
                path = docRef.path
                val updates = mutableMapOf<String, Any?>(
                    "itemType" to itemType.name,
                    "category" to category.name,
                    "title" to safeTitle,
                    "content" to safeContent,
                    "completed" to completed,
                    "priority" to priority.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (safeDue != null) {
                    updates["dueDateText"] = safeDue
                } else {
                    updates["dueDateText"] = FieldValue.delete()
                }
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun togglePersonalItemCompleted(itemId: String, completed: Boolean): Result<Unit> {
        var path = "users/unauthenticated/personal_items/$itemId"
        return try {
            val uid = requireUserId()
            require(itemId.isNotBlank()) { "Item ID must not be blank" }
            val docRef = userDoc(uid).collection("personal_items").document(itemId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "completed" to completed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePersonalItem(itemId: String): Result<Unit> {
        var path = "users/unauthenticated/personal_items/$itemId"
        return try {
            val uid = requireUserId()
            require(itemId.isNotBlank()) { "Item ID must not be blank" }
            val docRef = userDoc(uid).collection("personal_items").document(itemId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- SAVED DRAFTS & PROMPTS ---

    fun observeSavedDrafts(uid: String): Flow<List<SavedDraft>> = flow {
        val path = "users/$uid/saved_drafts"
        emitAll(
            userDoc(uid).collection("saved_drafts")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SavedDraft::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logIfAuthenticatedFirestoreError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun saveDraft(
        draftId: String? = null,
        toolType: String,
        platform: SocialPlatform,
        language: AppLanguage,
        title: String,
        promptInput: String,
        content: String,
        tags: List<String> = emptyList()
    ): Result<String> {
        var path = "users/unauthenticated/saved_drafts"
        return try {
            val uid = requireUserId()
            val safeTitle = title.trim().ifBlank { "AI Draft" }.take(200)
            val safePrompt = promptInput.trim().take(3000)
            val safeContent = content.trim().take(30000)
            require(safeContent.isNotEmpty()) { "Draft content cannot be empty" }
            val safeTags = tags.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(15)

            if (draftId.isNullOrBlank()) {
                val docRef = userDoc(uid).collection("saved_drafts").document()
                path = docRef.path
                val payload = mapOf(
                    "userId" to uid,
                    "toolType" to toolType,
                    "platform" to platform.name,
                    "language" to language.name,
                    "title" to safeTitle,
                    "promptInput" to safePrompt,
                    "content" to safeContent,
                    "tags" to safeTags,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                Result.success(docRef.id)
            } else {
                val docRef = userDoc(uid).collection("saved_drafts").document(draftId)
                path = docRef.path
                docRef.update(
                    mapOf(
                        "title" to safeTitle,
                        "platform" to platform.name,
                        "language" to language.name,
                        "promptInput" to safePrompt,
                        "content" to safeContent,
                        "tags" to safeTags,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(draftId)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDraft(draftId: String): Result<Unit> {
        var path = "users/unauthenticated/saved_drafts/$draftId"
        return try {
            val uid = requireUserId()
            require(draftId.isNotBlank()) { "Draft ID must not be blank" }
            val docRef = userDoc(uid).collection("saved_drafts").document(draftId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- CONTENT CALENDAR ---

    fun observeCalendarEntries(uid: String): Flow<List<CalendarEntry>> = flow {
        val path = "users/$uid/calendar_entries"
        emitAll(
            userDoc(uid).collection("calendar_entries")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CalendarEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.scheduledDate }
                }
                .catch { error ->
                    logIfAuthenticatedFirestoreError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun saveCalendarEntry(
        entryId: String? = null,
        title: String,
        platform: SocialPlatform,
        scheduledDate: String,
        status: CalendarStatus,
        notes: String,
        linkedDraftId: String? = null
    ): Result<Unit> {
        var path = "users/unauthenticated/calendar_entries"
        return try {
            val uid = requireUserId()
            val safeTitle = title.trim().take(200)
            require(safeTitle.isNotEmpty()) { "Calendar title cannot be empty" }
            val safeDate = scheduledDate.trim().ifBlank { "Upcoming" }.take(40)
            val safeNotes = notes.trim().take(5000)
            val safeLinked = linkedDraftId?.trim()?.take(128)?.takeIf { it.isNotEmpty() }

            if (entryId.isNullOrBlank()) {
                val docRef = userDoc(uid).collection("calendar_entries").document()
                path = docRef.path
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("title", safeTitle)
                    put("platform", platform.name)
                    put("scheduledDate", safeDate)
                    put("status", status.name)
                    put("notes", safeNotes)
                    if (safeLinked != null) put("linkedDraftId", safeLinked)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            } else {
                val docRef = userDoc(uid).collection("calendar_entries").document(entryId)
                path = docRef.path
                val updates = mutableMapOf<String, Any?>(
                    "title" to safeTitle,
                    "platform" to platform.name,
                    "scheduledDate" to safeDate,
                    "status" to status.name,
                    "notes" to safeNotes,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (safeLinked != null) {
                    updates["linkedDraftId"] = safeLinked
                } else {
                    updates["linkedDraftId"] = FieldValue.delete()
                }
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCalendarStatus(entryId: String, status: CalendarStatus): Result<Unit> {
        var path = "users/unauthenticated/calendar_entries/$entryId"
        return try {
            val uid = requireUserId()
            require(entryId.isNotBlank()) { "Calendar ID must not be blank" }
            val docRef = userDoc(uid).collection("calendar_entries").document(entryId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCalendarEntry(entryId: String): Result<Unit> {
        var path = "users/unauthenticated/calendar_entries/$entryId"
        return try {
            val uid = requireUserId()
            require(entryId.isNotBlank()) { "Calendar ID must not be blank" }
            val docRef = userDoc(uid).collection("calendar_entries").document(entryId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun logIfAuthenticatedFirestoreError(
        error: Throwable,
        expectedUid: String,
        operationType: OperationType,
        path: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception) ?: return
        if (auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }
}
