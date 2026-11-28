package com.wwdablu.soumya.simplypdf.jsonengine.setup

import android.graphics.Color
import android.print.PrintAttributes
import android.util.Log
import com.google.gson.Gson
import com.wwdablu.soumya.simplypdf.SimplyPdf
import com.wwdablu.soumya.simplypdf.SimplyPdfDocument
import com.wwdablu.soumya.simplypdf.document.DocumentInfo
import com.wwdablu.soumya.simplypdf.document.Margin
import com.wwdablu.soumya.simplypdf.jsonengine.Node
import com.wwdablu.soumya.simplypdf.jsonengine.parseJsonColor

internal class SetupHandler(private val simplyPdf: SimplyPdf,
                            private val setupJson: String) {

    fun apply() : SimplyPdfDocument {

        val setupInfo: Setup = Gson().fromJson(setupJson, Setup::class.java)

        //Apply margins
        simplyPdf.margin(if(setupInfo.margin == null) {
            Margin.none
        } else {
            Margin(setupInfo.margin.start, setupInfo.margin.top, setupInfo.margin.end, setupInfo.margin.bottom)
        })

        //Paper, orientation and color mode default to A4, portrait and color
        simplyPdf.paperSize(PaperSize.parse(setupInfo.paperSize) ?: PrintAttributes.MediaSize.ISO_A4)
        simplyPdf.paperOrientation(when (setupInfo.orientation?.trim()?.lowercase()) {
            "landscape" -> DocumentInfo.Orientation.LANDSCAPE
            null, "", "portrait" -> DocumentInfo.Orientation.PORTRAIT
            else -> DocumentInfo.Orientation.PORTRAIT.also { warn("orientation", setupInfo.orientation) }
        })
        simplyPdf.colorMode(when (setupInfo.colorMode?.trim()?.lowercase()) {
            "mono", "monochrome" -> DocumentInfo.ColorMode.MONO
            null, "", "color", "colour" -> DocumentInfo.ColorMode.COLOR
            else -> DocumentInfo.ColorMode.COLOR.also { warn("colormode", setupInfo.colorMode) }
        })
        parseJsonColor(setupInfo.pageBackgroundColor, Node.PAGE_SETUP_PAGE_BACKGROUND_COLOR)
            ?.let { simplyPdf.pageBackgroundColor(it) }

        //The first page has its own color when one is given, otherwise the page background color
        setupInfo.backgroundColor?.let { simplyPdf.firstPageBackgroundColor(Color.parseColor(it)) }

        return simplyPdf.build()
    }

    private fun warn(key: String, value: String?) =
        Log.w("SimplyPdf", "Ignoring \"$key\": \"$value\" is not a valid value.")
}