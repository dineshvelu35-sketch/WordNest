# WordNest – Daily Vocabulary

*Learn Daily. Speak Confidently.*

Fully offline English-vocabulary app for Android (Kotlin, Jetpack Compose, Material 3, Room, DataStore). Package `com.wordnest.dailyvocabulary`. No INTERNET permission, no tracking.

## Status (verified, not assumed)

| Item | Status |
|---|---|
| Builds in CI (GitHub Actions, Gradle 8.9, AGP 8.7.3, JDK 17) | Yes: debug APK and release AAB build successfully |
| Unit tests | 31 JVM tests pass in CI (SRS, quiz, streaks/XP/badges, all game logic, word search, daily pick) |
| Lint | 0 errors; warnings only (partial translations are warnings by design) |
| Instrumented / UI tests, on-device run | **Not run.** No emulator or device was available; no `androidTest` tests exist. Screens were never launched by the author |
| Vocabulary | **177 validated entries**, not 10,000 (see `docs/DATABASE_VALIDATION_REPORT.md`) |
| Games | All 9 implemented |
| Translations | Tamil/Telugu/Hindi are AI-drafted, need native-speaker review. UI strings are about 130 keys per language, the rest fall back to English |
| Release signing | The AAB is **unsigned**. Sign it with your own upload key before Google Play |

## Getting the APK and AAB

Every push to `main` runs the workflow in `.github/workflows/android-build.yml` and uploads two build artifacts (`WordNest-debug-apk`, `WordNest-release-aab`) to the run page under the repo's Actions tab (GitHub requires you to be signed in to download workflow artifacts).
Pushing a tag such as `v1.0.0` also attaches the same files to a public GitHub Release (marked pre-release).

The APK is signed with the standard Android **debug** key. It targets Android 10+ (minSdk 29) and uses the real application id. It has not been installed on a device by the author, so treat it as a test build, not a Play Store upload.

## Build locally

1. JDK 17 and Android Studio (or just the Android SDK with platform 35).
2. `./gradlew testDebugUnitTest assembleDebug` gives `app/build/outputs/apk/debug/app-debug.apk`.
3. `./gradlew bundleRelease` gives an unsigned `app/build/outputs/bundle/release/app-release.aab`. To sign, add a `signingConfig` with your upload keystore (never commit the keystore).

The pure-Kotlin logic tests can also run without the Android SDK: `tools/run_unit_tests_local.sh` (uses the Kotlin compiler bundled in a Gradle install).

## Features

Onboarding; Home with a stable Word of the Day, Idiom of the Day and Phrasal Verb of the Day; Explore/search and 20 categories; word detail with offline text-to-speech; flashcards (Again/Hard/Good/Easy, 1/3/7/14/30/60-day spaced repetition); 10-question daily quiz (10 question types); **nine games**: Word Scramble, Word Match, Guess the Word, Missing Letters, Word Puzzle (word search), Synonym Challenge, Antonym Battle, Spelling Bee (spoken word), Rapid Fire (60 seconds); My Words (bookmarks, custom words, mistake book, CSV export); Progress dashboard; XP, streaks and badges; Settings (language, theme, font size, goals, reminders, backup/restore, reset); local notifications (tapping the morning one opens that word); Word of the Day home-screen widget.

Theme: Light is the default. Light, Dark and Follow System are separate explicit colour schemes; the app never uses dynamic colour and opts out of Android Force Dark.

Offline: the only data source is the bundled database. Notifications use `AlarmManager` (exact alarms when allowed, otherwise inexact) and are re-armed after reboot, time change and app update. Android battery optimisation can still delay them.

## Known limitations

- Not built: Daily 5, Root Word, Mini Story and Visual Vocabulary modules, goal and streak widgets, word-card image sharing, slow/UK-US pronunciation, custom flashcard collection UI, skill assessment, timed quiz mode, bundled Poppins/Noto fonts (system fonts are used), Play Store screenshots.
- The Spelling Master badge needs a Spelling Bee score of 35 or more (7 of 8 correct).
- Backup/restore covers settings, custom words and bookmarks, not mastery state.
- Games need enough suitable words; with the current 177 entries Antonym Battle draws from 124 words that have antonyms.

## Growing the vocabulary (content importer)

`tools/seed/importer.py` loads batch files from `tools/seed/batches/` (`*.py` tuple rows, `*.json`, or `*.csv`), assigns ids after the existing ones, and `python3 tools/seed/build_seed_dataset.py` validates everything and regenerates `app/src/main/assets/seed/seed_words.json` plus the report. Validation checks: required fields, unique ids, unique headwords across the whole dataset, valid category/difficulty slugs, IPA format, headword appears in the example, each Tamil/Telugu/Hindi meaning and example is in the right script, clean synonym/antonym lists, sentence sanity, and an advisory spelling check against hunspell en_US. CI re-runs it and fails if the committed JSON is out of date.

On launch the app compares the bundled seed file with what it last loaded and upserts new or corrected words, so app updates that ship more words reach existing installs without touching progress, bookmarks or custom words. Seed ids must never change.

## Layout

`data/` Room, DataStore, repositories · `domain/` SRS, quiz, games, gamification, daily pick (pure Kotlin, JVM-tested) · `ui/` Compose screens · `notifications/` · `widget/` · `tts/` · `tools/seed/` dataset pipeline · `docs/` reports and drafts.
