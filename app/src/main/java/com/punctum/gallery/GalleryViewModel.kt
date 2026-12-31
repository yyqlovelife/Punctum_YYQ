package com.punctum.gallery

import android.util.Log
import android.app.Application
import android.app.PendingIntent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.punctum.gallery.data.GalleryImageCache
import com.punctum.gallery.data.GalleryStore
import com.punctum.gallery.data.PhotoRepository
import com.punctum.gallery.model.AlbumChoice
import com.punctum.gallery.model.Gallery
import com.punctum.gallery.model.GalleryOverview
import com.punctum.gallery.model.InvitationCardStyle
import com.punctum.gallery.model.Photo
import com.punctum.gallery.model.PhotoSortOrder
import com.punctum.gallery.model.SystemAlbum
import com.punctum.gallery.model.SystemFavorites
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ensureActive
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.random.Random

class GalleryViewModel(app: Application) : AndroidViewModel(app) {

    private val store = GalleryStore(app)
    private val photoCache = mutableMapOf<String, List<Photo>>()
    private val thumbnailWarmJobs = mutableMapOf<String, Job>()
    private val coverBuildJobs = mutableMapOf<String, Job>()
    private val photoRefreshJobs = mutableMapOf<String, Job>()
    private var overviewRefreshJob: Job? = null
    private var overviewRefreshPending = false
    private var galleryEntryJob: Job? = null
    private var gallerySortJob: Job? = null
    private var gallerySortGeneration = 0
    private var galleryEntryGeneration = 0
    private var dataRefreshJob: Job? = null
    private var foregroundSyncJob: Job? = null
    private var systemAlbumsJob: Job? = null
    private var pendingDeletePhotos: List<Photo> = emptyList()
    private val queuedDetailDeletePhotos = mutableListOf<Photo>()
    var filmQueuedDeletionIDs by mutableStateOf<Set<String>>(emptySet())
        private set
    var filmDeletionInProgress by mutableStateOf(false)
        private set
    var filmExitReady by mutableStateOf(false)
        private set
    private var filmExitRequested = false
    private var pendingMovePhoto: Photo? = null
    private var pendingMoveDestination: SystemAlbum? = null
    private var moveInProgress: Photo? = null
    private val deleteTombstones = mutableMapOf<String, Long>()
    private val moveTombstones = mutableMapOf<String, Long>()

    var galleries by mutableStateOf<List<Gallery>>(emptyList())
        private set
    var currentUri by mutableStateOf<String?>(null)
        private set
    var photos by mutableStateOf<List<Photo>>(emptyList())
        private set
    var loadingPhotos by mutableStateOf(false)
        private set
    var sortingPhotos by mutableStateOf(false)
        private set
    var overviews by mutableStateOf<Map<String, GalleryOverview>>(emptyMap())
        private set
    var invitationStyle by mutableStateOf(InvitationCardStyle.POSTCARD)
        private set
    var homeSubtitle by mutableStateOf(HOME_SUBTITLES.first())
        private set

    fun shuffleHomeSubtitle() {
        homeSubtitle = HOME_SUBTITLES.filterNot { it == homeSubtitle }.random()
    }

    var pendingDeleteConfirmation by mutableStateOf<PendingIntent?>(null)
        private set
    var pendingListDeleteConfirmation by mutableStateOf<Photo?>(null)
        private set
    private var listDeletionInProgress = false
    var pendingDetailDeleteConfirmation by mutableStateOf<List<Photo>?>(null)
        private set
    var pendingMediaManagementPermission by mutableStateOf(false)
        private set
    var pendingMoveConfirmation by mutableStateOf<PendingIntent?>(null)
        private set
    var completedMove by mutableStateOf<CompletedPhotoMove?>(null)
        private set
    var moveError by mutableStateOf<String?>(null)
        private set
    var homeToast by mutableStateOf<String?>(null)
        private set
    var pendingHomeScrollIndex by mutableStateOf<Int?>(null)
        private set
    var systemAlbums by mutableStateOf<List<SystemAlbum>?>(null)
        private set

    // 覆层状态
    var showSwitcher by mutableStateOf(false)
        private set
    var selectedIndex by mutableStateOf<Int?>(null)
        private set

    var galleryReturnPhotoID by mutableStateOf<String?>(null)
        private set
    var detailReturnPending by mutableStateOf(false)
        private set
    private var lastViewedPhotoID: String? = null
    private var lastViewedPhotoIndex = 0

    fun recordDetailPhoto(photo: Photo) {
        val id = photo.uri.toString()
        if (lastViewedPhotoID == id) return
        lastViewedPhotoID = id
        photos.indexOfFirst { it.uri == photo.uri }.takeIf { it >= 0 }?.let {
            lastViewedPhotoIndex = it
        }
    }

    fun clearGalleryReturnPosition() { galleryReturnPhotoID = null }

    val currentGallery: Gallery?
        get() = galleries.firstOrNull { it.uri.toString() == currentUri }

