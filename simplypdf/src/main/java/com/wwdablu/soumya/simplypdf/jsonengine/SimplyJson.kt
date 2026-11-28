package com.wwdablu.soumya.simplypdf.jsonengine

import android.content.Context
import android.net.Uri
import android.util.Log
import com.wwdablu.soumya.simplypdf.SimplyPdf
import com.wwdablu.soumya.simplypdf.SimplyPdfDocument
import com.wwdablu.soumya.simplypdf.document.DocumentMetadata
import com.wwdablu.soumya.simplypdf.document.FontSource
import com.wwdablu.soumya.simplypdf.jsonengine.base.ComposerConverter
import com.wwdablu.soumya.simplypdf.jsonengine.base.PageConverter
import com.wwdablu.soumya.simplypdf.jsonengine.composerconverters.*
import com.wwdablu.soumya.simplypdf.jsonengine.pagemodifiers.FooterConverter
import com.wwdablu.soumya.simplypdf.jsonengine.pagemodifiers.HeaderConverter
import com.wwdablu.soumya.simplypdf.jsonengine.setup.SetupHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

internal class SimplyJson(private val context: Context, private val payload: String) {
    
    private lateinit var simplyPdfDocument: SimplyPdfDocument

    private val pageConverters: HashMap<String, PageConverter> by lazy { HashMap<String, PageConverter>().also { map ->
            HeaderConverter(simplyPdfDocument).apply {
                map[getTypeHandler()] = this
            }
            FooterConverter(simplyPdfDocument).apply {
                map[getTypeHandler()] = this
            }
        }
    }

    private val composerConverters: HashMap<String, ComposerConverter> by lazy { HashMap<String, ComposerConverter>().also { map ->
            TextConverter(simplyPdfDocument).apply {
                map[getTypeHandler()] = this
            }
            ImageConverter(context, simplyPdfDocument).apply {
                map[getTypeHandler()] = this
            }
            TableConverter(simplyPdfDocument).apply {
                map[getTypeHandler()] = this
            }
            NewPageConverter(simplyPdfDocument).apply {
                map[getTypeHandler()] = this
            }
            SpaceConverter(simplyPdfDocument).apply {
                map[getTypeHandler()] = this
            }
            ListConverter(simplyPdfDocument).apply {
                map[getTypeHandler()] = this
            }
            ShapeConverter(simplyPdfDocument).apply {
                map[getTypeHandler()] = this
            }
        }
    }

    suspend fun generateWith(pdfBuilder: SimplyPdf,
                             pageConverters: List<PageConverter>? = null,
                             composerConverters: List<ComposerConverter>? = null) {

        //Use the page setup if the payload has one, otherwise build with the default setup
        val setup = pageSetup()
        val document = if (setup != null) {
            SetupHandler(pdfBuilder, setup.toString()).apply()
        } else {
            pdfBuilder.build()
        }

        generateWith(document, pageConverters, composerConverters)
    }

    @JvmOverloads
    suspend fun generateWith(simplyPdfDocument: SimplyPdfDocument,
                             pageConverters: List<PageConverter>? = null,
                             composerConverters: List<ComposerConverter>? = null) {

        this.simplyPdfDocument = simplyPdfDocument

        pageConverters?.forEach {
            this.pageConverters[it.getTypeHandler()] = it
        }

        composerConverters?.forEach {
            this.composerConverters[it.getTypeHandler()] = it
        }

        applyMetadata()
        applyPageBackgroundColor()
        applyFonts()

        withContext(Dispatchers.IO) {
            parsePagePayload()
            parseContentPayload()
            simplyPdfDocument.finish()
        }
    }

    private fun pageSetup(): JSONObject? =
        jsonObjects(Node.PAGE).firstOrNull { typeOf(it) == Node.TYPE_PAGE_SETUP }

