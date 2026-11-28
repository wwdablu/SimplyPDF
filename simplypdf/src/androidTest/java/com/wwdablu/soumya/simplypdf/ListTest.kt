package com.wwdablu.soumya.simplypdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.wwdablu.soumya.simplypdf.composers.ListComposer
import com.wwdablu.soumya.simplypdf.composers.ListItem
import com.wwdablu.soumya.simplypdf.composers.properties.ListProperties
import com.wwdablu.soumya.simplypdf.composers.properties.ListType
import com.wwdablu.soumya.simplypdf.composers.properties.TableProperties
import com.wwdablu.soumya.simplypdf.composers.properties.TextProperties
import com.wwdablu.soumya.simplypdf.composers.properties.cell.Cell
import com.wwdablu.soumya.simplypdf.composers.properties.cell.ListCell
import com.wwdablu.soumya.simplypdf.composers.properties.cell.TextCell
import com.wwdablu.soumya.simplypdf.jsonengine.jsonList
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class ListTest {

    private lateinit var context: Context
    private lateinit var output: File
    private lateinit var document: SimplyPdfDocument

    private val text = TextProperties().apply { textSize = 16 }

    @Before
    fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        output = File(context.cacheDir, "list_test.pdf").apply { delete() }
        document = SimplyPdf.with(context, output).build()
    }

    private fun properties(type: ListType = ListType.NUMBER) = ListProperties().apply {
        this.type = type
        textProperties = text
    }

    private fun items(count: Int, prefix: String = "Item") = (1..count).map { ListItem("$prefix $it") }

    private fun finish() = assertTrue(runBlocking { document.finish() })

    private fun render(page: Int = 0) : Bitmap =
        ParcelFileDescriptor.open(output, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
            PdfRenderer(fd).use { renderer ->
                renderer.openPage(page).use {
                    Bitmap.createBitmap(it.width, it.height, Bitmap.Config.ARGB_8888).apply {
                        eraseColor(Color.WHITE)
                        it.render(this, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    }
                }
            }
        }

    private fun pageCount() = ParcelFileDescriptor.open(output, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
        PdfRenderer(fd).use { it.pageCount }
    }

    private fun Bitmap.dark(x: Int, y: Int) = Color.red(getPixel(x, y)) < 128

    /** Rows of the page with ink between x [from] and [to], grouped into runs of touching rows. */
    private fun Bitmap.inkRuns(from: Int, to: Int) : List<IntRange> {
        val rows = (0 until height).filter { y -> (from until to).any { x -> dark(x, y) } }
        val runs = mutableListOf<IntRange>()
        rows.forEach { y ->
            if (runs.isNotEmpty() && runs.last().last >= y - 2) runs[runs.lastIndex] = runs.last().first..y
            else runs.add(y..y)
        }
        return runs
    }

    // Markers

    @Test
    fun lettersAndRomanNumerals() {
        assertEquals(listOf("a", "z", "aa", "az", "ba"), listOf(1, 26, 27, 52, 53).map { ListComposer.letters(it) })
        assertEquals(listOf("I", "IV", "IX", "XL", "MCMXCIV"), listOf(1, 4, 9, 40, 1994).map { ListComposer.roman(it) })
        assertEquals("0", ListComposer.roman(0))
        assertEquals("4000", ListComposer.roman(4000))
        assertEquals("0", ListComposer.letters(0))
    }

    @Test
    fun markersOfEachType() {
        fun markers(type: ListType, start: Int = 1) =
            document.list.layoutRows(items(3), properties(type).apply { this.start = start }).map { it.marker.text.toString() }

        assertEquals(listOf("•", "•", "•"), markers(ListType.BULLET))
        assertEquals(listOf("9.", "10.", "11."), markers(ListType.NUMBER, 9))
        assertEquals(listOf("a.", "b.", "c."), markers(ListType.LOWER_LETTER))
        assertEquals(listOf("A.", "B.", "C."), markers(ListType.UPPER_LETTER))
        assertEquals(listOf("iii.", "iv.", "v."), markers(ListType.LOWER_ROMAN, 3))
        assertEquals(listOf("III.", "IV.", "V."), markers(ListType.UPPER_ROMAN, 3))
    }

    @Test
    fun customNumberFormatAndBullets() {
        val numbered = document.list.layoutRows(items(2), properties().apply { numberFormat = "({n})" })
        assertEquals(listOf("(1)", "(2)"), numbered.map { it.marker.text.toString() })

        val nested = listOf(ListItem("Top", listOf(ListItem("Nested", listOf(ListItem("Deeper"))))))
        val bullets = document.list.layoutRows(nested, properties(ListType.BULLET).apply { bulletSymbols = listOf("-", "+") })
        assertEquals(listOf("-", "+", "-"), bullets.map { it.marker.text.toString() })
    }

    @Test
    fun everyItemOfAListHasTheSameMarkerColumn() {
        val rows = document.list.layoutRows(items(12), properties())

        assertEquals(1, rows.map { it.marker.columnWidth }.toSet().size)
        //The column fits the widest marker, "12."
        assertTrue(rows.first().marker.columnWidth >= document.text.measureMarker("12.", text))
    }

    @Test
    fun nestedItemsStartUnderTheTextOfTheirParentAndRestartNumbering() {
        val list = listOf(
            ListItem("One"),
            ListItem("Two", listOf(ListItem("Two a"), ListItem("Two b")), childType = ListType.LOWER_LETTER),
            ListItem("Three"))
        val rows = document.list.layoutRows(list, properties().apply { indent = 12 })

        assertEquals(listOf("1.", "2.", "a.", "b.", "3."), rows.map { it.marker.text.toString() })
        val parent = rows[1]
        assertEquals(12, parent.indent)
        assertEquals(parent.indent + parent.marker.columnWidth, rows[2].indent)
        assertEquals(12, rows[4].indent)
    }

    @Test
    fun anItemCanHaveItsOwnTextProperties() {
        val big = TextProperties().apply { textSize = 30 }
        val rows = document.list.layoutRows(listOf(ListItem("Small"), ListItem("Big", textProperties = big)), properties())

        assertEquals(text, rows[0].properties)
        assertEquals(big, rows[1].properties)
    }

    // Drawing

    @Test
    fun anEmptyListDrawsNothing() {
        val top = document.pageContentHeight
        document.list.draw(emptyList(), properties())
        assertEquals(top, document.pageContentHeight)
    }

    @Test
    fun markersOfDifferentWidthsEndAtTheSamePlace() {
        document.list.draw(items(2), properties().apply { start = 9; textProperties = TextProperties().apply { textSize = 30 } })
        finish()

        val bitmap = render()
        val column = document.list.layoutRows(items(2), properties().apply { start = 9; textProperties = TextProperties().apply { textSize = 30 } })
            .first().marker.columnWidth
        val left = document.startMargin
        val runs = bitmap.inkRuns(left, left + column)
        assertEquals("two markers, $runs", 2, runs.size)
        val rightEdges = runs.map { run -> run.maxOf { y -> (left until left + column).lastOrNull { bitmap.dark(it, y) } ?: 0 } }
        bitmap.recycle()

        assertTrue("\"9.\" and \"10.\" should end at the same x: $rightEdges", Math.abs(rightEdges[0] - rightEdges[1]) <= 1)
    }

    @Test
    fun wrappedLinesStayUnderTheTextNotUnderTheMarker() {
        val long = (1..60).joinToString(" ") { "word" }
        document.list.draw(listOf(ListItem(long)), properties(ListType.BULLET))
        finish()

        val column = document.list.layoutRows(listOf(ListItem(long)), properties(ListType.BULLET)).first().marker.columnWidth
        val bitmap = render()
        val left = document.startMargin
        val markerRuns = bitmap.inkRuns(left, left + column - 1)
        val textRuns = bitmap.inkRuns(left + column, left + column + 40)
        bitmap.recycle()

        assertEquals("only the bullet is in the marker column: $markerRuns", 1, markerRuns.size)
        assertTrue("the item wraps over several lines: $textRuns", textRuns.size >= 3)
        //The bullet is beside the first line
        assertTrue(markerRuns[0].first >= textRuns[0].first - 2 && markerRuns[0].last <= textRuns[0].last + 2)
    }

    @Test
    fun longListsContinueOnTheNextPages() {
        document.list.draw(items(120), properties())
        finish()
        assertTrue(pageCount() >= 2)
    }

    @Test
    fun anItemTallerThanAPageIsSplit() {
        document.list.draw(listOf(ListItem((1..900).joinToString(" ") { "Sentence $it." })), properties())
        finish()
        assertTrue(pageCount() >= 2)
    }

    // List cells

    @Test
    fun listCellIsAsTallAsItsItems() {
        val list = ListCell(items(3), properties(), 300).apply { setDocument(document) }
        val one = ListCell(items(1), properties(), 300).apply { setDocument(document) }
        val textCell = TextCell("Item 1", text, 300).apply { setDocument(document) }

        assertTrue(list.getCellHeight() > 2 * one.getCellHeight() - list.yMargin)
        //Each line ends below the previous one and inside the cell
        val bounds = list.lineBounds()
        assertEquals(3, bounds.size)
        bounds.zipWithNext().forEach { (a, b) -> assertTrue("$a then $b", b.first >= a.second) }
        assertTrue(bounds.last().second <= list.getCellHeight())
        //A single item is as tall as the same text in a text cell
        assertEquals(textCell.getCellHeight(), one.getCellHeight())
    }

    @Test
    fun listCellIsDrawnInATable() {
        val top = document.pageContentHeight
        val widths = document.table.resolveRowWidths(listOf(30, 70))
        document.table.draw(listOf(listOf(
            TextCell("Steps", text, widths[0]),
            ListCell(items(4, "Step"), properties(), widths[1]))), TableProperties())
        finish()

        val bitmap = render()
        val listLeft = document.startMargin + widths[0]
        val runs = bitmap.inkRuns(listLeft + 2, listLeft + 40).filter { it.first > top + 2 }
        bitmap.recycle()
        assertTrue("four markers in the list cell, $runs", runs.size >= 4)
    }

    @Test
    fun aTallListCellSplitsAcrossPages() {
        document.table.draw(listOf(listOf(ListCell(items(150), properties(), Cell.MATCH_PARENT))), TableProperties())
        finish()
        assertTrue(pageCount() >= 2)
    }

    // JSON

    @Test
    fun jsonListIsParsedLeniently() {
        val (items, properties) = jsonList(JSONObject("""
            { "type" : "list", "listtype" : "Upper-Roman", "start" : 4, "indent" : -5, "itemspacing" : 8,
              "numberformat" : "{n})", "bullets" : [ "-", 3, "" ], "properties" : { "size" : 18, "font" : "serif" },
              "items" : [ "Plain", 42, null, { "html" : "<b>Bold</b>", "listtype" : "letter",
                          "items" : [ "Nested", { "content" : "Nested 2", "properties" : { "size" : 9 } } ] } ] }
        """))

        assertEquals(ListType.UPPER_ROMAN, properties.type)
        assertEquals(4, properties.start)
        assertEquals(0, properties.indent)
        assertEquals(8, properties.itemSpacing)
        assertEquals("{n})", properties.numberFormat)
        assertEquals(listOf("-"), properties.bulletSymbols)
        assertEquals(18, properties.textProperties.textSize)
        assertEquals("serif", properties.textProperties.font)

        assertEquals(2, items.size)
        assertEquals("Bold", items[1].text.toString())
        assertEquals(ListType.LOWER_LETTER, items[1].childType)
        assertEquals(2, items[1].children.size)
        assertEquals(9, items[1].children[1].textProperties?.textSize)
    }

    @Test
    fun jsonInvalidListTypeFallsBackToBullets() {
        val (_, properties) = jsonList(JSONObject("""{ "listtype" : "stars", "items" : [ "a" ] }"""))
        assertEquals(ListType.BULLET, properties.type)
    }

    @Test
    fun jsonListsAndListCellsAreDrawn() {
        runBlocking {
            SimplyPdf.usingJson(context, document, """
                { "contents" : [
                    { "type" : "list", "listtype" : "number", "items" : [ "One", "Two", { "content" : "Three", "items" : [ "Three a" ] } ],
                      "properties" : { "size" : 16 } },
                    { "type" : "list" },
                    { "type" : "list", "items" : "not an array" },
                    { "type" : "table", "contents" : [ { "row" : [
                        { "type" : "text", "content" : "Cell", "width" : 30 },
                        { "type" : "list", "width" : 70, "listtype" : "bullet", "items" : [ "a", "b" ] } ] } ] }
                ] }
            """)
        }
        val bitmap = render()
        val left = document.startMargin
        val markers = bitmap.inkRuns(left, left + 12)
        bitmap.recycle()
        assertTrue("numbered markers drawn, $markers", markers.size >= 3)
    }
}
