package com.wwdablu.soumya.simplypdfsample

import android.content.Context
import android.os.Environment
import android.print.PrintAttributes
import android.util.Log
import android.widget.Toast
import com.wwdablu.soumya.simplypdf.SimplyPdf
import com.wwdablu.soumya.simplypdf.document.DocumentInfo
import com.wwdablu.soumya.simplypdf.document.Margin
import kotlinx.coroutines.*
import java.io.File

class TestWithJson {

    private val output = File(Environment.getExternalStorageDirectory().absolutePath + "/json_to_pdf.pdf")

    private fun exceptionHandler(context: Context) = CoroutineExceptionHandler { _, throwable ->
        Log.e(MainActivity::class.java.simpleName, "JSON to PDF exception.", throwable)
        CoroutineScope(Dispatchers.Main).launch {
            Toast.makeText(context, "JSON to PDF Failed because, ${throwable.message}", Toast.LENGTH_SHORT).show()
        }
    }

    /** The JSON is drawn into a document that is set up in code. */
    fun testWithJson(context: Context) {
        val simplyPdfDocument = SimplyPdf.with(context, output)
            .colorMode(DocumentInfo.ColorMode.COLOR)
            .paperSize(PrintAttributes.MediaSize.ISO_A4)
            .margin(Margin(15U, 15U, 15U, 15U))
            .paperOrientation(DocumentInfo.Orientation.PORTRAIT)
            .build()

        CoroutineScope(Dispatchers.IO).launch(exceptionHandler(context)) {
            SimplyPdf.usingJson(context, simplyPdfDocument, JSONStruct.payload)
            withContext(Dispatchers.Main) { LastPdf.saved(context, output, true) }
        }
    }

    /** The JSON sets up the paper itself: an A5 landscape page with a page background color. */
    fun testWithJsonAndSetup(context: Context) {
        CoroutineScope(Dispatchers.IO).launch(exceptionHandler(context)) {
            SimplyPdf.usingJson(context, output, JSONStruct.paperSetupPayload)
            withContext(Dispatchers.Main) { LastPdf.saved(context, output, true) }
        }
    }
}
