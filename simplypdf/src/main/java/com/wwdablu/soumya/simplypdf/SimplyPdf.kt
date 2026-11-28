package com.wwdablu.soumya.simplypdf

import android.content.Context
import android.net.Uri
import android.print.PrintAttributes
import androidx.annotation.ColorInt
import com.wwdablu.soumya.simplypdf.document.DocumentInfo
import com.wwdablu.soumya.simplypdf.document.DocumentInfo.ColorMode
import com.wwdablu.soumya.simplypdf.document.DocumentMetadata
import com.wwdablu.soumya.simplypdf.document.Margin
import com.wwdablu.soumya.simplypdf.document.PageModifier
import com.wwdablu.soumya.simplypdf.jsonengine.SimplyJson
import com.wwdablu.soumya.simplypdf.jsonengine.base.ComposerConverter
import com.wwdablu.soumya.simplypdf.jsonengine.base.PageConverter
import com.wwdablu.soumya.simplypdf.document.FontSource
import com.wwdablu.soumya.simplypdf.document.PageFooter
import com.wwdablu.soumya.simplypdf.document.PdfOutput
import java.io.File
import java.io.OutputStream

class SimplyPdf private constructor(private val context: Context, output: PdfOutput) {

    private val document: SimplyPdfDocument = SimplyPdfDocument(context, output)

    private var firstPageBgColor: Int? = null

    private var pageFooter: PageFooter? = null

    fun colorMode(colorMode: ColorMode): SimplyPdf {
        document.documentInfo.colorMode = colorMode
        return this
    }

    fun margin(margins: Margin): SimplyPdf {
        document.documentInfo.margins = margins
        return this
    }

    fun paperSize(paperSize: PrintAttributes.MediaSize): SimplyPdf {
        document.documentInfo.paperSize = paperSize
        return this
    }

    fun paperOrientation(orientation: DocumentInfo.Orientation): SimplyPdf {
        document.documentInfo.orientation = orientation
        return this
    }

    /**
     * Background color of the first page only. Without it, the first page has the
     * [pageBackgroundColor].
     */
    fun firstPageBackgroundColor(@ColorInt bgColor: Int) : SimplyPdf {
        firstPageBgColor = bgColor
        return this
    }

    /**
     * Background color of every page: the first page unless [firstPageBackgroundColor] is set,
     * and pages created with [SimplyPdfDocument.newPage] without a color. Pages that SimplyPDF
     * creates by itself, because content did not fit, keep the color of the page the content
     * continues from. Defaults to white.
     */
    fun pageBackgroundColor(@ColorInt bgColor: Int) : SimplyPdf {
        document.documentInfo.pageBackgroundColor = bgColor
        return this
    }

    /**
     * Sets the document properties, such as the title and author, that PDF viewers show for the
     * document. They are written into the PDF when [SimplyPdfDocument.finish] is called.
     */
    fun metadata(metadata: DocumentMetadata) : SimplyPdf {
        document.documentInfo.metadata = metadata
        return this
    }

    fun pageModifier(pageModifier: PageModifier) : SimplyPdf {
        document.pageModifiers.add(pageModifier)
        return this
    }

    /**
     * Footer drawn at the bottom of every page, such as page numbers. Content stops above it.
     */
    fun pageFooter(footer: PageFooter) : SimplyPdf {
        pageFooter = footer
        return this
    }

    /**
     * Registers a font under a name, for text whose [com.wwdablu.soumya.simplypdf.composers.properties.TextProperties.font] is that name. The glyphs
     * the document uses are embedded in the PDF.
     *
     * @throws IllegalArgumentException if the font is missing or is not a font file
     */
    fun font(name: String, source: FontSource) : SimplyPdf {
        document.fonts.register(name, source)
        return this
    }

    fun build(): SimplyPdfDocument {
        document.build(context, firstPageBgColor)
        pageFooter?.let { document.pageFooter = it }
        return document
    }

    companion object {
        @kotlin.jvm.JvmStatic
        fun with(context: Context, outputPdf: File): SimplyPdf {
            return SimplyPdf(context, PdfOutput.ToFile(outputPdf))
        }

        /**
         * Writes the PDF to a stream when [SimplyPdfDocument.finish] is called. The stream is
         * flushed but not closed; closing it is up to the caller.
         */
        @kotlin.jvm.JvmStatic
        fun with(context: Context, outputStream: OutputStream): SimplyPdf {
            return SimplyPdf(context, PdfOutput.ToStream(outputStream))
        }

        /**
         * Writes the PDF to a Uri when [SimplyPdfDocument.finish] is called, such as one from
         * MediaStore or the Storage Access Framework, replacing what is there. SimplyPDF opens
         * and closes the stream for it.
         */
        @kotlin.jvm.JvmStatic
        fun with(context: Context, outputUri: Uri): SimplyPdf {
            return SimplyPdf(context, PdfOutput.ToUri(outputUri))
        }

        @kotlin.jvm.JvmStatic
        suspend fun usingJson(
            context: Context,
            simplyPdfDocument: SimplyPdfDocument,
            payload: String,
            pageConverters: List<PageConverter>? = null,
            composerConverters: List<ComposerConverter>? = null
        ) {
            SimplyJson(context, payload).generateWith(simplyPdfDocument,
                pageConverters, composerConverters)
        }

        @JvmStatic
        suspend fun usingJson(
            context: Context,
            outputPdf: File,
            payload: String,
            pageConverters: List<PageConverter>? = null,
            composerConverters: List<ComposerConverter>? = null
        ) {
            SimplyJson(context, payload).generateWith(with(context, outputPdf),
                pageConverters, composerConverters)
        }

        /** Generates the PDF from the JSON payload into a stream, which is flushed but not closed. */
        @JvmStatic
        suspend fun usingJson(
            context: Context,
            outputStream: OutputStream,
            payload: String,
            pageConverters: List<PageConverter>? = null,
            composerConverters: List<ComposerConverter>? = null
        ) {
            SimplyJson(context, payload).generateWith(with(context, outputStream),
                pageConverters, composerConverters)
        }

        /** Generates the PDF from the JSON payload into a Uri, replacing what is there. */
        @JvmStatic
        suspend fun usingJson(
            context: Context,
            outputUri: Uri,
            payload: String,
            pageConverters: List<PageConverter>? = null,
            composerConverters: List<ComposerConverter>? = null
        ) {
            SimplyJson(context, payload).generateWith(with(context, outputUri),
                pageConverters, composerConverters)
        }
    }
}