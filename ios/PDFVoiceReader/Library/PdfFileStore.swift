import Foundation

struct PdfFileStore {
    let root: URL

    init(root: URL) {
        self.root = root
        try? FileManager.default.createDirectory(at: root, withIntermediateDirectories: true)
    }

    static func appDefault() -> PdfFileStore {
        let support = FileManager.default.urls(for: .applicationSupportDirectory, in: .userDomainMask)[0]
        return PdfFileStore(root: support.appendingPathComponent("PDFs", isDirectory: true))
    }

    func importFile(from source: URL) throws -> String {
        let accessed = source.startAccessingSecurityScopedResource()
        defer { if accessed { source.stopAccessingSecurityScopedResource() } }
        let original = source.lastPathComponent
        let extras: Set<Character> = [".", "-", "_"]
        var name = ""
        for character in original {
            let allowed = character.isASCII && (character.isLetter || character.isNumber || extras.contains(character))
            name.append(allowed ? character : "_")
        }
        if !name.lowercased().hasSuffix(".pdf") { name += ".pdf" }
        var candidate = name
        var suffix = 2
        while FileManager.default.fileExists(atPath: url(forFileName: candidate).path) {
            if FileManager.default.contentsEqual(atPath: url(forFileName: candidate).path, andPath: source.path) {
                return candidate
            }
            let base = String(name.dropLast(4))
            candidate = "\(base)-\(suffix).pdf"
            suffix += 1
        }
        try FileManager.default.copyItem(at: source, to: url(forFileName: candidate))
        return candidate
    }

    func url(forFileName name: String) -> URL {
        root.appendingPathComponent(name, isDirectory: false)
    }

    func exists(_ name: String) -> Bool {
        FileManager.default.fileExists(atPath: url(forFileName: name).path)
    }

    func delete(_ name: String) {
        try? FileManager.default.removeItem(at: url(forFileName: name))
    }
}
