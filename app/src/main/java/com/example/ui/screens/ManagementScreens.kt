package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AnalyticsInsightReport
import com.example.data.AudienceComment
import com.example.data.AutomationRule
import com.example.data.AutomationTrigger
import com.example.data.CommentSentiment
import com.example.data.CommentStatus
import com.example.data.ContentPost
import com.example.data.ContentType
import com.example.data.PostStatus
import com.example.data.SocialPlatform
import com.example.ui.components.KingGlowingCard
import com.example.ui.components.ToolTopBar
import com.example.ui.theme.LocalKingColors
import com.example.ui.theme.ThemeMode
import com.example.viewmodel.AiTaskState
import com.example.viewmodel.DataState

@Composable
fun AnalyticsReportsScreen(
    themeMode: ThemeMode,
    onToggleTheme: () -> Unit,
    onBack: () -> Unit,
    postsState: DataState<List<ContentPost>>,
    commentsState: DataState<List<AudienceComment>>,
    analyticsTask: AiTaskState<AnalyticsInsightReport>,
    onGenerateReport: () -> Unit,
    onUpdateMetrics: (ContentPost, Long, Long, Long) -> Unit,
) {
    val kingColors = LocalKingColors.current
    val posts = (postsState as? DataState.Success)?.data.orEmpty()
    val comments = (commentsState as? DataState.Success)?.data.orEmpty()

    val totalViews = posts.sumOf { it.viewsCount }
    val totalLikes = posts.sumOf { it.likesCount }
    val totalComments = posts.sumOf { it.commentsCount } + comments.size
    val engagementRate = if (totalViews > 0L) {
        String.format("%.1f%%", ((totalLikes + totalComments).toDouble() / totalViews.toDouble()) * 100.0)
    } else "—"

    var editingPost by remember { mutableStateOf<ContentPost?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ToolTopBar(
            title = "Analytics Reports",
            subtitle = "Real workspace metrics & Gemini AI insights",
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricKpiCard("Total Views", totalViews.toString(), kingColors.neonPurple, Modifier.weight(1f))
                    MetricKpiCard("Total Likes", totalLikes.toString(), kingColors.electricBlue, Modifier.weight(1f))
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricKpiCard("Engagement", engagementRate, kingColors.onlineGreen, Modifier.weight(1f))
                    MetricKpiCard("Saved Assets", posts.size.toString(), kingColors.neonPurple, Modifier.weight(1f))
                }
            }

            // Platform Distribution Bar Chart
            item {
                KingGlowingCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Content by Platform", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(12.dp))
                    val counts = SocialPlatform.entries.map { p ->
                        p.label to posts.count { it.platform == p.name }
                    }
                    val maxVal = (counts.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                    ) {
                        val barSlot = size.width / counts.size
                        val barWidth = (barSlot * 0.48f).coerceAtMost(56f)
                        counts.forEachIndexed { i, (_, count) ->
                            val frac = (count.toFloat() / maxVal.toFloat()).coerceIn(0.08f, 1f)
                            val h = size.height * frac
                            val x = i * barSlot + (barSlot - barWidth) / 2f
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    listOf(kingColors.electricBlue, kingColors.neonPurple)
                                ),
                                topLeft = Offset(x, size.height - h),
                                size = Size(barWidth, h),
                                cornerRadius = CornerRadius(12f, 12f)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        counts.forEach { (label, count) ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(count.toString(), style = MaterialTheme.typography.labelMedium, color = kingColors.electricBlue)
                                Text(label.split(" ").first(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // AI Executive Report Generator
            item {
                Button(
                    onClick = onGenerateReport,
                    enabled = analyticsTask !is AiTaskState.Loading,
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = kingColors.neonPurple),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("generate_analytics_report_button")
                ) {
                    if (analyticsTask is AiTaskState.Loading) {
                        CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Analyzing Performance…")
                    } else {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Generate AI Performance Report")
                    }
                }
            }

            when (analyticsTask) {
                is AiTaskState.Error -> {
                    item { Text(analyticsTask.message, color = MaterialTheme.colorScheme.error) }
                }
                is AiTaskState.Success -> {
                    val report = analyticsTask.data
                    item {
                        KingGlowingCard(modifier = Modifier.fillMaxWidth(), glowAccent = true) {
                            Text(report.headline, style = MaterialTheme.typography.titleLarge, color = kingColors.electricBlue)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(report.executiveSummary, style = MaterialTheme.typography.bodyMedium)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("Top Opportunity", style = MaterialTheme.typography.labelMedium, color = kingColors.neonPurple)
                            Text(report.topOpportunity, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("Recommendations", style = MaterialTheme.typography.labelMedium, color = kingColors.electricBlue)
                            report.recommendations.forEachIndexed { i, rec ->
                                Text("${i + 1}. $rec", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
                            }
                        }
                    }
                }
                else -> Unit
            }

            // Log metrics per post
            if (posts.isNotEmpty()) {
                item {
                    Text("Record Post Metrics", style = MaterialTheme.typography.titleMedium)
                }
                items(posts.take(8), key = { it.id }) { post ->
                    KingGlowingCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(post.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${post.viewsCount} views • ${post.likesCount} likes • ${post.commentsCount} comments",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(onClick = { editingPost = post }) {
                                Text("Update")
                            }
                        }
                    }
                }
            }
        }
    }

    val target = editingPost
    if (target != null) {
        EditMetricsDialog(
            post = target,
            onDismiss = { editingPost = null },
            onSave = { v, l, c ->
                onUpdateMetrics(target, v, l, c)
                editingPost = null
            }
        )
    }
}

@Composable
private fun MetricKpiCard(title: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    KingGlowingCard(modifier = modifier) {
        Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(6.dp))
        Text(value, style = MaterialTheme.typography.headlineLarge, color = accent)
    }
}

@Composable
private fun EditMetricsDialog(
    post: ContentPost,
    onDismiss: () -> Unit,
    onSave: (Long, Long, Long) -> Unit,
) {
    var views by remember { mutableStateOf(post.viewsCount.toString()) }
    var likes by remember { mutableStateOf(post.likesCount.toString()) }
    var comments by remember { mutableStateOf(post.commentsCount.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Update Metrics") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(post.title, style = MaterialTheme.typography.titleSmall)
                OutlinedTextField(
                    value = views,
                    onValueChange = { views = it.filter(Char::isDigit) },
                    label = { Text("Views") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(
                    value = likes,
                    onValueChange = { likes = it.filter(Char::isDigit) },
                    label = { Text("Likes") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(
                    value = comments,
                    onValueChange = { comments = it.filter(Char::isDigit) },
                    label = { Text("Comments") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    views.toLongOrNull() ?: 0L,
                    likes.toLongOrNull() ?: 0L,
                    comments.toLongOrNull() ?: 0L
                )
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun CommentManagerScreen(
    themeMode: ThemeMode,
    onToggleTheme: () -> Unit,
    onBack: () -> Unit,
    commentsState: DataState<List<AudienceComment>>,
    draftingCommentId: String?,
    draftedReplies: Map<String, String>,
    onAddComment: (String, String, SocialPlatform, String, String, CommentSentiment) -> Unit,
    onDraftAiReply: (AudienceComment) -> Unit,
    onSubmitReply: (AudienceComment, String) -> Unit,
    onArchiveComment: (String) -> Unit,
    onDeleteComment: (String) -> Unit,
) {
    val kingColors = LocalKingColors.current
    val comments = (commentsState as? DataState.Success)?.data.orEmpty()
    var filterStatus by remember { mutableStateOf<CommentStatus?>(CommentStatus.PENDING) }
    var showAddDialog by remember { mutableStateOf(false) }

    val filtered = remember(comments, filterStatus) {
        if (filterStatus == null) comments else comments.filter { it.status == filterStatus?.name }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ToolTopBar(
            title = "Comment Manager",
            subtitle = "AI-assisted replies in English, Urdu & Roman Urdu",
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        item {
                            FilterChip(
                                selected = filterStatus == CommentStatus.PENDING,
                                onClick = { filterStatus = CommentStatus.PENDING },
                                label = { Text("Pending") }
                            )
                        }
                        item {
                            FilterChip(
                                selected = filterStatus == CommentStatus.REPLIED,
                                onClick = { filterStatus = CommentStatus.REPLIED },
                                label = { Text("Replied") }
                            )
                        }
                        item {
                            FilterChip(
                                selected = filterStatus == null,
                                onClick = { filterStatus = null },
                                label = { Text("All (${comments.size})") }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { showAddDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = kingColors.neonPurple),
                        modifier = Modifier.testTag("add_comment_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Log")
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    KingGlowingCard(modifier = Modifier.fillMaxWidth()) {
                        Text("No comments in this view", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Tap 'Log' to add an audience comment and let KING AI draft a natural reply.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(filtered, key = { it.id }) { comment ->
                    CommentCardItem(
                        comment = comment,
                        isDrafting = draftingCommentId == comment.id,
                        aiDraft = draftedReplies[comment.id],
                        onDraftAiReply = { onDraftAiReply(comment) },
                        onSubmitReply = { text -> onSubmitReply(comment, text) },
                        onArchive = { onArchiveComment(comment.id) },
                        onDelete = { onDeleteComment(comment.id) },
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        AddCommentDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { author, handle, platform, postTitle, text, sentiment ->
                onAddComment(author, handle, platform, postTitle, text, sentiment)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun CommentCardItem(
    comment: AudienceComment,
    isDrafting: Boolean,
    aiDraft: String?,
    onDraftAiReply: () -> Unit,
    onSubmitReply: (String) -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
) {
    val kingColors = LocalKingColors.current
    var replyText by remember(comment.id, comment.replyText, aiDraft) {
        mutableStateOf(aiDraft ?: comment.replyText)
    }

    KingGlowingCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("${comment.authorName} (${comment.authorHandle})", style = MaterialTheme.typography.titleSmall)
                Text(
                    "${SocialPlatform.fromRaw(comment.platform).label} • ${comment.postTitle}",
                    style = MaterialTheme.typography.labelSmall,
                    color = kingColors.electricBlue
                )
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = kingColors.neonPurple.copy(alpha = 0.16f)
            ) {
                Text(
                    CommentStatus.fromRaw(comment.status).label,
                    style = MaterialTheme.typography.labelSmall,
                    color = kingColors.neonPurple,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text("\"${comment.commentText}\"", style = MaterialTheme.typography.bodyMedium)
        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = replyText,
            onValueChange = { replyText = it },
            placeholder = { Text("Write reply or tap AI Draft…") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onDraftAiReply,
                enabled = !isDrafting
            ) {
                if (isDrafting) {
                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isDrafting) "Drafting…" else "AI Reply")
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onArchive, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Filled.Archive, contentDescription = "Archive comment")
                }
                IconButton(onClick = onDelete, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete comment", tint = MaterialTheme.colorScheme.error)
                }
                Button(
                    onClick = { onSubmitReply(replyText) },
                    enabled = replyText.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = kingColors.neonPurple)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Save reply", modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun AddCommentDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String, SocialPlatform, String, String, CommentSentiment) -> Unit,
) {
    var author by remember { mutableStateOf("") }
    var handle by remember { mutableStateOf("@") }
    var postTitle by remember { mutableStateOf("Latest Reel") }
    var text by remember { mutableStateOf("") }
    var platform by remember { mutableStateOf(SocialPlatform.INSTAGRAM) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Audience Comment") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = author, onValueChange = { author = it }, label = { Text("Author Name") }, singleLine = true)
                OutlinedTextField(value = handle, onValueChange = { handle = it }, label = { Text("Handle") }, singleLine = true)
                OutlinedTextField(value = postTitle, onValueChange = { postTitle = it }, label = { Text("Post / Reel Title") }, singleLine = true)
                OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("Comment") }, minLines = 2)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(SocialPlatform.entries) { p ->
                        FilterChip(selected = p == platform, onClick = { platform = p }, label = { Text(p.label) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(author, handle, platform, postTitle, text, CommentSentiment.QUESTION) },
                enabled = author.isNotBlank() && text.isNotBlank()
            ) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun ContentLibraryScreen(
    themeMode: ThemeMode,
    onToggleTheme: () -> Unit,
    onBack: () -> Unit,
    postsState: DataState<List<ContentPost>>,
    onUpdateStatus: (ContentPost, PostStatus) -> Unit,
    onDeletePost: (String) -> Unit,
    onCopiedFeedback: (String) -> Unit,
) {
    val context = LocalContext.current
    val kingColors = LocalKingColors.current
    val posts = (postsState as? DataState.Success)?.data.orEmpty()
    var search by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf<ContentType?>(null) }

    val filtered = remember(posts, search, selectedType) {
        posts.filter { post ->
            val matchesType = selectedType == null || post.contentType == selectedType?.name
            val matchesQuery = search.isBlank() ||
                post.title.contains(search, ignoreCase = true) ||
                post.caption.contains(search, ignoreCase = true)
            matchesType && matchesQuery
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ToolTopBar(
            title = "Content Library",
            subtitle = "${posts.size} synced reels, scripts & caption packs",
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
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    placeholder = { Text("Search saved content…") },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(selected = selectedType == null, onClick = { selectedType = null }, label = { Text("All") })
                    }
                    items(ContentType.entries) { type ->
                        FilterChip(selected = selectedType == type, onClick = { selectedType = type }, label = { Text(type.label) })
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    KingGlowingCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Your Content Library is empty", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Save reels, AI video scripts, or generated caption packs from Creator Studio to organize them here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(filtered, key = { it.id }) { post ->
                    KingGlowingCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${ContentType.fromRaw(post.contentType).label} • ${SocialPlatform.fromRaw(post.platform).label}",
                                style = MaterialTheme.typography.labelMedium,
                                color = kingColors.electricBlue
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = kingColors.neonPurple.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    PostStatus.fromRaw(post.status).label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = kingColors.neonPurple,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(post.title, style = MaterialTheme.typography.titleMedium)
                        if (post.caption.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(post.caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (post.scriptNotes.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(post.scriptNotes.take(220), style = MaterialTheme.typography.bodySmall)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                IconButton(
                                    onClick = {
                                        val full = buildString {
                                            append(post.caption)
                                            if (post.hashtags.isNotEmpty()) append("\n\n").append(post.hashtags.joinToString(" "))
                                            if (post.scriptNotes.isNotBlank()) append("\n\n").append(post.scriptNotes)
                                        }.ifBlank { post.title }
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText(post.title, full))
                                        onCopiedFeedback("Copied content to clipboard")
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = "Copy content", tint = kingColors.electricBlue)
                                }
                                IconButton(
                                    onClick = { onDeletePost(post.id) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete item", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                            if (post.status != PostStatus.PUBLISHED.name) {
                                TextButton(onClick = { onUpdateStatus(post, PostStatus.PUBLISHED) }) {
                                    Text("Mark Published")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AutomationToolsScreen(
    themeMode: ThemeMode,
    onToggleTheme: () -> Unit,
    onBack: () -> Unit,
    automationsState: DataState<List<AutomationRule>>,
    onCreateAutomation: (String, AutomationTrigger, String, String) -> Unit,
    onToggleAutomation: (AutomationRule, Boolean) -> Unit,
    onRunNow: (AutomationRule) -> Unit,
    onDeleteAutomation: (String) -> Unit,
) {
    val kingColors = LocalKingColors.current
    val automations = (automationsState as? DataState.Success)?.data.orEmpty()
    var showCreateDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ToolTopBar(
            title = "Automation Tools",
            subtitle = "${automations.count { it.enabled }} active creator workflows",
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
                    onClick = { showCreateDialog = true },
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = kingColors.neonPurple),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("create_automation_button")
                ) {
                    Icon(Icons.Filled.Bolt, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Create Automation Workflow")
                }
            }

            if (automations.isEmpty()) {
                item {
                    KingGlowingCard(modifier = Modifier.fillMaxWidth()) {
                        Text("No automation workflows yet", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Automate comment keyword replies, hashtag tagging, or daily performance digests.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(automations, key = { it.id }) { rule ->
                    KingGlowingCard(modifier = Modifier.fillMaxWidth(), glowAccent = rule.enabled) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rule.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    AutomationTrigger.fromRaw(rule.triggerType).label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = kingColors.electricBlue
                                )
                            }
                            Switch(
                                checked = rule.enabled,
                                onCheckedChange = { onToggleAutomation(rule, it) }
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(rule.actionDescription, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (rule.keywordFilter.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Trigger keyword: \"${rule.keywordFilter}\"", style = MaterialTheme.typography.labelSmall, color = kingColors.neonPurple)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Runs: ${rule.runCount}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = { onRunNow(rule) }) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Run Now")
                                }
                                IconButton(
                                    onClick = { onDeleteAutomation(rule.id) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete rule", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateAutomationDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { name, trigger, action, keyword ->
                onCreateAutomation(name, trigger, action, keyword)
                showCreateDialog = false
            }
        )
    }
}

@Composable
private fun CreateAutomationDialog(
    onDismiss: () -> Unit,
    onCreate: (String, AutomationTrigger, String, String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var action by remember { mutableStateOf("") }
    var keyword by remember { mutableStateOf("") }
    var trigger by remember { mutableStateOf(AutomationTrigger.NEW_COMMENT) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Automation Rule") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Rule Name") }, singleLine = true)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(AutomationTrigger.entries) { t ->
                        FilterChip(selected = t == trigger, onClick = { trigger = t }, label = { Text(t.label) })
                    }
                }
                OutlinedTextField(value = keyword, onValueChange = { keyword = it }, label = { Text("Keyword Filter (optional)") }, singleLine = true)
                OutlinedTextField(value = action, onValueChange = { action = it }, label = { Text("Action Description") }, minLines = 2)
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(name, trigger, action, keyword) },
                enabled = name.isNotBlank() && action.isNotBlank()
            ) { Text("Save Rule") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
