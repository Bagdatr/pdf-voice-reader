import XCTest
@testable import PDFVoiceReader

final class SentenceChunkerTests: XCTestCase {
    func testEmptyIsEmpty() {
        XCTAssertTrue(SentenceChunker.chunk("", page: 1).isEmpty)
    }

    func testLongTextHasHardLimitAndNoLoss() {
        let text = String(repeating: "word ", count: 600).trimmingCharacters(in: .whitespacesAndNewlines)
        let chunks = SentenceChunker.chunk(text, page: 1)
        XCTAssertTrue(chunks.allSatisfy { ($0.text as NSString).length <= 600 })
        XCTAssertEqual(chunks.map(\.text).joined(separator: " "), text)
    }

    func testMergesShortSentencesWithoutExceedingLimit() {
        let chunks = SentenceChunker.chunk("One. Two. Three.", page: 1)
        XCTAssertEqual(chunks.count, 1)
        XCTAssertTrue((chunks.first!.text as NSString).length <= 400)
    }

    func testParagraphBreakIsNotMerged() {
        XCTAssertEqual(SentenceChunker.chunk("One.\n\nTwo.", page: 1).count, 2)
    }

    func testMixedLongAndShortPiecesKeepOrder() {
        let text = "A short sentence. " + String(repeating: "long ", count: 150) + " End."
        let chunks = SentenceChunker.chunk(text, page: 1)
        XCTAssertTrue(chunks.allSatisfy { ($0.text as NSString).length <= 600 })
        XCTAssertTrue(chunks.map(\.text).joined(separator: " ").hasPrefix("A short sentence."))
        XCTAssertTrue(chunks.map(\.text).joined(separator: " ").hasSuffix("End."))
    }
}
