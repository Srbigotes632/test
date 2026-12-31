package com.example.core.root

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File

data class RootStatus(
    val isRooted: Boolean = false,
    val suPath: String? = null,
    val suVersion: String? = null,
    val uidLine: String? = null,
    val managerLabel: String = "Sin acceso root",
    val isChecking: Boolean = false,
    val diagnosticError: String? = null
)

data class ShellResult(
    val command: String,
    val exitCode: Int,
    val stdout: String,
    val stderr: String,
    val durationMs: Long,
    val executedWithRoot: Boolean
) {
    val isSuccess: Boolean get() = exitCode == 0
    val combinedOutput: String
        get() = listOf(stdout.trim(), stderr.trim())
            .filter { it.isNotEmpty() }
            .joinToString("\n")
}

class RootShellExecutor {

    private val commonSuPaths = listOf(
        "/system/bin/su",
        "/system/xbin/su",
        "/sbin/su",
        "/su/bin/su",
        "/vendor/bin/su",
        "/data/local/su",
        "/data/local/bin/su",
        "/data/local/xbin/su"
    )

    suspend fun checkRootAccess(timeoutMs: Long = 5_000L): RootStatus = withContext(Dispatchers.IO) {
        val detectedPath = commonSuPaths.firstOrNull { File(it).exists() }
        val result = executeRootCommand("id && su -v 2>/dev/null || true", timeoutMs)
        val output = result.combinedOutput
        val hasUidZero = output.contains("uid=0")
        val lines = output.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val uidLine = lines.firstOrNull { it.contains("uid=") }
        val versionLine = lines.firstOrNull { !it.contains("uid=") && it.isNotBlank() }

        val manager = when {
            !hasUidZero -> if (detectedPath != null) "Binario su encontrado (permiso denegado)" else "Sin binario su detectado"
            versionLine?.contains("magisk", ignoreCase = true) == true -> "Magisk Root"
            versionLine?.contains("ksu", ignoreCase = true) == true ||
                versionLine?.contains("kernelsu", ignoreCase = true) == true -> "KernelSU"
            versionLine?.contains("apatch", ignoreCase = true) == true -> "APatch"
            else -> "Root (su)"
        }

        RootStatus(
            isRooted = hasUidZero,
            suPath = detectedPath ?: if (hasUidZero) "su (PATH)" else null,
            suVersion = versionLine,
            uidLine = uidLine,
            managerLabel = manager,
            isChecking = false,
            diagnosticError = if (!hasUidZero && result.stderr.isNotBlank()) result.stderr.trim() else null
        )
    }

    suspend fun executeRootCommand(
        command: String,
        timeoutMs: Long = 6_000L
    ): ShellResult = withContext(Dispatchers.IO) {
        val start = System.currentTimeMillis()
        try {
            val result = withTimeoutOrNull(timeoutMs) {
                val process = ProcessBuilder("su", "-c", command)
                    .redirectErrorStream(false)
                    .start()

                val stdout = process.inputStream.bufferedReader().use { it.readText() }
                val stderr = process.errorStream.bufferedReader().use { it.readText() }
                val exit = process.waitFor()
                ShellResult(
                    command = command,
                    exitCode = exit,
                    stdout = stdout.trim(),
                    stderr = stderr.trim(),
                    durationMs = System.currentTimeMillis() - start,
                    executedWithRoot = true
                )
            }
            result ?: ShellResult(
                command = command,
                exitCode = -1,
                stdout = "",
                stderr = "Tiempo de espera agotado al ejecutar comando su (${timeoutMs} ms).",
                durationMs = System.currentTimeMillis() - start,
                executedWithRoot = true
            )
        } catch (e: Exception) {
            ShellResult(
                command = command,
                exitCode = -2,
                stdout = "",
                stderr = e.localizedMessage ?: "No se pudo invocar el binario su.",
                durationMs = System.currentTimeMillis() - start,
                executedWithRoot = false
            )
        }
    }

    suspend fun executeLocalShell(
        command: String,
        timeoutMs: Long = 3_000L
    ): ShellResult = withContext(Dispatchers.IO) {
        val start = System.currentTimeMillis()
        try {
            val result = withTimeoutOrNull(timeoutMs) {
                val process = ProcessBuilder("sh", "-c", command)
                    .redirectErrorStream(false)
                    .start()
                val stdout = process.inputStream.bufferedReader().use { it.readText() }
                val stderr = process.errorStream.bufferedReader().use { it.readText() }
                val exit = process.waitFor()
                ShellResult(
                    command = command,
                    exitCode = exit,
                    stdout = stdout.trim(),
                    stderr = stderr.trim(),
                    durationMs = System.currentTimeMillis() - start,
                    executedWithRoot = false
                )
            }
            result ?: ShellResult(
                command = command,
                exitCode = -1,
                stdout = "",
                stderr = "Tiempo agotado.",
                durationMs = System.currentTimeMillis() - start,
                executedWithRoot = false
            )
        } catch (e: Exception) {
            ShellResult(
                command = command,
                exitCode = -2,
                stdout = "",
                stderr = e.localizedMessage ?: "Error en shell local.",
                durationMs = System.currentTimeMillis() - start,
                executedWithRoot = false
            )
        }
    }
}
