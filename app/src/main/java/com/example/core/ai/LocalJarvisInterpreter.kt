package com.example.core.ai

import com.example.core.root.JarvisAction
import com.example.core.root.MessageChannel
import com.example.core.root.NavKey
import com.example.core.root.SwipeDirection
import com.example.data.local.MacroEntity
import java.text.Normalizer

class LocalJarvisInterpreter : AiCommandInterpreter {

    override suspend fun interpret(
        rawTranscript: String,
        knownApps: Map<String, Pair<String, String>>,
        macros: List<MacroEntity>,
        preferredMessageChannel: MessageChannel,
        requireWakeWord: Boolean
    ): JarvisInterpretation {
        val originalTrimmed = rawTranscript.trim()
        val normalizedFull = normalize(originalTrimmed)

        val hasWakeWord = normalizedFull.startsWith("jarvis") ||
            normalizedFull.startsWith("oye jarvis") ||
            normalizedFull.startsWith("hey jarvis") ||
            normalizedFull.startsWith("ok jarvis")

        if (requireWakeWord && !hasWakeWord) {
            return JarvisInterpretation(
                action = JarvisAction.SpeakOnly(
                    "Di \"Jarvis\" antes de la orden para ejecutarla, o desactiva la palabra clave en Ajustes."
                ),
                normalizedCommand = normalizedFull
            )
        }

        val cleanedOriginal = originalTrimmed
            .replace(Regex("^(oye|hey|ok)?\\s*jarvis[,:.\\s]*", RegexOption.IGNORE_CASE), "")
            .trim()
        val text = normalize(cleanedOriginal)

        if (text.isBlank()) {
            return JarvisInterpretation(
                action = JarvisAction.SpeakOnly("Dime, ¿qué orden root quieres que ejecute?"),
                normalizedCommand = ""
            )
        }

        // 1. Custom user macros
        macros.firstOrNull { macro ->
            val trigger = normalize(macro.triggerPhrase)
            trigger.isNotBlank() && (text == trigger || text.contains(trigger))
        }?.let { matchedMacro ->
            return JarvisInterpretation(
                action = JarvisAction.CustomShell(matchedMacro.title, matchedMacro.shellCommand),
                normalizedCommand = text
            )
        }

        // 2. Wake and unlock / lock screen
        if (containsAny(text, "desbloquea", "desbloquear", "enciende el telefono", "enciende la pantalla", "prende la pantalla", "despierta la pantalla", "wake up", "unlock")) {
            return JarvisInterpretation(JarvisAction.WakeAndUnlock, text)
        }
        if (containsAny(text, "bloquea el telefono", "bloquea la pantalla", "apaga la pantalla", "bloquear pantalla", "suspende", "lock screen")) {
            return JarvisInterpretation(JarvisAction.LockScreen, text)
        }

        // 3. Mobile Data
        if (containsAny(text, "datos moviles", "datos", "internet movil", "red movil", "mobile data")) {
            val enable = parseToggleIntent(text)
            if (enable != null) {
                return JarvisInterpretation(JarvisAction.ToggleMobileData(enable), text)
            }
        }

        // 4. Bluetooth
        if (containsAny(text, "bluetooth", "blutu", "blutut")) {
            val enable = parseToggleIntent(text)
            if (enable != null) {
                return JarvisInterpretation(JarvisAction.ToggleBluetooth(enable), text)
            }
        }

        // 5. Wi-Fi
        if (containsAny(text, "wifi", "wi-fi", "wi fi")) {
            val enable = parseToggleIntent(text)
            if (enable != null) {
                return JarvisInterpretation(JarvisAction.ToggleWifi(enable), text)
            }
        }

        // 6. Swipe gestures
        if (containsAny(text, "desliza", "deslizar", "baja la pantalla", "sube la pantalla", "scroll", "swipe")) {
            val direction = when {
                containsAny(text, "arriba", "up", "sube la pantalla") -> SwipeDirection.UP
                containsAny(text, "abajo", "down", "baja la pantalla") -> SwipeDirection.DOWN
                containsAny(text, "izquierda", "left") -> SwipeDirection.LEFT
                containsAny(text, "derecha", "right") -> SwipeDirection.RIGHT
                else -> SwipeDirection.UP
            }
            return JarvisInterpretation(JarvisAction.SwipeScreen(direction), text)
        }

        // 7. System navigation / volume keys
        if (containsAny(text, "sube el volumen", "subir volumen", "mas volumen", "volume up")) {
            return JarvisInterpretation(JarvisAction.PressKey(NavKey.VOLUME_UP), text)
        }
        if (containsAny(text, "baja el volumen", "bajar volumen", "menos volumen", "volume down")) {
            return JarvisInterpretation(JarvisAction.PressKey(NavKey.VOLUME_DOWN), text)
        }
        if (containsAny(text, "silencia", "silenciar", "mute")) {
            return JarvisInterpretation(JarvisAction.PressKey(NavKey.VOLUME_MUTE), text)
        }
        if (containsAny(text, "ve al inicio", "pantalla de inicio", "ir a inicio", "inicio", "home")) {
            return JarvisInterpretation(JarvisAction.PressKey(NavKey.HOME), text)
        }
        if (containsAny(text, "atras", "volver", "regresa", "go back")) {
            return JarvisInterpretation(JarvisAction.PressKey(NavKey.BACK), text)
        }
        if (containsAny(text, "recientes", "apps recientes", "multitarea")) {
            return JarvisInterpretation(JarvisAction.PressKey(NavKey.RECENTS), text)
        }

        // 8. Calls: "llama a mamá", "llamar a +52..."
        val callMatch = Regex("^(?:llama|llamar|marc[ae]|marcar|haz una llamada)\\s+(?:a|al)?\\s*(.+)$")
            .find(text)
        if (callMatch != null) {
            val targetRaw = callMatch.groupValues[1].trim()
            val phoneOnly = targetRaw.filter { it.isDigit() || it == '+' }
            val explicitNumber = if (phoneOnly.length >= 6) phoneOnly else null
            return JarvisInterpretation(
                action = JarvisAction.CallContact(
                    targetName = targetRaw.replaceFirstChar { it.uppercase() },
                    explicitNumber = explicitNumber
                ),
                normalizedCommand = text
            )
        }

        // 9. Send Message: "manda un mensaje a Carlos diciendo hola", "envia whatsapp a Ana que voy tarde"
        if (containsAny(text, "manda un mensaje", "mandale un mensaje", "mandar mensaje", "envia un mensaje", "enviar mensaje", "envia un whatsapp", "manda un whatsapp", "escribele a", "send message", "mensaje a")) {
            val channel = when {
                containsAny(text, "sms", "texto") -> MessageChannel.SMS
                containsAny(text, "whatsapp", "wasap", "guatsap") -> MessageChannel.WHATSAPP
                else -> preferredMessageChannel
            }

            val parsed = extractMessageRecipientAndBody(cleanedOriginal)
            val phoneOnly = parsed.first.filter { it.isDigit() || it == '+' }
            return JarvisInterpretation(
                action = JarvisAction.SendMessage(
                    targetName = parsed.first.ifBlank { "Contacto" },
                    explicitNumber = if (phoneOnly.length >= 6) phoneOnly else null,
                    messageBody = parsed.second.ifBlank { "Hola" },
                    channel = channel
                ),
                normalizedCommand = text
            )
        }

        // 10. Open App: "abre WhatsApp", "inicia YouTube"
        if (containsAny(text, "abre ", "abrir ", "inicia ", "ejecuta ", "open ", "launch ")) {
            val matchedApp = knownApps.entries.firstOrNull { (keyword, _) ->
                text.contains(keyword)
            }
            if (matchedApp != null) {
                return JarvisInterpretation(
                    action = JarvisAction.OpenApp(matchedApp.value.first, matchedApp.value.second),
                    normalizedCommand = text
                )
            }
        }

        // Direct app name match fallback ("whatsapp", "spotify")
        knownApps.entries.firstOrNull { (keyword, _) -> text == keyword }?.let { matchedApp ->
            return JarvisInterpretation(
                action = JarvisAction.OpenApp(matchedApp.value.first, matchedApp.value.second),
                normalizedCommand = text
            )
        }

        // 11. Open-ended query placeholder (Firebase AI Logic declined)
        return JarvisInterpretation(
            action = JarvisAction.SpeakOnly(
                message = "Respuesta local de ejemplo: no reconocí \"$cleanedOriginal\" como comando directo. Prueba órdenes como \"abre WhatsApp\", \"apaga los datos móviles\", \"enciende Bluetooth\", \"desliza arriba\", \"llama a…\" o \"manda un mensaje\". Para conversación libre con Gemini, habilita Firebase AI Logic.",
                requiresCloudAiNote = true
            ),
            normalizedCommand = text,
            requiresCloudAi = true
        )
    }

