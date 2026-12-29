package com.punctum.gallery.ui

/** Ink offsets are relative to the baseline, in the 1440-wide caption design. */
internal data class PortraitRow(val baseline: Float, val top: Float, val bottom: Float)

internal data class PortraitColumn(val scale: Float, val baselines: List<Float>)

/**
 * Center the actual ink in the space between the photograph and system navigation.
 * Spend the outer margins first, then take slack from the gaps between rows.
 * Only scale glyphs if even the closely spaced rows cannot fit (e.g. three buttons).
 */
internal fun fitPortraitColumn(rows: List<PortraitRow>, visibleHeight: Float): PortraitColumn {
    if (rows.isEmpty()) return PortraitColumn(1f, emptyList())
    val height = visibleHeight.coerceAtLeast(0f)
    val margin = minOf(16f, height / 24f)
    val room = height - 2 * margin
    val gap = 8f
    val slack = rows.zipWithNext { a, b ->
        (b.baseline + b.top - a.baseline - a.bottom - gap).coerceAtLeast(0f)
    }
    val tight = rows.fold(0f) { h, row -> h + row.bottom - row.top } + gap * rows.lastIndex
    val spare = slack.sum()
    val scale = minOf(1f, room / tight.coerceAtLeast(1f))
    val keep = if (spare > 0f) ((room - tight) / spare).coerceIn(0f, 1f) else 0f
    var y = (height - tight * scale - keep * spare) / 2
    val baselines = rows.mapIndexed { i, row ->
        val baseline = y - row.top * scale
        y = baseline + (row.bottom + gap) * scale
        if (i < slack.size) y += slack[i] * keep
        baseline
    }
    return PortraitColumn(scale, baselines)
}