    /** 冷启动：恢复仍有效授权的画廊，并默认停留在邀请卡首页。 */
    fun start() {
        loadSystemAlbums()
        if (galleries.isNotEmpty()) return
        invitationStyle = InvitationCardStyle.from(store.invitationStyleId)
        homeSubtitle = HOME_SUBTITLES.random(Random(System.currentTimeMillis()))
        val permitted = getApplication<Application>().contentResolver.persistedUriPermissions
            .filter { it.isReadPermission }
            .map { it.uri.toString() }
            .toSet()
        val stored = store.loadGalleries().filter { gallery ->
            SystemAlbum.isAlbumUri(gallery.uri) || permitted.contains(gallery.uri.toString())
        }
        galleries = stored
        if (stored.isNotEmpty()) {
            store.saveGalleries(stored)
            overviews = store.loadOverviewCache(stored)
            refreshOverviews(force = true)
        }
    }

    fun onMediaAccessChanged() {
        // The first album query may have completed while the system permission
        // sheet was still open. Do not keep that empty result until the next launch.
        systemAlbumsJob?.cancel()
        systemAlbums = null
        loadSystemAlbums()
        refreshCurrentData()
    }

    fun loadSystemAlbums() {
        if (systemAlbums != null || systemAlbumsJob?.isActive == true) return
        systemAlbumsJob = viewModelScope.launch {
            systemAlbums = PhotoRepository.listDcimAndPicturesAlbums(getApplication())
        }
    }

    fun addSystemAlbums(albums: List<AlbumChoice>) {
        val existing = galleries.mapTo(mutableSetOf()) { it.uri }
        val insertAt = galleries.size
        val added = albums.mapNotNull { album ->
            val uri = album.uri
            if (existing.add(uri)) Gallery(uri, album.displayName) else null
        }
        if (added.isNotEmpty()) {
            galleries = galleries + added
            store.saveGalleries(galleries)
            pendingHomeScrollIndex = insertAt
        }
        goHome()
        homeToast = "添加完成"
    }

    fun clearHomeToast() {
        homeToast = null
    }

    fun clearPendingHomeScroll() {
        pendingHomeScrollIndex = null
    }

    fun selectGallery(uriKey: String) {
        gallerySortGeneration += 1
        gallerySortJob?.cancel()
        sortingPhotos = false
        cancelGalleryEntryWork()
        com.punctum.gallery.data.DetailImagePipeline.pause()
        photoRefreshJobs.remove(uriKey)?.cancel()
        detailReturnPending = false
        galleryReturnPhotoID = null
        currentUri = uriKey
        store.lastGalleryUri = uriKey
        showSwitcher = false
        selectedIndex = null
        loadPhotos(uriKey)
    }

    fun refreshCurrentData() {
        if (galleryEntryJob?.isActive == true || sortingPhotos) return
        dataRefreshJob?.cancel()
        dataRefreshJob = viewModelScope.launch {
            delay(250)
            if (galleryEntryJob?.isActive == true || sortingPhotos) return@launch
            val uriKey = currentUri
            if (uriKey == null) refreshOverviews(force = true)
            else refreshPhotos(uriKey, cached = photoCache[uriKey].orEmpty())
        }
    }

    fun startForegroundSync() {
        foregroundSyncJob?.cancel()
        refreshCurrentData()
        foregroundSyncJob = viewModelScope.launch {
            while (true) {
                delay(3000)
                refreshCurrentData()
            }
        }
    }

    fun stopForegroundSync() {
        foregroundSyncJob?.cancel()
        foregroundSyncJob = null
    }

    fun renameGallery(uriKey: String, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        galleries = galleries.map {
            if (it.uri.toString() == uriKey) it.copy(displayName = trimmed) else it
        }
        store.saveGalleries(galleries)
        overviews[uriKey]?.let { ov ->
            val updated = ov.copy(gallery = ov.gallery.copy(displayName = trimmed))
            overviews = overviews + (uriKey to updated)
            store.saveOverview(updated)
        }
    }

    fun moveGallery(fromIndex: Int, toIndex: Int) {
        if (fromIndex !in galleries.indices || toIndex !in galleries.indices || fromIndex == toIndex) return
        val mutable = galleries.toMutableList()
        val item = mutable.removeAt(fromIndex)
        mutable.add(toIndex, item)
        galleries = mutable
        store.saveGalleries(galleries)
    }

    fun removeGallery(key: String) {
        val target = galleries.firstOrNull { it.uri.toString() == key } ?: return
        galleries = galleries - target
        overviews = overviews - key
        photoCache.remove(key)
        coverBuildJobs.remove(key)?.cancel()
        photoRefreshJobs.remove(key)?.cancel()
        store.removePhotoCache(key)
        if (currentUri == key) {
            currentUri = null
            selectedIndex = null
            photos = emptyList()
            loadingPhotos = false
        }
        store.saveGalleries(galleries)
        store.removeOverview(key)
    }

    fun toggleInvitationStyle() {
        invitationStyle = invitationStyle.next()
        store.invitationStyleId = invitationStyle.id
    }

