import Foundation

struct LibraryEntry: Codable, Equatable {
    let fileName: String
    let name: String
    let chunkIndex: Int
    let charOffset: Int
    let page: Int
    let totalPages: Int
    let lastOpened: Double
}

enum LibraryJson {
    static func encode(_ entries: [LibraryEntry]) -> String {
        guard let data = try? JSONEncoder().encode(entries) else { return "[]" }
        return String(data: data, encoding: .utf8) ?? "[]"
    }

    static func decode(_ text: String) -> [LibraryEntry] {
        guard !text.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty else { return [] }
        guard let data = text.data(using: .utf8) else { return [] }
        return (try? JSONDecoder().decode([LibraryEntry].self, from: data)) ?? []
    }
}

enum LibraryList {
    static func upsert(_ entries: [LibraryEntry], _ entry: LibraryEntry, max: Int = 20) -> [LibraryEntry] {
        Array(([entry] + entries.filter { $0.fileName != entry.fileName }).prefix(max))
    }
}
