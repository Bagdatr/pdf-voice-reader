import XCTest
@testable import PDFVoiceReader

final class SleepTimerLabelTests: XCTestCase {
    func testLabelsRemainingTime() {
        XCTAssertEqual(SleepTimerLabel.remaining(0), "Off")
        XCTAssertEqual(SleepTimerLabel.remaining(-1), "Off")
        XCTAssertEqual(SleepTimerLabel.remaining(59999), "Less than 1 min left")
        XCTAssertEqual(SleepTimerLabel.remaining(60000), "1 min left")
        XCTAssertEqual(SleepTimerLabel.remaining(61000), "2 min left")
        XCTAssertEqual(SleepTimerLabel.remaining(900000), "15 min left")
    }

    func testOptionsAreExpected() {
        XCTAssertEqual(SleepTimerOptions.minutes, [15, 30, 60])
    }
}
