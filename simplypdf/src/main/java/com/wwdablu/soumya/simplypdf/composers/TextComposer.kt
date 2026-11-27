package com.wwdablu.soumya.simplypdf.composers

import android.graphics.Color
import android.graphics.Paint
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.wwdablu.soumya.simplypdf.SimplyPdfDocument
import com.wwdablu.soumya.simplypdf.composers.properties.TextProperties
import com.wwdablu.soumya.simplypdf.composers.properties.cell.Cell
import kotlin.math.ceil

const val BULLET_SPACING = 10
const val BOTTOM_SPACING = 5

class TextComposer(simplyPdfDocument: SimplyPdfDocument) : UnitComposer(simplyPdfDocument) {

    override fun getTypeHandler(): String = "text"

    /**
     * Draws text on the canvas with the provided params
     *
     * @param text Text to draw
     * @param properties TextProperties to use
     * @param pageWidth Width to consider when rendering the text
     * @param xMargin Margin to be provided on the X-axis on both the sides
     * @param yMargin Margin to be provided on the Y-axis on both the sides
     */
    fun write(text: String,
              properties: TextProperties,
              pageWidth: Int = simplyPdfDocument.usablePageWidth,
              xMargin: Int = 0,
              yMargin: Int = 0) {

        write(text, properties, pageWidth, xMargin, yMargin, 0, null, true)
    }

    /**
     * Draws text on the canvas with the provided params
     *
     * @param text Text to draw
     * @param properties TextProperties to use
     * @param pageWidth Width to consider when rendering the text
     * @param xMargin Margin to be provided on the X-axis on both the sides
     * @param yMargin Margin to be provided on the Y-axis on both the sides
     * @param cell Cell object within which the text is rendered. Can be null.
     * @param performDraw Whether actual draw will be called
     */
    internal fun write(text: String,
              properties: TextProperties,
              pageWidth: Int,
              xMargin: Int,
              yMargin: Int,
              xShift: Int,
              cell: Cell?,
              performDraw: Boolean) : Int {

        val textPaint = createTextPaint(properties)

        val widthAdjustForProperties = bulletWidth(properties, textPaint)

        //No room left for the text, for example a cell narrower than its margins: draw nothing
        val textWidth = pageWidth - widthAdjustForProperties - (xMargin * 2)
        if (textWidth <= 0) {
            return 0
        }

        var bulletMarker: StaticLayout? = null
        val isCellContent: Boolean = cell != null

        if (hasBullet(properties)) {
            bulletMarker = StaticLayout.Builder.obtain(properties.getBulletSymbol(), 0, 0, textPaint,
                simplyPdfDocument.usablePageWidth)
                .setText(properties.getBulletSymbol())
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setIncludePad(false)
                .build()
        }

        val staticLayout = buildTextLayout(text, properties, textPaint, textWidth)

        val textLineSpacing = getTopSpacing(if (isCellContent) 0 else DEFAULT_SPACING)
        if (performDraw && !canFitContentInPage(textLineSpacing + staticLayout.height)) {
            simplyPdfDocument.newPage()
            simplyPdfDocument.insertEmptyLines(1)
        }

        pageCanvas.save()
        pageCanvas.translate(if(isCellContent) (xShift + xMargin).toFloat() else
            (xShift + xMargin).toFloat() + simplyPdfDocument.startMargin,
            (if(isCellContent) yMargin.toFloat()/2f else yMargin.toFloat()) +
                    (simplyPdfDocument.pageContentHeight + textLineSpacing).toFloat())

        if (performDraw && bulletMarker != null) {
            bulletMarker.draw(pageCanvas)
        }

        setTextPaintProperties(textPaint, Paint.UNDERLINE_TEXT_FLAG, properties.underline)
        setTextPaintProperties(textPaint, Paint.STRIKE_THRU_TEXT_FLAG, properties.strikethrough)

        pageCanvas.translate(widthAdjustForProperties.toFloat(), 0f)

        val finalContentHeight = staticLayout.height + textLineSpacing + yMargin
        if (performDraw) {
            staticLayout.draw(pageCanvas)
        }
        pageCanvas.restore()

        if(performDraw && !isCellContent) {
            simplyPdfDocument.addContentHeight(finalContentHeight + BOTTOM_SPACING)
        }

        //After every write remove the flags. Will be set again for the next write call
        setTextPaintProperties(textPaint, Paint.UNDERLINE_TEXT_FLAG, false)
        setTextPaintProperties(textPaint, Paint.STRIKE_THRU_TEXT_FLAG, false)

        return finalContentHeight
    }

