package com.wwdablu.soumya.simplypdf.document

import android.content.Context
import android.graphics.Typeface
import android.os.Build
import androidx.annotation.FontRes
import androidx.core.content.res.ResourcesCompat

/**
 * Where a font comes from. The glyphs the document uses are embedded in the PDF, so it looks the
 * same in every PDF viewer, whether or not the font is installed there.
 *
 * TrueType (.ttf) and OpenType (.otf) fonts are supported.
 */
sealed class FontSource {

    /** A font file, such as one downloaded by the app. */
    class FromFile(val file: java.io.File) : FontSource()

    /** A font in the app's assets, such as "fonts/Brand-Regular.ttf". */
    class FromAsset(val path: String) : FontSource()

    /** A font resource in res/font, such as R.font.brand. */
    class FromResource(@FontRes val resId: Int) : FontSource()

    /** A typeface the app has already loaded. */
    class FromTypeface(val typeface: Typeface) : FontSource()

    /**
     * Loads the font.
     *
     * @throws IllegalArgumentException if the font is missing or is not a font file
     */
    internal fun load(context: Context) : Typeface = when (this) {
        is FromTypeface -> typeface
        is FromFile -> {
            require(file.isFile) { "Font file not found: ${file.absolutePath}" }
            loadOrFail(file.absolutePath) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) Typeface.Builder(file).build()
                else Typeface.createFromFile(file)
            }
        }
        is FromAsset -> loadOrFail("assets/$path") {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) Typeface.Builder(context.assets, path).build()
            else Typeface.createFromAsset(context.assets, path)
        }
        is FromResource -> loadOrFail("font resource $resId") { ResourcesCompat.getFont(context, resId) }
    }

    private fun loadOrFail(name: String, loader: () -> Typeface?) : Typeface {
        val typeface = try {
            loader()
        } catch (e: Exception) {
            //Older versions throw when the font is missing or cannot be read
            throw IllegalArgumentException("Cannot load the font $name", e)
        }
        //Newer versions return null instead
        return typeface ?: throw IllegalArgumentException("Cannot load the font $name")
    }
}
