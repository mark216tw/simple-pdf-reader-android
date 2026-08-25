package com.status.lightpdfreader

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.status.lightpdfreader.data.ReaderPreferences
import com.status.lightpdfreader.ui.LightPdfReaderApp

class MainActivity : ComponentActivity() {
    private val preferences by lazy { ReaderPreferences(applicationContext) }
    private var incomingDocument by mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            incomingDocument = intent.pdfUri()?.also { persistIntentPermission(intent, it) }
        }
        enableEdgeToEdge()

        setContent {
            LightPdfReaderApp(
                preferences = preferences,
                incomingDocument = incomingDocument,
                onIncomingDocumentConsumed = { incomingDocument = null },
                window = window,
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        incomingDocument = intent.pdfUri()?.also { persistIntentPermission(intent, it) }
    }

    private fun Intent.pdfUri(): Uri? {
        val uri = data ?: return null
        if (action != Intent.ACTION_VIEW || uri.scheme != "content") return null
        val resolvedType = type ?: contentResolver.getType(uri)
        return uri.takeIf { resolvedType == PDF_MIME_TYPE }
    }

    private fun persistIntentPermission(intent: Intent, uri: Uri) {
        val canPersist = intent.flags and Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION != 0
        val canRead = intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0
        if (canPersist && canRead) {
            runCatching {
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
    }

    private companion object {
        const val PDF_MIME_TYPE = "application/pdf"
    }
}
