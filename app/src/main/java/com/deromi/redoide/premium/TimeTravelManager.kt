package com.deromi.redoide.premium

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CodeSnapshot(
    val id: Int,
    val timestampMs: Long,
    val code: String
) {
    fun formattedTime(): String {
        val sdf = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        return sdf.format(Date(timestampMs))
    }
}

class TimeTravelManager {
    private val historyByFile = mutableMapOf<String, MutableList<CodeSnapshot>>()

    fun recordSnapshot(filePath: String, code: String) {
        val list = historyByFile.getOrPut(filePath) { mutableListOf() }
        if (list.lastOrNull()?.code == code) return
        list.add(
            CodeSnapshot(
                id = list.size + 1,
                timestampMs = System.currentTimeMillis(),
                code = code
            )
        )
        if (list.size > 100) {
            list.removeAt(0)
        }
    }

    fun getSnapshots(filePath: String): List<CodeSnapshot> {
        return historyByFile[filePath]?.toList() ?: emptyList()
    }
}
