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

    /** Pixel position of an edge at [percent] of a row scaled to [scaleTo] percent. */
    private fun edge(percent: Int, scaleTo: Int = 100) = pageWidth * percent / scaleTo

    @Test
    fun rowWithinHundredPercentKeepsItsPercentages() {
        // Each width is the distance between two rounded edges
        assertEquals(listOf(edge(30), edge(100) - edge(30)), resolveRow(30, 70))
        assertEquals(listOf(edge(25), edge(50) - edge(25)), resolveRow(25, 25))
    }

    @Test
    fun rowAboveHundredPercentIsScaledToFitThePage() {
        val widths = resolveRow(60, 80)

        assertEquals(edge(60, 140), widths[0])
        assertEquals(edge(140, 140) - edge(60, 140), widths[1])
        assertEquals("the row is exactly as wide as the page", pageWidth, widths.sum())
    }

    @Test
    fun singleCellAboveHundredPercentIsTheFullWidth() {
        assertEquals(listOf(pageWidth), resolveRow(110))
    }

    @Test
    fun zeroAndNegativeCellsAreIgnoredAndDoNotCountTowardsTheTotal() {
        assertEquals(listOf(edge(30), 0, edge(100) - edge(30)), resolveRow(30, 0, 70))
        assertEquals(listOf(0, edge(100, 200), edge(200, 200) - edge(100, 200)), resolveRow(-20, 100, 100))
    }

    @Test
    fun rowOfOnlyZeroWidthsIsAllZeroNotACrash() {
        assertEquals(listOf(0, 0), resolveRow(0, 0))
        assertEquals(emptyList<Int>(), resolveRow())
    }
}
