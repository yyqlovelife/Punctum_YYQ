import Foundation
import Photos
import SwiftUI

@MainActor
final class GalleryViewModel: NSObject, ObservableObject, PHPhotoLibraryChangeObserver {
    @Published private(set) var galleries: [PunctumGallery]
    @Published private(set) var overviews: [String: GalleryOverview] = [:]
    @Published private(set) var photos: [PhotoItem] = []
    @Published private(set) var isSortingPhotos = false
    static let photoSortHint = """
    可在以下三种模式之间切换图片顺序

    拍摄：按真实拍摄时间排序
    编辑：按编辑过的保存时间排序
    同步：按系统相册自定义的位置排序
    """
    @Published private(set) var isLoading = false
    @Published var currentGalleryID: String?
    @Published var showSwitcher = false
    @Published var showAlbumPicker = false
    @Published var detailIndex: Int? {
        didSet {
            guard oldValue != nil, detailIndex == nil else { return }
            pendingDetailClose = nil
            galleryReturnTargetID = nil
            favorites.endVisit()
            if libraryDirty { scheduleRefresh() }
        }
    }
    @Published var detailVisible = false
    @Published private(set) var galleryReturnTargetID: String?
    @Published var galleryReadyID: String?
    @Published private(set) var detailSession = UUID()
    private var detailEntryVisibleIDs: Set<String> = []
    private var pendingDetailClose: (() -> Void)?
    @Published private(set) var detailInitialMetadata: PhotoMetadata?
    @Published var invitationStyle: InvitationCardStyle
    @Published var permissionMessage: String?
    @Published var transientMessage: String?
    @Published var pendingDeletionRequest: PendingPhotoDeletion?
    @Published var pendingHomeScrollID: String?

    @Published private(set) var homeSubtitle: String

    func shuffleHomeSubtitle() {
        if let next = Self.homeSubtitles.filter({ $0 != homeSubtitle }).randomElement() {
            homeSubtitle = next
        }
    }

    private let store: GalleryStore
    private let library: PhotoLibraryService
    let favorites: PhotoFavorites
    private let imageCache: GalleryImageCache
    private var overviewSnapshots: [String: GalleryOverviewSnapshot]
    private var snapshotSaveTask: Task<Void, Never>?
    private var coverBuildTasks: [String: Task<Void, Never>] = [:]
    private var expectedCoverIDs: [String: [String]] = [:]
    private var deleteTombstones = PhotoDeletionTombstones()
    private var hiddenAssetIDs: [String: Set<String>]
    private var overviewTasks: [String: Task<Void, Never>] = [:]
    private var changeToken: PHPersistentChangeToken?
    private var libraryDirty = false
    private var resumeInterruptedWork = false
    private var resumeTask: Task<Void, Never>?
    private var tombstoneCleanupTask: Task<Void, Never>?
    private var refreshGeneration = 0
    private var allRefreshTask: Task<Void, Never>?
    private var refreshTask: Task<Void, Never>?
    private var gallerySelectionTask: Task<Void, Never>?
    private var visibleGalleryRefreshTask: Task<Void, Never>?
    private var visibleGalleryRefreshRequested = false
    private var visibleGalleryRefreshGeneration = 0
    private var lastKnownAuthorization = PHPhotoLibrary.authorizationStatus(for: .readWrite)
    private var unavailableGalleryIDs = Set<String>()
    private var galleryFetchNextIndex = 0
    @Published private(set) var galleryFetchExhausted = true
    private var isLoadingMorePhotos = false
    @Published private(set) var isDeletingPhotos = false
    private var isApplicationActive = true

    private static let deleteTombstoneDuration: TimeInterval = 120
    private static let galleryPageCount = 80
    private var screenPixels: CGFloat { UIScreen.main.bounds.width * UIScreen.main.scale }

    var currentGallery: PunctumGallery? {
        guard let currentGalleryID else { return nil }
        return galleries.first { $0.id == currentGalleryID }
    }

    override convenience init() {
        self.init(store: GalleryStore(), library: .shared, imageCache: .shared)
    }

    init(
        store: GalleryStore,
        library: PhotoLibraryService,
        imageCache: GalleryImageCache,
        startLibraryUpdates: Bool = true
    ) {
        self.store = store
        self.library = library
        self.favorites = PhotoFavorites(read: library.favoriteValue, write: library.setFavorite)
        self.imageCache = imageCache
        self.galleries = store.loadGalleries()
        self.overviewSnapshots = store.loadOverviewSnapshots()
        self.hiddenAssetIDs = store.loadHiddenAssetIDs()
        self.invitationStyle = store.loadInvitationStyle()
        self.homeSubtitle = Self.homeSubtitles.randomElement() ?? Self.homeSubtitles[0]
        super.init()
        if let override = Self.launchStyleOverride() {
            invitationStyle = override
            store.saveInvitationStyle(override)
        }
        hydrateOverviewSnapshots()
        guard startLibraryUpdates else { return }
        PHPhotoLibrary.shared().register(self)
        Task { [weak self] in
            guard let self else { return }
            // Give the cached home screen a frame before starting Photos work.
            try? await Task.sleep(for: .milliseconds(100))
            if self.library.authorizationStatus == .notDetermined {
                _ = await self.library.requestAuthorization()
                self.hydrateOverviewSnapshots()
            }
            Task { [weak self] in await self?.hydrateCachedCovers() }
            await CaptureDateIndex.shared.loadIfNeeded()
            self.refreshAll()
            await LivePhotoSeeder.seedIfNeeded()
        }
        if ProcessInfo.processInfo.arguments.contains("-openFirstGallery") {
            DispatchQueue.main.async { [weak self] in
                guard let self, let first = self.galleries.first else { return }
                self.selectGallery(first.id)
            }
        }
        if ProcessInfo.processInfo.arguments.contains("-openFirstDetail") {
            Task { [weak self] in
                try? await Task.sleep(nanoseconds: 1_200_000_000)
                await MainActor.run {
                    guard let self, let first = self.galleries.first else { return }
                    self.selectGallery(first.id)
                }
                for _ in 0..<8 {
                    try? await Task.sleep(nanoseconds: 400_000_000)
                    let ready = await MainActor.run { self?.photos.isEmpty == false }
                    if ready == true { break }
                }
                guard let photo = await MainActor.run(body: { self?.photos.first }) else { return }
                let metadata = await MetadataService.shared.metadata(for: photo)
                await MainActor.run {
                    if let galleryID = self?.currentGalleryID {
                        self?.openDetail(photoID: photo.id, in: galleryID, metadata: metadata)
                    }
                }
            }
        }
        if ProcessInfo.processInfo.arguments.contains("-openAlbumPicker") {
            DispatchQueue.main.async { [weak self] in
                self?.requestAlbumPicker()
            }
        }
    }

