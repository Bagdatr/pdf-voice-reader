import Foundation
import PDFKit

struct PdfPage: Equatable {
    let number: Int
    let rawText: String
}

enum PdfTextExtractor {
    static func extractPages(url: URL, onTotal: (Int) -> Void, onPage: (PdfPage) -> Void) -> Error? {
        guard let document = PDFDocument(url: url) else { return NSError(domain: "PDFVoiceReader", code: 1, userInfo: [NSLocalizedDescriptionKey: "Unable to open PDF"]) }
        onTotal(document.pageCount)
        for index in 0..<document.pageCount {
            if Task.isCancelled { return nil }
            onPage(PdfPage(number: index + 1, rawText: document.page(at: index)?.string ?? ""))
        }
        return nil
    }
}
