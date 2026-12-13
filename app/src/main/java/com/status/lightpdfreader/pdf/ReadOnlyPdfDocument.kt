package com.status.lightpdfreader.pdf

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.RectF
import android.graphics.pdf.LoadParams
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.util.LruCache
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
import kotlinx.coroutines.yield

class PdfAccessException(cause: Throwable? = null) : Exception(cause)
class PdfPasswordException(
    cause: Throwable? = null,
    val wrongPassword: Boolean = false,
) : Exception(cause)
class PdfInvalidException(cause: Throwable? = null) : Exception(cause)
class PdfEmptyException : Exception()

data class RenderedPdfPage(
    val bitmap: Bitmap,
    val aspectRatio: Float,
)

data class PdfTileRect(
    val left: Int,
    val top: Int,
    val width: Int,
    val height: Int,
)

data class RenderedPdfTile(
    val bitmap: Bitmap,
    val rect: PdfTileRect,
    val fullPageWidthPx: Float,
)

data class NormalizedPdfRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    fun contains(x: Float, y: Float, slop: Float = 0.01f): Boolean =
        x in (left - slop)..(right + slop) && y in (top - slop)..(bottom + slop)
}

data class PdfSearchMatch(
    val pageIndex: Int,
    val bounds: List<NormalizedPdfRect>,
)

sealed interface PdfPageLink {
    val bounds: List<NormalizedPdfRect>

    data class Goto(
        val targetPage: Int,
        override val bounds: List<NormalizedPdfRect>,
    ) : PdfPageLink

    data class ExternalUri(
        val uri: Uri,
        override val bounds: List<NormalizedPdfRect>,
    ) : PdfPageLink
}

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

internal fun calculatePdfTileBitmapSize(tileWidth: Int, tileHeight: Int): PdfRenderSize {
    require(tileWidth > 0 && tileHeight > 0)
    val requestedPixels = tileWidth.toLong() * tileHeight
    val pixelScale = if (requestedPixels > MAX_TILE_PIXELS) {
        sqrt(MAX_TILE_PIXELS.toDouble() / requestedPixels)
    } else {
        1.0
    }
    val dimensionScale = if (maxOf(tileWidth, tileHeight) > MAX_RENDER_DIMENSION) {
        MAX_RENDER_DIMENSION.toDouble() / maxOf(tileWidth, tileHeight)
    } else {
        1.0
    }
    val scale = minOf(pixelScale, dimensionScale)
    return PdfRenderSize(
        width = (tileWidth * scale).roundToInt().coerceAtLeast(1),
        height = (tileHeight * scale).roundToInt().coerceAtLeast(1),
    )
}

internal fun pdfPageCacheKey(pageIndex: Int, requestedWidth: Int): Long {
    val clampedWidth = requestedWidth.coerceIn(MIN_RENDER_WIDTH, MAX_RENDER_WIDTH)
    return (pageIndex.toLong() shl 32) or (clampedWidth.toLong() and 0xFFFFFFFFL)
}

