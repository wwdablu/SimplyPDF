package com.wwdablu.soumya.simplypdf.composers.properties.cell

import android.graphics.Bitmap
import com.wwdablu.soumya.simplypdf.composers.properties.ImageProperties

class ImageCell(private val bitmap: Bitmap,
                private val properties: ImageProperties,
                width: Int) : Cell(width) {

    override fun getCellHeight(): Int {
        return if(!isDocumentSet()) {
            0
        } else {
            getDrawnSize().second + (yMargin * 2)
        }
    }

    override fun getCellWidth() = if(!isDocumentSet()) 0
        else if (width == MATCH_PARENT) simplyPdfDocument.usablePageWidth
        else width

    /**
     * Width of the bitmap as it is drawn in the cell, after being shrunk to fit if needed.
     */
    override fun getContentWidth(): Int = if(!isDocumentSet()) 0 else getDrawnSize().first

    override fun render(xTranslate: Int): Boolean {
        if(!isDocumentSet()) return false
        simplyPdfDocument.image.drawBitmap(bitmap, properties, xMargin, yMargin,
            xTranslate, this)
        return true
    }

    /**
     * Size of the bitmap once scaled to fit the cell between its x margins. This is the same width
     * ImageComposer scales the bitmap to when it draws it inside the cell.
     */
    private fun getDrawnSize(): Pair<Int, Int> =
        simplyPdfDocument.image.getScaledDimension(bitmap, getCellWidth() - (xMargin * 2))
}
