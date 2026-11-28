package com.wwdablu.soumya.simplypdf.jsonengine.setup

import android.print.PrintAttributes
import android.util.Log
import com.google.gson.JsonElement
import java.lang.reflect.Modifier

/**
 * Paper sizes for the JSON page setup.
 */
internal object PaperSize {

    private const val TAG = "SimplyPdf"
    private const val MILS_PER_MM = 1000.0 / 25.4

    /** Every paper size Android knows, by its constant name, such as ISO_A4 or NA_LETTER. */
    private val known: Map<String, PrintAttributes.MediaSize> by lazy {
        PrintAttributes.MediaSize::class.java.fields
            .filter { Modifier.isStatic(it.modifiers) && it.type == PrintAttributes.MediaSize::class.java }
            .associate { it.name to it.get(null) as PrintAttributes.MediaSize }
    }

    /** Prefixes tried in order when a short name is given: "A4" is ISO_A4, "LETTER" is NA_LETTER. */
    private val prefixes = listOf("", "ISO_", "NA_", "JIS_", "JPN_", "PRC_", "ROC_", "OM_", "UNKNOWN_")

    /**
     * Reads "papersize": a name such as "A4", "A5", "LETTER", "LEGAL" or any Android
     * PrintAttributes.MediaSize constant such as "ISO_B5" or "NA_TABLOID", or an object with the
     * "width" and "height" of the paper in millimetres. Returns null, and logs a warning, when the
     * value is missing or not a known size.
     */
    fun parse(value: JsonElement?) : PrintAttributes.MediaSize? {
        if (value == null || value.isJsonNull) return null

        val size = when {
            value.isJsonPrimitive && value.asJsonPrimitive.isString -> byName(value.asString)
            value.isJsonObject -> custom(value)
            else -> null
        }
        if (size == null) {
            Log.w(TAG, "Ignoring \"papersize\": $value is not a known paper size.")
        }
        return size
    }

    private fun byName(name: String) : PrintAttributes.MediaSize? {
        val key = name.trim().uppercase().replace(' ', '_').replace('-', '_')
        return prefixes.firstNotNullOfOrNull { known[it + key] }
    }

    private fun custom(value: JsonElement) : PrintAttributes.MediaSize? {
        val size = value.asJsonObject
        val width = size.get("width")?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isNumber }?.asDouble
        val height = size.get("height")?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isNumber }?.asDouble
        if (width == null || height == null || width <= 0 || height <= 0) return null

        val widthMils = (width * MILS_PER_MM).toInt()
        val heightMils = (height * MILS_PER_MM).toInt()
        return PrintAttributes.MediaSize("SIMPLYPDF_${widthMils}x$heightMils", "Custom", widthMils, heightMils)
    }
}
