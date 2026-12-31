package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Message
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.SwipeUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.core.root.RootStatus
import com.example.core.voice.VoiceState
import com.example.data.local.UserPreferences
import com.example.ui.LastExecutionCard
import com.example.ui.components.ConsoleCommandBox
import com.example.ui.components.ExecutionModeBadge
import com.example.ui.components.JarvisVoiceOrb
import com.example.ui.components.RootStatusBadge
import com.example.ui.theme.AmberRoot
import com.example.ui.theme.CyanReactor
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.ObsidianBase

private data class QuickVoiceChip(
    val label: String,
    val command: String,
    val icon: ImageVector
)

@Composable
fun AssistantScreen(
    rootStatus: RootStatus,
    voiceState: VoiceState,
    isExecuting: Boolean,
    lastExecution: LastExecutionCard?,
    preferences: UserPreferences,
    onMicClick: () -> Unit,
    onSubmitCommand: (String) -> Unit,
    onRefreshRoot: () -> Unit,
    onNavigateToSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var commandInput by rememberSaveable { mutableStateOf("") }
    var micPermissionWarning by remember { mutableStateOf<String?>(null) }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            micPermissionWarning = null
            onMicClick()
        } else {
            micPermissionWarning = "Necesito permiso de micrófono para escucharte. También puedes escribir la orden abajo."
        }
    }

    val quickChips = remember {
        listOf(
            QuickVoiceChip("Abre WhatsApp", "Jarvis abre WhatsApp", Icons.Rounded.Chat),
            QuickVoiceChip("Datos OFF", "Jarvis apaga los datos móviles", Icons.Rounded.SignalCellularAlt),
            QuickVoiceChip("Bluetooth ON", "Jarvis enciende el Bluetooth", Icons.Rounded.Bluetooth),
            QuickVoiceChip("Desbloquear", "Jarvis enciende el teléfono y desbloquéalo", Icons.Rounded.LockOpen),
            QuickVoiceChip("Deslizar arriba", "Jarvis desliza la pantalla hacia arriba", Icons.Rounded.SwipeUp),
            QuickVoiceChip("Llamar a Mamá", "Jarvis llama a Mamá", Icons.Rounded.Call),
            QuickVoiceChip("Mensaje WhatsApp", "Jarvis manda un mensaje por WhatsApp a Ana diciendo llego en 10", Icons.Rounded.Message)
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surface,
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Hero HUD Banner with Coil AsyncImage
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        val previewPainter = if (LocalInspectionMode.current) {
                            painterResource(R.drawable.img_jarvis_hud_banner_1798692780057)
                        } else null

                        AsyncImage(
                            model = R.drawable.img_jarvis_hud_banner_1798692780057,
                            contentDescription = stringResource(R.string.content_desc_hud_banner),
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            alpha = 0.42f,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(2.6f)
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            ObsidianBase.copy(alpha = 0.90f),
                                            ObsidianBase.copy(alpha = 0.45f),
                                            ObsidianBase.copy(alpha = 0.80f)
                                        )
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "JARVIS ROOT",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = rootStatus.managerLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(8.dp))
                                RootStatusBadge(
                                    rootStatus = rootStatus,
                                    previewMode = preferences.previewModeOnly,
                                    modifier = Modifier.testTag("root_status_badge")
                                )
                            }
                            IconButton(
                                onClick = onRefreshRoot,
                                modifier = Modifier.testTag("refresh_root_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = stringResource(R.string.content_desc_refresh_root),
                                    tint = CyanReactor
                                )
                            }
                        }
                    }
                }

                // Clear local AI notice (Firebase AI Logic was declined)
                Surface(
                    onClick = onNavigateToSettings,
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, AmberRoot.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("firebase_ai_notice_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = AmberRoot,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.ai_notice_firebase),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(Modifier.height(2.dp))

                // Central Interactive Arc Reactor Voice Orb
                JarvisVoiceOrb(
                    voiceState = voiceState,
                    isExecuting = isExecuting,
                    previewMode = preferences.previewModeOnly,
                    onClick = {
                        val hasAudio = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasAudio) {
                            micPermissionWarning = null
                            onMicClick()
                        } else {
                            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    orbSize = 204.dp
                )

                // Live voice status label
                val statusText = when {
                    micPermissionWarning != null -> micPermissionWarning!!
                    isExecuting -> stringResource(R.string.mic_processing)
                    voiceState is VoiceState.Listening -> {
                        voiceState.partialText.ifBlank { stringResource(R.string.mic_listening) }
                    }
                    voiceState is VoiceState.Processing -> stringResource(R.string.mic_processing)
                    voiceState is VoiceState.Error -> voiceState.message
                    else -> stringResource(R.string.mic_tap_to_speak)
                }

                val statusColor = when {
                    micPermissionWarning != null || voiceState is VoiceState.Error -> MaterialTheme.colorScheme.error
                    voiceState is VoiceState.Listening -> EmeraldOk
                    isExecuting || voiceState is VoiceState.Processing -> AmberRoot
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }

                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = statusColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )

                // Latest executed command & response card
                AnimatedVisibility(
                    visible = lastExecution != null,
                    enter = fadeIn() + slideInVertically { it / 4 }
                ) {
                    lastExecution?.let { exec ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("last_execution_card"),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(
                                1.dp,
                                if (exec.outcome.success) {
                                    CyanReactor.copy(alpha = 0.4f)
                                } else {
                                    MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
                                }
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "\"${exec.transcript}\"",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    ExecutionModeBadge(mode = exec.outcome.executionMode)
                                }

                                Text(
                                    text = exec.outcome.spokenReply,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                ConsoleCommandBox(
                                    command = exec.outcome.shellCommandUsed,
                                    stdout = exec.outcome.stdout,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                // Quick Voice Command Suggestions
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Órdenes rápidas",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 2.dp)
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(horizontal = 2.dp)
                    ) {
                        items(quickChips) { chip ->
                            AssistChip(
                                onClick = { onSubmitCommand(chip.command) },
                                label = {
                                    Text(
                                        text = chip.label,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = chip.icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        tint = CyanReactor
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                    labelColor = MaterialTheme.colorScheme.onSurface
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("quick_chip_${chip.label.lowercase().replace(" ", "_")}")
                            )
                        }
                    }
                }
            }

            // Bottom Command Text Input Bar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = commandInput,
                        onValueChange = { commandInput = it },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.command_input_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (commandInput.isNotBlank()) {
                                    onSubmitCommand(commandInput)
                                    commandInput = ""
                                }
                            }
                        ),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyanReactor,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("command_text_input")
                    )

                    Surface(
                        shape = CircleShape,
                        color = if (commandInput.isNotBlank()) CyanReactor else MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        IconButton(
                            onClick = {
                                if (commandInput.isNotBlank()) {
                                    onSubmitCommand(commandInput)
                                    commandInput = ""
                                }
                            },
                            modifier = Modifier.testTag("send_command_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = stringResource(R.string.content_desc_send_command),
                                tint = if (commandInput.isNotBlank()) ObsidianBase else Color.Gray
                            )
                        }
                    }
                }
            }
        }
    }
}
