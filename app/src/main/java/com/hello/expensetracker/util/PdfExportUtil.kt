package com.hello.expensetracker.util

import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import com.hello.expensetracker.data.Expense
import java.io.OutputStream
import java.text.NumberFormat
import java.util.Locale

object PdfExportUtil {

    fun exportToPdf(expenses: List<Expense>, totalAmount: Double, outputStream: OutputStream) {
        val document = PdfDocument()
        val pageWidth = 595 // A4
        val pageHeight = 842
        val margin = 40f
        var pageNumber = 1

        val titlePaint = Paint().apply {
            color = Color.BLACK
            textSize = 20f
            isFakeBoldText = true
        }
        val headerPaint = Paint().apply {
            color = Color.WHITE
            textSize = 12f
            isFakeBoldText = true
        }
        val headerBgPaint = Paint().apply {
            color = Color.parseColor("#1A73E8")
        }
        val textPaint = Paint().apply {
            color = Color.DKGRAY
            textSize = 11f
        }
        val linePaint = Paint().apply {
            color = Color.LTGRAY
            strokeWidth = 0.5f
        }
        val summaryPaint = Paint().apply {
            color = Color.parseColor("#1A73E8")
            textSize = 14f
            isFakeBoldText = true
        }

        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        var page = document.startPage(pageInfo)
        var canvas = page.canvas
        var yPos = margin + 20f

        // Title
        canvas.drawText("Expense Report", margin, yPos, titlePaint)
        yPos += 30f
        canvas.drawText("Total: ${formatCurrency(totalAmount)}", margin, yPos, summaryPaint)
        yPos += 10f
        canvas.drawText("${expenses.size} transactions", margin, yPos, textPaint)
        yPos += 30f

        // Table header
        val colDate = margin
        val colAmount = margin + 120f
        val colCategory = margin + 250f
        val colNote = margin + 370f
        val rowHeight = 22f

        canvas.drawRect(margin, yPos - 15f, pageWidth - margin, yPos + 7f, headerBgPaint)
        canvas.drawText("Date", colDate + 4f, yPos, headerPaint)
        canvas.drawText("Amount", colAmount + 4f, yPos, headerPaint)
        canvas.drawText("Category", colCategory + 4f, yPos, headerPaint)
        canvas.drawText("Note", colNote + 4f, yPos, headerPaint)
        yPos += rowHeight

        for (expense in expenses) {
            if (yPos > pageHeight - margin - 30f) {
                document.finishPage(page)
                pageNumber++
                pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                page = document.startPage(pageInfo)
                canvas = page.canvas
                yPos = margin + 20f
            }

            canvas.drawText(expense.date, colDate, yPos, textPaint)
            canvas.drawText(formatCurrency(expense.amount), colAmount, yPos, textPaint)
            canvas.drawText(expense.category, colCategory, yPos, textPaint)
            val note = if (expense.note.length > 25) expense.note.take(25) + "..." else expense.note
            canvas.drawText(note, colNote, yPos, textPaint)
            yPos += rowHeight
            canvas.drawLine(margin, yPos - 8f, pageWidth - margin, yPos - 8f, linePaint)
        }

        document.finishPage(page)
        document.writeTo(outputStream)
        document.close()
    }

    private fun formatCurrency(amount: Double): String {
        return NumberFormat.getCurrencyInstance(Locale.US).format(amount)
    }
}
