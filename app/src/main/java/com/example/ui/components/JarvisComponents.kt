package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.root.RootStatus
import com.example.core.voice.VoiceState
import com.example.ui.theme.AmberRoot
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.CyanReactor
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.ObsidianSurfaceElevated

@Composable
fun RootStatusBadge(
    rootStatus: RootStatus,
    previewMode: Boolean,
    modifier: Modifier = Modifier
) {
    val (label, accent, icon) = when {
        previewMode -> Triple(stringResource(R.string.root_preview), AmberRoot, Icons.Rounded.Visibility)
        rootStatus.isChecking -> Triple(stringResource(R.string.root_checking), CyanReactor, Icons.Rounded.Terminal)
        rootStatus.isRooted -> Triple(stringResource(R.string.root_active), EmeraldOk, Icons.Rounded.Security)
        else -> Triple(stringResource(R.string.root_inactive), AmberRoot, Icons.Rounded.Shield)
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (rootStatus.isChecking && !previewMode) {
                CircularProgressIndicator(
                    modifier = Modifier.size(12.dp),
                    strokeWidth = 1.8.dp,
                    color = accent
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = accent
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = accent
            )
        }
    }
}

@Composable
fun ExecutionModeBadge(mode: String, modifier: Modifier = Modifier) {
    val color = when (mode) {
        "ROOT" -> EmeraldOk
        "INTENT" -> CyanReactor
        "PREVIEW" -> AmberRoot
        "ERROR" -> CrimsonError
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Text(
            text = mode,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun JarvisVoiceOrb(
    voiceState: VoiceState,
    isExecuting: Boolean,
    previewMode: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    orbSize: Dp = 196.dp
) {
    val isListening = voiceState is VoiceState.Listening
    val isError = voiceState is VoiceState.Error
    val rmsDb = (voiceState as? VoiceState.Listening)?.rmsDb ?: 0f

    val targetColor = when {
        isError -> CrimsonError
        isExecuting || voiceState is VoiceState.Processing -> AmberRoot
        isListening -> EmeraldOk
        previewMode -> AmberRoot
        else -> CyanReactor
    }

    val infinite = rememberInfiniteTransition(label = "jarvis_orb")
    val outerRotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isListening || isExecuting) 4200 else 14000,
                easing = LinearEasing
            )
        ),
        label = "outer_rot"
    )
    val innerRotation by infinite.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isListening) 3000 else 10000,
                easing = LinearEasing
            )
        ),
        label = "inner_rot"
    )
    val breathe by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isListening) 650 else 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathe"
    )

    val rmsScale by animateFloatAsState(
        targetValue = if (isListening) 1f + (rmsDb / 18f).coerceIn(0f, 0.25f) else 1f,
        animationSpec = spring(stiffness = 280f, dampingRatio = 0.72f),
        label = "rms_scale"
    )
    val combinedScale = breathe * rmsScale
    val micDesc = stringResource(R.string.content_desc_mic_orb)

    Box(
        modifier = modifier
            .size(orbSize)
            .semantics { contentDescription = micDesc }
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = targetColor),
                onClick = onClick
            )
            .testTag("voice_orb_button"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseRadius = size.minDimension / 2f

            // Ambient radial glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        targetColor.copy(alpha = if (isListening) 0.34f else 0.18f),
                        targetColor.copy(alpha = 0.05f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = baseRadius * combinedScale
                ),
                radius = baseRadius,
                center = center
            )

            // Outer segmented telemetry arcs
            rotate(degrees = outerRotation, pivot = center) {
                val arcRadius = baseRadius * 0.85f
                val topLeft = Offset(center.x - arcRadius, center.y - arcRadius)
                val arcSize = Size(arcRadius * 2, arcRadius * 2)
                for (i in 0 until 4) {
                    drawArc(
                        color = targetColor.copy(alpha = if (i % 2 == 0) 0.72f else 0.32f),
                        startAngle = i * 90f + 10f,
                        sweepAngle = 52f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            // Inner counter-rotating ring
            rotate(degrees = innerRotation, pivot = center) {
                val arcRadius = baseRadius * 0.67f
                val topLeft = Offset(center.x - arcRadius, center.y - arcRadius)
                val arcSize = Size(arcRadius * 2, arcRadius * 2)
                for (i in 0 until 6) {
                    drawArc(
                        color = targetColor.copy(alpha = if (i % 2 == 0) 0.55f else 0.22f),
                        startAngle = i * 60f + 8f,
                        sweepAngle = 32f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            // Core ring
            drawCircle(
                color = targetColor.copy(alpha = 0.25f),
                radius = baseRadius * 0.50f * rmsScale,
                center = center
            )
            drawCircle(
                color = targetColor.copy(alpha = 0.88f),
                radius = baseRadius * 0.50f * rmsScale,
                center = center,
                style = Stroke(width = 2.2.dp.toPx())
            )
        }

        Box(
            modifier = Modifier
                .size(orbSize * 0.42f)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            targetColor.copy(alpha = 0.26f),
                            ObsidianSurfaceElevated.copy(alpha = 0.92f)
                        )
                    )
                )
                .border(1.dp, targetColor.copy(alpha = 0.6f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (isExecuting || voiceState is VoiceState.Processing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(32.dp),
                    color = targetColor,
                    strokeWidth = 2.8.dp
                )
            } else {
                Icon(
                    imageVector = if (isListening) Icons.Rounded.GraphicEq else Icons.Rounded.Mic,
                    contentDescription = null,
                    tint = targetColor,
                    modifier = Modifier.size(36.dp)
                )
            }
        }
    }
}

@Composable
fun ConsoleCommandBox(
    command: String,
    stdout: String? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Rounded.Terminal,
                contentDescription = null,
                tint = CyanReactor,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(14.dp)
            )
            Spacer(Modifier.width(8.dp))
            androidx.compose.foundation.layout.Column(
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = command,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                if (!stdout.isNullOrBlank()) {
                    Text(
                        text = stdout,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
