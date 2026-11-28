import Foundation

final class LibraryStore {
    private let fileURL: URL
    private let files: PdfFileStore

    init(fileURL: URL, files: PdfFileStore) {
        self.fileURL = fileURL
        self.files = files
    }

    static func appDefault() -> LibraryStore {
        let support = FileManager.default.urls(for: .applicationSupportDirectory, in: .userDomainMask)[0]
        let files = PdfFileStore.appDefault()
        return LibraryStore(fileURL: support.appendingPathComponent("library.json"), files: files)
    }

    func load() -> [LibraryEntry] {
        let entries = (try? String(contentsOf: fileURL, encoding: .utf8)).map(LibraryJson.decode) ?? []
        return entries.filter { files.exists($0.fileName) }
    }

    func upsert(_ entry: LibraryEntry) -> [LibraryEntry] {
        let old = load()
        let updated = LibraryList.upsert(old, entry)
        let kept = Set(updated.map(\.fileName))
        old.filter { !kept.contains($0.fileName) }.forEach { files.delete($0.fileName) }
        try? Data(LibraryJson.encode(updated).utf8).write(to: fileURL, options: .atomic)
        return updated
    }
}
