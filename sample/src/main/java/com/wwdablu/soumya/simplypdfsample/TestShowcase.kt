package com.wwdablu.soumya.simplypdfsample

import android.content.Context
import android.os.Environment
import android.util.Log
import android.widget.Toast
import com.wwdablu.soumya.simplypdf.SimplyPdf
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

/**
 * Generates the 2.2.0 showcase from assets/showcase_2_2_0.json: what is new in 2.2.0, every
 * feature of the library, and at the end the JSON itself. A JSON file cannot contain a copy of
 * itself, so its last entry has the placeholder {{JSON_SOURCE}}, replaced here with the file's text.
 */
class TestShowcase(private val context: Context) {

    private val output = File(Environment.getExternalStorageDirectory().absolutePath + "/simplypdf_2_2_0_showcase.pdf")

    init {
        val handler = CoroutineExceptionHandler { _, throwable ->
            Log.e(TestShowcase::class.java.simpleName, "Showcase failed.", throwable)
            CoroutineScope(Dispatchers.Main).launch {
                Toast.makeText(context, "PDF failed: ${throwable.message}", Toast.LENGTH_SHORT).show()
            }
        }
        CoroutineScope(Dispatchers.IO).launch(handler) {
            val source = context.assets.open("showcase_2_2_0.json").bufferedReader().use { it.readText() }
            //The source as the inside of a JSON string, its quotes, backslashes and line breaks escaped
            val escaped = JSONObject.quote(source).let { it.substring(1, it.length - 1) }
            val payload = source.replace("\"{{JSON_SOURCE}}\"", "\"$escaped\"")

            SimplyPdf.usingJson(context, output, payload)
            withContext(Dispatchers.Main) { LastPdf.saved(context, output, true) }
        }
    }
}
