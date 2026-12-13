package com.status.lightpdfreader

import android.content.ClipData
import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.KeyEvent
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.status.lightpdfreader.data.ReaderOrientation
import com.status.lightpdfreader.data.ReaderPreferences
import com.status.lightpdfreader.ui.LightPdfReaderApp
import kotlinx.coroutines.flow.MutableSharedFlow

class MainActivity : ComponentActivity() {
    private val preferences by lazy { ReaderPreferences(applicationContext) }
    private var incomingDocument by mutableStateOf<Uri?>(null)
    private var interceptVolumeKeys: Boolean = false
    private val volumeKeyEvents = MutableSharedFlow<Int>(extraBufferCapacity = 8)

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
                onFullscreenChanged = ::setFullscreen,
                onOrientationChanged = ::setReaderOrientation,
                onKeepScreenOnChanged = ::setKeepScreenOn,
                onVolumeKeyInterceptChanged = { interceptVolumeKeys = it },
                volumeKeyEvents = volumeKeyEvents,
                onSharePdf = ::sharePdf,
                onOpenExternalUri = ::openExternalUri,
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        incomingDocument = intent.pdfUri()?.also { persistIntentPermission(intent, it) }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (interceptVolumeKeys) {
            when (keyCode) {
                KeyEvent.KEYCODE_VOLUME_DOWN -> {
                    volumeKeyEvents.tryEmit(1)
                    return true
                }
                KeyEvent.KEYCODE_VOLUME_UP -> {
                    volumeKeyEvents.tryEmit(-1)
                    return true
                }
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        if (interceptVolumeKeys &&
            (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN || keyCode == KeyEvent.KEYCODE_VOLUME_UP)
        ) {
            return true
        }
        return super.onKeyUp(keyCode, event)
    }

    private fun Intent.pdfUri(): Uri? {
        val uri = data ?: return null
        if (action != Intent.ACTION_VIEW || uri.scheme != "content") return null
        val resolvedType = type ?: contentResolver.getType(uri)
        if (resolvedType == PDF_MIME_TYPE) return uri
        if (resolvedType == null || resolvedType == OCTET_STREAM_MIME_TYPE) {
            val looksLikePdf = uri.lastPathSegment?.endsWith(".pdf", ignoreCase = true) == true ||
                queryDisplayName(uri)?.endsWith(".pdf", ignoreCase = true) == true
            if (looksLikePdf) return uri
        }
        return null
    }

    private fun queryDisplayName(uri: Uri): String? = runCatching {
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }.getOrNull()

    private fun persistIntentPermission(intent: Intent, uri: Uri) {
        val canPersist = intent.flags and Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION != 0
        val canRead = intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0
        if (canPersist && canRead) {
            runCatching {
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
    }

    private fun setFullscreen(enabled: Boolean) {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat
                .BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (enabled) {
                hide(WindowInsetsCompat.Type.systemBars())
            } else {
                show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    private fun setReaderOrientation(mode: ReaderOrientation) {
        requestedOrientation = when (mode) {
            ReaderOrientation.SYSTEM -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            ReaderOrientation.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
            ReaderOrientation.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
    }

    private fun setKeepScreenOn(enabled: Boolean) {
        if (enabled) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    private fun sharePdf(uri: Uri, displayName: String) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = PDF_MIME_TYPE
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newUri(contentResolver, displayName, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            startActivity(Intent.createChooser(sendIntent, getString(R.string.share_pdf_chooser)))
        }.onFailure {
            Toast.makeText(this, R.string.share_pdf_failed, Toast.LENGTH_SHORT).show()
        }
    }

    private fun openExternalUri(uri: Uri) {
        val viewIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            startActivity(viewIntent)
        }.onFailure {
            Toast.makeText(this, R.string.open_link_failed, Toast.LENGTH_SHORT).show()
        }
    }

    private companion object {
        const val PDF_MIME_TYPE = "application/pdf"
        const val OCTET_STREAM_MIME_TYPE = "application/octet-stream"
    }
}
