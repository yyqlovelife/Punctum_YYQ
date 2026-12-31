package com.punctum.gallery.ui

import android.animation.ValueAnimator
import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.HapticFeedbackConstants
import android.view.Surface
import android.view.TextureView
import android.view.View
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.sp
import com.punctum.gallery.CompletedPhotoMove
import com.punctum.gallery.data.PhotoRepository
import com.punctum.gallery.data.MotionPhotoService
import com.punctum.gallery.data.PhotoStill
import com.punctum.gallery.model.Photo
import com.punctum.gallery.model.PhotoZoomState
import com.punctum.gallery.model.SystemAlbum
import com.punctum.gallery.ui.theme.Bone
import com.punctum.gallery.ui.theme.DetailSerif
import com.punctum.gallery.ui.theme.Gold
import com.punctum.gallery.ui.theme.Ink
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import coil.request.ImageRequest
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// Single rollback switch for the new photo-only gesture.
private const val PHOTO_PINCH_ENABLED = true

// Use zero RGB for both the on-screen page and the exported caption.
// The app-wide Ink color is slightly gray, especially in an HDR window.
internal val DetailBackground = Color.Black

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DetailScreen(
    returningToList: Boolean,
    photos: List<Photo>,
    startIndex: Int,
    currentAlbumKey: String?,
    availableSystemAlbums: List<SystemAlbum>?,
    completedMove: CompletedPhotoMove?,
    moveError: String?,
    onDelete: (Photo) -> Unit,
    onClose: () -> Unit,
    onPhotoViewed: (Photo) -> Unit,
    onWarmImages: (Int) -> Unit,
    onRequestSystemAlbums: () -> Unit,
    onMovePhoto: (Photo, SystemAlbum) -> Unit,
    onAcknowledgeMove: () -> Unit,
    onClearMoveError: () -> Unit,
) {
    if (photos.isEmpty()) return
    val context = LocalContext.current
    val hostView = LocalView.current
    val scope = rememberCoroutineScope()
    var photoPinching by remember { mutableStateOf(false) }
    val pinchLocked = rememberUpdatedState(photoPinching)
    var controlsVisible by remember { mutableStateOf(false) }
    var showMovePicker by remember { mutableStateOf(false) }
    var centerToast by remember { mutableStateOf<String?>(null) }
    var saveJob by remember { mutableStateOf<Job?>(null) }
    val savingPhoto = saveJob != null
    val saveProgress = remember { mutableFloatStateOf(0f) }
    BackHandler(enabled = savingPhoto) { saveJob?.cancel() }
    var deleteToastVisible by remember { mutableStateOf(false) }
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val screenWidthPx = with(density) { configuration.screenWidthDp.dp.toPx() }
    val screenHeightPx = with(density) { configuration.screenHeightDp.dp.toPx() }
    val deleteThreshold = with(density) { 140.dp.toPx() }
    var detailRootHeightPx by remember(screenHeightPx) { mutableStateOf(screenHeightPx) }
    var deleteTargetCenterYPx by remember { mutableStateOf<Float?>(null) }
    var deleteDragProgress by remember { mutableStateOf(0f) }
    var deleteCommitProgress by remember { mutableStateOf(0f) }
    var committedDragProgress by remember { mutableStateOf(0f) }
    var deleteTransitionLocked by remember { mutableStateOf(false) }
    var pendingDeletedUris by remember { mutableStateOf<Set<String>>(emptySet()) }
    val visiblePhotos = remember(photos, pendingDeletedUris) {
        if (pendingDeletedUris.isEmpty()) photos else photos.filterNot { it.uri.toString() in pendingDeletedUris }
    }
    val deleteLocked = rememberUpdatedState(deleteTransitionLocked)
    val displayedDetailUris = remember { mutableSetOf<String>() }
    val deleteVisible = deleteDragProgress > 0f || deleteCommitProgress > 0f
    val armed = deleteTransitionLocked || deleteDragProgress >= DELETE_ARM_PROGRESS

    if (visiblePhotos.isEmpty()) {
        LaunchedEffect(Unit) { onClose() }
        Box(Modifier.fillMaxSize().background(DetailBackground))
        return
    }

    val pagerState = rememberPagerState(
        initialPage = startIndex.coerceIn(0, visiblePhotos.size - 1),
    ) { visiblePhotos.size }
    val currentPage = pagerState.currentPage.coerceAtMost(visiblePhotos.lastIndex)
    val currentPhoto = visiblePhotos.getOrNull(currentPage)
    var printPage by remember(currentPhoto?.uri, currentPage) { mutableStateOf<DetailPage?>(null) }
    var pendingPrint by remember(currentPhoto?.uri, currentPage) { mutableStateOf<DetailPage?>(null) }
    val deleteReplacementIndex = when {
        currentPage < visiblePhotos.lastIndex -> currentPage + 1
        currentPage > 0 -> currentPage - 1
        else -> null
    }
    val nextDeletePhoto = deleteReplacementIndex?.let(visiblePhotos::getOrNull)
    var activeDeletePhoto by remember { mutableStateOf<Photo?>(null) }
    var settlingPhoto by remember { mutableStateOf<Photo?>(null) }
    var livePlaybackActive by remember { mutableStateOf(false) }
    var moveSlide by remember { mutableStateOf(0f) }
    var movingFrom by remember { mutableStateOf<Photo?>(null) }
    var movingTo by remember { mutableStateOf<Photo?>(null) }
    val livePlayback by rememberUpdatedState(livePlaybackActive)
    val showCenterMessage: (String) -> Unit = { message ->
        centerToast = message
        scope.launch {
            delay(2400)
            if (centerToast == message) centerToast = null
        }
    }

    LaunchedEffect(pagerState, visiblePhotos) {
        visiblePhotos.getOrNull(pagerState.currentPage)?.let { photo ->
            photos.indexOfFirst { it.uri == photo.uri }
                .takeIf { it >= 0 }
                ?.let(onWarmImages)
        }
        snapshotFlow { pagerState.currentPage }.collect { page ->
            visiblePhotos.getOrNull(page)?.let { photo ->
                photos.indexOfFirst { it.uri == photo.uri }
                    .takeIf { it >= 0 }
                    ?.let(onWarmImages)
            }
        }
    }

    androidx.compose.runtime.SideEffect {
        if (!deleteTransitionLocked) currentPhoto?.let(onPhotoViewed)
    }

    LaunchedEffect(pagerState.currentPage) {
        livePlaybackActive = false
    }

    LaunchedEffect(completedMove) {
        val move = completedMove ?: return@LaunchedEffect
        showMovePicker = false
        movingFrom = move.photo
        movingTo = move.nextPhoto
        try {
            if (move.nextPhoto != null) {
                val anim = Animatable(0f)
                anim.animateTo(1f, tween(durationMillis = 300, easing = FastOutSlowInEasing)) {
                    moveSlide = value
                }
            }
            val closingAfterMove = move.nextPhoto == null
            val destinationName = move.destination.displayName
            onAcknowledgeMove()
            if (!closingAfterMove) {
                showCenterMessage("该项目已移动到 $destinationName")
            }
        } finally {
            moveSlide = 0f
            movingFrom = null
            movingTo = null
        }
    }

    LaunchedEffect(moveError) {
        val message = moveError ?: return@LaunchedEffect
        showCenterMessage(message)
        onClearMoveError()
    }

    LaunchedEffect(Unit) {
        val prefs = context.getSharedPreferences("punctum_tutorial", Context.MODE_PRIVATE)
        if (prefs.getInt("quick_page_toast_count", 0) < 2) {
            delay(500)
            centerToast = "单击屏幕左/右边缘，支持快速切换前/后图片"
            prefs.edit().putInt("quick_page_toast_count", prefs.getInt("quick_page_toast_count", 0) + 1).apply()
            delay(4000)
            centerToast = null
        }
        if (prefs.getInt("swipe_delete_toast_count", 0) < 2) {
            delay(1000)
            centerToast = "上滑页面，支持快速删除图片"
            prefs.edit().putInt("swipe_delete_toast_count", prefs.getInt("swipe_delete_toast_count", 0) + 1).apply()
            delay(4000)
            centerToast = null
        }
    }

    LaunchedEffect(armed) {
        if (armed) {
            val prefs = context.getSharedPreferences("punctum_tutorial", Context.MODE_PRIVATE)
            val count = prefs.getInt("delete_red_toast_count", 0)
            deleteToastVisible = count < 2
            if (count < 2) {
                prefs.edit().putInt("delete_red_toast_count", count + 1).apply()
            }
        } else {
            deleteToastVisible = false
        }
    }

    val flight = LocalSharedPhotoMotion.current?.flight
    val hdr = rememberPhotoHdr(
        pagerState, visiblePhotos,
        dim = returningToList || livePlaybackActive || showMovePicker || pendingPrint != null ||
            deleteVisible || completedMove != null,
    ) { flight == null }
    val returningFlight = flight
        ?.takeIf { it.unifiedContent && it.detailAnchor != null }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                val opacity = returningFlight?.let { 1f - it.progress.value } ?: 1f
                drawRect(DetailBackground.copy(alpha = opacity))
            }
            .onSizeChanged { detailRootHeightPx = it.height.toFloat() }
            .pointerInput(visiblePhotos, pagerState.currentPage, savingPhoto) {
                if (savingPhoto) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (deleteLocked.value || pinchLocked.value) return@awaitEachGesture
                    var total = Offset.Zero
                    var deletingGesture = false
                    var multiTouchGesture = false
                    deleteDragProgress = 0f
                    deleteCommitProgress = 0f
                    committedDragProgress = 0f
                    activeDeletePhoto = null

                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (PHOTO_PINCH_ENABLED && (event.changes.count { it.pressed } > 1 || pinchLocked.value)) {
                            multiTouchGesture = true
                            deletingGesture = false
                            deleteDragProgress = 0f
                            activeDeletePhoto = null
                        }
                        if (multiTouchGesture) {
                            if (event.changes.none { it.pressed }) break
                            continue
                        }
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (livePlayback) {
                            if (!change.pressed) break
                            continue
                        }
                        if (!change.pressed) {
                            if (deletingGesture) {
                                val currentPage = pagerState.currentPage
                                val targetPhoto = visiblePhotos.getOrNull(currentPage)
                                val currentProgress = deleteDragProgress
                                scope.launch {
                                    if (currentProgress >= DELETE_ARM_PROGRESS) {
                                        deleteTransitionLocked = true
                                        committedDragProgress = currentProgress
                                        deleteCommitProgress = 0f
                                        activeDeletePhoto = targetPhoto
                                        nextDeletePhoto?.let {
                                            displayedDetailUris.add(it.uri.toString())
                                        }
                                        val anim = Animatable(0f)
                                        anim.animateTo(
                                            targetValue = 1f,
                                            animationSpec = tween(
                                                durationMillis = DELETE_COMMIT_DURATION_MS,
                                                easing = LinearEasing,
                                            ),
                                        ) {
                                            deleteCommitProgress = value
                                        }
                                        settlingPhoto = nextDeletePhoto
                                        targetPhoto?.let { photo ->
                                            pendingDeletedUris = pendingDeletedUris + photo.uri.toString()
                                            onDelete(photo)
                                            hostView.performDeleteHaptic()
                                        }
                                        delay(DELETE_SETTLE_DURATION_MS)
                                        deleteDragProgress = 0f
                                        deleteCommitProgress = 0f
                                        committedDragProgress = 0f
                                        activeDeletePhoto = null
                                        deleteTransitionLocked = false
                                        delay(220)
                                        settlingPhoto = null
                                    } else {
                                        val anim = Animatable(currentProgress)
                                        anim.animateTo(0f, tween(durationMillis = 235)) {
                                            deleteDragProgress = value
                                        }
                                        activeDeletePhoto = null
                                    }
                                }
                            }
                            break
                        }

                        val delta = change.positionChange()
                        total += delta
                        val upwardDistance = (-total.y).coerceAtLeast(0f)

                        if (!deletingGesture) {
                            val verticalIntent = abs(total.y) > 8f && abs(total.y) > abs(total.x) * 1.2f
                            deletingGesture = total.y < 0f && verticalIntent
                        }

                        if (deletingGesture) {
                            if (activeDeletePhoto == null) {
                                activeDeletePhoto = visiblePhotos.getOrNull(pagerState.currentPage)
                            }
                            deleteDragProgress = mapDeleteDragProgress(upwardDistance / deleteThreshold)
                            change.consume()
                        }
                    }
                }
            },
    ) {
        if (deleteVisible && nextDeletePhoto != null) {
            val reveal = deleteBackgroundReveal(
                dragProgress = deleteDragProgress,
                commitProgress = deleteCommitProgress,
                committedDragProgress = committedDragProgress,
            )
            Box(Modifier.fillMaxSize()) {
                ImmersivePhoto(
                    photo = nextDeletePhoto,
                    displayNumber = min(
                        deleteReplacementIndex ?: pagerState.currentPage,
                        pagerState.currentPage,
                    ) + 1,
                    onTapLeft = {},
                    onTapRight = {},
                    onToggleControls = {},
                    animateImage = false,
                    onImageVisible = { displayedDetailUris.add(nextDeletePhoto.uri.toString()) },
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.48f * (1f - reveal))),
                )
            }
        }

        val moveFrom = movingFrom ?: completedMove?.photo
        val moveTo = movingTo ?: completedMove?.nextPhoto
        val showMoveOverlay = completedMove != null || moveSlide > 0f

        if (showMoveOverlay && moveFrom != null && moveTo != null) {
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { translationX = screenWidthPx * (1f - moveSlide) }
                    .background(DetailBackground),
            ) {
                ImmersivePhoto(
                    photo = moveTo,
                    displayNumber = (pagerState.currentPage + 2).coerceAtMost(visiblePhotos.size),
                    onTapLeft = {},
                    onTapRight = {},
                    onToggleControls = {},
                    animateImage = false,
                    onImageVisible = { displayedDetailUris.add(moveTo.uri.toString()) },
                )
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { translationX = -screenWidthPx * moveSlide }
                    .background(DetailBackground),
            ) {
                ImmersivePhoto(
                    photo = moveFrom,
                    displayNumber = pagerState.currentPage + 1,
                    onTapLeft = {},
                    onTapRight = {},
                    onToggleControls = {},
                    animateImage = false,
                    onImageVisible = { displayedDetailUris.add(moveFrom.uri.toString()) },
                )
            }
        } else if (!deleteVisible) {
            CompositionLocalProvider(LocalPhotoHdr provides hdr) {
                HorizontalPager(
                    state = pagerState,
                    userScrollEnabled = !livePlaybackActive && !photoPinching,
                    modifier = Modifier.fillMaxSize(),
                ) { page ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (returningFlight != null) Modifier else Modifier.background(DetailBackground)),
                    ) {
                        ImmersivePhoto(
                            photo = visiblePhotos[page],
                            displayNumber = page + 1,
                            onTapLeft = {
                                if (pagerState.currentPage > 0) {
                                    scope.launch(start = CoroutineStart.UNDISPATCHED) {
                                        pagerState.scrollToPage(pagerState.currentPage - 1)
                                    }
                                }
                            },
                            onTapRight = {
                                if (pagerState.currentPage < visiblePhotos.lastIndex) {
                                    scope.launch(start = CoroutineStart.UNDISPATCHED) {
                                        pagerState.scrollToPage(pagerState.currentPage + 1)
                                    }
                                }
                            },
                            onToggleControls = { if (!savingPhoto) controlsVisible = !controlsVisible },
                            animateImage = false,
                            onImageVisible = { displayedDetailUris.add(visiblePhotos[page].uri.toString()) },
                            onLivePlaybackChanged = { livePlaybackActive = it },
                            sharedMotion = true,
                            pinchEnabled = PHOTO_PINCH_ENABLED && page == pagerState.currentPage,
                            onPinchActiveChanged = { photoPinching = it },
                            onPageReady = { if (page == pagerState.currentPage) printPage = it },
                        )
                    }
                }
            }
        } else {
            val deleteCardRadius = deletePageCornerRadius(
                dragProgress = deleteDragProgress,
                commitProgress = deleteCommitProgress,
                committedDragProgress = committedDragProgress,
            )
            val deleteCardBorderAlpha = (
                deleteDragProgress.coerceAtLeast(committedDragProgress) / 0.42f
                ).coerceIn(0f, 1f) * 0.10f
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .deletePageTransform(
                        dragProgress = deleteDragProgress,
                        commitProgress = deleteCommitProgress,
                        committedDragProgress = committedDragProgress,
                        targetTranslationYPx = (
                            deleteTargetCenterYPx ?: with(density) { 82.dp.toPx() }
                            ) - detailRootHeightPx / 2f,
                        density = density,
                    )
                    .background(DetailBackground)
                    .border(
                        width = 0.75.dp,
                        color = Bone.copy(alpha = deleteCardBorderAlpha),
                        shape = RoundedCornerShape(deleteCardRadius.dp),
                    ),
            ) {
                (activeDeletePhoto ?: currentPhoto)?.let { photo ->
                    ImmersivePhoto(
                        photo = photo,
                        displayNumber = pagerState.currentPage + 1,
                        onTapLeft = {},
                        onTapRight = {},
                        onToggleControls = {},
                        animateImage = false,
                        onImageVisible = { displayedDetailUris.add(photo.uri.toString()) },
                    )
                }
            }
        }

        settlingPhoto?.let { photo ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(DetailBackground),
            ) {
                ImmersivePhoto(
                    photo = photo,
                    displayNumber = (pagerState.currentPage + 1).coerceAtMost(visiblePhotos.size),
                    onTapLeft = {},
                    onTapRight = {},
                    onToggleControls = {},
                    animateImage = false,
                    onImageVisible = { displayedDetailUris.add(photo.uri.toString()) },
                )
            }
        }

        SwipeDeleteIndicator(
            visible = deleteVisible, armed = armed,
            commitProgress = deleteCommitProgress, toastVisible = deleteToastVisible,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 58.dp),
            onTargetCenterY = { deleteTargetCenterYPx = it },
        )

        AnimatedVisibility(
            visible = centerToast != null,
            modifier = Modifier.align(Alignment.Center),
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(160)),
        ) {
            Text(
                centerToast.orEmpty(),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = Bone.copy(alpha = 0.86f),
                modifier = Modifier
                    .background(Color(0xFF191919).copy(alpha = 0.82f), CircleShape)
                    .padding(horizontal = 16.dp, vertical = 9.dp),
            )
        }

        AnimatedVisibility(
            visible = controlsVisible || savingPhoto,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(140)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBarsIgnoringVisibility)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val iconModifier = remember(hdr) { Modifier.detailToolbarWhite(hdr) }
                // Keep the ring in the toolbar during its exit fade, including the last few
                // frames after publication. Reopening the controls restores the action buttons.
                val showProgress = remember(controlsVisible) { savingPhoto }
                if (showProgress) {
                    PressFeedbackIconButton(onClick = { saveJob?.cancel() }, activateImmediatelyOnRelease = true) {
                        Icon(
                            Icons.Outlined.Close, contentDescription = "取消保存",
                            modifier = iconModifier, tint = Color.White,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    PrintProgress(saveProgress)
                    Spacer(Modifier.width(8.dp))
                    return@Row
                }
                PressFeedbackIconButton(onClick = onClose) {
                    Icon(
                        Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回",
                        modifier = iconModifier, tint = Color.White,
                    )
                }
                Spacer(Modifier.weight(1f))
                currentPhoto?.let { photo ->
                    FavoriteButton(
                        uri = photo.uri,
                        enabled = !pagerState.isScrollInProgress && !deleteTransitionLocked,
                        modifier = iconModifier,
                        onError = { showCenterMessage("无法更新系统相册收藏") },
                    )
                    PressFeedbackIconButton(
                        onClick = {
                            if (!openPhotoInLightroom(context, photo)) {
                                showCenterMessage("请下载 Lightroom 后使用编辑")
                            }
                        },
                    ) {
                        Icon(
                            Icons.Outlined.Edit, contentDescription = "使用 Lightroom 编辑",
                            modifier = iconModifier, tint = Color.White,
                        )
                    }
                    PressFeedbackIconButton(
                        enabled = printPage?.photo?.uri == photo.uri && !pagerState.isScrollInProgress,
                        activateImmediatelyOnRelease = true,
                        onClick = {
                            val page = printPage
                            if (page != null && page.photo.uri == photo.uri && saveJob == null) {
                                centerToast = null
                                pendingPrint = page
                            }
                        },
                    ) {
                        Icon(
                            Icons.Outlined.Download,
                            contentDescription = "保存到 Punctum 图集",
                            tint = Color.White,
                            modifier = iconModifier,
                        )
                    }
                    PressFeedbackIconButton(
                        onClick = { showMovePicker = true },
                        modifier = Modifier.semantics { contentDescription = "移动到其他图集" },
                    ) {
                        MoveToAlbumIcon(
                            tint = Color.White,
                            modifier = iconModifier,
                        )
                    }
                }
            }
        }
    }

    pendingPrint?.let { page ->
        PrintSizeDialog(page, onDismiss = { pendingPrint = null }) { longEdge ->
            if (pendingPrint !== page || saveJob != null) return@PrintSizeDialog
            pendingPrint = null
            saveProgress.floatValue = 0f
            controlsVisible = false
            saveJob = scope.launch {
                try {
                    val result = saveDetailPageToPunctumAlbum(context, page, longEdge) { saveProgress.floatValue = it }
                    showCenterMessage(result.message)
                } catch (cancelled: CancellationException) {
                    showCenterMessage("已取消保存")
                    throw cancelled
                } finally {
                    saveJob = null
                }
            }
        }
    }

    if (showMovePicker) {
        currentPhoto?.let { photo ->
            MoveAlbumPickerDialog(
                albums = availableSystemAlbums,
                currentAlbumKey = currentAlbumKey,
                onRequestAlbums = onRequestSystemAlbums,
                onPick = { album ->
                    showMovePicker = false
                    onMovePhoto(photo, album)
                },
                onDismiss = { showMovePicker = false },
            )
        }
    }
}

