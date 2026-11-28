package com.wwdablu.soumya.simplypdf.composers

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import com.wwdablu.soumya.simplypdf.SimplyPdfDocument
import com.wwdablu.soumya.simplypdf.composers.properties.TableProperties
import com.wwdablu.soumya.simplypdf.composers.properties.cell.Cell

class TableComposer(simplyPdfDocument: SimplyPdfDocument) : GroupComposer(simplyPdfDocument) {

    private val borderPainter = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun getTypeHandler(): String = "table"

    /**
     * Draws the table. Cells with a width of 0 or less are ignored, and a row left without any
     * cells is not drawn. A cell with a [Cell.rowSpan] above 1 covers that many rows; the rows
     * below it leave out a cell at its position.
     *
     * @param cellList Rows of the table, each a list of its cells
     * @param properties TableProperties to use
     */
    fun draw(cellList: List<List<Cell>>, properties: TableProperties) {

        val rows = cellList
            .map { row -> row.filter { it.width > 0 } }
            .filter { it.isNotEmpty() }

        if (rows.isEmpty()) {
            return
        }

        //Cells need the document to resolve their size, such as MATCH_PARENT
        rows.forEach { row -> row.forEach { it.setDocument(simplyPdfDocument) } }

        val rowCount = rows.size
        var alignTranslate = 0

        //If center aligned is set, then render it
        if(properties.align == TableProperties.ALIGN_CENTER) {
            val maxWidth = getMaxWidth(rows)

            if (maxWidth < simplyPdfDocument.usablePageWidth) {
                alignTranslate = (simplyPdfDocument.usablePageWidth - maxWidth) / 2
            }
        }

        val placed = placeCells(rows)

        var rowIndex = 0
        while (rowIndex < rowCount) {

            val groupEnd = groupEnd(placed, rowIndex)
            val first = rowIndex

            if (groupEnd == rowIndex && placed.none { it.firstRow == rowIndex && it.lastRow > rowIndex }) {
                //A row without merged cells: drawn as before
                val row = rows[rowIndex]
                drawBlock(getLargestCellSize(row), row.flatMap { it.lineBounds() }) { offset, height, clip ->
                    drawRowPart(row, offset, height, clip, alignTranslate, first, rowCount, properties)
                }
            } else {
                //Rows joined by merged cells are drawn together as one group
                val group = RowGroup(placed.filter { it.firstRow in first..groupEnd }, first, groupEnd)
                drawBlock(group.height, group.lineBounds()) { offset, height, clip ->
                    drawGroupPart(group, offset, height, clip, alignTranslate, rowCount, properties)
                }
            }

            rowIndex = groupEnd + 1
        }
    }

    /** A cell placed in the table: its position from the left of the table and the rows it covers. */
    internal class PlacedCell(val cell: Cell, val x: Int, val width: Int, val firstRow: Int, val lastRow: Int)

    /**
     * Places every cell of the table. Cells of a row are placed left to right; a position still
     * covered by a merged cell from a row above is skipped, so the next cell is placed after it.
     */
    internal fun placeCells(rows: List<List<Cell>>) : List<PlacedCell> {

        val placed = mutableListOf<PlacedCell>()

        rows.forEachIndexed { rowIndex, row ->
            var x = 0
            row.forEach { cell ->
                //Skip the positions taken by merged cells from the rows above
                var covering = placed.firstOrNull { it.covers(rowIndex, x) }
                while (covering != null) {
                    x = covering.x + covering.width
                    covering = placed.firstOrNull { it.covers(rowIndex, x) }
                }

                val width = cell.getCellWidth()
                val lastRow = (rowIndex + cell.rowSpan - 1).coerceAtMost(rows.size - 1)
                placed.add(PlacedCell(cell, x, width, rowIndex, lastRow))
                x += width
            }
        }
        return placed
    }

    private fun PlacedCell.covers(row: Int, position: Int) : Boolean =
        firstRow < row && row <= lastRow && position >= x && position < x + width

