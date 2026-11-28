package com.wwdablu.soumya.simplypdf

import android.graphics.Bitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.wwdablu.soumya.simplypdf.composers.properties.ImageProperties
import com.wwdablu.soumya.simplypdf.composers.properties.cell.Cell
import com.wwdablu.soumya.simplypdf.composers.properties.cell.ImageCell
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class ImageCellSizeTest {

    private lateinit var document: SimplyPdfDocument
    private val bitmaps = mutableListOf<Bitmap>()

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        document = SimplyPdf.with(context, File(context.cacheDir, "image_cell_test.pdf")).build()
    }

    @After
    fun tearDown() {
        bitmaps.forEach { it.recycle() }
    }

    private fun bitmap(width: Int, height: Int) =
        Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565).also { bitmaps.add(it) }

    private fun cell(bmp: Bitmap, cellWidth: Int, x: Int = 10, y: Int = 10) =
        ImageCell(bmp, ImageProperties(), cellWidth).apply {
            xMargin = x
            yMargin = y
            setDocument(document)
        }

    @Test
    fun bitmapThatFitsKeepsItsSize() {
        val cell = cell(bitmap(100, 50), cellWidth = 300)

        assertEquals(100, cell.getContentWidth())
        assertEquals(50 + 2 * 10, cell.getCellHeight())
    }

    @Test
    fun wideBitmapIsMeasuredAtItsShrunkSize() {
        // 1000x500 shrunk to fit 300 - 2 * 10 = 280 wide -> 280x140
        val cell = cell(bitmap(1000, 500), cellWidth = 300)

        assertEquals(280, cell.getContentWidth())
        assertEquals(140 + 2 * 10, cell.getCellHeight())
    }

    @Test
    fun xMarginsReduceTheSpaceTheBitmapIsShrunkInto() {
        // 400x200 into 300 - 2 * 40 = 220 wide -> 220x110
        val cell = cell(bitmap(400, 200), cellWidth = 300, x = 40, y = 4)

        assertEquals(220, cell.getContentWidth())
        assertEquals(110 + 2 * 4, cell.getCellHeight())
    }

    @Test
    fun bitmapExactlyAsWideAsTheSpaceIsNotShrunk() {
        val cell = cell(bitmap(280, 90), cellWidth = 300)

        assertEquals(280, cell.getContentWidth())
        assertEquals(90 + 2 * 10, cell.getCellHeight())
    }

    @Test
    fun matchParentUsesThePageWidth() {
        val available = document.usablePageWidth - 2 * 10
        val cell = cell(bitmap(available * 2, 100), cellWidth = Cell.MATCH_PARENT)

        assertEquals(available, cell.getContentWidth())
        assertEquals(50 + 2 * 10, cell.getCellHeight())
    }

    @Test
    fun cellWithoutDocumentReportsZero() {
        val cell = ImageCell(bitmap(100, 50), ImageProperties(), 300)

        assertEquals(0, cell.getContentWidth())
        assertEquals(0, cell.getCellHeight())
    }
}
