package com.wwdablu.soumya.simplypdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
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
class PageBackgroundColorTest {

    private lateinit var context: Context
    private lateinit var output: File

    private val longText = (1..300).joinToString(" ") { "Sentence $it of the long text." }
    private val text = TextProperties().apply { textSize = 14 }

    private val green = Color.rgb(0, 200, 0)
    private val blue = Color.rgb(0, 0, 200)
    private val red = Color.rgb(200, 0, 0)

    @Before
    fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        output = File(context.cacheDir, "page_background_test.pdf").apply { delete() }
    }

    private fun names(colors: List<Int>) = colors.map {
        when (it) {
            Color.WHITE -> "white"; green -> "green"; blue -> "blue"; red -> "red"
            Color.MAGENTA -> "transparent"; else -> String.format("#%06X", it and 0xFFFFFF)
        }
    }

    /**
     * Background color of each page of the output, read at the top left corner, which no test
     * draws content on. Pages are rendered over magenta, so a transparent page reads as magenta.
     */
    private fun pageColors() : List<Int> =
        ParcelFileDescriptor.open(output, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
            PdfRenderer(fd).use { renderer ->
                (0 until renderer.pageCount).map { index ->
                    renderer.openPage(index).use { page ->
                        val bitmap = Bitmap.createBitmap(page.width, page.height, Bitmap.Config.ARGB_8888)
                        bitmap.eraseColor(Color.MAGENTA)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmap.getPixel(2, 2).also { bitmap.recycle() } or 0xFF000000.toInt()
                    }
                }
            }
        }

    private fun generate(configure: (SimplyPdf) -> Unit = {}, draw: (SimplyPdfDocument) -> Unit) : List<String> {
        val builder = SimplyPdf.with(context, output)
        configure(builder)
        val document = builder.build()
        draw(document)
        assertTrue(runBlocking { document.finish() })
        return names(pageColors())
    }

    private fun assertPages(expected: List<String>, actual: List<String>) = assertEquals(expected, actual)

    @Test
    fun pagesAreWhiteByDefaultIncludingTheFirstPage() {
        val pages = generate { it.text.write(longText, text) }

        assertTrue("the text should span several pages", pages.size >= 2)
        assertPages(List(pages.size) { "white" }, pages)
    }

    @Test
    fun pageBackgroundColorAppliesToPagesCreatedWhenTextSpillsOver() {
        val pages = generate({ it.pageBackgroundColor(green) }) { it.text.write(longText, text) }

        assertTrue("the text should span several pages", pages.size >= 2)
        assertPages(List(pages.size) { "green" }, pages)
    }

    @Test
    fun pageBackgroundColorAppliesToPagesCreatedWhenATableRowSpillsOver() {
        val pages = generate({ it.pageBackgroundColor(green) }) {
            it.table.draw(listOf(listOf(TextCell(longText, text, it.usablePageWidth))), TableProperties())
        }

        assertTrue("the row should span several pages", pages.size >= 2)
        assertPages(List(pages.size) { "green" }, pages)
    }

    @Test
    fun pageBackgroundColorAppliesWhenEmptySpaceFillsAPage() {
        val pages = generate({ it.pageBackgroundColor(green) }) { it.insertEmptySpace(it.usablePageHeight * 2) }

        assertPages(List(pages.size) { "green" }, pages)
    }

    @Test
    fun aFirstPageColorCarriesOverToPagesItsContentSpillsOnto() {
        val pages = generate({ it.firstPageBackgroundColor(blue) }) { it.text.write(longText, text) }

        assertPages(List(pages.size) { "blue" }, pages)
    }

    @Test
    fun newPageWithoutAColorUsesThePageBackgroundColor() {
        val pages = generate({ it.pageBackgroundColor(green).firstPageBackgroundColor(blue) }) {
            it.text.write("First page", text)
            it.newPage()
            it.text.write("Second page", text)
        }

        assertPages(listOf("blue", "green"), pages)
    }

    @Test
    fun newPageWithAColorIsAOneOffAndItsContentKeepsThatColor() {
        val pages = generate({ it.pageBackgroundColor(green) }) {
            it.newPage(red)
            it.text.write(longText, text)
            it.newPage()
        }

        // First page green, then a red page whose text spills onto more red pages, then green
        assertEquals("green", pages.first())
        assertEquals("green", pages.last())
        val middle = pages.subList(1, pages.size - 1)
        assertTrue("the text should spill onto another page", middle.size >= 2)
        assertPages(List(middle.size) { "red" }, middle)
    }

    @Test
    fun pageBackgroundColorCanBeChangedPartWayThrough() {
        val pages = generate({ it.pageBackgroundColor(green) }) {
            it.documentInfo.pageBackgroundColor = blue
            it.newPage()
        }

        assertPages(listOf("green", "blue"), pages)
    }

    // JSON

    private fun generateJson(payload: String) : List<String> {
        runBlocking { SimplyPdf.usingJson(context, output, payload) }
        return names(pageColors())
    }

    private val jsonLongText = """{ "type" : "text", "content" : "$longText", "properties" : { "size" : 14 } }"""

    @Test
    fun jsonPageBackgroundColorAppliesToEveryPage() {
        val pages = generateJson("""
            { "page" : [ { "type" : "setup", "margin" : { "start" : 20, "top" : 20, "end" : 20, "bottom" : 20 }, "pagebackgroundcolor" : "#00C800" } ],
              "contents" : [ $jsonLongText ] }
        """)

        assertTrue("the text should span several pages", pages.size >= 2)
        assertPages(List(pages.size) { "green" }, pages)
    }

    @Test
    fun jsonBackgroundColorIsStillTheFirstPageOnly() {
        val pages = generateJson("""
            { "page" : [ { "type" : "setup", "margin" : { "start" : 20, "top" : 20, "end" : 20, "bottom" : 20 }, "backgroundcolor" : "#0000C8", "pagebackgroundcolor" : "#00C800" } ],
              "contents" : [ { "type" : "text", "content" : "First" }, { "type" : "newpage" },
                             { "type" : "text", "content" : "Second" } ] }
        """)

        assertPages(listOf("blue", "green"), pages)
    }

    @Test
    fun jsonNewPageCanHaveItsOwnColor() {
        val pages = generateJson("""
            { "page" : [ { "type" : "setup", "margin" : { "start" : 20, "top" : 20, "end" : 20, "bottom" : 20 }, "pagebackgroundcolor" : "#00C800" } ],
              "contents" : [ { "type" : "newpage", "backgroundcolor" : "#C80000" }, { "type" : "newpage" } ] }
        """)

        assertPages(listOf("green", "red", "green"), pages)
    }

    @Test
    fun jsonInvalidColorsAreIgnored() {
        val pages = generateJson("""
            { "page" : [ { "type" : "setup", "margin" : { "start" : 20, "top" : 20, "end" : 20, "bottom" : 20 }, "pagebackgroundcolor" : "not a color" } ],
              "contents" : [ { "type" : "newpage", "backgroundcolor" : "#12" } ] }
        """)

        assertPages(listOf("white", "white"), pages)
    }

    @Test
    fun jsonPageBackgroundColorAppliesToNewPagesOfAnAlreadyBuiltDocument() {
        val document = SimplyPdf.with(context, output).build()
        runBlocking {
            SimplyPdf.usingJson(context, document, """
                { "page" : [ { "type" : "setup", "margin" : { "start" : 20, "top" : 20, "end" : 20, "bottom" : 20 }, "pagebackgroundcolor" : "#00C800" } ],
                  "contents" : [ { "type" : "newpage" } ] }
            """)
        }

        // The first page was already built white; pages created from the JSON are green
        assertPages(listOf("white", "green"), names(pageColors()))
    }
}
