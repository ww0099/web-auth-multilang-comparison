# -*- coding: utf-8 -*-
"""Scan manuscript text for illegal characters, spacing issues, and AI-ish phrasing."""
import sys, io, re, unicodedata
from content import BLOCKS

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding='utf-8')


def texts():
    for b in BLOCKS:
        t = b["type"]
        if t in ("title", "authors", "affil", "corr", "abstract", "keywords",
                 "h1", "h2", "h3", "p", "code"):
            yield b["text"]
        elif t == "figure":
            yield b["caption"]
        elif t == "table":
            yield b["caption"]
            for h in b["header"]:
                yield h
            for row in b["rows"]:
                for c in row:
                    yield c


all_text = list(texts())
blob = "\n".join(all_text)

# 1) unusual codepoints
print("=== NON-ASCII CODEPOINTS ===")
counts = {}
for ch in blob:
    if ord(ch) > 127:
        counts[ch] = counts.get(ch, 0) + 1
for ch, n in sorted(counts.items(), key=lambda x: -x[1]):
    print(f"  U+{ord(ch):04X} {unicodedata.name(ch, '?')} x{n}")

print("\n=== SUSPICIOUS SPACING / CONTROL ===")
patterns = {
    "NBSP U+00A0": " ",
    "THIN SPACE U+2009": " ",
    "NARROW NBSP U+202F": " ",
    "ZERO-WIDTH SPACE U+200B": "​",
    "ZERO-WIDTH JOINER U+200D": "‍",
    "WORD JOINER U+2060": "⁠",
    "BOM U+FEFF": "﻿",
    "IDEOGRAPHIC SPACE U+3000": "　",
    "NON-BREAK HYPHEN U+2011": "‑",
    "TAB": "\t",
}
for name, p in patterns.items():
    n = blob.count(p)
    print(f"  {name}: {n}")

print("\n=== DOUBLE SPACES / SPACE BEFORE PUNCTUATION ===")
for i, s in enumerate(all_text):
    for m in re.finditer(r"  +", s):
        print(f"  double-space block#{i}: {s[max(0,m.start()-30):m.end()+30]!r}")
    for m in re.finditer(r"\s+[,.;:!?]", s):
        print(f"  space-before-punct block#{i}: {s[max(0,m.start()-30):m.end()+30]!r}")

print("\n=== AI-ISH PHRASES ===")
phrases = [
    "delve", "leverage", "robust", "seamless", "pivotal", "underscore",
    "testament", "landscape", "holistic", "realm", "navigate", "unlock",
    "foster", "crucial", "not only", "but also", "in today's", "it is worth noting",
    "plays a vital role", "plays a crucial role", "a wide range of", "in conclusion",
    "the key takeaway", "moreover", "furthermore", "additionally", "overall",
    "this paper reports", "this paper addresses", "the study makes",
    "main findings are", "first,", "second,", "third,", "finally,",
]
low = blob.lower()
for p in phrases:
    n = low.count(p.lower())
    if n:
        print(f"  {p!r}: {n}")

print("\n=== EM DASH COUNT ===")
print("  — :", blob.count("—"), " – :", blob.count("–"))

print("\n=== PARAGRAPH COUNT ===")
print("  blocks:", len(BLOCKS), "texts:", len(all_text), "chars:", len(blob))
