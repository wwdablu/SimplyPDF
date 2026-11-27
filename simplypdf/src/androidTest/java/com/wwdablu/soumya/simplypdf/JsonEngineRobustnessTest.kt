package com.wwdablu.soumya.simplypdf

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class JsonEngineRobustnessTest {

    private lateinit var context: Context
    private lateinit var output: File

    @Before
    fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        output = File(context.cacheDir, "json_robustness_test.pdf").apply { delete() }
    }

    /** Generates the payload with the default setup and checks that a PDF was written. */
    private fun assertGenerates(payload: String) {
        runBlocking { SimplyPdf.usingJson(context, output, payload) }
        assertTrue("a PDF should be written for: $payload", output.length() > 0)
    }

    @Test
    fun contentsWithoutPage() = assertGenerates("""
        { "contents" : [ { "type" : "text", "content" : "Hello" } ] }
    """)

    @Test
    fun pageWithoutContents() = assertGenerates("""
        { "page" : [ { "type" : "header", "contents" : [ { "type" : "text", "content" : "Header" } ] } ] }
    """)

    @Test
    fun emptyPayloadStillWritesAPage() = assertGenerates("{}")

    @Test
    fun headerEntryWithoutPropertiesUsesDefaults() = assertGenerates("""
        { "page" : [ { "type" : "header", "contents" : [ { "type" : "text", "content" : "No properties" } ] } ],
          "contents" : [ { "type" : "text", "content" : "Body" } ] }
    """)

    @Test
    fun headerWithoutContentsIsIgnored() = assertGenerates("""
        { "page" : [ { "type" : "header" } ], "contents" : [ { "type" : "text", "content" : "Body" } ] }
    """)

    @Test
    fun entriesWithoutATypeAreIgnored() = assertGenerates("""
        { "page" : [ { "margin" : 5 } ],
          "contents" : [ { "content" : "No type" }, "not an object", { "type" : "text", "content" : "Body" } ] }
    """)

    @Test
    fun tableWithoutContentsOrRowsIsIgnored() = assertGenerates("""
        { "contents" : [
            { "type" : "table" },
            { "type" : "table", "contents" : [ { }, { "row" : [] } ] },
            { "type" : "text", "content" : "After the tables" }
        ] }
    """)
}