    private fun cancelGalleryEntryWork() {
        galleryEntryGeneration += 1
        galleryEntryJob?.cancel()
        galleryEntryJob = null
        currentUri?.let { photoRefreshJobs.remove(it)?.cancel() }
    }

    fun cancelGalleryLoading() {
        cancelGalleryEntryWork()
        dataRefreshJob?.cancel()
        photos = emptyList()
        loadingPhotos = false
        currentUri = null
        selectedIndex = null
        showSwitcher = false
    }

    private fun loadPhotos(uriKey: String) {
        val generation = galleryEntryGeneration
        loadingPhotos = true
        photos = emptyList()
        galleryEntryJob = viewModelScope.launch {
            try {
                val gallery = galleries.firstOrNull { it.uri.toString() == uriKey } ?: return@launch
                val cached = photoCache[uriKey] ?: withContext(Dispatchers.IO) {
                    store.loadPhotoCache(uriKey)
                }
                coroutineContext.ensureActive()
                if (generation != galleryEntryGeneration || currentUri != uriKey) return@launch
                // On first entry do a single full scan, avoiding a second EXIF pass
                // solely to obtain four cover photos before the real list load.
                // Membership can change without changing the count or the first four covers.
                // For favorites, reuse the EXIF cache but always query the current IDs.
                val normalizedCache = if (!gallery.isSystemFavorites && cached.isNotEmpty() &&
                    PhotoRepository.hasCaptureTimeCache(cached)
                ) {
                    withContext(Dispatchers.Default) {
                        PhotoRepository.normalizeCachedCaptureTimes(cached)
                    }
                } else null
                // Home scans can be newer than the persisted/full-list cache. Do not
                // enter with that older list or publish its covers over the live home.
                val homeOverview = overviews[uriKey]?.takeUnless { it.loading }
                val cachedOverview = normalizedCache?.let { PhotoRepository.overviewFromPhotos(gallery, it) }
                val reuseCachedPhotos = normalizedCache != null &&
                    (homeOverview == null || cachedOverview?.hasSamePhotoContent(homeOverview) == true)
                val list = if (reuseCachedPhotos) requireNotNull(normalizedCache)
                    else PhotoRepository.loadPhotos(getApplication(), gallery.uri, cached)
                val sorted = withContext(Dispatchers.Default) { sortPhotos(uriKey, list) }
                val visible = visiblePhotosForGallery(uriKey, sorted)
                coroutineContext.ensureActive()
                if (generation != galleryEntryGeneration || currentUri != uriKey) return@launch
                photoCache[uriKey] = visible
                photos = visible
                loadingPhotos = false
                store.savePhotoCache(uriKey, visible)
                // Only an actual media scan may replace an already refreshed overview.
                if (!reuseCachedPhotos) cacheOverview(uriKey, visible)
                if (reuseCachedPhotos) refreshPhotos(uriKey, cached = visible)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                if (generation == galleryEntryGeneration && currentUri == uriKey) {
                    homeToast = "图集加载失败，请重试"
                    currentUri = null
                    photos = emptyList()
                }
            } finally {
                if (generation == galleryEntryGeneration) loadingPhotos = false
            }
        }
    }

    private fun refreshPhotos(uriKey: String, cached: List<Photo> = photoCache[uriKey].orEmpty()) {
        if (photoRefreshJobs[uriKey]?.isActive == true) return
        photoRefreshJobs[uriKey] = viewModelScope.launch {
            val gallery = galleries.firstOrNull { it.uri.toString() == uriKey } ?: return@launch
            val currentCached = photoCache[uriKey] ?: cached
            val scanned = PhotoRepository.loadPhotos(getApplication(), gallery.uri, currentCached)
            val sorted = withContext(Dispatchers.Default) { sortPhotos(uriKey, scanned) }
            val list = visiblePhotosForGallery(uriKey, sorted)
            val merged = mergePhotoLists(currentCached, list)
            photoCache[uriKey] = merged
            store.savePhotoCache(uriKey, merged)
            if (currentUri == uriKey) {
                if (!isVisiblePhotoListFrozen() && photos != merged) {
                    photos = mergePhotoLists(photos, merged)
                }
                loadingPhotos = false
            }
            cacheOverview(uriKey, merged)
        }
    }

