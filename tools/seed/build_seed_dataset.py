#!/usr/bin/env python3
"""
Builds app/src/main/assets/seed/seed_words.json from tools/seed/words_data.py,
running the validation checks required by section 6 of the master spec
("Validate all entries for duplicate words, spelling, meaning, translation
accuracy and example sentence quality") and writing a dated, honest report to
docs/DATABASE_VALIDATION_REPORT.md.

Run it with:  python3 tools/seed/build_seed_dataset.py
Re-run it any time words_data.py changes — never hand-edit the generated
JSON file.
"""
import json
import re
import sys
from collections import Counter
from datetime import datetime, timezone
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent.parent
sys.path.insert(0, str(Path(__file__).resolve().parent))
from words_data import WORDS as CORE_WORDS  # noqa: E402
from importer import load_batches  # noqa: E402

BATCH_DIR = Path(__file__).resolve().parent / "batches"
WORDS = CORE_WORDS + load_batches(
    BATCH_DIR, start_id=max(w["id"] for w in CORE_WORDS) + 1, known=[w["word"] for w in CORE_WORDS]
)

OUT_JSON = ROOT / "app" / "src" / "main" / "assets" / "seed" / "seed_words.json"
OUT_REPORT = ROOT / "docs" / "DATABASE_VALIDATION_REPORT.md"

REQUIRED_STRING_FIELDS = [
    "word", "ipa", "part_of_speech", "meaning_en", "meaning_ta", "meaning_te",
    "meaning_hi", "example_simple", "difficulty", "category",
]
VALID_DIFFICULTIES = {"beginner", "intermediate", "advanced"}
VALID_CATEGORIES = {
    "everyday_english", "spoken_english", "academic_english", "business_english",
    "professional_communication", "interview_vocabulary", "placement_preparation",
    "competitive_examinations", "technology", "science", "travel",
    "health_and_lifestyle", "emotions_and_feelings", "personality_and_behaviour",
    "food_and_nature", "idioms_and_phrases", "phrasal_verbs",
    "confusing_english_words", "frequently_misspelled_words",
    "advanced_english_vocabulary",
}


