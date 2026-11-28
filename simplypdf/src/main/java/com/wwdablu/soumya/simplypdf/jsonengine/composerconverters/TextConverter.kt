package com.wwdablu.soumya.simplypdf.jsonengine.composerconverters

import com.wwdablu.soumya.simplypdf.SimplyPdfDocument
import com.wwdablu.soumya.simplypdf.composers.properties.TextProperties
import com.wwdablu.soumya.simplypdf.jsonengine.Node
import com.wwdablu.soumya.simplypdf.jsonengine.base.ComposerConverter
import com.wwdablu.soumya.simplypdf.jsonengine.jsonText
import org.json.JSONObject

internal class TextConverter(simplyPdfDocument: SimplyPdfDocument) : ComposerConverter(simplyPdfDocument) {

    override fun generate(composeJsonObject: JSONObject) {

        //Check if properties has been defined
        val textProperties:TextProperties = getProperties(composeJsonObject, Node.TYPE_PROPERTIES)
        simplyPdfDocument.text.write(jsonText(composeJsonObject), textProperties)
    }

    override fun getTypeHandler(): String = Node.TYPE_TEXT
}