package com.wwdablu.soumya.simplypdfsample

import android.content.Context
import android.os.Environment
import android.print.PrintAttributes
import android.widget.Toast
import com.wwdablu.soumya.simplypdf.SimplyPdf
import com.wwdablu.soumya.simplypdf.composers.properties.TableProperties
import com.wwdablu.soumya.simplypdf.composers.properties.TextProperties
import com.wwdablu.soumya.simplypdf.composers.properties.cell.TextCell
import com.wwdablu.soumya.simplypdf.document.DocumentInfo
import com.wwdablu.soumya.simplypdf.document.DocumentMetadata
import com.wwdablu.soumya.simplypdf.document.Margin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Generates a PDF with the given metadata. The page lists the same values, so they can be compared
 * with what a PDF viewer shows in its document properties.
 */
class TestMetadata(private val context: Context, private val metadata: DocumentMetadata) {

    private val output = File(Environment.getExternalStorageDirectory().absolutePath + "/metadata_sample.pdf")

    init {
        val document = SimplyPdf.with(context, output)
            .colorMode(DocumentInfo.ColorMode.COLOR)
            .paperSize(PrintAttributes.MediaSize.ISO_A4)
            .margin(Margin(15U, 15U, 15U, 15U))
            .paperOrientation(DocumentInfo.Orientation.PORTRAIT)
            .metadata(metadata)
            .build()

        document.text.write("PDF metadata sample", TextProperties().apply { textSize = 24 })
        document.text.write("Open this PDF's document properties in a PDF viewer to see these values.",
            TextProperties().apply { textSize = 14 })
        document.insertEmptySpace(16)

        val labelWidth = document.table.resolveCellWidth(30)
        val valueWidth = document.table.resolveCellWidth(70)
        val textProperties = TextProperties().apply { textSize = 14 }

        val rows = listOf(
            "Title" to metadata.title,
            "Author" to metadata.author,
            "Subject" to metadata.subject,
            "Keywords" to metadata.keywords?.joinToString(", "),
            "Creator" to metadata.creator,
            "Producer" to (metadata.producer ?: "Default: SimplyPDF and its version")
        ).map { (label, value) ->
            listOf(TextCell(label, textProperties, labelWidth),
                TextCell(value ?: "(not set)", textProperties, valueWidth))
        }
        document.table.draw(rows, TableProperties())

        CoroutineScope(Dispatchers.IO).launch {
            val result = document.finish()
            withContext(Dispatchers.Main) {
                Toast.makeText(context,
                    if (result) "PDF with metadata saved to ${output.absolutePath}" else "PDF failed",
                    Toast.LENGTH_LONG).show()
            }
        }
    }
}
