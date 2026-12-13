package com.status.lightpdfreader.pdf

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PdfRenderSizeTest {
    @Test
    fun standardPageKeepsRequestedWidth() {
        val size = calculatePdfRenderSize(
            requestedWidth = 1080,
            pageWidth = 595,
            pageHeight = 842,
        )

        assertEquals(1080, size.width)
        assertEquals(1528, size.height)
    }

    @Test
    fun hugePageStaysInsidePixelAndDimensionBudgets() {
        val size = calculatePdfRenderSize(
            requestedWidth = 2400,
            pageWidth = 1,
            pageHeight = 100_000,
        )

        assertTrue(size.width.toLong() * size.height <= MAX_PAGE_PIXELS)
        assertTrue(size.width <= MAX_RENDER_DIMENSION)
        assertTrue(size.height <= MAX_RENDER_DIMENSION)
    }

    @Test(expected = IllegalArgumentException::class)
    fun invalidPageDimensionsAreRejected() {
        calculatePdfRenderSize(requestedWidth = 1080, pageWidth = 0, pageHeight = 842)
    }

    @Test
    fun tileBitmapSizeRespectsBudget() {
        val normal = calculatePdfTileBitmapSize(tileWidth = 1080, tileHeight = 1920)
        assertEquals(1080, normal.width)
        assertEquals(1920, normal.height)

        val huge = calculatePdfTileBitmapSize(tileWidth = 4000, tileHeight = 4000)
        assertTrue(huge.width.toLong() * huge.height <= MAX_TILE_PIXELS)
        assertTrue(huge.width <= MAX_RENDER_DIMENSION)
        assertTrue(huge.height <= MAX_RENDER_DIMENSION)
    }

    @Test
    fun pageCacheKeyClampsWidthAndSeparatesPages() {
        assertEquals(pdfPageCacheKey(0, 100), pdfPageCacheKey(0, MIN_RENDER_WIDTH))
        assertEquals(pdfPageCacheKey(0, 9999), pdfPageCacheKey(0, MAX_RENDER_WIDTH))
        assertTrue(pdfPageCacheKey(0, 1080) != pdfPageCacheKey(1, 1080))
    }

    @Test
    fun normalizedRectHitTestRespectsBoundsAndSlop() {
        val rect = NormalizedPdfRect(left = 0.2f, top = 0.3f, right = 0.5f, bottom = 0.4f)
        assertTrue(rect.contains(0.35f, 0.35f))
        assertTrue(rect.contains(0.195f, 0.35f, slop = 0.01f))
        assertTrue(!rect.contains(0.1f, 0.35f, slop = 0.01f))
    }
}
