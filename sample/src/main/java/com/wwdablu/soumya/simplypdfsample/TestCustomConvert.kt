package com.wwdablu.soumya.simplypdfsample

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.util.Log
import android.widget.Toast
import com.wwdablu.soumya.simplypdf.SimplyPdf
import com.wwdablu.soumya.simplypdf.SimplyPdfDocument
import com.wwdablu.soumya.simplypdf.composers.Shape
import com.wwdablu.soumya.simplypdf.composers.properties.ShapeProperties
import com.wwdablu.soumya.simplypdf.jsonengine.base.ComposerConverter
import com.wwdablu.soumya.simplypdf.jsonengine.base.PageConverter
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * JSON with types of its own: a "divider" content entry and a "stamp" page entry, handled by
 * converters the app passes to usingJson.
 */
class TestCustomConvert(context: Context) : CommonActions(context) {

    /** { "type" : "divider", "color" : "#E53935", "thickness" : 3 } draws a line across the page. */
    inner class DividerConverter(document: SimplyPdfDocument) : ComposerConverter(document) {

        override fun generate(composeJsonObject: JSONObject) {
            simplyPdfDocument.insertEmptySpace(8)
            simplyPdfDocument.shape.draw(Shape.Line(simplyPdfDocument.usablePageWidth.toFloat()),
                ShapeProperties().apply {
                    lineColor = composeJsonObject.optString("color", "#000000")
                    lineWidth = composeJsonObject.optDouble("thickness", 1.0).toFloat()
                })
            simplyPdfDocument.insertEmptySpace(8)
        }

        override fun getTypeHandler(): String = "divider"
    }

    /** { "type" : "stamp", "text" : "DRAFT" } writes the text in the top corner of the first page. */
    inner class StampConverter : PageConverter() {

        override fun generate(compose: JSONObject) {
            simplyPdfDocument.apply {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#E53935")
                    textSize = 18f
                    isFakeBoldText = true
                    textAlign = Paint.Align.RIGHT
                }
                currentPage.canvas.drawText(compose.optString("text", "SAMPLE"),
                    (startMargin + usablePageWidth).toFloat(), topMargin.toFloat() + 18f, paint)
            }
        }

        override fun getTypeHandler(): String = "stamp"
    }

    init {
        createSimplyPdfDocument()
        val handler = CoroutineExceptionHandler { _, throwable ->
            Log.e(TestCustomConvert::class.java.simpleName, "Custom converter sample failed.", throwable)
            CoroutineScope(Dispatchers.Main).launch {
                Toast.makeText(context, "PDF failed: ${throwable.message}", Toast.LENGTH_SHORT).show()
            }
        }
        CoroutineScope(Dispatchers.IO).launch(handler) {
            SimplyPdf.usingJson(context, simplyPdfDocument, JSONStruct.customConverterPayload,
                pageConverters = listOf(StampConverter()),
                composerConverters = listOf(DividerConverter(simplyPdfDocument)))
            withContext(Dispatchers.Main) { LastPdf.saved(context, outputFile, true) }
        }
    }
}