/** Replace the toolbar actions in place. The photo stays visible and the print never sees the UI. */
@Composable
private fun PrintProgress(progress: FloatState) {
    Row(
        modifier = Modifier
            .background(Ink.copy(alpha = .82f), CircleShape)
            // A second tap in the former download slot must not skip to the next photo.
            .pointerInput(Unit) { detectTapGestures(onTap = {}) }
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PrintProgressRing(progress)
        Spacer(Modifier.width(9.dp))
        Text("保存中", style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp), color = Bone)
    }
}

/** Keep frame-by-frame updates local to the ring, away from the photo and toolbar. */
@Composable
internal fun PrintProgressRing(progress: FloatState) {
    val diameter = 17.dp
    val stroke = 2.dp
    val pathLength = with(LocalDensity.current) { (diameter - stroke).toPx() * PI.toFloat() }
    val minStep = .5f / pathLength
    var displayed by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(progress, minStep) {
        var last = withFrameMillis { it }
        while (true) {
            val now = withFrameMillis { it }
            val target = progress.floatValue
            if (target >= 1f) {
                animate(displayed, 1f, animationSpec = tween(90, easing = LinearOutSlowInEasing)) { value, _ ->
                    displayed = value
                }
                break
            }
            // Follow actual work with a short smoothing time. Coalesce changes smaller
            // than half a screen pixel along the arc, for at most three 60 Hz frames.
            val elapsed = (now - last).coerceAtLeast(0L)
            val step = (target - displayed) * elapsed / (elapsed + 60f)
            if (step > 0f && (step >= minStep || elapsed >= 48)) {
                displayed += step
                last = now
            }
        }
    }
    CircularProgressIndicator(
        progress = { displayed.coerceIn(0f, 1f) },
        modifier = Modifier.size(diameter).graphicsLayer {}.semantics { contentDescription = "保存进度" },
        color = Gold, trackColor = Bone.copy(alpha = .2f), strokeWidth = stroke,
    )
}

