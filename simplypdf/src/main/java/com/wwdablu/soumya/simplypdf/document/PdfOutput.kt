package com.wwdablu.soumya.simplypdf.document

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.FileNotFoundException
import java.io.OutputStream

/**
 * Where the finished PDF is written.
 */
internal sealed class PdfOutput {

    /** A file, written directly. */
    class ToFile(val file: File) : PdfOutput()

    /** A stream owned by the caller: written and flushed, but not closed. */
    class ToStream(val stream: OutputStream) : PdfOutput()

    /** A content or file Uri, such as one from MediaStore or the Storage Access Framework. */
    class ToUri(val uri: Uri) : PdfOutput()

    /**
     * Opens a [ToUri] for writing, replacing what is there. Not every provider supports the
     * truncating "wt" mode, so plain "w" is used when it is refused.
     */
    fun openUri(context: Context, uri: Uri) : OutputStream {
        val resolver = context.contentResolver
        val stream = try {
            resolver.openOutputStream(uri, "wt")
        } catch (e: FileNotFoundException) {
            null
        } catch (e: IllegalArgumentException) {
            null
        } ?: resolver.openOutputStream(uri, "w")
        return stream ?: throw FileNotFoundException("Cannot open $uri for writing")
    }
}
