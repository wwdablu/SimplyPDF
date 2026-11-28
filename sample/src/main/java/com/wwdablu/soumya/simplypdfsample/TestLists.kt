package com.wwdablu.soumya.simplypdfsample

import android.content.Context
import androidx.core.text.HtmlCompat
import com.wwdablu.soumya.simplypdf.composers.ListItem
import com.wwdablu.soumya.simplypdf.composers.properties.ListProperties
import com.wwdablu.soumya.simplypdf.composers.properties.ListType
import com.wwdablu.soumya.simplypdf.composers.properties.TableProperties
import com.wwdablu.soumya.simplypdf.composers.properties.TextProperties
import com.wwdablu.soumya.simplypdf.composers.properties.cell.ListCell
import com.wwdablu.soumya.simplypdf.composers.properties.cell.TextCell

/** Bulleted, numbered, lettered and roman lists, nested lists, and lists in table cells. */
class TestLists(context: Context) : CommonActions(context) {

    private val heading = TextProperties().apply { textSize = 18; bold = true }
    private val text = TextProperties().apply { textSize = 14 }

    init {
        createSimplyPdfDocument()
        testLists()
        finishDoc()
    }

    private fun list(type: ListType, configure: ListProperties.() -> Unit = {}) = ListProperties().apply {
        this.type = type
        textProperties = text
        configure()
    }

    private fun testLists() {
        val document = simplyPdfDocument

        document.text.write("Bulleted list, nested three levels", heading)
        document.list.draw(listOf(
            ListItem("Fruits", listOf(
                ListItem("Apples", listOf(ListItem("Gala"), ListItem("Fuji"))),
                ListItem("Mangoes"))),
            ListItem("Vegetables"),
            ListItem("A long item wraps onto more lines, and the lines that wrap stay under the text of the " +
                    "item instead of going back under the bullet, as in a word processor.")
        ), list(ListType.BULLET))

        document.text.write("Numbered list starting at 8: the markers end at the same place", heading)
        document.list.draw((8..12).map { ListItem("Step $it") }, list(ListType.NUMBER) { start = 8 })

        document.text.write("Numbers with lettered and roman sub-items", heading)
        document.list.draw(listOf(
            ListItem("Prepare", listOf(ListItem("Gather the documents"), ListItem("Check the dates")),
                childType = ListType.LOWER_LETTER),
            ListItem("Submit", listOf(ListItem("Online"), ListItem("In person"), ListItem("By post")),
                childType = ListType.LOWER_ROMAN),
            ListItem(HtmlCompat.fromHtml("Styled items: <b>bold</b>, <i>italic</i> and <font color='#C62828'>red</font>",
                HtmlCompat.FROM_HTML_MODE_COMPACT)),
            ListItem("An item in its own size and color", textProperties = TextProperties().apply {
                textSize = 20; textColor = "#1565C0" })
        ), list(ListType.NUMBER))

        document.text.write("Custom formats: (A), (B) and arrows as bullets", heading)
        document.list.draw(listOf(ListItem("First"), ListItem("Second")), list(ListType.UPPER_LETTER) { numberFormat = "({n})" })
        document.list.draw(listOf(ListItem("Indented by 30 points", listOf(ListItem("Nested")))),
            list(ListType.BULLET) { bulletSymbols = listOf("→", "–"); indent = 30 })

        document.text.write("Lists in table cells", heading)
        val widths = document.table.resolveRowWidths(listOf(30, 70))
        document.table.draw(listOf(
            listOf(TextCell("Ingredients", text, widths[0]),
                ListCell(listOf(ListItem("2 cups of flour"), ListItem("1 cup of sugar"), ListItem("3 eggs")),
                    list(ListType.BULLET), widths[1])),
            listOf(TextCell("Method", text, widths[0]),
                ListCell(listOf(ListItem("Mix the dry ingredients"),
                    ListItem("Add the eggs", listOf(ListItem("one at a time"), ListItem("beating well")),
                        childType = ListType.LOWER_LETTER),
                    ListItem("Bake for 30 minutes")), list(ListType.NUMBER), widths[1]))
        ), TableProperties().apply { borderWidth = 1 })

        document.text.write("A long list continues on the next page", heading)
        document.list.draw((1..40).map { ListItem("Item $it of a list longer than the page") },
            list(ListType.LOWER_ROMAN))
    }
}