@Composable
private fun ImmersivePhoto(
    photo: Photo,
    displayNumber: Int,
    onTapLeft: () -> Unit,
    onTapRight: () -> Unit,
    onToggleControls: () -> Unit,
    animateImage: Boolean,
    onImageVisible: () -> Unit,
    onLivePlaybackChanged: (Boolean) -> Unit = {},
    sharedMotion: Boolean = false,
    pinchEnabled: Boolean = false,
    onPinchActiveChanged: (Boolean) -> Unit = {},
    onPageReady: (DetailPage) -> Unit = {},
) {
    val context = LocalContext.current
    val pinchScope = rememberCoroutineScope()
    var photoZoom by remember(photo.uri) { mutableStateOf(PhotoZoomState()) }
    var lastZoomTapTime by remember(photo.uri) { mutableStateOf<Long?>(null) }
    var lastZoomTapPosition by remember(photo.uri) { mutableStateOf(Offset.Zero) }
    var pinchActive by remember(photo.uri) { mutableStateOf(false) }
    var pinchReturnJob by remember(photo.uri) { mutableStateOf<Job?>(null) }
    val notifyPinch by rememberUpdatedState(onPinchActiveChanged)
    val navigationFlight = LocalSharedPhotoMotion.current?.flight
    val photoTransform = Modifier.graphicsLayer {
        // The shared return animation uses the original image frame.
        val pose = if (navigationFlight?.detailAnchor != null) PhotoZoomState() else photoZoom
        scaleX = pose.scale
        scaleY = pose.scale
        translationX = pose.offsetX
        translationY = pose.offsetY
        transformOrigin = TransformOrigin.Center
    }
    fun clearZoom() {
        pinchReturnJob?.cancel()
        pinchReturnJob = null
        photoZoom = PhotoZoomState()
        lastZoomTapTime = null
        if (pinchActive) { pinchActive = false; notifyPinch(false) }
    }
    fun resetZoom() {
        pinchReturnJob?.cancel()
        lastZoomTapTime = null
        pinchReturnJob = pinchScope.launch {
            val start = photoZoom
            val returning = Animatable(1f)
            if (ValueAnimator.areAnimatorsEnabled()) {
                returning.animateTo(0f, spring(dampingRatio = 0.88f, stiffness = 700f)) {
                    val progress = value.coerceIn(0f, 1f)
                    photoZoom = PhotoZoomState(
                        1f + (start.scale - 1f) * progress,
                        start.offsetX * progress, start.offsetY * progress,
                    )
                }
            }
            photoZoom = PhotoZoomState()
            pinchActive = false
            notifyPinch(false)
        }
    }
    LaunchedEffect(pinchEnabled, navigationFlight?.detailAnchor) {
        if (!pinchEnabled || navigationFlight?.detailAnchor != null) clearZoom()
    }
    val lifecycle = context.findActivity()?.let { it as? androidx.lifecycle.LifecycleOwner }?.lifecycle
    DisposableEffect(lifecycle, photo.uri) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_PAUSE) clearZoom()
        }
        lifecycle?.addObserver(observer)
        onDispose { lifecycle?.removeObserver(observer) }
    }
    val configuration = LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp.dp
    val density = LocalDensity.current
    val hostView = LocalView.current
    val detailViewport = { androidx.compose.ui.geometry.Rect(0f, 0f, hostView.width.toFloat(), hostView.height.toFloat()) }
    var placeName by remember(photo.uri) { mutableStateOf<String?>(null) }
    var motionPlaybackMode by remember(photo.uri) {
        mutableStateOf(MotionPlaybackMode.NONE)
    }
    val motionPlayback = remember(photo.uri) { MotionPhotoPlayback() }
    val notifyLivePlayback by rememberUpdatedState(onLivePlaybackChanged)
    fun setMotionPlayback(mode: MotionPlaybackMode) {
        if (mode == MotionPlaybackMode.NONE) motionPlayback.halt()
        motionPlaybackMode = mode
        notifyLivePlayback(mode != MotionPlaybackMode.NONE)
    }
    val captionLayout = detailCaptionLayout(
        useNative16x9Layout(), photo.width, photo.height,
    )
    // Keep the original photo, gestures and Live overlay on the same origin.
    // The native single-column design can use the gesture strip, but not system buttons.
    val buttons = if (captionLayout.useCompactCaptionType) WindowInsets.tappableElement.getBottom(density) else 0
    val screenHeight = with(density) { (hostView.height - buttons).coerceAtLeast(0).toDp() }
    val compact = captionLayout == DetailCaptionLayout.PORTRAIT
    val aspect = if (compact) photo.aspectRatio else photo.aspectRatio.coerceAtLeast(0.1f)
    val alignTop = captionLayout.alignPhotoToTop(aspect)
    val pageWidth = if (compact || captionLayout == DetailCaptionLayout.SQUARE) {
        with(density) { hostView.width.toDp() }
    } else screenWidth
    val twoByThree = captionLayout.isTwoByThree(photo.width, photo.height)
    // A bounded page cannot inherit an offset from a previously scrollable window.
    val scrollState = if (twoByThree) null else rememberScrollState()
    fun scrollY() = scrollState?.value ?: 0
    val widthFraction = captionLayout.photoWidthFraction(aspect, twoByThree)
    val insetWidth = if (widthFraction < 1f) pageWidth * widthFraction else null
    val insetWidthPx = with(density) { insetWidth?.toPx() }
    val frameWidth = if (insetWidth == null) Modifier.fillMaxWidth() else Modifier.width(insetWidth)
    val imageHeight = (insetWidth ?: pageWidth) / aspect
    val imageTop = if (alignTop) {
        0.dp
    } else {
        (screenHeight * 0.5f - 40.dp - imageHeight * 0.5f).coerceAtLeast(0.dp)
    }
    val imageTopPx = with(density) { imageTop.toPx() }
    val imageBottomPx = with(density) { (imageTop + imageHeight).toPx() }
    val badgeHotWidthPx = with(density) { LIVE_BADGE_HOT_WIDTH.toPx() }
    val badgeHotHeightPx = with(density) { LIVE_BADGE_HOT_HEIGHT.toPx() }

    LaunchedEffect(photo.uri, photo.latLong) {
        placeName = photo.latLong?.let { PhotoRepository.reverseGeocode(context, it[0], it[1]) }
    }

    var motionVideoFile by remember(photo.uri) { mutableStateOf<File?>(null) }
    var videoHasFrame by remember(photo.uri) { mutableStateOf(false) }
    LaunchedEffect(photo.uri, photo.motionPhotoVideoLength, motionPlaybackMode) {
        if (motionPlaybackMode == MotionPlaybackMode.NONE || !photo.isMotionPhoto) return@LaunchedEffect
        if (motionVideoFile == null) {
            motionVideoFile = MotionPhotoService.videoFile(context, photo)
        }
    }
    val playbackActive =
        motionPlaybackMode != MotionPlaybackMode.NONE && motionVideoFile != null
    val fadeIn = playbackActive && videoHasFrame
    val animatedBlend by animateFloatAsState(
        targetValue = if (fadeIn) 1f else 0f,
        animationSpec = if (fadeIn) {
            tween(durationMillis = LIVE_PHOTO_CROSSFADE_MILLIS)
        } else {
            snap()
        },
        label = "motion-photo-crossfade",
    )
    val videoBlend = if (fadeIn) animatedBlend else 0f

    DisposableEffect(photo.uri) {
        onDispose {
            motionPlayback.halt()
            notifyLivePlayback(false)
            pinchReturnJob?.cancel()
            if (pinchActive) notifyPinch(false)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(photo.uri, pinchEnabled, imageTopPx, imageBottomPx, insetWidthPx, scrollState) {
                if (!pinchEnabled) return@pointerInput
                val imageWidthPx = insetWidthPx ?: size.width.toFloat()
                try {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        val initialTop = imageTopPx - scrollY()
                        val initialHeight = imageBottomPx - imageTopPx
                        val initialPose = photoZoom
                        val initialCenter = Offset(size.width / 2f, initialTop + initialHeight / 2f)
                        var claimed = initialPose.isZoomed &&
                            down.position.x in
                                (initialCenter.x + initialPose.offsetX - imageWidthPx * initialPose.scale / 2f)..
                                (initialCenter.x + initialPose.offsetX + imageWidthPx * initialPose.scale / 2f) &&
                            down.position.y in
                                (initialCenter.y + initialPose.offsetY - initialHeight * initialPose.scale / 2f)..
                                (initialCenter.y + initialPose.offsetY + initialHeight * initialPose.scale / 2f)
                        if (claimed) {
                            pinchReturnJob?.cancel()
                            pinchActive = true
                            notifyPinch(true)
                            setMotionPlayback(MotionPlaybackMode.NONE)
                            down.consume()
                        }
                        var hadMultiplePointers = false
                        var moved = false
                        var previousPointerCount = 1
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val pressed = event.changes.filter { it.pressed }
                            val top = imageTopPx - scrollY()
                            val imageHeightPx = imageBottomPx - imageTopPx
                            val center = Offset(size.width / 2f, top + imageHeightPx / 2f)
                            if (!claimed && pressed.isNotEmpty()) {
                                val pose = photoZoom
                                val left = center.x + pose.offsetX - imageWidthPx * pose.scale / 2f
                                val right = center.x + pose.offsetX + imageWidthPx * pose.scale / 2f
                                val upper = center.y + pose.offsetY - imageHeightPx * pose.scale / 2f
                                val lower = center.y + pose.offsetY + imageHeightPx * pose.scale / 2f
                                if ((pressed.size >= 2 || pose.isZoomed) &&
                                    pressed.take(2).all { it.position.x in left..right && it.position.y in upper..lower }
                                ) {
                                    pinchReturnJob?.cancel()
                                    claimed = true
                                    pinchActive = true
                                    notifyPinch(true)
                                    setMotionPlayback(MotionPlaybackMode.NONE)
                                }
                            }
                            if (claimed) {
                                if (pressed.size >= 2) {
                                    hadMultiplePointers = true
                                    lastZoomTapTime = null
                                }
                                // Rebase when a finger joins/leaves; do not apply a centroid jump.
                                if (pressed.isNotEmpty() && pressed.size == previousPointerCount) {
                                    val pan = event.calculatePan()
                                    val focal = event.calculateCentroid(useCurrent = false) - center
                                    photoZoom = photoZoom.transform(
                                        factor = if (pressed.size >= 2) event.calculateZoom() else 1f,
                                        focalX = focal.x, focalY = focal.y,
                                        panX = pan.x, panY = pan.y,
                                        width = imageWidthPx, height = imageHeightPx,
                                    )
                                }
                                if (hadMultiplePointers || event.changes.any {
                                        (it.position - down.position).getDistance() > viewConfiguration.touchSlop
                                    }) moved = true
                                event.changes.forEach { it.consume() }
                            }
                            previousPointerCount = pressed.size
                            if (pressed.isEmpty()) {
                                if (claimed) {
                                    val up = event.changes.firstOrNull { it.id == down.id }
                                    if (!hadMultiplePointers && !moved && photoZoom.isZoomed && up != null) {
                                        val previousTap = lastZoomTapTime
                                        val interval = previousTap?.let { up.uptimeMillis - it }
                                        val doubleTapSlop = android.view.ViewConfiguration.get(context).scaledDoubleTapSlop
                                        if (interval != null && interval in
                                            viewConfiguration.doubleTapMinTimeMillis..viewConfiguration.doubleTapTimeoutMillis &&
                                            (up.position - lastZoomTapPosition).getDistance() <= doubleTapSlop
                                        ) {
                                            resetZoom()
                                        } else {
                                            lastZoomTapTime = up.uptimeMillis
                                            lastZoomTapPosition = up.position
                                        }
                                    } else {
                                        lastZoomTapTime = null
                                    }
                                    if (pinchReturnJob?.isActive != true) {
                                        pinchActive = photoZoom.isZoomed
                                        notifyPinch(pinchActive)
                                    }
                                }
                                break
                            }
                        }
                    }
                } finally {
                    clearZoom()
                }
            }
            .pointerInput(
                photo.uri,
                photo.isMotionPhoto,
                imageTopPx,
                imageBottomPx,
                insetWidthPx,
                scrollState,
            ) {
                val inset = if (insetWidthPx == null) 0f else (size.width - insetWidthPx) / 2f
                coroutineScope {
                    var gestureGeneration = 0
                    awaitEachGesture {
                        val thisGesture = ++gestureGeneration
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val scrollOffset = scrollY().toFloat()
                        val displayedImageBottom = imageBottomPx - scrollOffset
                        val startedInImage =
                            down.position.x in inset..(size.width - inset) &&
                                down.position.y in
                                (imageTopPx - scrollOffset)..(imageBottomPx - scrollOffset)
                        val startedOnLiveBadge =
                            photo.isMotionPhoto &&
                                startedInImage &&
                                down.position.x >= size.width - inset - badgeHotWidthPx &&
                                down.position.y >= displayedImageBottom - badgeHotHeightPx
                        val ignoreGesture =
                            pinchActive || motionPlaybackMode == MotionPlaybackMode.PLAY_ONCE
                        var pressed = true
                        var moved = false
                        var playbackStarted = false
                        var total = Offset.Zero
                        var tapPosition = down.position
                        val longPressJob = if (
                            photo.isMotionPhoto &&
                            startedInImage &&
                            !startedOnLiveBadge &&
                            !ignoreGesture
                        ) {
                            launch {
                                delay(LIVE_PHOTO_HOLD_MILLIS)
                                if (thisGesture != gestureGeneration || !pressed || moved) {
                                    return@launch
                                }
                                playbackStarted = true
                                setMotionPlayback(MotionPlaybackMode.HOLD)
                                hostView.performHapticFeedback(
                                    HapticFeedbackConstants.LONG_PRESS,
                                )
                            }
                        } else {
                            null
                        }

                        try {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Main)
                                if (pinchActive || (pinchEnabled && event.changes.count { it.pressed } > 1)) {
                                    moved = true
                                    longPressJob?.cancel()
                                    if (playbackStarted) {
                                        setMotionPlayback(MotionPlaybackMode.NONE)
                                        playbackStarted = false
                                    }
                                    if (event.changes.none { it.pressed }) break
                                    continue
                                }
                                val change =
                                    event.changes.firstOrNull { it.id == down.id } ?: break
                                // The caption consumes release only after a successful long press.
                                if (change.isConsumed) moved = true
                                tapPosition = change.position
                                total += change.positionChange()
                                if (total.getDistance() > viewConfiguration.touchSlop) {
                                    moved = true
                                    if (!playbackStarted) longPressJob?.cancel()
                                }
                                if (playbackStarted) change.consume()

                                if (!change.pressed) {
                                    pressed = false
                                    longPressJob?.cancel()
                                    if (playbackStarted) {
                                        setMotionPlayback(MotionPlaybackMode.NONE)
                                    } else if (!moved && !ignoreGesture) {
                                        if (startedOnLiveBadge) {
                                            setMotionPlayback(MotionPlaybackMode.PLAY_ONCE)
                                        } else {
                                            when {
                                                tapPosition.x < size.width * 0.25f -> onTapLeft()
                                                tapPosition.x > size.width * 0.75f -> onTapRight()
                                                else -> onToggleControls()
                                            }
                                        }
                                    }
                                    break
                                }
                            }
                        } finally {
                            pressed = false
                            gestureGeneration += 1
                            longPressJob?.cancel()
                            if (playbackStarted && motionPlaybackMode == MotionPlaybackMode.HOLD) {
                                setMotionPlayback(MotionPlaybackMode.NONE)
                            }
                        }
                    }
                }
            },
    ) {
        motionVideoFile?.let { videoFile ->
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .then(frameWidth)
                    .aspectRatio(aspect)
                    .offset {
                        IntOffset(0, (imageTopPx - scrollY()).roundToInt())
                    }
                    .clipToBounds(),
            ) {
                MotionPhotoVideo(
                    videoFile = videoFile,
                    playing = playbackActive,
                    loop = motionPlaybackMode == MotionPlaybackMode.HOLD,
                    playback = motionPlayback,
                    onPlaybackComplete = {
                        if (motionPlaybackMode == MotionPlaybackMode.PLAY_ONCE) {
                            setMotionPlayback(MotionPlaybackMode.NONE)
                        }
                    },
                    onFirstFrameRendered = { videoHasFrame = true },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .detailNavigationGroup(photo.uri.toString())
                // A bounded column gives the compact caption exactly the pixels left by
                // the measured photo. A scrolling column would supply infinite height.
                .then(if (scrollState == null) Modifier else Modifier.verticalScroll(scrollState, enabled = !pinchActive)),
        ) {
            DetailPhotoFrame(
                photo = photo,
                aspect = aspect,
                alignTop = alignTop,
                frameWidth = frameWidth.align(Alignment.CenterHorizontally),
                screenHeight = screenHeight,
                animateImage = animateImage,
                onImageVisible = onImageVisible,
                motionPlaybackMode = motionPlaybackMode,
                videoBlend = videoBlend,
                photoTransform = photoTransform,
                zoomPose = { photoZoom },
                viewportInWindow = detailViewport,
                tilesEnabled = pinchEnabled && !playbackActive && navigationFlight == null,
                sharedMotion = sharedMotion,
                onBadgeClick = {
                    if (!pinchActive) setMotionPlayback(MotionPlaybackMode.PLAY_ONCE)
                },
            )

            val captionSize = if (twoByThree) Modifier.weight(1f) else Modifier
            Column(modifier = captionSize.fillMaxWidth().graphicsLayer {
                val flight = navigationFlight
                alpha = if (flight?.detailAnchor != null && flight.photoID == photo.uri.toString()) {
                    1f - flight.progress.value
                } else 1f
            }) {
                val editor = rememberCaptionEditor(photo, placeName, displayNumber,
                    enabled = pinchEnabled && !pinchActive && !playbackActive && navigationFlight == null)
                val available = screenHeight - imageTop - imageHeight
                val page = remember(photo, displayNumber, editor.text, captionLayout, pageWidth, available, density) {
                    DetailPage(photo, displayNumber, editor.text, captionLayout, pageWidth, available, density)
                }
                SideEffect { onPageReady(page) }
                if (compact) {
                    val bounds = if (twoByThree) Modifier.fillMaxSize() else Modifier.fillMaxWidth().height(available)
                    CompactPortraitCaption(page, bounds, editor.target, twoByThree)
                } else {
                    SingleColumnCaption(page, editor.target)
                }
            }
        }
    }
}

