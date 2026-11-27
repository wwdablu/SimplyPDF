package com.wwdablu.soumya.simplypdf.composers

import com.wwdablu.soumya.simplypdf.SimplyPdfDocument

abstract class GroupComposer(simplyPdfDocument: SimplyPdfDocument) : Composer(simplyPdfDocument) {

    /**
     * Converts a cell width given as a percentage of the usable page width into pixels.
     *
     * @param widthPercent Width of the cell in percent. Values outside 0 to 100 are clamped.
     * @return Width of the cell in pixels
     */
    fun resolveCellWidth(widthPercent: Int): Int {
        return simplyPdfDocument.usablePageWidth * widthPercent.coerceIn(0, 100) / 100
    }
}