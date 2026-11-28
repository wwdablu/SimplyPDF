package com.wwdablu.soumya.simplypdf

import android.content.Context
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
import java.io.File

class SimplyPdf private constructor(private val context: Context, outputPdf: File) {

    private val document: SimplyPdfDocument = SimplyPdfDocument(context, outputPdf)

    private var firstPageBgColor: Int? = null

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

    fun build(): SimplyPdfDocument {
        document.build(context, firstPageBgColor)
        return document
    }

    companion object {
        @kotlin.jvm.JvmStatic
        fun with(context: Context, outputPdf: File): SimplyPdf {
            return SimplyPdf(context, outputPdf)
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
            SimplyJson(context, payload).generateWith(SimplyPdf(context, outputPdf),
                pageConverters, composerConverters)
        }
    }
}