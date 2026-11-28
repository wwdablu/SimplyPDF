package com.wwdablu.soumya.simplypdf.document

import android.content.Context
import android.graphics.Typeface

/**
 * The fonts of a document, by name. Text uses one by setting
 * [com.wwdablu.soumya.simplypdf.composers.properties.TextProperties.font] to its name, and styled
 * text by a TypefaceSpan with that family name, such as `<font face="brand">` in HTML
 * (Android 9 and later).
 *
 * A name that is not registered is looked up as a font family of the system, such as "serif",
 * "monospace" or "sans-serif-condensed".
 */
class DocumentFonts internal constructor(private val context: Context) {

    private val fonts = mutableMapOf<String, Typeface>()

    /**
     * Registers a font under a name, replacing a font registered under the same name.
     *
     * @throws IllegalArgumentException if the font is missing or is not a font file
     */
    fun register(name: String, source: FontSource) {
        require(name.isNotBlank()) { "A font needs a name" }
        fonts[key(name)] = source.load(context)
    }

    /** Whether a font is registered under the name. */
    fun isRegistered(name: String) : Boolean = fonts.containsKey(key(name))

    /** The registered font with the name, if any. */
    fun registered(name: String) : Typeface? = fonts[key(name)]

    /** The font with the name: a registered one, otherwise the system font family of that name. */
    fun resolve(name: String?) : Typeface? {
        if (name.isNullOrBlank()) return null
        return registered(name) ?: Typeface.create(name.trim(), Typeface.NORMAL)
    }

    private fun key(name: String) = name.trim().lowercase()
}
