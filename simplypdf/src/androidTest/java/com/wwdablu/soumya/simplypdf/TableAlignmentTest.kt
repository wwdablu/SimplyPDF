package com.wwdablu.soumya.simplypdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.wwdablu.soumya.simplypdf.composers.GroupComposer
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
class TableAlignmentTest {

    private lateinit var context: Context
    private lateinit var output: File
    private lateinit var document: SimplyPdfDocument
    private var pageWidth = 0

    @Before
    fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        output = File(context.cacheDir, "table_alignment_test.pdf").apply { delete() }
        document = SimplyPdf.with(context, output).build()
        pageWidth = document.usablePageWidth
    }

    // Widths

    @Test
    fun rowsOfAnyShapeAddingUpTo100PercentAreExactlyAsWideAsThePage() {
        listOf(listOf(100), listOf(30, 70), listOf(15, 15, 70), listOf(25, 25, 50), listOf(60, 80),
            listOf(100, 100), listOf(3, 97), listOf(16, 14, 9, 11, 11, 7, 11, 11, 10)).forEach { row ->
            assertEquals("row $row", pageWidth, document.table.resolveRowWidths(row).sum())
        }
    }

    @Test
    fun cellsStartingAtTheSamePercentStartAtTheSamePixelInEveryRow() {
        // The edge at 30% of a 30/70 row and of a 15/15/70 row
        val oneCell = document.table.resolveRowWidths(listOf(30, 70)).first()
        val twoCells = document.table.resolveRowWidths(listOf(15, 15, 70)).take(2).sum()

        assertEquals(oneCell, twoCells)
    }

    @Test
    fun cellsNextToMergedCellsLineUpWithTheRowsAbove() {
        // Row above: 20 | 30 (merged down) | 50. Row below: its 20 and 50 cells next to the merged cell
        val above = document.table.resolveRowWidths(listOf(20, 30, 50))
        val below = document.table.resolveRowLayout(listOf(20, 50),
            listOf(GroupComposer.PercentRange(20, 30)))

        assertEquals(listOf(0L, 50L), below.map { it.start })
        assertEquals(above[0], below[0].width)
        assertEquals(above[2], below[1].width)
    }

    // Rendered borders

    private fun render() : Bitmap {
        return ParcelFileDescriptor.open(output, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
            PdfRenderer(fd).use { renderer ->
                renderer.openPage(0).use { page ->
                    Bitmap.createBitmap(page.width, page.height, Bitmap.Config.ARGB_8888).also {
                        it.eraseColor(Color.WHITE)
                        page.render(it, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    }
                }
            }
        }
    }

    private fun Bitmap.dark(x: Int, y: Int) = Color.red(getPixel(x, y)) < 160

    @Test
    fun theRightBorderIsStraightForRowsOfDifferentShapesAndMergedCells() {
        runBlocking {
            SimplyPdf.usingJson(context, document, """
                { "contents" : [ { "type" : "table", "contents" : [
                    { "row" : [ { "type" : "text", "content" : "a" } ] },
                    { "row" : [ { "type" : "text", "content" : "a", "width" : 30 },
                                { "type" : "text", "content" : "a", "width" : 70 } ] },
                    { "row" : [ { "type" : "text", "content" : "a", "width" : 15 },
                                { "type" : "text", "content" : "a", "width" : 15 },
                                { "type" : "text", "content" : "a", "width" : 70 } ] },
                    { "row" : [ { "type" : "text", "content" : "a", "width" : 60 },
                                { "type" : "text", "content" : "a", "width" : 80 } ] },
                    { "row" : [ { "type" : "text", "content" : "a", "width" : 16, "rowspan" : 2 },
                                { "type" : "text", "content" : "a", "width" : 14 },
                                { "type" : "text", "content" : "a", "width" : 9, "rowspan" : 2 },
                                { "type" : "text", "content" : "a", "width" : 11 },
                                { "type" : "text", "content" : "a", "width" : 11 },
                                { "type" : "text", "content" : "a", "width" : 7 },
                                { "type" : "text", "content" : "a", "width" : 11 },
                                { "type" : "text", "content" : "a", "width" : 11 },
                                { "type" : "text", "content" : "a", "width" : 10 } ] },
                    { "row" : [ { "type" : "text", "content" : "a", "width" : 14 },
                                { "type" : "text", "content" : "a", "width" : 11 },
                                { "type" : "text", "content" : "a", "width" : 11 },
                                { "type" : "text", "content" : "a", "width" : 7 },
                                { "type" : "text", "content" : "a", "width" : 11 },
                                { "type" : "text", "content" : "a", "width" : 11 },
                                { "type" : "text", "content" : "a", "width" : 10 } ] }
                  ], "properties" : { "width" : 4 } } ] }
            """)
        }

        val bitmap = render()
        // For every pixel row crossing the table, the rightmost vertical border
        val rightEdges = mutableSetOf<Int>()
        for (y in 4 until bitmap.height - 4) {
            for (x in bitmap.width - 1 downTo bitmap.width / 2) {
                if (bitmap.dark(x, y) && bitmap.dark(x, y - 3) && bitmap.dark(x, y + 3)) {
                    rightEdges.add(x)
                    break
                }
            }
        }
        bitmap.recycle()

        // A 4 point border is drawn the same wherever it falls on a pixel, unlike a hairline, so
        // even a row ending one pixel short would show up as a second value here
        assertEquals("every row should end at the same x, found $rightEdges", 1, rightEdges.size)
        assertNear(document.startMargin + pageWidth + 1, rightEdges.first(), 1)
    }

    private fun assertNear(expected: Int, actual: Int, tolerance: Int) =
        assertTrue("expected $expected ± $tolerance but was $actual", kotlin.math.abs(expected - actual) <= tolerance)

    // Border width

    /** Thickness in pixels of the table's left border, measured across it half way down the first row. */
    private fun leftBorderThickness(borderWidth: Int) : Int {
        val cell = TextCell("Row", TextProperties().apply { textSize = 20 }, 200)
        val top = document.pageContentHeight
        document.table.draw(listOf(listOf(cell)), TableProperties().apply { this.borderWidth = borderWidth })
        assertTrue(runBlocking { document.finish() })

        val bitmap = render()
        val y = top + cell.getCellHeight() / 2
        // Wide enough for a 6 point border centered on the edge, short of the text 10 points in
        val thickness = (document.startMargin - 8..document.startMargin + 6).count { bitmap.dark(it, y) }
        bitmap.recycle()
        return thickness
    }

    @Test
    fun borderWidthZeroDrawsHairlines() {
        val thickness = leftBorderThickness(0)
        assertTrue("a hairline should be 1 or 2 pixels, was $thickness", thickness in 1..2)
    }

    @Test
    fun borderWidthSetsTheThicknessOfTheBorders() {
        val thickness = leftBorderThickness(6)
        assertTrue("a 6 point border should be about 6 pixels, was $thickness", thickness in 5..7)
    }

    @Test
    fun thickBordersMeetAtTheCorners() {
        val top = document.pageContentHeight
        document.table.draw(listOf(listOf(TextCell("Row", TextProperties(), 200))),
            TableProperties().apply { borderWidth = 6 })
        assertTrue(runBlocking { document.finish() })

        val bitmap = render()
        // Just outside the top left corner, inside the 6 point border centered on the corner
        val corner = bitmap.dark(document.startMargin - 2, top - 2)
        bitmap.recycle()
        assertTrue("the outer corner should be filled", corner)
    }
}
