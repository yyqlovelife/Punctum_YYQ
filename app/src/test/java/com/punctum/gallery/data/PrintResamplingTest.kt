package com.punctum.gallery.data

import org.junit.Assert.*
import org.junit.Test

class PrintResamplingTest {
    private fun gray(value: Int) = (255 shl 24) or (0x010101 * value)

    @Test fun originalSizeIsAPixelForPixelPassThrough() {
        val read: (Int, IntArray) -> Unit = { _, _ -> fail("Unexpected read") }
        assertSame(read, resampledPhotoRows(40, 60, 40, 60, read))
    }

    @Test fun reductionUsesEveryInputPixelAndRoundsOnlyOnce() {
        val read = resampledPhotoRows(3, 3, 2, 2) { y, row ->
            for (x in row.indices) row[x] = gray(if (x == 1 && y == 1) 255 else 0)
        }
        val pixels = IntArray(2)
        repeat(2) { y ->
            read(y, pixels)
            assertArrayEquals(intArrayOf(gray(28), gray(28)), pixels)
        }
    }

    @Test fun highFrequencyPatternsAverageWithoutColourBleedOrAliasing() {
        val read = resampledPhotoRows(1024, 1024, 32, 32) { y, row ->
            for (x in row.indices) row[x] = if ((x + y) % 2 == 0) 0xFFFF0080.toInt() else 0xFF000080.toInt()
        }
        val pixels = IntArray(32)
        repeat(32) { y ->
            read(y, pixels)
            assertTrue(pixels.all { it == 0xFF800080.toInt() })
        }
    }

    @Test fun enlargementInterpolatesCentresAndClampsBothEdges() {
        val read = resampledPhotoRows(2, 1, 4, 2) { _, row ->
            row[0] = gray(0)
            row[1] = gray(255)
        }
        val pixels = IntArray(4)
        repeat(2) { y ->
            read(y, pixels)
            assertArrayEquals(intArrayOf(gray(0), gray(64), gray(191), gray(255)), pixels)
        }
    }

    @Test fun oddRatiosReadEachSourceRowExactlyOnceInOrder() {
        for ((from, to) in listOf(1023 to 241, 253 to 1049, 511 to 512, 513 to 512, 1 to 123, 123 to 1)) {
            var next = 0
            val read = resampledPhotoRows(7, from, 9, to) { y, row ->
                assertEquals(next++, y)
                row.fill(0xFF3388A7.toInt())
            }
            val pixels = IntArray(9)
            repeat(to) { y ->
                read(y, pixels)
                assertTrue(pixels.all { it == 0xFF3388A7.toInt() })
            }
            assertEquals(from, next)
        }
    }
}
