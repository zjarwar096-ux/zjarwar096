package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.VoiceState
import com.example.ui.theme.LocalKingColors
import com.example.ui.theme.ThemeMode
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun KingGlowingCard(
    modifier: Modifier = Modifier,
    glowAccent: Boolean = false,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val kingColors = LocalKingColors.current
    val borderBrush = if (glowAccent) {
        Brush.linearGradient(
            colors = listOf(
                kingColors.cardGlowStart.copy(alpha = if (kingColors.isDark) 0.78f else 0.55f),
                kingColors.cardGlowEnd.copy(alpha = if (kingColors.isDark) 0.72f else 0.45f),
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                kingColors.cardBorder,
                kingColors.cardGlowStart.copy(alpha = if (kingColors.isDark) 0.30f else 0.20f),
                kingColors.cardBorder,
            )
        )
    }

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = if (kingColors.isDark) 2.dp else 1.dp,
        shadowElevation = if (kingColors.isDark) 8.dp else 3.dp,
        border = BorderStroke(width = if (glowAccent) 1.4.dp else 1.dp, brush = borderBrush),
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun KingOrbAvatar(
    voiceState: VoiceState,
    rmsLevel: Float = 0f,
    size: Dp = 76.dp,
    modifier: Modifier = Modifier,
) {
    val kingColors = LocalKingColors.current
    val transition = rememberInfiniteTransition(label = "orb_pulse")
    val pulse by transition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (voiceState) {
                    VoiceState.LISTENING -> 650
                    VoiceState.PROCESSING -> 900
                    VoiceState.SPEAKING -> 750
                    VoiceState.IDLE -> 2200
                },
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_scale"
    )

    val ringBrush = when (voiceState) {
        VoiceState.LISTENING -> Brush.sweepGradient(
            listOf(kingColors.electricBlue, kingColors.neonPurple, kingColors.electricBlue)
        )
        VoiceState.PROCESSING -> Brush.sweepGradient(
            listOf(kingColors.neonPurple, Color.White, kingColors.electricBlue, kingColors.neonPurple)
        )
        VoiceState.SPEAKING -> Brush.sweepGradient(
            listOf(kingColors.onlineGreen, kingColors.electricBlue, kingColors.neonPurple, kingColors.onlineGreen)
        )
        VoiceState.IDLE -> Brush.linearGradient(
            listOf(kingColors.neonPurple, kingColors.electricBlue)
        )
    }

    val dynamicScale = if (voiceState == VoiceState.LISTENING) {
        1f + (rmsLevel * 0.14f)
    } else {
        pulse
    }

    Box(
        modifier = modifier.size(size + 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size + 10.dp)
                .scale(dynamicScale)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            kingColors.neonPurple.copy(alpha = 0.42f),
                            kingColors.electricBlue.copy(alpha = 0.18f),
                            Color.Transparent
                        )
                    )
                )
        )
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .border(2.2.dp, ringBrush, CircleShape)
                .padding(3.dp)
                .clip(CircleShape)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_king_avatar_1796967040475),
                contentDescription = stringResource(R.string.cd_king_avatar),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun VoiceMicHeroButton(
    voiceState: VoiceState,
    rmsLevel: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    buttonSize: Dp = 76.dp,
) {
    val kingColors = LocalKingColors.current
    val isActive = voiceState == VoiceState.LISTENING || voiceState == VoiceState.SPEAKING
    val transition = rememberInfiniteTransition(label = "mic_ripple")
    val rippleScale by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.38f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ripple_scale"
    )
    val rippleAlpha by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ripple_alpha"
    )

    val buttonBrush = when (voiceState) {
        VoiceState.LISTENING -> Brush.linearGradient(listOf(kingColors.electricBlue, kingColors.neonPurple))
        VoiceState.SPEAKING -> Brush.linearGradient(listOf(kingColors.onlineGreen, kingColors.electricBlue))
        VoiceState.PROCESSING -> Brush.linearGradient(listOf(kingColors.neonPurple, Color(0xFF4F46E5)))
        VoiceState.IDLE -> Brush.linearGradient(listOf(kingColors.neonPurple, kingColors.electricBlue))
    }

    Box(
        modifier = modifier.size(buttonSize + 28.dp),
        contentAlignment = Alignment.Center
    ) {
        if (isActive) {
            Box(
                modifier = Modifier
                    .size(buttonSize + (rmsLevel * 18f).dp)
                    .scale(rippleScale)
                    .clip(CircleShape)
                    .background(kingColors.electricBlue.copy(alpha = rippleAlpha))
            )
        }
        Surface(
            modifier = Modifier
                .size(buttonSize)
                .minimumInteractiveComponentSize()
                .testTag("voice_mic_button")
                .clip(CircleShape)
                .clickable(onClick = onClick),
            shape = CircleShape,
            color = Color.Transparent,
            shadowElevation = 14.dp,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(buttonBrush)
                    .border(
                        width = 1.5.dp,
                        color = Color.White.copy(alpha = 0.35f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when (voiceState) {
                        VoiceState.LISTENING -> Icons.Filled.MicOff
                        VoiceState.SPEAKING -> Icons.Filled.Stop
                        else -> Icons.Filled.Mic
                    },
                    contentDescription = stringResource(R.string.cd_voice_mic),
                    tint = Color.White,
                    modifier = Modifier.size(34.dp)
                )
            }
        }
    }
}

