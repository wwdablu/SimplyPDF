package com.wwdablu.soumya.simplypdf

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.print.PrintAttributes
import android.print.pdf.PrintedPdfDocument
import android.util.Log
import androidx.annotation.ColorInt
import com.wwdablu.soumya.simplypdf.composers.ImageComposer
import com.wwdablu.soumya.simplypdf.composers.ListComposer
import com.wwdablu.soumya.simplypdf.composers.ShapeComposer
import com.wwdablu.soumya.simplypdf.composers.TableComposer
import com.wwdablu.soumya.simplypdf.composers.TextComposer
import com.wwdablu.soumya.simplypdf.document.DocumentFonts
import com.wwdablu.soumya.simplypdf.document.DocumentInfo
import com.wwdablu.soumya.simplypdf.document.PageFooter
import com.wwdablu.soumya.simplypdf.document.PageModifier
import com.wwdablu.soumya.simplypdf.document.PdfOutput
import com.wwdablu.soumya.simplypdf.document.PdfMetadataWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.*

/**
 * Allows the developer to modify the PDF document. An instance of this can be obtained by using
 * the [SimplyPdf] class.
 */
class SimplyPdfDocument internal constructor(
    internal val context: Context,
    private val output: PdfOutput
) {
    val documentInfo: DocumentInfo = DocumentInfo()

    var lineHeight = 10
        set(value) {
            field = if(value <= 0) 10 else value
        }

    val text: TextComposer by lazy { TextComposer(this) }
    val image: ImageComposer by lazy { ImageComposer(this) }
    val table: TableComposer by lazy { TableComposer(this) }
    val shape: ShapeComposer by lazy { ShapeComposer(this) }
    val list: ListComposer by lazy { ListComposer(this) }

    internal val pageModifiers: LinkedList<PageModifier> = LinkedList()

    private lateinit var pdfDocument: PrintedPdfDocument
    private lateinit var printAttributes: PrintAttributes

    /**
     * Returns the current page being used
     * @return Current page object
     */
    lateinit var currentPage: PdfDocument.Page
        private set

    /**
     * Returns the current page number on which content is being drawn.
     * @return Current page number
     */
    var currentPageNumber = 0
        private set

    /**
     * Returns the height of the content written in the current page.
     * @return Height of content for the current page
     */
    var pageContentHeight = 0
        private set

    /**
     * Footer drawn at the bottom of every page, from the page it is set on. Content on the page
     * stops above it. Set to null to stop drawing it.
     */
    /** Fonts registered by name, for [com.wwdablu.soumya.simplypdf.composers.properties.TextProperties.font]. Their glyphs are embedded in the PDF. */
    val fonts: DocumentFonts = DocumentFonts(context)

    var pageFooter: PageFooter? = null
        set(value) {
            field = value
            footerHeight = value?.height(this) ?: 0
        }

    private var footerHeight = 0

    /** Content height of the current page once its page modifiers, such as a header, are drawn. */
    private var pageStartContentHeight = 0

    /**
     * Whether nothing but the page modifiers, and at most one empty line, has been drawn on the
     * current page. Content that does not fit on such a page will not fit on a new page either, so
     * it is split instead of starting a new page.
     */
    internal val isAtPageStart: Boolean
        get() = pageContentHeight <= pageStartContentHeight + lineHeight

    /**
     * Space a new page would have for content: below its page modifiers and the empty line added
     * when content moves to a new page. Content taller than this is split, starting in the space
     * left on the current page, since moving it to a new page would not make it fit.
     */
    internal val newPageSpace: Int
        get() = usablePageHeight - pageStartContentHeight - lineHeight

    private var finished = false

    fun insertEmptySpace(height: Int) {
        addContentHeight(height)
    }

    fun insertEmptyLines(count: Int) {
        insertEmptySpace(lineHeight * if(count < 0) 0 else count)
    }

    /**
     * Set the background color of the current page. It will apply it to the entire page.
     * @param color Color to be applied
     */
    private fun setPageBackgroundColor(@ColorInt color: Int) {
        ensureNotFinished()
        val canvas = currentPage.canvas
        canvas.save()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = color
        canvas.drawRect(RectF(0F, 0F, pdfDocument.pageWidth.toFloat(),
                pdfDocument.pageHeight.toFloat()), paint)
        canvas.restore()
    }

    /**
     * Complete all the tasks and write the PDF to the location provided. The output file and the
     * underlying PDF document are always closed, even if writing fails, and the document cannot
     * be used afterwards.
     *
     * @return true if the PDF was written, false if writing failed or finish was already called
     */
    suspend fun finish() : Boolean {
        return withContext(Dispatchers.IO) {
            val result = runCatching {
                ensureNotFinished()
                try {
                    renderFooter()
                    pdfDocument.finishPage(currentPage)
                    writeOutput()
                } finally {
                    pdfDocument.close()
                    finished = true
                }
            }
            result.isSuccess
        }
    }

    /**
     * Writes the PDF to the output. A file is written directly. For a stream or a Uri the PDF is
     * first written to a temporary file, so that the metadata can be added to it, and then copied.
     */
    private fun writeOutput() {
        when (output) {
            is PdfOutput.ToFile -> writePdfFile(output.file)
            is PdfOutput.ToStream -> writeThroughTempFile { temp ->
                temp.inputStream().use { it.copyTo(output.stream) }
                output.stream.flush()
            }
            is PdfOutput.ToUri -> writeThroughTempFile { temp ->
                output.openUri(context, output.uri).use { stream ->
                    temp.inputStream().use { it.copyTo(stream) }
                }
            }
        }
    }

    private fun writePdfFile(file: File) {
        FileOutputStream(file).use { pdfDocument.writeTo(it) }
        writeMetadata(file)
    }

    private fun writeThroughTempFile(copy: (File) -> Unit) {
        val temp = File.createTempFile("simplypdf", ".pdf", context.cacheDir)
        try {
            writePdfFile(temp)
            copy(temp)
        } finally {
            temp.delete()
        }
    }

    private fun writeMetadata(file: File) {
        val metadata = documentInfo.metadata ?: return
        if (!PdfMetadataWriter.append(file, metadata, PRODUCER)) {
            Log.w(TAG, "Metadata not added: the PDF does not end with the expected trailer.")
        }
    }

    /**
     * Background color of the current page.
     */
    @ColorInt
    var currentPageBackgroundColor: Int = Color.WHITE
        private set

    /**
     * @param firstPageBgColor Background color of the first page, or null to use the page
     * background color from [documentInfo]
     */
    internal fun build(context: Context, firstPageBgColor: Int? = null) {
        printAttributes = PrintAttributes.Builder()
            .setColorMode(documentInfo.resolveColorMode())
            .setMediaSize(documentInfo.paperSize)
            .setMinMargins(documentInfo.margins.getMargin())
            .build()
        pdfDocument = PrintedPdfDocument(context, printAttributes)
        currentPage = pdfDocument.startPage(currentPageNumber)
        pageContentHeight += topMargin
        currentPageBackgroundColor = firstPageBgColor ?: documentInfo.pageBackgroundColor
        setPageBackgroundColor(currentPageBackgroundColor)
        applyPageModifiers()
    }

    val startMargin: Int
        get() = if (!this::printAttributes.isInitialized) 0 else printAttributes.minMargins?.leftMils ?: 0
    val topMargin: Int
        get() = if (!this::printAttributes.isInitialized) 0 else printAttributes.minMargins?.topMils ?: 0
    val endMargin: Int
        get() = if (!this::printAttributes.isInitialized) 0 else printAttributes.minMargins?.rightMils ?: 0
    val bottomMargin: Int
        get() = if (!this::printAttributes.isInitialized) 0 else printAttributes.minMargins?.bottomMils ?: 0

    /**
     * Creates a new page in the PDF document and resets the internal markers on the document.
     *
     * @param color Background color of the new page. Defaults to the page background color set
     * in [documentInfo], which is white unless changed.
     */
    fun newPage(@ColorInt color: Int = documentInfo.pageBackgroundColor) {
        ensureNotFinished()
        renderFooter()
        pdfDocument.finishPage(currentPage)
        currentPageNumber++
        currentPage = pdfDocument.startPage(currentPageNumber)
        pageContentHeight = topMargin
        currentPageBackgroundColor = color
        setPageBackgroundColor(color)
        applyPageModifiers()
    }

    /**
     * Starts a new page because content did not fit on the current one. The new page keeps the
     * background color of the current page, so content continues on a page of the same color.
     */
    internal fun continueOnNewPage() {
        newPage(currentPageBackgroundColor)
    }

    /**
     * Adds the height of the content drawn currently to the total height of content already
     * present in the current page. If the total content height crosses the usable limit, then a
     * new page will be inserted.
     * @param pageContentHeight Page Content Height
     */
    fun addContentHeight(pageContentHeight: Int) {
        this.pageContentHeight += pageContentHeight

        //If the page content height crosses the height limit, continue on a new page
        if(this.pageContentHeight >= usablePageHeight) {
            continueOnNewPage()
        }
    }

    /**
     * Returns the height of the page on which content can be displayed. It taken into account the
     * margins on the page.
     * @return Usable height of the page
     */
    val usablePageHeight: Int
        get() {
            val height = currentPage.info.pageHeight - (topMargin + bottomMargin)
            if (pageFooter == null) return height
            //Stop above the footer, which sits on the bottom margin
            return minOf(height, footerTop - FOOTER_SPACING)
        }

    /** Top of the footer: it sits on the bottom margin of the page. */
    private val footerTop: Int
        get() = currentPage.info.pageHeight - bottomMargin - footerHeight

    private fun renderFooter() {
        pageFooter?.render(this, currentPageNumber + 1, footerTop)
    }

    /**
     * Returns the width of the page on which content can be displayed. It taken into account the
     * margins on the page.
     * @return Usable width of the page
     */
    val usablePageWidth: Int
        get() = currentPage.info.pageWidth - (startMargin + endMargin)

    private fun ensureNotFinished() {
        check(!finished) { "Cannot use as finish has been called." }
    }

    private fun applyPageModifiers() {
        pageModifiers.forEach {
            it.render(this)
        }
        pageStartContentHeight = pageContentHeight
    }

    private companion object {
        const val TAG = "SimplyPdf"

        /** Space kept between the content of a page and its footer. */
        const val FOOTER_SPACING = 5

        /** Producer written into the metadata when the app does not set one. */
        const val PRODUCER = "SimplyPDF " + BuildConfig.LIBRARY_VERSION
    }
}
