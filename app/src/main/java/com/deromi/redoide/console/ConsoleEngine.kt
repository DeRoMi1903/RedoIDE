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
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class ConsoleLine(
    val text: String,
    val isError: Boolean = false,
    val isSystem: Boolean = false
)

class ConsoleEngine(context: Context) {
    private val client = OkHttpClient()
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

        val pistonLang = when (language) {
            LanguageSpec.PYTHON -> "python" to "3.10.0"
            LanguageSpec.CSHARP -> "csharp" to "6.12.0"
            LanguageSpec.KOTLIN -> "kotlin" to "1.8.20"
            LanguageSpec.JAVASCRIPT -> "javascript" to "18.15.0"
            LanguageSpec.CPP -> "c++" to "10.2.0"
            LanguageSpec.JAVA -> "java" to "15.0.2"
        }

        val payload = JSONObject().apply {
            put("language", pistonLang.first)
            put("version", pistonLang.second)
            put("files", JSONArray().apply {
                put(JSONObject().apply {
                    put("name", fileName)
                    put("content", code)
                })
            })
        }

        val request = Request.Builder()
            .url("https://emkc.org/api/v2/piston/execute")
            .post(payload.toString().toRequestBody("application/json".toMediaType()))
            .build()

        runCatching {
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) error("Runner HTTP ${resp.code}")
                val json = JSONObject(resp.body?.string() ?: error("Empty runner response"))
                val run = json.optJSONObject("run")
                val stdout = run?.optString("stdout", "") ?: ""
                val stderr = run?.optString("stderr", "") ?: ""
                if (stdout.isNotBlank()) {
                    onOutput(ConsoleLine(stdout.trimEnd()))
                }
                if (stderr.isNotBlank()) {
                    onOutput(ConsoleLine(stderr.trimEnd(), isError = true))
                }
                if (stdout.isBlank() && stderr.isBlank()) {
                    onOutput(ConsoleLine("(Процесс завершился без вывода)", isSystem = true))
                }
            }
        }.onFailure { err ->
            onOutput(ConsoleLine("Ошибка выполнения: ${err.message}", isError = true))
        }
    }
}
