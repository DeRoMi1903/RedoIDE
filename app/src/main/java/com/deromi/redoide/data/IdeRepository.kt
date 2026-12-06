package com.deromi.redoide.data

import android.content.Context
import java.io.File

class IdeRepository(private val context: Context) {
    private val workspaceDir: File = File(context.filesDir, "workspace").apply {
        if (!exists()) mkdirs()
    }

    fun ensureStarterFiles() {
        if (workspaceDir.listFiles()?.isNotEmpty() == true) return
        val starters = listOf(
            "main.py" to LanguageSpec.PYTHON.starterCode,
            "Program.cs" to LanguageSpec.CSHARP.starterCode,
            "Main.kt" to LanguageSpec.KOTLIN.starterCode,
            "app.js" to LanguageSpec.JAVASCRIPT.starterCode
        )
        starters.forEach { (name, code) ->
            File(workspaceDir, name).writeText(code)
        }
    }

    fun listFiles(): List<ProjectFile> {
        ensureStarterFiles()
        return workspaceDir.listFiles()
            ?.filter { it.isFile }
            ?.sortedBy { it.name.lowercase() }
            ?.map { file ->
                ProjectFile(
                    name = file.name,
                    path = file.absolutePath,
                    content = file.readText(),
                    language = LanguageSpec.fromFileName(file.name)
                )
            } ?: emptyList()
    }

    fun saveFile(file: ProjectFile): ProjectFile {
        File(file.path).writeText(file.content)
        return file.copy(isDirty = false)
    }

    fun createFile(fileName: String): ProjectFile {
        val sanitized = fileName.trim().ifEmpty { "untitled.py" }
        val target = File(workspaceDir, sanitized)
        val lang = LanguageSpec.fromFileName(sanitized)
        if (!target.exists()) {
            target.writeText(lang.starterCode)
        }
        return ProjectFile(
            name = target.name,
            path = target.absolutePath,
            content = target.readText(),
            language = lang
        )
    }

    fun deleteFile(file: ProjectFile): Boolean {
        return File(file.path).delete()
    }
}
