package com.wwdablu.soumya.simplypdf.jsonengine

import androidx.core.text.HtmlCompat
import org.json.JSONObject

/**
 * The text of a text entry or text cell. "html" holds styled text, such as
 * "Total: <b>42</b> <font color='#C00000'>overdue</font>", and is used when present; otherwise
 * "content" holds plain text.
 */
internal fun jsonText(entry: JSONObject) : CharSequence {
    val html = entry.optString(Node.COMPOSER_TEXT_HTML)
    if (entry.has(Node.COMPOSER_TEXT_HTML) && html.isNotEmpty()) {
        //Block tags such as <p> leave a trailing line break, which would add an empty line
        return HtmlCompat.fromHtml(html, HtmlCompat.FROM_HTML_MODE_COMPACT).trimEnd()
    }
    return entry.optString(Node.COMPOSER_TEXT_CONTENT)
}
