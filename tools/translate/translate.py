"""Translates part of the app's English text into Tamil, Telugu or Hindi with IndicTrans2
(AI4Bharat, MIT licence, model ai4bharat/indictrans2-en-indic-dist-200M). Runs in GitHub Actions
(.github/workflows/translate.yml); the model is gated on Hugging Face, so HF_TOKEN must be set.

Strings already translated in app/src/main/assets/translations/<lang>.tsv.gz are skipped, so a
run after a content change only translates what is new.

Usage: python3 tools/translate/translate.py --lang ta --shard 0 --shards 6 --out ta-0.tsv
"""
import argparse
import gzip
import os
import sys
import time

HERE = os.path.dirname(os.path.abspath(__file__))
REPO = os.path.abspath(os.path.join(HERE, "..", ".."))
sys.path.insert(0, HERE)
from extract_strings import strings  # noqa: E402

MODEL = "ai4bharat/indictrans2-en-indic-dist-200M"
CODES = {"ta": "tam_Taml", "te": "tel_Telu", "hi": "hin_Deva"}


def existing(lang):
    path = os.path.join(REPO, "app", "src", "main", "assets", "translations", f"{lang}.tsv.gz")
    done = {}
    if os.path.exists(path):
        with gzip.open(path, "rt", encoding="utf-8") as f:
            f.readline()
            for line in f:
                src, _, tr = line.rstrip("\n").partition("\t")
                if src and tr:
                    done[src] = tr
    return done


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--lang", required=True, choices=sorted(CODES))
    ap.add_argument("--shard", type=int, default=0)
    ap.add_argument("--shards", type=int, default=1)
    ap.add_argument("--out", required=True)
    ap.add_argument("--batch", type=int, default=32)
    ap.add_argument("--beams", type=int, default=3)
    args = ap.parse_args()

    done = existing(args.lang)
    todo = [s for s in strings() if s not in done]
    # Sort by length so each batch holds sentences of similar size (much faster), then deal the
    # sorted list round-robin so every shard gets a fair mix.
    todo.sort(key=len)
    todo = todo[args.shard::args.shards]
    print(f"{args.lang} shard {args.shard}/{args.shards}: {len(todo)} strings to translate", flush=True)
    if not todo:
        open(args.out, "w").close()
        return

    import torch
    from transformers import AutoModelForSeq2SeqLM, AutoTokenizer
    try:
        from IndicTransToolkit.processor import IndicProcessor
    except ImportError:
        from IndicTransToolkit import IndicProcessor

    torch.set_num_threads(os.cpu_count() or 4)
    token = os.environ.get("HF_TOKEN") or None
    tok = AutoTokenizer.from_pretrained(MODEL, trust_remote_code=True, token=token)
    model = AutoModelForSeq2SeqLM.from_pretrained(MODEL, trust_remote_code=True, token=token)
    model.eval()
    ip = IndicProcessor(inference=True)
    tgt = CODES[args.lang]

    started = time.time()
    with open(args.out, "w", encoding="utf-8") as out:
        for i in range(0, len(todo), args.batch):
            chunk = todo[i:i + args.batch]
            batch = ip.preprocess_batch(chunk, src_lang="eng_Latn", tgt_lang=tgt)
            enc = tok(batch, truncation=True, padding="longest", return_tensors="pt", return_attention_mask=True)
            with torch.no_grad():
                gen = model.generate(**enc, use_cache=True, min_length=0, max_length=256,
                                     num_beams=args.beams, num_return_sequences=1)
            decoded = tok.batch_decode(gen.detach().cpu().tolist(), skip_special_tokens=True,
                                       clean_up_tokenization_spaces=True)
            translated = ip.postprocess_batch(decoded, lang=tgt)
            for src, tr in zip(chunk, translated):
                tr = " ".join(tr.split())
                if tr:
                    out.write(f"{src}\t{tr}\n")
            if (i // args.batch) % 20 == 0:
                rate = (i + len(chunk)) / max(1e-6, time.time() - started)
                print(f"  {i + len(chunk)}/{len(todo)} ({rate:.1f}/s)", flush=True)


if __name__ == "__main__":
    main()
