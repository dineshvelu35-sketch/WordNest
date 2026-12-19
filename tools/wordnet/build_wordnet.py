#!/usr/bin/env python3
"""Builds the large WordNet-based word pool shipped with WordNest.

Inputs (clone them anywhere and pass the paths):
  --oewn  a checkout of https://github.com/globalwordnet/english-wordnet  (CC BY 4.0)
  --freq  hermitdave/FrequencyWords content/2018/en/en_full.txt            (MIT)
  --cmu   cmusphinx/cmudict cmudict.dict                                   (BSD 2-clause)

Output:
  app/src/main/assets/seed/wordnet_words.tsv.gz   one word per line, loaded into Room in the background
  docs/WORDNET_IMPORT_REPORT.md                     counts per level, category and pool, and how long
                                                    each daily pool lasts

Nothing here is invented: every meaning, example, synonym and antonym comes straight from Open
English WordNet. This script only filters, ranks and maps categories.

Run:  python3 tools/wordnet/build_wordnet.py --oewn ../english-wordnet --freq en_full.txt --cmu cmudict.dict
"""
import argparse
import collections
import glob
import gzip
import os
import re
import sys

import yaml

REPO = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
OUT_ASSET = os.path.join(REPO, "app/src/main/assets/seed/wordnet_words.tsv.gz")
OUT_REPORT = os.path.join(REPO, "docs/WORDNET_IMPORT_REPORT.md")
CURATED = os.path.join(REPO, "app/src/main/assets/seed/seed_words.json")

FIRST_ID = 100000  # curated seed ids stay below this forever

# Words this common are "familiar": almost every learner already knows them, so they never
# appear as a daily word. Ranks come from subtitle frequency (1 = most common).
FAMILIAR_MAX_RANK = 1500
BEGINNER_MAX_RANK = 9000
INTERMEDIATE_MAX_RANK = 30000
# Below this many occurrences in the subtitle corpus a single word is treated as too obscure
# (chemical names, rare taxonomy) to be a daily word.
MIN_COUNT = 3

PARTICLES = {
    "up", "down", "out", "off", "in", "on", "over", "away", "back", "through", "along",
    "around", "round", "about", "across", "by", "for", "after", "into", "onto", "under",
    "together", "apart", "ahead", "forward", "forth", "aside", "with", "at", "to", "from",
    "upon", "of", "against", "behind", "past", "without", "out of", "up to", "up with",
}
FUNCTION_WORDS = {"the", "a", "an", "of", "in", "on", "at", "to", "by", "for", "with", "one's",
                  "someone", "something", "one", "it", "and", "or", "as", "all", "no", "not"}

SENSITIVE_DEF = re.compile(
    r"\b(vulgar|obscene|offensive|derogatory|disparaging|slur|ethnic|sexual|sexually|genital|genitals|penis|"
    r"vagina|vulva|testicle|copulat\w*|coitus|intercourse|prostitut\w*|pornograph\w*|erotic|masturbat\w*|"
    r"homosexual|lesbian|marijuana|cannabis|cocaine|heroin|narcotic|hallucinogen\w*|intoxicat\w*|"
    r"excrement|feces|faeces|urinat\w*|defecat\w*|nazi|swastika|racist|racial|negro|"
    r"torture|suicide|murder|rape|slang|nonstandard|informal term for a (?:man|woman))\b",
    re.IGNORECASE)
BLOCKED_WORDS = {
    "reefer", "blackface", "homosexual", "homophobic", "swastika", "bubo", "stalking", "knucklehead",
    "bastard", "bitch", "whore", "slut", "crap", "damn", "hell", "booze", "boozer", "junkie", "pimp",
}

POS_NAME = {"n": "noun", "v": "verb", "a": "adjective", "s": "adjective", "r": "adverb"}

