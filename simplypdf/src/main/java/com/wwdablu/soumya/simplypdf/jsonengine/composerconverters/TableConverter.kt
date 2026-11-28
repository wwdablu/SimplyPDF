package com.wwdablu.soumya.simplypdf.jsonengine.composerconverters

import com.bumptech.glide.Glide
import com.wwdablu.soumya.simplypdf.SimplyPdfDocument
import com.wwdablu.soumya.simplypdf.composers.GroupComposer
import com.wwdablu.soumya.simplypdf.composers.properties.ImageProperties
import com.wwdablu.soumya.simplypdf.composers.properties.TableProperties
import com.wwdablu.soumya.simplypdf.composers.properties.TextProperties
import com.wwdablu.soumya.simplypdf.composers.properties.cell.Cell
import com.wwdablu.soumya.simplypdf.composers.properties.cell.ImageCell
import com.wwdablu.soumya.simplypdf.composers.properties.cell.ListCell
import com.wwdablu.soumya.simplypdf.composers.properties.cell.TextCell
import com.wwdablu.soumya.simplypdf.jsonengine.Node
import com.wwdablu.soumya.simplypdf.jsonengine.base.ComposerConverter
import com.wwdablu.soumya.simplypdf.jsonengine.jsonList
import com.wwdablu.soumya.simplypdf.jsonengine.jsonText
import org.json.JSONObject
import java.util.*

internal class TableConverter(simplyPdfDocument: SimplyPdfDocument) : ComposerConverter(simplyPdfDocument) {

    @Throws(Exception::class)
    override fun generate(composeJsonObject: JSONObject) {

        val tableProperties: TableProperties = getProperties(composeJsonObject,
            Node.TYPE_PROPERTIES
        )
        val composer = simplyPdfDocument.table

        //Generate the cell information
        val rowList: MutableList<List<Cell>> = ArrayList()
        //A missing contents or row array is treated as empty
        val rowArray = composeJsonObject.optJSONArray(Node.COMPOSER_TABLE_CONTENTS) ?: return
        val rowCount = rowArray.length()

        //Cells merged down from rows above: their range of the row in percent, and how many more
        //rows they cover
        val spans = mutableListOf<Pair<GroupComposer.PercentRange, Int>>()

        for (rowIndex in 0 until rowCount) {
            val rowObject = rowArray.optJSONObject(rowIndex) ?: continue
            val columnArray = rowObject.optJSONArray(Node.COMPOSER_TABLE_ROW) ?: continue
            val colObjects = (0 until columnArray.length()).mapNotNull { columnArray.optJSONObject(it) }

            //Widths of a row are resolved together so that the row never exceeds the page. The
            //cells are placed next to the cells merged down into the row, and their edges are
            //rounded the same way in every row, so that the borders of the table line up.
            val layout = composer.resolveRowLayout(colObjects.map { widthPercent(it) }, spans.map { it.first })
            spans.replaceAll { it.first to it.second - 1 }
            spans.removeAll { it.second <= 0 }

            //Cells with a 0% width are ignored, so they are never built (no image is downloaded)
            val columnList = colObjects.indices
                .filter { layout[it].start >= 0 && layout[it].width > 0 }
                .map { index ->
                    cellConverter(colObjects[index], layout[index].width).also { cell ->
                        cell.rowSpan = colObjects[index].optInt(Node.COMPOSER_TABLE_ROW_SPAN, 1)
                        if (cell.rowSpan > 1) {
                            val range = GroupComposer.PercentRange(layout[index].start,
                                widthPercent(colObjects[index]).toLong())
                            spans.add(range to cell.rowSpan - 1)
                        }
                    }
                }

            if (columnList.isNotEmpty()) {
                rowList.add(columnList)
            }
        }
        composer.draw(rowList, tableProperties)
    }

    /**
     * Width of the cell in percent, as given in the JSON. Defaults to 100 when not provided.
     */
    internal fun widthPercent(jsonObject: JSONObject) : Int =
        if (jsonObject.has(Node.COMPOSER_TABLE_WIDTH)) jsonObject.getInt(Node.COMPOSER_TABLE_WIDTH) else 100

    /**
     * Builds the cell described by the JSON object.
     *
     * @param jsonObject JSON describing the cell
     * @param cellWidth Width of the cell in pixels
     */
    internal fun cellConverter(jsonObject: JSONObject, cellWidth: Int) : Cell {

        return when (jsonObject.getString(Node.TYPE).lowercase()) {
            Node.TYPE_TEXT -> {
                val colTextProperties: TextProperties = getProperties(jsonObject,
                    Node.TYPE_PROPERTIES
                )
                TextCell(
                    jsonText(jsonObject), colTextProperties,
                        cellWidth
                )
            }
            Node.TYPE_IMAGE -> {
                val colImageProperties: ImageProperties = getProperties(jsonObject, Node.TYPE_PROPERTIES)
                val bitmap = Glide.with(simplyPdfDocument.context)
                    .asBitmap()
                    .load(jsonObject.getString(Node.COMPOSER_IMAGE_SOURCE))
                    .submit()
                    .get()
                ImageCell(bitmap, colImageProperties, cellWidth)
            }
            Node.TYPE_LIST -> {
                val (items, listProperties) = jsonList(jsonObject)
                ListCell(items, listProperties, cellWidth)
            }
            else -> {
                TextCell("", TextProperties().apply { textSize = 0 },
                    cellWidth
                )
            }
        }
    }

    override fun getTypeHandler(): String = "table"
}