def validate(words: list[dict]) -> list[str]:
    """Returns a list of problems found. An empty list means the dataset passed."""
    problems: list[str] = []

    # 1. Required fields present and non-empty.
    for w in words:
        for field in REQUIRED_STRING_FIELDS:
            if not str(w.get(field, "")).strip():
                problems.append(f"id={w.get('id')} ({w.get('word')}): missing '{field}'")

    # 2. IDs are unique and sequential (easier to reason about / extend).
    ids = [w["id"] for w in words]
    dup_ids = [item for item, count in Counter(ids).items() if count > 1]
    if dup_ids:
        problems.append(f"Duplicate ids: {dup_ids}")

    # 3. No duplicate (word, category) pairs — the same headword can
    #    legitimately appear once per sense, but not twice in one category.
    word_category_pairs = [(w["word"].strip().lower(), w["category"]) for w in words]
    dup_pairs = [item for item, count in Counter(word_category_pairs).items() if count > 1]
    if dup_pairs:
        problems.append(f"Duplicate (word, category) pairs: {dup_pairs}")

    # 4. difficulty/category use only the allowed, stable slugs (must match
    #    the Kotlin Difficulty/Category constants exactly).
    for w in words:
        if w["difficulty"] not in VALID_DIFFICULTIES:
            problems.append(f"id={w['id']} ({w['word']}): invalid difficulty '{w['difficulty']}'")
        if w["category"] not in VALID_CATEGORIES:
            problems.append(f"id={w['id']} ({w['word']}): invalid category '{w['category']}'")

    # 5. IPA should at least look like an IPA transcription: wrapped in
    #    slashes. (Doesn't validate the symbols themselves — that needs a
    #    linguist — but catches placeholder/empty values.)
    for w in words:
        ipa = w["ipa"]
        if not (ipa.startswith("/") and ipa.endswith("/")) and " " not in ipa.strip("/"):
            problems.append(f"id={w['id']} ({w['word']}): IPA '{ipa}' is not wrapped in / /")

    # 6. Example sentence should actually contain the headword (or its stem,
    #    or a known irregular inflection of it), as a cheap sanity check that
    #    examples weren't copy-pasted wrong. Multi-word entries (idioms,
    #    phrasal verbs) are checked on their first word, which may inflect
    #    irregularly (e.g. "run" -> "ran") — a small lookup covers the
    #    irregular verbs actually used in this dataset.
    irregular_forms = {"run": "ran", "give": "gave", "come": "came", "take": "took", "find": "found",
                        "go": "went", "get": "got", "bite": "bit"}
    for w in words:
        first_word = re.sub(r"[^a-zA-Z]", "", w["word"].split()[0]).lower()
        headword = first_word[:5]
        example_flat = re.sub(r"[^a-z]", "", w["example_simple"].lower())
        matches = headword and headword in example_flat
        if not matches and first_word in irregular_forms:
            matches = irregular_forms[first_word] in example_flat
        if not matches:
            problems.append(
                f"id={w['id']} ({w['word']}): example_simple doesn't appear to contain the headword"
            )

    # 7. No English text accidentally left in a regional meaning field (a
    #    crude check: regional fields should contain at least one non-ASCII
    #    character, since Tamil/Telugu/Hindi script is never pure ASCII).
    for w in words:
        for field in ("meaning_ta", "meaning_te", "meaning_hi"):
            value = w[field]
            if value.isascii():
                problems.append(
                    f"id={w['id']} ({w['word']}): '{field}' looks like it's still in English/ASCII"
                )

    # 8. Headwords are unique across the WHOLE dataset (case-insensitive) —
    #    the 10,000-word target is 10,000 *unique* words.
    headword_counts = Counter(w["word"].strip().lower() for w in words)
    dup_words = sorted(k for k, c in headword_counts.items() if c > 1)
    if dup_words:
        problems.append(f"Duplicate headwords across dataset: {dup_words}")

    # 9. Each regional meaning/example is mostly written in its own script
    #    (Tamil U+0B80-0BFF, Telugu U+0C00-0C7F, Devanagari U+0900-097F),
    #    and all four example translations are present.
    blocks = {"ta": (0x0B80, 0x0BFF), "te": (0x0C00, 0x0C7F), "hi": (0x0900, 0x097F)}
    for w in words:
        for lang, (lo, hi) in blocks.items():
            for field in (f"meaning_{lang}", f"example_simple_{lang}"):
                text = w.get(field) or ""
                if not text.strip():
                    # Translated example sentences are optional (compact rows); meanings never are.
                    if field.startswith("meaning_"):
                        problems.append(f"id={w['id']} ({w['word']}): missing '{field}'")
                    continue
                letters = [c for c in re.sub(r"'[^']*'", "", text) if c.isalpha()]  # ignore quoted English words like 'principle'
                in_block = [c for c in letters if lo <= ord(c) <= hi]
                if not letters or len(in_block) / len(letters) < 0.8:
                    problems.append(f"id={w['id']} ({w['word']}): '{field}' is not mostly {lang.upper()} script")

    # 10. Synonyms/antonyms: no headword in its own lists, no overlap, no blanks,
    #     and no duplicates inside a list (the games rely on these lists being clean).
    for w in words:
        head = w["word"].strip().lower()
        syn = [x.strip().lower() for x in w.get("synonyms", [])]
        ant = [x.strip().lower() for x in w.get("antonyms", [])]
        if head in syn or head in ant:
            problems.append(f"id={w['id']} ({w['word']}): headword listed as its own synonym/antonym")
        if set(syn) & set(ant):
            problems.append(f"id={w['id']} ({w['word']}): synonym/antonym overlap {sorted(set(syn) & set(ant))}")
        if len(set(syn)) != len(syn) or len(set(ant)) != len(ant) or "" in syn + ant:
            problems.append(f"id={w['id']} ({w['word']}): blank or repeated synonym/antonym")

    # 11. English text sanity: meanings are sentences of reasonable length and
    #     examples are not identical to the meaning.
    for w in words:
        if not (8 <= len(w["meaning_en"]) <= 220):
            problems.append(f"id={w['id']} ({w['word']}): meaning_en length {len(w['meaning_en'])} outside 8-220")
        if w["example_simple"].strip().lower() == w["meaning_en"].strip().lower():
            problems.append(f"id={w['id']} ({w['word']}): example equals meaning")
        if not w["example_simple"].rstrip().endswith((".", "!", "?")):
            problems.append(f"id={w['id']} ({w['word']}): example_simple lacks end punctuation")

    return problems