    private static func launchStyleOverride() -> InvitationCardStyle? {
        let args = ProcessInfo.processInfo.arguments
        if let index = args.firstIndex(of: "-punctumStyle"), args.indices.contains(index + 1) {
            return InvitationCardStyle(rawValue: args[index + 1])
        }
        if let combined = args.first(where: { $0.hasPrefix("-punctumStyle=") }) {
            return InvitationCardStyle(rawValue: String(combined.dropFirst("-punctumStyle=".count)))
        }
        if let env = ProcessInfo.processInfo.environment["PUNCTUM_STYLE"] {
            return InvitationCardStyle(rawValue: env)
        }
        return nil
    }

    func requestAlbumPicker() {
        Task {
            let status: PHAuthorizationStatus
            if library.authorizationStatus == .notDetermined {
                status = await library.requestAuthorization()
            } else {
                status = library.authorizationStatus
            }
            switch status {
            case .authorized, .limited:
                showAlbumPicker = true
            case .denied, .restricted:
                permissionMessage = "请在系统设置中允许 Punctum 访问照片后使用"
            case .notDetermined:
                break
            @unknown default:
                permissionMessage = "暂时无法访问系统照片"
            }
        }
    }

    func addAlbum(_ option: AlbumOption) {
        addAlbums([option])
    }

    func addAlbums(_ options: [AlbumOption]) {
        let existing = Set(galleries.map(\.id))
        let insertAt = galleries.count
        let added = options.compactMap { option -> PunctumGallery? in
            guard !existing.contains(option.id) else { return nil }
            return PunctumGallery(id: option.id, displayName: option.title)
        }
        if !added.isEmpty {
            galleries.append(contentsOf: added)
            persistGalleries()
            pendingHomeScrollID = galleries[insertAt].id
            for gallery in added { refreshOverview(for: gallery) }
        }
        showAlbumPicker = false
        currentGalleryID = nil
        showSwitcher = true
        detailIndex = nil
        transientMessage = "添加完成"
    }

    func dismissPhotoSortHint() {
        if transientMessage == Self.photoSortHint { transientMessage = nil }
    }

    private func cancelVisibleGalleryRefresh() {
        visibleGalleryRefreshGeneration += 1
        visibleGalleryRefreshTask?.cancel()
        visibleGalleryRefreshTask = nil
        visibleGalleryRefreshRequested = false
    }

    func selectGallery(_ id: String) {
        dismissPhotoSortHint()
        guard library.authorizationStatus == .authorized || library.authorizationStatus == .limited else {
            permissionMessage = "请在系统设置中允许观止访问照片"
            return
        }
        if unavailableGalleryIDs.contains(id), library.collection(localIdentifier: id) == nil {
            if library.authorizationStatus == .limited {
                permissionMessage = "请允许观止完全访问照片，再打开这个图集"
            } else {
                transientMessage = "暂时无法读取这个图集"
            }
            return
        }
        cancelVisibleGalleryRefresh()
        guard let gallery = galleries.first(where: { $0.id == id }) else { return }
        isSortingPhotos = false
        gallerySelectionTask?.cancel()
        library.unpinCaptureOrder()
        library.pauseIndexing(except: id)
        for key in Array(overviewTasks.keys) where key != id {
            overviewTasks.removeValue(forKey: key)?.cancel()
        }
        coverBuildTasks.values.forEach { $0.cancel() }
        coverBuildTasks.removeAll()
        let switching = currentGalleryID != id
        Task { await CaptureDateIndex.shared.prioritizeThumbnails() }
        // The covers are the first four photos only for capture order. Start
        // local work during the transition, never block navigation on a bitmap.
        if switching, gallery.sortOrder == .capture, let covers = overviews[id]?.covers, !covers.isEmpty {
            GalleryThumbnails.shared.prime(covers, pixelWidth: screenPixels)
        }
        currentGalleryID = id
        showSwitcher = false
        galleryReadyID = id
        detailIndex = nil
        if switching {
            photos = []
            isLoading = true
        }
        gallerySelectionTask = Task { [weak self] in
            guard let self, !Task.isCancelled else { return }
            async let checkpoint: Void = self.primeChangeToken()
            guard !Task.isCancelled, let update = await self.prepareVisit(for: gallery),
                  !Task.isCancelled, self.currentGalleryID == id, !self.showSwitcher else { return }
            self.gallerySelectionTask = nil
            if self.detailIndex != nil || self.pendingDeletionRequest != nil || self.isDeletingPhotos {
                self.requestVisibleGalleryRefresh()
                return
            }
            self.install(update, for: gallery, entering: true)
            self.refreshVisibleGalleryIfNeeded()
            await checkpoint
        }
    }

