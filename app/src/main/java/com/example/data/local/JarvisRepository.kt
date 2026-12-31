package com.example.data.local

import kotlinx.coroutines.flow.Flow

class JarvisRepository(
    private val dao: JarvisDao,
    val preferences: UserPreferencesRepository
) {
    val history: Flow<List<CommandHistoryEntity>> = dao.observeHistory()
    val macros: Flow<List<MacroEntity>> = dao.observeMacros()

    suspend fun seedDefaultMacrosIfEmpty() {
        if (dao.macroCount() == 0) {
            dao.insertMacros(
                listOf(
                    MacroEntity(
                        title = "Modo Ahorro",
                        triggerPhrase = "modo ahorro",
                        shellCommand = "svc data disable && svc bluetooth disable && svc wifi disable",
                        description = "Apaga datos móviles, Bluetooth y Wi-Fi"
                    ),
                    MacroEntity(
                        title = "Modo Conectado",
                        triggerPhrase = "modo conectado",
                        shellCommand = "svc data enable && svc bluetooth enable && svc wifi enable",
                        description = "Enciende datos móviles, Bluetooth y Wi-Fi"
                    ),
                    MacroEntity(
                        title = "Info Batería",
                        triggerPhrase = "estado de bateria",
                        shellCommand = "dumpsys battery | grep -E 'level|temperature|powered'",
                        description = "Consulta nivel, temperatura y carga por root"
                    ),
                    MacroEntity(
                        title = "Reiniciar UI Sistema",
                        triggerPhrase = "reinicia interfaz",
                        shellCommand = "pkill -f com.android.systemui",
                        description = "Reinicia SystemUI con privilegios root"
                    )
                )
            )
        }
    }

    suspend fun recordCommand(entry: CommandHistoryEntity) = dao.insertHistory(entry)

    suspend fun deleteHistory(id: Long) = dao.deleteHistoryById(id)

    suspend fun clearHistory() = dao.clearHistory()

    suspend fun saveMacro(macro: MacroEntity) = dao.insertMacro(macro)

    suspend fun deleteMacro(macro: MacroEntity) = dao.deleteMacro(macro)
}
