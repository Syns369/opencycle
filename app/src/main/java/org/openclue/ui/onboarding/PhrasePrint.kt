// SPDX-License-Identifier: AGPL-3.0-or-later
package org.openclue.ui.onboarding

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import java.io.FileOutputStream

/** Draws the title and the numbered words on one A4 page with android.graphics (no WebView). */
class PhrasePrintAdapter(
    private val title: String,
    private val words: List<String>,
) : PrintDocumentAdapter() {

    override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes,
        cancellationSignal: CancellationSignal,
        callback: LayoutResultCallback,
        extras: Bundle?,
    ) {
        if (cancellationSignal.isCanceled) {
            callback.onLayoutCancelled()
            return
        }
        val info = PrintDocumentInfo.Builder("openclue-recovery-phrase.pdf")
            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
            .setPageCount(1)
            .build()
        callback.onLayoutFinished(info, newAttributes != oldAttributes)
    }

    override fun onWrite(
        pages: Array<out PageRange>,
        destination: ParcelFileDescriptor,
        cancellationSignal: CancellationSignal,
        callback: WriteResultCallback,
    ) {
        val pdf = PdfDocument()
        try {
            val page = pdf.startPage(PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, 1).create())
            draw(page.canvas)
            pdf.finishPage(page)
            if (cancellationSignal.isCanceled) {
                callback.onWriteCancelled()
                return
            }
            FileOutputStream(destination.fileDescriptor).use { pdf.writeTo(it) }
            callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
        } catch (e: Exception) {
            callback.onWriteFailed(e.message)
        } finally {
            pdf.close()
        }
    }

    private fun draw(canvas: Canvas) {
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK; textSize = 26f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val numberPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = MUTED; textSize = 14f }
        val wordPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK; textSize = 26f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val left = 64f
        canvas.drawText(title, left, 110f, titlePaint)
        var y = 200f
        words.forEachIndexed { i, w ->
            canvas.drawText("${i + 1}", left, y, numberPaint)
            canvas.drawText(w, left + 40f, y + 2f, wordPaint)
            y += 56f
        }
    }

    private companion object {
        const val A4_WIDTH = 595
        const val A4_HEIGHT = 842
        const val INK = 0xFF231B22.toInt()
        const val MUTED = 0xFF6B5E66.toInt()
    }
}

fun printPhrase(context: Context, jobName: String, title: String, words: List<String>) {
    val pm = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
    pm.print(jobName, PhrasePrintAdapter(title, words), null)
}