class ReadOnlyPdfDocument private constructor(
    private val descriptor: android.os.ParcelFileDescriptor,
    private val renderer: PdfRenderer,
    val displayName: String,
) {
    private val mutex = Mutex()
    private var closed = false

    val pageCount: Int = renderer.pageCount
    private val aspectRatios = FloatArray(pageCount)
    private val pageCache = object : LruCache<Long, RenderedPdfPage>(computeCacheBudgetKb()) {
        override fun sizeOf(key: Long, value: RenderedPdfPage): Int =
            (value.bitmap.allocationByteCount / 1024).coerceAtLeast(1)
    }
    private val linkCache = LruCache<Int, List<PdfPageLink>>(64)

    fun getCachedAspectRatio(index: Int): Float? =
        aspectRatios.getOrNull(index)?.takeIf { it > 0f }

    fun getCachedPage(index: Int, requestedWidth: Int): RenderedPdfPage? =
        pageCache.get(pdfPageCacheKey(index, requestedWidth))

    suspend fun warmPageAspectRatios(upTo: Int = WARM_ASPECT_RATIO_LIMIT) {
        val limit = minOf(pageCount, upTo)
        withContext(Dispatchers.IO) {
            for (index in 0 until limit) {
                coroutineContext.ensureActive()
                if (aspectRatios[index] > 0f) continue
                mutex.withLock {
                    if (closed || aspectRatios[index] > 0f) return@withLock
                    runCatching {
                        renderer.openPage(index).use { page ->
                            if (page.width > 0 && page.height > 0) {
                                aspectRatios[index] = page.width.toFloat() / page.height
                            }
                        }
                    }
                }
            }
        }
    }

    suspend fun prefetchPage(index: Int, requestedWidth: Int) {
        if (index !in 0 until pageCount) return
        if (getCachedPage(index, requestedWidth) != null) return
        runCatching { renderPage(index, requestedWidth) }
    }

    suspend fun renderPage(index: Int, requestedWidth: Int): RenderedPdfPage {
        val cacheKey = pdfPageCacheKey(index, requestedWidth)
        pageCache.get(cacheKey)?.let { return it }

        return withContext(Dispatchers.IO) {
            mutex.withLock {
                coroutineContext.ensureActive()
                check(!closed) { "PDF is closed" }
                pageCache.get(cacheKey)?.let { return@withLock it }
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
                    val aspectRatio = page.width.toFloat() / page.height
                    aspectRatios[index] = aspectRatio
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
                        aspectRatio = aspectRatio,
                    ).also { rendered ->
                        pageCache.put(cacheKey, rendered)
                    }
                }
            }
        }
    }

    suspend fun renderTile(
        index: Int,
        fullPageWidthPx: Float,
        tileRect: PdfTileRect,
    ): RenderedPdfTile? {
        if (tileRect.width <= 0 || tileRect.height <= 0 || fullPageWidthPx <= 0f) return null
        return withContext(Dispatchers.IO) {
            mutex.withLock {
                coroutineContext.ensureActive()
                if (closed) return@withLock null
                val page = try {
                    renderer.openPage(index)
                } catch (_: Exception) {
                    return@withLock null
                }
                page.use {
                    if (page.width <= 0 || page.height <= 0) return@withLock null
                    aspectRatios[index] = page.width.toFloat() / page.height
                    val bitmapSize = calculatePdfTileBitmapSize(tileRect.width, tileRect.height)
                    val tileScaleX = bitmapSize.width.toFloat() / tileRect.width
                    val tileScaleY = bitmapSize.height.toFloat() / tileRect.height
                    val baseScale = fullPageWidthPx / page.width.toFloat()
                    val matrix = Matrix().apply {
                        postScale(baseScale * tileScaleX, baseScale * tileScaleY)
                        postTranslate(-tileRect.left * tileScaleX, -tileRect.top * tileScaleY)
                    }
                    coroutineContext.ensureActive()
                    val bitmap = createBitmap(
                        bitmapSize.width,
                        bitmapSize.height,
                        Bitmap.Config.ARGB_8888,
                    )
                    bitmap.eraseColor(Color.WHITE)
                    try {
                        page.render(bitmap, null, matrix, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    } catch (_: Exception) {
                        bitmap.recycle()
                        return@withLock null
                    }
                    RenderedPdfTile(
                        bitmap = bitmap,
                        rect = tileRect,
                        fullPageWidthPx = fullPageWidthPx,
                    )
                }
            }
        }
    }

    suspend fun searchDocument(query: String): List<PdfSearchMatch> {
        val trimmed = query.trim()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM || trimmed.isEmpty()) {
            return emptyList()
        }
        return withContext(Dispatchers.IO) {
            val results = mutableListOf<PdfSearchMatch>()
            for (index in 0 until pageCount) {
                coroutineContext.ensureActive()
                val pageMatches = mutex.withLock {
                    if (closed) return@withLock emptyList()
                    runCatching {
                        renderer.openPage(index).use { page ->
                            val w = page.width.toFloat()
                            val h = page.height.toFloat()
                            if (w <= 0f || h <= 0f) return@use emptyList()
                            page.searchText(trimmed).mapNotNull { match ->
                                val normalized = match.bounds.mapNotNull { it.toNormalized(w, h) }
                                if (normalized.isEmpty()) null else PdfSearchMatch(index, normalized)
                            }
                        }
                    }.getOrDefault(emptyList())
                }
                results.addAll(pageMatches)
                yield()
            }
            results
        }
    }

    suspend fun getPageLinks(index: Int): List<PdfPageLink> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM || index !in 0 until pageCount) {
            return emptyList()
        }
        linkCache.get(index)?.let { return it }
        return withContext(Dispatchers.IO) {
            mutex.withLock {
                coroutineContext.ensureActive()
                if (closed) return@withLock emptyList()
                linkCache.get(index)?.let { return@withLock it }
                val links = runCatching {
                    renderer.openPage(index).use { page ->
                        val w = page.width.toFloat()
                        val h = page.height.toFloat()
                        if (w <= 0f || h <= 0f) return@use emptyList()
                        val gotoLinks = page.getGotoLinks().mapNotNull { goto ->
                            val target = goto.destination.pageNumber
                            val normalized = goto.bounds.mapNotNull { it.toNormalized(w, h) }
                            if (target in 0 until pageCount && normalized.isNotEmpty()) {
                                PdfPageLink.Goto(targetPage = target, bounds = normalized)
                            } else {
                                null
                            }
                        }
                        val uriLinks = page.getLinkContents().mapNotNull { link ->
                            val normalized = link.bounds.mapNotNull { it.toNormalized(w, h) }
                            if (normalized.isEmpty()) null else PdfPageLink.ExternalUri(link.uri, normalized)
                        }
                        gotoLinks + uriLinks
                    }
                }.getOrDefault(emptyList())
                linkCache.put(index, links)
                links
            }
        }
    }

    suspend fun close() = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (!closed) {
                closed = true
                pageCache.evictAll()
                linkCache.evictAll()
                try {
                    renderer.close()
                } finally {
                    descriptor.close()
                }
            }
        }
    }

    companion object {
        val supportsPasswordUnlock: Boolean
            get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM
        val supportsTextSearch: Boolean
            get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM
        val supportsPageLinks: Boolean
            get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM

        suspend fun open(
            contentResolver: ContentResolver,
            uri: Uri,
            password: String? = null,
        ): ReadOnlyPdfDocument {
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
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM && password != null) {
                            PdfRenderer(
                                descriptor,
                                LoadParams.Builder()
                                    .setPassword(password)
                                    .build(),
                            )
                        } else {
                            PdfRenderer(descriptor)
                        }
                    } catch (error: SecurityException) {
                        descriptor.close()
                        throw PdfPasswordException(error, wrongPassword = password != null)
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
internal const val MAX_TILE_PIXELS = 2_500_000L
private const val WARM_ASPECT_RATIO_LIMIT = 40

private fun computeCacheBudgetKb(): Int {
    val eighthHeapKb = (Runtime.getRuntime().maxMemory() / 1024L / 8L).toInt()
    return eighthHeapKb.coerceIn(16 * 1024, 48 * 1024)
}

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

private fun RectF.toNormalized(pageWidth: Float, pageHeight: Float): NormalizedPdfRect? {
    val l = (left / pageWidth).coerceIn(0f, 1f)
    val t = (top / pageHeight).coerceIn(0f, 1f)
    val r = (right / pageWidth).coerceIn(0f, 1f)
    val b = (bottom / pageHeight).coerceIn(0f, 1f)
    if (r <= l || b <= t) return null
    return NormalizedPdfRect(left = l, top = t, right = r, bottom = b)
}
