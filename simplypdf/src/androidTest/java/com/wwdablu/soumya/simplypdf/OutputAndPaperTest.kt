package com.wwdablu.soumya.simplypdf

import android.content.Context
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.wwdablu.soumya.simplypdf.composers.properties.TextProperties
import com.wwdablu.soumya.simplypdf.document.DocumentMetadata
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.OutputStream

@RunWith(AndroidJUnit4::class)
class OutputAndPaperTest {

    private lateinit var context: Context
    private lateinit var file: File

    @Before
    fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        file = File(context.cacheDir, "output_test.pdf").apply { delete() }
    }

    /** A stream that records whether it was closed. */
    private class TrackedStream : OutputStream() {
        val bytes = ByteArrayOutputStream()
        var closed = false
        override fun write(b: Int) = bytes.write(b)
        override fun write(b: ByteArray, off: Int, len: Int) = bytes.write(b, off, len)
        override fun close() { closed = true }
    }

    private fun write(builder: SimplyPdf) {
        val document = builder.metadata(DocumentMetadata(title = "Output test")).build()
        document.text.write("Hello", TextProperties())
        assertTrue(runBlocking { document.finish() })
    }

    private fun pageSizes(pdf: File) : List<Pair<Int, Int>> =
        ParcelFileDescriptor.open(pdf, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
            PdfRenderer(fd).use { renderer ->
                (0 until renderer.pageCount).map { i -> renderer.openPage(i).use { it.width to it.height } }
            }
        }

    private fun ByteArray.text() = toString(Charsets.ISO_8859_1)

    private fun tempFiles() = context.cacheDir.listFiles { f -> f.name.startsWith("simplypdf") }?.size ?: 0

    // Output targets

    @Test
    fun streamGetsTheWholePdfWithMetadataAndIsNotClosed() {
        val stream = TrackedStream()
        write(SimplyPdf.with(context, stream))

        val pdf = stream.bytes.toByteArray().text()
        assertTrue(pdf.startsWith("%PDF"))
        assertTrue(pdf.contains("/Title (Output test)"))
        assertTrue(pdf.trimEnd().endsWith("%%EOF"))
        assertFalse("the caller's stream must not be closed", stream.closed)
    }

    @Test
    fun streamOutputLeavesNoTemporaryFileBehind() {
        val before = tempFiles()
        write(SimplyPdf.with(context, TrackedStream()))

        assertEquals(before, tempFiles())
    }

    @Test
    fun uriGetsTheWholePdf() {
        write(SimplyPdf.with(context, Uri.fromFile(file)))

        assertTrue(file.readBytes().text().contains("/Title (Output test)"))
        assertEquals(1, pageSizes(file).size)
    }

    @Test
    fun uriOutputReplacesALongerExistingFile() {
        file.writeBytes(ByteArray(2_000_000) { 'x'.code.toByte() })
        write(SimplyPdf.with(context, Uri.fromFile(file)))

        val bytes = file.readBytes()
        assertTrue("the old content should be gone, size ${bytes.size}", bytes.size < 2_000_000)
        assertTrue(bytes.text().startsWith("%PDF"))
        assertEquals(1, pageSizes(file).size)
    }

    @Test
    fun jsonCanBeWrittenToAStreamAndAUri() {
        val payload = """{ "contents" : [ { "type" : "text", "content" : "Hello" } ] }"""

        val stream = TrackedStream()
        runBlocking { SimplyPdf.usingJson(context, stream, payload) }
        assertTrue(stream.bytes.toByteArray().text().startsWith("%PDF"))
        assertFalse(stream.closed)

        runBlocking { SimplyPdf.usingJson(context, Uri.fromFile(file), payload) }
        assertEquals(1, pageSizes(file).size)
    }

    // JSON paper setup

    private fun jsonPageSize(setup: String) : Pair<Int, Int> {
        runBlocking {
            SimplyPdf.usingJson(context, file,
                """{ "page" : [ { "type" : "setup" $setup } ], "contents" : [ { "type" : "text", "content" : "Hello" } ] }""")
        }
        return pageSizes(file).first()
    }

    /** Page sizes in points are fractional, such as A4 at 595.4 x 841.7; the renderer rounds them down. */
    private fun assertSize(expected: Pair<Int, Int>, actual: Pair<Int, Int>) = assertTrue(
        "expected about $expected but was $actual",
        kotlin.math.abs(expected.first - actual.first) <= 1 && kotlin.math.abs(expected.second - actual.second) <= 1)

    @Test
    fun jsonPaperSizeDefaultsToA4Portrait() {
        assertSize(595 to 842, jsonPageSize(""))
    }

    @Test
    fun jsonPaperSizeByName() {
        assertSize(612 to 792, jsonPageSize(""", "papersize" : "letter" """))
        assertSize(420 to 595, jsonPageSize(""", "papersize" : "A5" """))
        assertSize(612 to 1008, jsonPageSize(""", "papersize" : "NA_LEGAL" """))
    }

    @Test
    fun jsonLandscapeOrientation() {
        assertSize(842 to 595, jsonPageSize(""", "papersize" : "A4", "orientation" : "landscape" """))
    }

    @Test
    fun jsonCustomPaperSizeInMillimetres() {
        // 100 x 150 mm is 283.5 x 425.2 points
        val (width, height) = jsonPageSize(""", "papersize" : { "width" : 100, "height" : 150 } """)
        assertTrue("width $width", width in 283..284)
        assertTrue("height $height", height in 425..426)
    }

    @Test
    fun jsonInvalidValuesFallBackToA4PortraitColor() {
        assertSize(595 to 842, jsonPageSize(
            """, "papersize" : "Z99", "orientation" : "sideways", "colormode" : "rainbow" """))
        assertSize(595 to 842, jsonPageSize(""", "papersize" : { "width" : -5, "height" : 10 } """))
    }

    @Test
    fun jsonMonoColorModeGenerates() {
        assertSize(595 to 842, jsonPageSize(""", "colormode" : "mono" """))
    }
}
