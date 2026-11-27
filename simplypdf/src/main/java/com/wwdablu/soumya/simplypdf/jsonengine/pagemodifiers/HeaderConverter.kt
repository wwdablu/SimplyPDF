package com.wwdablu.soumya.simplypdf.jsonengine.pagemodifiers

import com.wwdablu.soumya.simplypdf.SimplyPdfDocument
import com.wwdablu.soumya.simplypdf.composers.properties.cell.Cell
import com.wwdablu.soumya.simplypdf.document.PageHeader
import com.wwdablu.soumya.simplypdf.jsonengine.Node
import com.wwdablu.soumya.simplypdf.jsonengine.composerconverters.TableConverter
import com.wwdablu.soumya.simplypdf.jsonengine.base.PageConverter
import org.json.JSONObject
import java.util.*

internal class HeaderConverter(private val simplyPdfDocument: SimplyPdfDocument) : PageConverter() {

    override fun getTypeHandler(): String = "header"

    override fun generate(compose: JSONObject) {

        val tableConverter = TableConverter(simplyPdfDocument)
        val cellList: LinkedList<Cell> = LinkedList()

        //A header without contents has nothing to draw
        val contentArray = compose.optJSONArray(Node.CONTENTS) ?: return
        for(index in 0 until contentArray.length()) {
            val cellObject = contentArray.optJSONObject(index) ?: continue

            //Each header entry is drawn on its own line, so its width is resolved on its own.
            //Values above 100% are capped and 0% or less means the entry is ignored.
            val cellWidth = simplyPdfDocument.table.resolveCellWidth(tableConverter.widthPercent(cellObject))
            if (cellWidth > 0) {
                cellList.add(tableConverter.cellConverter(cellObject, cellWidth))
            }
        }

        if (cellList.isEmpty()) {
            return
        }

        PageHeader(cellList).apply {
            //This will render for this first page only, rest will be handled automatically
            render(simplyPdfDocument)
            simplyPdfDocument.pageModifiers.add(this)
        }
    }
}