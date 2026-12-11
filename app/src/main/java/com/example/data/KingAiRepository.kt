package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.google.firebase.Firebase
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

class KingAiRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        val path = "users/$uid"
        emitAll(
            userDoc(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    handleStreamError(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observePosts(userId: String): Flow<List<ContentPost>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        val path = "users/$uid/posts"
        emitAll(
            userDoc(uid).collection("posts")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ContentPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeComments(userId: String): Flow<List<AudienceComment>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        val path = "users/$uid/comments"
        emitAll(
            userDoc(uid).collection("comments")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(AudienceComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeAutomations(userId: String): Flow<List<AutomationRule>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        val path = "users/$uid/automations"
        emitAll(
            userDoc(uid).collection("automations")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(AutomationRule::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeActivities(userId: String): Flow<List<ActivityLog>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        val path = "users/$uid/activities"
        emitAll(
            userDoc(uid).collection("activities")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(20)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ActivityLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    private fun handleStreamError(error: Throwable, op: OperationType, path: String, uid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    suspend fun ensureUserProfile(displayName: String, themeMode: String = "DARK"): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            path = ref.path
            val existing = ref.get().await()
            if (!existing.exists()) {
                val safeName = displayName.trim().ifBlank { "Creator" }.take(80)
                val safeTheme = if (themeMode in listOf("DARK", "LIGHT", "SYSTEM")) themeMode else "DARK"
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "themeMode" to safeTheme,
                    "preferredLanguage" to AssistantLanguage.AUTO.name,
                    "voiceFeedbackEnabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserPreferences(
        themeMode: String? = null,
        preferredLanguage: AssistantLanguage? = null,
        voiceFeedbackEnabled: Boolean? = null,
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            path = ref.path
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (themeMode != null && themeMode in listOf("DARK", "LIGHT", "SYSTEM")) {
                updates["themeMode"] = themeMode
            }
            if (preferredLanguage != null) {
                updates["preferredLanguage"] = preferredLanguage.name
            }
            if (voiceFeedbackEnabled != null) {
                updates["voiceFeedbackEnabled"] = voiceFeedbackEnabled
            }
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createPost(
        title: String,
        caption: String,
        hashtags: List<String>,
        platform: SocialPlatform,
        contentType: ContentType,
        status: PostStatus,
        scheduledAtMillis: Long = 0L,
        mediaUri: String = "",
        scriptNotes: String = "",
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/posts"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(150)
            require(cleanTitle.isNotEmpty()) { "Title cannot be empty" }
            val docRef = userDoc(uid).collection("posts").document()
            path = docRef.path
            val cleanTags = hashtags.map { it.trim() }.filter { it.isNotEmpty() }.take(30)
            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "caption" to caption.trim().take(2200),
                "hashtags" to cleanTags,
                "platform" to platform.name,
                "contentType" to contentType.name,
                "status" to status.name,
                "scheduledAtMillis" to scheduledAtMillis.coerceAtLeast(0L),
                "mediaUri" to mediaUri.trim().take(1000),
                "scriptNotes" to scriptNotes.trim().take(5000),
                "viewsCount" to 0L,
                "likesCount" to 0L,
                "commentsCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun updatePostStatus(
        postId: String,
        status: PostStatus,
        scheduledAtMillis: Long? = null,
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/posts/$postId"
        return try {
            val uid = requireUserId()
            require(postId.isNotBlank()) { "Post ID required" }
            val docRef = userDoc(uid).collection("posts").document(postId)
            path = docRef.path
            val updates = mutableMapOf<String, Any>(
                "status" to status.name,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (scheduledAtMillis != null) {
                updates["scheduledAtMillis"] = scheduledAtMillis.coerceAtLeast(0L)
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePostMetrics(
        postId: String,
        viewsCount: Long,
        likesCount: Long,
        commentsCount: Long,
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/posts/$postId"
        return try {
            val uid = requireUserId()
            require(postId.isNotBlank()) { "Post ID required" }
            val docRef = userDoc(uid).collection("posts").document(postId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "viewsCount" to viewsCount.coerceIn(0L, 1_000_000_000L),
                    "likesCount" to likesCount.coerceIn(0L, 1_000_000_000L),
                    "commentsCount" to commentsCount.coerceIn(0L, 1_000_000_000L),
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun deletePost(postId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/posts/$postId"
        return try {
            val uid = requireUserId()
            require(postId.isNotBlank()) { "Post ID required" }
            val docRef = userDoc(uid).collection("posts").document(postId)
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

    suspend fun addComment(
        authorName: String,
        authorHandle: String,
        platform: SocialPlatform,
        postTitle: String,
        commentText: String,
        sentiment: CommentSentiment,
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/comments"
        return try {
            val uid = requireUserId()
            val cleanAuthor = authorName.trim().take(80)
            val cleanHandle = authorHandle.trim().ifBlank { "@viewer" }.take(60)
            val cleanPost = postTitle.trim().ifBlank { "Latest Reel" }.take(150)
            val cleanComment = commentText.trim().take(1000)
            require(cleanAuthor.isNotEmpty() && cleanComment.isNotEmpty()) {
                "Author and comment text are required"
            }
            val docRef = userDoc(uid).collection("comments").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "authorName" to cleanAuthor,
                "authorHandle" to cleanHandle,
                "platform" to platform.name,
                "postTitle" to cleanPost,
                "commentText" to cleanComment,
                "replyText" to "",
                "status" to CommentStatus.PENDING.name,
                "sentiment" to sentiment.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun replyToComment(commentId: String, replyText: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/comments/$commentId"
        return try {
            val uid = requireUserId()
            require(commentId.isNotBlank()) { "Comment ID required" }
            val cleanReply = replyText.trim().take(1000)
            require(cleanReply.isNotEmpty()) { "Reply cannot be empty" }
            val docRef = userDoc(uid).collection("comments").document(commentId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "replyText" to cleanReply,
                    "status" to CommentStatus.REPLIED.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun archiveComment(commentId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/comments/$commentId"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("comments").document(commentId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "status" to CommentStatus.ARCHIVED.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun deleteComment(commentId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/comments/$commentId"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("comments").document(commentId)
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

    suspend fun createAutomation(
        name: String,
        triggerType: AutomationTrigger,
        actionDescription: String,
        keywordFilter: String,
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/automations"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(100)
            val cleanAction = actionDescription.trim().take(400)
            require(cleanName.isNotEmpty() && cleanAction.isNotEmpty()) {
                "Automation name and action are required"
            }
            val docRef = userDoc(uid).collection("automations").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "name" to cleanName,
                "triggerType" to triggerType.name,
                "actionDescription" to cleanAction,
                "keywordFilter" to keywordFilter.trim().take(100),
                "enabled" to true,
                "runCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun toggleAutomation(automationId: String, enabled: Boolean): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/automations/$automationId"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("automations").document(automationId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "enabled" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun incrementAutomationRun(automationId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/automations/$automationId"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("automations").document(automationId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "runCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun deleteAutomation(automationId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/automations/$automationId"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("automations").document(automationId)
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

    suspend fun logActivity(
        title: String,
        detail: String,
        category: ActivityCategory,
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/activities"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(120)
            val cleanDetail = detail.trim().take(300)
            if (cleanTitle.isEmpty() || cleanDetail.isEmpty()) return Result.success(Unit)
            val docRef = userDoc(uid).collection("activities").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "detail" to cleanDetail,
                "category" to category.name,
                "createdAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }
}
