package com.punctum.gallery.model

// Compatible with Android decoders backed by libjpeg.
internal const val MAX_JPEG_EDGE = 65500

/** Upright photo and caption together form the saved image. */
internal class PrintGeometry(
    val width: Int,
    val photoHeight: Int,
    val captionHeight: Int,
) {
    init {
        require(width > 0 && photoHeight > 0 && captionHeight > 0)
        require(photoHeight <= Int.MAX_VALUE - captionHeight)
        require(width <= (Int.MAX_VALUE - 1) / 4)
    }
    val height = photoHeight + captionHeight
    val longEdge = maxOf(width, height)
    val bandRows = (1024 * 1024 / width).coerceIn(1, 512).coerceAtMost(height)

    fun withLongEdge(pixels: Int?): PrintGeometry? {
        if (pixels == null || pixels == longEdge) return takeIf { longEdge <= MAX_JPEG_EDGE }
        if (pixels !in 1..MAX_JPEG_EDGE) return null

        // Round the outside edge once. Rounding photo and caption separately can add a pixel.
        fun scaled(value: Int) = ((value.toLong() * pixels + longEdge / 2) / longEdge).toInt()
        val w = scaled(width)
        val h = scaled(height)
        if (w <= 0 || h < 2) return null
        // Avoid enlargements beyond the byte count of a displayable ARGB_8888 bitmap.
        // Native originals and reductions can still be streamed at any supported size.
        if (pixels > longEdge && w.toLong() * h > Int.MAX_VALUE / 4) return null
        val photo = scaled(photoHeight).coerceIn(1, h - 1)
        return PrintGeometry(w, photo, h - photo)
    }
}

/**
 * Count both passes, independently of the bitmap allocation bands. A 96 MP source
 * still has to be read and filtered when its output is only a few hundred rows tall.
 */
internal class PrintWork(
    private val original: PrintGeometry,
    private val output: PrintGeometry,
    private val onProgress: (Float) -> Unit,
) {
    private val total = original.width.toLong() * original.photoHeight + output.width.toLong() * output.height
    private val interval = (total / 512).coerceAtLeast(1L)
    private var completed = 0L
    private var next = interval

    fun sourceRowRead() = advance(original.width)
    fun outputRowReady() = advance(output.width)

    private fun advance(pixels: Int) {
        completed += pixels
        if (completed >= next || completed == total) {
            next = completed + interval
            onProgress(completed.toFloat() / total)
        }
    }
}
