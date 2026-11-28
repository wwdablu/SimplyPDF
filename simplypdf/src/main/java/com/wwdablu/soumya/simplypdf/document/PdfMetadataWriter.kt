package com.wwdablu.soumya.simplypdf.document

import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

/**
 * Adds document metadata to a PDF that has already been written.
 *
 * Android's PdfDocument has no way to set metadata, so the metadata is added afterwards as a PDF
 * incremental update: a new document information dictionary, a cross-reference section for it and
 * a new trailer pointing back to the original one are appended to the end of the file. The bytes
 * Android wrote are not changed, and every PDF viewer reads the newest trailer.
 */
internal object PdfMetadataWriter {

    /** How much of the end of the file is read to find the trailer. */
    private const val TAIL_SIZE = 4096

    private val STARTXREF = Regex("""startxref\s+(\d+)\s+%%EOF\s*$""")
    private val TRAILER = Regex("""trailer\s*<<(.*?)>>\s*startxref""", RegexOption.DOT_MATCHES_ALL)
    private val SIZE = Regex("""/Size\s+(\d+)""")
    private val ROOT = Regex("""/Root\s+(\d+\s+\d+\s+R)""")

    /**
     * Appends the metadata to the PDF.
     *
     * @param pdf PDF file written by Android's PdfDocument
     * @param metadata Metadata to add
     * @param producer Producer to use when the metadata does not set one
     * @param now Time used for the creation and modified dates
     * @return true if the metadata was added, false if the end of the file was not the
     * cross-reference table and trailer expected, in which case the file is left unchanged
     */
    fun append(pdf: File, metadata: DocumentMetadata, producer: String,
               now: Calendar = Calendar.getInstance()) : Boolean {

        val trailer = readTrailer(pdf) ?: return false

        val infoObject = trailer.size
        val info = infoDictionary(metadata, producer, now)

        val update = StringBuilder()
        val infoOffset = pdf.length() + 1
        update.append('\n')
        update.append("$infoObject 0 obj\n$info\nendobj\n")

        val xrefOffset = infoOffset + update.length - 1
        update.append("xref\n")
        update.append("$infoObject 1\n")
        update.append(String.format(Locale.US, "%010d 00000 n \n", infoOffset))
        update.append("trailer\n")
        update.append("<</Size ${infoObject + 1} /Root ${trailer.root} /Info $infoObject 0 R " +
                "/Prev ${trailer.startXref}>>\n")
        update.append("startxref\n$xrefOffset\n%%EOF\n")

        //Everything written is ASCII, so each character is one byte and the offsets above hold
        FileOutputStream(pdf, true).use { it.write(update.toString().toByteArray(Charsets.US_ASCII)) }
        return true
    }

    private class Trailer(val size: Int, val root: String, val startXref: Long)

    /**
     * Reads the last trailer of the file. Returns null unless the file ends with a classic
     * trailer that has a /Size and a /Root, followed by startxref and %%EOF.
     */
    private fun readTrailer(pdf: File) : Trailer? {

        val tail = RandomAccessFile(pdf, "r").use { file ->
            val length = minOf(file.length(), TAIL_SIZE.toLong()).toInt()
            ByteArray(length).also {
                file.seek(file.length() - length)
                file.readFully(it)
            }
        }.toString(Charsets.ISO_8859_1)

        val startXref = STARTXREF.find(tail)?.groupValues?.get(1)?.toLongOrNull() ?: return null
        val dictionary = TRAILER.findAll(tail).lastOrNull()?.groupValues?.get(1) ?: return null
        val size = SIZE.find(dictionary)?.groupValues?.get(1)?.toIntOrNull() ?: return null
        val root = ROOT.find(dictionary)?.groupValues?.get(1) ?: return null

        return Trailer(size, root.replace(Regex("""\s+"""), " "), startXref)
    }

    internal fun infoDictionary(metadata: DocumentMetadata, producer: String, now: Calendar) : String {

        val entries = linkedMapOf(
            "Title" to metadata.title,
            "Author" to metadata.author,
            "Subject" to metadata.subject,
            "Keywords" to metadata.keywords?.filter { it.isNotBlank() }?.joinToString(", "),
            "Creator" to metadata.creator,
            "Producer" to (metadata.producer?.takeIf { it.isNotBlank() } ?: producer)
        )

        val date = pdfDate(now)
        return buildString {
            append("<<")
            entries.forEach { (key, value) ->
                if (!value.isNullOrBlank()) append(" /$key ${pdfString(value)}")
            }
            append(" /CreationDate ${pdfString(date)} /ModDate ${pdfString(date)} >>")
        }
    }

    /**
     * Encodes text as a PDF string. Printable ASCII is written as a literal string; anything else
     * is written as UTF-16BE with a byte order mark in a hex string, so that every viewer shows
     * non-Latin text correctly.
     */
    internal fun pdfString(text: String) : String {

        if (text.all { it in ' '..'~' }) {
            return "(" + text.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)") + ")"
        }

        val hex = StringBuilder("<FEFF")
        text.toByteArray(Charsets.UTF_16BE).forEach {
            hex.append(String.format(Locale.US, "%02X", it.toInt() and 0xFF))
        }
        return hex.append('>').toString()
    }

    /** Formats a date the way PDF expects: D:YYYYMMDDHHmmSS+HH'mm' */
    internal fun pdfDate(calendar: Calendar) : String {

        val offsetMinutes = calendar.timeZone.getOffset(calendar.timeInMillis) / 60_000
        val sign = if (offsetMinutes < 0) '-' else '+'

        return String.format(Locale.US, "D:%04d%02d%02d%02d%02d%02d%c%02d'%02d'",
            calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH) + 1,
            calendar.get(Calendar.DAY_OF_MONTH), calendar.get(Calendar.HOUR_OF_DAY),
            calendar.get(Calendar.MINUTE), calendar.get(Calendar.SECOND),
            sign, abs(offsetMinutes) / 60, abs(offsetMinutes) % 60)
    }
}
