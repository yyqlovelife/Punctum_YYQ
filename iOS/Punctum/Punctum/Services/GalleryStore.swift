import Foundation

final class GalleryStore {
    private let defaults: UserDefaults
    private let backupURL: URL?
    private let galleriesKey = "punctum.galleries"
    private let recoveryKey = "punctum.unresolvedLegacyGalleries.v1"
    private let staleBackupKey = "punctum.galleryBackupPending.v1"
    private let cardStyleKey = "punctum.invitationStyle"
    private let overviewSnapshotsKey = "punctum.overviewSnapshots.v1"
    private let hiddenAssetsKey = "punctum.hiddenAssets.v1"

    convenience init() {
        let root = FileManager.default.urls(for: .applicationSupportDirectory, in: .userDomainMask).first
        self.init(defaults: .standard, backupURL: root?.appendingPathComponent("Punctum/gallery-list-v1.json"))
    }

    init(defaults: UserDefaults, backupURL: URL? = nil) {
        self.defaults = defaults
        self.backupURL = backupURL
    }

    func consumePhotoSortHint() -> Bool {
        let key = "punctum.photoSortHintSeen.threeModes"
        guard !defaults.bool(forKey: key) else { return false }
        defaults.set(true, forKey: key)
        return true
    }

    func loadGalleries() -> [PunctumGallery] {
        let stored = defaults.data(forKey: galleriesKey)
        let backup = defaults.bool(forKey: staleBackupKey) ? nil : backupURL.flatMap { try? Data(contentsOf: $0) }
        let decoded = stored.flatMap { try? JSONDecoder().decode([PunctumGallery].self, from: $0) }
        let saved = backup.flatMap { try? JSONDecoder().decode([PunctumGallery].self, from: $0) }
        // The atomic copy finishes before the asynchronous preferences flush.
        // It also records a deliberate removal of the last gallery.
        var values = saved ?? decoded ?? stored.flatMap {
            try? JSONDecoder().decode([LegacyRecord<PunctumGallery>].self, from: $0).compactMap(\.value)
        } ?? []
        var seen = Set<String>()
        values = values.filter { !$0.id.isEmpty && seen.insert($0.id).inserted }

        if defaults.object(forKey: recoveryKey) == nil {
            // Old refreshes pruned an unavailable album but left its snapshot behind.
            // Explicit removal also removed the snapshot. Freeze candidates once, so
            // a delayed cache write can never undo a later intentional removal.
            let pending = saved == nil ? loadOverviewSnapshots().values
                .filter { !seen.contains($0.galleryID) && !$0.galleryID.isEmpty }
                .sorted { $0.updatedAt < $1.updatedAt }
                .map(\.galleryID) : []
            defaults.set(pending, forKey: recoveryKey)
        }
        if !values.isEmpty, (backupURL != nil && saved != values) || decoded != values {
            saveGalleries(values)
        } else if saved == [], decoded?.isEmpty == false {
            defaults.set(backup, forKey: galleriesKey)
        }
        return values
    }

    // One malformed legacy entry must not discard its healthy neighbours.
    private struct LegacyRecord<Value: Decodable>: Decodable {
        let value: Value?
        init(from decoder: Decoder) { value = try? Value(from: decoder) }
    }

    var unresolvedGalleryIDs: [String] { defaults.stringArray(forKey: recoveryKey) ?? [] }

    func saveGalleries(_ galleries: [PunctumGallery]) {
        guard let data = try? JSONEncoder().encode(galleries) else { return }
        // Mirror the ordered list, including a deliberate empty list, outside Caches.
        // This runs on user edits and migration only, never on normal library refresh.
        if let backupURL {
            do {
                try FileManager.default.createDirectory(at: backupURL.deletingLastPathComponent(),
                                                        withIntermediateDirectories: true)
                try data.write(to: backupURL, options: [.atomic, .completeFileProtectionUntilFirstUserAuthentication])
                defaults.removeObject(forKey: staleBackupKey)
            } catch {
                // An out-of-date copy must not restore a deliberately removed album.
                defaults.set(true, forKey: staleBackupKey)
            }
        }
        defaults.set(data, forKey: galleriesKey)
        let ids = Set(galleries.map(\.id))
        defaults.set(unresolvedGalleryIDs.filter { !ids.contains($0) }, forKey: recoveryKey)
    }

    func loadInvitationStyle() -> InvitationCardStyle {
        InvitationCardStyle(rawValue: defaults.string(forKey: cardStyleKey) ?? "") ?? .postcard
    }

    func saveInvitationStyle(_ style: InvitationCardStyle) {
        defaults.set(style.rawValue, forKey: cardStyleKey)
    }

    func loadOverviewSnapshots() -> [String: GalleryOverviewSnapshot] {
        guard let data = defaults.data(forKey: overviewSnapshotsKey),
              let snapshots = try? JSONDecoder().decode([LegacyRecord<GalleryOverviewSnapshot>].self,
                                                         from: data).compactMap(\.value) else {
            return [:]
        }
        return Dictionary(snapshots.map { ($0.galleryID, $0) }, uniquingKeysWith: {
            $0.updatedAt > $1.updatedAt ? $0 : $1
        })
    }

    func saveOverviewSnapshots(_ snapshots: [String: GalleryOverviewSnapshot]) {
        guard let data = try? JSONEncoder().encode(Array(snapshots.values)) else { return }
        defaults.set(data, forKey: overviewSnapshotsKey)
    }

    func loadHiddenAssetIDs() -> [String: Set<String>] {
        guard let data = defaults.data(forKey: hiddenAssetsKey),
              let stored = try? JSONDecoder().decode([String: [String]].self, from: data) else {
            return [:]
        }
        return stored.mapValues { Set($0) }
    }

    func saveHiddenAssetIDs(_ hidden: [String: Set<String>]) {
        let stored = hidden.mapValues { Array($0) }
        guard let data = try? JSONEncoder().encode(stored) else { return }
        defaults.set(data, forKey: hiddenAssetsKey)
    }
}
