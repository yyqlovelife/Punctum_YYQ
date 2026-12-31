package com.punctum.gallery.ui

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.punctum.gallery.model.Photo
import kotlin.math.abs

internal enum class DetailCaptionLayout { ORIGINAL, SQUARE, PORTRAIT, LANDSCAPE }

// Keep the photo, motion overlay and gesture bounds on the same origin.
internal fun DetailCaptionLayout.alignPhotoToTop(aspect: Float): Boolean =
    aspect < 1f || this == DetailCaptionLayout.SQUARE

// Allow the same 2% of framing / rounding as for squares. Compare against
// the ideal width at this height, without rounding the photo dimensions.
private const val TWO_BY_THREE_TOLERANCE_PERCENT = 2L

internal fun DetailCaptionLayout.isTwoByThree(width: Int, height: Int): Boolean =
    this == DetailCaptionLayout.PORTRAIT && width > 0 && height > 0 &&
        abs(3L * width - 2L * height) * 100L <= 2L * height * TWO_BY_THREE_TOLERANCE_PERCENT

// Keep the 3:4 height cap on other tall formats. The photo, Live overlay
// and gestures all derive their bounds from this same fraction.
internal fun DetailCaptionLayout.photoWidthFraction(aspect: Float, twoByThree: Boolean): Float =
    if (this == DetailCaptionLayout.PORTRAIT && !twoByThree && aspect < 0.75f) aspect / 0.75f else 1f

// A film border can make a square frame slightly taller or wider.
private const val SQUARE_TOLERANCE_PERCENT = 2L

internal val DetailCaptionLayout.useCompactCaptionType: Boolean
    get() = this == DetailCaptionLayout.SQUARE || this == DetailCaptionLayout.LANDSCAPE

internal fun useCompactCaptionSpacing(layout: DetailCaptionLayout, available: Dp, textHeight: Dp): Boolean =
    layout == DetailCaptionLayout.LANDSCAPE ||
        (layout == DetailCaptionLayout.SQUARE && available < textHeight + 34.dp + 18.dp + 19.dp + 24.dp)

internal fun detailCaptionLayout(enabled: Boolean, width: Int, height: Int): DetailCaptionLayout {
    if (!enabled || width <= 0 || height <= 0) return DetailCaptionLayout.ORIGINAL

    return when {
        height * 100L > width * (100L + SQUARE_TOLERANCE_PERCENT) -> DetailCaptionLayout.PORTRAIT
        width * 100L > height * (100L + SQUARE_TOLERANCE_PERCENT) -> DetailCaptionLayout.LANDSCAPE
        else -> DetailCaptionLayout.SQUARE
    }
}

// Camera is grouped with the date in the portrait layout, and with EXIF in a single column.
internal fun Photo.detailFields(legacy: Boolean = false): List<Pair<String, String>> = buildList {
    fun field(label: String, value: String?) {
        if (!value.isNullOrBlank()) add(label to value)
    }
    field("Exposure Time", shutter)
    field("Focal Length", focalLength)
    field(if (legacy) "Aperture" else "Lens Aperture", displayAperture(aperture))
    field(if (legacy) "ISO" else "ISO Sensitivity", iso?.removePrefix("ISO ")?.trim())
    field("Resolution", resolutionText)
    field("File Size", fileSizeText)
}

private fun displayAperture(raw: String?): String? =
    raw?.trim()
        ?.replace(Regex("^f/", RegexOption.IGNORE_CASE), "F")
        ?.replace(Regex("^f", RegexOption.IGNORE_CASE), "F")
        ?.ifBlank { null }