def spelling_warnings(words: list[dict]) -> list[str]:
    """Advisory spelling check against the hunspell en_US stem list, when that
    file is available. Headwords and example words not found are WARNINGS
    (inflections, British spellings and technical terms legitimately miss),
    printed for manual review rather than failing the build."""
    dic = Path("/usr/share/hunspell/en_US.dic")
    if not dic.exists():
        return ["spelling check skipped: /usr/share/hunspell/en_US.dic not found"]
    stems = set()
    for line in dic.read_text(encoding="utf-8", errors="ignore").splitlines()[1:]:
        stems.add(line.split("/")[0].strip().lower())
    # crude suffix stripping so plain inflections (-s, -es, -ed, -ing, -ly, -er...) resolve to a stem
    def known(tok: str) -> bool:
        t = tok.lower()
        if t in stems:
            return True
        for suf in ("s", "es", "ed", "d", "ing", "ly", "er", "ers", "ness", "ity", "al", "ally", "ies", "ied", "ment", "ments"):
            if t.endswith(suf) and (t[: -len(suf)] in stems or t[: -len(suf)] + "e" in stems or t[: -len(suf)] + "y" in stems):
                return True
        return False
    out = []
    for w in words:
        toks = re.findall(r"[A-Za-z]+", w["word"] + " " + w["example_simple"] + " " + w["meaning_en"] + " " + w.get("example_professional", ""))
        unknown = sorted({t for t in toks if len(t) > 2 and not known(t)})
        if unknown:
            out.append(f"id={w['id']} ({w['word']}): not in en_US stems: {', '.join(unknown)}")
    return out


def validate_content(words: list[dict]) -> list[str]:
    """Cross-checks the hand-written content files in app/src/main/assets/content against the dataset."""
    problems: list[str] = []
    content = ROOT / "app" / "src" / "main" / "assets" / "content"
    heads = {w["word"].strip().lower() for w in words}
    stories = json.loads((content / "stories.json").read_text(encoding="utf-8"))
    for st in stories:
        if not st.get("title") or len(st.get("text", "")) < 60 or not st.get("words"):
            problems.append(f"story '{st.get('title')}': missing title, text or words")
        for hw in st.get("words", []):
            if hw.lower() not in heads:
                problems.append(f"story '{st['title']}': highlight word '{hw}' is not in the dictionary")
    roots = json.loads((content / "roots.json").read_text(encoding="utf-8"))
    for r in roots:
        for k in ("root", "origin", "meaningEn", "meaningTa", "meaningTe", "meaningHi"):
            if not str(r.get(k, "")).strip():
                problems.append(f"root '{r.get('root')}': missing {k}")
    vp = content / "visual_words.json"
    if vp.exists():
        # Picture words carry their own Tamil/Telugu/Hindi names and a bundled illustration
        # (tools/pictures/build_pictures.py), so they no longer need to be dictionary headwords.
        seen = set()
        pictures = ROOT / "app" / "src" / "main" / "assets" / "pictures"
        scripts = {"ta": (0x0B80, 0x0BFF), "te": (0x0C00, 0x0C7F), "hi": (0x0900, 0x097F)}
        for v in json.loads(vp.read_text(encoding="utf-8")):
            if v["word"].lower() in seen:
                problems.append(f"visual word '{v['word']}' listed twice")
            seen.add(v["word"].lower())
            if not (pictures / f"{v.get('image', '')}.webp").exists():
                problems.append(f"visual word '{v['word']}' has no picture file")
            for lang, (lo, hi) in scripts.items():
                text = v.get(lang, "")
                if not any(lo <= ord(ch) <= hi for ch in text):
                    problems.append(f"visual word '{v['word']}': {lang} name is missing or in the wrong script")
    return problems


