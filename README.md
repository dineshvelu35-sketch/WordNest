# WordNest – Daily Vocabulary

*Learn Daily. Speak Confidently.*

English-vocabulary app for Android (Kotlin, Jetpack Compose, Material 3, Room, DataStore). Package `com.wordnest.dailyvocabulary`. No account, no ads, no tracking. The only network use is the one-time download of Google ML Kit's on-device translation pack for Tamil, Telugu or Hindi.

## Version 2.0 (branch `wordnest-v2`)

- **Words:** 2,540 curated words plus 51,971 Open English WordNet words (CC BY 4.0), loaded in the background on first launch. See `docs/WORDNET_IMPORT_REPORT.md`. Built by `tools/wordnet/build_wordnet.py`. Plus 95 hand-picked useful words WordNet lacks (ringtone, carpool, kabaddi, dosa...), definitions from English Wiktionary (CC BY-SA 4.0), examples written for WordNest (`tools/wiktionary/`).
- **Offline translations:** every meaning and example the app ships is translated into Tamil, Telugu and Hindi ahead of time with IndicTrans2 (AI4Bharat, MIT) and bundled in `assets/translations/` (made by `.github/workflows/translate.yml`, which needs the `HF_TOKEN` secret, and `tools/translate/`). They work from the first launch with no download. Google ML Kit stays only as an optional download for words the learner adds.
- **Phrasal verb or not:** entries are labelled "phrasal verb" (adverb particle, or a meaning the parts do not give: give up, look after) or "verb + preposition" (depend on, apply for). Lists: `tools/phrases/idiomatic_prepositional.txt`, `tools/phrases/verb_preposition.txt`. Phrasal verb of the day serves every genuine phrasal verb first.
- **Idioms and phrasal verbs:** 4,128 idioms and 3,533 phrasal verbs (plus 105 and 140 curated), each with a meaning, often a second meaning, and an example sentence (`assets/seed/phrases.tsv.gz`, built by `tools/phrases/build_phrases.py`, report in `docs/PHRASES_REPORT.md`). Sources: Open English WordNet, the MIDAS idiom dataset (CC BY-SA 4.0, from Wiktionary), the WithEnglishWeCan lists (MIT, names only, for ranking) and 3,280 meanings and examples written and checked for WordNest. Duplicates, spelling variants (plough/plow, -ise/-ize, on/upon) and crude, archaic or violent entries are removed; every example must use the expression, be one plain modern sentence and use ordinary words. Ids are permanent (`tools/phrases/phrase_ids.tsv`).
- **Daily content that never repeats** (`data/repository/DailyContentRepository.kt`): today's words (as many as the daily goal: 1, 3, 5 or 10), one idiom, one phrasal verb and ten quiz questions. Everything shown is recorded in `served_items` and not shown as new again while unused content remains. Daily words last 13 years at 10 a day across all levels (checked by `WordPoolSizeTest`); idioms and phrasal verbs over 10 years at one a day (checked by `PhrasePoolTest`).
- **Levels:** the learner's level is never changed by the app. Daily words, flashcards, quizzes and games use that level only. When every new word of the level has been shown, the words seen longest ago come back as revision (Home says so) and Progress shows how many new words, idioms and phrasal verbs are left. Idioms and phrasal verbs take the learner's level first and then the nearest level, so none repeats for ten years. Very common words are never daily words.
- **Quizzes:** daily quiz and per-category quizzes, questions keyed `TYPE:wordId`, never repeated.
- **Flashcards:** ten never-seen words of the learner's level per deck; "I knew it" or "New to me" (saved for revision). A separate revision deck uses Remembered / Forgot.
- **Translation:** words without a hand-written translation get an on-device ML Kit translation (marked "Auto-translated"), cached in Room. Quiz explanations show the meaning in the chosen language.
- **Look:** logo rebuilt from the supplied design (`tools/branding/build_logo.py`), warm paper and logo violet, Alegreya and Alegreya Sans (SIL OFL), larger default text. Signature interaction: today's words are slips you turn like pages, with a haptic tick.
- **Sharing:** share as card or as text, WhatsApp first when installed (like SmartSip).
- **Picture words:** 223 Fluent Emoji Flat illustrations (MIT) with Tamil, Telugu and Hindi names, grouped, spoken aloud (`tools/pictures/build_pictures.py`).
- **Games:** 16 (new: Which word fits, True or false, Odd one out, Fill the gap, Idiom meaning, Finish the phrasal verb, Name the picture).
- **Fixes:** Light theme no longer looks inverted on a phone in dark mode; Home works from Explore; a single Settings button replaces the bell and language icons; Settings has a back button; `USE_EXACT_ALARM` removed (Play policy); streak and revision reminders no longer fire with nothing to say.

## Status (verified, not assumed)

| Item | Status |
|---|---|
| Builds in CI (GitHub Actions, Gradle 8.9, AGP 8.7.3, JDK 17) | Yes: debug APK and release AAB build successfully |
| Unit tests | 41 JVM tests pass in CI (SRS, quiz, streaks/XP/badges, all game logic, word search, daily pick incl. Daily 5 rotation, root matching, picture quiz) |
| Lint | 0 errors; warnings only |
| Runtime smoke test | **Passed on an API 34 emulator in CI (33 of 33 steps):** first launch, onboarding, all five tabs, Daily 5, Root Explorer, Mini Story, Visual Vocabulary, all nine games opening with real content, no crash in logcat. Evidence: the `emulator-smoke-test` job log and the `emulator-screenshots` artifact. It is a smoke test (screens open and show the expected text), **not** a full functional test: language/theme switching, notifications, TTS audio, widgets, backup/restore, CSV export and day rollover have not been exercised on a device |
| Vocabulary | **2,540 structurally validated entries**, not 10,000 (see `docs/DATABASE_VALIDATION_REPORT.md`) |
| Games | All 9 implemented |
| Translations | Tamil/Telugu/Hindi word meanings and all UI strings are AI-drafted and need native-speaker review. Automated checks only verify structure and script, **not** linguistic correctness |
| Release signing | The AAB is **unsigned**. Sign it with your own upload key before Google Play |