@Composable
private fun DetailPhotoFrame(
    photo: Photo,
    aspect: Float,
    alignTop: Boolean,
    frameWidth: Modifier,
    screenHeight: Dp,
    animateImage: Boolean,
    onImageVisible: () -> Unit,
    motionPlaybackMode: MotionPlaybackMode,
    videoBlend: Float,
    onBadgeClick: () -> Unit,
    photoTransform: Modifier = Modifier,
    zoomPose: () -> PhotoZoomState = { PhotoZoomState() },
    viewportInWindow: () -> androidx.compose.ui.geometry.Rect,
    tilesEnabled: Boolean = false,
    sharedMotion: Boolean = false,
) {
    if (alignTop) {
        DetailImageContent(
            photo = photo,
            zoomPose = zoomPose, viewportInWindow = viewportInWindow, tilesEnabled = tilesEnabled,
            onSuccess = onImageVisible,
            motionPlaybackMode = motionPlaybackMode,
            videoBlend = videoBlend,
            onBadgeClick = onBadgeClick,
            modifier = Modifier
                .zIndex(1f)
                .then(if (sharedMotion) Modifier.sharedPhotoMotion(photo.uri.toString(), detail = true) else Modifier)
                .then(frameWidth)
                .aspectRatio(aspect)
                .then(photoTransform),
        )
    } else {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth().zIndex(1f)) {
            val imageHeight = maxWidth / aspect
            val centerY = screenHeight * 0.5f - 40.dp
            val topPadding = (centerY - imageHeight * 0.5f).coerceAtLeast(0.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(topPadding + imageHeight),
            ) {
                DetailImageContent(
                    photo = photo,
                            zoomPose = zoomPose, viewportInWindow = viewportInWindow, tilesEnabled = tilesEnabled,
                            onSuccess = onImageVisible,
                    motionPlaybackMode = motionPlaybackMode,
                    videoBlend = videoBlend,
                    onBadgeClick = onBadgeClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = topPadding)
                        .then(if (sharedMotion) Modifier.sharedPhotoMotion(photo.uri.toString(), detail = true) else Modifier)
                        .aspectRatio(aspect)
                        .then(photoTransform),
                )
            }
        }
    }
}