    /** Last row of the group starting at [first]: rows joined by merged cells belong together. */
    private fun groupEnd(placed: List<PlacedCell>, first: Int) : Int {
        var end = first
        var row = first
        while (row <= end) {
            placed.filter { it.firstRow == row }.forEach { end = maxOf(end, it.lastRow) }
            row++
        }
        return end
    }

    /**
     * Rows joined by merged cells. Each row is as tall as its tallest cell that is not merged;
     * when a merged cell needs more room than the rows it covers, its last row grows.
     */
    private inner class RowGroup(val cells: List<PlacedCell>, val firstRow: Int, val lastRow: Int) {

        /** Height of each row of the group, and its top measured from the top of the group. */
        val rowHeights = IntArray(lastRow - firstRow + 1)
        val rowTops = IntArray(lastRow - firstRow + 1)
        val height: Int

        init {
            cells.filter { it.firstRow == it.lastRow }.forEach {
                val index = it.firstRow - firstRow
                rowHeights[index] = maxOf(rowHeights[index], it.cell.getCellHeight())
            }
            cells.filter { it.lastRow > it.firstRow }.sortedBy { it.lastRow - it.firstRow }.forEach {
                val covered = (it.firstRow..it.lastRow).sumOf { row -> rowHeights[row - firstRow] }
                val needed = it.cell.getCellHeight()
                if (covered < needed) {
                    rowHeights[it.lastRow - firstRow] += needed - covered
                }
            }
            for (index in 1 until rowTops.size) {
                rowTops[index] = rowTops[index - 1] + rowHeights[index - 1]
            }
            height = rowHeights.sum()
        }

        fun top(cell: PlacedCell) = rowTops[cell.firstRow - firstRow]

        fun bottom(cell: PlacedCell) = rowTops[cell.lastRow - firstRow] + rowHeights[cell.lastRow - firstRow]

        /** Lines of text of every cell, measured from the top of the group. */
        fun lineBounds() : List<Pair<Int, Int>> = cells.flatMap { placedCell ->
            placedCell.cell.lineBounds().map { (top, bottom) -> top + top(placedCell) to bottom + top(placedCell) }
        }

        /** Whether the right edge of the cell is the right edge of the table in the rows it covers. */
        fun isRightmost(cell: PlacedCell) : Boolean {
            val right = cell.x + cell.width
            return cells.none { it !== cell && it.firstRow <= cell.lastRow && it.lastRow >= cell.firstRow &&
                    it.x + it.width > right }
        }
    }

    /**
     * Draws a row or a group of rows [height] tall at the current position. It moves to a new page
     * if it fits there but not in the space left on this page. If it is taller than a page it is
     * split, as many pages as needed, starting in the space left on the current page; each part
     * ends at a line of text where possible, so that lines are not cut in half.
     *
     * @param draw Draws the part from the given offset down, of the given height, clipping the
     * rest away when asked to
     */
    private fun drawBlock(height: Int, lines: List<Pair<Int, Int>>,
                          draw: (offset: Int, height: Int, clip: Boolean) -> Unit) {

        val document = simplyPdfDocument

        //Move to a new page if it fits there but not in the space left on this page
        if (!canFitContentInPage(height) && !document.isAtPageStart && height <= document.newPageSpace) {
            document.continueOnNewPage()
            document.insertEmptyLines(1)
        }

        if (canFitContentInPage(height)) {
            draw(0, height, false)
            document.addContentHeight(height)
            return
        }

        //Taller than a page: draw it in parts
        var offset = 0
        while (offset < height) {

            val space = document.usablePageHeight - document.pageContentHeight
            var part = minOf(height - offset, space)

            if (part < height - offset) {
                val breakAt = lineSafeBreak(lines, offset, offset + part)
                if (breakAt > offset) {
                    part = breakAt - offset
                } else if (!document.isAtPageStart) {
                    //No whole line fits in the space left: continue on a new page
                    document.continueOnNewPage()
                    document.insertEmptyLines(1)
                    continue
                }
                //Otherwise a line taller than the page: cut through it so the table moves on
            }

            if (part <= 0) {
                //No room at all, even at the start of a page: draw the rest so the table moves on
                part = height - offset
            }

            draw(offset, part, true)
            offset += part

            if (offset < height) {
                //Adding the height can start a new page by itself when the page is full
                val page = document.currentPageNumber
                document.addContentHeight(part)
                if (document.currentPageNumber == page) {
                    document.continueOnNewPage()
                }
                document.insertEmptyLines(1)
            } else {
                document.addContentHeight(part)
            }
        }
    }

