package com.example.ui

import android.app.Application
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.ai.AiCommandInterpreter
import com.example.core.ai.LocalJarvisInterpreter
import com.example.core.contacts.ContactResolver
import com.example.core.contacts.ResolvedContact
import com.example.core.root.ExecutionOutcome
import com.example.core.root.JarvisAction
import com.example.core.root.MessageChannel
import com.example.core.root.NavKey
import com.example.core.root.RootShellExecutor
import com.example.core.root.RootStatus
import com.example.core.root.SwipeDirection
import com.example.core.root.SystemActionExecutor
import com.example.core.voice.JarvisTtsManager
import com.example.core.voice.VoiceInputManager
import com.example.core.voice.VoiceState
import com.example.data.local.CommandHistoryEntity
import com.example.data.local.JarvisDatabase
import com.example.data.local.JarvisRepository
import com.example.data.local.MacroEntity
import com.example.data.local.UserPreferences
import com.example.data.local.UserPreferencesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LastExecutionCard(
    val transcript: String,
    val outcome: ExecutionOutcome,
    val category: String,
    val timestamp: Long = System.currentTimeMillis()
)

class JarvisViewModel(application: Application) : AndroidViewModel(application) {

    private val rootExecutor = RootShellExecutor()
    val contactResolver = ContactResolver(application)
    private val actionExecutor = SystemActionExecutor(application, rootExecutor, contactResolver)
    private val interpreter: AiCommandInterpreter = LocalJarvisInterpreter()
    private val ttsManager = JarvisTtsManager(application)
    private val repository = JarvisRepository(
        dao = JarvisDatabase.getInstance(application).jarvisDao(),
        preferences = UserPreferencesRepository(application)
    )

    private val voiceManager = VoiceInputManager(application) { transcript ->
        processTranscript(transcript)
    }

    val voiceState: StateFlow<VoiceState> = voiceManager.voiceState

