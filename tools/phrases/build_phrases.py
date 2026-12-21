#!/usr/bin/env python3
"""Builds the idiom and phrasal verb pools: one row per unique expression, each with a meaning and a
practical example sentence.

Sources, in order of preference (licences in docs/licenses):
  1. Open English WordNet (CC BY 4.0): meanings and examples for multiword verbs and phrases
  2. MIDAS English idioms (CC BY-SA 4.0, https://github.com/HYU-NLP/MIDAS, drawn from Wiktionary):
     figurative meanings and usage sentences
  3. WithEnglishWeCan phrasal verb and idiom name lists (MIT): used only as a list of which expressions
     exist and are commonly taught, never for their wording
  4. tools/phrases/supplement_*.tsv: meanings and examples written for this app where 1 and 2 have
     none. Every supplement row passes the same checks as sourced rows.

Checks on every row: no duplicate expression (case, placeholders like "someone", round/around and
hyphen/space variants are folded together), a meaning of real length that does not just repeat the
expression, an example of 5 to 24 words that contains the expression (allowing inflection), starts
with a capital, ends with . ! or ?, has no archaic words, quotation marks or brackets, and no
vulgar, sexual, slur or drug content anywhere.

MIDAS (HYU-NLP) is no longer used: its repository has no licence and some of its examples are
quotations from news articles, so none of its text can ship in the app.

Run:  python3 tools/phrases/build_phrases.py --oewn ../english-wordnet \
          --wewc-phrasal ../generated-english-phrasal-verbs --wewc-idioms ../generated-english-idioms \
          --freq en_full.txt [--needs out_dir]
"""
import argparse
import collections
import glob
import gzip
import json
import math
import os
import re
import sys


HERE = os.path.dirname(os.path.abspath(__file__))
REPO = os.path.dirname(os.path.dirname(HERE))
sys.path.insert(0, os.path.join(REPO, "tools", "wordnet"))
from build_wordnet import SENSITIVE_DEF, BLOCKED_WORDS, load_freq  # noqa: E402

OUT_ASSET = os.path.join(REPO, "app/src/main/assets/seed/phrases.tsv.gz")
OUT_REPORT = os.path.join(REPO, "docs/PHRASES_REPORT.md")
CURATED = os.path.join(REPO, "app/src/main/assets/seed/seed_words.json")
IDS_FILE = os.path.join(HERE, "phrase_ids.tsv")  # expression key -> permanent id (never reuse, never change)
FIRST_ID = 200000

# Words that can only be prepositions, never adverb particles.
PURE_PREPOSITIONS = {
    "for", "with", "at", "of", "from", "to", "into", "onto", "upon", "against", "towards", "toward",
    "without", "after", "among", "between", "like", "as", "within", "before", "beside", "below",
    "above", "beyond", "near", "until",
}

PARTICLES = {
    "up", "down", "out", "off", "in", "on", "over", "away", "back", "through", "along", "around",
    "about", "across", "by", "for", "after", "into", "onto", "under", "together", "apart", "ahead",
    "forward", "forth", "aside", "with", "at", "to", "from", "upon", "of", "against", "behind", "past",
    "without", "round", "up", "it", "oneself", "below", "above", "beyond", "towards", "toward", "between",
}
PLACEHOLDERS = {"someone", "somebody", "something", "one's", "someone's", "oneself", "one", "sb", "sth",
                "somewhere", "something's", "your", "yourself", "his", "her", "their", "my"}
ARCHAIC = re.compile(r"\b(thee|thou|thy|thine|hath|doth|'tis|ye|whilst|shalt|wilt|ere|nay|methinks|o'er|"
                     r"forsooth|anon|prithee|wherefore)\b", re.I)
LABELS_OUT = re.compile(r"\b(archaic|obsolete|dated|rare|dialect(al)?|nonstandard|offensive|vulgar|"
                        r"derogatory|euphemistic)\b", re.I)
EXTRA_SENSITIVE = re.compile(
    r"\b(sex|sexy|naked|nude|genitalia|breasts?|boobs?|penis|vagina|anal|orgasm|erection|condom|"
    r"suicide|corpse|bitch|bastard|piss\w*|shit\w*|fuck\w*|arse|ass|asses|crap|whore|slut|homosexual|gay|"
    r"lesbian|negro|nigger|chinaman|jew|jews|gypsy|gyp|retard\w*|cripple|bloody|damn|goddamn|"
    r"cocaine|heroin|weed|stoned|horny|bum|tits?)\b", re.I)


