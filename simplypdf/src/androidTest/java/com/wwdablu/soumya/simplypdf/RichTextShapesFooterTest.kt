package com.wwdablu.soumya.simplypdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.PointF
import android.graphics.Typeface
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.AbsoluteSizeSpan
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.wwdablu.soumya.simplypdf.composers.Composer
import com.wwdablu.soumya.simplypdf.composers.Shape
import com.wwdablu.soumya.simplypdf.composers.properties.ShapeProperties
import com.wwdablu.soumya.simplypdf.composers.properties.TextProperties
import com.wwdablu.soumya.simplypdf.composers.properties.cell.Cell
import com.wwdablu.soumya.simplypdf.composers.properties.cell.TextCell
import com.wwdablu.soumya.simplypdf.document.PageFooter
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class RichTextShapesFooterTest {

    private lateinit var context: Context
    private lateinit var output: File
    private lateinit var document: SimplyPdfDocument

    private val text = TextProperties().apply { textSize = 14 }

    @Before
    fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        output = File(context.cacheDir, "point3_test.pdf").apply { delete() }
        document = SimplyPdf.with(context, output).build()
    }

    private fun finishAndRender(page: Int = 0) : Bitmap {
        assertTrue(runBlocking { document.finish() })
        return renderOutput(page)
    }

    private fun renderOutput(page: Int = 0) : Bitmap =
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

    private fun Bitmap.isColor(x: Int, y: Int, color: Int) : Boolean {
        val pixel = getPixel(x, y)
        return Math.abs(Color.red(pixel) - Color.red(color)) < 30 &&
                Math.abs(Color.green(pixel) - Color.green(color)) < 30 &&
                Math.abs(Color.blue(pixel) - Color.blue(color)) < 30
    }

    // Rich text

    @Test
    fun styledTextIsWrittenAndLargerSpansMakeItTaller() {
        val plain = "Total: 42 overdue"
        val styled = SpannableStringBuilder(plain).apply {
            setSpan(StyleSpan(Typeface.BOLD), 7, 9, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(ForegroundColorSpan(Color.RED), 10, 17, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(AbsoluteSizeSpan(40), 7, 9, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

        val plainHeight = TextCell(plain, text, 400).apply { setDocument(document) }.getCellHeight()
        val styledHeight = TextCell(styled, text, 400).apply { setDocument(document) }.getCellHeight()
        assertTrue("40pt text should be taller: $styledHeight vs $plainHeight", styledHeight > plainHeight)

        document.text.write(styled, text)
        val bitmap = finishAndRender()
        // Some of the text is red
        var red = false
        for (y in 0 until 120) for (x in 0 until bitmap.width) if (bitmap.isColor(x, y, Color.RED)) red = true
        bitmap.recycle()
        assertTrue("the red span should be drawn in red", red)
    }

    @Test
    fun jsonHtmlTextIsWritten() {
        runBlocking {
            SimplyPdf.usingJson(context, document, """
                { "contents" : [ { "type" : "text", "html" : "Total: <b>42</b> <font color='#FF0000'>overdue</font>", "properties" : { "size" : 24 } },
                                 { "type" : "table", "contents" : [ { "row" : [
                                     { "type" : "text", "html" : "<i>styled</i> cell" } ] } ] } ] }
            """)
        }
        val bitmap = renderOutput()
        var red = false
        for (y in 0 until 120) for (x in 0 until bitmap.width) if (bitmap.isColor(x, y, Color.RED)) red = true
        bitmap.recycle()
        assertTrue("the html font color should be drawn", red)
    }

    // Shapes

    private val red = ShapeProperties().apply { lineColor = null; fillColor = "#FF0000" }

    @Test
    fun filledRectangleIsDrawnAtTheCurrentPositionAndMovesItDown() {
        val top = document.pageContentHeight
        document.shape.draw(Shape.Rectangle(100f, 50f), red)

        assertEquals(top + 50, document.pageContentHeight)
        val bitmap = finishAndRender()
        assertTrue(bitmap.isColor(document.startMargin + 50, top + 25, Color.RED))
        assertTrue(bitmap.isColor(document.startMargin + 150, top + 25, Color.WHITE))
        bitmap.recycle()
    }

    @Test
    fun outlinedCircleHasAnEmptyCenterAndAnOutline() {
        val top = document.pageContentHeight
        document.shape.draw(Shape.Circle(100f), ShapeProperties().apply { lineWidth = 4f })

        val bitmap = finishAndRender()
        val left = document.startMargin
        assertTrue("center is empty", bitmap.isColor(left + 52, top + 52, Color.WHITE))
        assertTrue("outline on the left", bitmap.isColor(left + 2, top + 52, Color.BLACK))
        bitmap.recycle()
    }

    @Test
    fun centeredShapeIsInTheMiddleOfThePage() {
        val top = document.pageContentHeight
        document.shape.draw(Shape.Oval(60f, 30f), red.apply { alignment = Composer.Alignment.CENTER })

        val bitmap = finishAndRender()
        val middle = document.startMargin + document.usablePageWidth / 2
        assertTrue(bitmap.isColor(middle, top + 15, Color.RED))
        assertTrue(bitmap.isColor(document.startMargin + 5, top + 15, Color.WHITE))
        bitmap.recycle()
    }

    @Test
    fun polygonAndLineAreDrawn() {
        val top = document.pageContentHeight
        document.shape.draw(Shape.Polygon(listOf(PointF(0f, 100f), PointF(50f, 0f), PointF(100f, 100f))), red)
        val lineTop = document.pageContentHeight
        document.shape.draw(Shape.Line(200f), ShapeProperties().apply { lineWidth = 4f })

        val bitmap = finishAndRender()
        assertTrue("inside the triangle", bitmap.isColor(document.startMargin + 50, top + 80, Color.RED))
        assertTrue("outside the triangle", bitmap.isColor(document.startMargin + 5, top + 10, Color.WHITE))
        assertTrue("the line", (lineTop..lineTop + 12).any { bitmap.isColor(document.startMargin + 100, it, Color.BLACK) })
        bitmap.recycle()
    }

    @Test
    fun shapeThatDoesNotFitMovesToTheNextPage() {
        document.insertEmptySpace(document.usablePageHeight - 40)
        document.shape.draw(Shape.Rectangle(100f, 100f), red)

        assertEquals(1, document.currentPageNumber)
        assertTrue(runBlocking { document.finish() })
    }

    @Test
    fun jsonShapesAreDrawnAndInvalidOnesSkipped() {
        runBlocking {
            SimplyPdf.usingJson(context, document, """
                { "contents" : [
                    { "type" : "shape", "shape" : "box", "width" : 100, "height" : 40,
                      "properties" : { "fillcolor" : "#FF0000", "linecolor" : null, "alignment" : "center" } },
                    { "type" : "shape", "shape" : "triangle" },
                    { "type" : "shape", "shape" : "circle", "radius" : -2 },
                    { "type" : "shape", "shape" : "freeform", "points" : [ [0, 0], [50, 0], [25, 40] ] }
                ] }
            """)
        }
        val bitmap = renderOutput()
        val middle = document.startMargin + document.usablePageWidth / 2
        assertTrue(bitmap.isColor(middle, document.topMargin + 20, Color.RED))
        bitmap.recycle()
    }

    // Footer

    @Test
    fun footerIsAskedForEveryPageInOrder() {
        val pages = mutableListOf<Int>()
        document.pageFooter = PageFooter { page ->
            pages.add(page)
            listOf(TextCell("Page $page", text, Cell.MATCH_PARENT))
        }
        document.text.write((1..300).joinToString(" ") { "Sentence $it." }, text)
        assertTrue(runBlocking { document.finish() })

        // The first call measures the footer; then one call per page, in order
        val drawn = pages.drop(1)
        assertEquals((1..pageCount()).toList(), drawn)
    }

    @Test
    fun contentStopsAboveTheFooter() {
        val pageHeight = document.currentPage.info.pageHeight
        document.pageFooter = PageFooter(listOf(TextCell("Footer", TextProperties().apply { textSize = 30 }, Cell.MATCH_PARENT)))

        val footerHeight = TextCell("Footer", TextProperties().apply { textSize = 30 }, Cell.MATCH_PARENT)
            .apply { setDocument(document); yMargin = 0 }.getCellHeight()
        assertTrue("content limit ${document.usablePageHeight} should be above the footer",
            document.usablePageHeight <= pageHeight - document.bottomMargin - footerHeight)
    }

    @Test
    fun withoutAFooterTheUsableHeightIsUnchanged() {
        val pageHeight = document.currentPage.info.pageHeight
        assertEquals(pageHeight - document.topMargin - document.bottomMargin, document.usablePageHeight)
    }

    @Test
    fun jsonFooterWithPageNumbersIsDrawnOnEveryPage() {
        runBlocking {
            SimplyPdf.usingJson(context, document, """
                { "page" : [ { "type" : "footer", "contents" : [
                    { "type" : "text", "content" : "Report", "width" : 50 },
                    { "type" : "text", "content" : "Page {page}", "width" : 50,
                      "properties" : { "alignment" : "ALIGN_OPPOSITE" } } ] } ],
                  "contents" : [ { "type" : "text", "content" : "${(1..600).joinToString(" ") { "Sentence $it." }}", "properties" : { "size" : 14 } } ] }
            """)
        }
        val count = pageCount()
        assertTrue("several pages", count >= 2)
        // Something is drawn in the footer area at the bottom of every page
        (0 until count).forEach { index ->
            val bitmap = renderOutput(index)
            val bottom = bitmap.height - document.bottomMargin
            val drawn = (bottom - 20 until bottom).any { y -> (0 until bitmap.width).any { x -> Color.red(bitmap.getPixel(x, y)) < 128 } }
            bitmap.recycle()
            assertTrue("footer on page ${index + 1}", drawn)
        }
    }
}
