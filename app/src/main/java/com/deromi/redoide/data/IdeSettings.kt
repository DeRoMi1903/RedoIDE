package com.deromi.redoide.data

data class IdeSettings(
    val fontSizeSp: Float = 14f,
    val tabSize: Int = 4,
    val showLineNumbers: Boolean = true,
    val autoSave: Boolean = true,
    val themeId: String = "github_dark",
    val enabledLanguages: Set<LanguageSpec> = setOf(
        LanguageSpec.PYTHON,
        LanguageSpec.CSHARP,
        LanguageSpec.KOTLIN,
        LanguageSpec.JAVASCRIPT
    )
)
