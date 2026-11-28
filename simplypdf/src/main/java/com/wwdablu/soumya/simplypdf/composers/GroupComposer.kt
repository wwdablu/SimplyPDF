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

    /**
     * Converts the percentage widths of all the cells in one row into pixels.
     *
     * - A cell with a width of 0% or less is ignored and gets a width of 0.
     * - If the remaining widths add up to 100% or less, each cell gets its share of the usable
     *   page width.
     * - If they add up to more than 100%, every cell is shrunk in proportion so that the row is
     *   exactly as wide as the usable page width. For example 60% and 80% become about 43% and 57%.
     *
     * @param widthPercents Width of each cell in the row, in percent
     * @param reservedPercent Width already taken in this row by cells from rows above that span
     * into it, in percent. It counts towards the total but gets no width here.
     * @return Width of each cell in pixels, in the same order. Ignored cells are 0.
     */
    @JvmOverloads
    fun resolveRowWidths(widthPercents: List<Int>, reservedPercent: Int = 0): List<Int> {
        val total = widthPercents.filter { it > 0 }.sumOf { it.toLong() } +
                reservedPercent.coerceAtLeast(0)
        val scaleTo = maxOf(total, 100L)
        val pageWidth = simplyPdfDocument.usablePageWidth.toLong()

        return widthPercents.map { percent ->
            if (percent <= 0) 0 else (pageWidth * percent / scaleTo).toInt()
        }
    }
}
