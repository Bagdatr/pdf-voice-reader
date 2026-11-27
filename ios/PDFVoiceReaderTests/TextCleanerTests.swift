import XCTest
@testable import PDFVoiceReader

final class TextCleanerTests: XCTestCase {
    func testCleansLinesAndHyphens() {
        XCTAssertEqual(TextCleaner.clean("infor-\nmation\n12\nwell-known  words"), "information well-known words")
    }

    func testKeepsParagraphs() {
        XCTAssertEqual(TextCleaner.clean("one\ntwo\n\nthree"), "one two\n\nthree")
    }

    func testKeepsMidLineHyphen() {
        XCTAssertEqual(TextCleaner.clean("well-known"), "well-known")
    }
}
