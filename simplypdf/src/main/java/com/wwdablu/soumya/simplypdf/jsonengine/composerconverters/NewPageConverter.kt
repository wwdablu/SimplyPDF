package com.wwdablu.soumya.simplypdf.jsonengine.composerconverters

import com.wwdablu.soumya.simplypdf.SimplyPdfDocument
import com.wwdablu.soumya.simplypdf.jsonengine.Node
import com.wwdablu.soumya.simplypdf.jsonengine.base.ComposerConverter
import com.wwdablu.soumya.simplypdf.jsonengine.parseJsonColor
import org.json.JSONObject

internal class NewPageConverter(simplyPdfDocument: SimplyPdfDocument) :  ComposerConverter(simplyPdfDocument) {

    /**
     * Starts a new page. Its background color is the entry's "backgroundcolor" when given,
     * otherwise the page background color.
     */
    override fun generate(composeJsonObject: JSONObject) {
        val color = parseJsonColor(composeJsonObject.optString(Node.NEW_PAGE_BACKGROUND_COLOR),
            Node.NEW_PAGE_BACKGROUND_COLOR)

        if (color != null) {
            simplyPdfDocument.newPage(color)
        } else {
            simplyPdfDocument.newPage()
        }
    }

    override fun getTypeHandler(): String  = "newpage"
}