    func openSwitcher() {
        dismissPhotoSortHint()
        cancelVisibleGalleryRefresh()
        isSortingPhotos = false
        gallerySelectionTask?.cancel()
        gallerySelectionTask = nil
        library.unpinCaptureOrder()
        GalleryThumbnails.shared.stopPreheating()
        detailIndex = nil
        showSwitcher = true
        refreshAll()
    }

    func closeSwitcher() {
        showSwitcher = false
    }

    func togglePhotoSort() {
        guard var gallery = currentGallery, !isLoading, !isSortingPhotos,
              detailIndex == nil, !isDeletingPhotos, pendingDeletionRequest == nil else { return }
        if store.consumePhotoSortHint() { transientMessage = Self.photoSortHint }
        gallery.sortOrder = gallery.sortOrder.next
        cancelVisibleGalleryRefresh()
        gallerySelectionTask?.cancel()
        isSortingPhotos = true
        gallerySelectionTask = Task { [weak self] in
            guard let self, let update = await prepareVisit(for: gallery),
                  !Task.isCancelled, currentGalleryID == gallery.id, !showSwitcher,
                  let index = galleries.firstIndex(where: { $0.id == gallery.id }) else { return }
            galleries[index].sortOrder = gallery.sortOrder
            persistGalleries()
            galleryReturnTargetID = nil
            gallerySelectionTask = nil
            install(update, for: gallery, entering: true)
            isSortingPhotos = false
            refreshVisibleGalleryIfNeeded()
        }
    }

    func toggleInvitationStyle() {
        invitationStyle.toggle()
        store.saveInvitationStyle(invitationStyle)
    }

    func renameGallery(_ gallery: PunctumGallery, to newName: String) {
        let trimmed = newName.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty,
              let index = galleries.firstIndex(where: { $0.id == gallery.id }) else { return }
        galleries[index].displayName = trimmed
        persistGalleries()
        refreshOverview(for: galleries[index])
    }

    func moveGallery(from source: Int, to destination: Int) {
        guard galleries.indices.contains(source), galleries.indices.contains(destination), source != destination else { return }
        let gallery = galleries.remove(at: source)
        galleries.insert(gallery, at: destination)
        persistGalleries()
    }

    func removeGallery(at index: Int) {
        guard galleries.indices.contains(index) else { return }
        let removed = galleries.remove(at: index)
        unavailableGalleryIDs.remove(removed.id)
        coverBuildTasks.removeValue(forKey: removed.id)?.cancel()
        expectedCoverIDs.removeValue(forKey: removed.id)
        overviewSnapshots.removeValue(forKey: removed.id)
        overviews.removeValue(forKey: removed.id)
        if currentGalleryID == removed.id {
            cancelVisibleGalleryRefresh()
            isSortingPhotos = false
            gallerySelectionTask?.cancel()
            gallerySelectionTask = nil
            library.unpinCaptureOrder()
            currentGalleryID = nil
            photos = []
            detailIndex = nil
            showSwitcher = false
        }
        persistGalleries()
        store.saveOverviewSnapshots(overviewSnapshots)
    }

    func openDetail(at index: Int, metadata: PhotoMetadata, entryVisibleIDs: Set<String> = []) {
        guard photos.indices.contains(index), let currentGalleryID else { return }
        openDetail(photoID: photos[index].id, in: currentGalleryID, metadata: metadata, entryVisibleIDs: entryVisibleIDs)
    }

    func openDetail(photoID: String, in galleryID: String, metadata: PhotoMetadata, entryVisibleIDs: Set<String> = []) {
        guard !isSortingPhotos, !showSwitcher, detailIndex == nil,
              !isDeletingPhotos, pendingDeletionRequest == nil,
              let index = GalleryPhotoSelection.index(
                for: photoID, in: photos, expectedGalleryID: galleryID, currentGalleryID: currentGalleryID
              ) else { return }
        dismissPhotoSortHint()
        // Freeze the visit snapshot before opening detail. A foreground fetch that
        // finishes later must not replace the pager's order halfway through a visit.
        if visibleGalleryRefreshTask != nil {
            visibleGalleryRefreshGeneration += 1
            visibleGalleryRefreshTask?.cancel()
            visibleGalleryRefreshTask = nil
            visibleGalleryRefreshRequested = true
        }
        if let gallery = currentGallery { library.pinCaptureOrder(for: gallery) }
        detailEntryVisibleIDs = entryVisibleIDs.isEmpty ? [photos[index].id] : entryVisibleIDs
        galleryReturnTargetID = nil
        var transaction = Transaction()
        transaction.disablesAnimations = true
        withTransaction(transaction) {
            detailInitialMetadata = metadata
            detailVisible = false
            detailSession = UUID()
            detailIndex = index
        }
    }

    typealias DetailDismissal = (String?, @escaping () -> Void) -> Void

