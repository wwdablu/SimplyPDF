package com.wwdablu.soumya.simplypdf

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
class TableZeroWidthCellTest {

    private lateinit var document: SimplyPdfDocument

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        document = SimplyPdf.with(context, File(context.cacheDir, "zero_width_test.pdf")).build()
    }

    private fun text(content: String, width: Int) = TextCell(content, TextProperties(), width)

    @Test
    fun zeroWidthCellIsSkippedAndTheRestOfTheRowIsDrawn() {
        val before = document.pageContentHeight

        document.table.draw(listOf(listOf(text("A", 100), text("hidden", 0), text("B", 100))),
            TableProperties())

        assertTrue("the row should still be drawn", document.pageContentHeight > before)
        assertTrue(runBlocking { document.finish() })
    }

    @Test
    fun rowWithOnlyZeroWidthCellsIsNotDrawn() {
        val before = document.pageContentHeight

        document.table.draw(listOf(listOf(text("hidden", 0)), listOf(text("also hidden", -5))),
            TableProperties())

        assertEquals(before, document.pageContentHeight)
        assertTrue(runBlocking { document.finish() })
    }
}