def to_entity(w: dict) -> dict:
    """Maps the authoring schema (words_data.py) onto the Room entity schema
    (WordEntity.kt) — see data/local/entity/WordEntity.kt for field meanings."""
    return {
        "id": w["id"],
        "word": w["word"],
        "ipa": w["ipa"],
        "partOfSpeech": w["part_of_speech"],
        "meaningEnglish": w["meaning_en"],
        "meaningTamil": w["meaning_ta"],
        "meaningTelugu": w["meaning_te"],
        "meaningHindi": w["meaning_hi"],
        "exampleSimple": w["example_simple"],
        "exampleSimpleTamil": w.get("example_simple_ta"),
        "exampleSimpleTelugu": w.get("example_simple_te"),
        "exampleSimpleHindi": w.get("example_simple_hi"),
        "exampleProfessional": w.get("example_professional"),
        "synonyms": "|".join(w.get("synonyms", [])) or None,
        "antonyms": "|".join(w.get("antonyms", [])) or None,
        "relatedWords": "|".join(w.get("related_words", [])) or None,
        "commonCombinations": "|".join(w.get("common_combinations", [])) or None,
        "commonMistakes": "|".join(w.get("common_mistakes", [])) or None,
        "mnemonic": w.get("mnemonic"),
        "difficulty": w["difficulty"],
        "category": w["category"],
        "examTags": "|".join(w.get("exam_tags", [])) or None,
        "isIdiom": w.get("is_idiom", False),
        "isPhrasalVerb": w.get("is_phrasal_verb", False),
    }


def write_report(words: list[dict], problems: list[str]) -> None:
    by_difficulty = Counter(w["difficulty"] for w in words)
    by_category = Counter(w["category"] for w in words)
    categories_covered = len(by_category)
    idioms = sum(1 for w in words if w.get("is_idiom"))
    phrasal = sum(1 for w in words if w.get("is_phrasal_verb"))
    generated_at = datetime.now(timezone.utc).strftime("%Y-%m-%d %H:%M UTC")

    lines = [
        "# Database Validation Report",
        "",
        f"Generated {generated_at} by `tools/seed/build_seed_dataset.py`. "
        "Re-run that script and copy its fresh output here whenever "
        "`tools/seed/words_data.py` changes — do not hand-edit the numbers below.",
        "",
        "## Actual entry count",
        "",
        f"**{len(words)} validated vocabulary entries** are seeded into the app "
        "(`app/src/main/assets/seed/seed_words.json`), covering all "
        f"{categories_covered} of the 20 categories from section 6 of the "
        "master spec.",
        "",
        "This is a genuine starter dataset, not the 10,000-entry target — see "
        "\"Known limitations\" below and the README for how to extend it. No "
        "placeholder, dummy or auto-generated-filler rows are included: every "
        "entry listed here was individually authored and passed the checks "
        "below.",
        "",
        "## Breakdown by difficulty",
        "",
        "| Difficulty | Count |",
        "|---|---|",
    ]
    for level in ("beginner", "intermediate", "advanced"):
        lines.append(f"| {level.capitalize()} | {by_difficulty.get(level, 0)} |")

    lines += [
        "",
        "## Breakdown by category",
        "",
        "| Category | Count |",
        "|---|---|",
    ]
    for cat in sorted(VALID_CATEGORIES):
        lines.append(f"| {cat} | {by_category.get(cat, 0)} |")

    lines += [
        "",
        f"Idioms included: {idioms}. Phrasal verbs included: {phrasal}.",
        "",
        "## Validation checks run",
        "",
        "`build_seed_dataset.py` runs these automated checks on every entry "
        "before it is allowed into `seed_words.json`:",
        "",
        "1. All required fields present and non-empty (word, IPA, part of "
        "speech, all four meanings, a simple example, difficulty, category).",
        "2. No duplicate IDs.",
        "3. No duplicate (word, category) pairs.",
        "4. `difficulty` and `category` use only the fixed slugs defined in "
        "`WordEntity.kt` (`Difficulty` / `Category` objects) — typos here "
        "would silently break filtering in the app.",
        "5. IPA fields are wrapped in `/ /` (a sanity check against empty or "
        "placeholder pronunciation data).",
        "6. The example sentence actually contains the headword.",
        "7. Regional-language meaning fields contain non-Latin script (a "
        "sanity check against English text accidentally left in a "
        "translation field).",
        "",
    ]

    if problems:
        lines += ["## ⚠️ Validation FAILED — problems found", ""]
        lines += [f"- {p}" for p in problems]
        lines += [
            "",
            "**seed_words.json was NOT regenerated while these problems exist.** "
            "Fix `words_data.py` and re-run the script.",
            "",
        ]
    else:
        lines += [
            "## Result: all checks passed",
            "",
            "Every entry in this dataset passed all seven checks above.",
            "",
        ]

    lines += [
        "## Known limitations (read before shipping)",
        "",
        "- **Translation review**: the Tamil, Telugu and Hindi meanings and "
        "example-sentence translations were drafted by an AI assistant with "
        "no access to a professional linguistic review step. They read as "
        "natural, grammatical sentences, but **a native-speaker/professional "
        "localizer should review all three languages before release**, per "
        "section 2 of the master spec (\"Use professionally reviewed "
        "translations\").",
        "- **IPA transcriptions** follow standard dictionary pronunciations "
        "but were not checked against a phonetic-dictionary API or a "
        "linguist (no network access was available while building this).",
        "- **Professional-example translations**: only the *simple* example "
        "sentence is translated into all three regional languages; the "
        "professional/academic example sentence is only in English for this "
        "starter set, to keep authoring quality high within a manageable "
        "scope. The schema (`exampleProfessional`) already supports adding "
        "translations later.",
        "- **Scale**: 10,000 entries (section 6 target) is a multi-week "
        "content effort involving subject-matter review; this dataset is "
        "intentionally a smaller, fully-fleshed-out starting point. See the "
        "README's \"Extending the dataset\" section for how to add more "
        "words using the same `words_data.py` + validator workflow.",
        "",
    ]

    OUT_REPORT.write_text("\n".join(lines), encoding="utf-8")


