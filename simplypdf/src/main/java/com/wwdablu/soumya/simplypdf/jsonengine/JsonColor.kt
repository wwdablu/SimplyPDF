package com.wwdablu.soumya.simplypdf.jsonengine

import android.graphics.Color
import android.util.Log
import androidx.annotation.ColorInt

/**
 * Parses a color from the JSON payload, such as "#C8E6C9". Returns null, and logs a warning,
 * when the value is missing or not a valid color, so that a bad color does not stop the PDF
 * from being generated.
 */
@ColorInt
internal fun parseJsonColor(value: String?, key: String): Int? {
    if (value.isNullOrBlank()) return null
    return runCatching { Color.parseColor(value.trim()) }.getOrElse {
        Log.w("SimplyPdf", "Ignoring \"$key\": \"$value\" is not a valid color.")
        null
    }
}
