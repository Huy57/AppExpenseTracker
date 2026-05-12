package com.hello.expensetracker.util

import android.content.Context
import java.io.InputStream
import java.io.OutputStream

object BackupManager {

    fun backup(context: Context, outputStream: OutputStream) {
        val dbFile = context.getDatabasePath("expense_tracker_db")
        if (dbFile.exists()) {
            dbFile.inputStream().use { input ->
                input.copyTo(outputStream)
            }
        }
    }

    fun restore(context: Context, inputStream: InputStream) {
        val dbFile = context.getDatabasePath("expense_tracker_db")
        // Close DB connections by killing the process after restore
        dbFile.outputStream().use { output ->
            inputStream.copyTo(output)
        }
    }
}