    func closeDetail(pendingPhotos: [PhotoItem], viewedID: String?, fallbackIndex: Int,
                     animate: DetailDismissal? = nil) {
        guard detailVisible, pendingDetailClose == nil else { return }
        let targetID = GalleryReturnPosition.targetID(
            ids: photos.map(\.id), viewedID: viewedID, fallbackIndex: fallbackIndex,
            excluding: Set(pendingPhotos.map(\.id))
        )
        let session = detailSession
        let dismiss = { [weak self] in
            guard let self, self.detailSession == session, self.detailIndex != nil else { return }
            self.detailVisible = false
            let finish = { [weak self] in
                guard let self, self.detailSession == session, self.detailIndex != nil else { return }
                self.finishClosingDetail(pendingPhotos: pendingPhotos)
            }
            if let animate { animate(targetID, finish) } else { finish() }
        }
        if let targetID,
           GalleryReturnPosition.shouldCenter(targetID, entryVisibleIDs: detailEntryVisibleIDs) {
            pendingDetailClose = dismiss
            galleryReturnTargetID = targetID
            Task { [weak self] in
                try? await Task.sleep(for: .milliseconds(300))
                guard let self, self.detailSession == session,
                      self.galleryReturnTargetID == targetID else { return }
                self.finishGalleryReturnPositioning(targetID)
            }
            return
        }
        dismiss()
    }

    func finishGalleryReturnPositioning(_ targetID: String) {
        guard galleryReturnTargetID == targetID else { return }
        galleryReturnTargetID = nil
        let dismiss = pendingDetailClose
        pendingDetailClose = nil
        dismiss?()
    }

    func revealDetail() { detailVisible = true }

    private func finishClosingDetail(pendingPhotos: [PhotoItem]) {
        // Keep the gallery visit snapshot after returning from detail.
        detailIndex = nil
        detailInitialMetadata = nil
        detailEntryVisibleIDs = []
        guard !pendingPhotos.isEmpty else {
            refreshVisibleGalleryIfNeeded()
            return
        }

        var seen = Set<String>()
        let uniquePhotos = pendingPhotos.filter { seen.insert($0.id).inserted }
        pendingDeletionRequest = PendingPhotoDeletion(photos: uniquePhotos)
    }

    func cancelPendingDeletion(_ request: PendingPhotoDeletion) {
        guard pendingDeletionRequest?.id == request.id else { return }
        pendingDeletionRequest = nil
        refreshVisibleGalleryIfNeeded()
    }

    func confirmPendingDeletion(_ request: PendingPhotoDeletion) {
        guard pendingDeletionRequest?.id == request.id, !isDeletingPhotos else { return }
        isDeletingPhotos = true
        refreshTask?.cancel()
        refreshGeneration += 1
        allRefreshTask?.cancel()
        cancelOverviewWork()
        pendingDeletionRequest = nil
        Task {
            do {
                defer {
                    isDeletingPhotos = false
                    refreshVisibleGalleryIfNeeded()
                    if isApplicationActive { scheduleRefresh() }
                }
                try await library.delete(request.photos)
                markLibraryChanged()
                markDeleting(request.photos)
                let ids = Set(request.photos.map(\.id))
                var transaction = Transaction(); transaction.disablesAnimations = true
                withTransaction(transaction) { photos.removeAll { ids.contains($0.id) } }
                updateCurrentOverview()
            } catch {
                clearTombstones(for: request.photos)
                let photosError = error as NSError
                if photosError.domain != PHPhotosErrorDomain ||
                    photosError.code != PHPhotosError.userCancelled.rawValue {
                    transientMessage = error.localizedDescription
                }
                requestVisibleGalleryRefresh()
            }
        }
    }

    func commitComparisonDeletion(_ photo: PhotoItem) {
        markLibraryChanged()
        markDeleting([photo])
        var transaction = Transaction(); transaction.disablesAnimations = true
        withTransaction(transaction) {
            photos.removeAll { $0.id == photo.id }
            if photos.isEmpty { detailIndex = nil }
            else if let detailIndex { self.detailIndex = min(detailIndex, photos.count - 1) }
        }
        updateCurrentOverview()
    }

    func deletePhoto(_ photo: PhotoItem) {
        guard !isDeletingPhotos, pendingDeletionRequest == nil else { return }
        let request = PendingPhotoDeletion(photos: [photo])
        pendingDeletionRequest = request
        confirmPendingDeletion(request)
    }

    func movePhoto(_ photo: PhotoItem, to destination: AlbumOption) async throws {
        try await movePhotoInLibrary(photo, to: destination)
        commitMovedPhoto(photo, to: destination)
    }

    func movePhotoInLibrary(_ photo: PhotoItem, to destination: AlbumOption) async throws {
        guard let source = currentGallery, source.id != destination.id else {
            throw PhotoLibraryError.moveFailed
        }
        try await library.move(photo, from: source, to: destination.collection)
    }

    func commitMovedPhoto(_ photo: PhotoItem, to destination: AlbumOption) {
        guard let source = currentGallery else { return }
        var sourceHidden = hiddenAssetIDs[source.id] ?? []
        sourceHidden.insert(photo.id)
        hiddenAssetIDs[source.id] = sourceHidden
        hiddenAssetIDs[destination.id]?.remove(photo.id)
        if hiddenAssetIDs[destination.id]?.isEmpty == true {
            hiddenAssetIDs.removeValue(forKey: destination.id)
        }
        store.saveHiddenAssetIDs(hiddenAssetIDs)

        var transaction = Transaction()
        transaction.disablesAnimations = true
        withTransaction(transaction) {
            photos.removeAll { $0.id == photo.id }
            if photos.isEmpty {
                detailIndex = nil
                transientMessage = "该项目已移动到 \(destination.title)"
            } else if let detailIndex {
                self.detailIndex = min(detailIndex, photos.count - 1)
            }
        }
        markLibraryChanged()
        updateCurrentOverview()
    }

