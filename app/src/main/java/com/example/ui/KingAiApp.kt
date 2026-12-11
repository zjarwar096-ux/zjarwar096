package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.ai.KingAiService
import com.example.auth.authStateFlow
import com.example.auth.signOutFromKingAi
import com.example.data.ActivityCategory
import com.example.data.ContentType
import com.example.data.KingAiRepository
import com.example.data.PostStatus
import com.example.data.QuickActionRoute
import com.example.data.ThemePreferences
import com.example.data.VoiceState
import com.example.ui.screens.AiCaptionsScreen
import com.example.ui.screens.AiVideoCreatorScreen
import com.example.ui.screens.AnalyticsReportsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CommentManagerScreen
import com.example.ui.screens.ContentLibraryScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.ReelUploadScreen
import com.example.ui.screens.SchedulePostsScreen
import com.example.ui.screens.VoiceAssistantScreen
import com.example.ui.screens.AutomationToolsScreen
import com.example.ui.theme.KingAiTheme
import com.example.ui.theme.LocalKingColors
import com.example.ui.theme.ThemeMode
import com.example.viewmodel.KingAiViewModel
import com.example.voice.VoiceAssistantController
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private const val ROUTE_HOME = "home"
private const val ROUTE_ASSISTANT = "assistant"

private data class TopNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val TopNavItems = listOf(
    TopNavItem(ROUTE_HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home),
    TopNavItem(ROUTE_ASSISTANT, "Jarwar AI", Icons.Filled.Mic, Icons.Outlined.Mic),
    TopNavItem(QuickActionRoute.CONTENT_LIBRARY.route, "Library", Icons.Filled.FolderCopy, Icons.Outlined.FolderCopy),
    TopNavItem(QuickActionRoute.ANALYTICS_REPORTS.route, "Analytics", Icons.Filled.Analytics, Icons.Outlined.Analytics),
)

