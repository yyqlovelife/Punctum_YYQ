package com.punctum.gallery.model

import org.junit.Assert.*
import org.junit.Test

class PrintGeometryTest {
    @Test fun portraitAddsFooterToWholePhoto() {
        val page = PrintGeometry(3000, 4000, 1333)
        assertEquals(3000, page.width)
        assertEquals(5333, page.height)
        assertSame(page, page.withLongEdge(null))
        assertSame(page, page.withLongEdge(5333))
    }

    @Test fun horizontalAndPanoramaDimensionsAreNeverFitToViewport() {
        for (size in listOf(4000 to 3000, 3840 to 2160, 16000 to 4000, 600 to 800)) {
            val page = PrintGeometry(size.first, size.second, 148)
            assertEquals(size.first, page.width)
            assertEquals(size.second + 148, page.height)
        }
    }

    @Test fun longEdgeIncludesTheFooterEvenWhenItChangesTheLongerAxis() {
        val page = PrintGeometry(1200, 1800, 533).withLongEdge(1920)!!
        assertEquals(988, page.width)
        assertEquals(1920, page.height)
        assertEquals(1481, page.photoHeight)
        val tall = PrintGeometry(4000, 3000, 2000).withLongEdge(1920)!!
        assertEquals(1536, tall.width)
        assertEquals(1920, tall.height)
        val wide = PrintGeometry(4000, 2000, 1000).withLongEdge(1920)!!
        assertEquals(1920, wide.width)
        assertEquals(1440, wide.height)
        assertEquals(960, wide.photoHeight)
    }

    @Test fun oddEdgesAndEnlargementsPreserveTheOuterAspectToHalfAPixel() {
        for (page in listOf(PrintGeometry(4000, 6016, 1778), PrintGeometry(600, 480, 120),
            PrintGeometry(2160, 850, 537), PrintGeometry(11656, 8742, 6871))) {
            for (edge in listOf(117, 1920, 2049, 4096, 7681, 16000)) {
                val output = page.withLongEdge(edge)!!
                val scale = edge.toDouble() / page.longEdge
                assertEquals(edge, output.longEdge)
                assertEquals(page.width * scale, output.width.toDouble(), 0.50001)
                assertEquals(page.height * scale, output.height.toDouble(), 0.50001)
                assertEquals(page.photoHeight * scale, output.photoHeight.toDouble(), 0.50001)
            }
        }
    }

    @Test fun invalidInputNeverFallsBackToAnOriginalSizeSave() {
        val page = PrintGeometry(1200, 1800, 533)
        for (edge in listOf(Int.MIN_VALUE, -1, 0, 1, 999999, Int.MAX_VALUE)) {
            assertNull(page.withLongEdge(edge))
        }
    }

    @Test fun originalBeyondTheJpegLimitCanStillBeResizedWithoutIntegerOverflow() {
        val large = PrintGeometry(65501, 90000, 5500)
        assertNull(large.withLongEdge(null))
        assertNull(large.withLongEdge(65501))
        assertEquals(65500, large.withLongEdge(65500)!!.longEdge)
        assertEquals(1317, large.withLongEdge(1920)!!.width)
        assertTrue(large.bandRows.toLong() * large.width * 4 <= 4L * 1024 * 1024)
    }

    @Test fun shrinkingToASingleOutputBandStillReportsSourceWork() {
        val source = PrintGeometry(8000, 12000, 3556)
        val small = source.withLongEdge(384)!!
        assertEquals(small.height, small.bandRows)
        val steps = mutableListOf<Float>()
        val work = PrintWork(source, small) { steps.add(it) }
        repeat(6000) { work.sourceRowRead() }
        assertTrue(steps.size > 200)
        assertEquals(.5f, steps.last(), .005f)
        repeat(6000) { work.sourceRowRead() }
        repeat(small.height) { work.outputRowReady() }
        assertEquals(1f, steps.last())
        assertTrue(steps.zipWithNext().all { (a, b) -> b > a && b - a < .003f })
    }

    @Test fun largeAndEnlargedOutputsCountBothPassesWithoutOverflow() {
        for (original in listOf(PrintGeometry(60000, 50000, 12000), PrintGeometry(400, 600, 178))) {
            val target = if (original.width > 400) original else original.withLongEdge(4096)!!
            val steps = mutableListOf<Float>()
            val work = PrintWork(original, target) { steps.add(it) }
            repeat(original.photoHeight) { work.sourceRowRead() }
            val input = original.width.toLong() * original.photoHeight
            val output = target.width.toLong() * target.height
            assertEquals(input.toFloat() / (input + output), steps.last(), .003f)
            repeat(target.height) { work.outputRowReady() }
            assertTrue(steps.size in 300..513)
            assertTrue(steps.zipWithNext().all { (a, b) -> b > a && b <= 1f })
            assertEquals(1f, steps.last())
        }
    }

    @Test(expected = IllegalArgumentException::class) fun rejectsHeightOverflowBeforeAllocating() {
        PrintGeometry(3000, Int.MAX_VALUE, 1333)
    }

    @Test(expected = IllegalArgumentException::class) fun rejectsZeroSize() {
        PrintGeometry(0, 4000, 1)
    }
}