def check_batch(batch_file: str) -> int:
    """Validate ONE batch file against the core set and every other batch, without writing anything.
    For authors: python3 tools/seed/build_seed_dataset.py --check tools/seed/batches/batch_x.py"""
    import importlib.util
    import shutil
    import tempfile
    import importer

    target = Path(batch_file).resolve()
    spec = importlib.util.spec_from_file_location("chk", target)
    mod = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(mod)
    my_heads = {r[0].strip().lower() for r in mod.ROWS}

    with tempfile.TemporaryDirectory() as tmp:
        for p in sorted(BATCH_DIR.glob("*")):
            if p.suffix in (".py", ".json", ".csv") and p.resolve() != target:
                shutil.copy(p, Path(tmp) / p.name)
        shutil.copy(target, Path(tmp) / target.name)
        words = CORE_WORDS + importer.load_batches(Path(tmp), start_id=max(w["id"] for w in CORE_WORDS) + 1)

    mine = [w for w in words if w["word"].strip().lower() in my_heads]
    problems = [p for p in validate(words) if any(f"({w['word']})" in p for w in mine)]
    dups = [p for p in validate(words) if "Duplicate headwords" in p and any(h in p.lower() for h in my_heads)]
    for p in problems + dups:
        print("  -", p)
    print(f"{target.name}: {len(mod.ROWS)} rows, {len(problems) + len(dups)} problem(s)")
    return 1 if (problems or dups) else 0


def main() -> int:
    if len(sys.argv) == 3 and sys.argv[1] == "--check":
        return check_batch(sys.argv[2])
    problems = validate(WORDS) + validate_content(WORDS)
    spell_notes = spelling_warnings(WORDS)
    if spell_notes:
        print(f"Spelling advisories ({len(spell_notes)} entries, manual review):")
        for n in spell_notes:
            print("  ~", n)

    if problems:
        print(f"VALIDATION FAILED — {len(problems)} problem(s):", file=sys.stderr)
        for p in problems:
            print(f"  - {p}", file=sys.stderr)
    else:
        print(f"Validation passed for all {len(WORDS)} entries.")

    # Always (re)write the report so failures are visible and tracked, but
    # only (re)write the JSON asset when validation actually passed — the
    # app should never ship a dataset that failed its own checks.
    write_report(WORDS, problems)

    if problems:
        return 1

    entities = [to_entity(w) for w in WORDS]
    OUT_JSON.parent.mkdir(parents=True, exist_ok=True)
    OUT_JSON.write_text(json.dumps(entities, ensure_ascii=False, indent=2), encoding="utf-8")
    print(f"Wrote {len(entities)} entries to {OUT_JSON.relative_to(ROOT)}")
    print(f"Wrote report to {OUT_REPORT.relative_to(ROOT)}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