@Composable
private fun DetailImageContent(
    photo: Photo,
    zoomPose: () -> PhotoZoomState,
    viewportInWindow: () -> androidx.compose.ui.geometry.Rect,
    tilesEnabled: Boolean,
    onSuccess: () -> Unit,
    motionPlaybackMode: MotionPlaybackMode,
    videoBlend: Float,
    onBadgeClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = 1f - videoBlend }) {
            OriginalDetailBase(photo, contentDescription = photo.name, onSuccess = onSuccess,
                modifier = Modifier.fillMaxSize(), pose = zoomPose, viewportInWindow = viewportInWindow,
                tilesEnabled = tilesEnabled)
        }
        if (photo.isMotionPhoto && motionPlaybackMode == MotionPlaybackMode.NONE) {
            LivePhotoBadge(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .clickable(onClick = onBadgeClick)
                    .padding(4.dp),
            )
        }
    }
}

@Composable
private fun MotionPhotoVideo(
    videoFile: File,
    playing: Boolean,
    loop: Boolean,
    playback: MotionPhotoPlayback,
    onPlaybackComplete: () -> Unit,
    onFirstFrameRendered: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val currentOnPlaybackComplete by rememberUpdatedState(onPlaybackComplete)
    val currentOnFirstFrameRendered by rememberUpdatedState(onFirstFrameRendered)
    val textureView = remember(videoFile.path) {
        TextureView(context).apply {
            isOpaque = true
            isClickable = false
            isFocusable = false
        }
    }

    LaunchedEffect(playing, loop) {
        if (playing) playback.play(loop) else playback.halt()
    }

    DisposableEffect(textureView, videoFile.path) {
        val player = MediaPlayer()
        var surface: Surface? = null
        var dataSourceSet = false
        var firstFrameNotified = false
        var videoWidth = 0
        var videoHeight = 0

        fun notifyFirstFrame() {
            if (firstFrameNotified) return
            firstFrameNotified = true
            currentOnFirstFrameRendered()
        }

        fun applyTransform(lockBufferSize: Boolean = false) {
            applyMotionVideoTransform(
                textureView = textureView,
                videoWidth = videoWidth,
                videoHeight = videoHeight,
                lockBufferSize = lockBufferSize,
            )
        }

        player.setOnPreparedListener {
            videoWidth = it.videoWidth
            videoHeight = it.videoHeight
            applyTransform(lockBufferSize = true)
            playback.onPrepared(it)
        }
        player.setOnVideoSizeChangedListener { _, width, height ->
            if (width <= 0 || height <= 0) return@setOnVideoSizeChangedListener
            if (width == videoWidth && height == videoHeight) return@setOnVideoSizeChangedListener
            videoWidth = width
            videoHeight = height
            applyTransform(lockBufferSize = true)
        }
        player.setOnInfoListener { _, what, _ ->
            if (what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START) {
                notifyFirstFrame()
            }
            false
        }
        player.setOnCompletionListener {
            if (!playback.looping) currentOnPlaybackComplete()
        }
        player.setOnErrorListener { _, _, _ ->
            currentOnPlaybackComplete()
            true
        }
        playback.attach(player)

        fun attachSurface(surfaceTexture: SurfaceTexture) {
            surface?.release()
            surface = Surface(surfaceTexture)
            player.setSurface(surface)
            applyTransform()
            if (!dataSourceSet) {
                dataSourceSet = true
                runCatching {
                    player.setDataSource(videoFile.absolutePath)
                    player.prepareAsync()
                }.onFailure {
                    currentOnPlaybackComplete()
                }
            } else {
                playback.restartIfNeeded()
            }
        }

        textureView.surfaceTextureListener = object : TextureView.SurfaceTextureListener {
            override fun onSurfaceTextureAvailable(
                surfaceTexture: SurfaceTexture,
                width: Int,
                height: Int,
            ) {
                attachSurface(surfaceTexture)
            }

            override fun onSurfaceTextureSizeChanged(
                surfaceTexture: SurfaceTexture,
                width: Int,
                height: Int,
            ) {
                applyTransform()
            }

            override fun onSurfaceTextureDestroyed(surfaceTexture: SurfaceTexture): Boolean {
                runCatching { player.setSurface(null) }
                surface?.release()
                surface = null
                return true
            }

            override fun onSurfaceTextureUpdated(surfaceTexture: SurfaceTexture) {
                notifyFirstFrame()
            }
        }
        textureView.surfaceTexture?.takeIf { textureView.isAvailable }?.let(::attachSurface)

        onDispose {
            textureView.surfaceTextureListener = null
            playback.detach(player)
            surface?.release()
            surface = null
            runCatching { player.reset() }
            runCatching { player.release() }
        }
    }
    AndroidView(
        factory = { textureView },
        modifier = modifier,
    )
}

