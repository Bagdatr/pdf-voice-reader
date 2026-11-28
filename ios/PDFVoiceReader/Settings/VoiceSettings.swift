import AVFoundation

enum SpeedRange {
    static let min: Float = 0.5
    static let max: Float = 2.0
    static let step: Float = 0.1
    static let defaultValue: Float = 1.0

    static func clamp(_ value: Float) -> Float {
        (value.clamped(to: min...max) * 10).rounded() / 10
    }
}

enum SpeechRate {
    static func utteranceRate(forMultiplier multiplier: Float) -> Float {
        let value = AVSpeechUtteranceDefaultSpeechRate * SpeedRange.clamp(multiplier)
        return value.clamped(to: AVSpeechUtteranceMinimumSpeechRate...AVSpeechUtteranceMaximumSpeechRate)
    }
}

struct VoiceInfo: Equatable {
    let identifier: String
    let name: String
    let languageTag: String
    let quality: Int
}

struct VoiceOption: Equatable {
    let identifier: String
    let label: String
}

enum VoiceOptions {
    static func build(_ voices: [VoiceInfo], languageTag: String) -> [VoiceOption] {
        let language = languageTag.split(separator: "-", omittingEmptySubsequences: false).first.map(String.init)?.split(separator: "_", omittingEmptySubsequences: false).first.map(String.init) ?? languageTag
        return voices.filter { $0.languageTag.split(separator: "-", omittingEmptySubsequences: false).first.map(String.init)?.split(separator: "_", omittingEmptySubsequences: false).first.map(String.init) == language }
            .sorted { $0.quality == $1.quality ? $0.name < $1.name : $0.quality > $1.quality }
            .map { voice in
                let suffix = voice.quality == 2 ? " (Enhanced)" : voice.quality == 3 ? " (Premium)" : ""
                return VoiceOption(identifier: voice.identifier, label: voice.name + suffix)
            }
    }
}

private extension Float {
    func clamped(to range: ClosedRange<Float>) -> Float { min(max(self, range.lowerBound), range.upperBound) }
}
