package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ActivityCategory
import com.example.data.ActivityLog
import com.example.data.AssistantLanguage
import com.example.data.AudienceComment
import com.example.data.AutomationRule
import com.example.data.ContentPost
import com.example.data.PostStatus
import com.example.data.QuickActionRoute
import com.example.data.VoiceState
import com.example.ui.components.CommandInputBar
import com.example.ui.components.KingGlowingCard
import com.example.ui.components.KingOrbAvatar
import com.example.ui.components.VoiceMicHeroButton
import com.example.ui.components.VoiceStatusPill
import com.example.ui.components.VoiceWaveformIndicator
import com.example.ui.theme.LocalKingColors
import com.example.ui.theme.ThemeMode
import com.example.viewmodel.DataState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class QuickActionSpec(
    val route: QuickActionRoute,
    val title: String,
    val badge: String,
    val icon: ImageVector,
    val accentBlue: Boolean = false,
)

private val VoiceExampleChips = listOf(
    "KING, reel upload karo.",
    "Meri next reel ki caption banao.",
    "Kal ki post schedule karo.",
    "Mere comments dikhao.",
    "Aaj ki performance report do.",
)

@Composable
fun HomeDashboardScreen(
    themeMode: ThemeMode,
    onToggleTheme: () -> Unit,
    onSignOut: () -> Unit,
    voiceState: VoiceState,
    rmsLevel: Float,
    partialTranscript: String,
    selectedLanguage: AssistantLanguage,
    onSelectLanguage: (AssistantLanguage) -> Unit,
    isAssistantBusy: Boolean,
    latestAssistantReply: String?,
    postsState: DataState<List<ContentPost>>,
    commentsState: DataState<List<AudienceComment>>,
    automationsState: DataState<List<AutomationRule>>,
    activitiesState: DataState<List<ActivityLog>>,
    onMicToggle: () -> Unit,
    onSubmitCommand: (String) -> Unit,
    onOpenAssistant: () -> Unit,
    onNavigateToAction: (QuickActionRoute) -> Unit,
) {
    val kingColors = LocalKingColors.current
    var commandText by remember { mutableStateOf("") }

    val posts = (postsState as? DataState.Success)?.data.orEmpty()
    val comments = (commentsState as? DataState.Success)?.data.orEmpty()
    val automations = (automationsState as? DataState.Success)?.data.orEmpty()
    val activities = (activitiesState as? DataState.Success)?.data.orEmpty()

    val scheduledCount = posts.count { it.status == PostStatus.SCHEDULED.name }
    val pendingCommentsCount = comments.count { it.status == "PENDING" }
    val activeAutomationsCount = automations.count { it.enabled }

    val quickActions = remember(posts.size, scheduledCount, pendingCommentsCount, activeAutomationsCount) {
        listOf(
            QuickActionSpec(QuickActionRoute.REEL_UPLOAD, "Reel Upload", "Fast Publish", Icons.Filled.UploadFile, false),
            QuickActionSpec(QuickActionRoute.AI_VIDEO_CREATOR, "AI Video Creator", "Storyboard AI", Icons.Filled.MovieCreation, true),
            QuickActionSpec(QuickActionRoute.AI_CAPTIONS, "AI Captions & Hashtags", "EN • اردو • Roman", Icons.Filled.Tag, false),
            QuickActionSpec(QuickActionRoute.SCHEDULE_POSTS, "Schedule Posts", "$scheduledCount Queued", Icons.Filled.CalendarMonth, true),
            QuickActionSpec(QuickActionRoute.ANALYTICS_REPORTS, "Analytics Reports", "AI Insights", Icons.Filled.Analytics, false),
            QuickActionSpec(QuickActionRoute.COMMENT_MANAGER, "Comment Manager", "$pendingCommentsCount Pending", Icons.AutoMirrored.Filled.Chat, true),
            QuickActionSpec(QuickActionRoute.CONTENT_LIBRARY, "Content Library", "${posts.size} Saved", Icons.Filled.FolderCopy, false),
            QuickActionSpec(QuickActionRoute.AUTOMATION_TOOLS, "Automation Tools", "$activeAutomationsCount Active", Icons.Filled.Bolt, true),
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // 1. Top Branding Bar
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_king_icon_clean),
                            contentDescription = "KING AI Crown",
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.brand_wordmark),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "FUTURISTIC PERSONAL ASSISTANT",
                                style = MaterialTheme.typography.labelSmall,
                                color = kingColors.electricBlue
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onToggleTheme,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("theme_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (themeMode == ThemeMode.LIGHT) Icons.Filled.DarkMode else Icons.Filled.LightMode,
                                contentDescription = stringResource(R.string.cd_toggle_theme),
                                tint = kingColors.neonPurple
                            )
                        }
                        IconButton(
                            onClick = onSignOut,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("sign_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = stringResource(R.string.cd_sign_out),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 2. Hero Greeting + Avatar + Large Voice Microphone Deck
            item(key = "hero_voice_deck") {
                KingGlowingCard(
                    modifier = Modifier.fillMaxWidth(),
                    glowAccent = true,
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_studio_hero_1796967044196),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .matchParentSize()
                                .alpha(if (kingColors.isDark) 0.28f else 0.08f)
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                KingOrbAvatar(
                                    voiceState = voiceState,
                                    rmsLevel = rmsLevel,
                                    size = 68.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    VoiceStatusPill(voiceState = voiceState)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = stringResource(R.string.assistant_greeting),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            VoiceWaveformIndicator(
                                voiceState = voiceState,
                                rmsLevel = rmsLevel,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            VoiceMicHeroButton(
                                voiceState = voiceState,
                                rmsLevel = rmsLevel,
                                onClick = onMicToggle,
                                buttonSize = 80.dp
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (voiceState == VoiceState.LISTENING) {
                                        kingColors.electricBlue.copy(alpha = 0.2f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable(onClick = onMicToggle)
                                        .testTag("mic_toggle_pill")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (voiceState == VoiceState.LISTENING) Icons.Filled.Mic else Icons.Filled.MicOff,
                                            contentDescription = null,
                                            tint = if (voiceState == VoiceState.LISTENING) kingColors.electricBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = when (voiceState) {
                                                VoiceState.LISTENING -> "Mic ON • Tap to Stop"
                                                VoiceState.PROCESSING -> "Jarwar AI Thinking…"
                                                VoiceState.SPEAKING -> "Speaking • Tap to Mute"
                                                VoiceState.IDLE -> "Mic OFF • Tap to Speak"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }

                            if (partialTranscript.isNotBlank()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "\"$partialTranscript\"",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = kingColors.electricBlue
                                )
                            } else if (!latestAssistantReply.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable(onClick = onOpenAssistant),
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                                    border = BorderStroke(1.dp, kingColors.cardBorder)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AutoAwesome,
                                            contentDescription = null,
                                            tint = kingColors.neonPurple,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = latestAssistantReply,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Language selector + Text command bar + Voice command examples
            item(key = "command_controls") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AssistantLanguage.entries) { lang ->
                            val selected = lang == selectedLanguage
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectLanguage(lang) },
                                label = {
                                    Text(
                                        text = lang.label,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = kingColors.neonPurple.copy(alpha = 0.22f),
                                    selectedLabelColor = kingColors.neonPurple
                                ),
                                modifier = Modifier.testTag("lang_chip_${lang.name.lowercase()}")
                            )
                        }
                    }

                    CommandInputBar(
                        value = commandText,
                        onValueChange = { commandText = it },
                        onSend = {
                            val trimmed = commandText.trim()
                            if (trimmed.isNotEmpty()) {
                                commandText = ""
                                onSubmitCommand(trimmed)
                                onOpenAssistant()
                            }
                        },
                        isBusy = isAssistantBusy
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(VoiceExampleChips) { prompt ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, kingColors.cardBorder),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        onSubmitCommand(prompt)
                                        onOpenAssistant()
                                    }
                            ) {
                                Text(
                                    text = prompt,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 4. Quick Action Cards (8 cards in 2-column grid)
            item(key = "quick_actions_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.quick_actions_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "8 TOOLS",
                        style = MaterialTheme.typography.labelMedium,
                        color = kingColors.electricBlue
                    )
                }
            }

            items(quickActions.chunked(2)) { rowPair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowPair.forEach { spec ->
                        QuickActionCard(
                            spec = spec,
                            onClick = { onNavigateToAction(spec.route) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (rowPair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            // 5. Recent Activity Section
            item(key = "recent_activity_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.recent_activity_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${activities.size} EVENTS",
                        style = MaterialTheme.typography.labelMedium,
                        color = kingColors.neonPurple
                    )
                }
            }

            if (activities.isEmpty()) {
                item(key = "empty_activity") {
                    KingGlowingCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = kingColors.neonPurple.copy(alpha = 0.16f),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        tint = kingColors.neonPurple
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "Ready for your first command",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Tap the mic or launch any Creator Studio tool to see live cloud activity here.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else {
                items(activities.take(6), key = { it.id }) { item ->
                    ActivityRowCard(activity = item)
                }
            }
        }
    }
}

@Composable
private fun QuickActionCard(
    spec: QuickActionSpec,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val kingColors = LocalKingColors.current
    val accent = if (spec.accentBlue) kingColors.electricBlue else kingColors.neonPurple

    KingGlowingCard(
        modifier = modifier
            .height(126.dp)
            .testTag("quick_action_${spec.route.route}"),
        onClick = onClick,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = accent.copy(alpha = if (kingColors.isDark) 0.18f else 0.12f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.42f)),
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = spec.icon,
                        contentDescription = spec.title,
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Text(
                    text = spec.badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
        Spacer(modifier = Modifier.weight(1f))
        Text(
            text = spec.title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ActivityRowCard(activity: ActivityLog) {
    val kingColors = LocalKingColors.current
    val category = ActivityCategory.fromRaw(activity.category)
    val icon = when (category) {
        ActivityCategory.VOICE -> Icons.Filled.Mic
        ActivityCategory.REEL -> Icons.Filled.UploadFile
        ActivityCategory.VIDEO -> Icons.Filled.MovieCreation
        ActivityCategory.CAPTION -> Icons.Filled.Tag
        ActivityCategory.SCHEDULE -> Icons.Filled.CalendarMonth
        ActivityCategory.COMMENT -> Icons.AutoMirrored.Filled.Chat
        ActivityCategory.ANALYTICS -> Icons.Filled.Analytics
        ActivityCategory.AUTOMATION -> Icons.Filled.Bolt
    }
    val timeText = remember(activity.createdAt) {
        val date = activity.createdAt?.toDate() ?: Date()
        SimpleDateFormat("MMM d • h:mm a", Locale.getDefault()).format(date)
    }

    KingGlowingCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                kingColors.neonPurple.copy(alpha = 0.22f),
                                kingColors.electricBlue.copy(alpha = 0.22f)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = category.label,
                    tint = kingColors.electricBlue,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = activity.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = activity.detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = timeText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
