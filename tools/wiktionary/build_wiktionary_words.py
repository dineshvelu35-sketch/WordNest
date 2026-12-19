"""Builds app/src/main/assets/seed/wiktionary_words.tsv.gz: a small, hand-picked set of useful
words that Open English WordNet does not have, with definitions from English Wiktionary
(CC BY-SA 4.0, via the Vuizur/Wiktionary-Dictionaries TSV) and example sentences written for
WordNest.

Why so few: almost everything Wiktionary has beyond WordNet is an inflection, a name, a rare
species or an old sense. Each word here was read and chosen by hand (allowlist.tsv).

Ids start at 300000 and are kept in wiktionary_ids.tsv, so a rebuild never changes an id.

Usage: python3 -I tools/wiktionary/build_wiktionary_words.py \
          --tsv "English-English Wiktionary dictionary.tsv" --freq en_full.txt
"""
import argparse, csv, gzip, os, re, sys

HERE = os.path.dirname(os.path.abspath(__file__))
REPO = os.path.abspath(os.path.join(HERE, "..", ".."))
sys.path.insert(0, os.path.join(REPO, "tools", "wordnet"))
from build_wordnet import load_freq, FAMILIAR_MAX_RANK, BEGINNER_MAX_RANK, INTERMEDIATE_MAX_RANK  # noqa: E402

FIRST_ID = 300000
POS = {"noun": "noun", "verb": "verb", "adj": "adjective", "adv": "adverb"}
COLUMNS = ["id", "word", "ipa", "pos", "meaning", "example", "synonyms", "antonyms", "difficulty",
           "category", "idiom", "phrasal", "rank", "sense"]


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--tsv", required=True)
    ap.add_argument("--freq", required=True)
    args = ap.parse_args()
    rank, _ = load_freq(args.freq)

    allow = []
    with open(os.path.join(HERE, "allowlist.tsv"), encoding="utf-8") as f:
        for line in f:
            if not line.strip() or line.startswith("#"):
                continue
            word, meaning, example = (line.rstrip("\n").split("\t") + ["", ""])[:3]
            allow.append((word.strip(), meaning.strip(), example.strip()))
    wanted = {w for w, _, _ in allow}

    wikt = {}
    with open(args.tsv, encoding="utf-8") as f:
        for line in f:
            head, _, body = line.rstrip("\n").partition("\t")
            w = head.split("|")[0]
            if w not in wanted or w in wikt:
                continue
            pos = re.findall(r"<i>(\w+)</i>", body)
            first = re.search(r"<li>(.*?)</li>", body)
            if pos and first:
                d = re.sub(r"<[^>]+>", "", first.group(1)).strip()
                d = re.sub(r"^\([^)]*\)\s*", "", d)
                wikt[w] = (POS.get(pos[0], pos[0]), d)

    ids_path = os.path.join(HERE, "wiktionary_ids.tsv")
    ids = {}
    if os.path.exists(ids_path):
        with open(ids_path, encoding="utf-8") as f:
            for line in f:
                k, v = line.rstrip("\n").split("\t")
                ids[k] = int(v)
    next_id = max(ids.values(), default=FIRST_ID - 1) + 1

    rows, problems = [], []
    for word, meaning, example in allow:
        if word not in wikt:
            problems.append(f"not in Wiktionary: {word}")
            continue
        pos, definition = wikt[word]
        meaning = meaning or definition
        if not re.search(r"\b" + re.escape(word[:max(4, len(word) - 3)]), example.lower()):
            problems.append(f"example does not use the word: {word}")
        r = rank.get(word, 0)
        if 0 < r <= FAMILIAR_MAX_RANK:
            level = "familiar"
        elif r <= BEGINNER_MAX_RANK:
            level = "beginner"
        elif r <= INTERMEDIATE_MAX_RANK:
            level = "intermediate"
        else:
            level = "advanced"
        if word not in ids:
            ids[word] = next_id
            next_id += 1
        rows.append({"id": ids[word], "word": word[0].upper() + word[1:], "ipa": "", "pos": pos,
                     "meaning": meaning.rstrip(".") + ".", "example": example, "synonyms": "",
                     "antonyms": "", "difficulty": level,
                     "category": "advanced_english_vocabulary" if level == "advanced" else "everyday_english",
                     "idiom": 0, "phrasal": 0, "rank": r, "sense": 1})
    if problems:
        print("\n".join(problems))
        sys.exit(1)
    with open(ids_path, "w", encoding="utf-8") as f:
        for k, v in sorted(ids.items(), key=lambda kv: kv[1]):
            f.write(f"{k}\t{v}\n")
    out = os.path.join(REPO, "app/src/main/assets/seed/wiktionary_words.tsv.gz")
    with gzip.open(out, "wt", encoding="utf-8", newline="") as f:
        w = csv.DictWriter(f, fieldnames=COLUMNS, delimiter="\t", lineterminator="\n")
        w.writeheader()
        for row in sorted(rows, key=lambda r: r["id"]):
            w.writerow(row)
    levels = {}
    for r in rows:
        levels[r["difficulty"]] = levels.get(r["difficulty"], 0) + 1
    print(len(rows), "words", levels)


if __name__ == "__main__":
    main()
