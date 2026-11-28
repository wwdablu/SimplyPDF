package com.wwdablu.soumya.simplypdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.os.Build
import androidx.core.text.HtmlCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.wwdablu.soumya.simplypdf.composers.properties.TextProperties
import com.wwdablu.soumya.simplypdf.composers.properties.cell.Cell
import com.wwdablu.soumya.simplypdf.composers.properties.cell.TextCell
import com.wwdablu.soumya.simplypdf.document.FontSource
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class FontEmbeddingTest {

    private lateinit var context: Context
    private lateinit var output: File
    private lateinit var fontFile: File
    private lateinit var fontName: String

    @Before
    fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        output = File(context.cacheDir, "font_test.pdf").apply { delete() }

        //A font file that is not the default font, copied as an app would download one
        val systemFont = listOf("DancingScript-Regular.ttf", "ComingSoon.ttf", "CutiveMono.ttf")
            .map { File("/system/fonts", it) }.firstOrNull { it.isFile }
        assumeTrue("needs one of the test fonts on the device", systemFont != null)
        fontName = systemFont!!.nameWithoutExtension.substringBefore("-")
        fontFile = File(context.cacheDir, "test_font.ttf")
        systemFont.copyTo(fontFile, overwrite = true)
    }

    private fun pdfText() = output.readBytes().toString(Charsets.ISO_8859_1)

    private fun finish(document: SimplyPdfDocument) = assertTrue(runBlocking { document.finish() })

    /** The font names embedded in the PDF. */
    private fun embeddedFonts() = Regex("/BaseFont\\s*/([^\\s/>]+)").findAll(pdfText()).map { it.groupValues[1] }.toSet()

    private fun assertEmbedded() {
        val fonts = embeddedFonts()
        assertTrue("$fontName should be embedded, found $fonts", fonts.any { it.contains(fontName) })
        assertTrue("the font program should be embedded", pdfText().contains("/FontFile"))
    }

    @Test
    fun fontFromAFileIsEmbedded() {
        val document = SimplyPdf.with(context, output).font("brand", FontSource.FromFile(fontFile)).build()
        document.text.write("Embedded font", TextProperties().apply { font = "brand"; textSize = 20 })
        finish(document)

        assertEmbedded()
    }

    @Test
    fun withoutTheFontPropertyTheFontIsNotUsed() {
        val document = SimplyPdf.with(context, output).font("brand", FontSource.FromFile(fontFile)).build()
        document.text.write("Default font", TextProperties())
        finish(document)

        assertFalse(embeddedFonts().any { it.contains(fontName) })
    }

    @Test
    fun fontNamesIgnoreCaseAndCanBeRegisteredOnTheDocument() {
        val document = SimplyPdf.with(context, output).build()
        document.fonts.register("Brand", FontSource.FromFile(fontFile))
        document.text.write("Embedded font", TextProperties().apply { font = " brand " })
        finish(document)

        assertEmbedded()
    }

    @Test
    fun fontInATableCellIsEmbedded() {
        val document = SimplyPdf.with(context, output).font("brand", FontSource.FromFile(fontFile)).build()
        document.table.draw(listOf(listOf(TextCell("In a cell", TextProperties().apply { font = "brand" }, Cell.MATCH_PARENT))),
            com.wwdablu.soumya.simplypdf.composers.properties.TableProperties())
        finish(document)

        assertEmbedded()
    }

    @Test
    fun htmlFontFaceUsesARegisteredFont() {
        assumeTrue("TypefaceSpan with a font needs Android 9", Build.VERSION.SDK_INT >= Build.VERSION_CODES.P)
        val document = SimplyPdf.with(context, output).font("brand", FontSource.FromFile(fontFile)).build()
        document.text.write(HtmlCompat.fromHtml("Plain and <font face=\"brand\">branded</font>", HtmlCompat.FROM_HTML_MODE_COMPACT),
            TextProperties())
        finish(document)

        assertEmbedded()
    }

    @Test(expected = IllegalArgumentException::class)
    fun aMissingFontFileIsReported() {
        SimplyPdf.with(context, output).font("brand", FontSource.FromFile(File(context.cacheDir, "missing.ttf")))
    }

    @Test(expected = IllegalArgumentException::class)
    fun aFileThatIsNotAFontIsReported() {
        val notAFont = File(context.cacheDir, "not_a_font.ttf").apply { writeText("not a font") }
        SimplyPdf.with(context, output).font("brand", FontSource.FromFile(notAFont))
    }

    @Test(expected = IllegalArgumentException::class)
    fun aMissingAssetIsReported() {
        SimplyPdf.with(context, output).font("brand", FontSource.FromAsset("fonts/missing.ttf"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun aMissingResourceIsReported() {
        SimplyPdf.with(context, output).font("brand", FontSource.FromResource(0))
    }

    @Test
    fun systemFontFamiliesCanBeNamed() {
        val document = SimplyPdf.with(context, output).build()
        val mono = TextProperties().apply { font = "monospace"; textSize = 20 }
        val narrow = document.text.measureContentWidth("iiiiiiii", mono, 1000, 0)
        val wide = document.text.measureContentWidth("MMMMMMMM", mono, 1000, 0)

        assertEquals("every letter of a monospace font is equally wide", narrow, wide)
    }

    /** Dark pixels on the first page: thicker strokes give more. */
    private fun inkOf(properties: TextProperties) : Int {
        val document = SimplyPdf.with(context, output).font("brand", FontSource.FromFile(fontFile)).build()
        document.text.write("Some text in bold", properties)
        finish(document)
        return ParcelFileDescriptor.open(output, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
            PdfRenderer(fd).use { renderer ->
                renderer.openPage(0).use { page ->
                    val bitmap = Bitmap.createBitmap(page.width, page.height, Bitmap.Config.ARGB_8888)
                    bitmap.eraseColor(Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    val pixels = IntArray(bitmap.width * bitmap.height)
                    bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
                    bitmap.recycle()
                    pixels.count { Color.red(it) < 128 }
                }
            }
        }
    }

    @Test
    fun boldTextHasThickerStrokes() {
        val regular = inkOf(TextProperties().apply { font = "brand"; textSize = 30 })
        val bold = inkOf(TextProperties().apply { font = "brand"; textSize = 30; bold = true })

        assertTrue("bold $bold should have more ink than regular $regular", bold > regular * 1.1)
    }

    @Test
    fun jsonFontsAreRegisteredAndUsed() {
        runBlocking {
            SimplyPdf.usingJson(context, output, """
                { "page" : [ { "type" : "setup", "fonts" : {
                      "brand" : "${fontFile.absolutePath}",
                      "missing" : "fonts/missing.ttf",
                      "empty" : "" } } ],
                  "contents" : [
                      { "type" : "text", "content" : "Branded", "properties" : { "font" : "brand", "size" : 20, "italic" : true } },
                      { "type" : "text", "content" : "Missing font, default font", "properties" : { "font" : "missing" } },
                      { "type" : "table", "contents" : [ { "row" : [
                          { "type" : "text", "content" : "Cell", "properties" : { "font" : "brand" } } ] } ] } ] }
            """)
        }
        assertEmbedded()
    }

    @Test
    fun jsonFontsAlsoWorkForADocumentBuiltInCode() {
        val document = SimplyPdf.with(context, output).build()
        runBlocking {
            SimplyPdf.usingJson(context, document, """
                { "page" : [ { "type" : "setup", "fonts" : { "brand" : "file://${fontFile.absolutePath}" } } ],
                  "contents" : [ { "type" : "text", "content" : "Branded", "properties" : { "font" : "brand" } } ] }
            """)
        }
        assertEmbedded()
    }
}
