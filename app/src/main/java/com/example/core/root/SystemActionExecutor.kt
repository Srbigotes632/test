package com.example.core.root

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.DisplayMetrics
import android.view.WindowManager
import com.example.core.contacts.ContactResolver
import java.net.URLEncoder

enum class SwipeDirection(val label: String) {
    UP("arriba"),
    DOWN("abajo"),
    LEFT("izquierda"),
    RIGHT("derecha")
}

enum class MessageChannel(val label: String) {
    WHATSAPP("WhatsApp"),
    SMS("SMS")
}

enum class NavKey(val keyCode: Int, val label: String) {
    BACK(4, "Atrás"),
    HOME(3, "Inicio"),
    RECENTS(187, "Recientes"),
    VOLUME_UP(24, "Subir volumen"),
    VOLUME_DOWN(25, "Bajar volumen"),
    VOLUME_MUTE(164, "Silenciar"),
    POWER(26, "Botón encendido")
}

sealed class JarvisAction(val category: String) {
    data class OpenApp(val appLabel: String, val packageName: String) : JarvisAction("APP")
    data class ToggleMobileData(val enable: Boolean) : JarvisAction("RED")
    data class ToggleBluetooth(val enable: Boolean) : JarvisAction("BLUETOOTH")
    data class ToggleWifi(val enable: Boolean) : JarvisAction("WIFI")
    data object WakeAndUnlock : JarvisAction("PANTALLA")
    data object LockScreen : JarvisAction("PANTALLA")
    data class SwipeScreen(val direction: SwipeDirection) : JarvisAction("GESTO")
    data class PressKey(val navKey: NavKey) : JarvisAction("SISTEMA")
    data class CallContact(val targetName: String, val explicitNumber: String? = null) : JarvisAction("LLAMADA")
    data class SendMessage(
        val targetName: String,
        val explicitNumber: String? = null,
        val messageBody: String,
        val channel: MessageChannel
    ) : JarvisAction("MENSAJE")
    data class CustomShell(val label: String, val shellCommand: String) : JarvisAction("MACRO")
    data class SpeakOnly(val message: String, val requiresCloudAiNote: Boolean = false) : JarvisAction("CHAT")
}

data class ExecutionOutcome(
    val success: Boolean,
    val spokenReply: String,
    val shellCommandUsed: String,
    val stdout: String,
    val executionMode: String, // "ROOT", "INTENT", "PREVIEW", "INFO", "ERROR"
    val usedRoot: Boolean
)

