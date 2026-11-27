package com.wwdablu.soumya.simplypdf

import android.graphics.Bitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.wwdablu.soumya.simplypdf.composers.properties.ImageProperties
import com.wwdablu.soumya.simplypdf.composers.properties.TableProperties
import com.wwdablu.soumya.simplypdf.composers.properties.TextProperties
import com.wwdablu.soumya.simplypdf.composers.properties.cell.Cell
import com.wwdablu.soumya.simplypdf.composers.properties.cell.ImageCell
import com.wwdablu.soumya.simplypdf.composers.properties.cell.TextCell
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class NarrowAndWideTableTest {

    private lateinit var document: SimplyPdfDocument
    private val bitmaps = mutableListOf<Bitmap>()

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        document = SimplyPdf.with(context, File(context.cacheDir, "narrow_wide_test.pdf")).build()
    }

    @After
    fun tearDown() {
        bitmaps.forEach { it.recycle() }
    }

    private fun bitmap(width: Int, height: Int) =
        Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565).also { bitmaps.add(it) }

    // Cells narrower than their margins (default xMargin is 10, so 15 leaves no room)

    @Test
    fun textCellNarrowerThanItsMarginsHasNoContent() {
        val cell = TextCell("No room", TextProperties(), 15).apply { setDocument(document) }

        assertEquals(0, cell.getContentWidth())
        assertEquals(0, cell.getCellHeight())
    }

    @Test
    fun imageCellNarrowerThanItsMarginsHasNoContent() {
        val cell = ImageCell(bitmap(100, 50), ImageProperties(), 15).apply { setDocument(document) }

        assertEquals(0, cell.getContentWidth())
        assertEquals(2 * cell.yMargin, cell.getCellHeight())
    }

    @Test
    fun tableWithNarrowCellsIsDrawnWithoutCrashing() {
        val before = document.pageContentHeight

        document.table.draw(listOf(
            listOf(TextCell("No room", TextProperties(), 15), TextCell("Room", TextProperties(), 300)),
            listOf(ImageCell(bitmap(100, 50), ImageProperties(), 20), TextCell("Room", TextProperties(), 300))
        ), TableProperties())

        assertTrue("the rows should still be drawn", document.pageContentHeight > before)
        assertTrue(runBlocking { document.finish() })
    }

    @Test
    fun bitmapShrunkToNothingIsSkippedWithoutCrashing() {
        // 1000x1 shrunk to fit 100 - 2 * 10 = 80 wide would be 0 pixels tall
        document.table.draw(listOf(listOf(ImageCell(bitmap(1000, 1), ImageProperties(), 100))),
            TableProperties())

        assertTrue(runBlocking { document.finish() })
    }

    // Width of the widest row, used to center a table

    private fun text(width: Int) = TextCell("x", TextProperties(), width).apply { setDocument(document) }

    @Test
    fun matchParentCountsAsThePageWidth() {
        assertEquals(document.usablePageWidth,
            document.table.getMaxWidth(listOf(listOf(text(Cell.MATCH_PARENT)), listOf(text(100)))))
    }

    @Test
    fun rowsWithSeveralMatchParentCellsDoNotOverflow() {
        assertEquals(document.usablePageWidth * 2 + 100,
            document.table.getMaxWidth(listOf(
                listOf(text(Cell.MATCH_PARENT), text(Cell.MATCH_PARENT), text(100)),
                listOf(text(200)))))
    }

    @Test
    fun centeredTableWithMatchParentCellsIsDrawn() {
        document.table.draw(listOf(listOf(TextCell("Full", TextProperties(), Cell.MATCH_PARENT),
            TextCell("Full", TextProperties(), Cell.MATCH_PARENT))),
            TableProperties().apply { align = TableProperties.ALIGN_CENTER })

        assertTrue(runBlocking { document.finish() })
    }
}