    /**
     * Draws the part of the row from [offset] down, [height] tall, at the current position. When
     * [clip] is set, the rest of the row is clipped away.
     */
    private fun drawRowPart(row: List<Cell>, offset: Int, height: Int, clip: Boolean,
                            alignTranslate: Int, rowIndex: Int, rowCount: Int,
                            properties: TableProperties) {

        val canvas = pageCanvas
        canvas.save()
        if (clip) {
            val top = simplyPdfDocument.pageContentHeight.toFloat()
            canvas.clipRect(0f, top, simplyPdfDocument.currentPage.info.pageWidth.toFloat(), top + height)
            canvas.translate(0f, -offset.toFloat())
        }

        var bitmapXTranslate = simplyPdfDocument.startMargin + alignTranslate
        row.forEach { cell ->
            cell.apply {
                render(bitmapXTranslate)
                bitmapXTranslate += getCellWidth()
            }
        }
        canvas.restore()

        if(properties.drawBorder) {
            drawBorders(canvas, height.toFloat(), alignTranslate, rowIndex, rowCount, row, properties)
        }
    }

    /**
     * Draws the part of the group from [offset] down, [height] tall, at the current position. Each
     * cell is drawn at the top of its first row, and has its own borders, so that no border runs
     * across a merged cell. When [clip] is set, the rest of the group is clipped away and the part
     * is closed with a border at the page break.
     */
    private fun drawGroupPart(group: RowGroup, offset: Int, height: Int, clip: Boolean,
                              alignTranslate: Int, rowCount: Int, properties: TableProperties) {

        val canvas = pageCanvas
        val top = simplyPdfDocument.pageContentHeight.toFloat()
        val left = (simplyPdfDocument.startMargin + alignTranslate).toFloat()

        canvas.save()
        if (clip) {
            canvas.clipRect(0f, top, simplyPdfDocument.currentPage.info.pageWidth.toFloat(), top + height)
            canvas.translate(0f, -offset.toFloat())
        }

        group.cells.forEach {
            canvas.save()
            canvas.translate(0f, group.top(it).toFloat())
            it.cell.render(left.toInt() + it.x)
            canvas.restore()
        }

        if (properties.drawBorder) {
            applyBorderPaint(properties)
            group.cells.forEach {
                drawCellBorders(canvas, properties,
                    left + it.x, top + group.top(it), left + it.x + it.width, top + group.bottom(it),
                    isFirstColumn = it.x == 0, isLastColumn = group.isRightmost(it),
                    isFirstRow = it.firstRow == 0, isLastRow = it.lastRow == rowCount - 1)
            }
        }
        canvas.restore()

        //Close each part of a split group with a border at the page break
        if (clip && properties.drawBorder) {
            val right = left + group.cells.maxOf { it.x + it.width }
            if (offset > 0 && hasHorizontalEdge(properties, isOuter = false)) {
                canvas.drawLine(left, top, right, top, borderPainter)
            }
            if (offset + height < group.height && hasHorizontalEdge(properties, isOuter = false)) {
                canvas.drawLine(left, top + height, right, top + height, borderPainter)
            }
        }
    }

