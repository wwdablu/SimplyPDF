package com.wwdablu.soumya.simplypdf

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class ResolveCellWidthTest {

    private lateinit var document: SimplyPdfDocument
    private var pageWidth = 0

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        document = SimplyPdf.with(context, File(context.cacheDir, "cell_width_test.pdf")).build()
        pageWidth = document.usablePageWidth
    }

    private fun resolve(percent: Int) = document.table.resolveCellWidth(percent)

    @Test
    fun percentagesAreProportionalToThePageWidth() {
        listOf(1, 25, 30, 33, 40, 50, 60, 70, 75, 99, 100).forEach { percent ->
            assertEquals("width for $percent%", pageWidth * percent / 100, resolve(percent))
        }
    }

    @Test
    fun complementaryWidthsFillTheRow() {
        listOf(30 to 70, 40 to 60, 25 to 75).forEach { (a, b) ->
            val total = resolve(a) + resolve(b)
            assertEquals("$a% + $b% should fill the row to within 1px", pageWidth.toDouble(),
                total.toDouble(), 1.0)
        }
    }

    @Test
    fun zeroPercentIsZeroWidthNotACrash() {
        assertEquals(0, resolve(0))
    }

    @Test
    fun outOfRangeValuesAreClamped() {
        assertEquals(pageWidth, resolve(150))
        assertEquals(0, resolve(-10))
    }
}
