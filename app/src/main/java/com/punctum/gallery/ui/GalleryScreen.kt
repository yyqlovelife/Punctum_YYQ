package com.punctum.gallery.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.request.ImageRequest
import com.punctum.gallery.data.PhotoStill
import com.punctum.gallery.model.Gallery
import com.punctum.gallery.model.GalleryOverview
import com.punctum.gallery.model.Photo
import com.punctum.gallery.ui.theme.Bone
import com.punctum.gallery.ui.theme.Gold
import com.punctum.gallery.ui.theme.Muted
import com.punctum.gallery.ui.theme.Surface1
import com.punctum.gallery.ui.theme.galleryTitleFont
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.FlowPreview

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
private val LIST_IMAGE_DISPATCHER = kotlinx.coroutines.Dispatchers.IO.limitedParallelism(2)

@Composable
@OptIn(FlowPreview::class)
internal fun GalleryScreen(
    gallery: Gallery,
    photos: List<Photo>,
    overview: GalleryOverview?,
    loading: Boolean,
    sorting: Boolean,
    listState: LazyListState,
    onOpenSwitcher: () -> Unit,
    onReturnToTop: () -> Unit,
    onRename: (Gallery) -> Unit,
    onToggleSort: () -> Unit,
    onSelectPhoto: (Int) -> Unit,
    onDeletePhoto: (Photo) -> Unit,
    onWarmThumbnails: (Int, Int) -> Unit,
    onPauseThumbnails: () -> Unit,
    onContentReady: () -> Unit,
    onWarmDetailImages: (Int, Int) -> Unit = { _, _ -> },
    onPauseDetailImages: () -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val radius = remember(context) { android.view.ViewConfiguration.get(context).scaledDoubleTapSlop.toFloat() }
    val topTaps = remember(gallery.uri, listState) { GalleryTopTaps(scope) }
    val latestReturn by rememberUpdatedState(onReturnToTop)
    val latestSelect by rememberUpdatedState(onSelectPhoto)
    val busy by rememberUpdatedState(loading || sorting)
    fun returnToTop() {
        if (busy) return
        latestReturn()
        scope.launch {
            if (android.animation.ValueAnimator.areAnimatorsEnabled()) listState.animateScrollToItem(0)
            else listState.scrollToItem(0)
        }
    }
    val sortFade = remember(gallery.uri) { Animatable(1f) }
    var previousSort by remember(gallery.uri) { mutableStateOf(gallery.sortOrder) }
    LaunchedEffect(gallery.sortOrder) {
        if (previousSort != gallery.sortOrder) {
            previousSort = gallery.sortOrder
            sortFade.snapTo(0.55f)
            listState.scrollToItem(0)
            sortFade.animateTo(1f, tween(160))
        }
    }
    val firstRowUris = photos.take(2).map { it.uri.toString() }.toSet()
    val firstRowKey = firstRowUris.joinToString("|")
    var readyFirstRowUris by remember(gallery.uri, firstRowKey) { mutableStateOf(emptySet<String>()) }

    LaunchedEffect(gallery.uri, loading, photos.isEmpty()) {
        if (!loading && photos.isEmpty()) onContentReady()
    }

    val latestPhotos by rememberUpdatedState(photos)
    LaunchedEffect(gallery.uri, listState) {
        if (PhotoStill.SINGLE_PASS_LIST) {
            // Coil owns visible loading; avoid decoding/compressing the same originals a second time.
            onPauseThumbnails()
            return@LaunchedEffect
        }
        try {
            snapshotFlow {
                if (listState.isScrollInProgress) null
                else listState.layoutInfo.visibleItemsInfo.map { it.index } to latestPhotos.size
            }.distinctUntilChanged().collectLatest { viewport ->
                val visible = viewport?.first
                onPauseThumbnails()
                if (!visible.isNullOrEmpty() && latestPhotos.isNotEmpty()) {
                    // Path-only updates must not restart the worker or its settle delay.
                    delay(80)
                    val firstRow = ((visible.minOrNull() ?: 1) - 1).coerceAtLeast(0)
                    val lastRow = ((visible.maxOrNull() ?: 1) - 1).coerceAtLeast(0)
                    onWarmThumbnails(firstRow * 2, (lastRow * 2 + 1).coerceAtMost(latestPhotos.lastIndex))
                }
            }
        } finally {
            onPauseThumbnails()
        }
    }

    // Detail warming is separate from the thumbnail worker; a moving list owns disk/CPU priority.
    LaunchedEffect(gallery.uri, listState) {
        try {
            snapshotFlow {
                if (listState.isScrollInProgress) null
                else listState.layoutInfo.visibleItemsInfo.map { it.index } to latestPhotos.size
            }.distinctUntilChanged().collectLatest { viewport ->
                onPauseDetailImages()
                val rows = viewport?.first.orEmpty().filter { it > 0 }
                if (rows.isNotEmpty() && latestPhotos.isNotEmpty()) {
                    delay(120)
                    onWarmDetailImages((rows.min() - 1) * 2,
                        ((rows.max() - 1) * 2 + 1).coerceAtMost(latestPhotos.lastIndex))
                }
            }
        } finally { onPauseDetailImages() }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().pointerInput(topTaps, radius, gallery.sortOrder, loading, sorting) {
            observeGalleryTopTaps(topTaps, radius, { !busy && listState.canScrollBackward }, ::returnToTop)
        },
    ) {
        item(key = "header") {
            GalleryHeader(
                gallery = gallery,
                count = overview?.count ?: photos.size,
                timeSpan = overview?.timeSpan.orEmpty(),
                onOpenSwitcher = { topTaps.dispatch(onOpenSwitcher) },
                onRename = { topTaps.dispatch { onRename(gallery) } },
                sortingEnabled = !loading && !sorting,
                onToggleSort = { topTaps.dispatch(onToggleSort) },
                onDoubleTapTop = ::returnToTop,
            )
        }

        when {
            loading -> item(key = "loading") {
                Box(
                    Modifier.fillMaxWidth().padding(vertical = 80.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = Gold, strokeWidth = 1.dp)
                }
            }

            photos.isEmpty() -> item(key = "empty") {
                Box(
                    Modifier.fillMaxWidth().padding(vertical = 80.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        if (gallery.isSystemFavorites) "还没有收藏的照片" else "这个文件夹里还没有照片",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Muted,
                    )
                }
            }

            else -> items(
                count = (photos.size + 1) / 2,
                // 刷新前几张完整元数据时，照片的行组合可能发生变化。
                // 行按位置保持稳定，单元格继续按 URI 隔离，避免旧行与新行短暂重叠。
                key = { rowIndex -> "photo-row-$rowIndex" },
            ) { rowIndex ->
                val rowStartIndex = rowIndex * 2
                val row = photos.subList(
                    fromIndex = rowStartIndex,
                    toIndex = (rowStartIndex + 2).coerceAtMost(photos.size),
                )
                OriginalRatioRow(
                    row = row,
                    rowStartIndex = rowStartIndex,
                    onSelectPhoto = { index ->
                        val tapped = photos.getOrNull(index)?.uri
                        topTaps.dispatch {
                            if (!busy && tapped != null && latestPhotos.getOrNull(index)?.uri == tapped) {
                                latestSelect(index)
                            }
                        }
                    },
                    onDeletePhoto = { if (!sorting) onDeletePhoto(it) },
                    modifier = Modifier.graphicsLayer { alpha = sortFade.value },
                    onPhotoReady = { photo ->
                        val uriKey = photo.uri.toString()
                        if (uriKey in firstRowUris && uriKey !in readyFirstRowUris) {
                            val updated = readyFirstRowUris + uriKey
                            readyFirstRowUris = updated
                            if (updated.containsAll(firstRowUris)) onContentReady()
                        }
                    },
                )
            }
        }

        item(key = "footer") {
            Spacer(Modifier.navigationBarsPadding().height(24.dp))
        }
    }
}