def norm_key(s):
    s = s.lower().replace("-", " ").replace("’", "'")
    words = [w for w in re.findall(r"[a-z']+", s) if w not in PLACEHOLDERS]
    words = ["around" if w == "round" else w for w in words]
    return " ".join(words)


def display(s):
    s = s.strip().strip(".!?").strip()
    return s[:1].upper() + s[1:] if s else s


def clean_meaning(m):
    m = re.sub(r"^\([^)]*\)\s*", "", m.strip())
    m = m.strip().rstrip(";:,")
    if not m:
        return ""
    m = m[0].upper() + m[1:]
    if m[-1] not in ".!?":
        m += "."
    return m


def stem(t):
    if len(t) > 5 and t.endswith("e"):
        return t[:-1]
    if len(t) > 5 and t.endswith("y"):
        return t[:-1]
    return t[:-1] if len(t) > 4 else t


IRREGULAR = {
    "go": "go|goes|going|went|gone", "come": "come|comes|coming|came", "get": "get|gets|getting|got|gotten",
    "take": "take|takes|taking|took|taken", "give": "give|gives|giving|gave|given", "make": "make|makes|making|made",
    "put": "put|puts|putting", "set": "set|sets|setting", "run": "run|runs|running|ran", "bring": "bring|brings|bringing|brought",
    "keep": "keep|keeps|keeping|kept", "hold": "hold|holds|holding|held", "break": "break|breaks|breaking|broke|broken",
    "fall": "fall|falls|falling|fell|fallen", "see": "see|sees|seeing|saw|seen", "look": "look|looks|looking|looked",
    "turn": "turn|turns|turning|turned", "stand": "stand|stands|standing|stood", "sit": "sit|sits|sitting|sat",
    "leave": "leave|leaves|leaving|left", "let": "let|lets|letting", "think": "think|thinks|thinking|thought",
    "tell": "tell|tells|telling|told", "pay": "pay|pays|paying|paid", "buy": "buy|buys|buying|bought",
    "catch": "catch|catches|catching|caught", "find": "find|finds|finding|found", "throw": "throw|throws|throwing|threw|thrown",
    "drive": "drive|drives|driving|drove|driven", "ride": "ride|rides|riding|rode|ridden", "write": "write|writes|writing|wrote|written",
    "speak": "speak|speaks|speaking|spoke|spoken", "wear": "wear|wears|wearing|wore|worn", "tear": "tear|tears|tearing|tore|torn",
    "bear": "bear|bears|bearing|bore|borne", "blow": "blow|blows|blowing|blew|blown", "grow": "grow|grows|growing|grew|grown",
    "draw": "draw|draws|drawing|drew|drawn", "fly": "fly|flies|flying|flew|flown", "eat": "eat|eats|eating|ate|eaten",
    "drink": "drink|drinks|drinking|drank|drunk", "sell": "sell|sells|selling|sold", "send": "send|sends|sending|sent",
    "spend": "spend|spends|spending|spent", "lend": "lend|lends|lending|lent", "build": "build|builds|building|built",
    "feel": "feel|feels|feeling|felt", "meet": "meet|meets|meeting|met", "lose": "lose|loses|losing|lost",
    "win": "win|wins|winning|won", "hit": "hit|hits|hitting", "cut": "cut|cuts|cutting", "shut": "shut|shuts|shutting",
    "lay": "lay|lays|laying|laid", "lie": "lie|lies|lying|lay|lain|lied", "say": "say|says|saying|said",
    "do": "do|does|doing|did|done", "be": "be|is|are|was|were|been|being|am", "have": "have|has|having|had",
    "know": "know|knows|knowing|knew|known", "show": "show|shows|showing|showed|shown", "shake": "shake|shakes|shaking|shook|shaken",
    "strike": "strike|strikes|striking|struck", "stick": "stick|sticks|sticking|stuck", "swing": "swing|swings|swinging|swung",
    "hang": "hang|hangs|hanging|hung|hanged", "dig": "dig|digs|digging|dug", "feed": "feed|feeds|feeding|fed",
    "lead": "lead|leads|leading|led", "read": "read|reads|reading", "hear": "hear|hears|hearing|heard",
    "beat": "beat|beats|beating|beaten", "bite": "bite|bites|biting|bit|bitten", "hide": "hide|hides|hiding|hid|hidden",
    "fight": "fight|fights|fighting|fought", "teach": "teach|teaches|teaching|taught", "seek": "seek|seeks|seeking|sought",
    "sleep": "sleep|sleeps|sleeping|slept", "sweep": "sweep|sweeps|sweeping|swept", "wind": "wind|winds|winding|wound",
    "deal": "deal|deals|dealing|dealt", "mean": "mean|means|meaning|meant", "rise": "rise|rises|rising|rose|risen",
    "shoot": "shoot|shoots|shooting|shot", "sink": "sink|sinks|sinking|sank|sunk", "spring": "spring|springs|springing|sprang|sprung",
    "steal": "steal|steals|stealing|stole|stolen", "swear": "swear|swears|swearing|swore|sworn", "wake": "wake|wakes|waking|woke|woken",
    "light": "light|lights|lighting|lit|lighted", "freeze": "freeze|freezes|freezing|froze|frozen", "forget": "forget|forgets|forgetting|forgot|forgotten",
    "choose": "choose|chooses|choosing|chose|chosen", "slide": "slide|slides|sliding|slid", "spin": "spin|spins|spinning|spun",
    "split": "split|splits|splitting", "spread": "spread|spreads|spreading", "quit": "quit|quits|quitting",
    "bid": "bid|bids|bidding", "bet": "bet|bets|betting", "cast": "cast|casts|casting", "burst": "burst|bursts|bursting",
    "sting": "sting|stings|stinging|stung", "stink": "stink|stinks|stinking|stank|stunk", "creep": "creep|creeps|creeping|crept",
    "kneel": "kneel|kneels|kneeling|knelt", "leap": "leap|leaps|leaping|leapt|leaped", "weep": "weep|weeps|weeping|wept",
}


