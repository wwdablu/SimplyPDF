package com.wwdablu.soumya.simplypdfsample

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.os.Environment
import android.print.PrintAttributes
import android.text.Layout
import com.wwdablu.soumya.simplypdf.SimplyPdf
import com.wwdablu.soumya.simplypdf.SimplyPdfDocument
import com.wwdablu.soumya.simplypdf.composers.Composer
import com.wwdablu.soumya.simplypdf.composers.properties.TextProperties
import com.wwdablu.soumya.simplypdf.composers.properties.cell.Cell
import com.wwdablu.soumya.simplypdf.composers.properties.cell.TextCell
import com.wwdablu.soumya.simplypdf.document.DocumentInfo
import com.wwdablu.soumya.simplypdf.document.DocumentMetadata
import com.wwdablu.soumya.simplypdf.document.Margin
import com.wwdablu.soumya.simplypdf.document.PageFooter
import com.wwdablu.soumya.simplypdf.document.PageHeader
import com.wwdablu.soumya.simplypdf.document.PageModifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.*

abstract class CommonActions(protected val context: Context) {

    protected lateinit var simplyPdfDocument: SimplyPdfDocument

    /** Where the composer samples write their PDF. */
    protected val outputFile = File(Environment.getExternalStorageDirectory().absolutePath + "/test.pdf")

    protected fun createSimplyPdfDocument() {

        simplyPdfDocument = SimplyPdf.with(context, outputFile)
            .colorMode(DocumentInfo.ColorMode.COLOR)
            .paperSize(PrintAttributes.MediaSize.ISO_A4)
            .margin(Margin(15U, 15U, 15U, 15U))
            .paperOrientation(DocumentInfo.Orientation.PORTRAIT)
            .metadata(DocumentMetadata(
                title = "SimplyPDF sample (নমুনা)",
                author = "Soumya Kanti Kar",
                subject = "Composer test document",
                keywords = listOf("SimplyPDF", "sample", "composers"),
                creator = "SimplyPDF sample app"))
            //A footer on every page, with the page number
            .pageFooter(PageFooter { page ->
                listOf(TextCell("SimplyPDF sample  ·  Page $page", TextProperties().apply {
                    textSize = 10
                    textColor = "#555555"
                    alignment = Layout.Alignment.ALIGN_CENTER
                }, Cell.MATCH_PARENT))
            })
            .pageModifier(PageHeader(LinkedList<Cell>().apply {
                add(TextCell("PDF Generated Using SimplyPDF", TextProperties().apply {
                    textSize = 24
                    alignment = Layout.Alignment.ALIGN_CENTER
                    textColor = "#000000"
                }, Cell.MATCH_PARENT))
                add(TextCell("Version 2.2.0", TextProperties().apply {
                    textSize = 18
                    alignment = Layout.Alignment.ALIGN_CENTER
                    textColor = "#000000"
                }, Cell.MATCH_PARENT))
            }))
            .pageModifier(HeaderLinePageModifier())
            .build()
    }

    protected fun finishDoc() {
        CoroutineScope(Dispatchers.IO).launch {
            val result = simplyPdfDocument.finish()
            withContext(Dispatchers.Main) {
                LastPdf.saved(context, outputFile, result)
            }
        }
    }

    protected inner class HeaderLinePageModifier : PageModifier() {
        override fun render(simplyPdfDocument: SimplyPdfDocument) {
            simplyPdfDocument.apply {
                val rect = RectF(startMargin.toFloat(), pageContentHeight.toFloat(), usablePageWidth.toFloat() + endMargin,
                    (pageContentHeight + 1).toFloat())

                currentPage.canvas.drawRect(rect, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.BLACK
                }
                )

                addContentHeight(rect.height().toInt())
            }
            simplyPdfDocument.insertEmptySpace(25)
        }
    }
}