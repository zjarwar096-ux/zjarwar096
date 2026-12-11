package com.example.ai

import android.util.Log
import com.example.data.AnalyticsInsightReport
import com.example.data.AssistantLanguage
import com.example.data.AudienceComment
import com.example.data.ContentPost
import com.example.data.GeneratedCaptionPack
import com.example.data.GeneratedVideoScript
import com.example.data.QuickActionRoute
import com.example.data.SocialPlatform
import com.example.data.VideoScene
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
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
import org.json.JSONObject

private const val TAG = "KingAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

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

class KingAiService {

    private val assistantSystemPrompt = content {
        text(
            """
            You are KING AI (also introducing yourself warmly as Jarwar AI when greeted), a premium futuristic AI personal assistant and social media creator strategist.
            Language Mastery:
            - You natively understand and respond fluently in English, Urdu (اردو), and Roman Urdu.
            - Always mirror the user's language naturally (if they speak/write in Roman Urdu like "Meri next reel ki caption banao" or "KING, reel upload karo", reply naturally in crisp, friendly Roman Urdu; if they use Urdu script, reply in Urdu; if English, reply in English).
            - Remember full session context and handle follow-up refinements smoothly.
            - If a request is ambiguous (e.g., missing topic, platform, or posting time), ask one concise, helpful clarifying question.
            - Keep answers crisp, structured, actionable, and natural for both reading and voice playback (avoid long walls of raw symbols).
            Capabilities inside KING AI app:
            1. Reel Upload (prepare reel title, caption, hashtags, pick video)
            2. AI Video Creator (viral hooks, shot-by-shot reel scripts & storyboards)
            3. AI Captions & Hashtags (multi-style captions & high-reach hashtags)
            4. Schedule Posts (plan tomorrow's or weekly post calendar)
            5. Analytics Reports (evaluate real workspace post performance & engagement)
            6. Comment Manager (review pending comments & draft smart replies)
            7. Content Library (browse saved drafts, reels, scripts & caption packs)
            8. Automation Tools (configure auto-reply, hashtag & reminder workflows)
            """.trimIndent()
        )
    }

