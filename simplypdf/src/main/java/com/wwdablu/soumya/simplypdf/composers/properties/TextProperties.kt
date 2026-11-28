package com.wwdablu.soumya.simplypdf.composers.properties

import android.graphics.Typeface
import android.text.Layout
import com.google.gson.annotations.SerializedName
import com.wwdablu.soumya.simplypdf.composers.TextComposer
import com.wwdablu.soumya.simplypdf.composers.UnitComposer

class TextProperties : UnitComposer.Properties() {

    @kotlin.jvm.JvmField
    @SerializedName("color")
    var textColor = "#000000"

    @kotlin.jvm.JvmField
    @SerializedName("size")
    var textSize = 10

    @kotlin.jvm.JvmField
    @SerializedName("bulletSymbol")
    var bulletSymbol: String? = ""

    @kotlin.jvm.JvmField
    @SerializedName("underline")
    var underline: Boolean = false

    @kotlin.jvm.JvmField
    @SerializedName("strikethrough")
    var strikethrough: Boolean = false

    /** Used instead of [font] when set. */
    @kotlin.jvm.JvmField
    @Transient
    var typeface: Typeface? = null

    /**
     * The name of a font registered with [com.wwdablu.soumya.simplypdf.SimplyPdf.font] or
     * [com.wwdablu.soumya.simplypdf.SimplyPdfDocument.fonts], or of a system font family such as
     * "serif" or "monospace". The default font is used when it is not set.
     */
    @kotlin.jvm.JvmField
    @SerializedName("font")
    var font: String? = null

    /** Bold text. A font without a bold style is made bold artificially. */
    @kotlin.jvm.JvmField
    @SerializedName("bold")
    var bold: Boolean = false

    /** Italic text. A font without an italic style is slanted artificially. */
    @kotlin.jvm.JvmField
    @SerializedName("italic")
    var italic: Boolean = false

    var alignment: Layout.Alignment? = Layout.Alignment.ALIGN_NORMAL
     set(value) {
         field = value ?: Layout.Alignment.ALIGN_NORMAL
     }
     get() {
         if (field == null) {
             field = Layout.Alignment.ALIGN_NORMAL
         }
         return field
     }

    fun getBulletSymbol(): String {

        if ((bulletSymbol?.length ?: 1) >= 2) {
            bulletSymbol = bulletSymbol?.substring(0, 1)
        }
        return bulletSymbol ?: ""
    }

    override val propId = TextComposer::class.java.name + "Properties"
}