    /**
     * Applies the "metadata" of the page setup to the document. Unlike the rest of the setup this
     * also works for a document that is already built, because metadata is only written when the
     * document is finished. Fields given in the JSON override the ones already set on the document.
     */
    private fun applyMetadata() {
        val json = pageSetup()?.optJSONObject(Node.PAGE_SETUP_METADATA) ?: return

        //Only text values are used, anything else is ignored
        fun text(key: String): String? = (json.opt(key) as? String)?.takeIf { it.isNotBlank() }

        //Keywords can be an array of strings or a single comma separated string
        val keywords = json.optJSONArray("keywords")
            ?.let { array -> (0 until array.length()).mapNotNull { array.opt(it) as? String } }
            ?: text("keywords")?.split(",")?.map { it.trim() }

        val fromJson = DocumentMetadata(
            title = text("title"),
            author = text("author"),
            subject = text("subject"),
            keywords = keywords?.filter { it.isNotBlank() }?.takeIf { it.isNotEmpty() },
            creator = text("creator"),
            producer = text("producer")
        )

        val current = simplyPdfDocument.documentInfo.metadata
        simplyPdfDocument.documentInfo.metadata = current?.overriddenBy(fromJson) ?: fromJson
    }

    /**
     * Registers the "fonts" of the page setup, a name for each font:
     * { "brand" : "fonts/Brand.ttf", "signature" : "/data/user/0/app/files/signature.ttf" }.
     * A path starting with "/" or "file://" is a file, anything else a file in the app's assets.
     * A font that cannot be loaded is skipped, and text using it gets the default font.
     */
    private fun applyFonts() {
        val fonts = pageSetup()?.optJSONObject(Node.PAGE_SETUP_FONTS) ?: return
        fonts.keys().forEach { name ->
            val path = (fonts.opt(name) as? String)?.trim()
            if (path.isNullOrEmpty()) {
                Log.w("SimplyPdf", "Ignoring the font \"$name\": it needs the path of a font file.")
                return@forEach
            }
            val source = when {
                path.startsWith("file://") -> FontSource.FromFile(File(Uri.parse(path).path ?: path))
                path.startsWith("/") -> FontSource.FromFile(File(path))
                else -> FontSource.FromAsset(path)
            }
            try {
                simplyPdfDocument.fonts.register(name, source)
            } catch (e: IllegalArgumentException) {
                Log.w("SimplyPdf", "Ignoring the font \"$name\": ${e.message}")
            }
        }
    }

    /**
     * Applies the "pagebackgroundcolor" of the page setup to the document. For a document that is
     * already built this colors the pages created from here on; its first page keeps its color.
     */
    private fun applyPageBackgroundColor() {
        val setup = pageSetup() ?: return
        val color = parseJsonColor(setup.optString(Node.PAGE_SETUP_PAGE_BACKGROUND_COLOR),
            Node.PAGE_SETUP_PAGE_BACKGROUND_COLOR) ?: return
        simplyPdfDocument.documentInfo.pageBackgroundColor = color
    }

    private fun parsePagePayload() {
        jsonObjects(Node.PAGE).forEach { compose ->
            pageConverters[typeOf(compose)]?.generate(compose)
        }
    }

    private fun parseContentPayload() {
        jsonObjects(Node.CONTENTS).forEach { compose ->
            composerConverters[typeOf(compose)]?.generate(compose)
        }
    }

    /**
     * The objects of the given top level array of the payload. A missing array, or an entry in
     * it that is not an object, is treated as empty rather than as an error.
     */
    private fun jsonObjects(arrayName: String): List<JSONObject> {
        val array: JSONArray = JSONObject(payload).optJSONArray(arrayName) ?: return emptyList()
        return (0 until array.length()).mapNotNull { array.optJSONObject(it) }
    }

    /**
     * The type of the entry in lower case, or an empty string when it has none so that no
     * converter matches it.
     */
    private fun typeOf(compose: JSONObject): String = compose.optString(Node.TYPE).lowercase()
}
