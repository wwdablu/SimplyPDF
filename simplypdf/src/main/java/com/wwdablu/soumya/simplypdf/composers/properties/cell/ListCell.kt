package com.wwdablu.soumya.simplypdf.composers.properties.cell

import com.wwdablu.soumya.simplypdf.composers.ListItem
import com.wwdablu.soumya.simplypdf.composers.ListRow
import com.wwdablu.soumya.simplypdf.composers.properties.ListProperties

/**
 * A table cell holding a list, laid out as [com.wwdablu.soumya.simplypdf.composers.ListComposer]
 * lays it out on the page. A row taller than a page is split between the lines of its items.
 */
class ListCell(private val items: List<ListItem>,
               private val properties: ListProperties,
               width: Int) : Cell(width) {

    /** The items laid out, with the offset of each from the top of the cell's content. */
    private class Layout(val rows: List<ListRow>, val offsets: List<Int>, val contentHeight: Int)

    private fun layout() : Layout {
        val rows = simplyPdfDocument.list.layoutRows(items, properties)
        val offsets = mutableListOf<Int>()
        var y = 0
        rows.forEach { row ->
            offsets.add(y)
            val height = simplyPdfDocument.text.write(row.text, row.properties, rowWidth(row), xMargin, 0, 0,
                cell = this, performDraw = false, marker = row.marker)
            if (height > 0) y += height + properties.itemSpacing.coerceAtLeast(0)
        }
        //No spacing after the last item
        val contentHeight = if (y > 0) y - properties.itemSpacing.coerceAtLeast(0) else 0
        return Layout(rows, offsets, contentHeight)
    }

    private fun rowWidth(row: ListRow) = getCellWidth() - row.indent

    override fun getCellWidth(): Int = if (!isDocumentSet()) 0
        else if (width == MATCH_PARENT) simplyPdfDocument.usablePageWidth
        else width

    override fun getCellHeight(): Int = if (!isDocumentSet()) 0 else layout().contentHeight + yMargin

    override fun getContentWidth(): Int {
        if (!isDocumentSet()) return 0
        val widest = layout().rows.maxOfOrNull { row ->
            row.indent + simplyPdfDocument.text.measureContentWidth(row.text, row.properties, rowWidth(row),
                xMargin, row.marker)
        } ?: 0
        return widest.coerceAtMost((getCellWidth() - xMargin * 2).coerceAtLeast(0))
    }

    override fun lineBounds(): List<Pair<Int, Int>> {
        if (!isDocumentSet()) return emptyList()
        val layout = layout()
        return layout.rows.flatMapIndexed { index, row ->
            simplyPdfDocument.text.cellLineBounds(row.text, row.properties, rowWidth(row), xMargin, yMargin, row.marker)
                .map { (top, bottom) -> top + layout.offsets[index] to bottom + layout.offsets[index] }
        }
    }

    override fun render(xTranslate: Int): Boolean {
        if (!isDocumentSet()) return false
        val layout = layout()
        layout.rows.forEachIndexed { index, row ->
            simplyPdfDocument.text.write(row.text, row.properties, rowWidth(row), xMargin, yMargin,
                xTranslate + row.indent, cell = this, performDraw = true, marker = row.marker,
                yShift = layout.offsets[index])
        }
        return layout.rows.isNotEmpty()
    }
}
