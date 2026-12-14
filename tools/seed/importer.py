"""
Content importer for future vocabulary expansion.

Drop batch files into tools/seed/batches/ and re-run build_seed_dataset.py.
Supported batch formats (processed in sorted filename order; ids are assigned
automatically after the core set, so batches never need to know ids):

  *.py    defines ROWS (17 fields, or 14 "compact" fields without the three translated examples) = [ (word, ipa, pos, meaning_en, meaning_ta, meaning_te, meaning_hi,
                            example, example_ta, example_te, example_hi, professional_example,
                            "syn1|syn2", "ant1|ant2", difficulty, category, "TAG1|TAG2"), ... ]
  *.json  a list of dicts using the authoring schema from words_data.py (without "id")
  *.csv   header row = authoring schema keys; list fields (synonyms, antonyms,
          related_words, common_combinations, common_mistakes, exam_tags) are "|" separated;
          is_idiom / is_phrasal_verb are true/false.

Nothing is ever fabricated here: the importer only reads what the batch files contain,
and build_seed_dataset.py then validates every row.
"""
import csv
import importlib.util
import json
from pathlib import Path

ROW_FIELDS = [
    "word", "ipa", "part_of_speech", "meaning_en", "meaning_ta", "meaning_te", "meaning_hi",
    "example_simple", "example_simple_ta", "example_simple_te", "example_simple_hi",
    "example_professional", "synonyms", "antonyms", "difficulty", "category", "exam_tags",
]
LIST_FIELDS = ["synonyms", "antonyms", "related_words", "common_combinations", "common_mistakes", "exam_tags"]


def _split(value):
    return [p.strip() for p in str(value).split("|") if p.strip()] if value else []


# Compact rows omit the three translated example sentences (14 fields instead of 17).
COMPACT_FIELDS = [f for f in ROW_FIELDS if f not in ("example_simple_ta", "example_simple_te", "example_simple_hi")]


def _from_row(row: tuple) -> dict:
    if len(row) == len(ROW_FIELDS):
        d = dict(zip(ROW_FIELDS, row))
    elif len(row) == len(COMPACT_FIELDS):
        d = dict(zip(COMPACT_FIELDS, row))
    else:
        raise ValueError(
            f"row for {row[0] if row else '?'} has {len(row)} fields, expected {len(ROW_FIELDS)} or {len(COMPACT_FIELDS)}"
        )
    for f in LIST_FIELDS:
        if f in d:
            d[f] = _split(d[f])
    d["is_idiom"] = d["category"] == "idioms_and_phrases"
    d["is_phrasal_verb"] = d["category"] == "phrasal_verbs"
    return d


def _normalise_dict(d: dict) -> dict:
    d = dict(d)
    for f in LIST_FIELDS:
        v = d.get(f, [])
        d[f] = v if isinstance(v, list) else _split(v)
    for f in ("is_idiom", "is_phrasal_verb"):
        v = d.get(f, False)
        d[f] = v if isinstance(v, bool) else str(v).strip().lower() == "true"
    return d


SKIPPED_DUPLICATES: list = []


def load_batches(batch_dir: Path, start_id: int, known=()) -> list:
    """Loads every batch file in name order. A headword already present in the core set or in an
    earlier batch is skipped (first occurrence wins) and recorded in SKIPPED_DUPLICATES."""
    words = []
    for path in sorted(batch_dir.glob("*")):
        if path.suffix not in (".py", ".json", ".csv"):
            continue
        if path.suffix == ".py":
            spec = importlib.util.spec_from_file_location(path.stem, path)
            mod = importlib.util.module_from_spec(spec)
            spec.loader.exec_module(mod)
            words.extend(_from_row(r) for r in mod.ROWS)
        elif path.suffix == ".json":
            words.extend(_normalise_dict(d) for d in json.loads(path.read_text(encoding="utf-8")))
        elif path.suffix == ".csv":
            with path.open(encoding="utf-8", newline="") as fh:
                words.extend(_normalise_dict(r) for r in csv.DictReader(fh))
    seen = {k.strip().lower() for k in known}
    unique = []
    SKIPPED_DUPLICATES.clear()
    for w in words:
        key = w["word"].strip().lower()
        if key in seen:
            SKIPPED_DUPLICATES.append(w["word"])
            continue
        seen.add(key)
        unique.append(w)
    for i, w in enumerate(unique):
        w["id"] = start_id + i
    return unique