    private fun cacheOverview(uriKey: String, list: List<Photo>) {
        val gallery = galleries.firstOrNull { it.uri.toString() == uriKey } ?: return
        val base = PhotoRepository.overviewFromPhotos(gallery, list)
        val previous = overviews[uriKey]
        val coversUnchanged = previous?.coverUris == base.coverUris && previous.coverRevisions == base.coverRevisions
        val reusableAssets = coversUnchanged &&
            previous?.postcardCoverPath?.let { File(it).isFile } == true &&
            previous?.ticketCoverPath?.let { File(it).isFile } == true &&
            previous?.ticketDominantColorArgb != null &&
            previous?.ticketColorVersion == com.punctum.gallery.data.GalleryImageCache.TICKET_COLOR_VERSION
        val immediate = if (coversUnchanged) {
            val cached = requireNotNull(previous)
            base.copy(
                postcardCoverPath = cached.postcardCoverPath,
                ticketCoverPath = cached.ticketCoverPath,
                ticketDominantColorArgb = cached.ticketDominantColorArgb,
                ticketColorVersion = cached.ticketColorVersion,
            )
        } else {
            base
        }
        updateOverviewIfChanged(uriKey, immediate)
        if (base.coverUris.isEmpty()) {
            coverBuildJobs.remove(uriKey)?.cancel()
            return
        }
        if (invitationStyle == InvitationCardStyle.REVERSAL_FILM || reusableAssets) return

        val expectedCoverUris = base.coverUris
        val expectedCoverRevisions = base.coverRevisions
        coverBuildJobs.remove(uriKey)?.cancel()
        coverBuildJobs[uriKey] = viewModelScope.launch {
            val overview = PhotoRepository.buildOverviewFromPhotos(getApplication(), gallery, list)
            val latestList = photoCache[uriKey] ?: return@launch
            val latest = PhotoRepository.overviewFromPhotos(gallery, latestList)
            if (latest.coverUris == expectedCoverUris && latest.coverRevisions == expectedCoverRevisions &&
                galleries.any { it.uri.toString() == uriKey }
            ) {
                updateOverviewIfChanged(uriKey, overview)
            }
        }
    }

    fun openSwitcher() {
        goHome()
    }

    fun goHome() {
        filmQueuedDeletionIDs = emptySet()
        queuedDetailDeletePhotos.clear()
        filmExitRequested = false
        filmExitReady = false
        gallerySortGeneration += 1
        gallerySortJob?.cancel()
        sortingPhotos = false
        detailReturnPending = false
        galleryReturnPhotoID = null
        currentUri = null
        selectedIndex = null
        showSwitcher = false
        refreshOverviews()
    }

