package com.punctum.gallery.data

import com.punctum.gallery.model.MAX_JPEG_EDGE
import java.io.DataOutputStream
import java.io.OutputStream
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt

/**
 * Baseline JFIF, quality 100 (unit quantizers), full 4:4:4 chroma. Bitmap.compress can
 * subsample colour even at quality 100 and needs the entire finished page in memory.
 * Encode one strip of 8 rows at a time, including for oversized camera originals.
 */
internal fun writeStreamingJpeg(
    output: OutputStream,
    width: Int,
    height: Int,
    readRow: (Int, IntArray) -> Unit,
) {
    require(width in 1..MAX_JPEG_EDGE && height in 1..MAX_JPEG_EDGE)
    val sink = DataOutputStream(output)
    sink.writeShort(0xFFD8) // SOI
    sink.writeShort(0xFFE0)
    sink.writeShort(16)
    sink.writeBytes("JFIF\u0000")
    sink.writeShort(0x0101)
    sink.writeByte(0)
    sink.writeShort(1)
    sink.writeShort(1)
    sink.writeShort(0)

    sink.writeShort(0xFFDB) // All three components use the same all-ones quantization table.
    sink.writeShort(67)
    sink.writeByte(0)
    repeat(64) { sink.writeByte(1) }
    sink.writeShort(0xFFC0)
    sink.writeShort(17)
    sink.writeByte(8)
    sink.writeShort(height)
    sink.writeShort(width)
    sink.writeByte(3)
    for (id in 1..3) {
        sink.writeByte(id)
        sink.writeByte(0x11) // One 8x8 block per component per MCU.
        sink.writeByte(0)
    }
    dcLuma.writeTo(sink, 0x00)
    acLuma.writeTo(sink, 0x10)
    dcChroma.writeTo(sink, 0x01)
    acChroma.writeTo(sink, 0x11)
    sink.writeShort(0xFFDA) // Interleaved sequential scan.
    sink.writeShort(12)
    sink.writeByte(3)
    for (id in 1..3) {
        sink.writeByte(id)
        sink.writeByte(if (id == 1) 0 else 0x11)
    }
    sink.writeByte(0)
    sink.writeByte(63)
    sink.writeByte(0)

    val scan = JpegScan(output)
    val rows = Array(8) { IntArray(width) }
    val blocks = Array(3) { FloatArray(64) }
    for (top in 0 until height step 8) {
        val count = minOf(8, height - top)
        for (i in 0 until count) readRow(top + i, rows[i])
        for (left in 0 until width step 8) {
            for (y in 0..7) {
                val row = rows[minOf(y, count - 1)]
                for (x in 0..7) {
                    // Edge replication is outside the declared size, never a crop or extra black row.
                    val rgb = row[minOf(left + x, width - 1)]
                    val r = (rgb ushr 16 and 255).toFloat()
                    val g = (rgb ushr 8 and 255).toFloat()
                    val b = (rgb and 255).toFloat()
                    val i = y * 8 + x
                    val luma = .299f * r + .587f * g + .114f * b
                    blocks[0][i] = luma - 128f
                    blocks[1][i] = (b - luma) * .5643341f
                    blocks[2][i] = (r - luma) * .7132668f
                }
            }
            for (component in 0..2) scan.encode(blocks[component], component)
        }
    }
    scan.finish()
    sink.writeShort(0xFFD9)
    sink.flush()
}

private class JpegScan(private val output: OutputStream) {
    private val scratch = FloatArray(64)
    private val previous = IntArray(3)
    private val bytes = ByteArray(64 * 1024)
    private var used = 0
    private var bits = 0
    private var pending = 0

    fun encode(block: FloatArray, component: Int) {
        dctTranspose(block, scratch)
        dctTranspose(scratch, block)
        val dc = block[0].roundToInt()
        emit(if (component == 0) dcLuma else dcChroma, 0, dc - previous[component])
        previous[component] = dc
        val ac = if (component == 0) acLuma else acChroma
        var zeros = 0
        for (i in 1..63) {
            val value = block[zigzag[i]].roundToInt()
            if (value == 0) {
                zeros++
                continue
            }
            while (zeros >= 16) {
                emit(ac, 15, 0)
                zeros -= 16
            }
            emit(ac, zeros, value)
            zeros = 0
        }
        if (zeros > 0) emit(ac, 0, 0)
    }

    private fun emit(table: Huffman, run: Int, value: Int) {
        val size = 32 - Integer.numberOfLeadingZeros(abs(value))
        val symbol = (run shl 4) or size
        put(table.codes[symbol], table.lengths[symbol])
        if (size > 0) put(if (value < 0) value + (1 shl size) - 1 else value, size)
    }

    private fun put(value: Int, size: Int) {
        bits = (bits shl size) or value
        pending += size
        while (pending >= 8) {
            pending -= 8
            val byte = (bits ushr pending) and 255
            bytes[used++] = byte.toByte()
            if (byte == 255) bytes[used++] = 0 // Escape marker bytes inside the scan.
            if (used >= bytes.size - 1) {
                output.write(bytes, 0, used)
                used = 0
            }
        }
    }

    fun finish() {
        if (pending > 0) put((1 shl (8 - pending)) - 1, 8 - pending)
        output.write(bytes, 0, used)
    }
}

// Orthonormal DCT-II on each row. Pairing mirrored samples halves the dot products.
// Transposing the result lets the same pass handle columns without a second layout.
private val cosine = FloatArray(8) { (cos(PI * it / 16) / 2).toFloat() }

