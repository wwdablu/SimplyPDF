package com.wwdablu.soumya.simplypdf

import android.graphics.Paint
import android.text.TextPaint
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.wwdablu.soumya.simplypdf.composers.properties.TextProperties
import com.wwdablu.soumya.simplypdf.composers.properties.cell.TextCell
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import kotlin.math.abs
import kotlin.math.ceil

@RunWith(AndroidJUnit4::class)
class TextCellContentWidthTest {

    private lateinit var document: SimplyPdfDocument

    private val cellWidth = 400
    private val textSize = 16

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        document = SimplyPdf.with(context, File(context.cacheDir, "content_width_test.pdf")).build()
    }

    private fun properties(bullet: String = "") = TextProperties().apply {
        textSize = this@TextCellContentWidthTest.textSize
        bulletSymbol = bullet
    }

    private fun measure(text: String): Int = ceil(TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = this@TextCellContentWidthTest.textSize.toFloat()
    }.measureText(text)).toInt()

    private fun cell(text: String, properties: TextProperties = properties()) =
        TextCell(text, properties, cellWidth).apply { setDocument(document) }

    private fun assertClose(expected: Int, actual: Int) =
        assertTrue("expected ~$expected but was $actual", abs(expected - actual) <= 1)

    @Test
    fun shortTextReportsItsRenderedWidth() {
        val cell = cell("Name")

        assertClose(measure("Name"), cell.getContentWidth())
    }

    @Test
    fun contentWidthIsNotTheCellHeight() {
        val cell = cell("A fairly long sentence that is wider than it is tall")

        val width = cell.getContentWidth()
        assertTrue("width $width should exceed height ${cell.getCellHeight()}",
            width > cell.getCellHeight())
    }

    @Test
    fun wrappedTextIsCappedAtTheAvailableWidth() {
        val text = "This text is long enough that it has to wrap onto several lines inside the cell"
        val cell = cell(text)
        val available = cellWidth - cell.xMargin * 2

        val width = cell.getContentWidth()
        assertTrue("width $width should be <= $available", width <= available)
        assertTrue("wrapped text should fill most of the line, was $width", width > available / 2)
    }

    @Test
    fun bulletWidthIsIncluded() {
        val plain = cell("Item").getContentWidth()
        val bulleted = cell("Item", properties(bullet = "*")).getContentWidth()

        assertClose(plain + measure("*") + 10, bulleted)
    }

    @Test
    fun cellWithoutDocumentReportsZero() {
        assertEquals(0, TextCell("Name", properties(), cellWidth).getContentWidth())
    }
}
