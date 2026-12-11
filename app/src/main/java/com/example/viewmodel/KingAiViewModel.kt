package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.KingAiService
import com.example.data.ActivityCategory
import com.example.data.ActivityLog
import com.example.data.AnalyticsInsightReport
import com.example.data.AssistantLanguage
import com.example.data.AudienceComment
import com.example.data.AutomationRule
import com.example.data.AutomationTrigger
import com.example.data.ChatMessage
import com.example.data.CommentSentiment
import com.example.data.ContentPost
import com.example.data.ContentType
import com.example.data.GeneratedCaptionPack
import com.example.data.GeneratedVideoScript
import com.example.data.KingAiRepository
import com.example.data.PostStatus
import com.example.data.SocialPlatform
import com.example.data.UserProfile
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "KingAiViewModel"
private const val STOP_TIMEOUT_MS = 5_000L

sealed interface DataState<out T> {
    data object Loading : DataState<Nothing>
    data class Success<T>(val data: T) : DataState<T>
    data class Error(val message: String) : DataState<Nothing>
}

sealed interface AiTaskState<out T> {
    data object Idle : AiTaskState<Nothing>
    data object Loading : AiTaskState<Nothing>
    data class Success<T>(val data: T) : AiTaskState<T>
    data class Error(val message: String) : AiTaskState<Nothing>
}

