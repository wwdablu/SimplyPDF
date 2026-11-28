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
     * The edges of the cells are rounded rather than each width, so a row adding up to 100% is
     * exactly as wide as the page, and cells that start at the same percentage in different rows
     * start at the same pixel, keeping the borders of the table straight.
     *
     * @param widthPercents Width of each cell in the row, in percent
     * @param reservedPercent Width already taken in this row by cells from rows above that span
     * into it, in percent, assumed to be at the start of the row. It counts towards the total but
     * gets no width here.
     * @return Width of each cell in pixels, in the same order. Ignored cells are 0.
     */
    @JvmOverloads
    fun resolveRowWidths(widthPercents: List<Int>, reservedPercent: Int = 0): List<Int> {
        val covered = if (reservedPercent > 0) listOf(PercentRange(0, reservedPercent.toLong())) else emptyList()
        return resolveRowLayout(widthPercents, covered).map { it.width }
    }

    /** A range of the row in percent: where it starts and how wide it is. */
    internal class PercentRange(val start: Long, val width: Long) {
        val end get() = start + width
    }

    /** A cell of a row: where it starts in percent, and its width in pixels. */
    internal class ResolvedCell(val start: Long, val width: Int)

    /**
     * Lays out a row whose cells may sit next to merged cells from the rows above. The cells are
     * placed left to right in percent, skipping the ranges still [covered] by merged cells, the
     * same way the table places them in pixels. Each edge is then rounded to a pixel, so the
     * cells line up with the merged cells and with the cells of the other rows.
     *
     * @param widthPercents Width of each cell in the row, in percent
     * @param covered Ranges of the row, in percent, still covered by merged cells from above
     * @return For each cell, its start in percent (-1 for an ignored cell) and its width in pixels
     */
    internal fun resolveRowLayout(widthPercents: List<Int>, covered: List<PercentRange>): List<ResolvedCell> {

        val total = widthPercents.filter { it > 0 }.sumOf { it.toLong() } + covered.sumOf { it.width }
        val scaleTo = maxOf(total, 100L)
        val pageWidth = simplyPdfDocument.usablePageWidth.toLong()

        fun edge(percent: Long) : Int = (pageWidth * percent / scaleTo).toInt()

        var cursor = 0L
        return widthPercents.map { percent ->
            if (percent <= 0) {
                ResolvedCell(-1, 0)
            } else {
                //Skip the ranges taken by merged cells from the rows above
                var range = covered.firstOrNull { cursor >= it.start && cursor < it.end }
                while (range != null) {
                    cursor = range.end
                    range = covered.firstOrNull { cursor >= it.start && cursor < it.end }
                }
                val start = cursor
                cursor += percent
                ResolvedCell(start, edge(cursor) - edge(start))
            }
        }
    }
}