@Composable
fun VoiceWaveformIndicator(
    voiceState: VoiceState,
    rmsLevel: Float,
    modifier: Modifier = Modifier,
) {
    val kingColors = LocalKingColors.current
    val transition = rememberInfiniteTransition(label = "wave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(28.dp)
    ) {
        val barCount = 24
        val spacing = size.width / barCount
        val barWidth = (spacing * 0.48f).coerceAtLeast(3f)
        val centerY = size.height / 2f

        for (i in 0 until barCount) {
            val normalizedPos = i.toFloat() / barCount.toFloat()
            val envelope = sin(normalizedPos * PI).toFloat()
            val amplitude = when (voiceState) {
                VoiceState.IDLE -> 0.16f + 0.08f * sin(phase + i * 0.4f)
                VoiceState.LISTENING -> (0.28f + rmsLevel * 0.72f) * (0.5f + 0.5f * sin(phase * 2f + i * 0.65f))
                VoiceState.PROCESSING -> 0.35f + 0.45f * sin(phase * 1.5f + i * 0.45f)
                VoiceState.SPEAKING -> 0.30f + 0.60f * sin(phase * 1.8f + i * 0.55f)
            }
            val barHeight = (size.height * (amplitude * envelope).coerceIn(0.14f, 0.96f))
            val x = i * spacing + (spacing - barWidth) / 2f
            val barColor = if (i % 2 == 0) kingColors.neonPurple else kingColors.electricBlue
            drawRoundRect(
                color = barColor.copy(alpha = if (voiceState == VoiceState.IDLE) 0.45f else 0.95f),
                topLeft = Offset(x, centerY - barHeight / 2f),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
fun VoiceStatusPill(
    voiceState: VoiceState,
    modifier: Modifier = Modifier,
) {
    val kingColors = LocalKingColors.current
    val (label, dotColor) = when (voiceState) {
        VoiceState.IDLE -> stringResource(R.string.status_online_ready) to kingColors.onlineGreen
        VoiceState.LISTENING -> stringResource(R.string.status_listening) to kingColors.electricBlue
        VoiceState.PROCESSING -> stringResource(R.string.status_processing) to kingColors.neonPurple
        VoiceState.SPEAKING -> stringResource(R.string.status_speaking) to kingColors.onlineGreen
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = dotColor.copy(alpha = if (kingColors.isDark) 0.16f else 0.12f),
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = dotColor,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun CommandInputBar(
    value: String,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit,
    isBusy: Boolean,
    modifier: Modifier = Modifier,
    placeholder: String = stringResource(R.string.command_input_hint),
) {
    val kingColors = LocalKingColors.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .weight(1f)
                .testTag("command_text_input"),
            placeholder = {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(28.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = kingColors.neonPurple,
                unfocusedBorderColor = kingColors.cardBorder,
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            ),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { if (value.isNotBlank() && !isBusy) onSend() })
        )

        val enabled = value.isNotBlank() && !isBusy
        Surface(
            modifier = Modifier
                .size(52.dp)
                .minimumInteractiveComponentSize()
                .testTag("send_command_button")
                .clip(CircleShape)
                .clickable(enabled = enabled, onClick = onSend),
            shape = CircleShape,
            color = Color.Transparent,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (enabled) {
                            Brush.linearGradient(listOf(kingColors.neonPurple, kingColors.electricBlue))
                        } else {
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.surfaceVariant,
                                    MaterialTheme.colorScheme.surfaceVariant
                                )
                            )
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = stringResource(R.string.cd_send_command),
                    tint = if (enabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
fun ToolTopBar(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    themeMode: ThemeMode,
    onToggleTheme: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val kingColors = LocalKingColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("tool_back_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.cd_navigate_back),
                tint = MaterialTheme.colorScheme.onBackground
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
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
    }
}