    func refreshAll() {
        guard isApplicationActive, !isDeletingPhotos else { return }
        guard library.authorizationStatus == .authorized || library.authorizationStatus == .limited else { return }
        refreshTask?.cancel()
        refreshTask = nil
        refreshGeneration += 1
        let generation = refreshGeneration
        allRefreshTask?.cancel()
        pruneExpiredTombstones()
        let changed = libraryDirty
        libraryDirty = false
        resumeInterruptedWork = false
        let visible = showSwitcher ? nil : currentGallery
        let requested = visible.map { [$0] } ?? galleries
        let pending = visible == nil && library.authorizationStatus == .authorized
            ? store.unresolvedGalleryIDs : []
        // Changes in another app may have been made without an observer callback.
        // Always validate an affected visible visit, including custom album order.
        if changed { requestVisibleGalleryRefresh() }
        guard !requested.isEmpty || !pending.isEmpty else { return }
        allRefreshTask = Task { [weak self] in
            guard let self else { return }
            defer { if refreshGeneration == generation { allRefreshTask = nil } }
            if changed || changeToken == nil {
                let checkpoint = await PhotoLibraryService.changeCheckpoint(since: nil)
                guard !Task.isCancelled, generation == refreshGeneration else { return }
                changeToken = checkpoint.token
            }
            await CaptureDateIndex.shared.loadIfNeeded()
            let resolved = await Task.detached(priority: .utility) {
                let legacy = Set(pending)
                let collections = PHAssetCollection.fetchAssetCollections(
                    withLocalIdentifiers: requested.map(\.id) + pending, options: nil)
                var ids = Set<String>()
                var names = [String: String]()
                collections.enumerateObjects { item, _, _ in
                    ids.insert(item.localIdentifier)
                    if legacy.contains(item.localIdentifier) {
                        names[item.localIdentifier] = item.localizedTitle ?? "未命名图集"
                    }
                }
                return (ids: ids, names: names)
            }.value
            guard !Task.isCancelled, generation == refreshGeneration else { return }
            // A PhotoKit fetch describes current visibility, never membership of the
            // user's chosen list. Limited access and library startup can return zero.
            let requestedIDs = Set(requested.map(\.id))
            unavailableGalleryIDs.subtract(requestedIDs)
            unavailableGalleryIDs.formUnion(requestedIDs.subtracting(resolved.ids))
            for id in requestedIDs.subtracting(resolved.ids) {
                overviews.removeValue(forKey: id)
                overviewTasks.removeValue(forKey: id)?.cancel()
                coverBuildTasks.removeValue(forKey: id)?.cancel()
            }
            if !resolved.names.isEmpty, library.authorizationStatus == .authorized {
                let existing = Set(galleries.map(\.id))
                let restored = store.unresolvedGalleryIDs.compactMap { id -> PunctumGallery? in
                    guard !existing.contains(id), let name = resolved.names[id] else { return nil }
                    return PunctumGallery(id: id, displayName: name)
                }
                if !restored.isEmpty {
                    galleries.append(contentsOf: restored)
                    persistGalleries()
                }
            }
            for gallery in galleries where resolved.ids.contains(gallery.id) {
                guard !Task.isCancelled, generation == refreshGeneration, !isDeletingPhotos else { return }
                // Once a list is open, defer work for other cards until opening home.
                if !showSwitcher, let currentGalleryID, currentGalleryID != gallery.id { continue }
                let needsPreview = overviews[gallery.id] == nil || changed
                // Entering an album already prepares a fresh overview from
                // the visit. Do not start another fetch of the same library.
                let entering = gallerySelectionTask != nil && currentGalleryID == gallery.id
                if needsPreview, !entering, overviewTasks[gallery.id] == nil { refreshOverview(for: gallery) }
                let rebuilt = await library.prepareCaptureOrder(for: gallery)
                guard !Task.isCancelled, generation == refreshGeneration, !isDeletingPhotos else { return }
                if rebuilt || !needsPreview { refreshOverview(for: gallery) }
                if rebuilt, currentGalleryID == gallery.id, !showSwitcher,
                   currentGallery?.sortOrder != .sync {
                    requestVisibleGalleryRefresh()
                }
                await Task.yield()
            }
        }
    }

    private func primeChangeToken() async {
        guard changeToken == nil, library.authorizationStatus == .authorized else { return }
        let checkpoint = await PhotoLibraryService.changeCheckpoint(since: nil)
        if !Task.isCancelled, changeToken == nil { changeToken = checkpoint.token }
    }

    func appDidEnterBackground() {
        isApplicationActive = false
        resumeTask?.cancel()
        resumeTask = nil
        refreshTask?.cancel()
        resumeInterruptedWork = resumeInterruptedWork || allRefreshTask != nil ||
            !overviewTasks.isEmpty || !coverBuildTasks.isEmpty
        allRefreshTask?.cancel()
        allRefreshTask = nil
        library.pauseIndexing()
        if visibleGalleryRefreshTask != nil {
            cancelVisibleGalleryRefresh()
            visibleGalleryRefreshRequested = true
        }
        cancelOverviewWork()
        GalleryThumbnails.shared.stopPreheating()
    }

    private func cancelOverviewWork() {
        overviewTasks.values.forEach { $0.cancel() }
        overviewTasks.removeAll()
        coverBuildTasks.values.forEach { $0.cancel() }
        coverBuildTasks.removeAll()
    }

