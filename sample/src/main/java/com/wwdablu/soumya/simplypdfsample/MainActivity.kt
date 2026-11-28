package com.wwdablu.soumya.simplypdfsample

import android.Manifest
import android.Manifest.permission.WRITE_EXTERNAL_STORAGE
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Build.VERSION.SDK_INT
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatEditText
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.wwdablu.soumya.simplypdf.document.DocumentMetadata
import com.wwdablu.soumya.simplypdfsample.databinding.ActivityMainBinding


class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.txtVersion.text = getString(R.string.version_label, BuildConfig.VERSION_NAME)

        binding.btnTextTest.setOnClickListener {
            TestTextComposer(this)
        }

        binding.btnImageTest.setOnClickListener {
            TestImageComposer(this)
        }

        binding.btnTableTest.setOnClickListener {
            TestTableComposer(this)
        }

        binding.btnTestJson.setOnClickListener {
            TestWithJson().testWithJson(this)
        }

        binding.btnTestJsonPaper.setOnClickListener {
            TestWithJson().testWithJsonAndSetup(this)
        }

        binding.btnTestShowcase.setOnClickListener {
            TestShowcase(this)
        }

        binding.btnTestCustomConverters.setOnClickListener {
            TestCustomConvert(this)
        }

        binding.btnTestStreamOutput.setOnClickListener {
            TestStreamOutput(this)
        }

        binding.btnOpenLastPdf.setOnClickListener {
            LastPdf.open(this)
        }

        binding.btnTestPageSetup.setOnClickListener {
            TestPageSetup(this)
        }

        binding.btnTestLists.setOnClickListener {
            TestLists(this)
        }

        binding.btnTestFonts.setOnClickListener {
            TestFonts(this)
        }

        binding.btnTestShapes.setOnClickListener {
            TestShapeComposer(this)
        }

        binding.btnTestUriOutput.setOnClickListener {
            TestUriOutput(this)
        }

        binding.btnTestMetadata.setOnClickListener {
            TestMetadata(this, readMetadataFields())
        }

        if (!hasPermission()) {
            if (SDK_INT >= Build.VERSION_CODES.R) {
                try {
                    val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                        addCategory("android.intent.category.DEFAULT")
                        data = Uri.parse(String.format("package:%s", applicationContext.packageName))
                    }
                    startActivityForResult(intent, 2296)
                } catch (e: Exception) {
                    val intent = Intent().apply {
                        action = Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION
                    }
                    startActivityForResult(intent, 2296)
                }
            } else {
                ActivityCompat.requestPermissions(
                    this, arrayOf(
                        Manifest.permission.WRITE_EXTERNAL_STORAGE
                    ), 1000
                )
            }
            return
        }
    }

    /**
     * Reads the metadata fields from the screen. Empty fields are left unset, and the keywords
     * are split at commas.
     */
    private fun readMetadataFields() : DocumentMetadata {
        fun text(field: AppCompatEditText) = field.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }

        return DocumentMetadata(
            title = text(binding.editMetadataTitle),
            author = text(binding.editMetadataAuthor),
            subject = text(binding.editMetadataSubject),
            keywords = text(binding.editMetadataKeywords)
                ?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() },
            creator = text(binding.editMetadataCreator),
            producer = text(binding.editMetadataProducer)
        )
    }

    private fun hasPermission() : Boolean {
        return if (SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(this, WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 2296) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                if (Environment.isExternalStorageManager()) {
                    //Everything good
                } else {
                    Toast.makeText(this, "Allow permission for storage access!",
                        Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray
    ) {
        if (requestCode == 1000) {
            if (grantResults[0] != PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Provide permissions", Toast.LENGTH_SHORT).show()
            }
        } else {
            super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        }
    }
}