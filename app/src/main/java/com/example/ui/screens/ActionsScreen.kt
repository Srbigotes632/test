package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Message
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecentActors
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.SignalCellularOff
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.contacts.ResolvedContact
import com.example.core.root.JarvisAction
import com.example.core.root.MessageChannel
import com.example.core.root.NavKey
import com.example.core.root.RootStatus
import com.example.core.root.SwipeDirection
import com.example.data.local.UserPreferences
import com.example.ui.components.RootStatusBadge
import com.example.ui.theme.AmberRoot
import com.example.ui.theme.CyanReactor
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.ObsidianBase

private data class LauncherAppItem(
    val label: String,
    val packageName: String,
    val icon: ImageVector,
    val tint: Color
)

@Composable
fun ActionsScreen(
    rootStatus: RootStatus,
    preferences: UserPreferences,
    contacts: List<ResolvedContact>,
    onExecuteAction: (String, JarvisAction) -> Unit,
    onSwipe: (SwipeDirection) -> Unit,
    onNavKey: (NavKey) -> Unit,
    onContactsPermissionGranted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var targetContact by rememberSaveable { mutableStateOf("") }
    var messageBody by rememberSaveable { mutableStateOf("") }
    var selectedChannel by rememberSaveable { mutableStateOf(preferences.preferredMessageChannel) }

    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onContactsPermissionGranted()
    }

    val launcherApps = remember {
        listOf(
            LauncherAppItem("WhatsApp", "com.whatsapp", Icons.Rounded.Chat, EmeraldOk),
            LauncherAppItem("Telegram", "org.telegram.messenger", Icons.Rounded.Message, CyanReactor),
            LauncherAppItem("YouTube", "com.google.android.youtube", Icons.Rounded.PlayArrow, Color(0xFFFF5252)),
            LauncherAppItem("Spotify", "com.spotify.music", Icons.Rounded.MusicNote, EmeraldOk),
            LauncherAppItem("Chrome", "com.android.chrome", Icons.Rounded.Language, CyanReactor),
            LauncherAppItem("Maps", "com.google.android.apps.maps", Icons.Rounded.Map, AmberRoot),
            LauncherAppItem("Cámara", "android.media.action.STILL_IMAGE_CAMERA", Icons.Rounded.CameraAlt, CyanReactor),
            LauncherAppItem("Ajustes", "com.android.settings", Icons.Rounded.Settings, AmberRoot)
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Control Root",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Acciones directas del sistema y gestos",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    RootStatusBadge(rootStatus = rootStatus, previewMode = preferences.previewModeOnly)
                }
            }

            // Connectivity Toggles
            item {
                SectionCard(title = "Conectividad (svc)") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        TogglePairRow(
                            title = "Datos móviles",
                            onIcon = Icons.Rounded.SignalCellularAlt,
                            offIcon = Icons.Rounded.SignalCellularOff,
                            onAction = { onExecuteAction("Encender datos móviles", JarvisAction.ToggleMobileData(true)) },
                            offAction = { onExecuteAction("Apagar datos móviles", JarvisAction.ToggleMobileData(false)) },
                            tagPrefix = "data"
                        )
                        TogglePairRow(
                            title = "Bluetooth",
                            onIcon = Icons.Rounded.Bluetooth,
                            offIcon = Icons.Rounded.BluetoothDisabled,
                            onAction = { onExecuteAction("Encender Bluetooth", JarvisAction.ToggleBluetooth(true)) },
                            offAction = { onExecuteAction("Apagar Bluetooth", JarvisAction.ToggleBluetooth(false)) },
                            tagPrefix = "bt"
                        )
                        TogglePairRow(
                            title = "Wi-Fi",
                            onIcon = Icons.Rounded.Wifi,
                            offIcon = Icons.Rounded.WifiOff,
                            onAction = { onExecuteAction("Encender Wi-Fi", JarvisAction.ToggleWifi(true)) },
                            offAction = { onExecuteAction("Apagar Wi-Fi", JarvisAction.ToggleWifi(false)) },
                            tagPrefix = "wifi"
                        )
                    }
                }
            }

            // Power & Unlock
            item {
                SectionCard(title = "Pantalla y desbloqueo") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onExecuteAction("Encender y desbloquear", JarvisAction.WakeAndUnlock) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("wake_unlock_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyanReactor,
                                contentColor = ObsidianBase
                            )
                        ) {
                            Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Desbloquear")
                        }
                        FilledTonalButton(
                            onClick = { onExecuteAction("Bloquear pantalla", JarvisAction.LockScreen) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("lock_screen_button")
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Bloquear")
                        }
                    }
                }
            }

            // Swipe Gesture Pad + Nav Keys
            item {
                SectionCard(title = "Deslizar pantalla y teclas (input)") {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { onSwipe(SwipeDirection.UP) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("swipe_up_button")
                        ) {
                            Icon(Icons.Rounded.ArrowUpward, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Arriba")
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilledTonalButton(
                                onClick = { onSwipe(SwipeDirection.LEFT) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("swipe_left_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Izq")
                            }
                            Surface(
                                shape = CircleShape,
                                color = CyanReactor.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, CyanReactor.copy(alpha = 0.5f))
                            ) {
                                Box(
                                    modifier = Modifier.size(56.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "SWIPE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CyanReactor
                                    )
                                }
                            }
                            FilledTonalButton(
                                onClick = { onSwipe(SwipeDirection.RIGHT) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("swipe_right_button")
                            ) {
                                Text("Der")
                                Spacer(Modifier.width(4.dp))
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        }
                        FilledTonalButton(
                            onClick = { onSwipe(SwipeDirection.DOWN) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("swipe_down_button")
                        ) {
                            Icon(Icons.Rounded.ArrowDownward, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Abajo")
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            NavKeyButton(Icons.AutoMirrored.Rounded.ArrowBack, "Atrás") { onNavKey(NavKey.BACK) }
                            NavKeyButton(Icons.Rounded.Home, "Inicio") { onNavKey(NavKey.HOME) }
                            NavKeyButton(Icons.Rounded.RecentActors, "Recientes") { onNavKey(NavKey.RECENTS) }
                            NavKeyButton(Icons.AutoMirrored.Rounded.VolumeDown, "Vol -") { onNavKey(NavKey.VOLUME_DOWN) }
                            NavKeyButton(Icons.AutoMirrored.Rounded.VolumeUp, "Vol +") { onNavKey(NavKey.VOLUME_UP) }
                        }
                    }
                }
            }

            // Call & Message Card
            item {
                val hasContacts = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.READ_CONTACTS
                ) == PackageManager.PERMISSION_GRANTED

                SectionCard(title = "Llamadas y mensajes") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (!hasContacts) {
                            FilledTonalButton(
                                onClick = { contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("grant_contacts_button")
                            ) {
                                Text("Permitir acceso a contactos para buscar por nombre")
                            }
                        } else if (contacts.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(contacts.take(10)) { contact ->
                                    FilterChip(
                                        selected = targetContact.equals(contact.name, ignoreCase = true),
                                        onClick = { targetContact = contact.name },
                                        label = { Text(contact.name) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = targetContact,
                            onValueChange = { targetContact = it },
                            label = { Text("Contacto o número") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("contact_target_input")
                        )

                        OutlinedTextField(
                            value = messageBody,
                            onValueChange = { messageBody = it },
                            label = { Text("Mensaje") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("message_body_input")
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = selectedChannel == MessageChannel.WHATSAPP,
                                onClick = { selectedChannel = MessageChannel.WHATSAPP },
                                label = { Text("WhatsApp") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                            FilterChip(
                                selected = selectedChannel == MessageChannel.SMS,
                                onClick = { selectedChannel = MessageChannel.SMS },
                                label = { Text("SMS") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    val target = targetContact.trim().ifBlank { "Mamá" }
                                    val phone = target.filter { it.isDigit() || it == '+' }.takeIf { it.length >= 6 }
                                    onExecuteAction("Llamar a $target", JarvisAction.CallContact(target, phone))
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("action_call_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldOk,
                                    contentColor = ObsidianBase
                                )
                            ) {
                                Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Llamar")
                            }
                            Button(
                                onClick = {
                                    val target = targetContact.trim().ifBlank { "Contacto" }
                                    val phone = target.filter { it.isDigit() || it == '+' }.takeIf { it.length >= 6 }
                                    val body = messageBody.trim().ifBlank { "Hola, ¿cómo estás?" }
                                    onExecuteAction(
                                        "Mensaje a $target",
                                        JarvisAction.SendMessage(target, phone, body, selectedChannel)
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("action_message_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CyanReactor,
                                    contentColor = ObsidianBase
                                )
                            ) {
                                Icon(Icons.Rounded.Message, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Enviar")
                            }
                        }
                    }
                }
            }

            // App Launcher Grid
            item {
                SectionCard(title = "Abrir aplicaciones") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        launcherApps.chunked(4).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowItems.forEach { app ->
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                onExecuteAction(
                                                    "Abrir ${app.label}",
                                                    JarvisAction.OpenApp(app.label, app.packageName)
                                                )
                                            }
                                            .testTag("launch_app_${app.label.lowercase()}"),
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 12.dp, horizontal = 4.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = app.icon,
                                                contentDescription = app.label,
                                                tint = app.tint,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Text(
                                                text = app.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                                repeat(4 - rowItems.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Apps,
                    contentDescription = null,
                    tint = CyanReactor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            content()
        }
    }
}

@Composable
private fun TogglePairRow(
    title: String,
    onIcon: ImageVector,
    offIcon: ImageVector,
    onAction: () -> Unit,
    offAction: () -> Unit,
    tagPrefix: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        FilledTonalButton(
            onClick = onAction,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("${tagPrefix}_on_button")
        ) {
            Icon(onIcon, contentDescription = null, modifier = Modifier.size(16.dp), tint = EmeraldOk)
            Spacer(Modifier.width(4.dp))
            Text("ON")
        }
        FilledTonalButton(
            onClick = offAction,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("${tagPrefix}_off_button")
        ) {
            Icon(offIcon, contentDescription = null, modifier = Modifier.size(16.dp), tint = AmberRoot)
            Spacer(Modifier.width(4.dp))
            Text("OFF")
        }
    }
}

@Composable
private fun NavKeyButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            IconButton(onClick = onClick) {
                Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