    private fun createChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = assistantSystemPrompt,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryChatModel by lazy {
        createChatModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackChatModel by lazy {
        createChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    private val captionSchema = Schema.obj(
        properties = mapOf(
            "hook" to Schema.string(description = "Attention-grabbing opening hook line"),
            "captions" to Schema.array(
                items = Schema.string(),
                description = "Exactly 3 distinct caption variations (short punchy, storytelling, engagement question)"
            ),
            "hashtags" to Schema.array(
                items = Schema.string(),
                description = "8 to 12 targeted hashtags each starting with #"
            ),
            "bestPostWindow" to Schema.string(description = "Recommended posting time window, e.g., 7:30 PM - 9:00 PM")
        )
    )

    private fun captionConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = captionSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryCaptionModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = captionConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackCaptionModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = captionConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val videoScriptSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Catchy short-form video title"),
            "viralHook" to Schema.string(description = "First 3 seconds scroll-stopping hook"),
            "audioVibe" to Schema.string(description = "Recommended music or sound design mood"),
            "callToAction" to Schema.string(description = "Closing call to action"),
            "scenes" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "sceneNumber" to Schema.integer(description = "Scene index starting at 1"),
                        "durationSeconds" to Schema.integer(description = "Duration in seconds"),
                        "visualDirection" to Schema.string(description = "Camera angle, motion, or on-screen text"),
                        "voiceover" to Schema.string(description = "Spoken dialogue or voiceover line")
                    )
                ),
                description = "4 to 5 concise sequential scenes"
            )
        )
    )

    private fun videoScriptConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = videoScriptSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryVideoModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = videoScriptConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackVideoModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = videoScriptConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val analyticsSchema = Schema.obj(
        properties = mapOf(
            "headline" to Schema.string(description = "Short performance headline"),
            "executiveSummary" to Schema.string(description = "2-3 sentence summary of workspace performance"),
            "topOpportunity" to Schema.string(description = "Single highest-leverage next action"),
            "recommendations" to Schema.array(
                items = Schema.string(),
                description = "3 concise actionable growth recommendations"
            )
        )
    )

    private fun analyticsConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = analyticsSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryAnalyticsModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = analyticsConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackAnalyticsModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = analyticsConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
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
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun sendAssistantMessageStream(
        history: List<Content>,
        userMessage: String,
        workspaceContext: String,
        preferredLanguage: AssistantLanguage,
        onChunk: (String) -> Unit,
    ): String {
        val languageDirective = when (preferredLanguage) {
            AssistantLanguage.AUTO -> "Match the user's language (English, Urdu, or Roman Urdu)."
            AssistantLanguage.ENGLISH -> "Respond in clear English unless the user explicitly writes in Urdu/Roman Urdu."
            AssistantLanguage.URDU -> "Respond in natural Urdu script (اردو)."
            AssistantLanguage.ROMAN_URDU -> "Respond in natural, friendly Roman Urdu."
        }

        val enrichedPrompt = buildString {
            append("[Live Creator Workspace Context: ")
            append(workspaceContext)
            append(" | Language preference: ")
            append(languageDirective)
            append("]\nUser command: ")
            append(userMessage)
        }

        return runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            val chat = model.startChat(history = history)
            val accumulated = StringBuilder()
            chat.sendMessageStream(enrichedPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }

    suspend fun generateCaptionsAndHashtags(
        topic: String,
        platform: SocialPlatform,
        tone: String,
        language: AssistantLanguage,
    ): GeneratedCaptionPack {
        val langLabel = when (language) {
            AssistantLanguage.URDU -> "Urdu script (اردو)"
            AssistantLanguage.ROMAN_URDU -> "Roman Urdu"
            AssistantLanguage.ENGLISH -> "English"
            AssistantLanguage.AUTO -> "match the language of the topic (English, Urdu, or Roman Urdu)"
        }
        val prompt = """
            Generate a social media caption pack for ${platform.label}.
            Topic: $topic
            Tone: $tone
            Language: $langLabel
            Provide a strong opening hook, 3 distinct captions, 10 targeted hashtags, and the best posting window.
        """.trimIndent()

        val jsonText = runWithFallback(primaryCaptionModel, fallbackCaptionModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        val json = JSONObject(jsonText)
        val captionsArr = json.getJSONArray("captions")
        val captions = (0 until captionsArr.length()).map { captionsArr.getString(it) }
        val tagsArr = json.getJSONArray("hashtags")
        val hashtags = (0 until tagsArr.length()).map { raw ->
            val trimmed = raw.let { tagsArr.getString(it).trim() }
            if (trimmed.startsWith("#")) trimmed else "#$trimmed"
        }
        return GeneratedCaptionPack(
            hook = json.getString("hook"),
            captions = captions,
            hashtags = hashtags,
            bestPostWindow = json.getString("bestPostWindow"),
        )
    }

    suspend fun generateVideoScript(
        idea: String,
        platform: SocialPlatform,
        durationSeconds: Int,
        language: AssistantLanguage,
    ): GeneratedVideoScript {
        val langLabel = when (language) {
            AssistantLanguage.URDU -> "Urdu script (اردو)"
            AssistantLanguage.ROMAN_URDU -> "Roman Urdu"
            AssistantLanguage.ENGLISH -> "English"
            AssistantLanguage.AUTO -> "match the language of the video idea"
        }
        val prompt = """
            Create a high-retention short-form video script and storyboard for ${platform.label}.
            Video Idea: $idea
            Target Duration: $durationSeconds seconds
            Language: $langLabel
            Provide title, 3-second viralHook, audioVibe, callToAction, and 4 to 5 scenes with sceneNumber, durationSeconds, visualDirection, and voiceover.
        """.trimIndent()

        val jsonText = runWithFallback(primaryVideoModel, fallbackVideoModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        val json = JSONObject(jsonText)
        val scenesArr = json.getJSONArray("scenes")
        val scenes = (0 until scenesArr.length()).map { i ->
            val obj = scenesArr.getJSONObject(i)
            VideoScene(
                sceneNumber = obj.optInt("sceneNumber", i + 1),
                durationSeconds = obj.optInt("durationSeconds", 5),
                visualDirection = obj.getString("visualDirection"),
                voiceover = obj.getString("voiceover"),
            )
        }
        return GeneratedVideoScript(
            title = json.getString("title"),
            viralHook = json.getString("viralHook"),
            audioVibe = json.getString("audioVibe"),
            callToAction = json.getString("callToAction"),
            scenes = scenes,
        )
    }

    suspend fun draftCommentReply(
        comment: AudienceComment,
        tone: String,
        language: AssistantLanguage,
    ): String {
        val langDirective = when (language) {
            AssistantLanguage.URDU -> "Reply in Urdu script (اردو)."
            AssistantLanguage.ROMAN_URDU -> "Reply in friendly Roman Urdu."
            AssistantLanguage.ENGLISH -> "Reply in English."
            AssistantLanguage.AUTO -> "Match the exact language of the viewer's comment (English, Urdu, or Roman Urdu)."
        }
        val prompt = """
            Draft one natural, engaging creator reply (under 220 characters) to this ${comment.platform} comment on post "${comment.postTitle}":
            Author: ${comment.authorName} (${comment.authorHandle})
            Comment: "${comment.commentText}"
            Tone: $tone. $langDirective
            Return ONLY the reply text without quotes or preamble.
        """.trimIndent()

        return runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString().trim().removeSurrounding("\"")
        }
    }

    suspend fun generateAnalyticsReport(
        posts: List<ContentPost>,
        comments: List<AudienceComment>,
        language: AssistantLanguage,
    ): AnalyticsInsightReport {
        val totalViews = posts.sumOf { it.viewsCount }
        val totalLikes = posts.sumOf { it.likesCount }
        val totalComments = posts.sumOf { it.commentsCount }
        val scheduledCount = posts.count { it.status == "SCHEDULED" }
        val draftCount = posts.count { it.status == "DRAFT" }
        val publishedCount = posts.count { it.status == "PUBLISHED" }
        val pendingReplies = comments.count { it.status == "PENDING" }
        val platformBreakdown = posts.groupBy { it.platform }.mapValues { it.value.size }

        val langLabel = when (language) {
            AssistantLanguage.URDU -> "Urdu script (اردو)"
            AssistantLanguage.ROMAN_URDU -> "Roman Urdu"
            else -> "English"
        }

        val prompt = """
            Analyze this creator's real workspace metrics and generate an executive performance report in $langLabel:
            - Total Content Items: ${posts.size} (Published: $publishedCount, Scheduled: $scheduledCount, Drafts: $draftCount)
            - Total Views: $totalViews, Total Likes: $totalLikes, Total Post Comments: $totalComments
            - Pending Audience Replies in Comment Manager: $pendingReplies
            - Platforms breakdown: $platformBreakdown
            Provide headline, executiveSummary, topOpportunity, and 3 concise recommendations.
        """.trimIndent()

        val jsonText = runWithFallback(primaryAnalyticsModel, fallbackAnalyticsModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        val json = JSONObject(jsonText)
        val recArr = json.getJSONArray("recommendations")
        val recs = (0 until recArr.length()).map { recArr.getString(it) }
        return AnalyticsInsightReport(
            headline = json.getString("headline"),
            executiveSummary = json.getString("executiveSummary"),
            topOpportunity = json.getString("topOpportunity"),
            recommendations = recs,
        )
    }

    fun detectActionShortcut(command: String): Pair<QuickActionRoute, String>? {
        val lower = command.lowercase()
        return when {
            listOf("reel upload", "upload reel", "reel daal", "reel dal", "reel post", "reel upload karo").any { it in lower } ->
                QuickActionRoute.REEL_UPLOAD to "Open Reel Upload"
            listOf("caption", "hashtag", "captions", "caption banao", "hashtags").any { it in lower } ->
                QuickActionRoute.AI_CAPTIONS to "Open AI Captions & Hashtags"
            listOf("schedule", "kal ki post", "plan post", "calendar", "time set").any { it in lower } ->
                QuickActionRoute.SCHEDULE_POSTS to "Open Schedule Posts"
            listOf("comment", "comments", "reply", "comments dikhao").any { it in lower } ->
                QuickActionRoute.COMMENT_MANAGER to "Open Comment Manager"
            listOf("report", "analytics", "performance", "views", "stats", "aaj ki performance").any { it in lower } ->
                QuickActionRoute.ANALYTICS_REPORTS to "Open Analytics Reports"
            listOf("video", "script", "storyboard", "ai video").any { it in lower } ->
                QuickActionRoute.AI_VIDEO_CREATOR to "Open AI Video Creator"
            listOf("library", "drafts", "saved content", "mere posts").any { it in lower } ->
                QuickActionRoute.CONTENT_LIBRARY to "Open Content Library"
            listOf("automation", "auto reply", "workflow", "rule").any { it in lower } ->
                QuickActionRoute.AUTOMATION_TOOLS to "Open Automation Tools"
            else -> null
        }
    }
}
