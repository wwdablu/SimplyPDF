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

    private fun resolveRow(vararg percents: Int) = document.table.resolveRowWidths(percents.toList())

    @Test
    fun rowWithinHundredPercentKeepsItsPercentages() {
        assertEquals(listOf(pageWidth * 30 / 100, pageWidth * 70 / 100), resolveRow(30, 70))
        assertEquals(listOf(pageWidth * 25 / 100, pageWidth * 25 / 100), resolveRow(25, 25))
    }

    @Test
    fun rowAboveHundredPercentIsScaledToFitThePage() {
        val widths = resolveRow(60, 80)

        assertEquals(pageWidth * 60 / 140, widths[0])
        assertEquals(pageWidth * 80 / 140, widths[1])
        assertEquals(pageWidth.toDouble(), widths.sum().toDouble(), 1.0)
    }

    @Test
    fun singleCellAboveHundredPercentIsTheFullWidth() {
        assertEquals(listOf(pageWidth), resolveRow(110))
    }

    @Test
    fun zeroAndNegativeCellsAreIgnoredAndDoNotCountTowardsTheTotal() {
        assertEquals(listOf(pageWidth * 30 / 100, 0, pageWidth * 70 / 100), resolveRow(30, 0, 70))
        assertEquals(listOf(0, pageWidth / 2, pageWidth / 2), resolveRow(-20, 100, 100))
    }

    @Test
    fun rowOfOnlyZeroWidthsIsAllZeroNotACrash() {
        assertEquals(listOf(0, 0), resolveRow(0, 0))
        assertEquals(emptyList<Int>(), resolveRow())
    }
}
