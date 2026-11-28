package com.wwdablu.soumya.simplypdf.jsonengine.composerconverters

import com.wwdablu.soumya.simplypdf.SimplyPdfDocument
import com.wwdablu.soumya.simplypdf.jsonengine.Node
import com.wwdablu.soumya.simplypdf.jsonengine.base.ComposerConverter
import com.wwdablu.soumya.simplypdf.jsonengine.jsonList
import org.json.JSONObject

internal class ListConverter(simplyPdfDocument: SimplyPdfDocument) : ComposerConverter(simplyPdfDocument) {

    override fun generate(composeJsonObject: JSONObject) {
        val (items, properties) = jsonList(composeJsonObject)
        if (items.isNotEmpty()) simplyPdfDocument.list.draw(items, properties)
    }

    override fun getTypeHandler(): String = Node.TYPE_LIST
}
