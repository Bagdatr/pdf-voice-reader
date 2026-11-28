import PDFKit
import UIKit
import XCTest
@testable import PDFVoiceReader

final class PdfTextExtractorTests: XCTestCase {
    func testExtractsPages() throws { let url = FileManager.default.temporaryDirectory.appendingPathComponent(UUID().uuidString).appendingPathExtension("pdf"); let renderer = UIGraphicsPDFRenderer(bounds: CGRect(x: 0, y: 0, width: 300, height: 300)); try renderer.writePDF(to: url) { context in context.beginPage(); ("Hello page one" as NSString).draw(at: CGPoint(x: 20, y: 20), withAttributes: [.font: UIFont.systemFont(ofSize: 16)]); context.beginPage(); ("Hello page two" as NSString).draw(at: CGPoint(x: 20, y: 20), withAttributes: [.font: UIFont.systemFont(ofSize: 16)]) }; var total = 0; var pages = [PdfPage](); XCTAssertNil(PdfTextExtractor.extractPages(url: url, onTotal: { total = $0 }, onPage: { pages.append($0) })); XCTAssertEqual(total, 2); XCTAssertEqual(pages.map(\.number), [1, 2]); XCTAssertTrue(pages[0].rawText.contains("Hello page one")); XCTAssertTrue(pages[1].rawText.contains("Hello page two")) }
    func testMissingFileReturnsError() { let url = FileManager.default.temporaryDirectory.appendingPathComponent(UUID().uuidString); XCTAssertNotNil(PdfTextExtractor.extractPages(url: url, onTotal: { _ in }, onPage: { _ in })) }
}