    func appDidBecomeActive() {
        isApplicationActive = true
        resumeTask?.cancel()
        resumeTask = Task { [weak self] in
            // Scene activation, Photos notifications and system dialogs can arrive
            // together. Let the first interactive frames use the current visit.
            try? await Task.sleep(for: .milliseconds(100))
            guard let self, !Task.isCancelled, isApplicationActive else { return }
            let status = library.authorizationStatus
            let authorizationChanged = status != lastKnownAuthorization
            lastKnownAuthorization = status
            if authorizationChanged && status != .authorized {
                cancelOverviewWork()
                overviews.removeAll()
            }
            guard status == .authorized || status == .limited else {
                changeToken = nil
                resumeTask = nil
                return
            }
            let checkpoint = await PhotoLibraryService.changeCheckpoint(since: changeToken)
            guard !Task.isCancelled, isApplicationActive else { return }
            changeToken = checkpoint.token
            resumeTask = nil
            if checkpoint.needsRefresh || authorizationChanged || status == .limited || libraryDirty {
                markLibraryChanged()
            } else {
                refreshVisibleGalleryIfNeeded()
                if resumeInterruptedWork || !unavailableGalleryIDs.isEmpty || !store.unresolvedGalleryIDs.isEmpty {
                    scheduleRefresh()
                }
            }
        }
    }

    nonisolated func photoLibraryDidChange(_ changeInstance: PHChange) {
        Task { @MainActor [weak self] in
            self?.favorites.libraryDidChange()
            self?.markLibraryChanged()
        }
    }

    private func markLibraryChanged() {
        if !libraryDirty {
            libraryDirty = true
            allRefreshTask?.cancel()
            library.invalidateCaptureOrder()
            cancelOverviewWork()
            if visibleGalleryRefreshTask != nil { cancelVisibleGalleryRefresh() }
        }
        guard isApplicationActive, !isDeletingPhotos else { return }
        scheduleRefresh()
    }

    private func requestVisibleGalleryRefresh() {
        guard currentGallery != nil, !showSwitcher else { return }
        visibleGalleryRefreshRequested = true
        refreshVisibleGalleryIfNeeded()
    }

    private var canRefreshVisit: Bool {
        isApplicationActive && !showSwitcher && detailIndex == nil &&
            pendingDeletionRequest == nil && !isDeletingPhotos && !isSortingPhotos &&
            gallerySelectionTask == nil &&
            (library.authorizationStatus == .authorized || library.authorizationStatus == .limited)
    }

    private struct VisitUpdate {
        let order: GalleryVisitOrder
        let page: GalleryVisitOrder.PageUpdate
    }

    private func prepareVisit(for gallery: PunctumGallery) async -> VisitUpdate? {
        guard let order = await library.visitOrder(for: gallery) else { return nil }
        while !Task.isCancelled {
            let loaded = photos.count
            let excluded = excludedPhotoIDs(for: gallery)
            guard let page = await order.comparing(photos, excluding: excluded,
                limit: max(loaded, Self.galleryPageCount)), !Task.isCancelled else { return nil }
            // The user may have paged further while a large album was being checked.
            guard photos.count == loaded, excluded == excludedPhotoIDs(for: gallery) else { continue }
            return VisitUpdate(order: order, page: page)
        }
        return nil
    }

    private func install(_ update: VisitUpdate, for gallery: PunctumGallery, entering: Bool) {
        library.pin(update.order, for: gallery)
        if entering, isApplicationActive, photos.isEmpty || isSortingPhotos,
           let replacement = update.page.replacement {
            GalleryThumbnails.shared.prime(replacement, pixelWidth: screenPixels)
        }
        galleryFetchNextIndex = update.page.nextIndex
        let exhausted = galleryFetchNextIndex >= update.page.total
        if exhausted != galleryFetchExhausted { galleryFetchExhausted = exhausted }
        if let replacement = update.page.replacement {
            var transaction = Transaction()
            transaction.disablesAnimations = true
            withTransaction(transaction) { photos = replacement }
        }
        if isLoading { isLoading = false }
        if entering {
            refreshOverview(for: gallery, visit: update.order)
        }
    }

    private func refreshVisibleGalleryIfNeeded() {
        guard visibleGalleryRefreshRequested, let gallery = currentGallery, canRefreshVisit else { return }
        visibleGalleryRefreshGeneration += 1
        let generation = visibleGalleryRefreshGeneration
        visibleGalleryRefreshTask?.cancel()
        visibleGalleryRefreshTask = Task { [weak self] in
            guard let self, let update = await prepareVisit(for: gallery),
                  !Task.isCancelled, generation == visibleGalleryRefreshGeneration else { return }
            visibleGalleryRefreshTask = nil
            guard currentGalleryID == gallery.id, currentGallery?.sortOrder == gallery.sortOrder,
                  canRefreshVisit else { return }
            visibleGalleryRefreshRequested = false
            install(update, for: gallery, entering: false)
        }
    }

    private func scheduleRefresh() {
        refreshTask?.cancel()
        // A burst of favorite changes should update the current heart immediately,
        // but only rebuild the album's capture order once the viewer closes.
        guard detailIndex == nil || !libraryDirty else { return }
        refreshTask = Task { [weak self] in
            try? await Task.sleep(for: .milliseconds(200))
            guard !Task.isCancelled, let self, isApplicationActive, !isDeletingPhotos else { return }
            refreshAll()
        }
    }

