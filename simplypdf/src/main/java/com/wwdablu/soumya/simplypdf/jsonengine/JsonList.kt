package com.wwdablu.soumya.simplypdf.jsonengine

import android.util.Log
import com.google.gson.Gson
import com.wwdablu.soumya.simplypdf.composers.ListItem
import com.wwdablu.soumya.simplypdf.composers.properties.ListProperties
import com.wwdablu.soumya.simplypdf.composers.properties.ListType
import com.wwdablu.soumya.simplypdf.composers.properties.TextProperties
import org.json.JSONArray
import org.json.JSONObject

/**
 * The items and properties of a list entry or list cell:
 * { "type" : "list", "listtype" : "number", "start" : 1, "indent" : 0, "itemspacing" : 4,
 *   "numberformat" : "{n}.", "bullets" : [ "•", "◦" ], "properties" : { text properties },
 *   "items" : [ "Text", { "content" or "html" : "...", "properties" : { ... },
 *                         "listtype" : "lowerletter", "items" : [ ... ] } ] }
 * Invalid values are ignored and items that are neither text nor objects are skipped.
 */
internal fun jsonList(entry: JSONObject) : Pair<List<ListItem>, ListProperties> {
    val properties = ListProperties().apply {
        listType(entry.optString(Node.LIST_TYPE))?.let { type = it }
        textProperties = textProperties(entry) ?: TextProperties()
        start = entry.optInt(Node.LIST_START, 1)
        indent = entry.optInt(Node.LIST_INDENT, 0).coerceAtLeast(0)
        itemSpacing = entry.optInt(Node.LIST_ITEM_SPACING, 4).coerceAtLeast(0)
        entry.optString(Node.LIST_NUMBER_FORMAT).takeIf { it.isNotEmpty() }?.let { numberFormat = it }
        entry.optJSONArray(Node.LIST_BULLETS)?.let { array ->
            val symbols = (0 until array.length()).mapNotNull { (array.opt(it) as? String)?.takeIf { s -> s.isNotEmpty() } }
            if (symbols.isNotEmpty()) bulletSymbols = symbols
        }
    }
    return listItems(entry.optJSONArray(Node.LIST_ITEMS)) to properties
}

private fun listItems(array: JSONArray?) : List<ListItem> {
    if (array == null) return emptyList()
    return (0 until array.length()).mapNotNull { index ->
        when (val item = array.opt(index)) {
            is String -> ListItem(item)
            is JSONObject -> ListItem(jsonText(item), listItems(item.optJSONArray(Node.LIST_ITEMS)),
                listType(item.optString(Node.LIST_TYPE)), textProperties(item))
            else -> null
        }
    }
}

private fun textProperties(entry: JSONObject) : TextProperties? =
    entry.optJSONObject(Node.TYPE_PROPERTIES)?.let { Gson().fromJson(it.toString(), TextProperties::class.java) }

/** The list type named in the JSON, or null when none or an unknown one is given. */
internal fun listType(name: String?) : ListType? {
    val key = name?.lowercase()?.filter { it.isLetter() }
    if (key.isNullOrEmpty()) return null
    return when (key) {
        "bullet", "bullets", "disc" -> ListType.BULLET
        "number", "numbered", "numbers", "decimal" -> ListType.NUMBER
        "letter", "letters", "lowerletter", "alpha", "loweralpha" -> ListType.LOWER_LETTER
        "upperletter", "upperalpha" -> ListType.UPPER_LETTER
        "roman", "lowerroman" -> ListType.LOWER_ROMAN
        "upperroman" -> ListType.UPPER_ROMAN
        else -> null.also { Log.w("SimplyPdf", "Ignoring \"listtype\": \"$name\" is not a valid value.") }
    }
}