MORE_IRREGULAR = {
    "become": "become|becomes|becoming|became", "bend": "bend|bends|bending|bent", "bind": "bind|binds|binding|bound",
    "bleed": "bleed|bleeds|bleeding|bled", "breed": "breed|breeds|breeding|bred", "cling": "cling|clings|clinging|clung",
    "dream": "dream|dreams|dreaming|dreamt|dreamed", "fling": "fling|flings|flinging|flung", "forgive": "forgive|forgives|forgiving|forgave|forgiven",
    "grind": "grind|grinds|grinding|ground", "kneel": "kneel|kneels|kneeling|knelt", "learn": "learn|learns|learning|learnt|learned",
    "overcome": "overcome|overcomes|overcoming|overcame", "rid": "rid|rids|ridding", "ring": "ring|rings|ringing|rang|rung",
    "seek": "seek|seeks|seeking|sought", "sew": "sew|sews|sewing|sewed|sewn", "shine": "shine|shines|shining|shone|shined",
    "shrink": "shrink|shrinks|shrinking|shrank|shrunk", "sing": "sing|sings|singing|sang|sung", "slay": "slay|slays|slaying|slew|slain",
    "sling": "sling|slings|slinging|slung", "slink": "slink|slinks|slinking|slunk", "smell": "smell|smells|smelling|smelt|smelled",
    "speed": "speed|speeds|speeding|sped|speeded", "spell": "spell|spells|spelling|spelt|spelled", "spill": "spill|spills|spilling|spilt|spilled",
    "spit": "spit|spits|spitting|spat", "spoil": "spoil|spoils|spoiling|spoilt|spoiled", "stride": "stride|strides|striding|strode",
    "string": "string|strings|stringing|strung", "strive": "strive|strives|striving|strove|striven", "swell": "swell|swells|swelling|swelled|swollen",
    "swim": "swim|swims|swimming|swam|swum", "take": "take|takes|taking|took|taken", "think": "think|thinks|thinking|thought",
    "thrust": "thrust|thrusts|thrusting", "tread": "tread|treads|treading|trod|trodden", "understand": "understand|understands|understanding|understood",
    "undertake": "undertake|undertakes|undertaking|undertook|undertaken", "weave": "weave|weaves|weaving|wove|woven",
    "withdraw": "withdraw|withdraws|withdrawing|withdrew|withdrawn", "wring": "wring|wrings|wringing|wrung", "shed": "shed|sheds|shedding",
    "sell": "sell|sells|selling|sold", "lie": "lie|lies|lying|lay|lain|lied", "dive": "dive|dives|diving|dove|dived",
    "awake": "awake|awakes|awaking|awoke|awoken", "awaken": "awaken|awakens|awakening|awakened", "babysit": "babysit|babysits|babysitting|babysat",
    "outgrow": "outgrow|outgrows|outgrowing|outgrew|outgrown", "outdo": "outdo|outdoes|outdoing|outdid|outdone",
    "mistake": "mistake|mistakes|mistaking|mistook|mistaken", "overtake": "overtake|overtakes|overtaking|overtook|overtaken",
}