@Composable
private fun OriginalRatioRow(
    row: List<Photo>,
    rowStartIndex: Int,
    onSelectPhoto: (Int) -> Unit,
    onDeletePhoto: (Photo) -> Unit,
    onPhotoReady: (Photo) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val hapticFeedback = LocalHapticFeedback.current
    Row(modifier = modifier.fillMaxWidth()) {
        row.forEachIndexed { offset, photo ->
            key(photo.uri) {
            val aspect = photo.aspectRatio.coerceIn(0.45f, 2.4f)
            val deleteProgress = remember(photo.uri) { Animatable(0f) }
            var showDeleteProgress by remember(photo.uri) { mutableStateOf(false) }
            // Device QA can replay preview-to-HQ transitions without deleting any caches.
            var replayPreview by remember(photo.uri) {
                mutableStateOf(android.util.Log.isLoggable("PunctumPreviewQA", android.util.Log.DEBUG))
            }
            LaunchedEffect(photo.uri) {
                if (replayPreview) { delay(2200); replayPreview = false }
            }
            val requestPhoto = if (replayPreview) photo.copy(thumbnailPath = null) else photo
            val imageModel = remember(
                photo.uri,
                photo.width,
                photo.height,
                replayPreview,
                if (PhotoStill.SINGLE_PASS_LIST) null else photo.thumbnailPath,
                photo.modifiedMillis,
                photo.stillImageByteCount,
            ) {
                val systemThumbnailKey =
                    "gallery-system-thumb-fit-v3:${photo.uri}:${photo.modifiedMillis}"
                val highQualityThumbnailKey = requestPhoto.thumbnailPath?.let { path ->
                    "gallery-hq-thumb-fit-v1:${photo.uri}:$path"
                }
                val requestKey = if (PhotoStill.SINGLE_PASS_LIST) {
                    "gallery-final-thumb-fit-v2:${photo.uri}:${photo.modifiedMillis}"
                } else highQualityThumbnailKey ?: systemThumbnailKey
                ImageRequest.Builder(context)
                    .data(PhotoStill.forList(requestPhoto))
                    .memoryCacheKey(requestKey)
                    .diskCacheKey(requestKey)
                    .apply {
                        if (PhotoStill.SINGLE_PASS_LIST) {
                            fetcherDispatcher(LIST_IMAGE_DISPATCHER)
                            decoderDispatcher(LIST_IMAGE_DISPATCHER)
                        } else placeholderMemoryCacheKey(systemThumbnailKey)
                    }
                    // AsyncImage resolves the actual measured cell size in physical pixels.
                    // Keep the 1400px disk thumbnail; only decode to the display's needs.
                    .crossfade(false)
                    .build()
            }
            Box(
                modifier = Modifier
                    .weight(aspect)
                    .aspectRatio(aspect)
                    .background(Surface1)
                    .pointerInput(photo.uri, rowStartIndex, offset) {
                        detectTapGestures(
                            onPress = {
                                coroutineScope {
                                    var pressed = true
                                    var deleteStarted = false
                                    val deleteJob = launch {
                                        delay(200)
                                        if (!pressed) return@launch

                                        deleteStarted = true
                                        showDeleteProgress = true
                                        deleteProgress.snapTo(0f)
                                        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                        deleteProgress.animateTo(
                                            targetValue = 1f,
                                            animationSpec = tween(
                                                durationMillis = 500,
                                                easing = LinearEasing,
                                            ),
                                        )
                                        if (pressed) {
                                            showDeleteProgress = false
                                            hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onDeletePhoto(photo)
                                        }
                                    }

                                    try {
                                        val released = tryAwaitRelease()
                                        pressed = false
                                        deleteJob.cancel()
                                        if (!deleteStarted && released) {
                                            onSelectPhoto(rowStartIndex + offset)
                                        }
                                    } finally {
                                        pressed = false
                                        deleteJob.cancel()
                                        showDeleteProgress = false
                                    }
                                }
                            },
                        )
                    },
            ) {
                PunctumImage(
                    model = imageModel,
                    contentDescription = photo.name,
                    contentScale = ContentScale.Crop,
                    animateOnLoad = false,
                    onSuccess = { onPhotoReady(photo) },
                    onError = { onPhotoReady(photo) },
                    onImageSize = { width, height ->
                        val tag = "PunctumThumb"
                        if (android.util.Log.isLoggable(tag, android.util.Log.DEBUG)) {
                            android.util.Log.d(tag, "geometry id=${photo.uri.hashCode()} stage=${if (imageModel.data is java.io.File) "hq" else "preview"} image=${width}x$height photo=${photo.width}x${photo.height}")
                        }
                    },
                    modifier = Modifier.sharedPhotoMotion(photo.uri.toString(), detail = false).fillMaxSize(),
                )
                if (showDeleteProgress) {
                    Box(modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)) {
                        DeleteProgressBadge(progress = deleteProgress.value)
                    }
                }
            }
            }
        }
        if (row.size == 1) {
            Spacer(Modifier.weight(row.first().aspectRatio.coerceIn(0.45f, 2.4f)))
        }
    }
}

