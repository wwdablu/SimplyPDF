package com.wwdablu.soumya.simplypdf.composers

import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Build
import android.text.Layout
import android.text.StaticLayout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.TextPaint
import android.text.style.TypefaceSpan
import com.wwdablu.soumya.simplypdf.SimplyPdfDocument
import com.wwdablu.soumya.simplypdf.composers.properties.TextProperties
import com.wwdablu.soumya.simplypdf.composers.properties.cell.Cell
import kotlin.math.ceil

const val BULLET_SPACING = 10
const val BOTTOM_SPACING = 5

/** Clip extent to the sides of split text, large enough never to cut a line horizontally. */
private const val CLIP_EXTENT = 100_000f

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
    fun write(text: CharSequence,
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
    internal fun write(text: CharSequence,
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

        //Text outside a cell flows down the page, onto the next pages when it is taller than a page
        if (performDraw && !isCellContent) {
            return drawFlowing(staticLayout, bulletMarker, textPaint, properties,
                (xShift + xMargin).toFloat() + simplyPdfDocument.startMargin, yMargin,
                widthAdjustForProperties.toFloat())
        }

        //Text in a cell, or text that is only measured: the table decides where the cell goes
        val textLineSpacing = getTopSpacing(if (isCellContent) 0 else DEFAULT_SPACING)
        val finalContentHeight = staticLayout.height + textLineSpacing + yMargin

        if (performDraw) {
            drawLines(staticLayout, bulletMarker, textPaint, properties, 0, staticLayout.lineCount - 1,
                (xShift + xMargin).toFloat(),
                yMargin.toFloat() / 2f + simplyPdfDocument.pageContentHeight + textLineSpacing,
                widthAdjustForProperties.toFloat())
        }

        return finalContentHeight
    }

    /**
     * Draws text that is not in a cell at the current position and moves the position below it.
     *
     * Text that does not fit in the space left on the page moves to a new page, as a whole if it
     * fits there. Text taller than a page is split between lines across as many pages as needed,
     * starting in the space left on the current page.
     *
     * @return Height of the text including the spacing above it, as when it is drawn on one page
     */
    private fun drawFlowing(layout: StaticLayout, bullet: StaticLayout?, textPaint: TextPaint,
                            properties: TextProperties, x: Float, yMargin: Int,
                            bulletWidth: Float) : Int {

        val document = simplyPdfDocument
        var spacing = getTopSpacing(DEFAULT_SPACING)

        //Move to a new page if the text fits there but not in the space left on this page
        if (!canFitContentInPage(spacing + layout.height) && !document.isAtPageStart &&
            DEFAULT_SPACING + layout.height <= document.newPageSpace) {
            document.continueOnNewPage()
            document.insertEmptyLines(1)
            spacing = getTopSpacing(DEFAULT_SPACING)
        }

        val fullHeight = layout.height + spacing + yMargin

        //Fits on this page: drawn in one go
        if (canFitContentInPage(spacing + layout.height)) {
            drawLines(layout, bullet, textPaint, properties, 0, layout.lineCount - 1, x,
                (document.pageContentHeight + spacing + yMargin).toFloat(), bulletWidth)
            document.addContentHeight(fullHeight + BOTTOM_SPACING)
            return fullHeight
        }

        //Taller than a page: draw as many whole lines as fit on each page
        var first = 0
        var isFirstPart = true
        while (first < layout.lineCount) {

            val offset = if (isFirstPart) spacing + yMargin else 0
            val space = document.usablePageHeight - document.pageContentHeight - offset
            val top = layout.getLineTop(first)

            var last = first - 1
            while (last + 1 < layout.lineCount && layout.getLineBottom(last + 1) - top <= space) {
                last++
            }

            if (last < first) {
                if (!document.isAtPageStart) {
                    //Not even one line fits in the space left: continue on a new page
                    document.continueOnNewPage()
                    document.insertEmptyLines(1)
                    spacing = getTopSpacing(DEFAULT_SPACING)
                    continue
                }
                //A single line taller than a whole page: draw it anyway so the text moves on
                last = first
            }

            drawLines(layout, if (first == 0) bullet else null, textPaint, properties, first, last, x,
                (document.pageContentHeight + offset).toFloat(), bulletWidth)

            val used = offset + layout.getLineBottom(last) - top
            first = last + 1
            isFirstPart = false

            if (first < layout.lineCount) {
                //Adding the height can start a new page by itself when the page is full
                val page = document.currentPageNumber
                document.addContentHeight(used)
                if (document.currentPageNumber == page) {
                    document.continueOnNewPage()
                }
                document.insertEmptyLines(1)
            } else {
                document.addContentHeight(used + BOTTOM_SPACING)
            }
        }

        return fullHeight
    }

    /**
     * Draws lines [first] to [last] of the layout with the top of [first] at ([x], [y]) on the
     * page. The bullet, if given, is drawn next to the first line. When only some of the lines are
     * drawn, the others are clipped away.
     */
    private fun drawLines(layout: StaticLayout, bullet: StaticLayout?, textPaint: TextPaint,
                          properties: TextProperties, first: Int, last: Int, x: Float, y: Float,
                          bulletWidth: Float) {

        pageCanvas.save()
        pageCanvas.translate(x, y)

        bullet?.draw(pageCanvas)

        //Set after the bullet so that only the text is underlined or struck through
        setTextPaintProperties(textPaint, Paint.UNDERLINE_TEXT_FLAG, properties.underline)
        setTextPaintProperties(textPaint, Paint.STRIKE_THRU_TEXT_FLAG, properties.strikethrough)

        pageCanvas.translate(bulletWidth, -layout.getLineTop(first).toFloat())
        if (first > 0 || last < layout.lineCount - 1) {
            pageCanvas.clipRect(-CLIP_EXTENT, layout.getLineTop(first).toFloat(),
                CLIP_EXTENT, layout.getLineBottom(last).toFloat())
        }
        layout.draw(pageCanvas)
        pageCanvas.restore()

        setTextPaintProperties(textPaint, Paint.UNDERLINE_TEXT_FLAG, false)
        setTextPaintProperties(textPaint, Paint.STRIKE_THRU_TEXT_FLAG, false)
    }

    /**
     * Top and bottom of every line of the text when it is drawn in a cell, measured from the top
     * of the cell. Used to split a table row between lines instead of through them.
     */
    internal fun cellLineBounds(text: CharSequence, properties: TextProperties, pageWidth: Int,
                                xMargin: Int, yMargin: Int) : List<Pair<Int, Int>> {

        val textPaint = createTextPaint(properties)
        val textWidth = pageWidth - bulletWidth(properties, textPaint) - (xMargin * 2)
        if (textWidth <= 0) {
            return emptyList()
        }

        val layout = buildTextLayout(text, properties, textPaint, textWidth)
        val top = yMargin / 2
        return (0 until layout.lineCount).map { top + layout.getLineTop(it) to top + layout.getLineBottom(it) }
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
    fun writeAtPosition(text: CharSequence,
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
    internal fun measureContentWidth(text: CharSequence,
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
            typeface = textTypeface(properties)
        }

    /** The typeface of the text: the one set, or the named font, in bold or italic if asked for. */
    private fun textTypeface(properties: TextProperties) : Typeface? {
        val base = properties.typeface ?: simplyPdfDocument.fonts.resolve(properties.font)
        val style = when {
            properties.bold && properties.italic -> Typeface.BOLD_ITALIC
            properties.bold -> Typeface.BOLD
            properties.italic -> Typeface.ITALIC
            else -> return base
        }
        return Typeface.create(base ?: Typeface.DEFAULT, style)
    }

    /**
     * Styled text naming a registered font in a TypefaceSpan, such as `<font face="brand">`,
     * drawn in that font. A TypefaceSpan only knows system fonts by name, so it is replaced with
     * one holding the font itself, which needs Android 9.
     */
    private fun withRegisteredFonts(text: CharSequence) : CharSequence {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P || text !is Spanned) return text
        val spans = text.getSpans(0, text.length, TypefaceSpan::class.java)
            .filter { span -> span.family?.let { simplyPdfDocument.fonts.isRegistered(it) } == true }
        if (spans.isEmpty()) return text

        return SpannableStringBuilder(text).apply {
            spans.forEach { span ->
                val start = getSpanStart(span)
                val end = getSpanEnd(span)
                val flags = getSpanFlags(span)
                removeSpan(span)
                setSpan(TypefaceSpan(simplyPdfDocument.fonts.registered(span.family!!)!!), start, end, flags)
            }
        }
    }

    private fun hasBullet(properties: TextProperties) : Boolean =
        properties.bulletSymbol?.isNotBlank() == true

    private fun bulletWidth(properties: TextProperties, textPaint: TextPaint) : Int =
        if (hasBullet(properties)) {
            (textPaint.measureText(properties.getBulletSymbol()) + BULLET_SPACING).toInt()
        } else {
            0
        }

    private fun buildTextLayout(text: CharSequence,
                                properties: TextProperties,
                                textPaint: TextPaint,
                                width: Int) : StaticLayout {
        val fontText = withRegisteredFonts(text)
        return StaticLayout.Builder.obtain(fontText, 0, fontText.length, textPaint, width)
            .setAlignment(properties.alignment ?: Layout.Alignment.ALIGN_NORMAL)
            .setIncludePad(false)
            .build()
    }

    private fun setTextPaintProperties(textPaint: TextPaint, flag: Int, enable: Boolean) {
        if (enable) {
            textPaint.flags = textPaint.flags or flag
        } else if (textPaint.flags and flag == flag) {
            textPaint.flags = textPaint.flags xor flag
        }
    }
}