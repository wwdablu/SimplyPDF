package com.wwdablu.soumya.simplypdf.jsonengine.setup

import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName

data class Setup(

    @SerializedName("type")
    val type: String,

    @SerializedName("margin")
    val margin: Margin?,

    /** Background color of the first page. */
    @SerializedName("backgroundcolor")
    val backgroundColor: String?,

    /** Background color of every page, unless a page has its own. */
    @SerializedName("pagebackgroundcolor")
    val pageBackgroundColor: String? = null,

    /** A paper size name such as "A4" or "LETTER", or { "width", "height" } in millimetres. */
    @SerializedName("papersize")
    val paperSize: JsonElement? = null,

    /** "portrait" or "landscape". */
    @SerializedName("orientation")
    val orientation: String? = null,

    /** "color" or "mono". */
    @SerializedName("colormode")
    val colorMode: String? = null
)