    func loadMorePhotos() {
        guard let gallery = currentGallery, !showSwitcher, gallerySelectionTask == nil,
              !isLoading,
              !isSortingPhotos,
              !isLoadingMorePhotos,
              !isDeletingPhotos,
              pendingDeletionRequest == nil,
              !galleryFetchExhausted else { return }
        isLoadingMorePhotos = true
        let excluded = excludedPhotoIDs(for: gallery)
        let page = library.fetchPhotoPage(
            in: gallery,
            excluding: excluded,
            startIndex: galleryFetchNextIndex,
            limit: Self.galleryPageCount
        )
        galleryFetchNextIndex = page.nextIndex
        if page.nextIndex >= page.total { galleryFetchExhausted = true }
        // Pages share the same immutable visit and advance by its absolute cursor.
        let appended = page.photos
        if !appended.isEmpty {
            var transaction = Transaction()
            transaction.disablesAnimations = true
            withTransaction(transaction) {
                photos.append(contentsOf: appended)
            }
        }
        isLoadingMorePhotos = false
    }

    private func updateCurrentOverview() {
        guard let gallery = currentGallery else { return }
        refreshOverview(for: gallery)
    }

    private func refreshOverview(for gallery: PunctumGallery, visit: GalleryVisitOrder? = nil) {
        guard isApplicationActive else { resumeInterruptedWork = true; return }
        overviewTasks[gallery.id]?.cancel()
        let excluded = excludedPhotoIDs(for: gallery)
        overviewTasks[gallery.id] = Task { [weak self] in
            guard let self else { return }
            let overview = await library.overview(for: gallery, excluding: excluded, visit: visit)
            guard !Task.isCancelled, galleries.contains(where: { $0.id == gallery.id }) else { return }
            applyOverview(overview, for: gallery)
            overviewTasks[gallery.id] = nil
        }
    }

    private func applyOverview(_ result: GalleryOverview?, for gallery: PunctumGallery) {
        guard var overview = result else {
            coverBuildTasks.removeValue(forKey: gallery.id)?.cancel()
            expectedCoverIDs.removeValue(forKey: gallery.id)
            overviews.removeValue(forKey: gallery.id)
            return
        }

        let coverIDs = overview.covers.map(\.id)
        let previous = overviews[gallery.id]
        let cached = overviewSnapshots[gallery.id]
        let usePrevious = previous?.covers.isEmpty == false
        let cachedIDs = usePrevious ? previous?.covers.map(\.id) : cached?.coverAssetIDs
        let cachedPostcard = usePrevious ? previous?.postcardCoverPath : cached?.postcardCoverPath
        let cachedFilm = usePrevious ? previous?.filmCoverPath : cached?.filmCoverPath
        let cachedTicket = usePrevious ? previous?.ticketCoverPath : cached?.ticketCoverPath
        let cachedColor = usePrevious ? previous?.ticketDominantColorARGB : cached?.ticketDominantColorARGB
        let cachedVersion = usePrevious ? previous?.ticketColorVersion : cached?.ticketColorVersion
        let sameCovers = previous.map {
            $0.covers.count == overview.covers.count && zip($0.covers, overview.covers).allSatisfy {
                GalleryVisitOrder.sameVersion($0.asset, $1.asset)
            }
        } ?? false
        let matches = cachedIDs == coverIDs && (!usePrevious || sameCovers)
        let canReuseAssets = matches
            && imageCache.isValidCacheFile(cachedPostcard)
            && imageCache.isValidCacheFile(cachedTicket)
            && cachedColor != nil
            && cachedVersion == GalleryImageCache.ticketColorVersion

        if canReuseAssets {
            overview.postcardCoverPath = cachedPostcard
            overview.ticketCoverPath = cachedTicket
            overview.ticketDominantColorARGB = cachedColor
            overview.ticketColorVersion = GalleryImageCache.ticketColorVersion
        }
        overview.filmCoverPath = matches && imageCache.matchesFilm(cachedFilm, galleryID: gallery.id,
                                                                  covers: overview.covers) ? cachedFilm : nil
        let unchanged = sameCovers && previous?.gallery == overview.gallery &&
            previous?.filmCoverPath == overview.filmCoverPath &&
            previous?.count == overview.count && previous?.timeSpan == overview.timeSpan &&
            previous?.postcardCoverPath == overview.postcardCoverPath &&
            previous?.ticketCoverPath == overview.ticketCoverPath &&
            previous?.ticketDominantColorARGB == overview.ticketDominantColorARGB &&
            previous?.ticketColorVersion == overview.ticketColorVersion
        if !unchanged { overviews[gallery.id] = overview }
        expectedCoverIDs[gallery.id] = coverIDs

        if coverIDs.isEmpty {
            coverBuildTasks.removeValue(forKey: gallery.id)?.cancel()
            saveSnapshot(for: overview)
            return
        }
        if canReuseAssets, overview.filmCoverPath != nil {
            saveSnapshot(for: overview)
            return
        }

        // Covers are only visible on the home screen. Do not render/encode them
        // while the user is scrolling the gallery after a batch deletion.
        guard currentGalleryID == nil || showSwitcher else { return }
        if sameCovers, coverBuildTasks[gallery.id] != nil { return }
        coverBuildTasks.removeValue(forKey: gallery.id)?.cancel()
        coverBuildTasks[gallery.id] = Task { [weak self] in
            guard let self else { return }
            let assets = await imageCache.buildCovers(galleryID: gallery.id, covers: overview.covers)
            guard !Task.isCancelled,
                  expectedCoverIDs[gallery.id] == coverIDs,
                  var current = overviews[gallery.id],
                  current.covers.map(\.id) == coverIDs else { return }
            current.postcardCoverPath = assets.postcardCoverPath
            current.filmCoverPath = assets.filmCoverPath
            current.ticketCoverPath = assets.ticketCoverPath
            current.ticketDominantColorARGB = assets.ticketDominantColorARGB
            current.ticketColorVersion = assets.ticketColorVersion
            overviews[gallery.id] = current
            saveSnapshot(for: current)
            coverBuildTasks.removeValue(forKey: gallery.id)
        }
    }

