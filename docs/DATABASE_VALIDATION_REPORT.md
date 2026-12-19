# Database Validation Report

Generated 2026-12-18 23:44 UTC by `tools/seed/build_seed_dataset.py`. Re-run that script and copy its fresh output here whenever `tools/seed/words_data.py` changes — do not hand-edit the numbers below.

## Actual entry count

**2540 validated vocabulary entries** are seeded into the app (`app/src/main/assets/seed/seed_words.json`), covering all 20 of the 20 categories from section 6 of the master spec.

This is a genuine starter dataset, not the 10,000-entry target — see "Known limitations" below and the README for how to extend it. No placeholder, dummy or auto-generated-filler rows are included: every entry listed here was individually authored and passed the checks below.

## Breakdown by difficulty

| Difficulty | Count |
|---|---|
| Beginner | 627 |
| Intermediate | 1153 |
| Advanced | 760 |

## Breakdown by category

| Category | Count |
|---|---|
| academic_english | 134 |
| advanced_english_vocabulary | 131 |
| business_english | 139 |
| competitive_examinations | 147 |
| confusing_english_words | 131 |
| emotions_and_feelings | 131 |
| everyday_english | 165 |
| food_and_nature | 159 |
| frequently_misspelled_words | 129 |
| health_and_lifestyle | 133 |
| idioms_and_phrases | 105 |
| interview_vocabulary | 153 |
| personality_and_behaviour | 96 |
| phrasal_verbs | 140 |
| placement_preparation | 104 |
| professional_communication | 105 |
| science | 99 |
| spoken_english | 99 |
| technology | 137 |
| travel | 103 |

Idioms included: 105. Phrasal verbs included: 140.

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
