package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.ActivityCategory
import com.example.data.ContentPost
import com.example.data.ContentType
import com.example.data.GeneratedCaptionPack
import com.example.data.GeneratedVideoScript
import com.example.data.PostStatus
import com.example.data.SocialPlatform
import com.example.ui.components.KingGlowingCard
import com.example.ui.components.ToolTopBar
import com.example.ui.theme.LocalKingColors
import com.example.ui.theme.ThemeMode
import com.example.viewmodel.AiTaskState
import com.example.viewmodel.DataState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
}

@Composable
fun ReelUploadScreen(
    themeMode: ThemeMode,
    onToggleTheme: () -> Unit,
    onBack: () -> Unit,
    captionTask: AiTaskState<GeneratedCaptionPack>,
    onGenerateAiCaption: (String, SocialPlatform) -> Unit,
    onSaveReel: (
        title: String,
        caption: String,
        hashtags: List<String>,
        platform: SocialPlatform,
        status: PostStatus,
        scheduledAtMillis: Long,
        mediaUri: String,
    ) -> Unit,
) {
    val kingColors = LocalKingColors.current
    var selectedMediaUri by remember { mutableStateOf<Uri?>(null) }
    var title by remember { mutableStateOf("") }
    var caption by remember { mutableStateOf("") }
    var hashtagsRaw by remember { mutableStateOf("#reels #kingai #trending") }
    var selectedPlatform by remember { mutableStateOf(SocialPlatform.INSTAGRAM) }
    var selectedStatus by remember { mutableStateOf(PostStatus.DRAFT) }

    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) selectedMediaUri = uri
    }

    val appliedPack = (captionTask as? AiTaskState.Success)?.data

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ToolTopBar(
            title = "Reel Upload",
            subtitle = "Prepare, optimize & publish short-form reels",
            onBack = onBack,
            themeMode = themeMode,
            onToggleTheme = onToggleTheme
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                KingGlowingCard(
                    modifier = Modifier.fillMaxWidth(),
                    glowAccent = true,
                    onClick = {
                        mediaPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                        )
                    }
                ) {
                    if (selectedMediaUri != null) {
                        AsyncImage(
                            model = selectedMediaUri,
                            contentDescription = "Selected reel media",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .clip(RoundedCornerShape(16.dp))
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Media attached • Tap to change video or cover",
                            style = MaterialTheme.typography.labelMedium,
                            color = kingColors.electricBlue
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VideoLibrary,
                                contentDescription = null,
                                tint = kingColors.neonPurple,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Select Reel Video or Cover",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Uses Android Photo Picker — zero storage permission needed",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                KingGlowingCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Target Platform", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(SocialPlatform.entries) { platform ->
                            FilterChip(
                                selected = platform == selectedPlatform,
                                onClick = { selectedPlatform = platform },
                                label = { Text(platform.label) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Reel Title / Topic") },
                        placeholder = { Text("e.g., Night Neon Studio Setup") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reel_title_input")
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Caption", style = MaterialTheme.typography.titleSmall)
                        TextButton(
                            onClick = {
                                if (title.isNotBlank()) {
                                    onGenerateAiCaption(title, selectedPlatform)
                                }
                            },
                            enabled = title.isNotBlank() && captionTask !is AiTaskState.Loading,
                            modifier = Modifier.testTag("reel_ai_caption_button")
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (captionTask is AiTaskState.Loading) "Writing…" else "AI Write Caption")
                        }
                    }

                    if (appliedPack != null) {
                        OutlinedButton(
                            onClick = {
                                caption = appliedPack.captions.firstOrNull().orEmpty()
                                hashtagsRaw = appliedPack.hashtags.joinToString(" ")
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Apply Latest AI Caption & Hashtags")
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    OutlinedTextField(
                        value = caption,
                        onValueChange = { caption = it },
                        placeholder = { Text("Write or generate an engaging caption…") },
                        minLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reel_caption_input")
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = hashtagsRaw,
                        onValueChange = { hashtagsRaw = it },
                        label = { Text("Hashtags (space separated)") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Publish Mode", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PostStatus.entries.forEach { st ->
                            FilterChip(
                                selected = selectedStatus == st,
                                onClick = { selectedStatus = st },
                                label = { Text(st.label) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))
                    Button(
                        onClick = {
                            val tags = hashtagsRaw.split(" ", ",").map { it.trim() }.filter { it.isNotEmpty() }
                            val scheduleTime = if (selectedStatus == PostStatus.SCHEDULED) {
                                System.currentTimeMillis() + 24 * 60 * 60 * 1000L
                            } else 0L
                            onSaveReel(
                                title.trim(),
                                caption.trim(),
                                tags,
                                selectedPlatform,
                                selectedStatus,
                                scheduleTime,
                                selectedMediaUri?.toString().orEmpty()
                            )
                            title = ""
                            caption = ""
                            selectedMediaUri = null
                        },
                        enabled = title.isNotBlank(),
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = kingColors.neonPurple),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("save_reel_button")
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when (selectedStatus) {
                                PostStatus.DRAFT -> "Save Reel Draft"
                                PostStatus.SCHEDULED -> "Schedule Reel for Tomorrow"
                                PostStatus.PUBLISHED -> "Log as Published Reel"
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AiVideoCreatorScreen(
    themeMode: ThemeMode,
    onToggleTheme: () -> Unit,
    onBack: () -> Unit,
    videoTask: AiTaskState<GeneratedVideoScript>,
    onGenerateScript: (String, SocialPlatform, Int) -> Unit,
    onSaveScriptToLibrary: (GeneratedVideoScript, SocialPlatform) -> Unit,
) {
    val kingColors = LocalKingColors.current
    var idea by remember { mutableStateOf("") }
    var platform by remember { mutableStateOf(SocialPlatform.INSTAGRAM) }
    var durationSec by remember { mutableIntStateOf(30) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ToolTopBar(
            title = "AI Video Creator",
            subtitle = "Viral hooks, shot-by-shot storyboards & scripts",
            onBack = onBack,
            themeMode = themeMode,
            onToggleTheme = onToggleTheme
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                KingGlowingCard(modifier = Modifier.fillMaxWidth(), glowAccent = true) {
                    OutlinedTextField(
                        value = idea,
                        onValueChange = { idea = it },
                        label = { Text("Video Concept (English, Urdu, or Roman Urdu)") },
                        placeholder = { Text("e.g., 3 AI tools jo content creators ka waqt bachayein") },
                        minLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("video_idea_input")
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Platform", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(SocialPlatform.entries) { p ->
                            FilterChip(selected = p == platform, onClick = { platform = p }, label = { Text(p.label) })
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Duration", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(15, 30, 60).forEach { sec ->
                            FilterChip(
                                selected = durationSec == sec,
                                onClick = { durationSec = sec },
                                label = { Text("${sec}s") }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = { onGenerateScript(idea, platform, durationSec) },
                        enabled = idea.isNotBlank() && videoTask !is AiTaskState.Loading,
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = kingColors.neonPurple),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("generate_video_script_button")
                    ) {
                        if (videoTask is AiTaskState.Loading) {
                            CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Crafting Storyboard…")
                        } else {
                            Icon(Icons.Filled.MovieCreation, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Generate AI Video Script")
                        }
                    }
                }
            }

            when (videoTask) {
                is AiTaskState.Error -> {
                    item {
                        Text(
                            text = videoTask.message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                is AiTaskState.Success -> {
                    val script = videoTask.data
                    item {
                        KingGlowingCard(modifier = Modifier.fillMaxWidth(), glowAccent = true) {
                            Text(
                                text = script.title,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("3-Sec Viral Hook", style = MaterialTheme.typography.labelMedium, color = kingColors.electricBlue)
                            Text(script.viralHook, style = MaterialTheme.typography.bodyLarge)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Audio Vibe: ${script.audioVibe}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { onSaveScriptToLibrary(script, platform) },
                                colors = ButtonDefaults.buttonColors(containerColor = kingColors.electricBlue, contentColor = Color.Black),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.Save, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Save Script to Content Library")
                            }
                        }
                    }
                    items(script.scenes) { scene ->
                        KingGlowingCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Scene ${scene.sceneNumber}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = kingColors.neonPurple
                                )
                                Text(
                                    text = "${scene.durationSeconds}s",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = kingColors.electricBlue
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Visual: ${scene.visualDirection}", style = MaterialTheme.typography.bodyMedium)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "Voiceover: \"${scene.voiceover}\"",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    item {
                        KingGlowingCard(modifier = Modifier.fillMaxWidth()) {
                            Text("Call To Action", style = MaterialTheme.typography.labelMedium, color = kingColors.neonPurple)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(script.callToAction, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
                else -> Unit
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiCaptionsScreen(
    themeMode: ThemeMode,
    onToggleTheme: () -> Unit,
    onBack: () -> Unit,
    captionTask: AiTaskState<GeneratedCaptionPack>,
    onGenerateCaptions: (String, SocialPlatform, String) -> Unit,
    onSaveCaptionPack: (String, GeneratedCaptionPack, SocialPlatform) -> Unit,
    onCopiedFeedback: (String) -> Unit,
) {
    val context = LocalContext.current
    val kingColors = LocalKingColors.current
    var topic by remember { mutableStateOf("") }
    var platform by remember { mutableStateOf(SocialPlatform.INSTAGRAM) }
    var tone by remember { mutableStateOf("Viral & Punchy") }
    val tones = listOf("Viral & Punchy", "Luxury Minimal", "Storytelling", "Educational", "Friendly Roman Urdu")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ToolTopBar(
            title = "AI Captions & Hashtags",
            subtitle = "Multi-style captions & high-reach tags",
            onBack = onBack,
            themeMode = themeMode,
            onToggleTheme = onToggleTheme
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                KingGlowingCard(modifier = Modifier.fillMaxWidth(), glowAccent = true) {
                    OutlinedTextField(
                        value = topic,
                        onValueChange = { topic = it },
                        label = { Text("Reel or Post Topic") },
                        placeholder = { Text("e.g., Morning productivity routine with AI") },
                        minLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("caption_topic_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(SocialPlatform.entries) { p ->
                            FilterChip(selected = p == platform, onClick = { platform = p }, label = { Text(p.label) })
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(tones) { t ->
                            FilterChip(selected = t == tone, onClick = { tone = t }, label = { Text(t) })
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = { onGenerateCaptions(topic, platform, tone) },
                        enabled = topic.isNotBlank() && captionTask !is AiTaskState.Loading,
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = kingColors.neonPurple),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("generate_captions_button")
                    ) {
                        if (captionTask is AiTaskState.Loading) {
                            CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Generating Captions…")
                        } else {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Generate Captions & Hashtags")
                        }
                    }
                }
            }

            when (captionTask) {
                is AiTaskState.Error -> {
                    item {
                        Text(captionTask.message, color = MaterialTheme.colorScheme.error)
                    }
                }
                is AiTaskState.Success -> {
                    val pack = captionTask.data
                    item {
                        KingGlowingCard(modifier = Modifier.fillMaxWidth(), glowAccent = true) {
                            Text("Opening Hook", style = MaterialTheme.typography.labelMedium, color = kingColors.electricBlue)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(pack.hook, style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "Best Posting Window: ${pack.bestPostWindow}",
                                style = MaterialTheme.typography.bodySmall,
                                color = kingColors.onlineGreen
                            )
                        }
                    }

                    items(pack.captions.indices.toList()) { idx ->
                        val cap = pack.captions[idx]
                        KingGlowingCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Variation ${idx + 1}", style = MaterialTheme.typography.labelMedium, color = kingColors.neonPurple)
                                IconButton(
                                    onClick = {
                                        copyToClipboard(context, "KING AI Caption", cap)
                                        onCopiedFeedback("Caption copied to clipboard")
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = "Copy caption", tint = kingColors.electricBlue)
                                }
                            }
                            Text(cap, style = MaterialTheme.typography.bodyMedium)
                        }
                    }

                    item {
                        KingGlowingCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Targeted Hashtags", style = MaterialTheme.typography.titleSmall)
                                TextButton(onClick = {
                                    copyToClipboard(context, "Hashtags", pack.hashtags.joinToString(" "))
                                    onCopiedFeedback("All hashtags copied")
                                }) {
                                    Text("Copy All")
                                }
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pack.hashtags.forEach { tag ->
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = kingColors.neonPurple.copy(alpha = 0.16f),
                                        border = BorderStroke(1.dp, kingColors.neonPurple.copy(alpha = 0.4f))
                                    ) {
                                        Text(
                                            text = tag,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = kingColors.neonPurple,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = { onSaveCaptionPack(topic.ifBlank { "AI Caption Pack" }, pack, platform) },
                                colors = ButtonDefaults.buttonColors(containerColor = kingColors.electricBlue, contentColor = Color.Black),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.Save, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Save Caption Pack to Library")
                            }
                        }
                    }
                }
                else -> Unit
            }
        }
    }
}

@Composable
fun SchedulePostsScreen(
    themeMode: ThemeMode,
    onToggleTheme: () -> Unit,
    onBack: () -> Unit,
    postsState: DataState<List<ContentPost>>,
    onCreateScheduledPost: (String, String, SocialPlatform, Long) -> Unit,
    onMarkPublished: (ContentPost) -> Unit,
    onDeletePost: (String) -> Unit,
) {
    val kingColors = LocalKingColors.current
    val posts = (postsState as? DataState.Success)?.data.orEmpty()
    val scheduled = posts
        .filter { it.status == PostStatus.SCHEDULED.name }
        .sortedBy { it.scheduledAtMillis }

    var showDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ToolTopBar(
            title = "Schedule Posts",
            subtitle = "${scheduled.size} upcoming posts in your queue",
            onBack = onBack,
            themeMode = themeMode,
            onToggleTheme = onToggleTheme
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Button(
                    onClick = { showDialog = true },
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = kingColors.neonPurple),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("add_scheduled_post_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Schedule New Post")
                }
            }

            if (scheduled.isEmpty()) {
                item {
                    KingGlowingCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = kingColors.electricBlue, modifier = Modifier.size(36.dp))
                            Column {
                                Text("No posts scheduled yet", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Tap 'Schedule New Post' or tell Jarwar AI: \"Kal ki post schedule karo.\"",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else {
                items(scheduled, key = { it.id }) { post ->
                    val dateLabel = remember(post.scheduledAtMillis) {
                        val ms = if (post.scheduledAtMillis > 0L) post.scheduledAtMillis else System.currentTimeMillis()
                        SimpleDateFormat("EEE, MMM d • h:mm a", Locale.getDefault()).format(Date(ms))
                    }
                    KingGlowingCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = SocialPlatform.fromRaw(post.platform).label,
                                style = MaterialTheme.typography.labelMedium,
                                color = kingColors.electricBlue
                            )
                            Text(
                                text = dateLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = kingColors.neonPurple
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(post.title, style = MaterialTheme.typography.titleMedium)
                        if (post.caption.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(post.caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = { onMarkPublished(post) }) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Mark Published")
                            }
                            IconButton(
                                onClick = { onDeletePost(post.id) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete scheduled post", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        SchedulePostDialog(
            onDismiss = { showDialog = false },
            onConfirm = { title, caption, platform, millis ->
                onCreateScheduledPost(title, caption, platform, millis)
                showDialog = false
            }
        )
    }
}

@Composable
private fun SchedulePostDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, SocialPlatform, Long) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var caption by remember { mutableStateOf("") }
    var platform by remember { mutableStateOf(SocialPlatform.INSTAGRAM) }
    var presetIndex by remember { mutableIntStateOf(0) }

    val presets = listOf(
        "Tomorrow • 7:00 PM" to 1,
        "In 2 Days • 8:00 PM" to 2,
        "In 3 Days • 6:30 PM" to 3,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Schedule Post") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Post Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it },
                    label = { Text("Caption") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(SocialPlatform.entries) { p ->
                        FilterChip(selected = p == platform, onClick = { platform = p }, label = { Text(p.label) })
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    presets.forEachIndexed { idx, (label, _) ->
                        FilterChip(
                            selected = presetIndex == idx,
                            onClick = { presetIndex = idx },
                            label = { Text(label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val daysAhead = presets[presetIndex].second
                    val cal = Calendar.getInstance().apply {
                        add(Calendar.DAY_OF_YEAR, daysAhead)
                        set(Calendar.HOUR_OF_DAY, 19)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                    }
                    onConfirm(title.trim(), caption.trim(), platform, cal.timeInMillis)
                },
                enabled = title.isNotBlank()
            ) {
                Text("Schedule")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