    /** Draws the borders of one cell, following the border style like the rows of the table do. */
    private fun drawCellBorders(canvas: Canvas, properties: TableProperties,
                                left: Float, top: Float, right: Float, bottom: Float,
                                isFirstColumn: Boolean, isLastColumn: Boolean,
                                isFirstRow: Boolean, isLastRow: Boolean) {

        //The left border is drawn by the first column only; other cells share their neighbour's right border
        if (isFirstColumn && hasVerticalEdge(properties, isOuter = true)) {
            canvas.drawLine(left, top, left, bottom, borderPainter)
        }
        if (hasHorizontalEdge(properties, isOuter = isFirstRow)) {
            canvas.drawLine(left, top, right, top, borderPainter)
        }
        if (hasVerticalEdge(properties, isOuter = isLastColumn)) {
            canvas.drawLine(right, top, right, bottom, borderPainter)
        }
        if (hasHorizontalEdge(properties, isOuter = isLastRow)) {
            canvas.drawLine(right, bottom, left, bottom, borderPainter)
        }
    }

    private fun hasVerticalEdge(prop: TableProperties, isOuter: Boolean) : Boolean =
        prop.hasBorder(TableProperties.BORDER_ALL) || prop.hasBorder(TableProperties.BORDER_VERTICAL) ||
                (prop.hasBorder(TableProperties.BORDER_INNER) && !isOuter) ||
                (prop.hasBorder(TableProperties.BORDER_OUTER) && isOuter)

    private fun hasHorizontalEdge(prop: TableProperties, isOuter: Boolean) : Boolean =
        prop.hasBorder(TableProperties.BORDER_ALL) || prop.hasBorder(TableProperties.BORDER_HORIZONTAL) ||
                (prop.hasBorder(TableProperties.BORDER_INNER) && !isOuter) ||
                (prop.hasBorder(TableProperties.BORDER_OUTER) && isOuter)

    /**
     * Moves a break at [to] up to the top of any line of text it would cut, but not above [from].
     * Lines that already start above [from] cannot be kept whole and are ignored.
     *
     * @return The break, or [from] or less if no line boundary is available
     */
    private fun lineSafeBreak(allLines: List<Pair<Int, Int>>, from: Int, to: Int) : Int {

        val lines = allLines.filter { (top, _) -> top > from }
        var breakAt = to
        var moved = true
        while (moved) {
            moved = false
            lines.forEach { (top, bottom) ->
                if (top < breakAt && bottom > breakAt) {
                    breakAt = top
                    moved = true
                }
            }
        }
        return breakAt
    }

    private fun getLargestCellSize(rowCellList: List<Cell>) : Int {

        var largestHeight = 0
        rowCellList.forEach {
            it.setDocument(simplyPdfDocument)
            largestHeight = largestHeight.coerceAtLeast(it.getCellHeight())
        }
        return largestHeight
    }

    private fun drawBorders(canvas: Canvas,
                            maxHeight: Float,
                            xTranslate: Int,
                            rowIndex: Int,
                            rowCount: Int,
                            rowCellList: List<Cell>,
                            tableProperties: TableProperties) {

        applyBorderPaint(tableProperties)

        canvas.save()
        canvas.translate(simplyPdfDocument.startMargin.toFloat() + xTranslate,
            simplyPdfDocument.pageContentHeight.toFloat())

        var colIndex: Int = 0

        rowCellList.forEach { cell ->
            //Left border
            if (colIndex == 0 && canDrawLeftBorder(tableProperties, rowIndex, rowCount, colIndex, rowCellList.size)) {
                canvas.drawLine(0f, 0f, 0f, maxHeight, borderPainter)
            }

            //Top border
            if(canDrawTopBorder(tableProperties, rowIndex, rowCount, colIndex, rowCellList.size)) {
                canvas.drawLine(
                    0f, 0f, cell.getCellWidth().toFloat(),
                    0f, borderPainter
                )
            }

            //Right border
            if(canDrawRightBorder(tableProperties, rowIndex, rowCount, colIndex, rowCellList.size)) {
                canvas.drawLine(
                    cell.getCellWidth().toFloat(), 0f,
                    cell.getCellWidth().toFloat(), maxHeight, borderPainter
                )
            }

            //Bottom border
            if(canDrawBottomBorder(tableProperties, rowIndex, rowCount, colIndex, rowCellList.size)) {
                canvas.drawLine(
                    cell.getCellWidth().toFloat(), maxHeight,
                    0f, maxHeight, borderPainter
                )
            }

            colIndex++
            canvas.translate(cell.getCellWidth().toFloat(), 0f)
        }

        canvas.restore()
    }

