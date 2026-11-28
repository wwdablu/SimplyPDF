package com.wwdablu.soumya.simplypdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.wwdablu.soumya.simplypdf.composers.properties.ImageProperties
import com.wwdablu.soumya.simplypdf.composers.properties.TableProperties
import com.wwdablu.soumya.simplypdf.composers.properties.TextProperties
import com.wwdablu.soumya.simplypdf.composers.properties.cell.ImageCell
import com.wwdablu.soumya.simplypdf.composers.properties.cell.TextCell
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class PageSplitTest {

    private lateinit var context: Context
    private lateinit var output: File
    private lateinit var document: SimplyPdfDocument

    private val longText = (1..300).joinToString(" ") { "Sentence $it of the long text." }
    private val text = TextProperties().apply { textSize = 14 }

    @Before
    fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        output = File(context.cacheDir, "page_split_test.pdf").apply { delete() }
        document = SimplyPdf.with(context, output).build()
    }

    /** Finishes the document and returns, for each page, whether anything is drawn on it. */
    private fun finishAndCheckPages() : List<Boolean> {
        assertTrue(runBlocking { document.finish() })

        return ParcelFileDescriptor.open(output, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
            PdfRenderer(fd).use { renderer ->
                (0 until renderer.pageCount).map { index ->
                    renderer.openPage(index).use { page ->
                        val bitmap = Bitmap.createBitmap(page.width, page.height, Bitmap.Config.ARGB_8888)
                        bitmap.eraseColor(Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        val pixels = IntArray(bitmap.width * bitmap.height)
                        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
                        bitmap.recycle()
                        pixels.any { Color.red(it) < 128 }
                    }
                }
            }
        }
    }

    private fun assertNoBlankPages(pages: List<Boolean>) =
        pages.forEachIndexed { index, drawn -> assertTrue("page ${index + 1} is blank", drawn) }

    @Test
    fun textThatFitsStaysOnOnePage() {
        document.text.write("Short text", text)

        assertEquals(1, finishAndCheckPages().size)
    }

    @Test
    fun textTallerThanAPageIsSplitWithoutBlankPages() {
        document.text.write(longText, text)
        document.text.write("After the long text", text)

        val pages = finishAndCheckPages()
        assertTrue("the text should span several pages, was ${pages.size}", pages.size >= 2)
        assertNoBlankPages(pages)
    }

    /** Last page number after drawing [content] into a new document, optionally after a short line. */
    private fun lastPage(withLineBefore: Boolean, content: (SimplyPdfDocument) -> Unit) : Int {
        val doc = SimplyPdf.with(context, File(context.cacheDir, "page_split_count.pdf")).build()
        if (withLineBefore) doc.text.write("A short line first", text)
        content(doc)
        val page = doc.currentPageNumber
        runBlocking { doc.finish() }
        return page
    }

    @Test
    fun tallTextStartsInTheSpaceLeftInsteadOfMovingToANewPage() {
        val write: (SimplyPdfDocument) -> Unit = { it.text.write(longText, text) }

        assertEquals(lastPage(false, write), lastPage(true, write))
    }

    @Test
    fun tallRowStartsInTheSpaceLeftInsteadOfMovingToANewPage() {
        val draw: (SimplyPdfDocument) -> Unit = {
            it.table.draw(listOf(listOf(TextCell(longText, text, it.usablePageWidth))), TableProperties())
        }

        assertEquals(lastPage(false, draw), lastPage(true, draw))
    }

    @Test
    fun aSingleLineTallerThanAPageDoesNotHang() {
        document.text.write("Huge", TextProperties().apply { textSize = 2000 })
        document.text.write("After", text)

        assertNoBlankPages(finishAndCheckPages())
    }

    @Test
    fun tableRowTallerThanAPageIsSplitWithoutBlankPages() {
        val width = document.usablePageWidth / 2
        document.table.draw(listOf(
            listOf(TextCell("Label", text, width), TextCell("Short", text, width)),
            listOf(TextCell("Tall", text, width), TextCell(longText, text, width)),
            listOf(TextCell("After", text, width), TextCell("Row after", text, width))
        ), TableProperties())

        val pages = finishAndCheckPages()
        assertTrue("the row should span several pages, was ${pages.size}", pages.size >= 2)
        assertNoBlankPages(pages)
    }

    @Test
    fun imageCellTallerThanAPageIsSplitAndDoesNotHang() {
        val tall = Bitmap.createBitmap(100, 3000, Bitmap.Config.RGB_565).apply { eraseColor(Color.BLACK) }
        document.table.draw(listOf(listOf(ImageCell(tall, ImageProperties(), 200))), TableProperties())
        tall.recycle()

        val pages = finishAndCheckPages()
        assertTrue("the image should span several pages, was ${pages.size}", pages.size >= 3)
        assertNoBlankPages(pages)
    }

    @Test
    fun rowThatFitsAPageMovesWholeToTheNextPage() {
        // Fill most of the first page, then add a row that fits on a page but not in the space left
        document.insertEmptySpace(document.usablePageHeight - 100)
        val width = document.usablePageWidth
        val rowText = (1..20).joinToString(" ") { "Word $it" }
        val cell = TextCell(rowText, text, width / 4)
        document.table.draw(listOf(listOf(cell)), TableProperties())

        assertEquals("the row should move whole to the second page", 1, document.currentPageNumber)
        finishAndCheckPages()
    }
}
