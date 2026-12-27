package com.punctum.gallery.data

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.DataInputStream
import java.util.zip.CRC32
import java.util.zip.InflaterInputStream
import org.junit.Assert.*
import org.junit.Test

class StreamingPngTest {
    private class Decoded(val width: Int, val height: Int, val rgb: ByteArray) {
        fun getRGB(x: Int, y: Int): Int {
            val start = (y * width + x) * 3
            var color = 255
            for (i in start until start + 3) color = (color shl 8) or (rgb[i].toInt() and 255)
            return color
        }
    }

    private fun decode(data: ByteArray): Decoded {
        val input = DataInputStream(ByteArrayInputStream(data))
        assertEquals(0x89504E470D0A1A0AuL.toLong(), input.readLong())
        val compressed = ByteArrayOutputStream()
        var width = 0
        var height = 0
        while (true) {
            val size = input.readInt()
            val type = ByteArray(4).also(input::readFully)
            val payload = ByteArray(size).also(input::readFully)
            val crc = CRC32().apply { update(type); update(payload) }
            assertEquals(crc.value.toInt(), input.readInt())
            when (String(type, Charsets.US_ASCII)) {
                "IHDR" -> DataInputStream(ByteArrayInputStream(payload)).apply {
                    width = readInt()
                    height = readInt()
                    assertEquals(8, readUnsignedByte())
                    assertEquals(2, readUnsignedByte())
                }
                "IDAT" -> compressed.write(payload)
                "IEND" -> break
            }
        }
        val rows = DataInputStream(InflaterInputStream(ByteArrayInputStream(compressed.toByteArray())))
        val rgb = ByteArray(width * height * 3)
        for (y in 0 until height) {
            val offset = y * width * 3
            assertEquals(1, rows.readUnsignedByte())
            rows.readFully(rgb, offset, width * 3)
            for (i in offset + 3 until offset + width * 3) rgb[i] = (rgb[i] + rgb[i - 3]).toByte()
        }
        assertEquals(-1, rows.read())
        return Decoded(width, height, rgb)
    }

    @Test fun decodesOddWidthsMultipleChunksAndFinalPixelExactly() {
        val bytes = ByteArrayOutputStream()
        fun color(x: Int, y: Int) = (x * 73856093 xor y * 19349663) or (255 shl 24)
        writeStreamingPng(bytes, 1079, 534) { y, pixels ->
            for (x in pixels.indices) pixels[x] = color(x, y)
        }
        val decoded = decode(bytes.toByteArray())
        assertEquals(1079, decoded.width)
        assertEquals(534, decoded.height)
        for (y in 0 until decoded.height) {
            for (x in 0 until decoded.width) assertEquals(color(x, y), decoded.getRGB(x, y))
        }
    }

    @Test fun losslessOutputWorksBeyondJpegLimitAndOnOnePixelRows() {
        for ((width, height) in listOf(65536 to 2, 1 to 65536)) {
            val bytes = ByteArrayOutputStream()
            writeStreamingPng(bytes, width, height) { _, row -> row.fill(0xff0a0a0a.toInt()) }
            val decoded = decode(bytes.toByteArray())
            assertEquals(width, decoded.width)
            assertEquals(height, decoded.height)
            assertEquals(0xff0a0a0a.toInt(), decoded.getRGB(width - 1, height - 1))
        }
    }

    @Test(expected = IOException::class) fun failedReadDoesNotProduceAFalseSuccess() {
        writeStreamingPng(ByteArrayOutputStream(), 5, 5) { y, _ ->
            if (y == 2) throw IOException()
        }
    }
}
