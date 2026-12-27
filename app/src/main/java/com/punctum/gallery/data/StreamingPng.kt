package com.punctum.gallery.data

import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.OutputStream
import java.util.zip.CRC32
import java.util.zip.Deflater
import java.util.zip.DeflaterOutputStream

/** RGB8/sRGB, Sub filter, one continuous zlib stream. Storage is O(width), not O(image area). */
internal fun writeStreamingPng(
    output: OutputStream,
    width: Int,
    height: Int,
    readRow: (y: Int, argb: IntArray) -> Unit,
) {
    require(width in 1..(Int.MAX_VALUE - 1) / 3 && height > 0)
    val sink = DataOutputStream(output)
    val crc = CRC32()
    fun chunk(name: String, data: ByteArray, offset: Int = 0, size: Int = data.size) {
        val type = name.toByteArray(Charsets.US_ASCII)
        sink.writeInt(size)
        sink.write(type)
        sink.write(data, offset, size)
        crc.reset()
        crc.update(type)
        crc.update(data, offset, size)
        sink.writeInt(crc.value.toInt())
    }
    sink.writeLong(0x89504E470D0A1A0AuL.toLong())
    val header = ByteArrayOutputStream(13)
    DataOutputStream(header).apply {
        writeInt(width)
        writeInt(height)
        write(byteArrayOf(8, 2, 0, 0, 0))
    }
    chunk("IHDR", header.toByteArray())
    chunk("sRGB", byteArrayOf(0))
    val idat = object : OutputStream() {
        override fun write(b: Int) = write(byteArrayOf(b.toByte()), 0, 1)
        override fun write(b: ByteArray, off: Int, len: Int) = chunk("IDAT", b, off, len)
    }
    val pixels = IntArray(width)
    val raw = ByteArray(width * 3 + 1)
    raw[0] = 1
    val deflater = Deflater(Deflater.BEST_SPEED)
    try {
        val compressed = DeflaterOutputStream(idat, deflater, 64 * 1024)
        for (y in 0 until height) {
            readRow(y, pixels)
            var previous = 0
            var i = 1
            for (color in pixels) {
                raw[i++] = ((color ushr 16) - (previous ushr 16)).toByte()
                raw[i++] = ((color ushr 8) - (previous ushr 8)).toByte()
                raw[i++] = (color - previous).toByte()
                previous = color
            }
            compressed.write(raw)
        }
        compressed.finish()
    } finally {
        deflater.end()
    }
    chunk("IEND", byteArrayOf())
    sink.flush()
}
