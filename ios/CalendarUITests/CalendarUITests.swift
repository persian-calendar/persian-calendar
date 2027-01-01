import XCTest

final class CalendarUITests: XCTestCase {
    @MainActor
    func testOpenAndCancelPersonalEventWithCalendarAccessOff() {
        let app = XCUIApplication()
        app.launchArguments = ["-AppleLanguages", "(fa)", "-calendar.language", "fa", "-calendar.deviceEvents", "false"]
        app.launch()
        XCTAssertTrue(app.wait(for: .runningForeground, timeout: 15))

        let elements = app.descendants(matching: .any)
        let events = elements.matching(identifier: "رویدادها").firstMatch
        XCTAssertTrue(events.waitForExistence(timeout: 15))
        events.tap()

        let add = elements.matching(identifier: "افزودن رویداد").firstMatch
        XCTAssertTrue(add.waitForExistence(timeout: 5))
        add.tap()

        let cancel = elements.matching(identifier: "لغو").firstMatch
        XCTAssertTrue(cancel.waitForExistence(timeout: 5))
        cancel.tap()
        XCTAssertTrue(cancel.waitForNonExistence(timeout: 5))

        let calendar = elements.matching(identifier: "تقویم").firstMatch
        XCTAssertTrue(calendar.waitForExistence(timeout: 5))
        calendar.tap()
        XCTAssertTrue(add.waitForNonExistence(timeout: 5))
    }
}
