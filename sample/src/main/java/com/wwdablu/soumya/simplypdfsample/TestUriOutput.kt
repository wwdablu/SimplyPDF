package com.wwdablu.soumya.simplypdfsample

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.wwdablu.soumya.simplypdf.SimplyPdf
import com.wwdablu.soumya.simplypdf.composers.properties.TextProperties
import com.wwdablu.soumya.simplypdf.document.DocumentMetadata
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Saves a PDF to the Downloads folder through a MediaStore Uri. From Android 10 this needs no
 * storage permission; on older versions the PDF is written to the Downloads folder as a file.
 */
class TestUriOutput(private val context: Context) {

    private val fileName = "simplypdf_uri_sample.pdf"

    init {
        CoroutineScope(Dispatchers.Main).launch {
            val (builder, uri) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val uri = createDownload()
                SimplyPdf.with(context, uri) to uri
            } else {
                @Suppress("DEPRECATION")
                val folder = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                SimplyPdf.with(context, File(folder, fileName)) to null
            }

            val document = builder
                .metadata(DocumentMetadata(title = "Saved through a Uri", creator = "SimplyPDF sample app"))
                .build()
            document.text.write("This PDF was written to Downloads through a MediaStore Uri.",
                TextProperties().apply { textSize = 16 })

            val result = withContext(Dispatchers.IO) { document.finish() }
            if (uri != null) {
                publish(uri)
                LastPdf.saved(context, uri, "Downloads/$fileName", result)
            } else {
                @Suppress("DEPRECATION")
                LastPdf.saved(context, File(Environment.getExternalStoragePublicDirectory(
                    Environment.DIRECTORY_DOWNLOADS), fileName), result)
            }
        }
    }

    /** Creates the entry in Downloads, hidden from other apps until it is written. */
    private suspend fun createDownload() : Uri = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI
        //Replace the file from an earlier run instead of adding a numbered copy
        resolver.delete(collection, "${MediaStore.MediaColumns.DISPLAY_NAME} = ?", arrayOf(fileName))
        resolver.insert(collection, ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }) ?: throw IllegalStateException("Cannot create $fileName in Downloads")
    }

    private suspend fun publish(uri: Uri) = withContext(Dispatchers.IO) {
        context.contentResolver.update(uri, ContentValues().apply {
            put(MediaStore.MediaColumns.IS_PENDING, 0)
        }, null, null)
    }
}
