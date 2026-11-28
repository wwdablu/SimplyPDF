package com.wwdablu.soumya.simplypdf.jsonengine.pagemodifiers

import com.wwdablu.soumya.simplypdf.SimplyPdfDocument
import com.wwdablu.soumya.simplypdf.document.PageFooter
import com.wwdablu.soumya.simplypdf.jsonengine.Node
import com.wwdablu.soumya.simplypdf.jsonengine.base.PageConverter
import com.wwdablu.soumya.simplypdf.jsonengine.composerconverters.TableConverter
import org.json.JSONObject

/**
 * A "footer" page entry: one row of cells, like a table row, drawn at the bottom of every page.
 * "{page}" in the "content" or "html" of a cell is replaced with the page number.
 */
internal class FooterConverter(private val simplyPdfDocument: SimplyPdfDocument) : PageConverter() {

    override fun getTypeHandler(): String = "footer"

    override fun generate(compose: JSONObject) {

        val contentArray = compose.optJSONArray(Node.CONTENTS) ?: return
        val cellObjects = (0 until contentArray.length()).mapNotNull { contentArray.optJSONObject(it) }

        val tableConverter = TableConverter(simplyPdfDocument)
        val widths = simplyPdfDocument.table.resolveRowWidths(cellObjects.map { tableConverter.widthPercent(it) })
        val cells = cellObjects.indices.filter { widths[it] > 0 }
        if (cells.isEmpty()) {
            return
        }

        simplyPdfDocument.pageFooter = PageFooter { page ->
            cells.map { tableConverter.cellConverter(withPageNumber(cellObjects[it], page), widths[it]) }
        }
    }

    private fun withPageNumber(cell: JSONObject, page: Int) : JSONObject =
        JSONObject(cell.toString()).apply {
            listOf(Node.COMPOSER_TEXT_CONTENT, Node.COMPOSER_TEXT_HTML).forEach { key ->
                optString(key).takeIf { has(key) }?.let { put(key, it.replace(PAGE_PLACEHOLDER, page.toString())) }
            }
        }

    private companion object {
        const val PAGE_PLACEHOLDER = "{page}"
    }
}
