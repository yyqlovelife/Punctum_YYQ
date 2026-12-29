package com.punctum.gallery.ui

import com.punctum.gallery.model.OriginalOrientation
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.roundToInt

class PortraitCaptionFitTest {
    private val exif = List(6) { PortraitRow(173.5f + 59.8f * it, -29f, 1f) }

    @Test fun onlyOrientedTwoByThreeFramesOnTheNativePortraitLayoutOptIn() {
        fun adaptive(w: Int, h: Int, enabled: Boolean = true) =
            detailCaptionLayout(enabled, w, h).isTwoByThree(w, h)
        for ((w, h) in listOf(4000 to 6000, 5464 to 8192, 4000 to 6016, 4024 to 6048)) {
            assertTrue(adaptive(w, h))
            assertFalse(adaptive(h, w))
            assertFalse(adaptive(w, h, enabled = false))
        }
        for ((w, h) in listOf(0 to 0, 3000 to 4000, 1080 to 1920, 1920 to 1080,
            2000 to 2000, 1000 to 1020, 5000 to 7000, 4000 to 6100)) {
            assertFalse(adaptive(w, h))
        }
        assertTrue(adaptive(1990, 3000))
        assertTrue(adaptive(2010, 3000))
        assertFalse(adaptive(1989, 3000))
        assertFalse(adaptive(2011, 3000))
    }

    @Test fun fullWidthPreservesTheOrientedAspectAndOtherFrames() {
        fun frame(w: Int, h: Int, native: Boolean = true): Pair<Int, Int> {
            val mode = detailCaptionLayout(native, w, h)
            val aspect = w.toFloat() / h
            val width = (1440 * mode.photoWidthFraction(aspect, mode.isTwoByThree(w, h))).roundToInt()
            return width to (width / aspect).roundToInt()
        }
        assertEquals(1440 to 2160, frame(4000, 6000))
        for (exif in 5..8) {
            val upright = OriginalOrientation(6000, 4000, exif)
            assertEquals(1440 to 2160, frame(upright.width, upright.height))
        }
        assertEquals(1440 to 2166, frame(4000, 6016))
        assertEquals(1440 to 1920, frame(3000, 4000))
        assertEquals(1080 to 1920, frame(2160, 3840))
        assertEquals(1440 to 2560, frame(2160, 3840, native = false))
        assertEquals(1440 to 1440, frame(3000, 3000))
        assertEquals(1440 to 810, frame(3840, 2160))
        assertEquals(1440 to 960, frame(6000, 4000))
    }

    @Test fun centeredCaptionSpendsOnlyWhitespaceWhenRowsAlreadyFit() {
        // 1440 × 2560. A full-width 2:3 frame occupies the top 2160 pixels.
        val fit = fitPortraitColumn(exif, 400f)
        assertEquals(1f, fit.scale)
        assertEquals(35.5f, fit.baselines.first() - 29f, .01f)
        assertEquals(364.5f, fit.baselines.last() + 1f, .01f)
        fit.baselines.zipWithNext { a, b -> assertEquals(59.8f, b - a, .01f) }
    }

    @Test fun gestureInsetTightensGapsBeforeResizingText() {
        val fit = fitPortraitColumn(exif, 400f - 84f)
        assertEquals(1f, fit.scale)
        assertTrue(fit.baselines[1] - fit.baselines[0] in 38f..59f)
        assertFits(exif, 316f)
    }

    @Test fun buttonsAndWrappedAddressesKeepAllRowsAboveNavigation() {
        val wrapped = listOf(PortraitRow(142f, -62f, 1f)) +
            List(5) { PortraitRow(225f + it * 58f, -36f, 9f) }
        // Test dense and sparse captions at actual panel and system bar sizes.
        for ((w, h, bar) in listOf(Triple(1440, 2560, 168), Triple(1080, 1920, 72),
            Triple(540, 960, 72), Triple(720, 1280, 0), Triple(1440, 2560, 84))) {
            val available = (h - w * 1.5f - bar) * PORTRAIT_DESIGN_WIDTH / w
            for (rows in listOf(exif, wrapped, exif.take(1), exif.take(3))) assertFits(rows, available)
        }
        assertTrue(fitPortraitColumn(exif, 208f).scale in .8f..1f)
    }

    @Test fun transientZeroHeightAndMissingFieldsAreSafe() {
        assertEquals(emptyList<Float>(), fitPortraitColumn(emptyList(), 100f).baselines)
        val fit = fitPortraitColumn(exif, -10f)
        assertTrue(fit.baselines.all { it.isFinite() && it == 0f })
        assertTrue(fitPortraitColumn(listOf(PortraitRow(0f, 0f, 0f)), 100f).scale.isFinite())
    }

    private fun assertFits(rows: List<PortraitRow>, available: Float) {
        val fit = fitPortraitColumn(rows, available)
        assertTrue(fit.scale > 0f && fit.scale <= 1f)
        assertEquals(rows.size, fit.baselines.size)
        var bottom = 0f
        rows.forEachIndexed { i, row ->
            val top = fit.baselines[i] + row.top * fit.scale
            assertTrue("Overlap at row $i, height $available", top > bottom)
            bottom = fit.baselines[i] + row.bottom * fit.scale
        }
        assertTrue(bottom < available)
        assertEquals(fit.baselines.first() + rows.first().top * fit.scale, available - bottom, .01f)
    }
}
