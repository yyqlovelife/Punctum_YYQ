package com.punctum.gallery.model

/** Guard arithmetic before any allocation. A JPEG size limit switches codec, never resolution. */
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
    val bandRows = (1024 * 1024 / width).coerceIn(1, 512).coerceAtMost(height)

    fun fitsJpeg(budgetBytes: Long): Boolean =
        width <= 65500 && height <= 65500 && width.toLong() * height * 4 <= budgetBytes
}
