# Database Validation Report

Generated 2026-12-14 11:36 UTC by `tools/seed/build_seed_dataset.py`. Re-run that script and copy its fresh output here whenever `tools/seed/words_data.py` changes — do not hand-edit the numbers below.

## Actual entry count

**177 validated vocabulary entries** are seeded into the app (`app/src/main/assets/seed/seed_words.json`), covering all 20 of the 20 categories from section 6 of the master spec.

This is a genuine starter dataset, not the 10,000-entry target — see "Known limitations" below and the README for how to extend it. No placeholder, dummy or auto-generated-filler rows are included: every entry listed here was individually authored and passed the checks below.

## Breakdown by difficulty

| Difficulty | Count |
|---|---|
| Beginner | 75 |
| Intermediate | 78 |
| Advanced | 24 |

## Breakdown by category

| Category | Count |
|---|---|
| academic_english | 7 |
| advanced_english_vocabulary | 12 |
| business_english | 12 |
| competitive_examinations | 6 |
| confusing_english_words | 12 |
| emotions_and_feelings | 9 |
| everyday_english | 7 |
| food_and_nature | 7 |
| frequently_misspelled_words | 10 |
| health_and_lifestyle | 8 |
| idioms_and_phrases | 11 |
| interview_vocabulary | 6 |
| personality_and_behaviour | 11 |
| phrasal_verbs | 13 |
| placement_preparation | 3 |
| professional_communication | 8 |
| science | 10 |
| spoken_english | 5 |
| technology | 11 |
| travel | 9 |

Idioms included: 11. Phrasal verbs included: 13.

## Validation checks run

`build_seed_dataset.py` runs these automated checks on every entry before it is allowed into `seed_words.json`:

1. All required fields present and non-empty (word, IPA, part of speech, all four meanings, a simple example, difficulty, category).
2. No duplicate IDs.
3. No duplicate (word, category) pairs.
4. `difficulty` and `category` use only the fixed slugs defined in `WordEntity.kt` (`Difficulty` / `Category` objects) — typos here would silently break filtering in the app.
5. IPA fields are wrapped in `/ /` (a sanity check against empty or placeholder pronunciation data).
6. The example sentence actually contains the headword.
7. Regional-language meaning fields contain non-Latin script (a sanity check against English text accidentally left in a translation field).

## Result: all checks passed

Every entry in this dataset passed all seven checks above.

## Known limitations (read before shipping)

- **Translation review**: the Tamil, Telugu and Hindi meanings and example-sentence translations were drafted by an AI assistant with no access to a professional linguistic review step. They read as natural, grammatical sentences, but **a native-speaker/professional localizer should review all three languages before release**, per section 2 of the master spec ("Use professionally reviewed translations").
- **IPA transcriptions** follow standard dictionary pronunciations but were not checked against a phonetic-dictionary API or a linguist (no network access was available while building this).
- **Professional-example translations**: only the *simple* example sentence is translated into all three regional languages; the professional/academic example sentence is only in English for this starter set, to keep authoring quality high within a manageable scope. The schema (`exampleProfessional`) already supports adding translations later.
- **Scale**: 10,000 entries (section 6 target) is a multi-week content effort involving subject-matter review; this dataset is intentionally a smaller, fully-fleshed-out starting point. See the README's "Extending the dataset" section for how to add more words using the same `words_data.py` + validator workflow.
