package com.wwdablu.soumya.simplypdfsample

import android.content.Context
import android.graphics.PointF
import com.wwdablu.soumya.simplypdf.composers.Composer
import com.wwdablu.soumya.simplypdf.composers.Shape
import com.wwdablu.soumya.simplypdf.composers.properties.ShapeProperties
import com.wwdablu.soumya.simplypdf.composers.properties.TextProperties

class TestShapeComposer(context: Context) : CommonActions(context) {

    init {
        createSimplyPdfDocument()
        testShapes()
        finishDoc()
    }

    private fun testShapes() {

        val title = TextProperties().apply { textSize = 14 }
        val outline = ShapeProperties().apply { lineWidth = 2f }
        val filled = ShapeProperties().apply {
            lineColor = "#1565C0"
            lineWidth = 2f
            fillColor = "#BBDEFB"
        }

        simplyPdfDocument.text.write("Line", title)
        simplyPdfDocument.shape.draw(Shape.Line(simplyPdfDocument.usablePageWidth.toFloat()), outline)

        simplyPdfDocument.text.write("Rectangle, and rectangle with rounded corners", title)
        simplyPdfDocument.shape.draw(Shape.Rectangle(200f, 60f), outline)
        simplyPdfDocument.shape.draw(Shape.Rectangle(200f, 60f, cornerRadius = 12f), filled)

        simplyPdfDocument.text.write("Circle and oval, aligned to the center and the end", title)
        simplyPdfDocument.shape.draw(Shape.Circle(80f), filled.apply { alignment = Composer.Alignment.CENTER })
        simplyPdfDocument.shape.draw(Shape.Oval(160f, 60f), outline.apply { alignment = Composer.Alignment.END })

        simplyPdfDocument.text.write("Polygon: a triangle and a star", title)
        simplyPdfDocument.shape.draw(Shape.Polygon(listOf(PointF(0f, 80f), PointF(45f, 0f), PointF(90f, 80f))),
            ShapeProperties().apply { lineColor = null; fillColor = "#E53935" })
        val star = (0 until 10).map { i ->
            val radius = if (i % 2 == 0) 50.0 else 20.0
            val angle = Math.PI / 5 * i - Math.PI / 2
            PointF((radius * Math.cos(angle)).toFloat(), (radius * Math.sin(angle)).toFloat())
        }
        simplyPdfDocument.shape.draw(Shape.Polygon(star), ShapeProperties().apply {
            lineColor = "#F9A825"; lineWidth = 2f; fillColor = "#FFF59D"; alignment = Composer.Alignment.CENTER
        })
    }
}
