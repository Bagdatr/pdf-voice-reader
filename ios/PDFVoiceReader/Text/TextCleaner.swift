import Foundation

enum TextCleaner {
    static func clean(_ raw: String) -> String {
        let unhyphenated = replace(raw, pattern: "-(?:\\r?\\n)(?=[a-z])", with: "")
        // Kotlin lines() treats CRLF as one break, so normalise before splitting.
        let fixed = unhyphenated.replacingOccurrences(of: "\r\n", with: "\n").replacingOccurrences(of: "\r", with: "\n")
        let lines = fixed.components(separatedBy: "\n").filter { line in
            let trimmed = line.trimmingCharacters(in: .whitespacesAndNewlines)
            return trimmed.range(of: "^\\d+$", options: .regularExpression) == nil
        }
        let joined = lines.map { line in
            let collapsed = replace(line, pattern: "[ \\t]+", with: " ")
            return collapsed.trimmingCharacters(in: .whitespacesAndNewlines)
        }.joined(separator: "\n")
        let paragraphs = replace(joined, pattern: "[ \\t]*\\n[ \\t]*\\n[ \\t]*", with: "\n\n")
        let linesJoined = replace(paragraphs, pattern: "(?<!\\n)\\n(?!\\n)", with: " ")
        return replace(linesJoined, pattern: " {2,}", with: " ").trimmingCharacters(in: .whitespacesAndNewlines)
    }

    private static func replace(_ text: String, pattern: String, with replacement: String) -> String {
        guard let expression = try? NSRegularExpression(pattern: pattern) else {
            return text
        }
        let range = NSRange(location: 0, length: (text as NSString).length)
        return expression.stringByReplacingMatches(in: text, range: range, withTemplate: replacement)
    }
}
