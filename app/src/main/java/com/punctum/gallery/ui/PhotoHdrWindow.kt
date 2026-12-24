package com.punctum.gallery.ui

import android.animation.ValueAnimator
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.os.Build
import android.view.Display
import android.view.Window
import androidx.activity.ComponentActivity
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.punctum.gallery.model.Photo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.withContext
import java.util.function.Consumer

internal val LocalPhotoHdr = staticCompositionLocalOf<PhotoHdrPages?> { null }

internal class PhotoHdrPages {
    // Only mounted, decoded photos register here. Never infer HDR from a URI, EXIF
    // flag, thumbnail, prefetch or the presence of an attached motion video.
    val peaks = mutableStateMapOf<String, Float>()
    val amount = Animatable(0f)
    var headroom by mutableFloatStateOf(1f)
    // Compile once per viewer. All draws, including zoom tiles, run on the UI thread.
    val highlights by lazy(LazyThreadSafetyMode.NONE) {
        if (Build.VERSION.SDK_INT >= 34) createHighlightShader() else null
    }
}

internal fun Bitmap.photoHdrPeak(): Float {
    if (Build.VERSION.SDK_INT < 34 || isRecycled || !hasGainmap()) return 1f
    val map = gainmap ?: return 1f
    return photoHeadroom(map.minDisplayRatioForHdrTransition, map.displayRatioForFullHdr)
}

/** One window owner per viewer, not one per pager item. A stopped activity owns no HDR state. */
@Composable
internal fun rememberPhotoHdr(
    pager: PagerState,
    photos: List<Photo>,
    dim: Boolean,
    ready: () -> Boolean,
): PhotoHdrPages? {
    if (Build.VERSION.SDK_INT < 34) return null
    val view = LocalView.current
    val activity = remember(view) { view.context.findActivity() as? ComponentActivity } ?: return null
    val display = view.display ?: return null
    if (!view.isHardwareAccelerated || !display.isHdr) return null
    val pages = remember(pager) { PhotoHdrPages() }
    val target by rememberUpdatedState {
        if (dim || (!ready() && pages.amount.value == 0f)) HdrOff
        else {
            val page = pager.currentPage
            val offset = pager.currentPageOffsetFraction
            fun peak(index: Int) = photos.getOrNull(index)?.let { pages.peaks[it.uri.toString()] }
            val neighbor = if (offset == 0f) null else peak(if (offset > 0f) page + 1 else page - 1)
            visibleHdrTarget(peak(page), neighbor, offset)
        }
    }
    LaunchedEffect(activity, pages, display) {
        activity.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            val output = PhotoHdrOutput(activity.window)
            val amount = pages.amount
            amount.snapTo(0f)
            // The OS can grant much less than requested and can change it at any time.
            val change = Consumer<Display> { pages.headroom = it.hdrSdrRatio }
            val track = display.isHdrSdrRatioAvailable && runCatching {
                display.registerHdrSdrRatioChangedListener(activity.mainExecutor, change)
            }.isSuccess
            try {
                pages.headroom = if (track) display.hdrSdrRatio else 1f
                snapshotFlow { target() }.collectLatest { request ->
                    // A cold page can briefly have only a thumbnail. Keep the existing
                    // surface warm, but never promote the thumbnail to HDR.
                    if (request == null) delay(250)
                    val next = request ?: HdrOff
                    val animate = ValueAnimator.areAnimatorsEnabled()
                    if (next.peak > 1f) {
                        if (animate && !next.dragging && !output.active) delay(48)
                        val boost = track && pages.highlights != null
                        output.show(if (boost) highlightHeadroom(next.peak) else next.peak)
                    }
                    if (next.amount != amount.value) {
                        if (next.dragging || !animate) amount.snapTo(next.amount)
                        else {
                            val duration = if (next.amount < amount.value) 150 else 280
                            amount.animateTo(next.amount, tween(duration, easing = FastOutSlowInEasing))
                        }
                    }
                    if (next.peak == 1f) output.restore()
                }
            } finally {
                output.restore()
                if (track) display.unregisterHdrSdrRatioChangedListener(change)
            }
        }
    }
    return pages
}

@RequiresApi(34)
private class PhotoHdrOutput(private val window: Window) {
    private val previousMode = window.colorMode
    private val previousHeadroom = if (Build.VERSION.SDK_INT >= 35) window.desiredHdrHeadroom else 0f
    var active = false
        private set

    // OS brightness ramps can take seconds if the ratio itself is retargeted every frame.
    fun show(ratio: Float) {
        if (Build.VERSION.SDK_INT >= 35) {
            if (window.desiredHdrHeadroom != ratio) window.desiredHdrHeadroom = ratio
        }
        if (!active) {
            window.colorMode = ActivityInfo.COLOR_MODE_HDR
            active = true
        }
    }

    fun restore() {
        if (!active) return
        window.colorMode = previousMode
        if (Build.VERSION.SDK_INT >= 35) window.desiredHdrHeadroom = previousHeadroom
        active = false
    }
}

// API 34 has no window headroom animation. Blend the base SDR pixels into
// the system-rendered gain map on that release only. Never alter the cached bitmap.
@Composable
internal fun rememberHdrBase(id: String, base: Bitmap?, pages: PhotoHdrPages?): Bitmap? {
    if (pages == null || base == null) return null
    val peak = remember(base) { base.photoHdrPeak() }
    val needsCopy = Build.VERSION.SDK_INT == 34 && peak > 1f
    val sdr = if (needsCopy) key(base) {
        val copy by produceState<Bitmap?>(null) {
            value = withContext(Dispatchers.Default) {
                base.copy(Bitmap.Config.ARGB_8888, false)?.apply {
                    if (Build.VERSION.SDK_INT >= 34) gainmap = null
                    prepareToDraw()
                }
            }
        }
        copy
    } else null
    if (!needsCopy || sdr != null) {
        DisposableEffect(pages, id, base) {
            pages.peaks[id] = peak
            onDispose { pages.peaks.remove(id) }
        }
    }
    return sdr
}
