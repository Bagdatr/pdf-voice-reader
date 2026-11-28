import XCTest
@testable import PDFVoiceReader

final class LibraryStoreTests: XCTestCase {
    func testPersistsAndDropsDeletedFiles() throws { let root = FileManager.default.temporaryDirectory.appendingPathComponent(UUID().uuidString); let files = PdfFileStore(root: root.appendingPathComponent("pdfs")); let source = root.appendingPathComponent("book.pdf"); try Data("pdf".utf8).write(to: source); let name = try files.importFile(from: source); let url = root.appendingPathComponent("library.json"); let entry = LibraryEntry(fileName: name, name: "book", chunkIndex: 0, charOffset: 0, page: 1, totalPages: 1, lastOpened: 1); XCTAssertEqual(LibraryStore(fileURL: url, files: files).upsert(entry), [entry]); XCTAssertEqual(LibraryStore(fileURL: url, files: files).load(), [entry]); files.delete(name); XCTAssertTrue(LibraryStore(fileURL: url, files: files).load().isEmpty) }
}
