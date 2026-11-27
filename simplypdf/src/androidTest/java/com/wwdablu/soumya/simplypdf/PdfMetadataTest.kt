package com.wwdablu.soumya.simplypdf

import android.content.Context
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.wwdablu.soumya.simplypdf.composers.properties.TextProperties
import com.wwdablu.soumya.simplypdf.document.DocumentMetadata
import com.wwdablu.soumya.simplypdf.document.PdfMetadataWriter
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.Calendar
import java.util.TimeZone

@RunWith(AndroidJUnit4::class)
class PdfMetadataTest {

    private lateinit var context: Context

    private val metadata = DocumentMetadata(
        title = "Annual Report (2026)",
        author = "সৌম্য Kar",
        subject = "Metadata test",
        keywords = listOf("pdf", "report", " "),
        creator = "SimplyPDF tests"
    )

    @Before
    fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
    }

    /** Writes a two page PDF, with the metadata if one is given, and returns its bytes. */
    private fun writePdf(name: String, metadata: DocumentMetadata?) : ByteArray {
        val output = File(context.cacheDir, name).apply { delete() }
        val builder = SimplyPdf.with(context, output)
        metadata?.let { builder.metadata(it) }
        val document = builder.build()

        document.text.write("Page one", TextProperties())
        document.newPage()
        document.text.write("Page two", TextProperties())
        assertTrue(runBlocking { document.finish() })

        return output.readBytes()
    }

    private fun ByteArray.text() = toString(Charsets.ISO_8859_1)

    @Test
    fun androidOutputIsKeptAndTheMetadataIsAppended() {
        val plain = writePdf("metadata_plain.pdf", null)
        val withMetadata = writePdf("metadata_with.pdf", metadata)

        assertTrue("metadata should add bytes", withMetadata.size > plain.size)
        assertArrayEquals("the bytes Android wrote must be unchanged", plain,
            withMetadata.copyOf(plain.size))
    }

    @Test
    fun trailerPointsToTheNewInfoAndThePreviousCrossReference() {
        val plain = writePdf("metadata_plain.pdf", null).text()
        val pdf = writePdf("metadata_with.pdf", metadata).text()

        val previousStartXref = Regex("""startxref\s+(\d+)""").findAll(plain).last().groupValues[1]
        val previousSize = Regex("""/Size\s+(\d+)""").findAll(plain).last().groupValues[1].toInt()

        val trailer = Regex("""trailer\s*<<(.*?)>>""", RegexOption.DOT_MATCHES_ALL).findAll(pdf).last().groupValues[1]
        assertTrue(trailer, trailer.contains("/Info $previousSize 0 R"))
        assertTrue(trailer, trailer.contains("/Prev $previousStartXref"))
        assertTrue(trailer, trailer.contains("/Size ${previousSize + 1}"))

        // The new startxref points at the new xref section, whose entry points at the info object
        val startXref = Regex("""startxref\s+(\d+)\s+%%EOF\s*$""").find(pdf)!!.groupValues[1].toInt()
        assertTrue(pdf.startsWith("xref\n$previousSize 1\n", startXref))
        val entry = pdf.substring(startXref).lines()[2]
        assertEquals(20, entry.length + 1)
        val infoOffset = entry.substring(0, 10).toInt()
        assertTrue(pdf.startsWith("$previousSize 0 obj", infoOffset))
    }

    @Test
    fun infoHasTheFieldsWithASCIIAndUnicodeEncoding() {
        val pdf = writePdf("metadata_with.pdf", metadata).text()
        val info = pdf.substring(pdf.lastIndexOf(" 0 obj"))

        assertTrue(info, info.contains("/Title (Annual Report \\(2026\\))"))
        assertTrue(info, info.contains("/Author <FEFF09B809CC09AE09CD09AF0020004B00610072>"))
        assertTrue(info, info.contains("/Subject (Metadata test)"))
        assertTrue("blank keywords are dropped", info.contains("/Keywords (pdf, report)"))
        assertTrue(info, info.contains("/Creator (SimplyPDF tests)"))
        assertTrue(info, info.contains("/Producer (SimplyPDF ${BuildConfig.LIBRARY_VERSION})"))
        assertTrue(info, Regex("""/CreationDate \(D:\d{14}[+-]\d\d'\d\d'\)""").containsMatchIn(info))
        assertTrue(info, info.contains("/ModDate (D:"))
    }

    @Test
    fun fieldsThatAreNotSetAreLeftOut() {
        val pdf = writePdf("metadata_title_only.pdf", DocumentMetadata(title = "Only a title")).text()
        val info = pdf.substring(pdf.lastIndexOf(" 0 obj"))

        assertTrue(info.contains("/Title (Only a title)"))
        listOf("/Author", "/Subject", "/Keywords", "/Creator").forEach {
            assertFalse("$it should be left out", info.contains(it))
        }
        assertTrue("the default producer is still written", info.contains("/Producer (SimplyPDF"))
    }

    @Test
    fun producerCanBeOverridden() {
        val pdf = writePdf("metadata_producer.pdf", DocumentMetadata(producer = "My Producer")).text()

        assertTrue(pdf.substring(pdf.lastIndexOf(" 0 obj")).contains("/Producer (My Producer)"))
    }

    @Test
    fun withoutMetadataTheFileIsOnlyWhatAndroidWrote() {
        val pdf = writePdf("metadata_plain.pdf", null).text()

        assertEquals("one trailer only", 1, Regex("trailer").findAll(pdf).count())
        assertFalse(pdf.contains("/Prev"))
    }

    @Test
    fun androidPdfRendererOpensTheFileWithAllPages() {
        writePdf("metadata_with.pdf", metadata)

        ParcelFileDescriptor.open(File(context.cacheDir, "metadata_with.pdf"),
            ParcelFileDescriptor.MODE_READ_ONLY).use { descriptor ->
            PdfRenderer(descriptor).use { renderer -> assertEquals(2, renderer.pageCount) }
        }
    }

    @Test
    fun metadataFromTheJsonSetupIsWritten() {
        val output = File(context.cacheDir, "metadata_json.pdf").apply { delete() }
        runBlocking {
            SimplyPdf.usingJson(context, output, """
                { "page" : [ { "type" : "setup",
                               "metadata" : { "title" : "From JSON", "author" : "Json Author",
                                              "keywords" : [ "a", "b" ] } } ],
                  "contents" : [ { "type" : "text", "content" : "Body" } ] }
            """)
        }
        val pdf = output.readBytes().text()

        assertTrue(pdf.contains("/Title (From JSON)"))
        assertTrue(pdf.contains("/Author (Json Author)"))
        assertTrue(pdf.contains("/Keywords (a, b)"))
    }

    /** Generates the payload into an already built document, as usingJson(context, document, ...) does. */
    private fun generateIntoDocument(name: String, payload: String,
                                     builderMetadata: DocumentMetadata? = null) : String {
        val output = File(context.cacheDir, name).apply { delete() }
        val builder = SimplyPdf.with(context, output)
        builderMetadata?.let { builder.metadata(it) }
        val document = builder.build()

        runBlocking { SimplyPdf.usingJson(context, document, payload) }
        return output.readBytes().text()
    }

    private fun setupWithMetadata(metadata: String) = """
        { "page" : [ { "type" : "setup", "metadata" : $metadata } ],
          "contents" : [ { "type" : "text", "content" : "Body" } ] }
    """

    @Test
    fun metadataFromJsonIsWrittenIntoAnAlreadyBuiltDocument() {
        val pdf = generateIntoDocument("metadata_json_document.pdf",
            setupWithMetadata("""{ "title" : "Into a built document", "subject" : "JSON" }"""))

        assertTrue(pdf.contains("/Title (Into a built document)"))
        assertTrue(pdf.contains("/Subject (JSON)"))
    }

    @Test
    fun jsonMetadataOverridesOnlyTheFieldsItSets() {
        val pdf = generateIntoDocument("metadata_json_override.pdf",
            setupWithMetadata("""{ "title" : "Title from JSON" }"""),
            DocumentMetadata(title = "Title from builder", author = "Author from builder"))
        val info = pdf.substring(pdf.lastIndexOf(" 0 obj"))

        assertTrue(info, info.contains("/Title (Title from JSON)"))
        assertTrue(info, info.contains("/Author (Author from builder)"))
    }

    @Test
    fun jsonKeywordsCanBeACommaSeparatedString() {
        val pdf = generateIntoDocument("metadata_json_keywords.pdf",
            setupWithMetadata("""{ "keywords" : "one, two , ,three" }"""))

        assertTrue(pdf.contains("/Keywords (one, two, three)"))
    }

    @Test
    fun jsonValuesThatAreNotTextAreIgnored() {
        val pdf = generateIntoDocument("metadata_json_types.pdf",
            setupWithMetadata("""{ "title" : 42, "author" : "Real author", "keywords" : { "a" : 1 } }"""))
        val info = pdf.substring(pdf.lastIndexOf(" 0 obj"))

        assertFalse(info, info.contains("/Title"))
        assertFalse(info, info.contains("/Keywords"))
        assertTrue(info, info.contains("/Author (Real author)"))
    }

    @Test
    fun withoutJsonMetadataTheBuilderMetadataIsKept() {
        val pdf = generateIntoDocument("metadata_json_none.pdf",
            """{ "contents" : [ { "type" : "text", "content" : "Body" } ] }""",
            DocumentMetadata(title = "Builder only"))

        assertTrue(pdf.contains("/Title (Builder only)"))
    }

    @Test
    fun pdfStringsAreEscapedOrHexEncoded() {
        assertEquals("""(a \(b\) c\\d)""", PdfMetadataWriter.pdfString("""a (b) c\d"""))
        assertEquals("<FEFF00E9>", PdfMetadataWriter.pdfString("é"))
        assertEquals("<FEFF0061000A0062>", PdfMetadataWriter.pdfString("a\nb"))
        // Characters outside the basic plane are written as a surrogate pair
        assertEquals("<FEFFD83DDE00>", PdfMetadataWriter.pdfString("\uD83D\uDE00"))
    }

    @Test
    fun pdfDatesIncludeTheTimeZoneOffset() {
        fun at(zone: String) = Calendar.getInstance(TimeZone.getTimeZone(zone)).apply {
            clear()
            set(2026, Calendar.NOVEMBER, 27, 9, 5, 7)
        }

        assertEquals("D:20261127090507+00'00'", PdfMetadataWriter.pdfDate(at("UTC")))
        assertEquals("D:20261127090507+05'30'", PdfMetadataWriter.pdfDate(at("Asia/Kolkata")))
        assertEquals("D:20261127090507-08'00'", PdfMetadataWriter.pdfDate(at("America/Los_Angeles")))
    }
}
