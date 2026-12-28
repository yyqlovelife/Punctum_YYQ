import Combine
import Photos

/// Only the heart subscribes to this model. A write stays with the tapped
/// asset even if the user pages forward or dismisses the viewer immediately.
@MainActor
final class PhotoFavorites: ObservableObject {
    typealias Read = (String) async -> Bool?
    typealias Write = (Bool, String) async throws -> Void

    private let read: Read
    private let write: Write
    @Published private var confirmed: [String: Bool] = [:]
    @Published private var pending: [String: Bool] = [:]
    @Published private(set) var revision = 0

    init(read: @escaping Read, write: @escaping Write) {
        self.read = read
        self.write = write
    }

    func value(for id: String, fallback: Bool) -> Bool {
        pending[id] ?? confirmed[id] ?? fallback
    }

    func isUpdating(_ id: String) -> Bool { pending[id] != nil }

    func libraryDidChange() { revision &+= 1 }

    func refresh(_ id: String) async {
        guard !isUpdating(id) else { return }
        let start = revision
        let value = await read(id)
        guard !Task.isCancelled, revision == start, !isUpdating(id) else { return }
        if confirmed[id] != value { confirmed[id] = value }
    }

    func set(_ value: Bool, for id: String) async -> String? {
        guard !isUpdating(id) else { return nil }
        pending[id] = value
        var failure: Error?
        do {
            try await write(value, id)
        } catch {
            failure = error
        }
        // Photos may have refused the change, or another client may have
        // changed it. Reconcile against the asset, never the current page.
        let actual = await read(id)
        if let actual { confirmed[id] = actual }
        pending[id] = nil
        libraryDidChange() // supersede reads started before this transaction
        if let error = failure as NSError? {
            if error.domain == PHPhotosErrorDomain, error.code == PHPhotosError.userCancelled.rawValue { return nil }
            return (failure as? PhotoLibraryError ?? .favoriteFailed).localizedDescription
        }
        return actual == value ? nil : PhotoLibraryError.favoriteFailed.localizedDescription
    }

    func endVisit() {
        // The next visit resolves fresh values. Unfinished writes stay alive.
        confirmed.removeAll()
    }
}
