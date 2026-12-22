# Luma Link

A calm, tactile, 100% offline Numberlink dot-connecting puzzle game for Android and iOS (iPhone & iPad), built with Kotlin Multiplatform and Compose Multiplatform.

## Features

- **300 Uniqueness-Verified Puzzles:** 6 curated packs (`5x5`, `6x6`, `7x7`, `8x8`, `9x9`, `10x10`, 50 levels each) graded by difficulty, each verified to have exactly 1 full-board solution with zero 2x2 loops.
- **Offline Daily Challenge:** Deterministic date-seeded daily puzzles (`YYYY-MM-DD`, identical on Android and iOS with zero network), monthly calendar history, and streak tracking.
- **Tactile Gameplay:** Smooth drag-to-connect, backtrack, cut-through with full undo restoration, fast-drag corner interpolation, tap endpoint to clear, unlimited Undo, Reset, Smart Hint, and Perfect-Move Star ratings.
- **Adaptive Luminous Material 3:** `System`, `Light` (rich jewel-tone pipes), `Dark` (`#0B1020`), and `AMOLED` (`#000000`) themes with offline OFL variable typography (`Space Grotesk` + `Plus Jakarta Sans`).
- **Accessibility First:** 12 distinct Colorblind Symbols on dots and pipes, WCAG-verified contrast across all themes, `>= 48dp` touch targets, 2.0x font scale / Dynamic Type AX3, Reduced Motion toggle, and TalkBack/VoiceOver semantics.
- **Privacy First:** Zero ads, zero in-app purchases, zero analytics, zero `INTERNET` permission.

## Build & Verify

```bash
./gradlew :shared:testAndroidHostTest :app:testDebugUnitTest
./gradlew lintDebug lintRelease assembleRelease bundleRelease
```

## License

Licensed under the [MIT](LICENSE) License.
