# Testing Report

Last updated 2026-12-14.

## What was run

| Check | Where | Result |
|---|---|---|
| Dataset validation (`tools/seed/build_seed_dataset.py`) | CI and locally | Passed for all 177 entries |
| JVM unit tests (`./gradlew testDebugUnitTest`) | GitHub Actions | **31 tests, 0 failures, 0 errors** |
| Same tests via `tools/run_unit_tests_local.sh` | Author's sandbox (no Android SDK) | Passed |
| Debug APK build (`assembleDebug`) | GitHub Actions | Succeeded |
| Release AAB build (`bundleRelease`, unsigned) | GitHub Actions | Succeeded |
| Android lint (`lintDebug`) | GitHub Actions | 0 errors (warnings only) |

Unit test classes: `SpacedRepetitionEngineTest` (6), `GamificationTest` (7), `QuizGeneratorTest` (2), `GameRoundsTest` (9), `WordSearchTest` (4), `DailyPickTest` (3).

## What was NOT run

- No instrumented or UI tests exist, and no emulator or physical device was used. Compose screens, navigation, Room at runtime, TTS, notifications, alarms, the widget, backup/restore and CSV export have never been executed by the author. A first manual smoke test on a device is still required.
- The produced APK and AAB were not opened or installed by the author (the authoring sandbox cannot download CI artifacts).
- The AAB is unsigned and has not been through Google Play pre-launch checks.

## Manual test checklist for the first device run

Onboarding, theme switching (Light default, Dark, System) including a phone set to dark mode, language switching, Word of the Day stability across app restarts, flashcards and revision scheduling, the quiz, each of the nine games (Spelling Bee audio needs an installed TTS voice), notification permission and the 7:00 reminder in airplane mode, tapping the notification, reboot persistence, backup then restore, CSV export, and the widget.
