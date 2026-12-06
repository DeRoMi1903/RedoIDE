package com.deromi.redoide.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deromi.redoide.data.IdeSettings
import com.deromi.redoide.data.LanguageSpec
import com.deromi.redoide.ui.theme.IdeThemePalette

@Composable
fun CodeEditorView(
    value: TextFieldValue,
    language: LanguageSpec,
    theme: IdeThemePalette,
    settings: IdeSettings,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier
) {
    val verticalScroll = rememberScrollState()
    val horizontalScroll = rememberScrollState()
    val transformation = remember(language) { CodeSyntaxTransformation(language) }
    val lineCount = remember(value.text) { maxOf(1, value.text.count { it == '\n' } + 1) }
    val fontSize = settings.fontSizeSp.sp
    val lineHeight = (settings.fontSizeSp * 1.45f).sp

    Row(
        modifier = modifier
            .fillMaxSize()
            .background(theme.background)
            .verticalScroll(verticalScroll)
    ) {
        if (settings.showLineNumbers) {
            Column(
                modifier = Modifier
                    .background(theme.surface)
                    .padding(horizontal = 10.dp, vertical = 12.dp)
                    .widthIn(min = 32.dp)
            ) {
                for (line in 1..lineCount) {
                    Text(
                        text = line.toString(),
                        color = theme.mutedText,
                        fontSize = (settings.fontSizeSp - 1f).coerceAtLeast(10f).sp,
                        lineHeight = lineHeight,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .horizontalScroll(horizontalScroll)
                .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                textStyle = TextStyle(
                    color = theme.text,
                    fontSize = fontSize,
                    lineHeight = lineHeight,
                    fontFamily = FontFamily.Monospace
                ),
                cursorBrush = SolidColor(theme.primary),
                visualTransformation = transformation,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