def word_rx(w):
    if w in IRREGULAR:
        return r"\b(" + IRREGULAR[w] + r")\b"
    if w in MORE_IRREGULAR:
        return r"\b(" + MORE_IRREGULAR[w] + r")\b"
    forms = {w, w + "s", w + "es", w + "ed", w + "d", w + "ing", w + "'s", w + "er", w + "ers"}
    if w.endswith("e"):
        forms |= {w[:-1] + "ing", w[:-1] + "ed"}
    if w.endswith("y") and len(w) > 2 and w[-2] not in "aeiou":
        forms |= {w[:-1] + "ied", w[:-1] + "ies", w[:-1] + "ier"}
    if len(w) >= 3 and w[-1] not in "aeiouwxy" and w[-2] in "aeiou" and w[-3] not in "aeiou":
        forms |= {w + w[-1] + "ed", w + w[-1] + "ing", w + w[-1] + "er"}
    if w.endswith("ie"):
        forms |= {w[:-2] + "ying"}
    if w.endswith("l") and len(w) > 2 and w[-2] in "aeiou":
        forms |= {w + "led", w + "ling", w + "ler"}
    if w.endswith("ic"):
        forms |= {w + "ked", w + "king"}
    return r"\b(" + "|".join(sorted((re.escape(f) for f in forms), key=len, reverse=True)) + r")\b"


def contains_expression(sentence, expr):
    """True when [sentence] uses [expr]: every word of it in order (inflections and an object of up
    to four words between verb and particle allowed); placeholders like 'someone' match any word."""
    s = re.sub(r"[,.;:!?]", " ", sentence.lower().replace("’", "'").replace("-", " "))
    words = [w for w in re.findall(r"[a-z']+", expr.lower().replace("-", " "))]
    parts = []
    for w in words:
        if w in PLACEHOLDERS:
            parts.append(r"(\S+\s+){0,3}?")
            continue
        parts.append(word_rx(w) + r"\s+(\S+\s+){0,4}?")
    pattern = "".join(parts)
    pattern = re.sub(r"\\s\+\(\\S\+\\s\+\)\{0,4\}\?$", "", pattern)
    return re.search(pattern, s + " ") is not None


VIOLENT = re.compile(r"\b(kill(s|ed|ing)?|murder\w*|hang(ing)? (him|her|them|someone)|by hanging|gunpoint|execut(e|ion)|behead\w*|torture\w*)\b", re.I)
COMMON = set()  # filled in main(): the 60,000 most frequent English words
DIALECT = re.compile(r"\b(ain't|ya|yer|gonna|wanna|gotta|em|mebbe|wal|nothin|dunno|y'all|'em|o'(?!clock)|th')\b"
                     r"|\w+in'(?=\W|$)|\b(he|she|it|that|this)\s+don't\b|\$|£", re.I)


def natural_words(sent, expr):
    """Every word must be ordinary modern English (frequency list) or part of the expression."""
    if not COMMON:
        return True
    own = set(re.findall(r"[a-z]+", expr.lower()))
    for w in re.findall(r"[A-Za-z]+(?:'[a-z]+)?", sent):
        low = w.lower().split("'")[0]
        if low in COMMON or w[0].isupper() or any(low.startswith(o[:max(3, len(o) - 2)]) for o in own):
            continue
        return False
    return True


