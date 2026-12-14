# Testing Report

Last updated 2026-12-14.

## What was run

| Check | Where | Result |
|---|---|---|
| Dataset validation (`tools/seed/build_seed_dataset.py`) | CI and locally | Passed for all 2,540 entries (structural validation only) |
| JVM unit tests (`./gradlew testDebugUnitTest`) | GitHub Actions | **41 tests, 0 failures, 0 errors** |
| Same tests via `tools/run_unit_tests_local.sh` | Author's sandbox (no Android SDK) | Passed |
| Debug APK build (`assembleDebug`) | GitHub Actions | Succeeded |
| Release AAB build (`bundleRelease`, unsigned) | GitHub Actions | Succeeded |
| Android lint (`lintDebug`) | GitHub Actions | 0 errors (warnings only) |
| Emulator smoke test (`tools/emulator_tour.py`, API 34 x86_64, Google APIs image) | GitHub Actions job `emulator-smoke-test` | **33 of 33 steps passed**; no crash in logcat |

Unit test classes: `SpacedRepetitionEngineTest` (6), `GamificationTest` (7), `QuizGeneratorTest` (2), `GameRoundsTest` (9), `WordSearchTest` (4), `DailyPickTest` (5), `VisualQuizTest` (2), `RootMatcherTest` (6).

## What the emulator smoke test covers

It installs the CI-built debug APK, accepts the notification permission, completes onboarding and then checks that: Home, Explore, Practice, My Words and Progress open; Daily 5, Roots, Mini Story and Picture Words open with content; the games hub lists all nine games and each game opens with a real question or puzzle; logcat has no crash. The log prints the texts seen on each screen, and screenshots are uploaded as the `emulator-screenshots` artifact (the authoring sandbox cannot download or view them).

## What was NOT run

- Language switching, Light/Dark/System theme switching, the 7:00 AM notification, offline TTS audio, the three widgets, bookmark/progress persistence across restarts, backup/restore, CSV export, sharing a word card and day rollover. These need either extra scripted steps or a person with a device.
- No physical device was used. The AAB is unsigned and has not been through Google Play pre-launch checks.
- Tamil, Telugu and Hindi text has had **no human language review**. Automated validation checks structure, script and duplicates only.

## Manual test checklist for the first device run

Onboarding, theme switching (Light default, Dark, System) including a phone set to dark mode, language switching, Word of the Day stability across app restarts, flashcards and revision scheduling, the quiz, each of the nine games (Spelling Bee audio needs an installed TTS voice), notification permission and the 7:00 reminder in airplane mode, tapping the notification, reboot persistence, backup then restore, CSV export, and the widget.
