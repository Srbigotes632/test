package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.core.root.MessageChannel
import com.example.core.root.RootStatus
import com.example.data.local.UserPreferences
import com.example.ui.components.ConsoleCommandBox
import com.example.ui.components.RootStatusBadge
import com.example.ui.theme.AmberRoot
import com.example.ui.theme.CyanReactor
import com.example.ui.theme.ObsidianBase

@Composable
fun SettingsScreen(
    rootStatus: RootStatus,
    preferences: UserPreferences,
    diagnosticsOutput: String?,
    onRefreshRoot: () -> Unit,
    onRunDiagnostics: () -> Unit,
    onTtsChanged: (Boolean) -> Unit,
    onWakeWordChanged: (Boolean) -> Unit,
    onSavePin: (String) -> Unit,
    onPreferRootCallChanged: (Boolean) -> Unit,
    onMessageChannelChanged: (MessageChannel) -> Unit,
    onHapticsChanged: (Boolean) -> Unit,
    onPreviewModeChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var pinDraft by remember(preferences.unlockPin) { mutableStateOf(preferences.unlockPin) }
    var showPin by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "Ajustes",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // Root Status & Diagnostics
            item {
                SettingsGroupCard(title = "Estado Root y diagnóstico", icon = Icons.Rounded.Security) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rootStatus.managerLabel, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = listOfNotNull(
                                    rootStatus.suPath?.let { "Binario: $it" },
                                    rootStatus.suVersion?.let { "Versión: $it" },
                                    rootStatus.uidLine
                                ).joinToString(" · ").ifBlank { "Pulsa Reverificar para comprobar su -c id" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        RootStatusBadge(rootStatus = rootStatus, previewMode = preferences.previewModeOnly)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onRefreshRoot,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("settings_recheck_root_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Reverificar su")
                        }
                        FilledTonalButton(
                            onClick = onRunDiagnostics,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("settings_diagnostics_button")
                        ) {
                            Icon(Icons.Rounded.BugReport, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Diagnóstico")
                        }
                    }

                    if (!diagnosticsOutput.isNullOrBlank()) {
                        ConsoleCommandBox(
                            command = "Jarvis System Diagnostics",
                            stdout = diagnosticsOutput,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Unlock PIN Config
            item {
                SettingsGroupCard(title = "Desbloqueo por voz (root)", icon = Icons.Rounded.Key) {
                    Text(
                        text = "Opcional: guarda el PIN o contraseña para que Jarvis ejecute input text al decir \"enciende el teléfono y desbloquéalo\". Se almacena únicamente en este dispositivo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = pinDraft,
                        onValueChange = { pinDraft = it },
                        label = { Text("PIN de desbloqueo") },
                        singleLine = true,
                        visualTransformation = if (showPin) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        trailingIcon = {
                            IconButton(onClick = { showPin = !showPin }) {
                                Icon(
                                    imageVector = if (showPin) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (showPin) "Ocultar PIN" else "Mostrar PIN"
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("unlock_pin_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onSavePin(pinDraft) },
                            colors = ButtonDefaults.buttonColors(containerColor = CyanReactor, contentColor = ObsidianBase),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("save_pin_button")
                        ) {
                            Text("Guardar PIN")
                        }
                        FilledTonalButton(
                            onClick = {
                                pinDraft = ""
                                onSavePin("")
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Borrar")
                        }
                    }
                }
            }

            // Voice & Execution Preferences
            item {
                SettingsGroupCard(title = "Voz y ejecución", icon = Icons.Rounded.Security) {
                    PreferenceSwitchRow(
                        title = "Respuestas por voz (TTS)",
                        subtitle = "Jarvis habla en español al ejecutar cada comando",
                        checked = preferences.ttsEnabled,
                        onCheckedChange = onTtsChanged,
                        tag = "switch_tts"
                    )
                    PreferenceSwitchRow(
                        title = "Exigir palabra \"Jarvis\"",
                        subtitle = "Solo ejecuta órdenes que comiencen con \"Jarvis\"",
                        checked = preferences.requireWakeWord,
                        onCheckedChange = onWakeWordChanged,
                        tag = "switch_wake_word"
                    )
                    PreferenceSwitchRow(
                        title = "Llamada directa con root",
                        subtitle = "Usa am start ACTION_CALL si hay root; si no, abre el marcador",
                        checked = preferences.preferRootDirectCall,
                        onCheckedChange = onPreferRootCallChanged,
                        tag = "switch_root_call"
                    )
                    PreferenceSwitchRow(
                        title = "Vibración háptica",
                        subtitle = "Confirmación táctil al iniciar escucha o ejecutar comandos",
                        checked = preferences.hapticsEnabled,
                        onCheckedChange = onHapticsChanged,
                        tag = "switch_haptics"
                    )
                    PreferenceSwitchRow(
                        title = "Modo vista previa (no ejecuta)",
                        subtitle = "Muestra los comandos su -c preparados sin aplicar cambios reales",
                        checked = preferences.previewModeOnly,
                        onCheckedChange = onPreviewModeChanged,
                        tag = "switch_preview_mode"
                    )

                    Spacer(Modifier.height(4.dp))
                    Text("Canal de mensajes por defecto", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = preferences.preferredMessageChannel == MessageChannel.WHATSAPP,
                            onClick = { onMessageChannelChanged(MessageChannel.WHATSAPP) },
                            label = { Text("WhatsApp") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                        FilterChip(
                            selected = preferences.preferredMessageChannel == MessageChannel.SMS,
                            onClick = { onMessageChannelChanged(MessageChannel.SMS) },
                            label = { Text("SMS") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }

            // Firebase AI Logic Notice
            item {
                SettingsGroupCard(title = "Motor de lenguaje natural", icon = Icons.Rounded.CloudOff) {
                    Text(
                        text = "Actualmente Jarvis usa el analizador local de comandos en español para ejecutar acciones directas de inmediato. La comprensión conversacional libre con Gemini en Android dentro de AI Studio requiere activar Firebase AI Logic.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AmberRoot
                    )
                }
            }

            // Compliance & Fallback Explanation
            item {
                SettingsGroupCard(title = "Compatibilidad y permisos", icon = Icons.Rounded.Security) {
                    Text(
                        text = "Esta app evita permisos restringidos de accesibilidad, lectura/envío directo de SMS y registro de llamadas. En teléfonos con root ejecuta comandos reales con su -c (datos móviles, Bluetooth, Wi-Fi, pantalla y gestos input swipe). Sin root abre los paneles e Intents del sistema correspondientes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun SettingsGroupCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(icon, contentDescription = null, tint = CyanReactor, modifier = Modifier.size(18.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            }
            content()
        }
    }
}

@Composable
private fun PreferenceSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag)
        )
    }
}
