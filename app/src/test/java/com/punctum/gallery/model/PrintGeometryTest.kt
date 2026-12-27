package com.punctum.gallery.model

import org.junit.Assert.*
import org.junit.Test

class PrintGeometryTest {
    @Test fun portraitAddsFooterToWholePhoto() {
        val page = PrintGeometry(3000, 4000, 1333)
        assertEquals(3000, page.width)
        assertEquals(5333, page.height)
        assertTrue(page.fitsJpeg(64L * 1024 * 1024))
        assertFalse(page.fitsJpeg(16L * 1024 * 1024))
    }

    @Test fun horizontalAndPanoramaDimensionsAreNeverFitToViewport() {
        for (size in listOf(4000 to 3000, 3840 to 2160, 16000 to 4000, 600 to 800)) {
            val page = PrintGeometry(size.first, size.second, 148)
            assertEquals(size.first, page.width)
            assertEquals(size.second + 148, page.height)
        }
    }

    @Test fun highResolutionChoosesStreamingByBudgetOrJpegBoundary() {
        val large = PrintGeometry(12000, 9000, 5500)
        assertFalse(large.fitsJpeg(128L * 1024 * 1024))
        assertTrue(large.bandRows.toLong() * large.width * 4 <= 4L * 1024 * 1024)
        assertTrue(PrintGeometry(65500, 4, 5).fitsJpeg(Long.MAX_VALUE))
        assertFalse(PrintGeometry(65501, 4, 5).fitsJpeg(Long.MAX_VALUE))
        assertFalse(PrintGeometry(512, 65500, 1).fitsJpeg(Long.MAX_VALUE))
    }

    @Test(expected = IllegalArgumentException::class) fun rejectsHeightOverflowBeforeAllocating() {
        PrintGeometry(3000, Int.MAX_VALUE, 1333)
    }

    @Test(expected = IllegalArgumentException::class) fun rejectsZeroSize() {
        PrintGeometry(0, 4000, 1)
    }
}
