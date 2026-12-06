package com.deromi.redoide.data

data class ProjectFile(
    val name: String,
    val path: String,
    val content: String,
    val language: LanguageSpec = LanguageSpec.fromFileName(name),
    val isDirty: Boolean = false
)