private fun applyMotionVideoTransform(
    textureView: TextureView,
    videoWidth: Int,
    videoHeight: Int,
    lockBufferSize: Boolean,
) {
    val viewWidth = textureView.width
    val viewHeight = textureView.height
    if (viewWidth <= 0 || viewHeight <= 0 || videoWidth <= 0 || videoHeight <= 0) return
    val viewAspect = viewWidth.toFloat() / viewHeight.toFloat()
    val videoAspect = videoWidth.toFloat() / videoHeight.toFloat()
    val matrix = Matrix()
    if (abs(viewAspect - videoAspect) >= 0.02f) {
        if (lockBufferSize) {
            runCatching {
                textureView.surfaceTexture?.setDefaultBufferSize(videoWidth, videoHeight)
            }
        }
        val scale = max(
            viewWidth / videoWidth.toFloat(),
            viewHeight / videoHeight.toFloat(),
        )
        matrix.setScale(scale, scale)
        matrix.postTranslate(
            (viewWidth - videoWidth * scale) / 2f,
            (viewHeight - videoHeight * scale) / 2f,
        )
    }
    textureView.setTransform(matrix)
}

private class MotionPhotoPlayback {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val applyState = Runnable { applyDesiredState() }
    private var player: MediaPlayer? = null
    @Volatile
    var enabled: Boolean = false
        private set
    @Volatile
    var looping: Boolean = false
        private set
    private var prepared: Boolean = false

