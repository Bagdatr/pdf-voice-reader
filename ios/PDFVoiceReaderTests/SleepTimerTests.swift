import XCTest
@testable import PDFVoiceReader

final class SleepTimerTests: XCTestCase {
    func testStartSetsRemainingSeconds() {
        let timer = SleepTimer()
        timer.start(minutes: 1) {}
        XCTAssertTrue((59...60).contains(timer.remainingSeconds ?? 0))
        timer.cancel()
    }

    func testCancelClearsRemainingSeconds() {
        let timer = SleepTimer()
        timer.start(minutes: 1) {}
        timer.cancel()
        XCTAssertNil(timer.remainingSeconds)
    }
}
