package com.chargercontrol.utils

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object LogStore {
    private const val LOG_FILE_NAME = "charger_control_history.log"

    private fun getLogFile(context: Context): File {
        return File(context.filesDir, LOG_FILE_NAME)
    }

    fun appendLog(context: Context, message: String) {
        try {
            val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                .format(Date())
            getLogFile(context).appendText("$timestamp - $message\n")
        } catch (_: Exception) {
        }
    }

    fun readLastLogs(context: Context, limit: Int = 10): List<String> {
        return try {
            val file = getLogFile(context)
            if (!file.exists()) return emptyList()
            file.readLines().asReversed().take(limit)
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun clearLogs(context: Context) {
        try {
            getLogFile(context).writeText("")
        } catch (_: Exception) {
        }
    }
}
