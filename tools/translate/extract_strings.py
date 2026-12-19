"""Lists every English sentence the app shows that has no hand-written Tamil, Telugu or Hindi
translation: WordNet meanings and examples, idiom and phrasal-verb meanings, second meanings
and examples, and the hand-picked Wiktionary words. Curated words are left out (they already
carry hand-written translations).

The files are split on tabs exactly the way the app reads them, so every string here is
byte-for-byte the text the app will look up.

Usage: python3 -I tools/translate/extract_strings.py > strings.txt
"""
import gzip
import os
import sys

REPO = os.path.abspath(os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", ".."))
SEED = os.path.join(REPO, "app", "src", "main", "assets", "seed")


def rows(name):
    with gzip.open(os.path.join(SEED, name), "rt", encoding="utf-8") as f:
        header = f.readline().rstrip("\n").split("\t")
        for line in f:
            if line.strip():
                parts = line.rstrip("\n").split("\t")
                yield dict(zip(header, parts + [""] * (len(header) - len(parts))))


def strings():
    out = set()
    for r in rows("wordnet_words.tsv.gz"):
        # Familiar words are never shown as daily words, and WordNet idioms / phrasal verbs are
        # replaced by the phrase pool, but both can still open from search, so keep them.
        out.add(r["meaning"])
        out.add(r["example"])
    for r in rows("phrases.tsv.gz"):
        out.update((r["meaning"], r["meaning2"], r["example"]))
    for r in rows("wiktionary_words.tsv.gz"):
        out.update((r["meaning"], r["example"]))
    return sorted(s for s in out if s.strip())


if __name__ == "__main__":
    for s in strings():
        sys.stdout.write(s + "\n")
