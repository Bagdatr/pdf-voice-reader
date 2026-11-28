import XCTest
@testable import PDFVoiceReader

final class PdfFileStoreTests: XCTestCase {
    func testImportSanitizesDeduplicatesCollisionsAndDeletes() throws { let root = FileManager.default.temporaryDirectory.appendingPathComponent(UUID().uuidString); let store = PdfFileStore(root: root); let source = root.appendingPathComponent("input file"); try Data("one".utf8).write(to: source); let first = try store.importFile(from: source); XCTAssertEqual(first, "input_file.pdf"); XCTAssertEqual(try store.importFile(from: source), first); let otherFolder = root.appendingPathComponent("other"); try FileManager.default.createDirectory(at: otherFolder, withIntermediateDirectories: true); let other = otherFolder.appendingPathComponent("input file"); try Data("two".utf8).write(to: other); XCTAssertEqual(try store.importFile(from: other), "input_file-2.pdf"); XCTAssertTrue(store.exists(first)); store.delete(first); XCTAssertFalse(store.exists(first)) }
}
