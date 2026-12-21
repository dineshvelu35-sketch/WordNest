# Third-party data, models and assets in WordNest

| What | Used for | Licence | Source |
|---|---|---|---|
| Open English WordNet 2024 | 51,971 words, meanings, examples; 435 idiom and phrasal meanings | CC BY 4.0 (see OpenEnglishWordNet-LICENSE.md) | https://github.com/globalwordnet/english-wordnet |
| English Wiktionary (via Vuizur/Wiktionary-Dictionaries) | 95 word definitions in `assets/seed/wiktionary_words.tsv.gz` | CC BY-SA 3.0 | https://en.wiktionary.org, https://github.com/Vuizur/Wiktionary-Dictionaries |
| WithEnglishWeCan generated-english-idioms / phrasal-verbs | Names of expressions, to rank how common they are (no text shipped) | MIT | https://github.com/WithEnglishWeCan |
| FrequencyWords (Hermit Dave) | Word frequency ranking at build time | MIT (FrequencyWords-MIT.txt) | https://github.com/hermitdave/FrequencyWords |
| CMUdict | Pronunciations | BSD-style (CMUdict-LICENSE.txt) | https://github.com/cmusphinx/cmudict |
| Microsoft Fluent Emoji (Flat) | Picture words | MIT (FluentEmoji-MIT.txt) | https://github.com/microsoft/fluentui-emoji |
| Alegreya, Alegreya Sans, Noto Sans | Fonts | SIL OFL 1.1 (*-OFL.txt) | Google Fonts |
| Machine-translation model (see docs/TRANSLATIONS_REPORT.md) | Bundled Tamil, Telugu, Hindi meanings | MIT | IndicTrans2 (AI4Bharat) or M2M100 (Meta, facebook/m2m100_418M) |
| Google ML Kit Translate | Optional, on-device, for words the learner adds | Google ML Kit terms | https://developers.google.com/ml-kit/language/translation |

**Changes:** WordNet and Wiktionary entries were filtered (level, sensitive words, duplicates) and
sometimes shortened; see `tools/wordnet`, `tools/wiktionary`, `tools/phrases`.

**ShareAlike:** `app/src/main/assets/seed/wiktionary_words.tsv.gz` adapts Wiktionary text and is
shared under CC BY-SA 3.0. Meanings and examples marked `supplement` in `docs/PHRASES_SOURCES.tsv`
were written for WordNest.

**Not used:** the MIDAS idiom dataset (HYU-NLP) was removed in December 2026. Its repository has no
licence and some of its examples are quotations from news articles.
