import XCTest
@testable import PDFVoiceReader

final class PageNavigatorTests: XCTestCase {
    private let chunks = [
        Chunk(page: 1, indexInDocument: 0, text: "a"),
        Chunk(page: 1, indexInDocument: 1, text: "b"),
        Chunk(page: 3, indexInDocument: 2, text: "c"),
        Chunk(page: 3, indexInDocument: 3, text: "d"),
        Chunk(page: 5, indexInDocument: 4, text: "e")
    ]

    func testNextAndPreviousPage() {
        XCTAssertEqual(PageNavigator.nextPageStart(chunks, currentIndex: 0), 2)
        XCTAssertEqual(PageNavigator.previousPageStart(chunks, currentIndex: 2), 0)
        XCTAssertEqual(PageNavigator.nextPageStart(chunks, currentIndex: 4), 4)
    }

    func testFirstOfPageAndJumpPastEnd() {
        XCTAssertEqual(PageNavigator.firstIndexOfPage(chunks, page: 2), 2)
        XCTAssertEqual(PageNavigator.firstIndexOfPage(chunks, page: 99), 4)
    }

    func testPageWithNoChunksIsSkipped() {
        XCTAssertEqual(PageNavigator.firstIndexOfPage(chunks, page: 4), 4)
    }
}