    /**
     * Sets up the border paint. A border width of 0 draws hairlines, the thinnest line the output
     * can show. A wider border is centered on the edges of the cells, so the cells do not move, and
     * has square ends so that borders meet at the corners without a gap.
     */
    private fun applyBorderPaint(properties: TableProperties) {
        borderPainter.color = Color.parseColor(properties.borderColor)
        borderPainter.strokeWidth = properties.borderWidth.coerceAtLeast(0).toFloat()
        borderPainter.strokeCap = if (properties.borderWidth > 0) Paint.Cap.SQUARE else Paint.Cap.BUTT
    }

    private fun TableProperties.hasBorder(flag: Int): Boolean = (borderStyle and flag) == flag

    private fun canDrawLeftBorder(prop: TableProperties,
                                  rowIndex: Int,
                                  rowCount: Int,
                                  colIndex: Int,
                                  colCount: Int) : Boolean {

        if(prop.hasBorder(TableProperties.BORDER_ALL) ||
            prop.hasBorder(TableProperties.BORDER_VERTICAL)) {
            return true
        }

        if(prop.hasBorder(TableProperties.BORDER_INNER) && colIndex != 0) {
            return true
        }

        return prop.hasBorder(TableProperties.BORDER_OUTER) &&
                colIndex == 0
    }

    private fun canDrawRightBorder(prop: TableProperties,
                                  rowIndex: Int,
                                  rowCount: Int,
                                  colIndex: Int,
                                  colCount: Int) : Boolean {

        if(prop.hasBorder(TableProperties.BORDER_ALL) ||
            prop.hasBorder(TableProperties.BORDER_VERTICAL)) {
            return true
        }

        if(prop.hasBorder(TableProperties.BORDER_INNER) &&
            colIndex != colCount - 1) {
            return true
        }

        return prop.hasBorder(TableProperties.BORDER_OUTER) &&
                colIndex == colCount - 1
    }

    private fun canDrawTopBorder(prop: TableProperties,
                                 rowIndex: Int,
                                 rowCount: Int,
                                 colIndex: Int,
                                 colCount: Int) : Boolean {

        if(prop.hasBorder(TableProperties.BORDER_ALL) ||
            prop.hasBorder(TableProperties.BORDER_HORIZONTAL)) {
            return true
        }

        if(prop.hasBorder(TableProperties.BORDER_INNER) && rowIndex != 0) {
            return true
        }

        return prop.hasBorder(TableProperties.BORDER_OUTER) &&
                rowIndex == 0
    }

    private fun canDrawBottomBorder(prop: TableProperties,
                                 rowIndex: Int,
                                 rowCount: Int,
                                 colIndex: Int,
                                 colCount: Int) : Boolean {

        if(prop.hasBorder(TableProperties.BORDER_ALL) ||
            prop.hasBorder(TableProperties.BORDER_HORIZONTAL)) {
            return true
        }

        if(prop.hasBorder(TableProperties.BORDER_INNER) &&
            rowIndex != rowCount - 1) {
            return true
        }

        return prop.hasBorder(TableProperties.BORDER_OUTER) &&
                rowIndex == rowCount - 1
    }

    /**
     * Width of the widest row, using the resolved width of each cell so that MATCH_PARENT counts
     * as the usable page width. Summed as a Long so that wide rows cannot overflow.
     */
    internal fun getMaxWidth(cellList: List<List<Cell>>) : Int {
        val maxWidth = cellList.maxOfOrNull { row -> row.sumOf { it.getCellWidth().toLong() } } ?: 0L
        return maxWidth.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    }
}