"""Translates part of the app's English text into Tamil, Telugu or Hindi. Runs in GitHub Actions
(.github/workflows/translate.yml).

Engine: IndicTrans2 (AI4Bharat, MIT, ai4bharat/indictrans2-en-indic-dist-200M) when HF_TOKEN is
set (that model is gated on Hugging Face); otherwise MADLAD-400 3B (Google, Apache 2.0, as the
CTranslate2 conversion santhosh/madlad400-3b-ct2), which needs no account and covers Tamil, Telugu
and Hindi. The engine used is written next to the output (<out>.engine).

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
FALLBACK_MODEL = "santhosh/madlad400-3b-ct2"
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
    torch.set_num_threads(os.cpu_count() or 4)
    token = os.environ.get("HF_TOKEN") or None
    if token:
        translate_batch, engine = indictrans2(args, token)
    else:
        translate_batch, engine = madlad(args)
    with open(args.out + ".engine", "w") as f:
        f.write(engine + "\n")
    print("engine:", engine, flush=True)

    started = time.time()
    with open(args.out, "w", encoding="utf-8") as out:
        for i in range(0, len(todo), args.batch):
            chunk = todo[i:i + args.batch]
            translated = translate_batch(chunk)
            for src, tr in zip(chunk, translated):
                tr = " ".join(tr.split())
                if tr:
                    out.write(f"{src}\t{tr}\n")
            if (i // args.batch) % 20 == 0:
                rate = (i + len(chunk)) / max(1e-6, time.time() - started)
                print(f"  {i + len(chunk)}/{len(todo)} ({rate:.1f}/s)", flush=True)


def indictrans2(args, token):
    import torch
    from transformers import AutoModelForSeq2SeqLM, AutoTokenizer
    try:
        from IndicTransToolkit.processor import IndicProcessor
    except ImportError:
        from IndicTransToolkit import IndicProcessor
    tok = AutoTokenizer.from_pretrained(MODEL, trust_remote_code=True, token=token)
    model = AutoModelForSeq2SeqLM.from_pretrained(MODEL, trust_remote_code=True, token=token).eval()
    ip = IndicProcessor(inference=True)
    tgt = CODES[args.lang]

    def run(chunk):
        batch = ip.preprocess_batch(chunk, src_lang="eng_Latn", tgt_lang=tgt)
        enc = tok(batch, truncation=True, padding="longest", return_tensors="pt", return_attention_mask=True)
        with torch.no_grad():
            gen = model.generate(**enc, use_cache=True, min_length=0, max_length=256,
                                 num_beams=args.beams, num_return_sequences=1)
        decoded = tok.batch_decode(gen.detach().cpu().tolist(), skip_special_tokens=True,
                                   clean_up_tokenization_spaces=True)
        return ip.postprocess_batch(decoded, lang=tgt)
    return run, "IndicTrans2 (" + MODEL + ")"


def madlad(args):
    import ctranslate2
    from huggingface_hub import snapshot_download
    from sentencepiece import SentencePieceProcessor
    path = snapshot_download(FALLBACK_MODEL)
    sp = SentencePieceProcessor()
    sp.load(f"{path}/sentencepiece.model")
    translator = ctranslate2.Translator(path, device="cpu", compute_type="int8",
                                       intra_threads=os.cpu_count() or 4)
    tag = f"<2{args.lang}>"

    def run(chunk):
        tokens = [sp.encode(f"{tag} {text}", out_type=str) for text in chunk]
        res = translator.translate_batch(tokens, beam_size=args.beams, max_decoding_length=256,
                                         repetition_penalty=1.2)
        return [sp.decode(r.hypotheses[0]) for r in res]
    return run, "MADLAD-400 3B (google/madlad400-3b-mt via " + FALLBACK_MODEL + ")"


if __name__ == "__main__":
    main()