class KingAiViewModel(
    private val repository: KingAiRepository,
    private val aiService: KingAiService,
    private val currentUserId: String,
    private val userDisplayName: String,
) : ViewModel() {

    private fun unwrapFirestoreError(error: Throwable, fallbackMsg: String): DataState.Error {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        Log.w(TAG, fallbackMsg, root)
        return DataState.Error(root.localizedMessage ?: fallbackMsg)
    }

    val userProfile: StateFlow<UserProfile?> = repository.observeUserProfile(currentUserId)
        .catch { error ->
            unwrapFirestoreError(error, "Failed to load profile")
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val postsState: StateFlow<DataState<List<ContentPost>>> = repository.observePosts(currentUserId)
        .map<List<ContentPost>, DataState<List<ContentPost>>> { DataState.Success(it) }
        .catch { emit(unwrapFirestoreError(it, "Failed to load content library")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), DataState.Loading)

    val commentsState: StateFlow<DataState<List<AudienceComment>>> = repository.observeComments(currentUserId)
        .map<List<AudienceComment>, DataState<List<AudienceComment>>> { DataState.Success(it) }
        .catch { emit(unwrapFirestoreError(it, "Failed to load comments")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), DataState.Loading)

    val automationsState: StateFlow<DataState<List<AutomationRule>>> = repository.observeAutomations(currentUserId)
        .map<List<AutomationRule>, DataState<List<AutomationRule>>> { DataState.Success(it) }
        .catch { emit(unwrapFirestoreError(it, "Failed to load automations")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), DataState.Loading)

    val activitiesState: StateFlow<DataState<List<ActivityLog>>> = repository.observeActivities(currentUserId)
        .map<List<ActivityLog>, DataState<List<ActivityLog>>> { DataState.Success(it) }
        .catch { emit(unwrapFirestoreError(it, "Failed to load activity")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), DataState.Loading)

    private val conversationHistory = mutableListOf<Content>()

    private val _chatMessages = MutableStateFlow(
        listOf(
            ChatMessage(
                id = "greeting_initial",
                isUser = false,
                text = "Hello! I'm Jarwar AI. How can I help you today?"
            )
        )
    )
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _isAssistantBusy = MutableStateFlow(false)
    val isAssistantBusy: StateFlow<Boolean> = _isAssistantBusy.asStateFlow()

    private val _assistantError = MutableStateFlow<String?>(null)
    val assistantError: StateFlow<String?> = _assistantError.asStateFlow()

    private val _selectedLanguage = MutableStateFlow(AssistantLanguage.AUTO)
    val selectedLanguage: StateFlow<AssistantLanguage> = _selectedLanguage.asStateFlow()

    private val _voiceReadoutEnabled = MutableStateFlow(true)
    val voiceReadoutEnabled: StateFlow<Boolean> = _voiceReadoutEnabled.asStateFlow()

    private val _captionTask = MutableStateFlow<AiTaskState<GeneratedCaptionPack>>(AiTaskState.Idle)
    val captionTask: StateFlow<AiTaskState<GeneratedCaptionPack>> = _captionTask.asStateFlow()

    private val _videoScriptTask = MutableStateFlow<AiTaskState<GeneratedVideoScript>>(AiTaskState.Idle)
    val videoScriptTask: StateFlow<AiTaskState<GeneratedVideoScript>> = _videoScriptTask.asStateFlow()

    private val _analyticsTask = MutableStateFlow<AiTaskState<AnalyticsInsightReport>>(AiTaskState.Idle)
    val analyticsTask: StateFlow<AiTaskState<AnalyticsInsightReport>> = _analyticsTask.asStateFlow()

    private val _draftingCommentId = MutableStateFlow<String?>(null)
    val draftingCommentId: StateFlow<String?> = _draftingCommentId.asStateFlow()

    private val _draftedReplies = MutableStateFlow<Map<String, String>>(emptyMap())
    val draftedReplies: StateFlow<Map<String, String>> = _draftedReplies.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(displayName = userDisplayName)
        }
        viewModelScope.launch {
            userProfile.collect { profile ->
                if (profile != null) {
                    _selectedLanguage.value = AssistantLanguage.fromRaw(profile.preferredLanguage)
                    _voiceReadoutEnabled.value = profile.voiceFeedbackEnabled
                }
            }
        }
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun clearAssistantError() {
        _assistantError.value = null
    }

    fun setPreferredLanguage(language: AssistantLanguage) {
        _selectedLanguage.value = language
        viewModelScope.launch {
            repository.updateUserPreferences(preferredLanguage = language)
        }
    }

    fun setVoiceReadoutEnabled(enabled: Boolean) {
        _voiceReadoutEnabled.value = enabled
        viewModelScope.launch {
            repository.updateUserPreferences(voiceFeedbackEnabled = enabled)
        }
    }

    fun syncThemePreference(themeModeName: String) {
        viewModelScope.launch {
            repository.updateUserPreferences(themeMode = themeModeName)
        }
    }

    fun clearChatSession() {
        conversationHistory.clear()
        _assistantError.value = null
        _chatMessages.value = listOf(
            ChatMessage(
                id = UUID.randomUUID().toString(),
                isUser = false,
                text = "Hello! I'm Jarwar AI. How can I help you today?"
            )
        )
    }

    private fun buildWorkspaceContextSummary(): String {
        val posts = (postsState.value as? DataState.Success)?.data.orEmpty()
        val comments = (commentsState.value as? DataState.Success)?.data.orEmpty()
        val automations = (automationsState.value as? DataState.Success)?.data.orEmpty()
        val scheduled = posts.count { it.status == PostStatus.SCHEDULED.name }
        val drafts = posts.count { it.status == PostStatus.DRAFT.name }
        val published = posts.count { it.status == PostStatus.PUBLISHED.name }
        val totalViews = posts.sumOf { it.viewsCount }
        val totalLikes = posts.sumOf { it.likesCount }
        val pendingComments = comments.count { it.status == "PENDING" }
        val activeAutomations = automations.count { it.enabled }
        return "Posts=$published published, $scheduled scheduled, $drafts drafts; Views=$totalViews, Likes=$totalLikes; PendingComments=$pendingComments; ActiveAutomations=$activeAutomations"
    }

    fun sendCommand(
        rawInput: String,
        onAssistantReplyReady: (String) -> Unit = {},
    ) {
        val text = rawInput.trim()
        if (text.isEmpty() || _isAssistantBusy.value) return

        val shortcut = aiService.detectActionShortcut(text)
        val userMsg = ChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = text,
        )
        val replyId = UUID.randomUUID().toString()
        val streamingPlaceholder = ChatMessage(
            id = replyId,
            isUser = false,
            text = "",
            suggestedAction = shortcut?.first,
            suggestedActionLabel = shortcut?.second,
            isStreaming = true,
        )

        _assistantError.value = null
        _chatMessages.value = _chatMessages.value + userMsg + streamingPlaceholder
        _isAssistantBusy.value = true

        viewModelScope.launch {
            try {
                val replyText = aiService.sendAssistantMessageStream(
                    history = conversationHistory.toList(),
                    userMessage = text,
                    workspaceContext = buildWorkspaceContextSummary(),
                    preferredLanguage = _selectedLanguage.value,
                    onChunk = { partial ->
                        _chatMessages.value = _chatMessages.value.map { msg ->
                            if (msg.id == replyId) msg.copy(text = partial, isStreaming = true) else msg
                        }
                    }
                )

                if (replyText.isNotBlank()) {
                    conversationHistory.add(content("user") { text(text) })
                    conversationHistory.add(content("model") { text(replyText) })
                    _chatMessages.value = _chatMessages.value.map { msg ->
                        if (msg.id == replyId) msg.copy(text = replyText, isStreaming = false) else msg
                    }
                    repository.logActivity(
                        title = "Jarwar AI Command",
                        detail = text.take(140),
                        category = ActivityCategory.VOICE
                    )
                    if (_voiceReadoutEnabled.value) {
                        onAssistantReplyReady(replyText)
                    }
                } else {
                    _chatMessages.value = _chatMessages.value.filterNot { it.id == replyId }
                    _assistantError.value = "KING AI returned an empty response. Please try again."
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Assistant command timed out", e)
                _chatMessages.value = _chatMessages.value.filterNot { it.id == replyId }
                _assistantError.value = "Request timed out. Please check your connection and try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Assistant command failed", e)
                _chatMessages.value = _chatMessages.value.filterNot { it.id == replyId }
                _assistantError.value = e.localizedMessage ?: "Assistant failed to respond."
            } finally {
                _isAssistantBusy.value = false
            }
        }
    }

    fun generateCaptions(topic: String, platform: SocialPlatform, tone: String) {
        val cleanTopic = topic.trim()
        if (cleanTopic.isEmpty()) return
        viewModelScope.launch {
            _captionTask.value = AiTaskState.Loading
            try {
                val pack = aiService.generateCaptionsAndHashtags(
                    topic = cleanTopic,
                    platform = platform,
                    tone = tone,
                    language = _selectedLanguage.value
                )
                _captionTask.value = AiTaskState.Success(pack)
                repository.logActivity(
                    title = "AI Captions Generated",
                    detail = "${platform.label}: $cleanTopic",
                    category = ActivityCategory.CAPTION
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Caption generation timed out", e)
                _captionTask.value = AiTaskState.Error("Caption generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Caption generation failed", e)
                _captionTask.value = AiTaskState.Error(e.localizedMessage ?: "Failed to generate captions.")
            }
        }
    }

    fun generateVideoScript(idea: String, platform: SocialPlatform, durationSeconds: Int) {
        val cleanIdea = idea.trim()
        if (cleanIdea.isEmpty()) return
        viewModelScope.launch {
            _videoScriptTask.value = AiTaskState.Loading
            try {
                val script = aiService.generateVideoScript(
                    idea = cleanIdea,
                    platform = platform,
                    durationSeconds = durationSeconds,
                    language = _selectedLanguage.value
                )
                _videoScriptTask.value = AiTaskState.Success(script)
                repository.logActivity(
                    title = "AI Video Script Created",
                    detail = "${script.title} (${durationSeconds}s)",
                    category = ActivityCategory.VIDEO
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Video script timed out", e)
                _videoScriptTask.value = AiTaskState.Error("Video script generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Video script failed", e)
                _videoScriptTask.value = AiTaskState.Error(e.localizedMessage ?: "Failed to create video script.")
            }
        }
    }

    fun generateAnalyticsReport() {
        val posts = (postsState.value as? DataState.Success)?.data.orEmpty()
        val comments = (commentsState.value as? DataState.Success)?.data.orEmpty()
        viewModelScope.launch {
            _analyticsTask.value = AiTaskState.Loading
            try {
                val report = aiService.generateAnalyticsReport(
                    posts = posts,
                    comments = comments,
                    language = _selectedLanguage.value
                )
                _analyticsTask.value = AiTaskState.Success(report)
                repository.logActivity(
                    title = "AI Analytics Report",
                    detail = report.headline,
                    category = ActivityCategory.ANALYTICS
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Analytics report timed out", e)
                _analyticsTask.value = AiTaskState.Error("Analytics generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Analytics report failed", e)
                _analyticsTask.value = AiTaskState.Error(e.localizedMessage ?: "Failed to generate report.")
            }
        }
    }

    fun draftReplyForComment(comment: AudienceComment, tone: String = "Warm & Helpful") {
        viewModelScope.launch {
            _draftingCommentId.value = comment.id
            try {
                val reply = aiService.draftCommentReply(
                    comment = comment,
                    tone = tone,
                    language = _selectedLanguage.value
                )
                _draftedReplies.value = _draftedReplies.value + (comment.id to reply)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Reply drafting timed out", e)
                _statusBanner.value = "AI reply timed out. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Reply drafting failed", e)
                _statusBanner.value = e.localizedMessage ?: "Failed to draft reply."
            } finally {
                _draftingCommentId.value = null
            }
        }
    }

    fun saveContentPost(
        title: String,
        caption: String,
        hashtags: List<String>,
        platform: SocialPlatform,
        contentType: ContentType,
        status: PostStatus,
        scheduledAtMillis: Long = 0L,
        mediaUri: String = "",
        scriptNotes: String = "",
        activityCategory: ActivityCategory = ActivityCategory.REEL,
        successMessage: String = "Saved to Content Library",
    ) {
        viewModelScope.launch {
            val result = repository.createPost(
                title = title,
                caption = caption,
                hashtags = hashtags,
                platform = platform,
                contentType = contentType,
                status = status,
                scheduledAtMillis = scheduledAtMillis,
                mediaUri = mediaUri,
                scriptNotes = scriptNotes,
            )
            result.onSuccess {
                repository.logActivity(
                    title = "${contentType.label} ${status.label}",
                    detail = "${platform.label}: $title",
                    category = activityCategory
                )
                _statusBanner.value = successMessage
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Could not save content."
            }
        }
    }

    fun updatePostStatus(postId: String, title: String, status: PostStatus, scheduledAtMillis: Long? = null) {
        viewModelScope.launch {
            repository.updatePostStatus(postId, status, scheduledAtMillis)
                .onSuccess {
                    repository.logActivity(
                        title = "Post ${status.label}",
                        detail = title,
                        category = ActivityCategory.SCHEDULE
                    )
                    _statusBanner.value = "Updated status to ${status.label}"
                }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Update failed." }
        }
    }

    fun updatePostMetrics(postId: String, title: String, views: Long, likes: Long, comments: Long) {
        viewModelScope.launch {
            repository.updatePostMetrics(postId, views, likes, comments)
                .onSuccess {
                    repository.logActivity(
                        title = "Metrics Updated",
                        detail = "$title ($views views, $likes likes)",
                        category = ActivityCategory.ANALYTICS
                    )
                    _statusBanner.value = "Performance metrics saved"
                }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to update metrics." }
        }
    }

    fun deletePost(postId: String) {
        viewModelScope.launch {
            repository.deletePost(postId)
                .onSuccess { _statusBanner.value = "Removed from library" }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Delete failed." }
        }
    }

    fun addComment(
        authorName: String,
        authorHandle: String,
        platform: SocialPlatform,
        postTitle: String,
        commentText: String,
        sentiment: CommentSentiment,
    ) {
        viewModelScope.launch {
            repository.addComment(authorName, authorHandle, platform, postTitle, commentText, sentiment)
                .onSuccess {
                    repository.logActivity(
                        title = "Comment Logged",
                        detail = "$authorName on $postTitle",
                        category = ActivityCategory.COMMENT
                    )
                    _statusBanner.value = "Comment added to queue"
                }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Could not add comment." }
        }
    }

    fun submitCommentReply(commentId: String, authorName: String, replyText: String) {
        viewModelScope.launch {
            repository.replyToComment(commentId, replyText)
                .onSuccess {
                    repository.logActivity(
                        title = "Replied to $authorName",
                        detail = replyText.take(120),
                        category = ActivityCategory.COMMENT
                    )
                    _statusBanner.value = "Reply saved & marked replied"
                }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Could not save reply." }
        }
    }

    fun archiveComment(commentId: String) {
        viewModelScope.launch {
            repository.archiveComment(commentId)
                .onSuccess { _statusBanner.value = "Comment archived" }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Archive failed." }
        }
    }

    fun deleteComment(commentId: String) {
        viewModelScope.launch {
            repository.deleteComment(commentId)
                .onSuccess { _statusBanner.value = "Comment deleted" }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Delete failed." }
        }
    }

    fun createAutomation(
        name: String,
        triggerType: AutomationTrigger,
        actionDescription: String,
        keywordFilter: String,
    ) {
        viewModelScope.launch {
            repository.createAutomation(name, triggerType, actionDescription, keywordFilter)
                .onSuccess {
                    repository.logActivity(
                        title = "Automation Created",
                        detail = "$name (${triggerType.label})",
                        category = ActivityCategory.AUTOMATION
                    )
                    _statusBanner.value = "Automation rule active"
                }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to create automation." }
        }
    }

    fun toggleAutomation(automationId: String, name: String, enabled: Boolean) {
        viewModelScope.launch {
            repository.toggleAutomation(automationId, enabled)
                .onSuccess {
                    repository.logActivity(
                        title = if (enabled) "Automation Enabled" else "Automation Paused",
                        detail = name,
                        category = ActivityCategory.AUTOMATION
                    )
                }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to update rule." }
        }
    }

    fun runAutomationNow(automationId: String, name: String) {
        viewModelScope.launch {
            repository.incrementAutomationRun(automationId)
                .onSuccess {
                    repository.logActivity(
                        title = "Automation Executed",
                        detail = "Ran \"$name\" workflow",
                        category = ActivityCategory.AUTOMATION
                    )
                    _statusBanner.value = "Executed \"$name\""
                }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Run failed." }
        }
    }

    fun deleteAutomation(automationId: String) {
        viewModelScope.launch {
            repository.deleteAutomation(automationId)
                .onSuccess { _statusBanner.value = "Automation deleted" }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Delete failed." }
        }
    }
}
