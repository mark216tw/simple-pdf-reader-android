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
}
