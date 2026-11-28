package com.wwdablu.soumya.simplypdfsample

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File

/**
 * Remembers the PDF the sample generated last, so it can be opened in a PDF viewer from the
 * "Open last generated PDF" button.
 */
object LastPdf {

    private var uri: Uri? = null

    /** Records a PDF written to a file and tells the user where it is. */
    fun saved(context: Context, file: File, success: Boolean) {
        if (success) {
            uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        }
        Toast.makeText(context, if (success) "PDF saved to ${file.absolutePath}" else "PDF failed",
            Toast.LENGTH_LONG).show()
    }

    /** Records a PDF written to a content Uri, such as one in Downloads. */
    fun saved(context: Context, contentUri: Uri, label: String, success: Boolean) {
        if (success) uri = contentUri
        Toast.makeText(context, if (success) "PDF saved to $label" else "PDF failed", Toast.LENGTH_LONG).show()
    }

    fun open(context: Context) {
        val pdf = uri ?: run {
            Toast.makeText(context, "Generate a PDF first", Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(pdf, "application/pdf")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        try {
            context.startActivity(Intent.createChooser(intent, "Open PDF"))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, "No app can open PDFs", Toast.LENGTH_SHORT).show()
        }
    }
}
