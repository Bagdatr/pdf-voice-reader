import Foundation

enum SentenceChunker {
    private static let target = 150
    private static let mergeLimit = 400
    private static let hardLimit = 600

    static func chunk(_ text: String, page: Int, startIndex: Int = 0) -> [Chunk] {
        guard !text.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty else {
            return []
        }
        var result = [String]()
        let paragraphs = paragraphPieces(text)
        for paragraph in paragraphs {
            let pieces = sentencePieces(paragraph.trimmingCharacters(in: .whitespacesAndNewlines)).flatMap { splitLongPiece($0) }
            var current = ""
            for piece in pieces {
                if current.isEmpty {
                    current = piece
                } else if utf16Length(current) + utf16Length(piece) + 1 <= mergeLimit && utf16Length(current) < target {
                    current += " \(piece)"
                } else {
                    result.append(current)
                    current = piece
                }
            }
            if !current.isEmpty {
                result.append(current)
            }
        }
        return result.filter { !$0.isEmpty }.enumerated().map { index, value in
            Chunk(page: page, indexInDocument: startIndex + index, text: value)
        }
    }

    private static func paragraphPieces(_ text: String) -> [String] {
        guard let expression = try? NSRegularExpression(pattern: "\\n\\s*\\n") else {
            return [text]
        }
        let nsText = text as NSString
        let fullRange = NSRange(location: 0, length: nsText.length)
        var pieces = [String]()
        var start = 0
        expression.enumerateMatches(in: text, range: fullRange) { match, _, _ in
            guard let match else { return }
            pieces.append(nsText.substring(with: NSRange(location: start, length: match.range.location - start)))
            start = match.range.location + match.range.length
        }
        pieces.append(nsText.substring(from: start))
        return pieces
    }

    private static func sentencePieces(_ paragraph: String) -> [String] {
        guard let expression = try? NSRegularExpression(pattern: "(?<=[.!?])\\s+") else {
            return [paragraph]
        }
        let nsText = paragraph as NSString
        let fullRange = NSRange(location: 0, length: nsText.length)
        var pieces = [String]()
        var start = 0
        expression.enumerateMatches(in: paragraph, range: fullRange) { match, _, _ in
            guard let match else { return }
            let piece = nsText.substring(with: NSRange(location: start, length: match.range.location - start)).trimmingCharacters(in: .whitespacesAndNewlines)
            if !piece.isEmpty { pieces.append(piece) }
            start = match.range.location + match.range.length
        }
        let last = nsText.substring(from: start).trimmingCharacters(in: .whitespacesAndNewlines)
        if !last.isEmpty { pieces.append(last) }
        return pieces
    }

    private static func splitLongPiece(_ piece: String) -> [String] {
        if utf16Length(piece) <= hardLimit { return [piece] }
        var result = [String]()
        var remaining = piece
        while utf16Length(remaining) > hardLimit {
            let nsRemaining = remaining as NSString
            // Kotlin lastIndexOf(' ', HARD_LIMIT) includes index HARD_LIMIT.
            let searchLength = min(hardLimit + 1, nsRemaining.length)
            let range = nsRemaining.range(of: " ", options: .backwards, range: NSRange(location: 0, length: searchLength))
            let cut = range.location != NSNotFound && range.location > 0 ? range.location : hardLimit
            result.append(nsRemaining.substring(with: NSRange(location: 0, length: cut)).trimmingCharacters(in: .whitespacesAndNewlines))
            remaining = nsRemaining.substring(from: cut).trimmingCharacters(in: .whitespacesAndNewlines)
        }
        if !remaining.isEmpty { result.append(remaining) }
        return result
    }

    private static func utf16Length(_ text: String) -> Int {
        (text as NSString).length
    }
}