    val preferences: StateFlow<UserPreferences> = repository.preferences.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserPreferences())

    val history: StateFlow<List<CommandHistoryEntity>> = repository.history
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val macros: StateFlow<List<MacroEntity>> = repository.macros
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _rootStatus = MutableStateFlow(RootStatus(isChecking = true))
    val rootStatus: StateFlow<RootStatus> = _rootStatus.asStateFlow()

    private val _lastExecution = MutableStateFlow<LastExecutionCard?>(null)
    val lastExecution: StateFlow<LastExecutionCard?> = _lastExecution.asStateFlow()

    private val _isExecuting = MutableStateFlow(false)
    val isExecuting: StateFlow<Boolean> = _isExecuting.asStateFlow()

    private val _diagnosticsOutput = MutableStateFlow<String?>(null)
    val diagnosticsOutput: StateFlow<String?> = _diagnosticsOutput.asStateFlow()

    private val _contacts = MutableStateFlow<List<ResolvedContact>>(emptyList())
    val contacts: StateFlow<List<ResolvedContact>> = _contacts.asStateFlow()

    init {
        viewModelScope.launch {
            repository.seedDefaultMacrosIfEmpty()
        }
        refreshRootStatus()
        refreshContacts()
    }

    fun refreshRootStatus() {
        viewModelScope.launch {
            _rootStatus.value = _rootStatus.value.copy(isChecking = true)
            _rootStatus.value = rootExecutor.checkRootAccess()
        }
    }

    fun refreshContacts() {
        viewModelScope.launch {
            _contacts.value = contactResolver.listContacts()
        }
    }

    fun runDiagnostics() {
        viewModelScope.launch {
            _diagnosticsOutput.value = "Ejecutando diagnóstico del sistema…"
            val output = actionExecutor.runDiagnostics(_rootStatus.value.isRooted)
            _diagnosticsOutput.value = output
        }
    }

    fun toggleVoiceListening() {
        if (voiceState.value is VoiceState.Listening) {
            voiceManager.stopListening()
        } else {
            triggerHaptic()
            ttsManager.stop()
            voiceManager.startListening()
        }
    }

    fun resetVoiceError() {
        voiceManager.resetError()
    }

    fun processTranscript(rawText: String) {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return
        triggerHaptic()
        viewModelScope.launch {
            _isExecuting.value = true
            val prefs = preferences.value
            val interpretation = interpreter.interpret(
                rawTranscript = trimmed,
                knownApps = actionExecutor.knownApps,
                macros = macros.value,
                preferredMessageChannel = prefs.preferredMessageChannel,
                requireWakeWord = prefs.requireWakeWord
            )
            executeActionInternal(
                transcript = trimmed,
                action = interpretation.action
            )
            _isExecuting.value = false
        }
    }

    fun executeDirectAction(transcriptLabel: String, action: JarvisAction) {
        triggerHaptic()
        viewModelScope.launch {
            _isExecuting.value = true
            executeActionInternal(transcriptLabel, action)
            _isExecuting.value = false
        }
    }

    fun triggerSwipe(direction: SwipeDirection) {
        executeDirectAction("Deslizar ${direction.label}", JarvisAction.SwipeScreen(direction))
    }

    fun triggerNavKey(navKey: NavKey) {
        executeDirectAction(navKey.label, JarvisAction.PressKey(navKey))
    }

    fun runMacro(macro: MacroEntity) {
        executeDirectAction(macro.title, JarvisAction.CustomShell(macro.title, macro.shellCommand))
    }

    fun addMacro(title: String, trigger: String, command: String, description: String) {
        if (title.isBlank() || trigger.isBlank() || command.isBlank()) return
        viewModelScope.launch {
            repository.saveMacro(
                MacroEntity(
                    title = title.trim(),
                    triggerPhrase = trigger.trim(),
                    shellCommand = command.trim(),
                    description = description.trim().ifBlank { "Comando root personalizado" }
                )
            )
        }
    }

    fun deleteMacro(macro: MacroEntity) {
        viewModelScope.launch { repository.deleteMacro(macro) }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch { repository.deleteHistory(id) }
    }

    fun clearAllHistory() {
        viewModelScope.launch { repository.clearHistory() }
    }

    fun setTtsEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.preferences.setTtsEnabled(enabled) }
    }

    fun setRequireWakeWord(required: Boolean) {
        viewModelScope.launch { repository.preferences.setRequireWakeWord(required) }
    }

    fun setUnlockPin(pin: String) {
        viewModelScope.launch { repository.preferences.setUnlockPin(pin) }
    }

    fun setPreferRootDirectCall(enabled: Boolean) {
        viewModelScope.launch { repository.preferences.setPreferRootDirectCall(enabled) }
    }

    fun setPreferredMessageChannel(channel: MessageChannel) {
        viewModelScope.launch { repository.preferences.setPreferredMessageChannel(channel) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.preferences.setHapticsEnabled(enabled) }
    }

    fun setPreviewModeOnly(enabled: Boolean) {
        viewModelScope.launch { repository.preferences.setPreviewModeOnly(enabled) }
    }

    private suspend fun executeActionInternal(transcript: String, action: JarvisAction) {
        val prefs = preferences.value
        val outcome = actionExecutor.execute(
            action = action,
            rootAvailable = _rootStatus.value.isRooted,
            unlockPin = prefs.unlockPin,
            preferRootDirectCall = prefs.preferRootDirectCall,
            previewOnly = prefs.previewModeOnly
        )

        _lastExecution.value = LastExecutionCard(
            transcript = transcript,
            outcome = outcome,
            category = action.category
        )

        repository.recordCommand(
            CommandHistoryEntity(
                transcript = transcript,
                actionCategory = action.category,
                shellCommand = outcome.shellCommandUsed,
                responseMessage = outcome.spokenReply,
                stdout = outcome.stdout,
                executionMode = outcome.executionMode,
                success = outcome.success
            )
        )

        if (prefs.ttsEnabled) {
            ttsManager.speak(outcome.spokenReply)
        }
    }

    private fun triggerHaptic() {
        if (!preferences.value.hapticsEnabled) return
        val app = getApplication<Application>()
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                app.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                app.getSystemService(Vibrator::class.java)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(28L, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(28L)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        voiceManager.release()
        ttsManager.release()
    }
}
