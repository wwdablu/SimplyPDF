package com.wwdablu.soumya.simplypdf.composers

import com.wwdablu.soumya.simplypdf.SimplyPdfDocument
import com.wwdablu.soumya.simplypdf.composers.properties.ListProperties
import com.wwdablu.soumya.simplypdf.composers.properties.ListType
import com.wwdablu.soumya.simplypdf.composers.properties.TextProperties

/** An item laid out for drawing: its text, its marker and how far it is indented. */
internal class ListRow(
    val text: CharSequence,
    val properties: TextProperties,
    val marker: ListMarker,
    val indent: Int
)

/**
 * Draws bulleted, numbered, lettered and roman lists, with nested items. The markers of a list
 * are right aligned in one column, so the text of every item starts at the same place, and lines
 * that wrap stay under the text rather than under the marker. Items move to the next page as text
 * does, and the marker always stays with the first line of its item.
 */
class ListComposer(simplyPdfDocument: SimplyPdfDocument) : UnitComposer(simplyPdfDocument) {

    override fun getTypeHandler(): String = "list"

    /**
     * Draws the list at the current position.
     *
     * @param items Items of the list, which can have nested items
     * @param properties Properties of the list
     */
    fun draw(items: List<ListItem>, properties: ListProperties) {
        val rows = layoutRows(items, properties)
        rows.forEachIndexed { index, row ->
            simplyPdfDocument.text.write(row.text, row.properties,
                simplyPdfDocument.usablePageWidth - row.indent, 0, 0, row.indent,
                cell = null, performDraw = true, marker = row.marker,
                spacingAbove = if (index == 0) DEFAULT_SPACING else properties.itemSpacing.coerceAtLeast(0),
                spacingBelow = if (index == rows.lastIndex) BOTTOM_SPACING else 0)
        }
    }

    /** The items in drawing order, nested items after their parent, with their markers. */
    internal fun layoutRows(items: List<ListItem>, properties: ListProperties) : List<ListRow> {
        val rows = mutableListOf<ListRow>()

        fun addLevel(levelItems: List<ListItem>, type: ListType, level: Int, indent: Int, start: Int) {
            if (levelItems.isEmpty()) return
            val textProperties = levelItems.map { it.textProperties ?: properties.textProperties }
            val markers = levelItems.indices.map { markerText(type, start + it, level, properties) }
            val column = levelItems.indices.maxOf { simplyPdfDocument.text.measureMarker(markers[it], textProperties[it]) } +
                    MARKER_GAP

            levelItems.forEachIndexed { index, item ->
                rows.add(ListRow(item.text, textProperties[index], ListMarker(markers[index], column), indent))
                //Nested items start under the text of their parent
                addLevel(item.children, item.childType ?: type, level + 1, indent + column, 1)
            }
        }

        addLevel(items, properties.type, 0, properties.indent.coerceAtLeast(0), properties.start)
        return rows
    }

    private fun markerText(type: ListType, number: Int, level: Int, properties: ListProperties) : String {
        if (type == ListType.BULLET) {
            val symbols = properties.bulletSymbols.filter { it.isNotEmpty() }.ifEmpty { listOf("•") }
            return symbols[level % symbols.size]
        }
        val label = when (type) {
            ListType.LOWER_LETTER -> letters(number)
            ListType.UPPER_LETTER -> letters(number).uppercase()
            ListType.LOWER_ROMAN -> roman(number).lowercase()
            ListType.UPPER_ROMAN -> roman(number)
            else -> number.toString()
        }
        return if (properties.numberFormat.contains("{n}")) properties.numberFormat.replace("{n}", label) else "$label."
    }

    internal companion object {

        /** 1 → a, 26 → z, 27 → aa. Numbers below 1 are written as numbers. */
        fun letters(number: Int) : String {
            if (number < 1) return number.toString()
            val builder = StringBuilder()
            var n = number
            while (n > 0) {
                n--
                builder.append('a' + n % 26)
                n /= 26
            }
            return builder.reverse().toString()
        }

        /** 4 → IV, 1994 → MCMXCIV. Numbers outside 1 to 3999 are written as numbers. */
        fun roman(number: Int) : String {
            if (number !in 1..3999) return number.toString()
            val values = intArrayOf(1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1)
            val symbols = arrayOf("M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV", "I")
            val builder = StringBuilder()
            var n = number
            values.forEachIndexed { index, value ->
                while (n >= value) {
                    builder.append(symbols[index])
                    n -= value
                }
            }
            return builder.toString()
        }
    }
}
