package com.deromi.redoide.data

import android.content.Context
import java.io.File

class IdeRepository(private val context: Context) {
    private val workspaceDir: File = File(context.filesDir, "workspace").apply {
        if (!exists()) mkdirs()
    }

    fun hasFiles(): Boolean {
        return workspaceDir.listFiles()?.any { it.isFile } == true
    }

    fun createProject(projectName: String, language: LanguageSpec): ProjectFile {
        // Clear old workspace files if starting fresh project
        workspaceDir.listFiles()?.forEach { it.delete() }
        val entryName = when (language) {
            LanguageSpec.PYTHON -> "main.py"
            LanguageSpec.CSHARP -> "Program.cs"
            LanguageSpec.KOTLIN -> "Main.kt"
            LanguageSpec.JAVASCRIPT -> "app.js"
            LanguageSpec.CPP -> "main.cpp"
            LanguageSpec.JAVA -> "Main.java"
        }
        val file = File(workspaceDir, entryName)
        file.writeText(language.starterCode)
        return ProjectFile(
            name = file.name,
            path = file.absolutePath,
            content = file.readText(),
            language = language
        )
    }

    fun listFiles(): List<ProjectFile> {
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