@Composable
fun KingAiApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val themePrefs = remember(context) { ThemePreferences(context.applicationContext) }
    val themeMode by themePrefs.themeModeFlow.collectAsStateWithLifecycle(initialValue = ThemeMode.DARK)

    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    val toggleTheme: () -> Unit = {
        val next = if (themeMode == ThemeMode.LIGHT) ThemeMode.DARK else ThemeMode.LIGHT
        scope.launch { themePrefs.setThemeMode(next) }
    }

    KingAiTheme(themeMode = themeMode) {
        val user = currentUser
        if (user == null) {
            AuthScreen(
                themeMode = themeMode,
                onToggleTheme = toggleTheme,
                onAuthSuccess = {}
            )
        } else {
            key(user.uid) {
                AuthenticatedKingWorkspace(
                    currentUserId = user.uid,
                    userDisplayName = user.displayName ?: user.email?.substringBefore("@") ?: "Creator",
                    themeMode = themeMode,
                    onToggleTheme = toggleTheme,
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedKingWorkspace(
    currentUserId: String,
    userDisplayName: String,
    themeMode: ThemeMode,
    onToggleTheme: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val viewModel: KingAiViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                KingAiViewModel(
                    repository = KingAiRepository(db),
                    aiService = KingAiService(),
                    currentUserId = currentUserId,
                    userDisplayName = userDisplayName,
                )
            }
        }
    )

    val postsState by viewModel.postsState.collectAsStateWithLifecycle()
    val commentsState by viewModel.commentsState.collectAsStateWithLifecycle()
    val automationsState by viewModel.automationsState.collectAsStateWithLifecycle()
    val activitiesState by viewModel.activitiesState.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val isAssistantBusy by viewModel.isAssistantBusy.collectAsStateWithLifecycle()
    val assistantError by viewModel.assistantError.collectAsStateWithLifecycle()
    val selectedLanguage by viewModel.selectedLanguage.collectAsStateWithLifecycle()
    val voiceReadoutEnabled by viewModel.voiceReadoutEnabled.collectAsStateWithLifecycle()
    val captionTask by viewModel.captionTask.collectAsStateWithLifecycle()
    val videoScriptTask by viewModel.videoScriptTask.collectAsStateWithLifecycle()
    val analyticsTask by viewModel.analyticsTask.collectAsStateWithLifecycle()
    val draftingCommentId by viewModel.draftingCommentId.collectAsStateWithLifecycle()
    val draftedReplies by viewModel.draftedReplies.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    var pendingVoiceSnack by remember { mutableStateOf<String?>(null) }

    lateinit var voiceControllerRef: VoiceAssistantController
    val voiceController = remember(context, currentUserId) {
        VoiceAssistantController(
            context = context,
            onFinalTranscript = { spokenText ->
                viewModel.sendCommand(spokenText) { reply ->
                    voiceControllerRef.speak(reply, viewModel.selectedLanguage.value)
                }
            },
            onVoiceError = { err ->
                pendingVoiceSnack = err
            }
        ).also { voiceControllerRef = it }
    }

    DisposableEffect(voiceController) {
        onDispose { voiceController.release() }
    }

    val rawVoiceState by voiceController.voiceState.collectAsStateWithLifecycle()
    val rmsLevel by voiceController.rmsLevel.collectAsStateWithLifecycle()
    val partialTranscript by voiceController.partialTranscript.collectAsStateWithLifecycle()

    val effectiveVoiceState = when {
        rawVoiceState == VoiceState.LISTENING -> VoiceState.LISTENING
        isAssistantBusy -> VoiceState.PROCESSING
        rawVoiceState == VoiceState.SPEAKING -> VoiceState.SPEAKING
        else -> VoiceState.IDLE
    }

    // Microphone permission is requested ONLY when the user explicitly taps the voice button.
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceController.startListening(selectedLanguage)
        } else {
            pendingVoiceSnack = "Microphone access denied. You can still type commands to KING AI."
        }
    }

    val onMicToggle: () -> Unit = {
        when (effectiveVoiceState) {
            VoiceState.LISTENING -> voiceController.stopListening()
            VoiceState.SPEAKING -> voiceController.stopSpeaking()
            VoiceState.PROCESSING -> Unit
            VoiceState.IDLE -> {
                val hasPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                if (hasPermission) {
                    voiceController.startListening(selectedLanguage)
                } else {
                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            }
        }
    }

    val onToggleThemeAndSync: () -> Unit = {
        val next = if (themeMode == ThemeMode.LIGHT) ThemeMode.DARK else ThemeMode.LIGHT
        onToggleTheme()
        viewModel.syncThemePreference(next.name)
    }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    LaunchedEffect(pendingVoiceSnack) {
        val msg = pendingVoiceSnack
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            pendingVoiceSnack = null
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_HOME
    val isTopLevelRoute = TopNavItems.any { it.route == currentRoute }
    val kingColors = LocalKingColors.current

    val navigateTopLevel: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val navigateToQuickAction: (QuickActionRoute) -> Unit = { action ->
        navController.navigate(action.route) {
            launchSingleTop = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail && isTopLevelRoute) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        TopNavItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = kingColors.neonPurple,
                                    selectedTextColor = kingColors.neonPurple,
                                    indicatorColor = kingColors.neonPurple.copy(alpha = 0.16f)
                                ),
                                modifier = Modifier.testTag("nav_${item.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail && isTopLevelRoute) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        TopNavItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_HOME
                    ) {
                        composable(ROUTE_HOME) {
                            val latestReply = chatMessages.lastOrNull { !it.isUser && it.id != "greeting_initial" }?.text
                            HomeDashboardScreen(
                                themeMode = themeMode,
                                onToggleTheme = onToggleThemeAndSync,
                                onSignOut = {
                                    voiceController.stopListening()
                                    voiceController.stopSpeaking()
                                    signOutFromKingAi(credentialManager, scope)
                                },
                                voiceState = effectiveVoiceState,
                                rmsLevel = rmsLevel,
                                partialTranscript = partialTranscript,
                                selectedLanguage = selectedLanguage,
                                onSelectLanguage = viewModel::setPreferredLanguage,
                                isAssistantBusy = isAssistantBusy,
                                latestAssistantReply = latestReply,
                                postsState = postsState,
                                commentsState = commentsState,
                                automationsState = automationsState,
                                activitiesState = activitiesState,
                                onMicToggle = onMicToggle,
                                onSubmitCommand = { cmd ->
                                    viewModel.sendCommand(cmd) { reply ->
                                        voiceController.speak(reply, viewModel.selectedLanguage.value)
                                    }
                                },
                                onOpenAssistant = { navigateTopLevel(ROUTE_ASSISTANT) },
                                onNavigateToAction = navigateToQuickAction,
                            )
                        }

                        composable(ROUTE_ASSISTANT) {
                            VoiceAssistantScreen(
                                messages = chatMessages,
                                voiceState = effectiveVoiceState,
                                rmsLevel = rmsLevel,
                                partialTranscript = partialTranscript,
                                isBusy = isAssistantBusy,
                                errorMessage = assistantError,
                                selectedLanguage = selectedLanguage,
                                voiceReadoutEnabled = voiceReadoutEnabled,
                                onSelectLanguage = viewModel::setPreferredLanguage,
                                onToggleVoiceReadout = {
                                    val next = !voiceReadoutEnabled
                                    viewModel.setVoiceReadoutEnabled(next)
                                    if (!next) voiceController.stopSpeaking()
                                },
                                onMicToggle = onMicToggle,
                                onSendCommand = { cmd ->
                                    viewModel.sendCommand(cmd) { reply ->
                                        voiceController.speak(reply, viewModel.selectedLanguage.value)
                                    }
                                },
                                onClearSession = viewModel::clearChatSession,
                                onDismissError = viewModel::clearAssistantError,
                                onOpenQuickAction = navigateToQuickAction,
                            )
                        }

                        composable(QuickActionRoute.REEL_UPLOAD.route) {
                            ReelUploadScreen(
                                themeMode = themeMode,
                                onToggleTheme = onToggleThemeAndSync,
                                onBack = { navController.popBackStack() },
                                captionTask = captionTask,
                                onGenerateAiCaption = { topic, platform ->
                                    viewModel.generateCaptions(topic, platform, "Viral & Punchy")
                                },
                                onSaveReel = { title, caption, tags, platform, status, scheduledMillis, mediaUri ->
                                    viewModel.saveContentPost(
                                        title = title,
                                        caption = caption,
                                        hashtags = tags,
                                        platform = platform,
                                        contentType = ContentType.REEL,
                                        status = status,
                                        scheduledAtMillis = scheduledMillis,
                                        mediaUri = mediaUri,
                                        activityCategory = ActivityCategory.REEL,
                                        successMessage = "Reel saved (${status.label})"
                                    )
                                }
                            )
                        }

                        composable(QuickActionRoute.AI_VIDEO_CREATOR.route) {
                            AiVideoCreatorScreen(
                                themeMode = themeMode,
                                onToggleTheme = onToggleThemeAndSync,
                                onBack = { navController.popBackStack() },
                                videoTask = videoScriptTask,
                                onGenerateScript = viewModel::generateVideoScript,
                                onSaveScriptToLibrary = { script, platform ->
                                    val formatted = buildString {
                                        append("Hook: ${script.viralHook}\n")
                                        append("Audio: ${script.audioVibe}\n\n")
                                        script.scenes.forEach { s ->
                                            append("Scene ${s.sceneNumber} (${s.durationSeconds}s): ${s.visualDirection} | VO: ${s.voiceover}\n")
                                        }
                                        append("\nCTA: ${script.callToAction}")
                                    }
                                    viewModel.saveContentPost(
                                        title = script.title,
                                        caption = script.viralHook,
                                        hashtags = listOf("#aivideo", "#reels", "#kingai"),
                                        platform = platform,
                                        contentType = ContentType.VIDEO_SCRIPT,
                                        status = PostStatus.DRAFT,
                                        scriptNotes = formatted,
                                        activityCategory = ActivityCategory.VIDEO,
                                        successMessage = "Video script saved to Content Library"
                                    )
                                }
                            )
                        }

                        composable(QuickActionRoute.AI_CAPTIONS.route) {
                            AiCaptionsScreen(
                                themeMode = themeMode,
                                onToggleTheme = onToggleThemeAndSync,
                                onBack = { navController.popBackStack() },
                                captionTask = captionTask,
                                onGenerateCaptions = viewModel::generateCaptions,
                                onSaveCaptionPack = { title, pack, platform ->
                                    viewModel.saveContentPost(
                                        title = title,
                                        caption = pack.captions.joinToString("\n\n---\n\n"),
                                        hashtags = pack.hashtags,
                                        platform = platform,
                                        contentType = ContentType.CAPTION_PACK,
                                        status = PostStatus.DRAFT,
                                        scriptNotes = "Hook: ${pack.hook}\nBest Window: ${pack.bestPostWindow}",
                                        activityCategory = ActivityCategory.CAPTION,
                                        successMessage = "Caption pack saved to Library"
                                    )
                                },
                                onCopiedFeedback = { msg -> pendingVoiceSnack = msg }
                            )
                        }

                        composable(QuickActionRoute.SCHEDULE_POSTS.route) {
                            SchedulePostsScreen(
                                themeMode = themeMode,
                                onToggleTheme = onToggleThemeAndSync,
                                onBack = { navController.popBackStack() },
                                postsState = postsState,
                                onCreateScheduledPost = { title, caption, platform, millis ->
                                    viewModel.saveContentPost(
                                        title = title,
                                        caption = caption,
                                        hashtags = listOf("#scheduled", "#kingai"),
                                        platform = platform,
                                        contentType = ContentType.POST,
                                        status = PostStatus.SCHEDULED,
                                        scheduledAtMillis = millis,
                                        activityCategory = ActivityCategory.SCHEDULE,
                                        successMessage = "Post scheduled"
                                    )
                                },
                                onMarkPublished = { post ->
                                    viewModel.updatePostStatus(post.id, post.title, PostStatus.PUBLISHED)
                                },
                                onDeletePost = viewModel::deletePost,
                            )
                        }

                        composable(QuickActionRoute.ANALYTICS_REPORTS.route) {
                            AnalyticsReportsScreen(
                                themeMode = themeMode,
                                onToggleTheme = onToggleThemeAndSync,
                                onBack = {
                                    if (!navController.popBackStack()) navigateTopLevel(ROUTE_HOME)
                                },
                                postsState = postsState,
                                commentsState = commentsState,
                                analyticsTask = analyticsTask,
                                onGenerateReport = viewModel::generateAnalyticsReport,
                                onUpdateMetrics = { post, v, l, c ->
                                    viewModel.updatePostMetrics(post.id, post.title, v, l, c)
                                }
                            )
                        }

                        composable(QuickActionRoute.COMMENT_MANAGER.route) {
                            CommentManagerScreen(
                                themeMode = themeMode,
                                onToggleTheme = onToggleThemeAndSync,
                                onBack = { navController.popBackStack() },
                                commentsState = commentsState,
                                draftingCommentId = draftingCommentId,
                                draftedReplies = draftedReplies,
                                onAddComment = viewModel::addComment,
                                onDraftAiReply = { comment -> viewModel.draftReplyForComment(comment) },
                                onSubmitReply = { comment, reply ->
                                    viewModel.submitCommentReply(comment.id, comment.authorName, reply)
                                },
                                onArchiveComment = viewModel::archiveComment,
                                onDeleteComment = viewModel::deleteComment,
                            )
                        }

                        composable(QuickActionRoute.CONTENT_LIBRARY.route) {
                            ContentLibraryScreen(
                                themeMode = themeMode,
                                onToggleTheme = onToggleThemeAndSync,
                                onBack = {
                                    if (!navController.popBackStack()) navigateTopLevel(ROUTE_HOME)
                                },
                                postsState = postsState,
                                onUpdateStatus = { post, status ->
                                    viewModel.updatePostStatus(post.id, post.title, status)
                                },
                                onDeletePost = viewModel::deletePost,
                                onCopiedFeedback = { msg -> pendingVoiceSnack = msg }
                            )
                        }

                        composable(QuickActionRoute.AUTOMATION_TOOLS.route) {
                            AutomationToolsScreen(
                                themeMode = themeMode,
                                onToggleTheme = onToggleThemeAndSync,
                                onBack = { navController.popBackStack() },
                                automationsState = automationsState,
                                onCreateAutomation = viewModel::createAutomation,
                                onToggleAutomation = { rule, enabled ->
                                    viewModel.toggleAutomation(rule.id, rule.name, enabled)
                                },
                                onRunNow = { rule ->
                                    viewModel.runAutomationNow(rule.id, rule.name)
                                },
                                onDeleteAutomation = viewModel::deleteAutomation,
                            )
                        }
                    }
                }
            }
        }
    }
}
