package com.wwdablu.soumya.simplypdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.wwdablu.soumya.simplypdf.composers.DEFAULT_SPACING
import com.wwdablu.soumya.simplypdf.composers.properties.ImageProperties
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class DocumentLifecycleTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
    }

    private fun document(output: File) = SimplyPdf.with(context, output).build()

    // Composer.spacing

    @Test
    fun spacingKeepsAValidValue() {
        val text = document(File(context.cacheDir, "spacing_test.pdf")).text

        text.spacing = 12
        assertEquals(12, text.spacing)

        text.spacing = 0
        assertEquals(0, text.spacing)
    }

    @Test
    fun negativeSpacingResetsToTheDefault() {
        val text = document(File(context.cacheDir, "spacing_test.pdf")).text

        text.spacing = 12
        text.spacing = -3
        assertEquals(DEFAULT_SPACING, text.spacing)
    }

    // finish()

    @Test
    fun finishWritesThePdfOnce() {
        val output = File(context.cacheDir, "finish_test.pdf").apply { delete() }
        val document = document(output)

        assertTrue(runBlocking { document.finish() })
        assertTrue(output.length() > 0)
        assertFalse("a second finish should fail", runBlocking { document.finish() })
    }

    @Test
    fun finishReportsFailureWhenTheFileCannotBeWritten() {
        // A directory cannot be opened as the output file
        val document = document(context.cacheDir)

        assertFalse(runBlocking { document.finish() })
        assertFalse("the document is closed after a failed finish", runBlocking { document.finish() })
    }

    // drawFromUrl

    @Test
    fun drawFromUrlDrawsTheDownloadedImage() {
        val image = File(context.cacheDir, "draw_from_url.png")
        Bitmap.createBitmap(120, 60, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.BLUE)
            image.outputStream().use { compress(Bitmap.CompressFormat.PNG, 100, it) }
            recycle()
        }

        val document = document(File(context.cacheDir, "draw_from_url_test.pdf"))
        val before = document.pageContentHeight

        runBlocking {
            document.image.drawFromUrl(Uri.fromFile(image).toString(), context, ImageProperties())
        }

        assertTrue("the image should take up space on the page",
            document.pageContentHeight >= before + 60)
        assertTrue(runBlocking { document.finish() })
    }
}