    /**
     * Draws text on the canvas with the provided params
     *
     * @param text Text to draw
     * @param properties TextProperties to use
     * @param pageWidth Width to consider when rendering the text
     * @param xShift offset from the start of the page on the X-axis
     * @param yShift offset from the top of the page on the Y-axis
     */
    fun writeAtPosition(text: String,
                        properties: TextProperties,
                        pageWidth: Int = simplyPdfDocument.usablePageWidth,
                        xShift: Int = 0,
                        yShift: Int = 0
    ) : Int {

        val textPaint = createTextPaint(properties)
        val staticLayout = buildTextLayout(text, properties, textPaint, pageWidth)

        pageCanvas.save()
        pageCanvas.translate(xShift.toFloat(), yShift.toFloat())

        setTextPaintProperties(textPaint, Paint.UNDERLINE_TEXT_FLAG, properties.underline)
        setTextPaintProperties(textPaint, Paint.STRIKE_THRU_TEXT_FLAG, properties.strikethrough)

        staticLayout.draw(pageCanvas)
        pageCanvas.restore()
        return staticLayout.height
    }

    /**
     * Measures the width the text actually occupies when laid out the same way [write] lays it
     * out: the widest line, plus the bullet marker if one is set. Never more than the width
     * available to the text.
     *
     * @param text Text to measure
     * @param properties TextProperties to use
     * @param pageWidth Width to consider when rendering the text
     * @param xMargin Margin to be provided on the X-axis on both the sides
     */
    internal fun measureContentWidth(text: String,
                                     properties: TextProperties,
                                     pageWidth: Int,
                                     xMargin: Int) : Int {

        val textPaint = createTextPaint(properties)
        val bulletWidth = bulletWidth(properties, textPaint)
        val availableWidth = pageWidth - bulletWidth - (xMargin * 2)
        if (availableWidth <= 0) {
            return 0
        }

        val staticLayout = buildTextLayout(text, properties, textPaint, availableWidth)

        var widestLine = 0f
        for (line in 0 until staticLayout.lineCount) {
            widestLine = widestLine.coerceAtLeast(staticLayout.getLineWidth(line))
        }

        return bulletWidth + ceil(widestLine).toInt().coerceAtMost(availableWidth)
    }

    private fun createTextPaint(properties: TextProperties) : TextPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(properties.textColor)
            textSize = properties.textSize.toFloat()
            typeface = properties.typeface
        }

    private fun hasBullet(properties: TextProperties) : Boolean =
        properties.bulletSymbol?.isNotBlank() == true

    private fun bulletWidth(properties: TextProperties, textPaint: TextPaint) : Int =
        if (hasBullet(properties)) {
            (textPaint.measureText(properties.getBulletSymbol()) + BULLET_SPACING).toInt()
        } else {
            0
        }

    private fun buildTextLayout(text: String,
                                properties: TextProperties,
                                textPaint: TextPaint,
                                width: Int) : StaticLayout =
        StaticLayout.Builder.obtain(text, 0, 0, textPaint, width)
            .setText(text)
            .setAlignment(properties.alignment ?: Layout.Alignment.ALIGN_NORMAL)
            .setIncludePad(false)
            .build()

    private fun setTextPaintProperties(textPaint: TextPaint, flag: Int, enable: Boolean) {
        if (enable) {
            textPaint.flags = textPaint.flags or flag
        } else if (textPaint.flags and flag == flag) {
            textPaint.flags = textPaint.flags xor flag
        }
    }
}