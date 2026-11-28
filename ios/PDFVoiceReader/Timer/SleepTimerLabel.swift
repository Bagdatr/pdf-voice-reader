import Foundation

enum SleepTimerLabel {
    static func remaining(_ milliseconds: Int64) -> String {
        if milliseconds <= 0 { return "Off" }
        if milliseconds < 60000 { return "Less than 1 min left" }
        return "\((milliseconds + 59999) / 60000) min left"
    }
}

enum SleepTimerOptions {
    static let minutes = [15, 30, 60]
}
