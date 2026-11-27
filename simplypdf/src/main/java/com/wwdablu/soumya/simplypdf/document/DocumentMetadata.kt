package com.wwdablu.soumya.simplypdf.document

/**
 * Document properties written into the PDF, which PDF viewers show in their document properties
 * or info panel. Every field is optional: a field that is null or blank is left out.
 *
 * The creation and modified dates are filled in automatically when the PDF is written.
 *
 * @param title Title of the document
 * @param author Name of the person or organisation that wrote the content
 * @param subject What the document is about
 * @param keywords Keywords describing the document
 * @param creator Name of the app that created the document
 * @param producer Name of the software that produced the PDF. Defaults to SimplyPDF and its version.
 */
class DocumentMetadata @JvmOverloads constructor(
    var title: String? = null,
    var author: String? = null,
    var subject: String? = null,
    var keywords: List<String>? = null,
    var creator: String? = null,
    var producer: String? = null
) {
    /**
     * A copy of this metadata where every field that is set in [other] replaces the field here.
     */
    internal fun overriddenBy(other: DocumentMetadata) = DocumentMetadata(
        title = other.title ?: title,
        author = other.author ?: author,
        subject = other.subject ?: subject,
        keywords = other.keywords ?: keywords,
        creator = other.creator ?: creator,
        producer = other.producer ?: producer
    )
}