    fun attach(player: MediaPlayer) {
        this.player = player
        player.isLooping = looping
        scheduleApply()
    }

    fun detach(player: MediaPlayer) {
        if (this.player !== player) return
        mainHandler.removeCallbacks(applyState)
        mute(player)
        runCatching { if (player.isPlaying) player.pause() }
        this.player = null
        prepared = false
    }

    fun play(loop: Boolean) {
        enabled = true
        looping = loop
        scheduleApply()
    }

    fun halt() {
        enabled = false
        mute(player)
        scheduleApply()
    }

    fun onPrepared(player: MediaPlayer) {
        if (this.player !== player) return
        prepared = true
        scheduleApply()
    }

    fun restartIfNeeded() {
        scheduleApply()
    }

    private fun scheduleApply() {
        mainHandler.removeCallbacks(applyState)
        mainHandler.post(applyState)
    }

    private fun applyDesiredState() {
        val current = player ?: return
        if (!prepared) return
        current.isLooping = looping
        if (enabled) {
            runCatching { current.setVolume(1f, 1f) }
            runCatching {
                if (!current.isPlaying) current.start()
            }
        } else {
            mute(current)
            runCatching { if (current.isPlaying) current.pause() }
        }
    }

    private fun mute(player: MediaPlayer?) {
        player ?: return
        runCatching { player.setVolume(0f, 0f) }
    }
}

