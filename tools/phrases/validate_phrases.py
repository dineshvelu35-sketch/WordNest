"""Checks the shipped idiom and phrasal-verb pool (app/src/main/assets/seed/phrases.tsv.gz) and the
curated phrases in seed_words.json. Exits 1 on any problem.

Checks: one entry per expression (also across spelling variants such as on/upon, onto/on to,
round/around, -ise/-ize, plough/plow, and against the curated words); every phrasal row is typed
"phrasal verb" or "verb + preposition" by the same rule as build_phrases.py; meaning present and
different from the expression; example is one sentence that uses the expression.

Usage: python3 -I tools/phrases/validate_phrases.py
"""
import collections
import gzip
import json
import os
import re
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
REPO = os.path.abspath(os.path.join(HERE, "..", ".."))
sys.path.insert(0, HERE)
from build_phrases import PURE_PREPOSITIONS, contains_expression, norm_key  # noqa: E402

ADVERB_ONLY = {"up", "down", "out", "away", "back", "apart", "aside", "together", "forward", "forwards",
               "ahead", "home", "overboard", "upward", "upwards", "downward", "downwards"}


# Different expressions that only look like variants ("put upon" = take advantage of someone).
NOT_VARIANTS = {"put upon"}


def loose(word):
    w = word.lower().replace("-", " ")
    if w in NOT_VARIANTS:
        return w
    w = re.sub(r"\bon to\b", "onto", w)
    w = re.sub(r"\bin to\b", "into", w)
    w = re.sub(r"(i)s(e|ed|es|ing)\b", r"\1z\2", w)
    for a, b in (("plough", "plow"), ("centre", "center"), ("colour", "color"), ("towards", "toward"),
                 ("upon", "on"), ("round", "around"), ("aaround", "around"), ("labour", "labor")):
        w = w.replace(a, b)
    return norm_key(w)


def names(name):
    return {norm_key(l) for l in open(os.path.join(HERE, name), encoding="utf-8") if l.strip() and not l.startswith("#")}


def main():
    path = os.path.join(REPO, "app", "src", "main", "assets", "seed", "phrases.tsv.gz")
    with gzip.open(path, "rt", encoding="utf-8") as f:
        header = f.readline().rstrip("\n").split("\t")
        rows = [dict(zip(header, l.rstrip("\n").split("\t"))) for l in f if l.strip()]
    curated = [w for w in json.load(open(os.path.join(REPO, "app/src/main/assets/seed/seed_words.json")))
               if w.get("isIdiom") or w.get("isPhrasalVerb")]
    idiomatic, plain = names("idiomatic_prepositional.txt"), names("verb_preposition.txt")
    problems = collections.defaultdict(list)

    seen = collections.defaultdict(list)
    for r in rows:
        seen[loose(r["word"])].append(r["word"])
    for w in curated:
        seen[loose(w["word"])].append("curated:" + w["word"])
    for k, v in seen.items():
        if len(v) > 1:
            problems["duplicate"].append(" / ".join(v))

    for r in rows:
        word, kind, typ = r["word"], r["kind"], r.get("type", "")
        if kind == "phrasal":
            toks = word.lower().split()
            k = norm_key(word)
            expected = "verb + preposition" if (k in plain or (len(toks) == 2 and toks[1] in PURE_PREPOSITIONS and k not in idiomatic)) else "phrasal verb"
            if typ != expected:
                problems["classification"].append(f"{word}: {typ} (expected {expected})")
            if typ == "verb + preposition" and any(t in ADVERB_ONLY for t in toks[1:]):
                problems["classification"].append(f"{word}: adverb particle but typed verb + preposition")
            if "oneself" in toks:
                problems["classification"].append(f"{word}: reflexive, not a phrasal verb")
        elif typ != "idiom":
            problems["classification"].append(f"{word}: idiom row typed {typ}")
        m, ex = r["meaning"].strip(), r["example"].strip()
        if len(m) < 6 or norm_key(m) == norm_key(word):
            problems["meaning"].append(f"{word}: {m!r}")
        if not contains_expression(ex, word):
            problems["example does not use the expression"].append(f"{word}: {ex}")
        if not (ex[:1].isupper() and ex[-1:] in ".!?") or len(ex.split()) < 4 or "\t" in ex:
            problems["example form"].append(f"{word}: {ex}")
    for w in curated:
        if not w.get("exampleSimple") or not w.get("meaningEnglish"):
            problems["curated incomplete"].append(w["word"])

    types = collections.Counter(r.get("type") for r in rows)
    print(f"rows {len(rows)}: {dict(types)}; curated idioms {sum(1 for w in curated if w.get('isIdiom'))}, "
          f"curated phrasal {sum(1 for w in curated if w.get('isPhrasalVerb'))}")
    for k, v in problems.items():
        print(f"{k}: {len(v)}")
        for x in v[:40]:
            print("   ", x)
    sys.exit(1 if problems else 0)


if __name__ == "__main__":
    main()
