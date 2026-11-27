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

            if (!canFitContentInPage(largestHeight)) {
                simplyPdfDocument.newPage()
                simplyPdfDocument.insertEmptyLines(1)
            }

            var bitmapXTranslate = simplyPdfDocument.startMargin + alignTranslate
            rowCellList.forEach { cell ->
                cell.apply {
                    render(bitmapXTranslate)
                    bitmapXTranslate += getCellWidth()
                }
            }

            if(properties.drawBorder) {
                drawBorders(pageCanvas, largestHeight.toFloat(), alignTranslate,
                    rowIndex, rowCount, rowCellList, properties)
            }

            rowIndex++
            simplyPdfDocument.addContentHeight(largestHeight)
        }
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