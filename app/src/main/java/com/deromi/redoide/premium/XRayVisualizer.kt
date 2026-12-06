package com.deromi.redoide.premium

import com.deromi.redoide.data.LanguageSpec

data class XRayNode(
    val kind: String,
    val name: String,
    val detail: String,
    val line: Int
)

object XRayVisualizer {
    fun analyze(code: String, language: LanguageSpec): List<XRayNode> {
        val nodes = mutableListOf<XRayNode>()
        val lines = code.lines()

        lines.forEachIndexed { index, rawLine ->
            val lineNum = index + 1
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith(language.lineComment)) return@forEachIndexed

            when {
                line.startsWith("def ") || line.startsWith("fun ") || line.startsWith("function ") -> {
                    val name = line.substringAfter(" ").substringBefore("(").trim()
                    nodes.add(XRayNode("FUNC", name, "Функция / метод", lineNum))
                }
                line.startsWith("class ") -> {
                    val name = line.substringAfter("class ").substringBefore(":").substringBefore("{").trim()
                    nodes.add(XRayNode("CLASS", name, "Класс", lineNum))
                }
                line.contains(" = ") && !line.startsWith("if") && !line.startsWith("for") -> {
                    val varName = line.substringBefore(" = ").trim().split(" ").lastOrNull() ?: "var"
                    val value = line.substringAfter(" = ").trim().take(28)
                    nodes.add(XRayNode("VAR", varName, "= $value", lineNum))
                }
                line.startsWith("for ") || line.startsWith("while ") -> {
                    nodes.add(XRayNode("LOOP", "Цикл", line.take(32), lineNum))
                }
            }
        }
        return nodes
    }
}
