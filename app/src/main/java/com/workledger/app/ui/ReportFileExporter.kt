package com.workledger.app.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.workledger.app.domain.ReportExport
import com.workledger.app.domain.IncomeMode
import com.workledger.app.domain.WorkReport
import java.io.ByteArrayOutputStream

object ReportFileExporter {
    fun createPdf(
        report: WorkReport,
        profileName: String,
        incomeMode: IncomeMode = IncomeMode.HOURLY,
    ): ByteArray {
        val lines = ReportExport.plainText(report, profileName, incomeMode)
            .lineSequence().toList()
        val document = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 42f
        val body = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            textSize = 10.5f
            color = Color.rgb(32, 32, 32)
        }
        val heading = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            textSize = 11.5f
            color = Color.rgb(20, 20, 20)
        }
        val title = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            textSize = 19f
            color = Color.rgb(0, 66, 140)
        }
        var pageNumber = 1
        var page = document.startPage(
            PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create(),
        )
        var canvas = page.canvas
        var y = margin
        val lineGap = 5f

        fun finishPage() {
            document.finishPage(page)
            pageNumber += 1
            page = document.startPage(
                PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create(),
            )
            canvas = page.canvas
            y = margin
        }

        lines.forEachIndexed { index, raw ->
            val paint = when {
                index == 0 -> title
                raw.startsWith("【") -> heading
                else -> body
            }
            val wrapped = wrapForPaint(raw.ifBlank { " " }, paint, pageWidth - margin * 2)
            wrapped.forEach { line ->
                val lineHeight = paint.textSize + lineGap +
                    if (index == 0) 7f else 0f
                if (y + lineHeight > pageHeight - margin) {
                    finishPage()
                }
                canvas.drawText(line, margin, y + paint.textSize, paint)
                y += lineHeight
            }
            if (index == 0) y += 4f
        }
        document.finishPage(page)
        return ByteArrayOutputStream().use { output ->
            document.writeTo(output)
            document.close()
            output.toByteArray()
        }
    }

    fun createLongImage(
        report: WorkReport,
        profileName: String,
        incomeMode: IncomeMode = IncomeMode.HOURLY,
    ): ByteArray {
        val allLines = ReportExport.plainText(report, profileName, incomeMode)
            .lineSequence().toList()
        val detailIndex = allLines.indexOf("【每日明细】")
        val sourceLines = if (detailIndex > 0) {
            buildList {
                addAll(allLines.take(detailIndex))
                add("【每日明细】")
                add("每日明细请查看 PDF 报表或应用内区间报表")
            }
        } else {
            allLines
        }

        val width = 1080
        val padding = 64f
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            textSize = 54f
            color = Color.rgb(0, 55, 120)
        }
        val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            textSize = 38f
            color = Color.rgb(20, 20, 20)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            textSize = 30f
            color = Color.rgb(54, 54, 58)
        }
        val textWidth = width - padding * 2
        val wrappedLines = sourceLines.mapIndexed { index, line ->
            val paint = when {
                index == 0 -> titlePaint
                line.startsWith("【") -> headingPaint
                else -> bodyPaint
            }
            WrappedLine(
                lines = wrapForPaint(line.ifBlank { " " }, paint, textWidth),
                paint = paint,
                isTitle = index == 0,
            )
        }
        val lineHeightFor: (WrappedLine) -> Float = { item ->
            item.paint.textSize + if (item.isTitle) 20f else 16f
        }
        val contentHeight = wrappedLines.sumOf { item ->
            (item.lines.size * lineHeightFor(item)).toDouble()
        }.toFloat() + padding * 2
        val height = contentHeight.toInt().coerceIn(900, 12_000)

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.rgb(242, 242, 247))
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
        }
        canvas.drawRoundRect(
            padding / 2,
            padding / 2,
            width - padding / 2,
            height - padding / 2,
            36f,
            36f,
            cardPaint,
        )
        var y = padding
        var truncated = false
        for (item in wrappedLines) {
            for (line in item.lines) {
                val lineHeight = lineHeightFor(item)
                if (y + lineHeight > height - padding) {
                    truncated = true
                    break
                }
                canvas.drawText(line, padding, y + item.paint.textSize, item.paint)
                y += lineHeight
            }
            if (truncated) break
        }
        if (truncated) {
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create("sans-serif", Typeface.NORMAL)
                textSize = 24f
                color = Color.rgb(142, 142, 147)
            }
            canvas.drawText(
                "长图内容较长，完整数据请导出 PDF",
                padding,
                height - padding / 2 - 18f,
                footerPaint,
            )
        }
        return ByteArrayOutputStream().use { output ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
            bitmap.recycle()
            output.toByteArray()
        }
    }

    private data class WrappedLine(
        val lines: List<String>,
        val paint: Paint,
        val isTitle: Boolean,
    )

    private fun wrapForPaint(
        text: String,
        paint: Paint,
        maxWidth: Float,
    ): List<String> {
        if (text.isBlank()) return listOf("")
        val result = mutableListOf<String>()
        var remaining = text
        while (remaining.isNotEmpty()) {
            val count = paint.breakText(remaining, true, maxWidth, null)
                .coerceAtLeast(1)
                .coerceAtMost(remaining.length)
            result += remaining.substring(0, count)
            remaining = remaining.substring(count)
        }
        return result
    }
}
