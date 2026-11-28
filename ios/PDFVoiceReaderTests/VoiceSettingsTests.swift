import AVFoundation
import XCTest
@testable import PDFVoiceReader

final class VoiceSettingsTests: XCTestCase {
    func testSpeedClamp() { XCTAssertEqual(SpeedRange.clamp(0), 0.5); XCTAssertEqual(SpeedRange.clamp(3), 2.0); XCTAssertEqual(SpeedRange.clamp(1.04), 1.0); XCTAssertEqual(SpeedRange.clamp(1.06), 1.1) }
    func testSpeechRate() { XCTAssertEqual(SpeechRate.utteranceRate(forMultiplier: 1), AVSpeechUtteranceDefaultSpeechRate); XCTAssertTrue((AVSpeechUtteranceMinimumSpeechRate...AVSpeechUtteranceMaximumSpeechRate).contains(SpeechRate.utteranceRate(forMultiplier: 2))); XCTAssertTrue(SpeechRate.utteranceRate(forMultiplier: 0.5) < SpeechRate.utteranceRate(forMultiplier: 1)) }
    func testVoiceOptions() {
        let voices = [
            VoiceInfo(identifier: "a", name: "A", languageTag: "en-US", quality: 1),
            VoiceInfo(identifier: "b", name: "B", languageTag: "en-GB", quality: 3),
            VoiceInfo(identifier: "c", name: "C", languageTag: "en-US", quality: 2),
            VoiceInfo(identifier: "d", name: "D", languageTag: "fr-FR", quality: 3)
        ]
        let result = VoiceOptions.build(voices, languageTag: "en-US")
        XCTAssertEqual(result.map(\.identifier), ["b", "c", "a"])
        XCTAssertEqual(result.map(\.label), ["B (Premium)", "C (Enhanced)", "A"])
    }
}
