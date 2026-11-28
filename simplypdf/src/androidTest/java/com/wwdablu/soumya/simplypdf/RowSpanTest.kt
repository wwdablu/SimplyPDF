package com.wwdablu.soumya.simplypdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.wwdablu.soumya.simplypdf.composers.properties.TableProperties
import com.wwdablu.soumya.simplypdf.composers.properties.TextProperties
import com.wwdablu.soumya.simplypdf.composers.properties.cell.TextCell
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class RowSpanTest {

    private lateinit var context: Context
    private lateinit var output: File
    private lateinit var document: SimplyPdfDocument

    private val text = TextProperties().apply { textSize = 12 }

    @Before
    fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        output = File(context.cacheDir, "row_span_test.pdf").apply { delete() }
        document = SimplyPdf.with(context, output).build()
    }

    private fun cell(width: Int, span: Int = 1, content: String = "x") =
        TextCell(content, text, width).apply { rowSpan = span }

    // Placement

    @Test
    fun cellsBelowAMergedCellArePlacedNextToIt() {
        val rows = listOf(
            listOf(cell(100, span = 3), cell(50), cell(80, span = 2), cell(40)),
            listOf(cell(50), cell(40)),
            listOf(cell(50), cell(80), cell(40))
        )
        rows.forEach { row -> row.forEach { it.setDocument(document) } }

        val placed = document.table.placeCells(rows)
        fun at(row: Int) = placed.filter { it.firstRow == row }.map { it.x }

        assertEquals(listOf(0, 100, 150, 230), at(0))
        // Row 1: the 100 and 80 wide cells from row 0 still cover it
        assertEquals(listOf(100, 230), at(1))
        // Row 2: only the 100 wide cell still covers it
        assertEquals(listOf(100, 150, 230), at(2))
    }

    @Test
    fun aSpanPastTheLastRowIsCutShort() {
        val rows = listOf(listOf(cell(100, span = 5), cell(50)), listOf(cell(50)))
        rows.forEach { row -> row.forEach { it.setDocument(document) } }

        val merged = document.table.placeCells(rows).first()
        assertEquals(1, merged.lastRow)
    }

    @Test
    fun rowSpanBelowOneIsTreatedAsOne() {
        assertEquals(1, cell(100).apply { rowSpan = 0 }.rowSpan)
        assertEquals(1, cell(100).apply { rowSpan = -3 }.rowSpan)
    }

    // Heights

    @Test
    fun aMergedCellTallerThanItsRowsMakesTheLastRowTaller() {
        val tall = cell(100, span = 2, content = (1..40).joinToString(" ") { "word" })
        val short = cell(100)
        val start = document.pageContentHeight

        document.table.draw(listOf(listOf(tall, short), listOf(cell(100))), TableProperties())

        assertEquals(tall.getCellHeight(), document.pageContentHeight - start)
    }

    @Test
    fun rowsTallerThanAMergedCellKeepTheirHeight() {
        val first = cell(100, content = (1..20).joinToString(" ") { "word" })
        val second = cell(100, content = (1..20).joinToString(" ") { "word" })
        val start = document.pageContentHeight

        document.table.draw(listOf(listOf(cell(100, span = 2), first), listOf(second)), TableProperties())

        assertEquals(first.getCellHeight() + second.getCellHeight(), document.pageContentHeight - start)
    }

    // Borders

    /** Number of separate dark lines crossed going down the page at [x]. */
    private fun linesCrossedAt(x: Int) : Int {
        assertTrue(runBlocking { document.finish() })
        return ParcelFileDescriptor.open(output, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
            PdfRenderer(fd).use { renderer ->
                renderer.openPage(0).use { page ->
                    val bitmap = Bitmap.createBitmap(page.width, page.height, Bitmap.Config.ARGB_8888)
                    bitmap.eraseColor(Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    var lines = 0
                    var inLine = false
                    for (y in 0 until bitmap.height) {
                        val dark = Color.red(bitmap.getPixel(x, y)) < 160
                        if (dark && !inLine) lines++
                        inLine = dark
                    }
                    bitmap.recycle()
                    lines
                }
            }
        }
    }

    private fun drawIssueTable() {
        // The table from issue #47: some columns merged over three rows, the others in three rows
        document.table.draw(listOf(
            listOf(cell(100, span = 3), cell(100), cell(100, span = 3), cell(100)),
            listOf(cell(100), cell(100)),
            listOf(cell(100), cell(100))
        ), TableProperties())
    }

    @Test
    fun noBorderRunsAcrossAMergedCell() {
        drawIssueTable()

        // Near the right edge of the first column, clear of its text: top and bottom border only
        assertEquals(2, linesCrossedAt(document.startMargin + 95))
    }

    @Test
    fun cellsNextToAMergedCellHaveTheirRowBorders() {
        drawIssueTable()

        // Second column: top, two borders between its three rows, and bottom
        assertEquals(4, linesCrossedAt(document.startMargin + 195))
    }

    // Page breaks

    @Test
    fun aGroupThatDoesNotFitMovesWholeToTheNextPage() {
        document.insertEmptySpace(document.usablePageHeight - 60)
        document.table.draw(listOf(
            listOf(cell(100, span = 3), cell(100)),
            listOf(cell(100)),
            listOf(cell(100))
        ), TableProperties())

        assertEquals("the merged rows should move together to page 2", 1, document.currentPageNumber)
        assertTrue(runBlocking { document.finish() })
    }

    @Test
    fun aGroupTallerThanAPageIsSplitWithoutHanging() {
        val longText = (1..400).joinToString(" ") { "Sentence $it." }
        document.table.draw(listOf(
            listOf(cell(150, span = 2, content = longText), cell(150)),
            listOf(cell(150))
        ), TableProperties())

        assertTrue("the group should span several pages", document.currentPageNumber >= 1)
        assertTrue(runBlocking { document.finish() })
    }

    // JSON

    @Test
    fun jsonWidthsCountTheWidthTakenByMergedCells() {
        val pageWidth = document.usablePageWidth

        fun edge(percent: Int, scaleTo: Int = 100) = pageWidth * percent / scaleTo

        // 50% taken by merged cells from above, at the start: 15 + 5 + 10 + 10 + 10 = 50, so
        // nothing is scaled, and the cells' edges are at 65%, 70%, 80%, 90% and 100%
        assertEquals(listOf(edge(65) - edge(50), edge(70) - edge(65), edge(80) - edge(70),
            edge(90) - edge(80), edge(100) - edge(90)),
            document.table.resolveRowWidths(listOf(15, 5, 10, 10, 10), 50))

        // 50% taken and 40 + 40 more is 130%: the row is scaled to fit
        assertEquals(listOf(edge(90, 130) - edge(50, 130), edge(130, 130) - edge(90, 130)),
            document.table.resolveRowWidths(listOf(40, 40), 50))
    }

    @Test
    fun jsonRowSpanMergesCells() {
        runBlocking {
            SimplyPdf.usingJson(context, document, """
                { "contents" : [ { "type" : "table", "contents" : [
                    { "row" : [ { "type" : "text", "content" : "x", "width" : 20, "rowspan" : 3 },
                                { "type" : "text", "content" : "x", "width" : 20 } ] },
                    { "row" : [ { "type" : "text", "content" : "x", "width" : 20 } ] },
                    { "row" : [ { "type" : "text", "content" : "x", "width" : 20 } ] }
                ] } ] }
            """)
        }

        val columnWidth = document.usablePageWidth * 20 / 100
        // usingJson finishes the document, so read the output directly
        val merged = ParcelFileDescriptor.open(output, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
            PdfRenderer(fd).use { renderer ->
                renderer.openPage(0).use { page ->
                    val bitmap = Bitmap.createBitmap(page.width, page.height, Bitmap.Config.ARGB_8888)
                    bitmap.eraseColor(Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    fun crossings(x: Int) : Int {
                        var lines = 0; var inLine = false
                        for (y in 0 until bitmap.height) {
                            val dark = Color.red(bitmap.getPixel(x, y)) < 160
                            if (dark && !inLine) lines++
                            inLine = dark
                        }
                        return lines
                    }
                    crossings(document.startMargin + columnWidth - 5) to
                            crossings(document.startMargin + 2 * columnWidth - 5)
                }
            }
        }

        assertEquals("merged column: top and bottom", 2, merged.first)
        assertEquals("second column: top, two inner, bottom", 4, merged.second)
    }
}