@Composable
internal fun DeleteProgressBadge(
    progress: Float,
    size: Dp = 34.dp,
) {
    val deleteRed = Color(0xFFE63B42)
    Box(
        modifier = Modifier
            .size(size)
            .background(
                color = Color.Black.copy(alpha = 0.72f),
                shape = androidx.compose.foundation.shape.CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize().padding(2.dp)) {
            val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            drawArc(
                color = Color.White.copy(alpha = 0.28f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = stroke,
            )
            drawArc(
                color = deleteRed,
                startAngle = -90f,
                sweepAngle = 360f * progress.coerceIn(0f, 1f),
                useCenter = false,
                style = stroke,
            )
        }
        Icon(
            imageVector = Icons.Outlined.DeleteOutline,
            contentDescription = "按住删除",
            tint = Color.White,
            modifier = Modifier.size(17.dp),
        )
    }
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun GalleryHeader(
    gallery: Gallery,
    count: Int,
    timeSpan: String,
    onOpenSwitcher: () -> Unit,
    onRename: () -> Unit,
    sortingEnabled: Boolean,
    onToggleSort: () -> Unit,
    onDoubleTapTop: () -> Unit,
) {
    val density = LocalDensity.current
    // Some devices report a changing hidden-bar inset. Keep the landing geometry
    // unchanged for the whole gallery visit, including the shared-image return.
    val statusBars = WindowInsets.statusBarsIgnoringVisibility
    val statusBarTop = remember(gallery.uri) {
        with(density) { statusBars.getTop(density).toDp() }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                detectTapGestures(onDoubleTap = { onDoubleTapTop() })
            }
            // Keep the header and shared photo anchors fixed as the status bar hides and returns.
            .padding(top = statusBarTop)
            .padding(start = 24.dp, end = 12.dp, top = 18.dp, bottom = 16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                modifier = Modifier
                    .punctumPressable(
                        activateImmediatelyOnRelease = true,
                        onClick = onOpenSwitcher,
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "返回",
                    tint = Muted,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text("Your Punctums", style = MaterialTheme.typography.labelSmall, color = Muted)
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onRename) {
                Icon(Icons.Outlined.Edit, contentDescription = "重命名", tint = Muted)
            }

        }

        Spacer(Modifier.height(14.dp))
        Text(
            gallery.displayName,
            style = MaterialTheme.typography.displayMedium.copy(fontFamily = galleryTitleFont(gallery.displayName)),
            color = Bone,
        )
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth().padding(end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (timeSpan.isNotBlank()) {
                Text(
                    timeSpan,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Muted,
                    modifier = Modifier.alignByBaseline(),
                )
            }

        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth().padding(end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "关于 $count 幅作品的故事",
                modifier = Modifier.alignByBaseline(),
                style = MaterialTheme.typography.bodyMedium,
                color = Muted,
            )
            Spacer(Modifier.weight(1f))
            Text(
                "排序 · ${gallery.sortOrder.label}",
                style = MaterialTheme.typography.labelSmall,
                color = Gold.copy(alpha = 0.8f),
                modifier = Modifier
                    .alignByBaseline()
                    .semantics {
                        contentDescription = "照片排序"
                        stateDescription = "按${gallery.sortOrder.label}时间排序，最新在前"
                    }
                    .punctumPressable(
                        enabled = sortingEnabled,
                        activateImmediatelyOnRelease = true,
                        onClick = onToggleSort,
                    ),
            )
        }
        Spacer(Modifier.height(16.dp))
        HairlineDivider(Modifier.padding(end = 12.dp))
    }
}
