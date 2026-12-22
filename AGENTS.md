# AGENTS.md

## Project

Luma Link (`:app`, `:shared`, `iosApp/`, package & iOS bundle ID `com.happypuppy.lumalink`) is a 100% offline, privacy-first KMP + Compose Multiplatform Numberlink-style dot-connecting puzzle game for Android and iOS (Universal iPhone + iPad). It ships 6 uniqueness-verified puzzle packs (`5x5` to `10x10`, 50 levels each = 300 pack levels) plus a 365-level deterministic offline Daily Challenge pool, Adaptive Luminous Material 3 (`SYSTEM` / `LIGHT` / `DARK` / `AMOLED`, default `SYSTEM`), Colorblind Symbols mode, Option A Settings + dedicated `AboutScreen`, and synthesized `.wav` SFX + haptics. Zero ads, zero IAP, zero `INTERNET` permission.

Stack: Kotlin `2.4.21`, Compose Multiplatform `1.13.0` + Material 3, AGP `9.5.3`, Koin `4.2.2`, DataStore `1.3.0`, Navigation Compose `2.10.0`, Kotlinx Serialization `1.13.0`, Kotlinx Datetime `0.8.0`, Okio `3.18.2`. Android `minSdk = 31`, `compileSdk = 37.1`, `targetSdk = 36`, JVM 11. iOS `16.0+`, `UIDeviceFamily = 1,2`, `ITSAppUsesNonExemptEncryption = false`.

## Commands

```bash
./gradlew :shared:testAndroidHostTest :app:testDebugUnitTest          # pure JVM + uniqueness + UX guard tests
./gradlew lintDebug lintRelease assembleRelease bundleRelease         # lint + unsigned R8 release APK/AAB
python3 tools/puzzles/generate_packs.py                               # regenerate 300 pack + 365 daily levels
python3 tools/sounds/generate.py                                      # regenerate 16-bit mono PCM WAV SFX
/Users/guy/dev/android/cicd/scripts/local-ios-ci.sh --app lumalink --allow-dirty
/Users/guy/dev/android/cicd/scripts/local-ios-simulator-test.sh --app lumalink --device both
```

- **Emulator tests (`app/src/androidTest`):** Run on `Pixel_10` only (`-s emulator-5564` or auto free even port via `local-emulator-test.sh`), never on a physical phone.

## Architecture & Invariants

- **Shared Module (`:shared`):**
  - `commonMain/kotlin/com/happypuppy/lumalink/domain/`: Pure Kotlin zero-platform-import puzzle models (`GridPos`, `FlowColor`, `FlowPath`, `PuzzleLevel`, `PackInfo`, `BoardState`, `ThemeMode`), `PuzzleEngine` (drag, backtrack, cut-through with full undo restoration, fast-drag diagonal elbow interpolation, tap-to-clear, unlimited Undo, Reset, Smart Hint, Perfect Star rating), `BoardSolver` (exact Broken-Profile DP uniqueness counter), and `DailyScheduler` (deterministic `YYYY-MM-DD` offline daily index & streak tracker).
  - `commonMain/composeResources/files/`: `packs.json` (300 levels, `5x5`..`10x10`) and `daily_pool.json` (365 levels, `6x6`..`9x9`). Every level is strictly unique (exact 1 full-board solution, zero 2x2 same-color blocks, zero adjacent same-color endpoints).
  - `commonMain/kotlin/com/happypuppy/lumalink/ui/`: Adaptive Luminous M3 theme (`Space Grotesk` + `Plus Jakarta Sans`, 15/15 typography slots), Option A shared components, `GameBoardCanvas` (60/120 Hz glowing/beveled pipes + 12 Colorblind Symbols + Reduced Motion), `HomeScreen`, `PacksScreen`, `LevelGridScreen`, `GameScreen`, `DailyScreen`, `StatsScreen`, `SettingsScreen`, and dedicated `AboutScreen`.
  - `iosMain/`: `MainViewController`, `IosModule`, `IosDataStore`, `IosSoundEngine` (`AVAudioEngine` + `UIImpactFeedbackGenerator`), and `IosPlatform` wrapped by `iosApp/` (`project.yml`, SwiftUI host, `iosAppUITests`).
- **Android Shell (`:app`):** `LumaLinkApp`, `MainActivity` (`core-splashscreen` with `windowSplashScreenBrandingImage`), `AndroidSoundEngine` (`SoundPool` + `VibratorManager`), `AppModule`, and JVM + Compose ATF test suites.
- **No Network / No Secrets:** Never add `INTERNET` permission, ad SDKs, analytics, or commit keystores/`keystore.properties`. Release builds stay unsigned when no keystore is configured.

## Release & Emulator Pointer

- **Alias:** `lumalink` | **Package / Bundle ID:** `com.happypuppy.lumalink` | **Default `Pixel_10` port:** `emulator-5564`
- **Workspace rules:** Follow [../AGENTS.md](../AGENTS.md) and [/Users/guy/dev/android/AGENTS.md](/Users/guy/dev/android/AGENTS.md).
