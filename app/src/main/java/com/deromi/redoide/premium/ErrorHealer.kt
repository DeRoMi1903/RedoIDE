package com.deromi.redoide.premium

data class HealSuggestion(
    val title: String,
    val explanation: String,
    val patchedCode: String
)

object ErrorHealer {
    fun suggestFix(errorText: String, currentCode: String): HealSuggestion? {
        return when {
            errorText.contains("SyntaxError", ignoreCase = true) && errorText.contains("expected ':'") -> {
                val fixed = currentCode.lines().joinToString("\n") { line ->
                    val trimmed = line.trimEnd()
                    if ((trimmed.trimStart().startsWith("def ") ||
                            trimmed.trimStart().startsWith("if ") ||
                            trimmed.trimStart().startsWith("for ") ||
                            trimmed.trimStart().startsWith("while ")) && !trimmed.endsWith(":")) {
                        "$trimmed:"
                    } else line
                }
                HealSuggestion(
                    title = "Добавить недостающее ':'",
                    explanation = "В Python заголовки def/if/for/while должны заканчиваться двоеточием.",
                    patchedCode = fixed
                )
            }

            errorText.contains("CS1002") || errorText.contains("; expected") -> {
                val fixed = currentCode.lines().joinToString("\n") { line ->
                    val t = line.trimEnd()
                    if (t.isNotBlank() && !t.endsWith(";") && !t.endsWith("{") && !t.endsWith("}") &&
                        !t.trimStart().startsWith("//") && !t.trimStart().startsWith("using ") &&
                        !t.trimStart().startsWith("namespace ") && !t.trimStart().startsWith("class ")) {
                        "$t;"
                    } else line
                }
                HealSuggestion(
                    title = "Добавить недостающую ';'",
                    explanation = "В C# / Java / C++ инструкции должны завершаться точкой с запятой.",
                    patchedCode = fixed
                )
            }

            else -> null
        }
    }
}
