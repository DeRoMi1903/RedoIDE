package com.deromi.redoide.editor

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import com.deromi.redoide.data.LanguageSpec

object SyntaxColors {
    val Keyword = Color(0xFFFF7B72)
    val StringLiteral = Color(0xFFA5D6FF)
    val Comment = Color(0xFF8B949E)
    val Number = Color(0xFF79C0FF)
    val Function = Color(0xFFD2A8FF)
    val DefaultText = Color(0xFFE6EDF3)
}

class CodeSyntaxTransformation(
    private val language: LanguageSpec
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        return TransformedText(
            text = highlightCode(text.text, language),
            offsetMapping = OffsetMapping.Identity
        )
    }

    private fun highlightCode(code: String, language: LanguageSpec): AnnotatedString {
        return buildAnnotatedString {
            append(code)
            addStyle(SpanStyle(color = SyntaxColors.DefaultText), 0, code.length)

            // Numbers
            val numberRegex = Regex("\\b\\d+(\\.\\d+)?\\b")
            numberRegex.findAll(code).forEach { match ->
                addStyle(SpanStyle(color = SyntaxColors.Number), match.range.first, match.range.last + 1)
            }

            // Keywords
            if (language.keywords.isNotEmpty()) {
                val kwPattern = "\\b(${language.keywords.joinToString("|") { Regex.escape(it) }})\\b"
                Regex(kwPattern).findAll(code).forEach { match ->
                    addStyle(
                        SpanStyle(color = SyntaxColors.Keyword, fontWeight = FontWeight.SemiBold),
                        match.range.first,
                        match.range.last + 1
                    )
                }
            }

            // Function calls/definitions
            val funcRegex = Regex("\\b([a-zA-Z_][a-zA-Z0-9_]*)\\s*(?=\\()")
            funcRegex.findAll(code).forEach { match ->
                val group = match.groups[1] ?: return@forEach
                if (group.value !in language.keywords) {
                    addStyle(SpanStyle(color = SyntaxColors.Function), group.range.first, group.range.last + 1)
                }
            }

            // Strings (double and single quoted)
            val stringRegex = Regex("(\"([^\"\\\\]|\\\\.)*\"|'([^'\\\\]|\\\\.)*')")
            stringRegex.findAll(code).forEach { match ->
                addStyle(SpanStyle(color = SyntaxColors.StringLiteral), match.range.first, match.range.last + 1)
            }

            // Line comments
            val commentPrefix = Regex.escape(language.lineComment)
            val commentRegex = Regex("$commentPrefix[^\n]*")
            commentRegex.findAll(code).forEach { match ->
                addStyle(SpanStyle(color = SyntaxColors.Comment), match.range.first, match.range.last + 1)
            }
        }
    }
}
