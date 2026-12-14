# Batch authoring spec (compact rows)

A batch is a Python file in `tools/seed/batches/` defining `ROWS = [ (...), ... ]`. Each row is a tuple of **14 strings**, in this order:

1. word (headword; Title-case for normal words, natural case for idioms/phrasal verbs, e.g. "Pull off")
2. ipa (slashes, e.g. "/ˈprɒf.ɪt/")
3. part_of_speech ("noun", "verb", "adjective", "adverb", "phrasal verb", "idiom", "noun / adjective", ...)
4. meaning_en (one clear sentence, 8-200 chars, ends with a full stop; defines the word, does not use the word itself)
5. meaning_ta (Tamil, natural, in Tamil script)
6. meaning_te (Telugu, in Telugu script)
7. meaning_hi (Hindi, in Devanagari)
8. example_simple (one natural English sentence that CONTAINS the headword or an inflection of it; ends with . ! or ?)
9. example_professional (a second English sentence in a work/academic register that uses the word, or "" if none)
10. synonyms: "a|b|c" (real, lowercase, single-word or short; no duplicates; never the headword; "" if truly none)
11. antonyms: "a|b" (same rules; "" if none)
12. difficulty: "beginner" | "intermediate" | "advanced"
13. category: one of the 20 category slugs (use the category you were assigned)
14. exam_tags: "IELTS|GRE|CAT|TOEFL|GMAT|SAT" subset joined by "|", or ""

Rules:
- Only real English vocabulary with accurate meanings. Never invent words, meanings, IPA or translations. If unsure of a word, skip it.
- Headwords must be unique across the whole dataset (case-insensitive): do NOT reuse anything listed in `tools/seed/existing_words.txt`, and avoid inflected duplicates (do not add both "Run" and "Running").
- Translations convey the same meaning as the English; do not transliterate the English word instead of translating unless that is the standard term (e.g. technical loanwords). Do not leave English text in a translation (a quoted English word like 'principle' is allowed only to disambiguate).
- Provide synonyms for at least 75% of rows and antonyms for at least 40% where genuinely meaningful (they power the Synonym/Antonym games). Synonym and antonym lists must not overlap.
- Mix difficulty roughly 35% beginner, 40% intermediate, 25% advanced (adjust sensibly for the category).
- Python syntax: use double quotes; escape any inner double quote. No trailing garbage.
- Write at most ~45 rows per file; name files `batch_<NN>_<topic>_<part>.py` using the NN prefix you are given (they must sort after batch_03).
- After writing each file run: `python3 tools/seed/build_seed_dataset.py --check tools/seed/batches/<file>.py` from the repo root `/home/claude/wordnest-daily-vocabulary` and fix every reported problem (e.g. example not containing the headword).
- Do NOT run git, do NOT run build_seed_dataset.py without --check, and do NOT edit any file except your own batch files.
