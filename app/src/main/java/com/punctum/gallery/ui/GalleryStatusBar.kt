package com.punctum.gallery.ui

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

internal fun showGalleryStatusBar(detailActive: Boolean, firstItem: Int, offset: Int): Boolean =
    !detailActive && firstItem == 0 && offset == 0

/** The list stays mounted underneath detail, including while it positions the return row. */
@Composable
internal fun GalleryStatusBar(listState: LazyListState, detailActive: Boolean) {
    val visible by remember(listState, detailActive) {
        derivedStateOf {
            showGalleryStatusBar(detailActive, listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset)
        }
    }
    if (visible) return

    // A scrolled list and its detail page share one uninterrupted hide request.
    val view = LocalView.current
    DisposableEffect(view) {
        val window = view.context.findActivity()?.window ?: return@DisposableEffect onDispose {}
        val controller = WindowCompat.getInsetsController(window, view)
        val previousBehavior = controller.systemBarsBehavior
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.statusBars())
        onDispose {
            controller.systemBarsBehavior = previousBehavior
            controller.show(WindowInsetsCompat.Type.statusBars())
        }
    }
}
