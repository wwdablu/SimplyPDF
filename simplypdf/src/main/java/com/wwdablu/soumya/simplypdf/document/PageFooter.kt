package com.wwdablu.soumya.simplypdf.document

import com.wwdablu.soumya.simplypdf.SimplyPdfDocument
import com.wwdablu.soumya.simplypdf.composers.properties.cell.Cell

/**
 * A footer drawn at the bottom of every page: one row of cells, placed side by side like a table
 * row without borders. Content on the page stops above the footer.
 *
 * The cells are asked for page by page, so they can show the page number:
 * ```
 * PageFooter { page -> listOf(TextCell("Page $page", properties, Cell.MATCH_PARENT)) }
 * ```
 * The total number of pages is not known while the pages are drawn, so "page X of Y" is not
 * possible.
 */
class PageFooter(private val content: Content) {

    /** The cells of the footer for a page. */
    fun interface Content {
        /** @param pageNumber Number of the page, starting at 1 */
        fun cells(pageNumber: Int) : List<Cell>
    }

    /** A footer that is the same on every page. */
    constructor(cells: List<Cell>) : this(Content { cells })

    /** Height of the footer, measured on the first page's cells. */
    internal fun height(document: SimplyPdfDocument) : Int =
        content.cells(1).onEach { prepare(it, document) }.maxOfOrNull { it.getCellHeight() } ?: 0

    /** Draws the footer of the page with its top at [top]. */
    internal fun render(document: SimplyPdfDocument, pageNumber: Int, top: Int) {
        val canvas = document.currentPage.canvas
        canvas.save()
        //Cells draw at the current position on the page, so move the canvas to the footer
        canvas.translate(0f, (top - document.pageContentHeight).toFloat())
        var x = document.startMargin
        content.cells(pageNumber).forEach { cell ->
            prepare(cell, document)
            cell.render(x)
            x += cell.getCellWidth()
        }
        canvas.restore()
    }

    private fun prepare(cell: Cell, document: SimplyPdfDocument) {
        cell.setDocument(document)
        cell.yMargin = 0
    }
}
