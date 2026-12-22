import XCTest

final class PersistenceSmokeUITests: XCTestCase {

    override func setUpWithError() throws {
        continueAfterFailure = false
    }

    @MainActor
    func testLaunchGameplayNavigationSettingsAboutAndPersistenceAcrossRelaunch() throws {
        let app = XCUIApplication()
        app.launch()

        // 1. Verify Home screen loads with Settings button and Play / Packs cards.
        let settingsButton = app.buttons["Settings"]
        XCTAssertTrue(settingsButton.waitForExistence(timeout: 15), "Expected Settings button on Home screen")

        let packsCard = app.descendants(matching: .any)
            .matching(NSPredicate(format: "label CONTAINS[c] %@", "Puzzle Packs"))
            .firstMatch
        XCTAssertTrue(packsCard.waitForExistence(timeout: 10), "Expected Puzzle Packs card on Home screen")

        // 2. Navigate into Puzzle Packs -> 5x5 Starter -> Level 1 -> back to Home.
        packsCard.tap()
        let starterPack = app.descendants(matching: .any)
            .matching(NSPredicate(format: "label CONTAINS[c] %@", "Starter"))
            .firstMatch
        XCTAssertTrue(starterPack.waitForExistence(timeout: 10), "Expected 5x5 Starter pack")
        starterPack.tap()

        let level1 = app.descendants(matching: .any)
            .matching(NSPredicate(format: "label CONTAINS[c] %@", "Level 1"))
            .firstMatch
        XCTAssertTrue(level1.waitForExistence(timeout: 10), "Expected Level 1 tile")
        level1.tap()

        let hintButton = app.buttons["Hint"]
        XCTAssertTrue(hintButton.waitForExistence(timeout: 10), "Expected Hint button in Game screen")
        hintButton.tap()

        let backButton = app.buttons["Back"].firstMatch
        XCTAssertTrue(backButton.waitForExistence(timeout: 5), "Expected Back button in Game screen")
        backButton.tap()

        let levelGridReady = app.descendants(matching: .any)
            .matching(NSPredicate(format: "label CONTAINS[c] %@", "Level 2"))
            .firstMatch
        XCTAssertTrue(levelGridReady.waitForExistence(timeout: 10), "Expected return to Level Grid screen")
        XCTAssertTrue(backButton.waitForExistence(timeout: 5))
        backButton.tap()

        XCTAssertTrue(starterPack.waitForExistence(timeout: 10), "Expected return to Packs screen")
        XCTAssertTrue(backButton.waitForExistence(timeout: 5))
        backButton.tap()

        XCTAssertTrue(settingsButton.waitForExistence(timeout: 10), "Expected return to Home screen")

        // 3. Open Settings, toggle Colorblind Symbols (persisted in DataStore), visit About.
        settingsButton.tap()
        let colorblindSwitch = app.switches.matching(
            NSPredicate(format: "label CONTAINS[c] %@", "Colorblind Symbols")
        ).firstMatch
        XCTAssertTrue(colorblindSwitch.waitForExistence(timeout: 10), "Expected Colorblind Symbols switch")
        let initialValue = (colorblindSwitch.value as? String) ?? "0"
        colorblindSwitch.tap()

        // Scroll to About Luma Link and verify dedicated Option A AboutScreen.
        let aboutRow = app.descendants(matching: .any)
            .matching(NSPredicate(format: "label CONTAINS[c] %@", "About Luma Link"))
            .firstMatch
        if !aboutRow.isHittable {
            app.swipeUp()
        }
        XCTAssertTrue(aboutRow.waitForExistence(timeout: 5), "Expected About Luma Link row")
        aboutRow.tap()

        let privacyRow = app.descendants(matching: .any)
            .matching(NSPredicate(format: "label CONTAINS[c] %@", "Privacy Policy"))
            .firstMatch
        XCTAssertTrue(privacyRow.waitForExistence(timeout: 10), "Expected Privacy Policy on About screen")

        // 4. Cold relaunch and verify Colorblind Symbols switch persisted across termination.
        app.terminate()
        app.launch()

        XCTAssertTrue(settingsButton.waitForExistence(timeout: 15), "Expected Home screen after cold relaunch")
        settingsButton.tap()
        XCTAssertTrue(colorblindSwitch.waitForExistence(timeout: 10), "Expected Colorblind Symbols switch after relaunch")
        let persistedValue = (colorblindSwitch.value as? String) ?? "0"
        XCTAssertNotEqual(initialValue, persistedValue, "Colorblind Symbols toggle must persist across cold relaunch")
    }
}
