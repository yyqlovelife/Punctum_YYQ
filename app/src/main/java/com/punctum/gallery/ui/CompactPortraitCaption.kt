package com.punctum.gallery.ui

import android.graphics.Paint
import android.graphics.Rect
import android.text.TextPaint
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.punctum.gallery.R
import com.punctum.gallery.model.Photo

private const val BODY = 41.5f
private const val LEFT_WIDTH = 622f

@Composable
internal fun CompactPortraitCaption(photo: Photo, number: Int, location: String?, modifier: Modifier) {
    val resources = LocalContext.current.resources
    val regular = remember(resources) { resources.getFont(R.font.newsreader_regular) }
    val semibold = remember(resources) { resources.getFont(R.font.newsreader_semibold) }
    val title = "No.$number"
    val camera = photo.device?.trim()?.takeIf { it.isNotEmpty() }
    val date = photo.dateTaken?.takeIf { it.isNotBlank() }
    val fields = photo.detailFields()

    val description = (listOfNotNull(title, location, date, camera) +
        fields.map { (key, value) -> "$key $value" }).joinToString("\n")
    Spacer(modifier.semantics { contentDescription = description }.drawWithCache {
        // Baselines and ink edges in the approved 1440 x 2560 layout.
        val scale = size.width / 1440f
        fun paint(color: Int, heading: Boolean = false, tracked: Boolean = false) =
            TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
                typeface = if (heading) semibold else regular
                textSize = if (heading) 83.5f else BODY
                this.color = color
                if (tracked) letterSpacing = 0.7f / BODY
            }
        val heading = paint(0xffede8dd.toInt(), heading = true)
        val caption = paint(0xffd7d1c6.toInt())
        val label = paint(0xffbeb9ad.toInt(), tracked = true)
        val value = paint(0xffede8dd.toInt(), tracked = true)
        val lines = mutableListOf<String>()
        var line = ""
        for (part in location.orEmpty().split(" · ").filter { it.isNotBlank() }) {
            val next = if (line.isEmpty()) part else "$line · $part"
            if (line.isNotEmpty() && caption.measureText(next) > LEFT_WIDTH) {
                lines += line
                line = part
            } else line = next
        }
        if (line.isNotEmpty()) lines += line
        if (date != null) lines += date
        if (camera != null) lines += camera

        // Keep sparse captions compact. With all six fields the two columns
        // share their top and bottom ink edges, unless the address wraps.
        val count = fields.size
        val extra = (lines.size - 1).coerceIn(0, 5)
        val minHeight = intArrayOf(150, 228, 304, 359, 416, 466)[extra]
        val maxHeight = intArrayOf(210, 276, 340, 380, 416, 466)[extra]
        val leftHeight = intArrayOf(0, 0, 150, 176, 228, 275, 329)[count].coerceIn(minHeight, maxHeight)
        val rightHeight = when (count) {
            0, 1 -> 30
            6 -> 329
            else -> leftHeight.coerceIn(30 + (count - 1) * 60, 30 + (count - 1) * if (count == 2) 120 else 83)
        }
        val center = 309f
        val top = center - leftHeight / 2
        val bottom = top + leftHeight - 1
        val bounds = Rect()
        heading.getTextBounds(title, 0, title.length, bounds)
        val titleBase = top - bounds.top
        val rows = fields.map { (key, text) ->
            label.getTextBounds(key, 0, key.length, bounds)
            val start = 836f - bounds.left
            val room = 1337f - 836f - bounds.width() - 32f
            val fit = (room / value.measureText(text)).coerceAtMost(1f)
            value.getTextBounds(text, 0, text.length, bounds)
            Triple(start, 1337f - bounds.right * fit, fit)
        }
        val leftStep = ((leftHeight - 115f) / (lines.size - 1).coerceAtLeast(1)).coerceAtMost(55f)
        val leftBases = lines.indices.map { i ->
            val fromEnd = lines.lastIndex - i
            when {
                fromEnd == 0 -> {
                    caption.getTextBounds(lines[i], 0, lines[i].length, bounds)
                    bottom + 1 - bounds.bottom
                }
                fromEnd == 1 && camera != null -> bottom - 66f
                else -> bottom - (if (camera == null) 65f else 131f) -
                    (fromEnd - if (camera == null) 1 else 2) * leftStep
            }
        }
        val leftFits = lines.map { (LEFT_WIDTH / caption.measureText(it)).coerceAtMost(1f) }
        val firstBase = center - rightHeight / 2 + 29f
        val step = (rightHeight - 30f) / (count - 1).coerceAtLeast(1)
        onDrawBehind {
            val canvas = drawContext.canvas.nativeCanvas
            canvas.save()
            canvas.scale(scale, scale)
            canvas.drawText(title, 100f, titleBase, heading)
            lines.forEachIndexed { i, text ->
                caption.textScaleX = leftFits[i]
                canvas.drawText(text, 102f, leftBases[i], caption)
            }
            fields.forEachIndexed { i, (key, text) ->
                val (start, end, fit) = rows[i]
                val y = firstBase + i * step
                canvas.drawText(key, start, y, label)
                value.textScaleX = fit
                canvas.drawText(text, end, y, value)
            }
            canvas.restore()
        }
    })
}
