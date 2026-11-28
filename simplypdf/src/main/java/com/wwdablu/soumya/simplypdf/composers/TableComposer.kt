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
     * cells is not drawn.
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

        var largestHeight: Int
        var rowIndex = 0
        val rowCount = rows.size
        var alignTranslate = 0

        //If center aligned is set, then render it
        if(properties.align == TableProperties.ALIGN_CENTER) {
            val maxWidth = getMaxWidth(rows)

            if (maxWidth < simplyPdfDocument.usablePageWidth) {
                alignTranslate = (simplyPdfDocument.usablePageWidth - maxWidth) / 2
            }
        }

        rows.forEach { rowCellList ->

            largestHeight = getLargestCellSize(rowCellList)

            //Move to a new page if the row fits there but not in the space left on this page
            if (!canFitContentInPage(largestHeight) && !simplyPdfDocument.isAtPageStart &&
                largestHeight <= simplyPdfDocument.newPageSpace) {
                simplyPdfDocument.continueOnNewPage()
                simplyPdfDocument.insertEmptyLines(1)
            }

            if (canFitContentInPage(largestHeight)) {
                drawRowPart(rowCellList, 0, largestHeight, false, alignTranslate, rowIndex,
                    rowCount, properties)
                simplyPdfDocument.addContentHeight(largestHeight)
            } else {
                drawSplitRow(rowCellList, largestHeight, alignTranslate, rowIndex, rowCount, properties)
            }

            rowIndex++
        }
    }

    /**
     * Draws a row taller than a page in parts, as many pages as needed, starting in the space left
     * on the current page. Each part has the row's borders. A part ends at a line of text where
     * possible, so that lines are not cut in half; only an image, or a single line taller than a
     * page, is cut.
     */
    private fun drawSplitRow(row: List<Cell>, rowHeight: Int, alignTranslate: Int, rowIndex: Int,
                             rowCount: Int, properties: TableProperties) {

        val document = simplyPdfDocument
        var offset = 0

        while (offset < rowHeight) {

            val space = document.usablePageHeight - document.pageContentHeight
            var part = minOf(rowHeight - offset, space)

            if (part < rowHeight - offset) {
                val breakAt = lineSafeBreak(row, offset, offset + part)
                if (breakAt > offset) {
                    part = breakAt - offset
                } else if (!document.isAtPageStart) {
                    //No whole line fits in the space left: continue on a new page
                    document.continueOnNewPage()
                    document.insertEmptyLines(1)
                    continue
                }
                //Otherwise a line taller than the page: cut through it so the row moves on
            }

            if (part <= 0) {
                //No room at all, even at the start of a page: draw the rest so the row moves on
                part = rowHeight - offset
            }

            drawRowPart(row, offset, part, true, alignTranslate, rowIndex, rowCount, properties)
            offset += part

            if (offset < rowHeight) {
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
     * Moves a break at [to] up to the top of any line of text it would cut, in any cell of the
     * row, but not above [from]. Lines that already start above [from] cannot be kept whole and
     * are ignored.
     *
     * @return The break, or [from] or less if no line boundary is available
     */
    private fun lineSafeBreak(row: List<Cell>, from: Int, to: Int) : Int {

        val lines = row.flatMap { it.lineBounds() }.filter { (top, _) -> top > from }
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

        borderPainter.color = Color.parseColor(tableProperties.borderColor)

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