    private func persistGalleries() {
        store.saveGalleries(galleries)
    }

    private var activeTombstoneIDs: Set<String> {
        deleteTombstones.activeIDs(at: Date())
    }

    private func excludedPhotoIDs(for gallery: PunctumGallery) -> Set<String> {
        activeTombstoneIDs.union(hiddenAssetIDs[gallery.id] ?? [])
    }

    private func markDeleting(_ photos: [PhotoItem]) {
        let expiry = Date().addingTimeInterval(Self.deleteTombstoneDuration)
        deleteTombstones.mark(photos.map(\.id), expiresAt: expiry)
        tombstoneCleanupTask?.cancel()
        tombstoneCleanupTask = Task { [weak self] in
            try? await Task.sleep(for: .seconds(Self.deleteTombstoneDuration))
            guard !Task.isCancelled else { return }
            self?.pruneExpiredTombstones()
        }
    }

    private func clearTombstones(for photos: [PhotoItem]) {
        deleteTombstones.clear(photos.map(\.id))
    }

    private func pruneExpiredTombstones() {
        deleteTombstones.prune(at: Date())
    }

    private func hydrateOverviewSnapshots() {
        guard library.authorizationStatus == .authorized else { return }
        for gallery in galleries {
            guard let snapshot = overviewSnapshots[gallery.id] else { continue }
            let validColor = snapshot.ticketColorVersion == GalleryImageCache.ticketColorVersion
            overviews[gallery.id] = GalleryOverview(
                gallery: gallery,
                count: snapshot.count,
                timeSpan: snapshot.timeSpan,
                covers: [],
                postcardCoverPath: imageCache.isValidCacheFile(snapshot.postcardCoverPath)
                    ? snapshot.postcardCoverPath : nil,
                filmCoverPath: imageCache.isValidCacheFile(snapshot.filmCoverPath) ? snapshot.filmCoverPath : nil,
                ticketCoverPath: imageCache.isValidCacheFile(snapshot.ticketCoverPath)
                    ? snapshot.ticketCoverPath : nil,
                ticketDominantColorARGB: validColor ? snapshot.ticketDominantColorARGB : nil,
                ticketColorVersion: validColor ? snapshot.ticketColorVersion : 0
            )
        }
    }

    private func hydrateCachedCovers() async {
        guard library.authorizationStatus == .authorized else { return }
        for gallery in galleries {
            guard let snapshot = overviewSnapshots[gallery.id], !snapshot.coverAssetIDs.isEmpty else { continue }
            let covers = await library.photoItemsAsync(localIdentifiers: snapshot.coverAssetIDs)
            guard !Task.isCancelled,
                  overviewSnapshots[gallery.id]?.coverAssetIDs == snapshot.coverAssetIDs,
                  var current = overviews[gallery.id], current.covers.isEmpty else { continue }
            guard covers.map(\.id) == snapshot.coverAssetIDs else {
                refreshOverview(for: gallery)
                continue
            }
            current.covers = covers
            if !imageCache.matchesFilm(current.filmCoverPath, galleryID: gallery.id, covers: covers) {
                current.filmCoverPath = nil
            }
            overviews[gallery.id] = current
            if current.postcardCoverPath == nil || current.ticketCoverPath == nil || current.filmCoverPath == nil {
                applyOverview(current, for: gallery)
            }
            await Task.yield()
        }
    }

    private func saveSnapshot(for overview: GalleryOverview) {
        let previous = overviewSnapshots[overview.gallery.id]
        let coverIDs = overview.covers.map(\.id)
        if previous?.count == overview.count,
           previous?.timeSpan == overview.timeSpan,
           previous?.coverAssetIDs == coverIDs,
           previous?.postcardCoverPath == overview.postcardCoverPath,
           previous?.filmCoverPath == overview.filmCoverPath,
           previous?.ticketCoverPath == overview.ticketCoverPath,
           previous?.ticketDominantColorARGB == overview.ticketDominantColorARGB,
           previous?.ticketColorVersion == overview.ticketColorVersion { return }
        let snapshot = GalleryOverviewSnapshot(
            galleryID: overview.gallery.id,
            count: overview.count,
            timeSpan: overview.timeSpan,
            coverAssetIDs: coverIDs,
            postcardCoverPath: overview.postcardCoverPath,
            filmCoverPath: overview.filmCoverPath,
            ticketCoverPath: overview.ticketCoverPath,
            ticketDominantColorARGB: overview.ticketDominantColorARGB,
            ticketColorVersion: overview.ticketColorVersion,
            updatedAt: Date()
        )
        overviewSnapshots[overview.gallery.id] = snapshot
        let snapshots = overviewSnapshots
        let previousSave = snapshotSaveTask
        let store = store
        snapshotSaveTask = Task.detached(priority: .utility) {
            await previousSave?.value
            store.saveOverviewSnapshots(snapshots)
        }
    }

    static let homeSubtitles = [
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
    ]
}

struct PhotoDeletionTombstones {
    private var expirations: [String: Date] = [:]

    mutating func mark(_ photoIDs: [String], expiresAt: Date) {
        for photoID in photoIDs { expirations[photoID] = expiresAt }
    }

    mutating func clear(_ photoIDs: [String]) {
        for photoID in photoIDs { expirations.removeValue(forKey: photoID) }
    }

    func activeIDs(at date: Date) -> Set<String> {
        Set(expirations.compactMap { $0.value > date ? $0.key : nil })
    }

    mutating func prune(at date: Date) {
        expirations = expirations.filter { $0.value > date }
    }
}