private fun dctTranspose(input: FloatArray, output: FloatArray) {
    val c = cosine
    for (row in 0..7) {
        val i = row * 8
        val a = input[i] + input[i + 7]
        val b = input[i + 1] + input[i + 6]
        val d = input[i + 2] + input[i + 5]
        val e = input[i + 3] + input[i + 4]
        output[row] = c[4] * ((a + e) + (b + d))
        output[16 + row] = c[2] * (a - e) + c[6] * (b - d)
        output[32 + row] = c[4] * ((a + e) - (b + d))
        output[48 + row] = c[6] * (a - e) - c[2] * (b - d)

        val p = input[i] - input[i + 7]
        val q = input[i + 1] - input[i + 6]
        val r = input[i + 2] - input[i + 5]
        val s = input[i + 3] - input[i + 4]
        output[8 + row] = c[1] * p + c[3] * q + c[5] * r + c[7] * s
        output[24 + row] = c[3] * p - c[7] * q - c[1] * r - c[5] * s
        output[40 + row] = c[5] * p - c[1] * q + c[7] * r + c[3] * s
        output[56 + row] = c[7] * p - c[5] * q + c[3] * r - c[1] * s
    }
}

private class Huffman(private val counts: IntArray, private val symbols: IntArray) {
    val codes = IntArray(256)
    val lengths = IntArray(256)

    init {
        var code = 0
        var next = 0
        for (i in counts.indices) {
            repeat(counts[i]) {
                val symbol = symbols[next++]
                codes[symbol] = code++
                lengths[symbol] = i + 1
            }
            code = code shl 1
        }
    }

    fun writeTo(sink: DataOutputStream, table: Int) {
        sink.writeShort(0xFFC4)
        sink.writeShort(3 + counts.size + symbols.size)
        sink.writeByte(table)
        for (n in counts) sink.writeByte(n)
        for (symbol in symbols) sink.writeByte(symbol)
    }
}

// JPEG T.81, figure A.6 and the standard example Huffman tables from Annex K.
private val zigzag = intArrayOf(
    0, 1, 8, 16, 9, 2, 3, 10, 17, 24, 32, 25, 18, 11, 4, 5,
    12, 19, 26, 33, 40, 48, 41, 34, 27, 20, 13, 6, 7, 14, 21, 28,
    35, 42, 49, 56, 57, 50, 43, 36, 29, 22, 15, 23, 30, 37, 44, 51,
    58, 59, 52, 45, 38, 31, 39, 46, 53, 60, 61, 54, 47, 55, 62, 63,
)

private val dcLuma = Huffman(
    intArrayOf(0, 1, 5, 1, 1, 1, 1, 1, 1, 0, 0, 0, 0, 0, 0, 0),
    IntArray(12) { it },
)

private val acLuma = Huffman(
    intArrayOf(0, 2, 1, 3, 3, 2, 4, 3, 5, 5, 4, 4, 0, 0, 1, 125),
    intArrayOf(
        1, 2, 3, 0, 4, 17, 5, 18, 33, 49, 65, 6, 19, 81, 97, 7,
        34, 113, 20, 50, 129, 145, 161, 8, 35, 66, 177, 193, 21, 82, 209, 240,
        36, 51, 98, 114, 130, 9, 10, 22, 23, 24, 25, 26, 37, 38, 39, 40,
        41, 42, 52, 53, 54, 55, 56, 57, 58, 67, 68, 69, 70, 71, 72, 73,
        74, 83, 84, 85, 86, 87, 88, 89, 90, 99, 100, 101, 102, 103, 104, 105,
        106, 115, 116, 117, 118, 119, 120, 121, 122, 131, 132, 133, 134, 135, 136, 137,
        138, 146, 147, 148, 149, 150, 151, 152, 153, 154, 162, 163, 164, 165, 166, 167,
        168, 169, 170, 178, 179, 180, 181, 182, 183, 184, 185, 186, 194, 195, 196, 197,
        198, 199, 200, 201, 202, 210, 211, 212, 213, 214, 215, 216, 217, 218, 225, 226,
        227, 228, 229, 230, 231, 232, 233, 234, 241, 242, 243, 244, 245, 246, 247, 248,
        249, 250,
    ),
)

private val dcChroma = Huffman(
    intArrayOf(0, 3, 1, 1, 1, 1, 1, 1, 1, 1, 1, 0, 0, 0, 0, 0),
    IntArray(12) { it },
)

private val acChroma = Huffman(
    intArrayOf(0, 2, 1, 2, 4, 4, 3, 4, 7, 5, 4, 4, 0, 1, 2, 119),
    intArrayOf(
        0, 1, 2, 3, 17, 4, 5, 33, 49, 6, 18, 65, 81, 7, 97, 113,
        19, 34, 50, 129, 8, 20, 66, 145, 161, 177, 193, 9, 35, 51, 82, 240,
        21, 98, 114, 209, 10, 22, 36, 52, 225, 37, 241, 23, 24, 25, 26, 38,
        39, 40, 41, 42, 53, 54, 55, 56, 57, 58, 67, 68, 69, 70, 71, 72,
        73, 74, 83, 84, 85, 86, 87, 88, 89, 90, 99, 100, 101, 102, 103, 104,
        105, 106, 115, 116, 117, 118, 119, 120, 121, 122, 130, 131, 132, 133, 134, 135,
        136, 137, 138, 146, 147, 148, 149, 150, 151, 152, 153, 154, 162, 163, 164, 165,
        166, 167, 168, 169, 170, 178, 179, 180, 181, 182, 183, 184, 185, 186, 194, 195,
        196, 197, 198, 199, 200, 201, 202, 210, 211, 212, 213, 214, 215, 216, 217, 218,
        226, 227, 228, 229, 230, 231, 232, 233, 234, 242, 243, 244, 245, 246, 247, 248,
        249, 250,
    ),
)
