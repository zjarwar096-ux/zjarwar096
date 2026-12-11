package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AssistantLanguage
import com.example.data.ChatMessage
import com.example.data.QuickActionRoute
import com.example.data.VoiceState
import com.example.ui.components.CommandInputBar
import com.example.ui.components.KingOrbAvatar
import com.example.ui.components.VoiceMicHeroButton
import com.example.ui.components.VoiceStatusPill
import com.example.ui.components.VoiceWaveformIndicator
import com.example.ui.theme.LocalKingColors

private val AssistantSuggestions = listOf(
    "KING, reel upload karo.",
    "Meri next reel ki caption banao.",
    "Kal ki post schedule karo.",
    "Mere comments dikhao.",
    "Aaj ki performance report do.",
)

@Composable
fun VoiceAssistantScreen(
    messages: List<ChatMessage>,
    voiceState: VoiceState,
    rmsLevel: Float,
    partialTranscript: String,
    isBusy: Boolean,
    errorMessage: String?,
    selectedLanguage: AssistantLanguage,
    voiceReadoutEnabled: Boolean,
    onSelectLanguage: (AssistantLanguage) -> Unit,
    onToggleVoiceReadout: () -> Unit,
    onMicToggle: () -> Unit,
    onSendCommand: (String) -> Unit,
    onClearSession: () -> Unit,
    onDismissError: () -> Unit,
    onOpenQuickAction: (QuickActionRoute) -> Unit,
) {
    val kingColors = LocalKingColors.current
    var draftText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, messages.lastOrNull()?.text?.length) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .imePadding()
        ) {
            // Top Assistant Header
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                border = BorderStroke(1.dp, kingColors.cardBorder),
                shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        KingOrbAvatar(voiceState = voiceState, rmsLevel = rmsLevel, size = 52.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Jarwar AI • KING Voice",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            VoiceStatusPill(voiceState = voiceState)
                        }
                        IconButton(
                            onClick = onToggleVoiceReadout,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("tts_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (voiceReadoutEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                contentDescription = "Toggle voice reply readout",
                                tint = if (voiceReadoutEnabled) kingColors.electricBlue else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = onClearSession,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("reset_chat_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Start new conversation",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AssistantLanguage.entries) { lang ->
                            FilterChip(
                                selected = lang == selectedLanguage,
                                onClick = { onSelectLanguage(lang) },
                                label = { Text(lang.label, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = kingColors.neonPurple.copy(alpha = 0.22f),
                                    selectedLabelColor = kingColors.neonPurple
                                )
                            )
                        }
                    }

                    if (voiceState != VoiceState.IDLE) {
                        Spacer(modifier = Modifier.height(8.dp))
                        VoiceWaveformIndicator(voiceState = voiceState, rmsLevel = rmsLevel)
                        if (partialTranscript.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "\"$partialTranscript\"",
                                style = MaterialTheme.typography.bodySmall,
                                color = kingColors.electricBlue
                            )
                        }
                    }
                }
            }

            if (errorMessage != null) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .clickable(onClick = onDismissError),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = "$errorMessage (Tap to dismiss)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Conversation Feed
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    ChatBubbleItem(
                        message = msg,
                        onOpenAction = onOpenQuickAction
                    )
                }
            }

            // Bottom Command Dock
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, kingColors.cardBorder),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AssistantSuggestions) { chip ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable(enabled = !isBusy) { onSendCommand(chip) }
                            ) {
                                Text(
                                    text = chip,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VoiceMicHeroButton(
                            voiceState = voiceState,
                            rmsLevel = rmsLevel,
                            onClick = onMicToggle,
                            buttonSize = 52.dp
                        )
                        CommandInputBar(
                            value = draftText,
                            onValueChange = { draftText = it },
                            onSend = {
                                val trimmed = draftText.trim()
                                if (trimmed.isNotEmpty()) {
                                    draftText = ""
                                    onSendCommand(trimmed)
                                }
                            },
                            isBusy = isBusy,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (voiceState == VoiceState.LISTENING) Icons.Filled.Mic else Icons.Filled.MicOff,
                            contentDescription = null,
                            tint = if (voiceState == VoiceState.LISTENING) kingColors.electricBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (voiceState == VoiceState.LISTENING) "Microphone Active — Listening" else "Microphone Off — Tap mic to speak",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubbleItem(
    message: ChatMessage,
    onOpenAction: (QuickActionRoute) -> Unit,
) {
    val kingColors = LocalKingColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start
    ) {
        if (message.isUser) {
            Box(
                modifier = Modifier
                    .widthIn(max = 310.dp)
                    .clip(RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp))
                    .background(
                        Brush.linearGradient(listOf(kingColors.neonPurple, kingColors.electricBlue))
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White
                )
            }
        } else {
            Surface(
                modifier = Modifier.widthIn(max = 340.dp),
                shape = RoundedCornerShape(20.dp, 20.dp, 20.dp, 6.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    Brush.linearGradient(
                        listOf(
                            kingColors.neonPurple.copy(alpha = 0.5f),
                            kingColors.electricBlue.copy(alpha = 0.4f)
                        )
                    )
                )
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = kingColors.neonPurple,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Jarwar AI",
                            style = MaterialTheme.typography.labelMedium,
                            color = kingColors.electricBlue,
                            fontWeight = FontWeight.Bold
                        )
                        if (message.isStreaming) {
                            Spacer(modifier = Modifier.width(6.dp))
                            CircularProgressIndicator(
                                modifier = Modifier.size(12.dp),
                                strokeWidth = 1.8.dp,
                                color = kingColors.neonPurple
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = message.text.ifBlank { "Thinking…" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (message.suggestedAction != null && !message.suggestedActionLabel.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        AssistChip(
                            onClick = { onOpenAction(message.suggestedAction) },
                            label = {
                                Text(
                                    text = message.suggestedActionLabel,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = kingColors.neonPurple.copy(alpha = 0.16f),
                                labelColor = kingColors.neonPurple,
                                leadingIconContentColor = kingColors.electricBlue
                            )
                        )
                    }
                }
            }
        }
    }
}
