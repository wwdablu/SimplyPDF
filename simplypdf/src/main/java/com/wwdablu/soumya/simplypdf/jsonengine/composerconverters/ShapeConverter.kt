package com.wwdablu.soumya.simplypdf.jsonengine.composerconverters

import android.graphics.PointF
import android.util.Log
import com.wwdablu.soumya.simplypdf.SimplyPdfDocument
import com.wwdablu.soumya.simplypdf.composers.Composer
import com.wwdablu.soumya.simplypdf.composers.Shape
import com.wwdablu.soumya.simplypdf.composers.properties.ShapeProperties
import com.wwdablu.soumya.simplypdf.jsonengine.Node
import com.wwdablu.soumya.simplypdf.jsonengine.base.ComposerConverter
import org.json.JSONObject

/**
 * Draws a "shape" entry:
 * - "line": "length"
 * - "rectangle" (or "box"): "width", "height" and optionally "radius" for rounded corners
 * - "circle": "diameter", or "radius"
 * - "oval": "width" and "height"
 * - "polygon" (or "freeform"): "points" as [ [x, y], ... ]
 *
 * "properties" can have "linecolor", "linewidth", "fillcolor" and "alignment" ("start",
 * "center" or "end"). An entry that does not describe a shape is skipped with a warning.
 */
internal class ShapeConverter(simplyPdfDocument: SimplyPdfDocument) : ComposerConverter(simplyPdfDocument) {

    override fun generate(composeJsonObject: JSONObject) {

        val shape = shape(composeJsonObject)
        if (shape == null) {
            Log.w("SimplyPdf", "Ignoring shape: $composeJsonObject does not describe a shape.")
            return
        }

        val properties: ShapeProperties = getProperties(composeJsonObject, Node.TYPE_PROPERTIES)
        composeJsonObject.optJSONObject(Node.TYPE_PROPERTIES)?.optString("alignment")?.let { alignment ->
            Composer.Alignment.values().firstOrNull { it.name.equals(alignment.trim(), ignoreCase = true) }
                ?.let { properties.alignment = it }
        }
        simplyPdfDocument.shape.draw(shape, properties)
    }

    private fun JSONObject.size(key: String) : Float? =
        (opt(key) as? Number)?.toFloat()?.takeIf { it > 0f }

    private fun shape(json: JSONObject) : Shape? = when (json.optString("shape").trim().lowercase()) {
        "line" -> (json.size("length") ?: json.size("width"))?.let { Shape.Line(it) }
        "rectangle", "box" -> {
            val width = json.size("width"); val height = json.size("height")
            if (width != null && height != null) Shape.Rectangle(width, height, json.size("radius") ?: 0f) else null
        }
        "circle" -> (json.size("diameter") ?: json.size("radius")?.times(2))?.let { Shape.Circle(it) }
        "oval" -> {
            val width = json.size("width"); val height = json.size("height")
            if (width != null && height != null) Shape.Oval(width, height) else null
        }
        "polygon", "freeform" -> json.optJSONArray("points")?.let { array ->
            val points = (0 until array.length()).mapNotNull { index ->
                array.optJSONArray(index)?.takeIf { it.length() >= 2 }
                    ?.let { PointF(it.optDouble(0).toFloat(), it.optDouble(1).toFloat()) }
                    ?.takeIf { !it.x.isNaN() && !it.y.isNaN() }
            }
            if (points.size >= 2) Shape.Polygon(points) else null
        }
        else -> null
    }

    override fun getTypeHandler(): String = "shape"
}