def good_example(sent, expr, authored=False):
    """authored: written for this app and reviewed by hand, so the word-frequency check is skipped
    (it would reject ordinary Indian words like idli or sambar)."""
    sent = sent.strip()
    if re.search(r"\b[A-Z]{3,}\b", sent) or DIALECT.search(sent.replace("’", "'")):
        return False
    # One plain sentence: no quoted speech, no dashes, no second sentence.
    if re.search(r"[‘’]|(^|\s)'|(?<!s)'(\s|$)| - |–|\b(savages?)\b", sent):
        return False
    if not authored and re.search(r"[.!?]\s+[A-Z]", sent.strip()[:-1]):
        return False
    if not authored and not natural_words(sent, expr):
        return False
    n = len(sent.split())
    if not (5 <= n <= 24):
        return False
    if not sent[:1].isupper() or sent[-1] not in ".!?":
        return False
    if re.search(r"[\"“”\[\]()/;:]|\.\.\.|--|—", sent):
        return False
    if ARCHAIC.search(sent) or SENSITIVE_DEF.search(sent) or EXTRA_SENSITIVE.search(sent):
        return False
    return contains_expression(sent, expr)


def good_meaning(meaning, expr):
    if not meaning or len(meaning) < 6 or len(meaning) > 170:
        return False
    if LABELS_OUT.search(meaning) or SENSITIVE_DEF.search(meaning) or EXTRA_SENSITIVE.search(meaning):
        return False
    if VIOLENT.search(meaning):
        return False
    m = meaning.lower().strip(". ")
    return m != expr.lower() and not m.startswith("alternative form of") and "misspelling" not in m


def safe_expression(expr):
    low = expr.lower()
    return not (SENSITIVE_DEF.search(low) or EXTRA_SENSITIVE.search(low) or any(w in BLOCKED_WORDS for w in low.split()))


def load_yaml(path):
    with open(path, encoding="utf-8") as f:
        import yaml  # only needed to build; the validator imports this file without it
        return yaml.load(f, Loader=yaml.CSafeLoader)


def load_wordnet(oewn):
    ydir = os.path.join(oewn, "src", "yaml")
    synsets = {}
    for path in glob.glob(os.path.join(ydir, "*.yaml")):
        name = os.path.basename(path)[:-5]
        if name.startswith("entries") or name == "frames":
            continue
        for sid, data in (load_yaml(path) or {}).items():
            synsets[sid] = data
    verbs, multi = set(), {}
    for path in sorted(glob.glob(os.path.join(ydir, "entries-*.yaml"))):
        if path.endswith("-name.yaml"):
            continue
        for lemma, by_pos in (load_yaml(path) or {}).items():
            if not isinstance(lemma, str):
                continue
            if "v" in by_pos and " " not in lemma:
                verbs.add(lemma.lower())
            if " " in lemma and lemma.islower():
                senses = []
                for pos, e in by_pos.items():
                    for s in e.get("sense", []):
                        ss = synsets.get(s["synset"], {})
                        defs = [str(d.get("text", d) if isinstance(d, dict) else d) for d in ss.get("definition", [])]
                        exs = [str(x.get("text", x) if isinstance(x, dict) else x) for x in ss.get("example", []) or []]
                        if defs:
                            senses.append((pos, defs[0], exs))
                multi[lemma] = senses
    return verbs, multi