@Composable
private fun LivePhotoBadge(modifier: Modifier = Modifier) {
    val ink = Color.White.copy(alpha = 0.82f)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .background(Color.Black.copy(alpha = 0.38f), CircleShape)
            .padding(5.dp),
    ) {
        Canvas(Modifier.size(16.dp)) {
            val stroke = 1.1.dp.toPx()
            val dashedStroke = 1.dp.toPx()
            val centerDot = size.minDimension * 0.11f
            val solidRing = size.minDimension * 0.30f
            val dashedRing = size.minDimension * 0.44f
            val dash = 1.7.dp.toPx()
            val gap = 1.05.dp.toPx()
            drawCircle(color = ink, radius = centerDot)
            drawCircle(
                color = ink,
                radius = solidRing,
                style = Stroke(width = stroke),
            )
            drawCircle(
                color = ink,
                radius = dashedRing,
                style = Stroke(
                    width = dashedStroke,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, gap)),
                ),
            )
        }
    }
}

private enum class MotionPlaybackMode {
    NONE,
    HOLD,
    PLAY_ONCE,
}

internal fun View.performDeleteHaptic() {
    val feedback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        HapticFeedbackConstants.CONFIRM
    } else {
        HapticFeedbackConstants.LONG_PRESS
    }
    performHapticFeedback(feedback)
}

private const val LIGHTROOM_PACKAGE = "com.adobe.lrmobile"
private const val LIVE_PHOTO_HOLD_MILLIS = 150L
private const val LIVE_PHOTO_CROSSFADE_MILLIS = 200
private val LIVE_BADGE_HOT_WIDTH = 44.dp
private val LIVE_BADGE_HOT_HEIGHT = 44.dp

private fun openPhotoInLightroom(context: Context, photo: Photo): Boolean {
    val mimeType = context.contentResolver.getType(photo.uri) ?: "image/*"
    val intent = Intent(Intent.ACTION_EDIT).apply {
        setDataAndType(photo.uri, mimeType)
        setPackage(LIGHTROOM_PACKAGE)
        clipData = ClipData.newUri(context.contentResolver, photo.name, photo.uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    if (intent.resolveActivity(context.packageManager) == null) return false
    return runCatching {
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}

private val DetailLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None,
)

@Suppress("DEPRECATION")
private val DetailPlatformStyle = PlatformTextStyle(includeFontPadding = false)

internal val DetailTitleStyle = TextStyle(
    fontFamily = DetailSerif,
    fontWeight = FontWeight.SemiBold,
    fontSize = 22.sp,
    lineHeight = 26.sp,
    letterSpacing = 0.sp,
    platformStyle = DetailPlatformStyle,
    lineHeightStyle = DetailLineHeightStyle,
)

internal val CompactTitleStyle = DetailTitleStyle.copy(fontSize = 19.5.sp, lineHeight = 23.5.sp)

internal val DetailTextStyle = TextStyle(
    fontFamily = DetailSerif,
    fontWeight = FontWeight.Normal,
    fontSize = 14.sp,
    lineHeight = 18.sp,
    letterSpacing = 0.sp,
    platformStyle = DetailPlatformStyle,
    lineHeightStyle = DetailLineHeightStyle,
)

internal tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
