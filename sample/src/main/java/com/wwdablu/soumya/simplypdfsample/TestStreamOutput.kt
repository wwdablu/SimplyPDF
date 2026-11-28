package com.wwdablu.soumya.simplypdfsample

import android.content.Context
import android.os.Environment
import com.wwdablu.soumya.simplypdf.SimplyPdf
import com.wwdablu.soumya.simplypdf.composers.properties.TextProperties
import com.wwdablu.soumya.simplypdf.document.DocumentMetadata
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Writes a PDF to an OutputStream. SimplyPDF flushes the stream but does not close it, so the
 * app closes it, here with use { }.
 */
class TestStreamOutput(private val context: Context) {

    private val output = File(Environment.getExternalStorageDirectory().absolutePath + "/stream_sample.pdf")

    init {
        CoroutineScope(Dispatchers.Main).launch {
            val result = withContext(Dispatchers.IO) {
                FileOutputStream(output).use { stream ->
                    val document = SimplyPdf.with(context, stream)
                        .metadata(DocumentMetadata(title = "Written to an OutputStream", creator = "SimplyPDF sample app"))
                        .build()
                    document.text.write("This PDF was written to an OutputStream.", TextProperties().apply { textSize = 20 })
                    document.text.write("The stream could just as well be a network upload, a ByteArrayOutputStream " +
                            "or a ZIP entry. SimplyPDF flushes it but leaves closing it to the app.",
                        TextProperties().apply { textSize = 14 })
                    document.finish()
                }
            }
            LastPdf.saved(context, output, result)
        }
    }
}
