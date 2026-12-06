package com.deromi.redoide.ui.theme

import androidx.compose.ui.graphics.Color

data class IdeThemePalette(
    val id: String,
    val name: String,
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val primary: Color,
    val accent: Color,
    val text: Color,
    val mutedText: Color,
    val keyword: Color,
    val stringLiteral: Color,
    val comment: Color,
    val number: Color,
    val function: Color
)

object IdeThemes {
    val GitHubDark = IdeThemePalette(
        id = "github_dark",
        name = "GitHub Dark",
        background = Color(0xFF0D1117),
        surface = Color(0xFF161B22),
        surfaceVariant = Color(0xFF21262D),
        primary = Color(0xFF58A6FF),
        accent = Color(0xFFD2A8FF),
        text = Color(0xFFE6EDF3),
        mutedText = Color(0xFF8B949E),
        keyword = Color(0xFFFF7B72),
        stringLiteral = Color(0xFFA5D6FF),
        comment = Color(0xFF8B949E),
        number = Color(0xFF79C0FF),
        function = Color(0xFFD2A8FF)
    )

    val Dracula = IdeThemePalette(
        id = "dracula",
        name = "Dracula",
        background = Color(0xFF282A36),
        surface = Color(0xFF21222C),
        surfaceVariant = Color(0xFF343746),
        primary = Color(0xFFBD93F9),
        accent = Color(0xFFFF79C6),
        text = Color(0xFFF8F8F2),
        mutedText = Color(0xFF6272A4),
        keyword = Color(0xFFFF79C6),
        stringLiteral = Color(0xFFF1FA8C),
        comment = Color(0xFF6272A4),
        number = Color(0xFFBD93F9),
        function = Color(0xFF50FA7B)
    )

    val MonokaiPro = IdeThemePalette(
        id = "monokai",
        name = "Monokai Pro",
        background = Color(0xFF2D2A2E),
        surface = Color(0xFF221F22),
        surfaceVariant = Color(0xFF403E41),
        primary = Color(0xFFFFD866),
        accent = Color(0xFFFF6188),
        text = Color(0xFFFCFCFA),
        mutedText = Color(0xFF727072),
        keyword = Color(0xFFFF6188),
        stringLiteral = Color(0xFFFFD866),
        comment = Color(0xFF727072),
        number = Color(0xFFAB9DF2),
        function = Color(0xFFA9DC76)
    )

    val Nord = IdeThemePalette(
        id = "nord",
        name = "Nord",
        background = Color(0xFF2E3440),
        surface = Color(0xFF242933),
        surfaceVariant = Color(0xFF3B4252),
        primary = Color(0xFF88C0D0),
        accent = Color(0xFFB48EAD),
        text = Color(0xFFECEFF4),
        mutedText = Color(0xFF4C566A),
        keyword = Color(0xFF81A1C1),
        stringLiteral = Color(0xFFA3BE8C),
        comment = Color(0xFF616E88),
        number = Color(0xFFB48EAD),
        function = Color(0xFF88C0D0)
    )

    val CyberNeon = IdeThemePalette(
        id = "cyber_neon",
        name = "Cyber Neon",
        background = Color(0xFF070913),
        surface = Color(0xFF0F1326),
        surfaceVariant = Color(0xFF1A2040),
        primary = Color(0xFF00F5D4),
        accent = Color(0xFFF15BB5),
        text = Color(0xFFEAFDF8),
        mutedText = Color(0xFF6C7A9C),
        keyword = Color(0xFFF15BB5),
        stringLiteral = Color(0xFFFEE440),
        comment = Color(0xFF5C6B8A),
        number = Color(0xFF00BBF9),
        function = Color(0xFF00F5D4)
    )

    val all = listOf(GitHubDark, Dracula, MonokaiPro, Nord, CyberNeon)
}