    private fun extractMessageRecipientAndBody(raw: String): Pair<String, String> {
        val afterPrefix = raw.replace(
            Regex("^.*?(?:mensaje|whatsapp|wasap|sms|escribele)\\s*(?:por\\s+whatsapp|por\\s+sms|de\\s+texto)?\\s*(?:a|para)\\s+", RegexOption.IGNORE_CASE),
            ""
        ).trim()

        val separators = listOf(" diciendo ", " que diga ", " con el texto ", " texto ", ":")
        for (sep in separators) {
            val idx = afterPrefix.lowercase().indexOf(sep)
            if (idx > 0) {
                val recipient = afterPrefix.substring(0, idx).trim()
                val body = afterPrefix.substring(idx + sep.length).trim()
                return recipient to body
            }
        }
        val words = afterPrefix.split(" ").filter { it.isNotBlank() }
        return if (words.size >= 2) {
            words.first() to words.drop(1).joinToString(" ")
        } else {
            afterPrefix to "Hola"
        }
    }

    private fun parseToggleIntent(text: String): Boolean? = when {
        containsAny(text, "apaga", "apagar", "desactiva", "desactivar", "quita", "quitar", "cierra", "disable", "off", "turn off") -> false
        containsAny(text, "enciende", "encender", "prende", "prender", "activa", "activar", "pon", "enable", "on", "turn on") -> true
        else -> true
    }

    private fun containsAny(text: String, vararg phrases: String): Boolean =
        phrases.any { text.contains(it) }

    private fun normalize(value: String): String =
        Normalizer.normalize(value.lowercase().trim(), Normalizer.Form.NFD)
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .replace(Regex("[^a-z0-9+:\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
}
