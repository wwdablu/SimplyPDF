package com.wwdablu.soumya.simplypdf.document

import android.graphics.Color
import android.print.PrintAttributes
import androidx.annotation.ColorInt

class DocumentInfo internal constructor() {
    enum class ColorMode {
        MONO, COLOR
    }

    enum class Orientation {
        PORTRAIT, LANDSCAPE
    }

    var paperSize: PrintAttributes.MediaSize = PrintAttributes.MediaSize.ISO_A4
        get() {
            return if (orientation == Orientation.PORTRAIT) field else field.asLandscape()
        }

    var colorMode: ColorMode = ColorMode.COLOR
    var margins: Margin = Margin.default
    var orientation: Orientation = Orientation.PORTRAIT

    /**
     * Background color of pages created with [com.wwdablu.soumya.simplypdf.SimplyPdfDocument.newPage]
     * without a color, and of the first page unless it has its own color. Pages that SimplyPDF
     * creates by itself, because content did not fit, keep the color of the page the content
     * continues from. Can be changed at any time; it applies to the pages created after that.
     */
    @ColorInt
    var pageBackgroundColor: Int = Color.WHITE

    /**
     * Document properties, such as the title and author, written into the PDF. Nothing is written
     * when this is null.
     */
    var metadata: DocumentMetadata? = null

    /*
     *
     * --- STOP ---
     *     ANYTHING BELOW IS MAINTAINED INTERNALLY BY SIMPLY PDF AND IS NOT EXPOSED
     * --- STOP ---
     *
     */
    fun resolveColorMode(): Int {
        return when (colorMode) {
            ColorMode.COLOR -> PrintAttributes.COLOR_MODE_COLOR
            ColorMode.MONO -> PrintAttributes.COLOR_MODE_MONOCHROME
        }
    }
}