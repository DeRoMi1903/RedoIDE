package com.deromi.redoide.console

import android.content.Context
import com.deromi.redoide.data.LanguageSpec
import com.deromi.redoide.data.ProjectFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

data class ConsoleLine(
    val text: String,
    val isError: Boolean = false,
    val isSystem: Boolean = false
)

class ConsoleEngine(context: Context) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()
    private val workspaceDir = File(context.filesDir, "workspace")
    val pipManager = PyPiPackageManager(context)

    suspend fun executeCommand(
        rawCommand: String,
        activeFile: ProjectFile?,
        onOutput: (ConsoleLine) -> Unit
    ) {
        val cmd = rawCommand.trim()
        if (cmd.isEmpty()) return

        onOutput(ConsoleLine("$ $cmd", isSystem = true))

        val parts = cmd.split(Regex("\\s+"))
        when (parts[0].lowercase()) {
            "help" -> {
                onOutput(
                    ConsoleLine(
                        """
                        Доступные команды RedoIDE Console:
                          pip install <pkg>   — установить любую библиотеку Python с PyPI
                          pip list            — список установленных библиотек
                          pip uninstall <pkg> — удалить библиотеку
                          run                 — запустить текущий открытый файл
                          python <file>       — запустить Python файл
                          ls                  — список файлов в workspace
                          cat <file>          — показать содержимое файла
                          clear               — очистить консоль
                        """.trimIndent(),
                        isSystem = true
                    )
                )
            }

            "ls" -> {
                val files = workspaceDir.listFiles()?.map { it.name }?.sorted() ?: emptyList()
                onOutput(ConsoleLine(if (files.isEmpty()) "(empty)" else files.joinToString("  ")))
            }

            "cat" -> {
                val target = parts.getOrNull(1)
                if (target == null) {
                    onOutput(ConsoleLine("Usage: cat <filename>", isError = true))
                } else {
                    val file = File(workspaceDir, target)
                    if (file.exists()) {
                        onOutput(ConsoleLine(file.readText()))
                    } else {
                        onOutput(ConsoleLine("File not found: $target", isError = true))
                    }
                }
            }

            "pip" -> handlePip(parts.drop(1), onOutput)

            "run" -> {
                if (activeFile == null) {
                    onOutput(ConsoleLine("Нет открытого файла для запуска.", isError = true))
                } else {
                    runCode(activeFile.language, activeFile.content, activeFile.name, onOutput)
                }
            }

            "python", "python3" -> {
                val targetName = parts.getOrNull(1)
                if (targetName != null) {
                    val file = File(workspaceDir, targetName)
                    if (file.exists()) {
                        runCode(LanguageSpec.PYTHON, file.readText(), file.name, onOutput)
                    } else {
                        onOutput(ConsoleLine("python: can't open file '$targetName'", isError = true))
                    }
                } else if (activeFile?.language == LanguageSpec.PYTHON) {
                    runCode(LanguageSpec.PYTHON, activeFile.content, activeFile.name, onOutput)
                } else {
                    onOutput(ConsoleLine("Usage: python <filename.py>", isError = true))
                }
            }

            else -> {
                onOutput(ConsoleLine("Неизвестная команда: ${parts[0]}. Введите 'help'.", isError = true))
            }
        }
    }

    private suspend fun handlePip(args: List<String>, onOutput: (ConsoleLine) -> Unit) {
        when (args.firstOrNull()?.lowercase()) {
            "install" -> {
                val pkg = args.getOrNull(1)
                if (pkg == null) {
                    onOutput(ConsoleLine("Usage: pip install <package>", isError = true))
                    return
                }
                val result = pipManager.installPackage(pkg) { log ->
                    onOutput(ConsoleLine(log, isSystem = true))
                }
                result.onSuccess { msg ->
                    onOutput(ConsoleLine(msg))
                }.onFailure { err ->
                    onOutput(ConsoleLine("ERROR: ${err.message}", isError = true))
                }
            }

            "list" -> {
                val installed = pipManager.listInstalled()
                if (installed.isEmpty()) {
                    onOutput(ConsoleLine("No packages installed yet. Try: pip install requests"))
                } else {
                    val text = installed.joinToString("\n") { (name, ver) -> "$name==$ver" }
                    onOutput(ConsoleLine(text))
                }
            }

            "uninstall" -> {
                val pkg = args.getOrNull(1)
                if (pkg == null) {
                    onOutput(ConsoleLine("Usage: pip uninstall <package>", isError = true))
                } else if (pipManager.uninstallPackage(pkg)) {
                    onOutput(ConsoleLine("Successfully uninstalled $pkg"))
                } else {
                    onOutput(ConsoleLine("Package $pkg is not installed", isError = true))
                }
            }

            else -> onOutput(ConsoleLine("Usage: pip [install|list|uninstall] <package>", isError = true))
        }
    }

    suspend fun runCode(
        language: LanguageSpec,
        code: String,
        fileName: String,
        onOutput: (ConsoleLine) -> Unit
    ) = withContext(Dispatchers.IO) {
        onOutput(ConsoleLine("▶ Запуск $fileName (${language.displayName})...", isSystem = true))

        val compiler = when (language) {
            LanguageSpec.PYTHON -> "cpython-3.12.7"
            LanguageSpec.CSHARP -> "mcs-6.12.0.200"
            LanguageSpec.JAVASCRIPT -> "nodejs-20.17.0"
            LanguageSpec.CPP -> "gcc-13.2.0"
            LanguageSpec.JAVA -> "openjdk-jdk-22+36"
            LanguageSpec.KOTLIN -> "kotlin-2.0.20"
        }

        val payload = JSONObject().apply {
            put("compiler", compiler)
            put("code", code)
        }

        val request = Request.Builder()
            .url("https://wandbox.org/api/compile.json")
            .post(payload.toString().toRequestBody("application/json".toMediaType()))
            .build()

        val remoteResult = runCatching {
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) error("Runner HTTP ${resp.code}")
                val json = JSONObject(resp.body?.string() ?: error("Empty runner response"))
                val programOutput = json.optString("program_output", "")
                val programError = json.optString("program_error", "")
                val compilerError = json.optString("compiler_error", "")

                if (programOutput.isNotBlank()) {
                    onOutput(ConsoleLine(programOutput.trimEnd()))
                }
                if (compilerError.isNotBlank()) {
                    onOutput(ConsoleLine(compilerError.trimEnd(), isError = true))
                }
                if (programError.isNotBlank()) {
                    onOutput(ConsoleLine(programError.trimEnd(), isError = true))
                }
                if (programOutput.isBlank() && compilerError.isBlank() && programError.isBlank()) {
                    onOutput(ConsoleLine("(Процесс завершился без вывода)", isSystem = true))
                }
            }
        }

        remoteResult.onFailure { err ->
            if (language == LanguageSpec.PYTHON) {
                val localOut = runLocalPythonFallback(code)
                if (localOut != null) {
                    onOutput(ConsoleLine("[Offline Python] $localOut"))
                    return@withContext
                }
            }
            onOutput(ConsoleLine("Ошибка выполнения: ${err.message}", isError = true))
        }
    }

    private fun runLocalPythonFallback(code: String): String? {
        val outputs = mutableListOf<String>()
        val printRegex = Regex("""print\((["'])(.*?)\1\)""")
        code.lines().forEach { line ->
            val match = printRegex.find(line.trim())
            if (match != null) {
                outputs.add(match.groupValues[2])
            }
        }
        return if (outputs.isNotEmpty()) outputs.joinToString("\n") else null
    }
}
