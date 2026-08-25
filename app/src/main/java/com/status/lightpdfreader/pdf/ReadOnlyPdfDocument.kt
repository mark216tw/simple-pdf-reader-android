package com.status.lightpdfreader.pdf

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.graphics.createBitmap
import java.io.FileNotFoundException
import java.io.IOException
import kotlin.coroutines.coroutineContext
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class PdfAccessException(cause: Throwable? = null) : Exception(cause)
class PdfPasswordException(cause: Throwable? = null) : Exception(cause)
class PdfInvalidException(cause: Throwable? = null) : Exception(cause)
class PdfEmptyException : Exception()

data class RenderedPdfPage(
    val bitmap: Bitmap,
    val aspectRatio: Float,
)

internal data class PdfRenderSize(val width: Int, val height: Int)

internal fun calculatePdfRenderSize(
    requestedWidth: Int,
    pageWidth: Int,
    pageHeight: Int,
): PdfRenderSize {
    require(pageWidth > 0 && pageHeight > 0)
    val requested = requestedWidth.coerceIn(MIN_RENDER_WIDTH, MAX_RENDER_WIDTH)
    val requestedHeight = (requested.toDouble() * pageHeight / pageWidth)
        .roundToInt()
        .coerceAtLeast(1)
    val requestedPixels = requested.toLong() * requestedHeight
    val pixelScale = if (requestedPixels > MAX_PAGE_PIXELS) {
        sqrt(MAX_PAGE_PIXELS.toDouble() / requestedPixels)
    } else {
        1.0
    }
    val dimensionScale = if (maxOf(requested, requestedHeight) > MAX_RENDER_DIMENSION) {
        MAX_RENDER_DIMENSION.toDouble() / maxOf(requested, requestedHeight)
    } else {
        1.0
    }
    val scale = minOf(pixelScale, dimensionScale)
    return PdfRenderSize(
        width = (requested * scale).roundToInt().coerceAtLeast(1),
        height = (requestedHeight * scale).roundToInt().coerceAtLeast(1),
    )
}

class ReadOnlyPdfDocument private constructor(
    private val descriptor: android.os.ParcelFileDescriptor,
    private val renderer: PdfRenderer,
    val displayName: String,
) {
    private val mutex = Mutex()
    private var closed = false

    val pageCount: Int = renderer.pageCount

    suspend fun renderPage(index: Int, requestedWidth: Int): RenderedPdfPage {
        var renderedPage: RenderedPdfPage? = null
        try {
            return withContext(Dispatchers.IO) {
                mutex.withLock {
                    coroutineContext.ensureActive()
                    check(!closed) { "PDF is closed" }
                    val page = try {
                        renderer.openPage(index)
                    } catch (error: Exception) {
                        throw PdfInvalidException(error)
                    }
                    page.use {
                        val renderSize = try {
                            calculatePdfRenderSize(requestedWidth, page.width, page.height)
                        } catch (error: IllegalArgumentException) {
                            throw PdfInvalidException(error)
                        }
                        coroutineContext.ensureActive()
                        val bitmap = createBitmap(
                            renderSize.width,
                            renderSize.height,
                            Bitmap.Config.ARGB_8888,
                        )
                        bitmap.eraseColor(Color.WHITE)
                        try {
                            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        } catch (error: Exception) {
                            bitmap.recycle()
                            throw PdfInvalidException(error)
                        }
                        RenderedPdfPage(
                            bitmap = bitmap,
                            aspectRatio = renderSize.width.toFloat() / renderSize.height,
                        ).also { renderedPage = it }
                    }
                }
            }
        } catch (error: CancellationException) {
            renderedPage?.bitmap?.recycle()
            throw error
        }
    }

    suspend fun close() = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (!closed) {
                closed = true
                try {
                    renderer.close()
                } finally {
                    descriptor.close()
                }
            }
        }
    }

    companion object {
        suspend fun open(contentResolver: ContentResolver, uri: Uri): ReadOnlyPdfDocument {
            var openedDocument: ReadOnlyPdfDocument? = null
            try {
                return withContext(Dispatchers.IO) {
                    val descriptor = try {
                        contentResolver.openFileDescriptor(uri, "r") ?: throw PdfAccessException()
                    } catch (error: FileNotFoundException) {
                        throw PdfAccessException(error)
                    } catch (error: SecurityException) {
                        throw PdfAccessException(error)
                    }

                    val renderer = try {
                        PdfRenderer(descriptor)
                    } catch (error: SecurityException) {
                        descriptor.close()
                        throw PdfPasswordException(error)
                    } catch (error: IOException) {
                        descriptor.close()
                        throw PdfInvalidException(error)
                    } catch (error: IllegalArgumentException) {
                        descriptor.close()
                        throw PdfInvalidException(error)
                    }

                    if (renderer.pageCount == 0) {
                        renderer.close()
                        descriptor.close()
                        throw PdfEmptyException()
                    }

                    ReadOnlyPdfDocument(
                        descriptor = descriptor,
                        renderer = renderer,
                        displayName = contentResolver.resolveDisplayName(uri),
                    ).also { openedDocument = it }
                }
            } catch (error: CancellationException) {
                withContext(NonCancellable) { openedDocument?.close() }
                throw error
            } catch (error: PdfAccessException) {
                throw error
            } catch (error: PdfPasswordException) {
                throw error
            } catch (error: PdfEmptyException) {
                throw error
            } catch (error: PdfInvalidException) {
                throw error
            } catch (error: Exception) {
                throw PdfInvalidException(error)
            }
        }
    }
}

internal const val MIN_RENDER_WIDTH = 480
internal const val MAX_RENDER_WIDTH = 2400
internal const val MAX_RENDER_DIMENSION = 8192
internal const val MAX_PAGE_PIXELS = 4_000_000L

private fun ContentResolver.resolveDisplayName(uri: Uri): String {
    val queriedName = runCatching {
        query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }.getOrNull()
    return queriedName?.takeIf { it.isNotBlank() }
        ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
        ?: "PDF"
}
