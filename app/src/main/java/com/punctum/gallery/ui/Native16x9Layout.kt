package com.punctum.gallery.ui

import android.os.Build
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp

// Screen shape and window shape are separate: a long display can host a 9:16 window.
internal fun native16x9Portrait(panelW: Int, panelH: Int, windowW: Int, windowH: Int): Boolean {
    val short = minOf(panelW, panelH)
    val long = maxOf(panelW, panelH)
    return short > 0 && short * 16L == long * 9L &&
        windowW > 0 && windowW * 16L == windowH * 9L
}

@Suppress("DEPRECATION")
@Composable
internal fun useNative16x9Layout(): Boolean {
    val context = LocalContext.current
    val view = LocalView.current
    val config = LocalConfiguration.current
    val display = view.display ?: return false
    return remember(display, config, context) {
        val mode = display.mode
        if (context.findActivity()?.isInMultiWindowMode == true) return@remember false
        val window = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            context.getSystemService(WindowManager::class.java).currentWindowMetrics.bounds
        } else {
            val size = android.graphics.Point()
            display.getRealSize(size)
            android.graphics.Rect(0, 0, size.x, size.y)
        }
        native16x9Portrait(mode.physicalWidth, mode.physicalHeight, window.width(), window.height())
    }
}

internal val CompactPostcardFooterHeight = 56.dp

// The original Nobel calibration is 165 px after the first roll, then 166 px at 3x.
internal fun filmAlbumGap(compactHome: Boolean, index: Int) = when {
    compactHome -> 20.dp
    index == 0 -> 55.dp
    else -> (166f / 3f).dp
}
