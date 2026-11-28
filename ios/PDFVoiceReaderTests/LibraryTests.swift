import XCTest
@testable import PDFVoiceReader

final class LibraryTests: XCTestCase {
    let first = LibraryEntry(fileName: "a.pdf", name: "A", chunkIndex: 1, charOffset: 2, page: 3, totalPages: 4, lastOpened: 5)
    let second = LibraryEntry(fileName: "b.pdf", name: "B", chunkIndex: 2, charOffset: 3, page: 4, totalPages: 5, lastOpened: 6)
    func testRoundTrip() { XCTAssertEqual(LibraryJson.decode(LibraryJson.encode([first, second])), [first, second]) }
    func testInvalidIsEmpty() { XCTAssertEqual(LibraryJson.decode(""), []); XCTAssertEqual(LibraryJson.decode("not json"), []) }
    func testUpsertReplacesMovesAndCaps() { let replacement = LibraryEntry(fileName: "a.pdf", name: "Updated", chunkIndex: 1, charOffset: 2, page: 3, totalPages: 4, lastOpened: 5); XCTAssertEqual(LibraryList.upsert([first, second], replacement, max: 2), [replacement, second]); XCTAssertEqual(LibraryList.upsert([replacement, second], LibraryEntry(fileName: "c.pdf", name: "C", chunkIndex: 0, charOffset: 0, page: 1, totalPages: 1, lastOpened: 7), max: 2).count, 2) }
}
