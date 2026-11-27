package com.wwdablu.soumya.simplypdf.composers

import android.graphics.Canvas
import com.wwdablu.soumya.simplypdf.SimplyPdfDocument

const val DEFAULT_SPACING = 5

abstract class Composer(protected val simplyPdfDocument: SimplyPdfDocument) {

    enum class Alignment {
        START, CENTER, END
    }

    val composerName: String = this::class.java.simpleName

    /**
     * Spacing used by [insertEmptyLine]. A negative value resets it to [DEFAULT_SPACING].
     */
    var spacing: Int = DEFAULT_SPACING
        set(spacing) {
            field = if (spacing < 0) DEFAULT_SPACING else spacing
        }

    abstract fun getTypeHandler() : String

    protected fun insertEmptyLine() {
        simplyPdfDocument.addContentHeight(spacing)
    }

    protected val pageCanvas: Canvas
        get() = simplyPdfDocument.currentPage.canvas

    protected fun canFitContentInPage(contentHeight: Int): Boolean {
        return simplyPdfDocument.usablePageHeight >=
                contentHeight + simplyPdfDocument.pageContentHeight
    }

    protected fun getTopSpacing(intendedSpace: Int): Int {
        return if (simplyPdfDocument.pageContentHeight == simplyPdfDocument.topMargin) 0 else intendedSpace
    }

    protected fun alignmentTranslationX(alignment: Alignment, width: Int): Int {
        return when (alignment) {
            Alignment.CENTER -> (simplyPdfDocument.usablePageWidth - width) / 2
            Alignment.END -> simplyPdfDocument.usablePageWidth - width
            Alignment.START -> 0
        }
    }

    open fun clean() {
        //
    }
}