    private fun refreshOverviews(force: Boolean = false) {
        // 先用占位卡（含名称）立即展示，再异步补全概览。
        val seeded = galleries.associate { g ->
            val key = g.uri.toString()
            key to (overviews[key] ?: GalleryOverview(g, loading = true))
        }
        overviews = seeded
        if (overviewRefreshJob?.isActive == true) {
            overviewRefreshPending = overviewRefreshPending || force || galleries.any { it.isSystemFavorites }
            return
        }
        overviewRefreshJob = viewModelScope.launch {
            try {
            val gallerySnapshot = galleries.toList()
            val memoryCacheSnapshot = photoCache.toMap()
            val cachedPhotosByGallery = withContext(Dispatchers.IO) {
                gallerySnapshot.associate { gallery ->
                    val key = gallery.uri.toString()
                    key to (memoryCacheSnapshot[key] ?: store.loadPhotoCache(key))
                }
            }

            // 每个画廊只扫描一次，并行按 EXIF 拍摄时间计算数量、跨度和前 4 张封面。
            // 已有照片复用当前元数据缓存；旧缓存按需核对 EXIF 拍摄时间。
            coroutineScope {
                gallerySnapshot.forEach { gallery ->
                    launch {
                        val key = gallery.uri.toString()
                        if (!force && !gallery.isSystemFavorites && overviews[key]?.loading == false) return@launch
                        val cached = cachedPhotosByGallery[key].orEmpty()
                        val expectedOverview = overviews[key]
                        coverBuildJobs.remove(key)?.cancel()
                        val overview = try {
                            PhotoRepository.loadOverview(getApplication(), gallery, cached,
                                includeLegacyCovers = invitationStyle != InvitationCardStyle.REVERSAL_FILM)
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (failure: Exception) {
                            Log.w("PunctumHome", "Overview refresh failed; retaining last good cover", failure)
                            return@launch
                        }
                        coverBuildJobs.remove(key)?.cancel()
                        if (galleries.any { it.uri.toString() == key } && overviews[key] == expectedOverview) {
                            updateOverviewIfChanged(key, overview)
                        }
                    }
                }
            }
            } finally {
                overviewRefreshJob = null
                if (overviewRefreshPending) {
                    overviewRefreshPending = false
                    refreshOverviews(force = true)
                }
            }
        }
    }

    private fun updateOverviewIfChanged(uriKey: String, overview: GalleryOverview) {
        val gallery = galleries.firstOrNull { it.uri.toString() == uriKey } ?: return
        val current = overview.copy(gallery = gallery)
        if (overviews[uriKey] == current) return
        overviews = overviews + (uriKey to current)
        store.saveOverview(current)
    }

    fun pauseGalleryThumbnails() {
        thumbnailWarmJobs.values.forEach { it.cancel() }
        thumbnailWarmJobs.clear()
    }

    fun warmGalleryThumbnails(firstPhotoIndex: Int, lastPhotoIndex: Int) {
        val uriKey = currentUri ?: return
        val list = photoCache[uriKey] ?: photos
        if (list.isEmpty()) return
        val from = firstPhotoIndex.coerceAtLeast(0)
        val to = (lastPhotoIndex + 8).coerceAtMost(list.lastIndex)
        if (from > to) return
        val window = list.subList(from, to + 1)
        thumbnailWarmJobs[uriKey]?.cancel()
        thumbnailWarmJobs[uriKey] = viewModelScope.launch {
            val logTag = "PunctumThumb"
            val startedAt = android.os.SystemClock.uptimeMillis()
            // Visible photos come first. Publish each completed image before warming the next.
            for ((slot, photo) in window.withIndex()) {
                val path = GalleryImageCache.ensureThumbnail(getApplication(), uriKey, photo.uri)
                    ?: continue
                val current = photoCache[uriKey] ?: return@launch
                val updated = withContext(Dispatchers.Default) {
                    val index = current.indexOfFirst { it.uri == photo.uri }
                    if (index < 0 || current[index].thumbnailPath == path) null
                    else current.toMutableList().apply {
                        this[index] = current[index].copy(thumbnailPath = path)
                    }.toList()
                } ?: continue
                // Never restore a stale list after a concurrent deletion, refresh or removal.
                if (photoCache[uriKey] !== current) continue
                photoCache[uriKey] = updated
                store.savePhotoCache(uriKey, updated)
                if (currentUri == uriKey && !isVisiblePhotoListFrozen()) {
                    photos = applyMoveTombstones(uriKey, updated)
                }
                if (Log.isLoggable(logTag, Log.DEBUG)) {
                    Log.d(logTag, "hq-ready slot=$slot elapsedMs=${android.os.SystemClock.uptimeMillis() - startedAt}")
                }
            }
            val latest = photoCache[uriKey] ?: return@launch
            withContext(Dispatchers.IO) {
                GalleryImageCache.trimGalleryThumbnails(getApplication(), uriKey, latest)
            }
        }
    }

    fun warmDetailImages(centerIndex: Int) {
        com.punctum.gallery.data.DetailImagePipeline.warm(getApplication(), photos, centerIndex, radius = 5)
    }

    fun warmVisibleDetailImages(first: Int, last: Int) {
        if (selectedIndex == null) com.punctum.gallery.data.DetailImagePipeline.warmVisible(getApplication(), photos, first, last)
    }

    fun pauseVisibleDetailImages() { com.punctum.gallery.data.DetailImagePipeline.pauseVisible() }

    /** All thumbnail lists ask before changing selection, visibility or media. */
    fun deletePhoto(photo: Photo) {
        if (listDeletionInProgress || filmDeletionInProgress || pendingListDeleteConfirmation != null ||
            pendingDetailDeleteConfirmation != null) return
        pendingListDeleteConfirmation = photo
    }

    fun cancelListDeletion() { pendingListDeleteConfirmation = null }

    fun confirmListDeletion() {
        val photo = pendingListDeleteConfirmation ?: return
        pendingListDeleteConfirmation = null
        listDeletionInProgress = true
        markDeleting(photo)
        removePhotoFromState(photo)
        performDetailDelete(listOf(photo))
    }

    fun queueDetailDeletion(photo: Photo) {
        if (queuedDetailDeletePhotos.none { it.uri == photo.uri }) {
            queuedDetailDeletePhotos += photo
        }
    }

    fun queueFilmDeletion(photo: Photo) {
        if (filmDeletionInProgress) return
        queueDetailDeletion(photo)
        filmQueuedDeletionIDs = filmQueuedDeletionIDs + photo.uri.toString()
    }

    /** Keep the gallery alive until the batch and any system permission flow finish. */
    fun requestFilmGalleryExit(): Boolean {
        if (filmDeletionInProgress) return false
        val pending = queuedDetailDeletePhotos.distinctBy { it.uri }
        if (pending.isEmpty()) return true
        filmExitRequested = true
        pendingDetailDeleteConfirmation = pending
        return false
    }

    fun consumeFilmExit() { filmExitReady = false }

    private fun finishFilmDeletion(success: Boolean) {
        if (listDeletionInProgress && !success) homeToast = "删除未完成，照片已保留"
        listDeletionInProgress = false
        if (!filmExitRequested) return
        filmExitRequested = false
        filmDeletionInProgress = false
        filmQueuedDeletionIDs = emptySet()
        queuedDetailDeletePhotos.clear()
        filmExitReady = success
        if (!success) homeToast = "删除未完成，未删除的项目已保留"
    }

    fun confirmDetailDeletion() {
        val photosToDelete = pendingDetailDeleteConfirmation ?: return
        pendingDetailDeleteConfirmation = null
        if (filmExitRequested) filmDeletionInProgress = true
        photosToDelete.forEach(::markDeleting)
        removePhotosFromState(photosToDelete)
        performDetailDelete(photosToDelete)
    }

    fun cancelDetailDeletion() {
        if (pendingDetailDeleteConfirmation == null) return
        pendingDetailDeleteConfirmation = null
        if (filmExitRequested) {
            filmExitRequested = false
            filmQueuedDeletionIDs = emptySet()
            queuedDetailDeletePhotos.clear()
            filmExitReady = true
        }
    }

    private fun performDetailDelete(photosToDelete: List<Photo>) {
        viewModelScope.launch {
            val gallery = currentGallery
            if (gallery == null) {
                restorePhotosToState(photosToDelete)
                finishFilmDeletion(false)
                return@launch
            }
            when (
                val result = PhotoRepository.deletePhotos(
                    getApplication(),
                    gallery.uri,
                    photosToDelete,
                )
            ) {
                PhotoRepository.DeleteResult.Deleted -> finishFilmDeletion(true)
                PhotoRepository.DeleteResult.NeedsMediaManagementPermission -> {
                    pendingDeletePhotos = photosToDelete
                    pendingMediaManagementPermission = true
                }
                PhotoRepository.DeleteResult.Failed -> {
                    restorePhotosToState(photosToDelete)
                    finishFilmDeletion(false)
                }
                is PhotoRepository.DeleteResult.NeedsUserAction -> {
                    pendingDeletePhotos = result.pendingUris?.let { pendingUris ->
                        photosToDelete.filter { it.uri in pendingUris }
                    } ?: photosToDelete
                    pendingDeleteConfirmation = result.pendingIntent
                }
                is PhotoRepository.DeleteResult.PartialFailure -> {
                    restorePhotosToState(
                        photosToDelete.filter { it.uri in result.undeletedUris },
                    )
                    finishFilmDeletion(false)
                }
            }
        }
    }

    fun onMediaManagementPermissionHandled(granted: Boolean) {
        val photos = pendingDeletePhotos
        pendingDeletePhotos = emptyList()
        pendingMediaManagementPermission = false
        if (photos.isEmpty()) return
        if (granted) {
            performDetailDelete(photos)
        } else {
            restorePhotosToState(photos)
            finishFilmDeletion(false)
        }
    }

    fun onDeleteConfirmationHandled(confirmed: Boolean) {
        val photos = pendingDeletePhotos
        pendingDeletePhotos = emptyList()
        pendingDeleteConfirmation = null
        if (!confirmed && photos.isNotEmpty()) {
            restorePhotosToState(photos)
        }
        finishFilmDeletion(confirmed)
    }

    fun movePhoto(photo: Photo, destination: SystemAlbum) {
        if (destination.uri.toString() == currentUri) return
        val queuedUris = queuedDetailDeletePhotos.map { it.uri }.toSet()
        val visiblePhotos = photos.filterNot { it.uri in queuedUris }
        val index = visiblePhotos.indexOfFirst { it.uri == photo.uri }
        val next = if (index >= 0) visiblePhotos.getOrNull(index + 1) else null
        moveInProgress = photo
        viewModelScope.launch {
            when (val result = PhotoRepository.movePhoto(getApplication(), photo, destination)) {
                PhotoRepository.MoveResult.Moved -> {
                    if (currentUri == SystemFavorites.KEY) {
                        // Moving the file does not remove its favorite flag.
                        cacheMovedPhoto(photo, destination)
                        moveInProgress = null
                        homeToast = "该项目已移动到 ${destination.displayName}"
                        refreshCurrentData()
                    } else {
                        markMovedFrom(currentUri, photo)
                        completedMove = CompletedPhotoMove(photo, destination, next)
                    }
                }
                PhotoRepository.MoveResult.SameAlbum ->
                    moveInProgress = null
                is PhotoRepository.MoveResult.NeedsUserAction -> {
                    moveInProgress = null
                    pendingMovePhoto = photo
                    pendingMoveDestination = destination
                    pendingMoveConfirmation = result.pendingIntent
                }
                PhotoRepository.MoveResult.Failed -> {
                    moveInProgress = null
                    moveError = "移动失败，请稍后重试"
                }
            }
        }
    }

    fun onMoveConfirmationHandled(confirmed: Boolean) {
        val photo = pendingMovePhoto
        val destination = pendingMoveDestination
        pendingMovePhoto = null
        pendingMoveDestination = null
        pendingMoveConfirmation = null
        if (confirmed && photo != null && destination != null) {
            movePhoto(photo, destination)
        }
    }

    fun acknowledgeCompletedMove() {
        val move = completedMove ?: return
        removePhotoFromState(move.photo)
        if (photos.isEmpty()) {
            homeToast = "该项目已移动到 ${move.destination.displayName}"
        }
        cacheMovedPhoto(move.photo, move.destination)
        moveInProgress = null
        completedMove = null
    }

    private fun cacheMovedPhoto(photo: Photo, destination: SystemAlbum) {
        val destKey = destination.uri.toString()
        if (galleries.any { it.uri.toString() == destKey }) {
            clearMovedInto(destKey, photo)
            val destList = ((photoCache[destKey] ?: store.loadPhotoCache(destKey)) + photo)
                .distinctBy { it.uri }
                .sortedWith(sortOrder(destKey).comparator())
            photoCache[destKey] = destList
            store.savePhotoCache(destKey, destList)
            cacheOverview(destKey, destList)
        }
    }

    private fun mergePhotoLists(current: List<Photo>, incoming: List<Photo>): List<Photo> {
        return mergeOrderedItems(current, incoming) { it.uri }
    }

    private fun removePhotoFromState(photo: Photo) {
        val uriKey = currentUri ?: return
        val updated = photos.filterNot { it.uri == photo.uri }
        photos = updated
        photoCache[uriKey] = updated
        store.savePhotoCache(uriKey, updated)
        cacheOverview(uriKey, updated)
        selectedIndex = selectedIndex?.let { index ->
            when {
                updated.isEmpty() -> null
                index >= updated.size -> updated.lastIndex
                else -> index
            }
        }
    }

    private fun removePhotosFromState(photosToRemove: List<Photo>) {
        val uriKey = currentUri ?: return
        val removedUris = photosToRemove.map { it.uri }.toSet()
        if (removedUris.isEmpty()) return
        val updated = photos.filterNot { it.uri in removedUris }
        photos = updated
        photoCache[uriKey] = updated
        store.savePhotoCache(uriKey, updated)
        cacheOverview(uriKey, updated)
    }

    private fun restorePhotosToState(photosToRestore: List<Photo>) {
        if (photosToRestore.isEmpty()) return
        photosToRestore.forEach(::clearDeleting)
        val uriKey = currentUri ?: return
        val restored = (photos + photosToRestore)
            .distinctBy { it.uri }
            .sortedWith(sortOrder(uriKey).comparator())
        photos = restored
        photoCache[uriKey] = restored
        store.savePhotoCache(uriKey, restored)
        cacheOverview(uriKey, restored)
    }

    // Keep the pager stable when the user unmarks the current (even last) favorite.
    // They can still change their mind until they return to the list.
    private fun isVisiblePhotoListFrozen(): Boolean =
        moveInProgress != null || completedMove != null ||
            (currentUri == SystemFavorites.KEY && selectedIndex != null)

    private fun visiblePhotosForGallery(uriKey: String, list: List<Photo>): List<Photo> =
        excludeHeldMove(
            applyMoveTombstones(
                uriKey,
                applyDeleteTombstones(list.distinctBy { it.uri }),
            ),
            uriKey,
        )

    private fun excludeHeldMove(list: List<Photo>, uriKey: String): List<Photo> {
        if (uriKey != currentUri) return list
        val heldUri = completedMove?.photo?.uri ?: return list
        return list.filterNot { it.uri == heldUri }
    }

    private fun markMovedFrom(uriKey: String?, photo: Photo) {
        if (uriKey.isNullOrBlank()) return
        val until = System.currentTimeMillis() + MOVE_TOMBSTONE_MILLIS
        moveTombstones[moveTombstoneUriKey(uriKey, photo)] = until
        moveTombstones[moveTombstoneIdentityKey(uriKey, photo)] = until
    }

    private fun clearMovedInto(uriKey: String, photo: Photo) {
        moveTombstones.remove(moveTombstoneUriKey(uriKey, photo))
        moveTombstones.remove(moveTombstoneIdentityKey(uriKey, photo))
    }

    private fun applyMoveTombstones(uriKey: String, list: List<Photo>): List<Photo> {
        val now = System.currentTimeMillis()
        moveTombstones.entries.removeIf { it.value <= now }
        if (moveTombstones.isEmpty()) return list
        return list.filterNot { photo ->
            moveTombstones.containsKey(moveTombstoneUriKey(uriKey, photo)) ||
                moveTombstones.containsKey(moveTombstoneIdentityKey(uriKey, photo))
        }
    }

    private fun moveTombstoneUriKey(uriKey: String, photo: Photo): String =
        "$uriKey|uri|${photo.uri}"

    private fun moveTombstoneIdentityKey(uriKey: String, photo: Photo): String =
        "$uriKey|id|${photoFileIdentity(photo)}"

    private fun markDeleting(photo: Photo) {
        val now = System.currentTimeMillis()
        deleteTombstones[photo.uri.toString()] = now + DELETE_TOMBSTONE_MILLIS
        deleteTombstones[photoSignature(photo)] = now + DELETE_TOMBSTONE_MILLIS
    }

    private fun clearDeleting(photo: Photo) {
        deleteTombstones.remove(photo.uri.toString())
        deleteTombstones.remove(photoSignature(photo))
    }

    private fun applyDeleteTombstones(list: List<Photo>): List<Photo> {
        val now = System.currentTimeMillis()
        deleteTombstones.entries.removeIf { it.value <= now }
        if (deleteTombstones.isEmpty()) return list
        return list.filterNot { photo ->
            deleteTombstones.containsKey(photo.uri.toString()) ||
                deleteTombstones.containsKey(photoSignature(photo))
        }
    }

    private fun photoSignature(photo: Photo): String =
        "${photo.name}|${photo.fileSizeBytes}|${photo.modifiedMillis}"

    private fun photoFileIdentity(photo: Photo): String =
        "${photo.name}|${photo.fileSizeBytes}"

    fun closeSwitcher() { showSwitcher = false }

    fun openDetail(index: Int) {
        if (sortingPhotos) return
        queuedDetailDeletePhotos.clear()
        galleryReturnPhotoID = null
        detailReturnPending = false
        photos.getOrNull(index)?.let(::recordDetailPhoto)
        warmDetailImages(index)
        selectedIndex = index
    }

    fun closeDetail() {
        if (detailReturnPending) return
        val pending = queuedDetailDeletePhotos.distinctBy { it.uri }
        galleryReturnPhotoID = galleryReturnPhoto(
            photos.map { it.uri.toString() }, lastViewedPhotoID, lastViewedPhotoIndex,
            pending.map { it.uri.toString() }.toSet(),
        )
        detailReturnPending = true
        if (galleryReturnPhotoID == null) finishDetailReturn()
    }

    fun finishDetailReturn() {
        if (!detailReturnPending) return
        detailReturnPending = false
        selectedIndex = null
        com.punctum.gallery.data.DetailImagePipeline.pause()
        if (currentUri == SystemFavorites.KEY) {
            photoCache[SystemFavorites.KEY]?.let { photos = it }
            photoRefreshJobs.remove(SystemFavorites.KEY)?.cancel()
            refreshPhotos(SystemFavorites.KEY)
        }
        val pending = queuedDetailDeletePhotos.distinctBy { it.uri }
        queuedDetailDeletePhotos.clear()
        if (pending.isNotEmpty()) pendingDetailDeleteConfirmation = pending
    }

    fun clearMoveError() { moveError = null }

    private fun sortOrder(uriKey: String): PhotoSortOrder =
        galleries.firstOrNull { it.uri.toString() == uriKey }?.sortOrder ?: PhotoSortOrder.CAPTURE

    private fun sortPhotos(uriKey: String, list: List<Photo>): List<Photo> =
        list.sortedWith(sortOrder(uriKey).comparator())

    fun togglePhotoSort() {
        val gallery = currentGallery ?: return
        if (loadingPhotos || sortingPhotos || selectedIndex != null) return
        if (store.consumePhotoSortHint()) {
            homeToast = PHOTO_SORT_HINT
        }
        val uriKey = gallery.uri.toString()
        val next = gallery.sortOrder.next()
        val source = photos
        pauseGalleryThumbnails()
        photoRefreshJobs.remove(uriKey)?.cancel()
        dataRefreshJob?.cancel()
        sortingPhotos = true
        val generation = ++gallerySortGeneration
        gallerySortJob = viewModelScope.launch {
            try {
                val ordered = withContext(Dispatchers.Default) { source.sortedWith(next.comparator()) }
                if (currentUri != uriKey || generation != gallerySortGeneration) return@launch
                galleries = galleries.map { if (it.uri.toString() == uriKey) it.copy(sortOrder = next) else it }
                store.saveGalleries(galleries)
                galleryReturnPhotoID = null
                photos = ordered
                photoCache[uriKey] = ordered
                store.savePhotoCache(uriKey, ordered)
                cacheOverview(uriKey, ordered)
            } finally {
                if (generation == gallerySortGeneration) sortingPhotos = false
            }
        }
    }

    companion object {
        const val PHOTO_SORT_HINT = "可切换按「拍摄时间」或「编辑时间」排序"
        private const val DELETE_TOMBSTONE_MILLIS = 120_000L
        private const val MOVE_TOMBSTONE_MILLIS = 45_000L
        private val HOME_SUBTITLES = listOf(
            "每一个画廊，都是你来时的路",
            "那些感动你的，那些你凝望的",
            "摄影的第一课：所有平凡都藏着神迹",
            "将流逝的时间，翻译成凝固的瞬间",
            "昧旦启明，蓄势新篇",
            "别想太多，先按快门",
            "影像不是记录，是诠释",
            "相机只是工具，心灵才是真正的镜头",
            "光影交错瞬间，捕捉爱与自由的轮廓",
            "慢门流淌时光，瞬间即是永恒",
            "取景框里的世界，比双眼更温柔",
            "追光者，终成为光",
            "按下快门的勇气，比技巧更珍贵",
            "光轨划过暗房，向流星写下情书",
            "镜头，比情话更擅长说永远",
            "观止，关心每一幅照片被重新看见的时刻",
            "每一次回望，都重新感受影像的重量",
            "光落下的地方，故事开始显影",
            "时间经过镜头，留下自己的形状",
            "有些瞬间，只肯向镜头坦白",
            "把今日的光，留给明日回望",
            "取景，是与世界交换目光",
            "看见之前，先学会凝望",
            "一张照片，一次与时间的重逢",
            "光穿过人间，也穿过你",
            "留住一束光，也留住当时的自己",
            "把平凡看久一点，奇迹就会显影",
            "有些光，只在回望时抵达",
            "总有一处细节，替整张照片说话",
            "那一眼的心动，值得再看一眼",
            "拍下一个人，也拍下你看他的方式",
            "想不明白的时候，出去拍一张",
        )
    }
}

data class CompletedPhotoMove(
    val photo: Photo,
    val destination: SystemAlbum,
    val nextPhoto: Photo?,
)