class SystemActionExecutor(
    private val context: Context,
    private val rootExecutor: RootShellExecutor,
    private val contactResolver: ContactResolver
) {
    val knownApps: Map<String, Pair<String, String>> = linkedMapOf(
        "whatsapp" to ("WhatsApp" to "com.whatsapp"),
        "whatsapp business" to ("WhatsApp Business" to "com.whatsapp.w4b"),
        "telegram" to ("Telegram" to "org.telegram.messenger"),
        "youtube" to ("YouTube" to "com.google.android.youtube"),
        "spotify" to ("Spotify" to "com.spotify.music"),
        "chrome" to ("Chrome" to "com.android.chrome"),
        "navegador" to ("Chrome" to "com.android.chrome"),
        "maps" to ("Google Maps" to "com.google.android.apps.maps"),
        "mapas" to ("Google Maps" to "com.google.android.apps.maps"),
        "instagram" to ("Instagram" to "com.instagram.android"),
        "ajustes" to ("Ajustes" to "com.android.settings"),
        "configuracion" to ("Ajustes" to "com.android.settings"),
        "telefono" to ("Teléfono" to "com.google.android.dialer"),
        "gmail" to ("Gmail" to "com.google.android.gm"),
        "correo" to ("Gmail" to "com.google.android.gm"),
        "mensajes" to ("Mensajes" to "com.google.android.apps.messaging"),
        "camara" to ("Cámara" to "android.media.action.STILL_IMAGE_CAMERA")
    )

    suspend fun execute(
        action: JarvisAction,
        rootAvailable: Boolean,
        unlockPin: String,
        preferRootDirectCall: Boolean,
        previewOnly: Boolean
    ): ExecutionOutcome {
        return when (action) {
            is JarvisAction.OpenApp -> openApp(action, rootAvailable, previewOnly)
            is JarvisAction.ToggleMobileData -> toggleMobileData(action.enable, rootAvailable, previewOnly)
            is JarvisAction.ToggleBluetooth -> toggleBluetooth(action.enable, rootAvailable, previewOnly)
            is JarvisAction.ToggleWifi -> toggleWifi(action.enable, rootAvailable, previewOnly)
            is JarvisAction.WakeAndUnlock -> wakeAndUnlock(rootAvailable, unlockPin, previewOnly)
            is JarvisAction.LockScreen -> lockScreen(rootAvailable, previewOnly)
            is JarvisAction.SwipeScreen -> swipeScreen(action.direction, rootAvailable, previewOnly)
            is JarvisAction.PressKey -> pressKey(action.navKey, rootAvailable, previewOnly)
            is JarvisAction.CallContact -> callContact(action, rootAvailable, preferRootDirectCall, previewOnly)
            is JarvisAction.SendMessage -> sendMessage(action, rootAvailable, previewOnly)
            is JarvisAction.CustomShell -> runCustomShell(action, rootAvailable, previewOnly)
            is JarvisAction.SpeakOnly -> ExecutionOutcome(
                success = true,
                spokenReply = action.message,
                shellCommandUsed = if (action.requiresCloudAiNote) "// Respuesta local (Firebase AI no activo)" else "// Respuesta directa",
                stdout = action.message,
                executionMode = "INFO",
                usedRoot = false
            )
        }
    }

    private suspend fun openApp(
        action: JarvisAction.OpenApp,
        rootAvailable: Boolean,
        previewOnly: Boolean
    ): ExecutionOutcome {
        val shellCmd = if (action.packageName == "android.media.action.STILL_IMAGE_CAMERA") {
            "am start -a android.media.action.STILL_IMAGE_CAMERA"
        } else {
            "monkey -p ${action.packageName} -c android.intent.category.LAUNCHER 1"
        }
        if (previewOnly) {
            return ExecutionOutcome(
                success = true,
                spokenReply = "Vista previa: abriría ${action.appLabel}.",
                shellCommandUsed = "su -c \"$shellCmd\"",
                stdout = "Modo vista previa activo. Ningún comando ejecutado.",
                executionMode = "PREVIEW",
                usedRoot = false
            )
        }

        if (action.packageName == "android.media.action.STILL_IMAGE_CAMERA") {
            val intent = Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            return runCatching {
                context.startActivity(intent)
                ExecutionOutcome(
                    success = true,
                    spokenReply = "Abriendo la cámara.",
                    shellCommandUsed = "Intent(ACTION_IMAGE_CAPTURE)",
                    stdout = "Cámara iniciada.",
                    executionMode = "INTENT",
                    usedRoot = false
                )
            }.getOrElse {
                if (rootAvailable) {
                    val res = rootExecutor.executeRootCommand(shellCmd)
                    ExecutionOutcome(
                        success = res.isSuccess,
                        spokenReply = if (res.isSuccess) "Abriendo la cámara con root." else "No pude abrir la cámara.",
                        shellCommandUsed = "su -c \"$shellCmd\"",
                        stdout = res.combinedOutput.ifBlank { "Exit ${res.exitCode}" },
                        executionMode = if (res.isSuccess) "ROOT" else "ERROR",
                        usedRoot = true
                    )
                } else {
                    ExecutionOutcome(
                        success = false,
                        spokenReply = "No se encontró una app de cámara disponible.",
                        shellCommandUsed = shellCmd,
                        stdout = it.localizedMessage ?: "ActivityNotFoundException",
                        executionMode = "ERROR",
                        usedRoot = false
                    )
                }
            }
        }

        val launchIntent = context.packageManager.getLaunchIntentForPackage(action.packageName)
        if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return runCatching {
                context.startActivity(launchIntent)
                ExecutionOutcome(
                    success = true,
                    spokenReply = "Abriendo ${action.appLabel}.",
                    shellCommandUsed = "Intent(${action.packageName})",
                    stdout = "Actividad iniciada correctamente.",
                    executionMode = "INTENT",
                    usedRoot = false
                )
            }.getOrElse { err ->
                ExecutionOutcome(
                    success = false,
                    spokenReply = "Error al abrir ${action.appLabel}.",
                    shellCommandUsed = shellCmd,
                    stdout = err.localizedMessage ?: "Error al iniciar Intent",
                    executionMode = "ERROR",
                    usedRoot = false
                )
            }
        }

        if (rootAvailable) {
            val res = rootExecutor.executeRootCommand(shellCmd)
            return ExecutionOutcome(
                success = res.isSuccess,
                spokenReply = if (res.isSuccess) "Abriendo ${action.appLabel} mediante root." else "No pude abrir ${action.appLabel}.",
                shellCommandUsed = "su -c \"$shellCmd\"",
                stdout = res.combinedOutput.ifBlank { "Exit ${res.exitCode}" },
                executionMode = if (res.isSuccess) "ROOT" else "ERROR",
                usedRoot = true
            )
        }

        return ExecutionOutcome(
            success = false,
            spokenReply = "No encontré ${action.appLabel} instalada en este teléfono.",
            shellCommandUsed = "su -c \"$shellCmd\"",
            stdout = "Paquete ${action.packageName} no disponible y sin permisos root para forzar inicio.",
            executionMode = "ERROR",
            usedRoot = false
        )
    }

    private suspend fun toggleMobileData(
        enable: Boolean,
        rootAvailable: Boolean,
        previewOnly: Boolean
    ): ExecutionOutcome {
        val cmd = if (enable) "svc data enable" else "svc data disable"
        val verb = if (enable) "activados" else "desactivados"
        if (previewOnly) {
            return ExecutionOutcome(
                success = true,
                spokenReply = "Vista previa: datos móviles ${verb}.",
                shellCommandUsed = "su -c \"$cmd\"",
                stdout = "Modo vista previa activo. Comando preparado.",
                executionMode = "PREVIEW",
                usedRoot = false
            )
        }

        if (rootAvailable) {
            val res = rootExecutor.executeRootCommand(cmd)
            return ExecutionOutcome(
                success = res.isSuccess,
                spokenReply = if (res.isSuccess) "Datos móviles $verb." else "No pude cambiar los datos móviles con root.",
                shellCommandUsed = "su -c \"$cmd\"",
                stdout = res.combinedOutput.ifBlank { "Exit ${res.exitCode}" },
                executionMode = if (res.isSuccess) "ROOT" else "ERROR",
                usedRoot = true
            )
        }

        val opened = openConnectivityFallback(Settings.ACTION_DATA_ROAMING_SETTINGS)
        return ExecutionOutcome(
            success = opened,
            spokenReply = "Se requiere root para cambiar los datos móviles automáticamente. Abrí los ajustes de red.",
            shellCommandUsed = "su -c \"$cmd\" (fallback -> Settings.Panel)",
            stdout = if (opened) "Panel de conectividad abierto por falta de root." else "No se pudo abrir el panel de ajustes.",
            executionMode = if (opened) "INTENT" else "ERROR",
            usedRoot = false
        )
    }

    private suspend fun toggleBluetooth(
        enable: Boolean,
        rootAvailable: Boolean,
        previewOnly: Boolean
    ): ExecutionOutcome {
        val cmd = if (enable) "svc bluetooth enable" else "svc bluetooth disable"
        val verb = if (enable) "activado" else "desactivado"
        if (previewOnly) {
            return ExecutionOutcome(
                success = true,
                spokenReply = "Vista previa: Bluetooth $verb.",
                shellCommandUsed = "su -c \"$cmd\"",
                stdout = "Modo vista previa activo. Comando preparado.",
                executionMode = "PREVIEW",
                usedRoot = false
            )
        }

        if (rootAvailable) {
            val res = rootExecutor.executeRootCommand(cmd)
            return ExecutionOutcome(
                success = res.isSuccess,
                spokenReply = if (res.isSuccess) "Bluetooth $verb." else "No pude cambiar Bluetooth con root.",
                shellCommandUsed = "su -c \"$cmd\"",
                stdout = res.combinedOutput.ifBlank { "Exit ${res.exitCode}" },
                executionMode = if (res.isSuccess) "ROOT" else "ERROR",
                usedRoot = true
            )
        }

        val opened = runCatching {
            context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        }.getOrDefault(false)
        return ExecutionOutcome(
            success = opened,
            spokenReply = "Se requiere root para cambiar Bluetooth directamente. Abrí la configuración de Bluetooth.",
            shellCommandUsed = "su -c \"$cmd\" (fallback -> ACTION_BLUETOOTH_SETTINGS)",
            stdout = if (opened) "Ajustes de Bluetooth abiertos." else "No se pudo abrir Bluetooth.",
            executionMode = if (opened) "INTENT" else "ERROR",
            usedRoot = false
        )
    }

    private suspend fun toggleWifi(
        enable: Boolean,
        rootAvailable: Boolean,
        previewOnly: Boolean
    ): ExecutionOutcome {
        val cmd = if (enable) "svc wifi enable" else "svc wifi disable"
        val verb = if (enable) "activado" else "desactivado"
        if (previewOnly) {
            return ExecutionOutcome(
                success = true,
                spokenReply = "Vista previa: Wi-Fi $verb.",
                shellCommandUsed = "su -c \"$cmd\"",
                stdout = "Modo vista previa activo. Comando preparado.",
                executionMode = "PREVIEW",
                usedRoot = false
            )
        }

        if (rootAvailable) {
            val res = rootExecutor.executeRootCommand(cmd)
            return ExecutionOutcome(
                success = res.isSuccess,
                spokenReply = if (res.isSuccess) "Wi-Fi $verb." else "Error al cambiar Wi-Fi.",
                shellCommandUsed = "su -c \"$cmd\"",
                stdout = res.combinedOutput.ifBlank { "Exit ${res.exitCode}" },
                executionMode = if (res.isSuccess) "ROOT" else "ERROR",
                usedRoot = true
            )
        }

        val opened = openConnectivityFallback(Settings.ACTION_WIFI_SETTINGS)
        return ExecutionOutcome(
            success = opened,
            spokenReply = "Se requiere root para alternar Wi-Fi automáticamente. Abrí el panel de Wi-Fi.",
            shellCommandUsed = "su -c \"$cmd\" (fallback -> Settings.Panel.ACTION_WIFI)",
            stdout = if (opened) "Panel de Wi-Fi abierto." else "Error abriendo ajustes Wi-Fi.",
            executionMode = if (opened) "INTENT" else "ERROR",
            usedRoot = false
        )
    }

    private suspend fun wakeAndUnlock(
        rootAvailable: Boolean,
        unlockPin: String,
        previewOnly: Boolean
    ): ExecutionOutcome {
        val (w, h) = getScreenDimensions()
        val cx = w / 2
        val yStart = (h * 0.80f).toInt()
        val yEnd = (h * 0.25f).toInt()
        val sanitizedPin = unlockPin.filter { it.isLetterOrDigit() }
        val pinCmdPart = if (sanitizedPin.isNotEmpty()) " && sleep 0.3 && input text $sanitizedPin && input keyevent 66" else ""
        val displayCmd = if (sanitizedPin.isNotEmpty()) {
            "input keyevent 224 && sleep 0.4 && input swipe $cx $yStart $cx $yEnd 300 && sleep 0.3 && input text **** && input keyevent 66"
        } else {
            "input keyevent 224 && sleep 0.4 && input swipe $cx $yStart $cx $yEnd 300"
        }
        val realCmd = "input keyevent 224 && sleep 0.4 && input swipe $cx $yStart $cx $yEnd 300$pinCmdPart"

        if (previewOnly) {
            return ExecutionOutcome(
                success = true,
                spokenReply = if (sanitizedPin.isNotEmpty()) {
                    "Vista previa: encendería la pantalla, deslizaría y enviaría tu PIN."
                } else {
                    "Vista previa: encendería la pantalla y deslizaría para desbloquear."
                },
                shellCommandUsed = "su -c \"$displayCmd\"",
                stdout = "Modo vista previa activo. Resolución detectada: ${w}x${h}.",
                executionMode = "PREVIEW",
                usedRoot = false
            )
        }

        if (!rootAvailable) {
            return ExecutionOutcome(
                success = false,
                spokenReply = "Para encender y desbloquear la pantalla automáticamente necesito acceso root.",
                shellCommandUsed = "su -c \"$displayCmd\"",
                stdout = "Root no disponible en este dispositivo.",
                executionMode = "ERROR",
                usedRoot = false
            )
        }

        val res = rootExecutor.executeRootCommand(realCmd, timeoutMs = 8_000L)
        return ExecutionOutcome(
            success = res.isSuccess,
            spokenReply = if (res.isSuccess) {
                if (sanitizedPin.isNotEmpty()) "Pantalla encendida y comando de desbloqueo con PIN ejecutado."
                else "Pantalla encendida y deslizada. Configura tu PIN en Ajustes si usas bloqueo."
            } else {
                "Hubo un error al ejecutar el desbloqueo por root."
            },
            shellCommandUsed = "su -c \"$displayCmd\"",
            stdout = res.combinedOutput.ifBlank { "Exit ${res.exitCode} (${w}x${h})" },
            executionMode = if (res.isSuccess) "ROOT" else "ERROR",
            usedRoot = true
        )
    }

    private suspend fun lockScreen(rootAvailable: Boolean, previewOnly: Boolean): ExecutionOutcome {
        val cmd = "input keyevent 26"
        if (previewOnly) {
            return ExecutionOutcome(
                success = true,
                spokenReply = "Vista previa: bloquearía la pantalla.",
                shellCommandUsed = "su -c \"$cmd\"",
                stdout = "Modo vista previa activo.",
                executionMode = "PREVIEW",
                usedRoot = false
            )
        }
        if (!rootAvailable) {
            return ExecutionOutcome(
                success = false,
                spokenReply = "Necesito acceso root para bloquear la pantalla.",
                shellCommandUsed = "su -c \"$cmd\"",
                stdout = "Root no disponible.",
                executionMode = "ERROR",
                usedRoot = false
            )
        }
        val res = rootExecutor.executeRootCommand(cmd)
        return ExecutionOutcome(
            success = res.isSuccess,
            spokenReply = if (res.isSuccess) "Pantalla bloqueada." else "No pude bloquear la pantalla.",
            shellCommandUsed = "su -c \"$cmd\"",
            stdout = res.combinedOutput.ifBlank { "Exit ${res.exitCode}" },
            executionMode = if (res.isSuccess) "ROOT" else "ERROR",
            usedRoot = true
        )
    }

    private suspend fun swipeScreen(
        direction: SwipeDirection,
        rootAvailable: Boolean,
        previewOnly: Boolean
    ): ExecutionOutcome {
        val (w, h) = getScreenDimensions()
        val (x1, y1, x2, y2) = when (direction) {
            SwipeDirection.UP -> listOf(w / 2, (h * 0.78f).toInt(), w / 2, (h * 0.24f).toInt())
            SwipeDirection.DOWN -> listOf(w / 2, (h * 0.24f).toInt(), w / 2, (h * 0.78f).toInt())
            SwipeDirection.LEFT -> listOf((w * 0.84f).toInt(), h / 2, (w * 0.16f).toInt(), h / 2)
            SwipeDirection.RIGHT -> listOf((w * 0.16f).toInt(), h / 2, (w * 0.84f).toInt(), h / 2)
        }
        val cmd = "input swipe $x1 $y1 $x2 $y2 280"
        if (previewOnly) {
            return ExecutionOutcome(
                success = true,
                spokenReply = "Vista previa: deslizaría hacia ${direction.label}.",
                shellCommandUsed = "su -c \"$cmd\"",
                stdout = "Resolución ${w}x${h} (modo vista previa).",
                executionMode = "PREVIEW",
                usedRoot = false
            )
        }
        if (!rootAvailable) {
            return ExecutionOutcome(
                success = false,
                spokenReply = "Necesito root para deslizar la pantalla en otras aplicaciones.",
                shellCommandUsed = "su -c \"$cmd\"",
                stdout = "Root no disponible.",
                executionMode = "ERROR",
                usedRoot = false
            )
        }
        val res = rootExecutor.executeRootCommand(cmd)
        return ExecutionOutcome(
            success = res.isSuccess,
            spokenReply = if (res.isSuccess) "Deslizando hacia ${direction.label}." else "No se pudo simular el deslizamiento.",
            shellCommandUsed = "su -c \"$cmd\"",
            stdout = res.combinedOutput.ifBlank { "Exit ${res.exitCode} (${w}x${h})" },
            executionMode = if (res.isSuccess) "ROOT" else "ERROR",
            usedRoot = true
        )
    }

    private suspend fun pressKey(
        navKey: NavKey,
        rootAvailable: Boolean,
        previewOnly: Boolean
    ): ExecutionOutcome {
        val cmd = "input keyevent ${navKey.keyCode}"
        if (previewOnly) {
            return ExecutionOutcome(
                success = true,
                spokenReply = "Vista previa: pulsaría ${navKey.label}.",
                shellCommandUsed = "su -c \"$cmd\"",
                stdout = "Modo vista previa activo.",
                executionMode = "PREVIEW",
                usedRoot = false
            )
        }
        if (!rootAvailable) {
            return ExecutionOutcome(
                success = false,
                spokenReply = "Se requiere root para enviar teclas del sistema como ${navKey.label}.",
                shellCommandUsed = "su -c \"$cmd\"",
                stdout = "Root no disponible.",
                executionMode = "ERROR",
                usedRoot = false
            )
        }
        val res = rootExecutor.executeRootCommand(cmd)
        return ExecutionOutcome(
            success = res.isSuccess,
            spokenReply = if (res.isSuccess) "${navKey.label} ejecutado." else "Error enviando ${navKey.label}.",
            shellCommandUsed = "su -c \"$cmd\"",
            stdout = res.combinedOutput.ifBlank { "Exit ${res.exitCode}" },
            executionMode = if (res.isSuccess) "ROOT" else "ERROR",
            usedRoot = true
        )
    }

    private suspend fun callContact(
        action: JarvisAction.CallContact,
        rootAvailable: Boolean,
        preferRootDirectCall: Boolean,
        previewOnly: Boolean
    ): ExecutionOutcome {
        val resolved = if (!action.explicitNumber.isNullOrBlank()) {
            action.targetName to action.explicitNumber
        } else {
            val contact = contactResolver.findBestMatch(action.targetName)
            if (contact != null) contact.name to contact.phoneNumber else action.targetName to null
        }

        val displayName = resolved.first
        val number = resolved.second?.replace(Regex("[^+0-9]"), "").orEmpty()

        if (number.isBlank()) {
            return ExecutionOutcome(
                success = false,
                spokenReply = "No encontré el número de $displayName. Otorga permiso de contactos o dicta el número.",
                shellCommandUsed = "ContactResolver.findBestMatch(\"${action.targetName}\")",
                stdout = "Sin coincidencia o falta permiso READ_CONTACTS.",
                executionMode = "ERROR",
                usedRoot = false
            )
        }

        val rootCmd = "am start -a android.intent.action.CALL -d tel:$number"
        if (previewOnly) {
            return ExecutionOutcome(
                success = true,
                spokenReply = "Vista previa: llamaría a $displayName ($number).",
                shellCommandUsed = if (rootAvailable && preferRootDirectCall) "su -c \"$rootCmd\"" else "Intent(ACTION_DIAL, tel:$number)",
                stdout = "Modo vista previa activo.",
                executionMode = "PREVIEW",
                usedRoot = false
            )
        }

        if (rootAvailable && preferRootDirectCall) {
            val res = rootExecutor.executeRootCommand(rootCmd)
            if (res.isSuccess) {
                return ExecutionOutcome(
                    success = true,
                    spokenReply = "Llamando a $displayName.",
                    shellCommandUsed = "su -c \"$rootCmd\"",
                    stdout = res.combinedOutput.ifBlank { "Llamada iniciada por root." },
                    executionMode = "ROOT",
                    usedRoot = true
                )
            }
        }

        val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(dialIntent)
            ExecutionOutcome(
                success = true,
                spokenReply = "Marcando a $displayName en el teléfono.",
                shellCommandUsed = "Intent(ACTION_DIAL, tel:$number)",
                stdout = "Marcador abierto con número $number.",
                executionMode = "INTENT",
                usedRoot = false
            )
        }.getOrElse {
            ExecutionOutcome(
                success = false,
                spokenReply = "No pude abrir el marcador telefónico.",
                shellCommandUsed = rootCmd,
                stdout = it.localizedMessage ?: "Error al iniciar ACTION_DIAL",
                executionMode = "ERROR",
                usedRoot = false
            )
        }
    }

    private suspend fun sendMessage(
        action: JarvisAction.SendMessage,
        rootAvailable: Boolean,
        previewOnly: Boolean
    ): ExecutionOutcome {
        val resolved = if (!action.explicitNumber.isNullOrBlank()) {
            action.targetName to action.explicitNumber
        } else {
            val contact = contactResolver.findBestMatch(action.targetName)
            if (contact != null) contact.name to contact.phoneNumber else action.targetName to null
        }
        val displayName = resolved.first
        val number = resolved.second?.replace(Regex("[^+0-9]"), "").orEmpty()
        val encodedText = URLEncoder.encode(action.messageBody, "UTF-8")

        val cmdPreview = when (action.channel) {
            MessageChannel.WHATSAPP -> "am start -a android.intent.action.VIEW -d \"https://api.whatsapp.com/send?phone=$number&text=...\""
            MessageChannel.SMS -> "Intent(ACTION_SENDTO, smsto:$number, sms_body=...)"
        }

        if (previewOnly) {
            return ExecutionOutcome(
                success = true,
                spokenReply = "Vista previa: enviaría por ${action.channel.label} a $displayName: ${action.messageBody}",
                shellCommandUsed = cmdPreview,
                stdout = "Modo vista previa activo.",
                executionMode = "PREVIEW",
                usedRoot = false
            )
        }

        return when (action.channel) {
            MessageChannel.WHATSAPP -> {
                val url = if (number.isNotBlank()) {
                    val waNumber = number.removePrefix("+")
                    "https://api.whatsapp.com/send?phone=$waNumber&text=$encodedText"
                } else {
                    "https://api.whatsapp.com/send?text=$encodedText"
                }
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    if (context.packageManager.getLaunchIntentForPackage("com.whatsapp") != null) {
                        setPackage("com.whatsapp")
                    }
                }
                runCatching {
                    context.startActivity(intent)
                    ExecutionOutcome(
                        success = true,
                        spokenReply = if (number.isNotBlank()) {
                            "Preparando mensaje de WhatsApp para $displayName."
                        } else {
                            "Abriendo WhatsApp con tu mensaje listo para elegir contacto."
                        },
                        shellCommandUsed = "Intent(VIEW, $url)",
                        stdout = "WhatsApp abierto con borrador listo.",
                        executionMode = "INTENT",
                        usedRoot = false
                    )
                }.getOrElse {
                    if (rootAvailable) {
                        val res = rootExecutor.executeRootCommand("am start -a android.intent.action.VIEW -d \"$url\"")
                        ExecutionOutcome(
                            success = res.isSuccess,
                            spokenReply = if (res.isSuccess) "Abriendo WhatsApp mediante root." else "No pude abrir WhatsApp.",
                            shellCommandUsed = "su -c \"am start -d $url\"",
                            stdout = res.combinedOutput,
                            executionMode = if (res.isSuccess) "ROOT" else "ERROR",
                            usedRoot = true
                        )
                    } else {
                        ExecutionOutcome(
                            success = false,
                            spokenReply = "No se encontró WhatsApp instalado en el dispositivo.",
                            shellCommandUsed = cmdPreview,
                            stdout = it.localizedMessage ?: "Error abriendo WhatsApp",
                            executionMode = "ERROR",
                            usedRoot = false
                        )
                    }
                }
            }
            MessageChannel.SMS -> {
                val smsUri = Uri.parse("smsto:${number}")
                val intent = Intent(Intent.ACTION_SENDTO, smsUri).apply {
                    putExtra("sms_body", action.messageBody)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                runCatching {
                    context.startActivity(intent)
                    ExecutionOutcome(
                        success = true,
                        spokenReply = if (number.isNotBlank()) {
                            "Preparando SMS para $displayName."
                        } else {
                            "Abriendo la app de mensajes con tu texto."
                        },
                        shellCommandUsed = "Intent(ACTION_SENDTO, smsto:$number)",
                        stdout = "Borrador SMS listo para confirmar.",
                        executionMode = "INTENT",
                        usedRoot = false
                    )
                }.getOrElse {
                    ExecutionOutcome(
                        success = false,
                        spokenReply = "No pude abrir la aplicación de mensajes.",
                        shellCommandUsed = cmdPreview,
                        stdout = it.localizedMessage ?: "Error abriendo SMS",
                        executionMode = "ERROR",
                        usedRoot = false
                    )
                }
            }
        }
    }

    private suspend fun runCustomShell(
        action: JarvisAction.CustomShell,
        rootAvailable: Boolean,
        previewOnly: Boolean
    ): ExecutionOutcome {
        if (previewOnly) {
            return ExecutionOutcome(
                success = true,
                spokenReply = "Vista previa: ejecutaría la macro ${action.label}.",
                shellCommandUsed = "su -c \"${action.shellCommand}\"",
                stdout = "Modo vista previa activo.",
                executionMode = "PREVIEW",
                usedRoot = false
            )
        }
        if (!rootAvailable) {
            return ExecutionOutcome(
                success = false,
                spokenReply = "La macro ${action.label} requiere permisos root.",
                shellCommandUsed = "su -c \"${action.shellCommand}\"",
                stdout = "Root no disponible.",
                executionMode = "ERROR",
                usedRoot = false
            )
        }
        val res = rootExecutor.executeRootCommand(action.shellCommand, timeoutMs = 10_000L)
        return ExecutionOutcome(
            success = res.isSuccess,
            spokenReply = if (res.isSuccess) "Macro ${action.label} completada." else "Error ejecutando ${action.label}.",
            shellCommandUsed = "su -c \"${action.shellCommand}\"",
            stdout = res.combinedOutput.ifBlank { "Exit ${res.exitCode} (${res.durationMs}ms)" },
            executionMode = if (res.isSuccess) "ROOT" else "ERROR",
            usedRoot = true
        )
    }

    private fun openConnectivityFallback(fallbackAction: String): Boolean {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val panelAction = if (fallbackAction == Settings.ACTION_WIFI_SETTINGS) {
                Settings.Panel.ACTION_WIFI
            } else {
                Settings.Panel.ACTION_INTERNET_CONNECTIVITY
            }
            Intent(panelAction).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } else {
            Intent(fallbackAction).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrElse {
            runCatching {
                context.startActivity(Intent(fallbackAction).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                true
            }.getOrDefault(false)
        }
    }

    @Suppress("DEPRECATION")
    private fun getScreenDimensions(): Pair<Int, Int> {
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && wm != null) {
            val bounds = wm.currentWindowMetrics.bounds
            bounds.width().coerceAtLeast(720) to bounds.height().coerceAtLeast(1280)
        } else {
            val metrics = DisplayMetrics()
            wm?.defaultDisplay?.getRealMetrics(metrics)
            val w = metrics.widthPixels.takeIf { it > 0 } ?: 1080
            val h = metrics.heightPixels.takeIf { it > 0 } ?: 2400
            w to h
        }
    }

    suspend fun runDiagnostics(rootAvailable: Boolean): String {
        val model = "${Build.MANUFACTURER} ${Build.MODEL}"
        val androidVer = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
        val (w, h) = getScreenDimensions()
        val extra = if (rootAvailable) {
            rootExecutor.executeRootCommand("id; su -v 2>/dev/null; getprop ro.build.display.id").combinedOutput
        } else {
            rootExecutor.executeLocalShell("id; getprop ro.build.display.id").combinedOutput
        }
        return buildString {
            appendLine("Dispositivo: $model")
            appendLine("Sistema: $androidVer")
            appendLine("Pantalla: ${w}x${h}")
            appendLine("Root activo: ${if (rootAvailable) "Sí (uid=0)" else "No"}")
            if (extra.isNotBlank()) {
                appendLine("---")
                append(extra)
            }
        }
    }
}