CATEGORY_BY_LEXFILE = {
    "noun.feeling": "emotions_and_feelings", "verb.emotion": "emotions_and_feelings",
    "noun.food": "food_and_nature", "noun.plant": "food_and_nature", "noun.animal": "food_and_nature",
    "verb.consumption": "food_and_nature",
    "noun.body": "health_and_lifestyle", "verb.body": "health_and_lifestyle", "noun.state": "health_and_lifestyle",
    "noun.communication": "professional_communication", "verb.communication": "spoken_english",
    "noun.cognition": "academic_english", "verb.cognition": "academic_english", "noun.attribute": "academic_english",
    "noun.relation": "academic_english",
    "noun.possession": "business_english", "verb.possession": "business_english", "noun.group": "business_english",
    "noun.artifact": "technology", "verb.creation": "technology",
    "noun.substance": "science", "noun.phenomenon": "science", "noun.process": "science", "noun.object": "science",
    "noun.shape": "science", "noun.quantity": "science", "verb.weather": "science", "verb.change": "science",
    "noun.location": "travel", "verb.motion": "travel", "noun.time": "travel", "noun.event": "travel",
    "noun.person": "personality_and_behaviour", "verb.social": "personality_and_behaviour",
    "noun.motive": "personality_and_behaviour",
    "noun.act": "everyday_english", "verb.contact": "everyday_english", "verb.perception": "everyday_english",
    "verb.stative": "everyday_english", "verb.competition": "competitive_examinations",
    "noun.Tops": "everyday_english",
}

ARPA_TO_IPA = {
    "AA": "ɑː", "AE": "æ", "AH": "ʌ", "AO": "ɔː", "AW": "aʊ", "AY": "aɪ", "B": "b", "CH": "tʃ", "D": "d",
    "DH": "ð", "EH": "e", "ER": "ɜːr", "EY": "eɪ", "F": "f", "G": "ɡ", "HH": "h", "IH": "ɪ", "IY": "iː",
    "JH": "dʒ", "K": "k", "L": "l", "M": "m", "N": "n", "NG": "ŋ", "OW": "oʊ", "OY": "ɔɪ", "P": "p",
    "R": "r", "S": "s", "SH": "ʃ", "T": "t", "TH": "θ", "UH": "ʊ", "UW": "uː", "V": "v", "W": "w",
    "Y": "j", "Z": "z", "ZH": "ʒ",
}
VOWELS = {"AA", "AE", "AH", "AO", "AW", "AY", "EH", "ER", "EY", "IH", "IY", "OW", "OY", "UH", "UW"}


def arpabet_to_ipa(phones):
    """CMUdict ARPAbet to a broad IPA transcription with a primary stress mark."""
    out = []
    pending_stress = False
    for i, p in enumerate(phones):
        base = re.sub(r"\d", "", p)
        stress = p[-1] if p[-1].isdigit() else None
        sym = ARPA_TO_IPA.get(base)
        if sym is None:
            return None
        if base == "AH" and stress == "0":
            sym = "ə"
        if base == "ER" and stress == "0":
            sym = "ər"
        if stress == "1":
            # put the stress mark before the syllable onset (the consonants right before the vowel)
            j = len(out)
            while j > 0 and out[j - 1][1] not in VOWELS and out[j - 1][1] != "|":
                j -= 1
            # keep at most one onset consonant cluster of length <= 2 behind the mark
            if len(out) - j > 2:
                j = len(out) - 2
            out.insert(j, ("ˈ", "|"))
        out.append((sym, base))
    return "/" + "".join(s for s, _ in out) + "/"


def load_freq(path):
    rank, count = {}, {}
    with open(path, encoding="utf-8", errors="ignore") as f:
        for i, line in enumerate(f, 1):
            parts = line.split()
            if len(parts) != 2:
                continue
            w, c = parts[0].lower(), int(parts[1])
            if w not in rank:
                rank[w] = i
                count[w] = c
    return rank, count


def load_cmu(path):
    pron = {}
    with open(path, encoding="utf-8", errors="ignore") as f:
        for line in f:
            line = line.split("#")[0].strip()
            if not line:
                continue
            parts = line.split()
            w = parts[0]
            if "(" in w:
                continue
            ipa = arpabet_to_ipa(parts[1:])
            if ipa:
                pron[w.lower()] = ipa
    return pron


def load_yaml(path):
    with open(path, encoding="utf-8") as f:
        return yaml.load(f, Loader=yaml.CSafeLoader)


