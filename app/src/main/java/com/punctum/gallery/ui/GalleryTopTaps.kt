package com.punctum.gallery.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** One recognizer for the viewport, even if the two taps land on different rows. */
internal class GalleryTopTaps(private val scope: CoroutineScope) {
    private var pending: Job? = null
    private var single: (() -> Unit)? = null
    private var first: Offset? = null
    private var releasedAt = 0L

    fun dispatch(action: () -> Unit) {
        if (pending == null) action() else single = action
    }

    fun cancel() {
        pending?.cancel()
        pending = null
        single = null
        first = null
    }

    fun start(point: Offset, time: Long, timeout: Long, radius: Float): Boolean {
        val second = first?.let {
            time - releasedAt in 0L..timeout && (point - it).getDistanceSquared() <= radius * radius
        } == true
        // Also drop a tentative single tap when a drag or long press starts.
        cancel()
        return second
    }

    fun waitForSecond(point: Offset, time: Long, timeout: Long) {
        first = point
        releasedAt = time
        pending = scope.launch {
            delay(timeout)
            val action = single
            single = null
            pending = null
            first = null
            action?.invoke()
        }
    }
}

internal suspend fun PointerInputScope.observeGalleryTopTaps(
    taps: GalleryTopTaps,
    radius: Float,
    canReturn: () -> Boolean,
    returnToTop: () -> Unit,
) {
    val edge = 52.dp.toPx()
    val timeout = viewConfiguration.doubleTapTimeoutMillis
    val slop = viewConfiguration.touchSlop
    try {
        awaitEachGesture {
            // Observe before the photo recognizer. Only the second release is consumed.
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val second = taps.start(down.position, down.uptimeMillis, timeout, radius)
            if (!canReturn() || down.position.y !in 0f..edge || down.isConsumed) return@awaitEachGesture
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.singleOrNull() ?: break
                if (change.id != down.id || change.isConsumed ||
                    (change.position - down.position).getDistanceSquared() > slop * slop ||
                    change.uptimeMillis - down.uptimeMillis >= 200L) break
                if (!change.pressed) {
                    if (second) {
                        change.consume()
                        returnToTop()
                    } else {
                        taps.waitForSecond(down.position, change.uptimeMillis, timeout)
                    }
                    break
                }
            }
        }
    } finally {
        taps.cancel()
    }
}