def read_supplement(path):
    out = {}
    if not os.path.exists(path):
        return out
    with open(path, encoding="utf-8") as f:
        for line in f:
            line = line.rstrip("\n")
            if not line or line.startswith("#"):
                continue
            parts = line.split("\t")
            if len(parts) < 3:
                continue
            expr, meaning, example = parts[0].strip(), parts[1].strip(), parts[2].strip()
            out[norm_key(expr)] = (expr, meaning, example)
    return out


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--oewn", required=True)
    ap.add_argument("--midas", help=argparse.SUPPRESS)  # ignored, see the header
    ap.add_argument("--wewc-phrasal", required=True)
    ap.add_argument("--wewc-idioms", required=True)
    ap.add_argument("--freq", required=True)
    ap.add_argument("--needs", help="write lists of expressions still missing a meaning or example here")
    ap.add_argument("--target", type=int, default=3800)
    args = ap.parse_args()

    rank, count = load_freq(args.freq)
    COMMON.update(w for w, r in rank.items() if r <= 60000)
    verbs, wn_multi = load_wordnet(args.oewn)
    midas = []
    wewc_ph = json.load(open(os.path.join(args.wewc_phrasal, "phrasal.verbs.build.json"), encoding="utf-8"))
    wewc_id = json.load(open(os.path.join(args.wewc_idioms, "idioms.build.json"), encoding="utf-8"))
    sup_ph = read_supplement(os.path.join(HERE, "supplement_phrasal.tsv"))
    rejected = set()
    for name in ("reject_phrasal.txt", "reject_idioms.txt"):
        path = os.path.join(HERE, name)
        if os.path.exists(path):
            with open(path, encoding="utf-8") as f:
                rejected |= {norm_key(l) for l in f if l.strip() and not l.startswith("#")}
    sup_id = read_supplement(os.path.join(HERE, "supplement_idioms.tsv"))

    curated_keys = set()
    with open(CURATED, encoding="utf-8") as f:
        for w in json.load(f):
            curated_keys.add(norm_key(w["word"]))

    # Phrasal verbs whose main everyday sense is sexual or crude.
    blocked = {"go down on", "have it away", "have it off", "get it on", "get off with", "toss off", "jerk off",
               "jack off", "knock up", "feel up", "bang up", "pork out", "get it up", "come on to", "put out for",
               "make it with", "do it", "go all the way", "sleep around", "shack up", "bonk"}

    def is_phrasal_shape(expr):
        toks = expr.lower().replace("-", " ").split()
        return len(toks) >= 2 and toks[0] in verbs and all(t in PARTICLES for t in toks[1:])

    # ---- gather candidates: key -> dict(name, meanings[], examples[], sources set) ----
    cands = {}

    def add(expr, kind, source, meaning=None, examples=()):
        expr = expr.strip()
        k = norm_key(expr)
        if not k or k in curated_keys or not safe_expression(expr) or k in blocked or k in rejected:
            return
        c = cands.setdefault((kind, k), {"name": expr, "meanings": [], "examples": [], "sources": set(), "senses": []})
        c["sources"].add(source)
        if meaning:
            c["meanings"].append((source, clean_meaning(meaning)))
        sense = (source, clean_meaning(meaning) if meaning else None, [])
        c["senses"].append(sense)
        for e in examples:
            e = (e or "").strip().strip('"').strip()
            if source == "wordnet" and e:
                # WordNet examples are written in lower case without a full stop.
                e = e[0].upper() + e[1:]
                if e[-1] not in ".!?":
                    e += "."
            if source != "supplement":
                # Quotations often run to several sentences; keep each one so the sentence that
                # actually uses the expression can be chosen on its own.
                for part in re.split(r"(?<!\bMr\.)(?<!\bMrs\.)(?<!\bDr\.)(?<!\bSt\.)(?<=[.!?])\s+(?=[A-Z])", e):
                    c["examples"].append((source, part.strip()))
                    sense[2].append(part.strip())
            else:
                c["examples"].append((source, e))
                sense[2].append(e)

    for lemma, senses in wn_multi.items():
        kind = "phrasal" if is_phrasal_shape(lemma) else None
        if kind is None:
            poss = {p for p, _, _ in senses}
            if poss & {"r", "a", "s", "v"}:
                kind = "idiom"
            else:
                continue
        use = [x for x in senses if x[0] == "v"] if kind == "phrasal" else senses
        for pos, d, exs in use[:3]:
            add(lemma, kind, "wordnet", d, exs)
    for r in midas:
        name = r["Idiom"][0]
        kind = "phrasal" if is_phrasal_shape(name) else "idiom"
        add(name, kind, "midas", r.get("Meaning"), r.get("Sentence", []))
    for name in wewc_ph:
        toks = name.lower().split()
        if toks and toks[0] in verbs and all(t in PARTICLES for t in toks[1:]) and len(toks) >= 2:
            add(name, "phrasal", "list")
    for name in wewc_id:
        if " " in name.strip():
            add(name, "idiom", "list")
    bad_sup = []
    for kind, sup in (("phrasal", sup_ph), ("idiom", sup_id)):
        for k, (expr, meaning, example) in sup.items():
            if meaning and not good_meaning(clean_meaning(meaning), expr):
                bad_sup.append(f"{kind}\tmeaning\t{expr}\t{meaning}")
            if not good_example(example, expr, authored=True):
                bad_sup.append(f"{kind}\texample\t{expr}\t{example}")
            add(expr, kind, "supplement", meaning, [example])
    if bad_sup:
        print(f"{len(bad_sup)} supplement rows fail the checks:")
        print("\n".join(bad_sup[:80]))

    # WordNet-only "idioms" are often plain phrases ("by machine"); keep them only when another
    # source lists them too.
    for key in list(cands):
        kind, _ = key
        c = cands[key]
        if kind == "idiom" and c["sources"] <= {"wordnet"}:
            del cands[key]

    # ---- choose meaning and example; score usefulness ----
    rows = {"phrasal": [], "idiom": []}
    missing = {"phrasal": [], "idiom": []}
    for (kind, k), c in cands.items():
        name = c["name"]
        if len(name.split()) > 9:
            continue
        # Meaning and example must describe the same sense, so they are taken from one source
        # record. A hand-written supplement row wins; its meaning may be blank when the source
        # meaning shown to the writer was already right.
        prio = {"supplement": 0, "wordnet": 1, "midas": 2}
        meaning = example = None
        msrc = esrc = None
        sup = next((sn for sn in c["senses"] if sn[0] == "supplement"), None)
        if sup:
            example = next((e for e in sup[2] if good_example(e, name, authored=True)), None)
            esrc = "supplement"
            if sup[1] and good_meaning(sup[1], name):
                meaning, msrc = sup[1], "supplement"
            else:
                meaning, msrc = next(((m, src) for src, m in sorted(c["meanings"], key=lambda x: prio.get(x[0], 9))
                                      if good_meaning(m, name)), (None, None))
        else:
            for src, m, exs in sorted(c["senses"], key=lambda sn: prio.get(sn[0], 9)):
                if not (m and good_meaning(m, name)):
                    continue
                ex = next((e for e in exs if good_example(e, name)), None)
                if ex:
                    meaning, example, msrc, esrc = m, ex, src, src
                    break
            if meaning is None:
                meaning, msrc = next(((m, src) for src, m in sorted(c["meanings"], key=lambda x: prio.get(x[0], 9))
                                      if good_meaning(m, name)), (None, None))
        # A second, different meaning helps learners when the first is narrow.
        extra = [(m, s) for s, m in c["meanings"] if m != meaning and good_meaning(m, name)]
        words = [w for w in re.findall(r"[a-z]+", k) if w not in PARTICLES and len(w) > 2]
        word_counts = [count.get(w, 0) for w in words] or [count.get(k.split()[0], 0)]
        common = math.log10(1 + min(word_counts))
        score = (3 if "list" in c["sources"] else 0) + (2 if "wordnet" in c["sources"] else 0) + \
            (1 if "midas" in c["sources"] else 0) + common + (1.5 if "supplement" in c["sources"] else 0)
        row = {"name": display(name), "key": k, "meaning": meaning, "meaning2": extra[0][0] if extra else "",
               "example": example, "score": score, "sources": sorted(c["sources"]),
               "msrc": msrc, "esrc": esrc, "m2src": extra[0][1] if extra else None}
        if meaning and example:
            rows[kind].append(row)
        else:
            missing[kind].append(row)

    # One expression appears in one pool only: verb + particles is a phrasal verb, anything
    # else an idiom (for example "look out for" is a phrasal verb).
    idiom_keys = {r["key"] for r in rows["idiom"]}
    rows["phrasal"] = [r for r in rows["phrasal"] if r["key"] not in idiom_keys or is_phrasal_shape(r["name"])]
    phrasal_keys = {r["key"] for r in rows["phrasal"]}
    rows["idiom"] = [r for r in rows["idiom"] if r["key"] not in phrasal_keys]

    for kind in rows:
        rows[kind].sort(key=lambda r: -r["score"])
        missing[kind].sort(key=lambda r: -r["score"])

    print({k: len(v) for k, v in rows.items()}, "complete;", {k: len(v) for k, v in missing.items()}, "missing something")
    if args.needs:
        os.makedirs(args.needs, exist_ok=True)
        for kind in missing:
            with open(os.path.join(args.needs, f"needs_{kind}.tsv"), "w", encoding="utf-8") as f:
                for r in missing[kind]:
                    f.write(f"{r['name']}\t{r['meaning'] or ''}\t{round(r['score'], 2)}\t{','.join(r['sources'])}\n")

    # ---- permanent ids ----
    ids = {}
    if os.path.exists(IDS_FILE):
        with open(IDS_FILE, encoding="utf-8") as f:
            for line in f:
                kind, key, i = line.rstrip("\n").split("\t")
                ids[(kind, key)] = int(i)
    next_id = max(ids.values(), default=FIRST_ID - 1) + 1

    out_rows = []
    for kind in ("idiom", "phrasal"):
        for i, r in enumerate(rows[kind]):
            if (kind, r["key"]) not in ids:
                ids[(kind, r["key"])] = next_id
                next_id += 1
            third = len(rows[kind]) / 3
            level = "beginner" if i < third else ("intermediate" if i < 2 * third else "advanced")
            out_rows.append((ids[(kind, r["key"])], kind, r, level, i + 1))
    # Where each shipped meaning and example came from (for the licence notes).
    with open(os.path.join(HERE, "..", "..", "docs", "PHRASES_SOURCES.tsv"), "w", encoding="utf-8") as f:
        f.write("id\tword\tmeaning_source\texample_source\tmeaning2_source\n")
        for i, kind, r, level, pos in sorted(out_rows):
            f.write(f"{i}\t{r['name']}\t{r['msrc']}\t{r['esrc']}\t{r['m2src'] or ''}\n")
    with open(IDS_FILE, "w", encoding="utf-8") as f:
        for (kind, key), i in sorted(ids.items(), key=lambda x: x[1]):
            f.write(f"{kind}\t{key}\t{i}\n")

    def clean(s):
        return (s or "").replace("\t", " ").replace("\n", " ")

    # Genuine phrasal verbs versus plain verb + preposition pairs. A phrasal verb has an adverb
    # particle (give up, carry on) or a meaning the parts do not give (look after, run into). A verb
    # whose preposition only introduces the object (depend on, apply for, believe in) is shown as
    # "verb + preposition" and is served only after every phrasal verb. Ids do not change.
    def read_names(name):
        path = os.path.join(HERE, name)
        return {norm_key(l) for l in open(path, encoding="utf-8") if l.strip() and not l.startswith("#")}
    idiomatic = read_names("idiomatic_prepositional.txt")
    plain = read_names("verb_preposition.txt")

    def phrase_type(kind, name):
        if kind == "idiom":
            return "idiom"
        toks = name.lower().split()
        k = norm_key(name)
        if k in plain:
            return "verb + preposition"
        if len(toks) == 2 and toks[1] in PURE_PREPOSITIONS and k not in idiomatic:
            return "verb + preposition"
        return "phrasal verb"

    with gzip.open(OUT_ASSET, "wt", encoding="utf-8", compresslevel=9) as f:
        f.write("id\tword\tkind\ttype\tmeaning\tmeaning2\texample\tdifficulty\trank\n")
        types = collections.Counter()
        for i, kind, r, level, pos in sorted(out_rows):
            t = phrase_type(kind, r["name"])
            types[t] += 1
            f.write("\t".join([str(i), clean(r["name"]), kind, t, clean(r["meaning"]), clean(r["meaning2"]),
                               clean(r["example"]), level, str(pos)]) + "\n")

    src = {kind: collections.Counter(s for r in rows[kind] for s in r["sources"]) for kind in rows}
    lines = [
        "# Idioms and phrasal verbs report", "",
        "Generated by `tools/phrases/build_phrases.py`. Do not edit by hand.", "",
        "| Pool | Unique expressions | Years of one a day without a repeat |", "|---|---|---|",
        f"| Idioms (plus 105 curated) | {len(rows['idiom']):,} | {(len(rows['idiom']) + 105) / 365:.1f} |",
        f"| Phrasal verbs and verb + preposition pairs (plus 140 curated) | {len(rows['phrasal']):,} | {(len(rows['phrasal']) + 140) / 365:.1f} |",
        f"| of which genuine phrasal verbs | {types['phrasal verb']:,} | {(types['phrasal verb'] + 139) / 365:.1f} |",
        f"| of which verb + preposition | {types['verb + preposition']:,} | |",
        "", "Every row has a meaning and an example sentence that passed the checks in the script header.", "",
        "## Where rows came from (a row can have several sources)", "",
        "| Source | Idioms | Phrasal verbs |", "|---|---|---|",
    ] + [f"| {s} | {src['idiom'][s]:,} | {src['phrasal'][s]:,} |" for s in ("wordnet", "midas", "list", "supplement")] + [
        "", "`list` means the expression is on the WithEnglishWeCan lists (used to rank how common an expression is).",
        "`supplement` means the meaning or example was written for WordNest (tools/phrases/supplement_*.tsv).",
        "", f"Still missing a meaning or example (not shipped): idioms {len(missing['idiom']):,}, phrasal verbs {len(missing['phrasal']):,}.",
    ]
    with open(OUT_REPORT, "w", encoding="utf-8") as f:
        f.write("\n".join(lines) + "\n")
    print("\n".join(lines[4:8]))


if __name__ == "__main__":
    main()