## Getting the APK and AAB

Every push to `main` runs the workflow in `.github/workflows/android-build.yml` and uploads two build artifacts (`WordNest-debug-apk`, `WordNest-release-aab`) to the run page under the repo's Actions tab (GitHub requires you to be signed in to download workflow artifacts).
Pushing a tag such as `v1.0.0` also attaches the same files to a public GitHub Release (marked pre-release).

The APK is signed with the standard Android **debug** key. It targets Android 10+ (minSdk 29) and uses the real application id. It installs and launches on an API 34 emulator (see the smoke test above) but has not been tried on a physical phone, so treat it as a test build, not a Play Store upload.

### Publishing a GitHub Release (you do this once)

The authoring session was not allowed to create tags or releases. From a clone with write access run `git tag v1.0.0 && git push origin v1.0.0`; the workflow then attaches the APK and AAB to a public pre-release at `https://github.com/dineshvelu35-sketch/WordNest/releases`. Until then, download the artifacts from the latest run under the Actions tab.

## Build locally

1. JDK 17 and Android Studio (or just the Android SDK with platform 35).
2. `./gradlew testDebugUnitTest assembleDebug` gives `app/build/outputs/apk/debug/app-debug.apk`.
3. `./gradlew bundleRelease` gives an unsigned `app/build/outputs/bundle/release/app-release.aab`. To sign, add a `signingConfig` with your upload keystore (never commit the keystore).

The pure-Kotlin logic tests can also run without the Android SDK: `tools/run_unit_tests_local.sh` (uses the Kotlin compiler bundled in a Gradle install).

## Features

Onboarding; Home with a stable Word of the Day, Idiom of the Day and Phrasal Verb of the Day; Explore/search and 20 categories; word detail with offline text-to-speech; flashcards (Again/Hard/Good/Easy, 1/3/7/14/30/60-day spaced repetition); 10-question daily quiz (10 question types); **nine games**: Word Scramble, Word Match, Guess the Word, Missing Letters, Word Puzzle (word search), Synonym Challenge, Antonym Battle, Spelling Bee (spoken word), Rapid Fire (60 seconds); My Words (bookmarks, custom words, mistake book, CSV export); Progress dashboard; XP, streaks and badges; Settings (language, theme, font size, goals, reminders, backup/restore, reset); local notifications (tapping the morning one opens that word); Word of the Day, Daily Goal and Learning Streak home-screen widgets; **Daily 5 Words**, **Word Root Explorer** (roots matched live against the dictionary), **Daily Mini Story** (about 30 hand-written stories, one per day), **Visual Vocabulary** (emoji picture cards plus a picture quiz) and shareable **word-card images** (Share icon on the word page, rendered on the device).

Theme: Light is the default. Light, Dark and Follow System are separate explicit colour schemes; the app never uses dynamic colour and opts out of Android Force Dark.

Offline: the only data source is the bundled database. Notifications use `AlarmManager` (exact alarms when allowed, otherwise inexact) and are re-armed after reboot, time change and app update. Android battery optimisation can still delay them.

## Known limitations

- Not built: slow/UK-US pronunciation, custom flashcard collection UI, skill assessment, timed quiz mode, Poppins for Latin text (the system font is used for English; Noto Sans Tamil/Telugu/Devanagari are bundled and used per language), Play Store listing graphics (the emulator screenshots are raw captures, not designed store assets).
- The widgets refresh at most every 30 minutes and when Android asks.
- Visual Vocabulary uses emoji, which look different per device; it covers about 70 concrete nouns.
- The Spelling Master badge needs a Spelling Bee score of 35 or more (7 of 8 correct).
- Backup/restore covers settings, custom words and bookmarks, not mastery state.
- Games need enough suitable words; Antonym Battle only draws from words that have antonyms.

## Growing the vocabulary (content importer)

`tools/seed/importer.py` loads batch files from `tools/seed/batches/` (`*.py` tuple rows, `*.json`, or `*.csv`), assigns ids after the existing ones, and `python3 tools/seed/build_seed_dataset.py` validates everything and regenerates `app/src/main/assets/seed/seed_words.json` plus the report. Validation checks: required fields, unique ids, unique headwords across the whole dataset, valid category/difficulty slugs, IPA format, headword appears in the example, each Tamil/Telugu/Hindi meaning and example is in the right script, clean synonym/antonym lists, sentence sanity, and an advisory spelling check against hunspell en_US. CI re-runs it and fails if the committed JSON is out of date.

On launch the app compares the bundled seed file with what it last loaded and upserts new or corrected words, so app updates that ship more words reach existing installs without touching progress, bookmarks or custom words. Seed ids must never change.

## Layout

`data/` Room, DataStore, repositories · `domain/` SRS, quiz, games, gamification, daily pick (pure Kotlin, JVM-tested) · `ui/` Compose screens · `notifications/` · `widget/` · `tts/` · `tools/seed/` dataset pipeline · `docs/` reports and drafts.
