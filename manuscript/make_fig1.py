# -*- coding: utf-8 -*-
"""Redraw Fig. 1 (CGI request-processing model) in English, 300 dpi."""
import os
import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
from matplotlib.patches import FancyBboxPatch, FancyArrowPatch

BASE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(BASE, "fig1_cgi.png")

NAVY = "#1F3864"
LIGHT = "#FBE2C8"
EDGE = "#333333"

fig, ax = plt.subplots(figsize=(12.0, 6.4), dpi=300)
ax.set_xlim(0, 12)
ax.set_ylim(0, 6.4)
ax.axis("off")

def box(x, y, w, h, text, color=NAVY, tc="white", fs=11, bold=True):
    p = FancyBboxPatch((x, y), w, h, boxstyle="round,pad=0.03,rounding_size=0.08",
                       linewidth=1.2, edgecolor=EDGE, facecolor=color)
    ax.add_patch(p)
    ax.text(x + w / 2, y + h / 2, text, ha="center", va="center",
            color=tc, fontsize=fs, fontweight=("bold" if bold else "normal"),
            family="DejaVu Sans")

def arrow(x1, y1, x2, y2, color=EDGE, lw=1.6, style="-|>", ls="-"):
    a = FancyArrowPatch((x1, y1), (x2, y2), arrowstyle=style,
                        mutation_scale=14, linewidth=lw, color=color,
                        linestyle=ls, shrinkA=0, shrinkB=0)
    ax.add_patch(a)

# top row
y = 4.7
h = 0.85
boxes = [
    (0.15, 1.75, "Client\nBrowser"),
    (2.25, 1.85, "Apache\nWeb Server"),
    (4.45, 1.85, "CGI Process\n(C Program)"),
    (6.65, 1.85, "Apache\nWeb Server"),
    (8.85, 1.75, "Client\nBrowser"),
]
for x, w, txt in boxes:
    box(x, y, w, h, txt)

for i in range(len(boxes) - 1):
    x1 = boxes[i][0] + boxes[i][1]
    x2 = boxes[i + 1][0]
    arrow(x1 + 0.02, y + h / 2, x2 - 0.02, y + h / 2)

# environment variables label between Apache and CGI process
ax.text(4.95, 4.22,
        "Environment variables:  REQUEST_METHOD  /  CONTENT_LENGTH  /  QUERY_STRING",
        ha="right", va="center", fontsize=9.5, family="DejaVu Sans", color="#222222")
arrow(5.37, y - 0.04, 5.37, 3.90, lw=1.4, style="-|>")

# stdin/stdout below the CGI process
ax.text(5.37, 3.45, "stdin: POST body        |        stdout: HTTP response",
        ha="center", va="center", fontsize=10.5, family="DejaVu Sans", color="#222222")
arrow(5.37, 3.20, 5.37, 2.72, lw=1.6)

# bottom note
note = FancyBboxPatch((2.9, 1.35), 4.95, 0.95,
                      boxstyle="round,pad=0.04,rounding_size=0.08",
                      linewidth=1.0, edgecolor=EDGE, facecolor=LIGHT)
ax.add_patch(note)
ax.text(5.375, 1.825,
        "Each request spawns a new OS process via fork + exec\n"
        "— strong isolation, but high resource cost",
        ha="center", va="center", fontsize=10.5, family="DejaVu Sans", color="#222222")

plt.tight_layout(pad=0.2)
plt.savefig(OUT, dpi=300, facecolor="white", bbox_inches="tight")
print("saved", OUT)
