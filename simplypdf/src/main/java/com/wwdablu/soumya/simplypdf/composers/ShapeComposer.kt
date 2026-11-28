package com.wwdablu.soumya.simplypdf.composers

import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.wwdablu.soumya.simplypdf.SimplyPdfDocument
import com.wwdablu.soumya.simplypdf.composers.properties.ShapeProperties

/**
 * Draws shapes: lines, rectangles, circles, ovals and polygons, with an outline, a fill or both.
 */
class ShapeComposer(simplyPdfDocument: SimplyPdfDocument) : UnitComposer(simplyPdfDocument) {

    override fun getTypeHandler(): String = "shape"

    /**
     * Draws the shape at the current position and moves the position below it. A shape that does
     * not fit in the space left on the page moves to the next page.
     *
     * @param shape Shape to draw
     * @param properties Outline, fill and alignment of the shape
     * @param xMargin Margin on the X-axis
     * @param yMargin Margin above and below the shape
     */
    @JvmOverloads
    fun draw(shape: Shape, properties: ShapeProperties, xMargin: Int = 0, yMargin: Int = 0) {

        val outline = outlineWidth(properties)
        val height = shape.height + outline
        val spacing = getTopSpacing(DEFAULT_SPACING)

        //Move to a new page if the shape fits there but not in the space left on this page
        if (!canFitContentInPage((height + spacing + yMargin * 2).toInt()) && !simplyPdfDocument.isAtPageStart) {
            simplyPdfDocument.continueOnNewPage()
            simplyPdfDocument.insertEmptyLines(1)
        }

        val top = getTopSpacing(DEFAULT_SPACING)
        val x = simplyPdfDocument.startMargin + xMargin +
                alignmentTranslationX(properties.alignment, (shape.width + outline).toInt())
        val y = simplyPdfDocument.pageContentHeight + top + yMargin

        drawShape(shape, properties, x + outline / 2, y + outline / 2)
        simplyPdfDocument.addContentHeight(height.toInt() + top + yMargin * 2)
    }

    /**
     * Draws the shape with the top left of its area at ([xShift], [yShift]) on the page, without
     * changing the current position, for example over other content.
     */
    fun drawAtPosition(shape: Shape, properties: ShapeProperties, xShift: Float, yShift: Float) {
        val outline = outlineWidth(properties)
        drawShape(shape, properties, xShift + outline / 2, yShift + outline / 2)
    }

    /** The outline is centered on the edge of the shape, so half of it lies outside. */
    private fun outlineWidth(properties: ShapeProperties) : Float =
        if (properties.lineColor == null) 0f else properties.lineWidth.coerceAtLeast(0f)

    /** Draws the shape with the top left of the shape itself (inside its outline) at ([left], [top]). */
    private fun drawShape(shape: Shape, properties: ShapeProperties, left: Float, top: Float) {

        val path = Path()
        when (shape) {
            is Shape.Line -> path.apply { moveTo(left, top); lineTo(left + shape.length, top) }
            is Shape.Rectangle -> path.addRoundRect(RectF(left, top, left + shape.width, top + shape.height),
                shape.cornerRadius, shape.cornerRadius, Path.Direction.CW)
            is Shape.Circle -> path.addOval(RectF(left, top, left + shape.diameter, top + shape.diameter), Path.Direction.CW)
            is Shape.Oval -> path.addOval(RectF(left, top, left + shape.width, top + shape.height), Path.Direction.CW)
            is Shape.Polygon -> if (shape.points.isNotEmpty()) {
                val minX = shape.points.minOf { it.x }
                val minY = shape.points.minOf { it.y }
                shape.points.forEachIndexed { index, point ->
                    if (index == 0) path.moveTo(left + point.x - minX, top + point.y - minY)
                    else path.lineTo(left + point.x - minX, top + point.y - minY)
                }
                path.close()
            }
        }

        val canvas = pageCanvas
        properties.fillColor?.takeIf { shape !is Shape.Line }?.let { color ->
            canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                this.color = Color.parseColor(color)
            })
        }
        properties.lineColor?.let { color ->
            canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = properties.lineWidth.coerceAtLeast(0f)
                strokeJoin = Paint.Join.MITER
                this.color = Color.parseColor(color)
            })
        }
    }
}
