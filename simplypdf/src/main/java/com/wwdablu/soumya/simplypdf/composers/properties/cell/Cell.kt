package com.wwdablu.soumya.simplypdf.composers.properties.cell

import com.wwdablu.soumya.simplypdf.SimplyPdfDocument

abstract class Cell internal constructor(
    internal val width: Int
) {

    protected lateinit var simplyPdfDocument: SimplyPdfDocument

    var xMargin = 10
    var yMargin = 10

    /**
     * Number of rows the cell covers, merging it vertically with the cells below it. A cell with a
     * row span of 3 is as tall as the three rows together, and the next two rows leave out a cell
     * at its position: their cells are placed next to it. Its content is aligned to the top.
     * Values below 1 are treated as 1, and a span past the last row of the table is cut short.
     */
    var rowSpan: Int = 1
        set(value) {
            field = value.coerceAtLeast(1)
        }

    abstract fun getCellWidth() : Int
    abstract fun getCellHeight() : Int
    abstract fun getContentWidth() : Int
    abstract fun render(xTranslate: Int) : Boolean

    /**
     * Top and bottom of each line of text in the cell, measured from the top of the cell. A row
     * taller than a page is split between these lines rather than through them. Empty for cells
     * without text.
     */
    internal open fun lineBounds() : List<Pair<Int, Int>> = emptyList()

    internal fun setDocument(simplyPdfDocument: SimplyPdfDocument) {
        this.simplyPdfDocument = simplyPdfDocument
    }

    internal fun isDocumentSet() : Boolean = this::simplyPdfDocument.isInitialized

    companion object {
        const val MATCH_PARENT: Int = Int.MAX_VALUE
    }
}