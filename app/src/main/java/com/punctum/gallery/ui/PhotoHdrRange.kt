package com.punctum.gallery.ui

import kotlin.math.abs
import kotlin.math.ln

// Keep the original rendition as the reference. Only the part above SDR
// white (1.0) gets more range, not the base exposure or the UI.
private const val REFERENCE_PEAK = 4f
internal const val HIGHLIGHT_STRENGTH = 1.5f

internal fun highlightHeadroom(reference: Float): Float =
    1f + (reference - 1f) * HIGHLIGHT_STRENGTH

internal fun photoHeadroom(minimum: Float, full: Float): Float {
    if (!minimum.isFinite() || !full.isFinite() || minimum < 1f || full <= 1f || full < minimum) return 1f
    val peak = full.coerceAtMost(REFERENCE_PEAK)
    return if (minimum > peak) 1f else peak
}

// If a display grants additional headroom, the platform would also apply
// more of the source gain map. Keep its previous logarithmic weight to avoid
// applying the same increase twice, including in the middle of a transition.
internal fun referenceGainWeight(headroom: Float, minimum: Float, full: Float): Float {
    if (headroom <= REFERENCE_PEAK || full <= REFERENCE_PEAK || minimum >= REFERENCE_PEAK ||
        minimum < 1f || !headroom.isFinite() || !full.isFinite() || !minimum.isFinite()) return 1f
    return ln(REFERENCE_PEAK / minimum) / ln(minOf(headroom, full) / minimum)
}

internal data class HdrTarget(val peak: Float, val amount: Float, val dragging: Boolean = false)
internal val HdrOff = HdrTarget(1f, 0f)

// The nearest page changes halfway through the drag. Only the two visible
// pages matter. Keep headroom steady and feather the gain itself in log space.
internal fun visibleHdrTarget(center: Float?, adjacent: Float?, offset: Float): HdrTarget? {
    if (center == null) return null
    val from = if (center > 1f) 1f else 0f
    if (adjacent == null || adjacent == center || offset == 0f) return HdrTarget(center, from)
    val to = if (adjacent > 1f) 1f else 0f
    // Ignore the first few pixels of movement and back-and-forth finger jitter.
    val t = ((abs(offset) - .08f) / .84f).coerceIn(0f, 1f)
    if (t == 0f) return HdrTarget(center, from)
    val weight = t * t * (3f - 2f * t)
    return HdrTarget(maxOf(center, adjacent), from + (to - from) * weight, dragging = true)
}
