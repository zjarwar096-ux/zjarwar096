package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class SocialPlatform(val label: String) {
    INSTAGRAM("Instagram"),
    TIKTOK("TikTok"),
    YOUTUBE_SHORTS("YouTube Shorts"),
    FACEBOOK("Facebook");

    companion object {
        fun fromRaw(raw: String): SocialPlatform =
            entries.firstOrNull { it.name == raw } ?: INSTAGRAM
    }
}

enum class ContentType(val label: String) {
    REEL("Reel"),
    VIDEO_SCRIPT("AI Video Script"),
    POST("Social Post"),
    CAPTION_PACK("Caption Pack");

    companion object {
        fun fromRaw(raw: String): ContentType =
            entries.firstOrNull { it.name == raw } ?: REEL
    }
}

enum class PostStatus(val label: String) {
    DRAFT("Draft"),
    SCHEDULED("Scheduled"),
    PUBLISHED("Published");

    companion object {
        fun fromRaw(raw: String): PostStatus =
            entries.firstOrNull { it.name == raw } ?: DRAFT
    }
}

enum class CommentStatus(val label: String) {
    PENDING("Pending"),
    REPLIED("Replied"),
    ARCHIVED("Archived");

    companion object {
        fun fromRaw(raw: String): CommentStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class CommentSentiment(val label: String) {
    POSITIVE("Positive"),
    QUESTION("Question"),
    NEUTRAL("Neutral"),
    URGENT("Urgent");

    companion object {
        fun fromRaw(raw: String): CommentSentiment =
            entries.firstOrNull { it.name == raw } ?: NEUTRAL
    }
}

enum class AutomationTrigger(val label: String) {
    NEW_COMMENT("New Comment"),
    DM_KEYWORD("DM Keyword"),
    SCHEDULE_REMINDER("Schedule Reminder"),
    AUTO_HASHTAG("Auto Hashtags"),
    DAILY_DIGEST("Daily Digest");

    companion object {
        fun fromRaw(raw: String): AutomationTrigger =
            entries.firstOrNull { it.name == raw } ?: NEW_COMMENT
    }
}

enum class ActivityCategory(val label: String) {
    VOICE("Voice"),
    REEL("Reel"),
    VIDEO("AI Video"),
    CAPTION("Captions"),
    SCHEDULE("Schedule"),
    COMMENT("Comments"),
    ANALYTICS("Analytics"),
    AUTOMATION("Automation");

    companion object {
        fun fromRaw(raw: String): ActivityCategory =
            entries.firstOrNull { it.name == raw } ?: VOICE
    }
}

enum class AssistantLanguage(val label: String, val speechLocale: String) {
    AUTO("Auto (EN / اردو / Roman)", "en-US"),
    ENGLISH("English", "en-US"),
    URDU("اردو (Urdu)", "ur-PK"),
    ROMAN_URDU("Roman Urdu", "ur-PK");

    companion object {
        fun fromRaw(raw: String): AssistantLanguage =
            entries.firstOrNull { it.name == raw } ?: AUTO
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Creator",
    val themeMode: String = "DARK",
    val preferredLanguage: String = "AUTO",
    val voiceFeedbackEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ContentPost(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val caption: String = "",
    val hashtags: List<String> = emptyList(),
    val platform: String = SocialPlatform.INSTAGRAM.name,
    val contentType: String = ContentType.REEL.name,
    val status: String = PostStatus.DRAFT.name,
    val scheduledAtMillis: Long = 0L,
    val mediaUri: String = "",
    val scriptNotes: String = "",
    val viewsCount: Long = 0L,
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AudienceComment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val platform: String = SocialPlatform.INSTAGRAM.name,
    val postTitle: String = "",
    val commentText: String = "",
    val replyText: String = "",
    val status: String = CommentStatus.PENDING.name,
    val sentiment: String = CommentSentiment.NEUTRAL.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AutomationRule(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val triggerType: String = AutomationTrigger.NEW_COMMENT.name,
    val actionDescription: String = "",
    val keywordFilter: String = "",
    val enabled: Boolean = true,
    val runCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ActivityLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val detail: String = "",
    val category: String = ActivityCategory.VOICE.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

enum class VoiceState {
    IDLE,
    LISTENING,
    PROCESSING,
    SPEAKING,
}

enum class QuickActionRoute(val route: String) {
    REEL_UPLOAD("reel_upload"),
    AI_VIDEO_CREATOR("ai_video_creator"),
    AI_CAPTIONS("ai_captions"),
    SCHEDULE_POSTS("schedule_posts"),
    ANALYTICS_REPORTS("analytics_reports"),
    COMMENT_MANAGER("comment_manager"),
    CONTENT_LIBRARY("content_library"),
    AUTOMATION_TOOLS("automation_tools"),
}

data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val timestampMillis: Long = System.currentTimeMillis(),
    val suggestedAction: QuickActionRoute? = null,
    val suggestedActionLabel: String? = null,
    val isStreaming: Boolean = false,
)

data class GeneratedCaptionPack(
    val hook: String,
    val captions: List<String>,
    val hashtags: List<String>,
    val bestPostWindow: String,
)

data class VideoScene(
    val sceneNumber: Int,
    val durationSeconds: Int,
    val visualDirection: String,
    val voiceover: String,
)

data class GeneratedVideoScript(
    val title: String,
    val viralHook: String,
    val audioVibe: String,
    val callToAction: String,
    val scenes: List<VideoScene>,
)

data class AnalyticsInsightReport(
    val headline: String,
    val executiveSummary: String,
    val topOpportunity: String,
    val recommendations: List<String>,
)
