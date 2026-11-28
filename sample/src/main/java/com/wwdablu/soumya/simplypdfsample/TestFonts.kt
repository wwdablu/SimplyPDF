package com.wwdablu.soumya.simplypdfsample

import android.content.Context
import android.graphics.Typeface
import androidx.core.text.HtmlCompat
import com.wwdablu.soumya.simplypdf.composers.properties.TableProperties
import com.wwdablu.soumya.simplypdf.composers.properties.TextProperties
import com.wwdablu.soumya.simplypdf.composers.properties.cell.TextCell
import com.wwdablu.soumya.simplypdf.document.FontSource
import java.io.File

/**
 * Fonts embedded in the PDF. A font file is registered under a name and text uses it by that
 * name. Fonts in assets (FontSource.FromAsset) and res/font (FontSource.FromResource) work the
 * same way; this sample uses a font file of the device, as an app would use a downloaded one.
 */
class TestFonts(context: Context) : CommonActions(context) {

    init {
        createSimplyPdfDocument()
        registerFonts()
        testFonts()
        finishDoc()
    }

    private fun registerFonts() {
        val script = listOf("DancingScript-Regular.ttf", "ComingSoon.ttf")
            .map { File("/system/fonts", it) }.firstOrNull { it.isFile }
        simplyPdfDocument.fonts.register("script",
            if (script != null) FontSource.FromFile(script) else FontSource.FromTypeface(Typeface.SERIF))
    }

    private fun testFonts() {
        val text = TextProperties().apply { textSize = 14 }

        simplyPdfDocument.text.write("Fonts embedded in the PDF",
            TextProperties().apply { font = "script"; textSize = 36; textColor = "#6A1B9A" })
        simplyPdfDocument.text.write("The heading uses a font file registered as \"script\". Only the letters " +
                "used are embedded, so the PDF looks the same in every viewer.", text)
        simplyPdfDocument.insertEmptySpace(12)

        listOf("serif", "monospace", "sans-serif-condensed", "sans-serif-light").forEach { family ->
            simplyPdfDocument.text.write("System font family \"$family\": The quick brown fox jumps over the lazy dog",
                TextProperties().apply { font = family; textSize = 14 })
        }
        simplyPdfDocument.insertEmptySpace(12)

        simplyPdfDocument.text.write("Bold", TextProperties().apply { font = "script"; textSize = 24; bold = true })
        simplyPdfDocument.text.write("Italic", TextProperties().apply { font = "serif"; textSize = 24; italic = true })
        simplyPdfDocument.text.write("Bold and italic", TextProperties().apply { textSize = 24; bold = true; italic = true })
        simplyPdfDocument.insertEmptySpace(12)

        simplyPdfDocument.text.write(HtmlCompat.fromHtml("Styled text can switch fonts: plain, " +
                "<font face=\"script\">the registered script font</font> and <font face=\"monospace\">monospace</font> " +
                "(registered fonts in styled text need Android 9).", HtmlCompat.FROM_HTML_MODE_COMPACT), text)
        simplyPdfDocument.insertEmptySpace(12)

        val half = simplyPdfDocument.table.resolveRowWidths(listOf(50, 50))
        simplyPdfDocument.table.draw(listOf(
            listOf(TextCell("Fonts in table cells", TextProperties().apply { font = "script"; textSize = 20 }, half[0]),
                TextCell("monospace 12345", TextProperties().apply { font = "monospace"; textSize = 14 }, half[1])),
            listOf(TextCell("Bengali with the default font: সহজ পিডিএফ", text, half[0]),
                TextCell("Hindi with the default font: सरल पीडीएफ", text, half[1]))
        ), TableProperties().apply { borderWidth = 1 })
    }
}
