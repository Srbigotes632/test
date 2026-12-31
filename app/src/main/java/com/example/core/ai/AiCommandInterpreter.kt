package com.example.core.ai

import com.example.core.root.JarvisAction
import com.example.core.root.MessageChannel
import com.example.data.local.MacroEntity

data class JarvisInterpretation(
    val action: JarvisAction,
    val normalizedCommand: String,
    val requiresCloudAi: Boolean = false
)

/**
 * Abstraction for command interpretation.
 * Currently backed by [LocalJarvisInterpreter] because Firebase AI Logic was not enabled.
 * Can be swapped to a Gemini-backed Firebase AI Logic implementation when Firebase is configured.
 */
interface AiCommandInterpreter {
    suspend fun interpret(
        rawTranscript: String,
        knownApps: Map<String, Pair<String, String>>,
        macros: List<MacroEntity>,
        preferredMessageChannel: MessageChannel,
        requireWakeWord: Boolean
    ): JarvisInterpretation
}
