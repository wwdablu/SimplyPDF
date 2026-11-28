package com.wwdablu.soumya.simplypdf.composers.properties

import com.google.gson.annotations.SerializedName
import com.wwdablu.soumya.simplypdf.composers.Composer
import com.wwdablu.soumya.simplypdf.composers.ShapeComposer
import com.wwdablu.soumya.simplypdf.composers.UnitComposer

class ShapeProperties : UnitComposer.Properties() {

    /** Color of the outline, or null for no outline. */
    @JvmField
    @SerializedName("linecolor")
    var lineColor: String? = "#000000"

    /** Thickness of the outline. 0 draws a hairline. */
    @JvmField
    @SerializedName("linewidth")
    var lineWidth: Float = 1f

    /** Color the shape is filled with, or null for no fill. */
    @JvmField
    @SerializedName("fillcolor")
    var fillColor: String? = null

    /** Position of the shape across the page when it is drawn in the flow of the page. */
    @JvmField
    var alignment: Composer.Alignment = Composer.Alignment.START

    override val propId = ShapeComposer::class.java.name + "Properties"
}