def text_of(x):
    if isinstance(x, dict):
        return str(x.get("text", "")).strip()
    return str(x).strip()


def clean_sentence(s):
    s = s.strip().strip('"').strip()
    if not s:
        return s
    s = s[0].upper() + s[1:]
    if s[-1] not in ".!?":
        s += "."
    return s


GOOD_LEMMA = re.compile(r"^[a-z][a-z' -]*[a-z]$")


def example_uses(example, lemma):
    """True when the example sentence visibly contains the headword (or a simple inflection)."""
    e = example.lower()
    first = lemma.split(" ")[0]
    stem = first[:-1] if first.endswith("e") and len(first) > 3 else first
    if " " in lemma:
        rest = lemma.split(" ", 1)[1]
        return stem in e and rest.split(" ")[-1] in e
    return re.search(r"\b" + re.escape(stem), e) is not None


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--oewn", required=True)
    ap.add_argument("--freq", required=True)
    ap.add_argument("--cmu", required=True)
    args = ap.parse_args()

    ydir = os.path.join(args.oewn, "src", "yaml")
    rank, count = load_freq(args.freq)
    cmu = load_cmu(args.cmu)

    synsets = {}
    for path in glob.glob(os.path.join(ydir, "*.yaml")):
        name = os.path.basename(path)[:-5]
        if name.startswith("entries") or name == "frames":
            continue
        for sid, data in (load_yaml(path) or {}).items():
            data["_lexfile"] = name
            synsets[sid] = data

    sense_to_lemma = {}
    entries = {}
    for path in sorted(glob.glob(os.path.join(ydir, "entries-*.yaml"))):
        base = os.path.basename(path)
        if base.endswith("-name.yaml") or base.startswith("entries-0"):
            continue  # proper names and numerals are not vocabulary
        for lemma, by_pos in (load_yaml(path) or {}).items():
            entries[lemma] = by_pos
            for pos, e in by_pos.items():
                for s in e.get("sense", []):
                    sense_to_lemma[s["id"]] = lemma

    curated = set()
    try:
        import json
        with open(CURATED, encoding="utf-8") as f:
            for w in json.load(f):
                curated.add(w["word"].lower())
    except FileNotFoundError:
        pass

    rows = []
    skipped = collections.Counter()
    for lemma, by_pos in entries.items():
        if not GOOD_LEMMA.match(lemma) or "  " in lemma:
            skipped["format"] += 1
            continue
        if lemma.lower() in curated:
            skipped["already curated"] += 1
            continue
        tokens = lemma.split(" ")
        # choose the part of speech with the most senses (ties: noun, verb, adjective, adverb)
        order = {"n": 0, "v": 1, "a": 2, "s": 2, "r": 3}
        pos_key = max(by_pos.keys(), key=lambda p: (len(by_pos[p].get("sense", [])), -order.get(p, 9)))
        if len(tokens) > 1 and "v" in by_pos:
            # a multiword verb ("back up", "break the ice") is learned as a verb phrase even when the
            # noun spelling of the same words has more senses
            pos_key = "v"
        entry = by_pos[pos_key]
        senses = entry.get("sense", [])
        if not senses:
            skipped["no sense"] += 1
            continue
        first = synsets.get(senses[0]["synset"])
        if not first or not first.get("definition"):
            skipped["no definition"] += 1
            continue
        lexfile = first["_lexfile"]
        definition = clean_sentence(text_of(first["definition"][0]))
        if len(definition) < 8:
            skipped["short definition"] += 1
            continue
        if SENSITIVE_DEF.search(definition) or lemma.lower() in BLOCKED_WORDS:
            # a family app for every age: no vulgar, sexual, slur or drug-slang entries
            skipped["sensitive"] += 1
            continue

        example = ""
        for s in senses[:4]:
            ss = synsets.get(s["synset"], {})
            for ex in ss.get("example", []) or []:
                t = text_of(ex)
                if 12 <= len(t) <= 160 and example_uses(t, lemma):
                    example = clean_sentence(t)
                    break
            if example:
                break

        synonyms = [m for m in first.get("members", []) if m != lemma and GOOD_LEMMA.match(m)][:4]
        antonyms = []
        for s in senses[:3]:
            for a in s.get("antonym", []) or []:
                al = sense_to_lemma.get(a)
                if al and al not in antonyms and GOOD_LEMMA.match(al):
                    antonyms.append(al)
        antonyms = antonyms[:3]

        ipa = ""
        pr = entry.get("pronunciation") or []
        if pr:
            v = pr[0].get("value") if isinstance(pr[0], dict) else str(pr[0])
            if v:
                ipa = "/" + v.strip("/") + "/"
        if not ipa and len(tokens) == 1:
            ipa = cmu.get(lemma, "")

        is_phrasal = False
        is_idiom = False
        pos_name = POS_NAME.get(pos_key, "noun")
        if len(tokens) > 1:
            if pos_key == "v" and 2 <= len(tokens) <= 3 and all(t in PARTICLES for t in tokens[1:]):
                is_phrasal = True
            elif pos_key == "r" or pos_key in ("a", "s"):
                is_idiom = True
            elif pos_key == "v":
                is_idiom = True
            elif pos_key == "n" and any(t in FUNCTION_WORDS for t in tokens[1:-1]) and lexfile in (
                    "noun.act", "noun.state", "noun.feeling", "noun.event", "noun.time", "noun.attribute",
                    "noun.person", "noun.communication", "noun.cognition") and not definition.startswith("("):
                # "rule of thumb", "jack of all trades", "flash in the pan"
                is_idiom = True
            else:
                skipped["multiword compound"] += 1
                continue

        if is_phrasal:
            category, difficulty, r = "phrasal_verbs", "intermediate", 0
        elif is_idiom:
            category, difficulty, r = "idioms_and_phrases", "intermediate", 0
            if pos_name == "verb":
                pos_name = "idiom"
            else:
                pos_name = "phrase"
        else:
            w = lemma.lower()
            r = rank.get(w, 0)
            c = count.get(w, 0)
            if "-" in w and r == 0:
                parts = [p for p in w.split("-") if p]
                if parts and all(p in rank for p in parts):
                    r = max(rank[p] for p in parts) * 4
                    c = MIN_COUNT
            if c < MIN_COUNT:
                skipped["too rare"] += 1
                continue
            if lexfile in ("noun.animal", "noun.plant") and c < 30:
                skipped["rare species"] += 1
                continue
            if 0 < r <= FAMILIAR_MAX_RANK:
                difficulty = "familiar"
            elif r <= BEGINNER_MAX_RANK:
                difficulty = "beginner"
            elif r <= INTERMEDIATE_MAX_RANK:
                difficulty = "intermediate"
            else:
                difficulty = "advanced"
            category = CATEGORY_BY_LEXFILE.get(lexfile)
            if category is None:
                category = "advanced_english_vocabulary" if difficulty == "advanced" else "everyday_english"
            if difficulty == "advanced" and category in ("everyday_english",):
                category = "advanced_english_vocabulary"

        word_out = lemma[0].upper() + lemma[1:]
        base_row = {
            "word": word_out, "ipa": ipa, "pos": pos_name, "meaning": definition, "example": example,
            "synonyms": "|".join(synonyms), "antonyms": "|".join(antonyms), "difficulty": difficulty,
            "category": category, "idiom": int(is_idiom), "phrasal": int(is_phrasal), "rank": r,
            "lexfile": lexfile, "sense": 1,
        }
        rows.append(base_row)
        if is_idiom or is_phrasal:
            # Each further meaning of an idiom or phrasal verb is its own entry ("take off" = remove
            # clothes / leave the ground / become popular). Learners need every meaning, and the daily
            # schedule keeps two meanings of one phrase far apart.
            seen = {definition.lower()}
            for n, s in enumerate(senses[1:5], start=2):
                ss = synsets.get(s["synset"], {})
                if not ss.get("definition"):
                    continue
                d = clean_sentence(text_of(ss["definition"][0]))
                if len(d) < 8 or d.lower() in seen:
                    continue
                seen.add(d.lower())
                ex = ""
                for e in ss.get("example", []) or []:
                    t = text_of(e)
                    if 12 <= len(t) <= 160 and example_uses(t, lemma):
                        ex = clean_sentence(t)
                        break
                syn = [m for m in ss.get("members", []) if m != lemma and GOOD_LEMMA.match(m)][:4]
                rows.append(dict(base_row, meaning=d, example=ex, synonyms="|".join(syn), antonyms="", sense=n))

    # Stable ids: alphabetical order, so a rebuild with the same WordNet release gives the same ids.
    rows.sort(key=lambda x: (x["word"].lower(), x["sense"]))
    for i, row in enumerate(rows):
        row["id"] = FIRST_ID + i

    def clean(s):
        return s.replace("\t", " ").replace("\n", " ")

    os.makedirs(os.path.dirname(OUT_ASSET), exist_ok=True)
    cols = ["id", "word", "ipa", "pos", "meaning", "example", "synonyms", "antonyms", "difficulty", "category",
            "idiom", "phrasal", "rank", "sense"]
    with gzip.open(OUT_ASSET, "wt", encoding="utf-8", compresslevel=9) as f:
        f.write("\t".join(cols) + "\n")
        for row in rows:
            f.write("\t".join(clean(str(row[c])) for c in cols) + "\n")

    by_level = collections.Counter(r["difficulty"] for r in rows if not r["idiom"] and not r["phrasal"])
    by_cat = collections.Counter(r["category"] for r in rows)
    idioms = sum(r["idiom"] for r in rows)
    phrasal = sum(r["phrasal"] for r in rows)
    with_ex = sum(1 for r in rows if r["example"])
    with_ipa = sum(1 for r in rows if r["ipa"])
    daily_pool = sum(by_level[k] for k in ("beginner", "intermediate", "advanced"))

    lines = [
        "# WordNet import report",
        "",
        "Generated by `tools/wordnet/build_wordnet.py` from Open English WordNet (CC BY 4.0, derived from",
        "Princeton WordNet), ranked with FrequencyWords (MIT) and pronounced with CMUdict (BSD).",
        "Do not edit by hand.",
        "",
        f"**{len(rows):,} entries** written to `app/src/main/assets/seed/wordnet_words.tsv.gz` "
        f"(ids {FIRST_ID} to {FIRST_ID + len(rows) - 1}), on top of the 2,540 curated words.",
        "",
        "| Pool | Count |",
        "|---|---|",
        f"| Familiar (never a daily word) | {by_level['familiar']:,} |",
        f"| Beginner | {by_level['beginner']:,} |",
        f"| Intermediate | {by_level['intermediate']:,} |",
        f"| Advanced | {by_level['advanced']:,} |",
        f"| Idioms and phrases | {idioms:,} |",
        f"| Phrasal verbs | {phrasal:,} |",
        f"| With an example sentence | {with_ex:,} |",
        f"| With a pronunciation | {with_ipa:,} |",
        "",
        "## How long the daily pools last (no repeats)",
        "",
        f"Daily words come from beginner, intermediate and advanced together ({daily_pool:,} WordNet words plus the curated",
        "words), because a learner moves up a level when a level runs out.",
        "",
        "| Words per day | Years before any repeat |",
        "|---|---|",
    ]
    for n in (1, 3, 5, 10):
        lines.append(f"| {n} | {(daily_pool + 2400) / (n * 365):.1f} |")
    lines += [
        "",
        f"Idiom of the day: {(idioms + 105) / 365:.1f} years. Phrasal verb of the day: {(phrasal + 140) / 365:.1f} years.",
        "",
        "## By category",
        "",
        "| Category | Count |",
        "|---|---|",
    ] + [f"| {k} | {v:,} |" for k, v in sorted(by_cat.items())] + [
        "",
        "## Skipped",
        "",
        "| Reason | Count |",
        "|---|---|",
    ] + [f"| {k} | {v:,} |" for k, v in skipped.most_common()]
    with open(OUT_REPORT, "w", encoding="utf-8") as f:
        f.write("\n".join(lines) + "\n")
    print("\n".join(lines))
    print("asset bytes", os.path.getsize(OUT_ASSET))


if __name__ == "__main__":
    sys.exit(main())
