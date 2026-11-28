# -*- coding: utf-8 -*-
"""Generate compact, English-only Figures 2-4 sized for a 15.5 cm column."""
import os
import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
from matplotlib.patches import FancyBboxPatch, FancyArrowPatch

BASE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(BASE, "figures")
os.makedirs(OUT, exist_ok=True)

plt.rcParams["font.family"] = "DejaVu Sans"

NAVY = "#1F3864"
BLUE = "#2E75B6"
GREEN = "#548235"
ORANGE = "#C55A11"
PURPLE = "#7030A0"
TEAL = "#1F7A7A"
RED = "#C00000"
GRAY = "#595959"

L_BLUE = "#DEEBF7"
L_GREEN = "#E2EFDA"
L_ORANGE = "#FCE4D6"
L_PURPLE = "#E4DFEC"
L_GRAY = "#F2F2F2"
L_TEAL = "#D9F2F2"
L_RED = "#FBE5E5"


def box(ax, x, y, w, h, text, fc, ec=NAVY, fs=7.2, bold=False, tc="black", lw=1.0):
    p = FancyBboxPatch((x, y), w, h, boxstyle="round,pad=0.02,rounding_size=0.06",
                       linewidth=lw, edgecolor=ec, facecolor=fc)
    ax.add_patch(p)
    ax.text(x + w / 2, y + h / 2, text, ha="center", va="center",
            fontsize=fs, fontweight=("bold" if bold else "normal"), color=tc)


def arrow(ax, x1, y1, x2, y2, color=GRAY, lw=1.2, ls="-"):
    a = FancyArrowPatch((x1, y1), (x2, y2), arrowstyle="-|>", mutation_scale=10,
                        linewidth=lw, color=color, linestyle=ls, shrinkA=2, shrinkB=2)
    ax.add_patch(a)


def label(ax, x, y, text, fs=6.4, color=GRAY, ha="center", va="center", bold=False, bbox=False):
    kw = {}
    if bbox:
        kw["bbox"] = dict(facecolor="white", edgecolor="none", pad=1.2)
    ax.text(x, y, text, fontsize=fs, color=color, ha=ha, va=va,
            fontweight=("bold" if bold else "normal"), **kw)


def save(fig, name):
    path = os.path.join(OUT, name)
    plt.tight_layout(pad=0.12)
    plt.savefig(path, dpi=300, facecolor="white", bbox_inches="tight")
    plt.close(fig)
    print("saved", path)


# ---------------------------------------------------------------------------
# Figure 2: Spring MVC request-processing pipeline
# ---------------------------------------------------------------------------
def fig2():
    fig, ax = plt.subplots(figsize=(6.4, 3.05), dpi=300)
    ax.set_xlim(0, 13.5)
    ax.set_ylim(0, 6.4)
    ax.axis("off")

    label(ax, 6.75, 6.05, "Spring MVC request-processing pipeline", fs=9.5, color=NAVY, bold=True)

    box(ax, 0.20, 2.95, 1.55, 0.95, "Client\nBrowser", L_GRAY, ec=GRAY, fs=7.2, bold=True)
    box(ax, 2.35, 4.10, 2.05, 0.85, "DispatcherServlet\n(front controller)", L_GREEN, ec=GREEN, fs=6.8, bold=True)
    box(ax, 5.15, 4.10, 1.75, 0.85, "Controller", L_BLUE, ec=BLUE, fs=7.2, bold=True)
    box(ax, 7.65, 4.10, 1.75, 0.85, "Service", L_BLUE, ec=BLUE, fs=7.2, bold=True)
    box(ax, 10.15, 4.10, 1.85, 0.85, "Repository", L_BLUE, ec=BLUE, fs=7.2, bold=True)

    box(ax, 2.35, 2.05, 2.05, 0.85, "ViewResolver", L_PURPLE, ec=PURPLE, fs=7.2, bold=True)
    box(ax, 5.15, 2.05, 2.25, 0.85, "Thymeleaf\nTemplate Engine", L_TEAL, ec=TEAL, fs=7.2, bold=True)

    arrow(ax, 1.75, 3.55, 2.35, 4.35)
    label(ax, 2.00, 3.90, "HTTP\nrequest", fs=6.0, bbox=True)

    arrow(ax, 4.40, 4.52, 5.15, 4.52)
    arrow(ax, 6.90, 4.52, 7.65, 4.52)
    arrow(ax, 9.40, 4.52, 10.15, 4.52)

    arrow(ax, 10.15, 4.28, 9.40, 4.28, ls="--")
    arrow(ax, 7.65, 4.28, 6.90, 4.28, ls="--")
    arrow(ax, 5.15, 4.28, 4.40, 4.28, ls="--")

    arrow(ax, 3.37, 4.10, 3.37, 2.90)
    label(ax, 3.60, 3.50, "resolve\nview", fs=6.0, ha="left")

    arrow(ax, 4.40, 2.47, 5.15, 2.47)
    label(ax, 4.78, 2.68, "render", fs=6.0)

    ax.plot([5.15, 4.70, 0.98, 0.98], [2.25, 1.20, 1.20, 2.95],
            color=GRAY, linewidth=1.1, solid_capstyle="round")
    arrow(ax, 0.98, 1.20, 0.98, 2.93)
    label(ax, 3.20, 0.98, "HTTP response", fs=6.2)

    box(ax, 9.55, 0.72, 0.28, 0.20, "", L_GREEN, ec=GREEN, lw=0.7)
    label(ax, 9.92, 0.82, "framework", fs=5.9, ha="left")
    box(ax, 9.55, 0.38, 0.28, 0.20, "", L_BLUE, ec=BLUE, lw=0.7)
    label(ax, 9.92, 0.48, "application code", fs=5.9, ha="left")

    save(fig, "spring_mvc_pipeline_en.png")


# ---------------------------------------------------------------------------
# Figure 3: Spring Boot layered architecture
# ---------------------------------------------------------------------------
def fig3():
    fig, ax = plt.subplots(figsize=(6.4, 3.75), dpi=300)
    ax.set_xlim(0, 14.0)
    ax.set_ylim(0, 8.2)
    ax.axis("off")

    label(ax, 7.0, 7.85, "Layered architecture of the Spring Boot implementation", fs=9.4, color=NAVY, bold=True)

    box(ax, 0.20, 6.55, 1.45, 0.80, "Client\nBrowser", L_GRAY, ec=GRAY, fs=7.0, bold=True)

    outer = FancyBboxPatch((1.85, 0.40), 11.45, 7.25, boxstyle="round,pad=0.02,rounding_size=0.06",
                           linewidth=1.0, edgecolor=ORANGE, facecolor="none", linestyle="--")
    ax.add_patch(outer)
    label(ax, 7.55, 7.38, "Embedded Tomcat  (port 8080)", fs=6.8, color=ORANGE, bold=True)

    inner = FancyBboxPatch((2.15, 0.70), 10.85, 6.65, boxstyle="round,pad=0.02,rounding_size=0.06",
                           linewidth=1.0, edgecolor=BLUE, facecolor="none", linestyle="--")
    ax.add_patch(inner)
    label(ax, 4.20, 7.05, "Spring IoC Container", fs=6.6, color=BLUE, bold=True)

    # layers
    box(ax, 2.35, 5.15, 6.65, 1.75, "", L_BLUE, ec=BLUE, lw=0.8)
    label(ax, 3.55, 6.65, "Web Layer", fs=6.9, color=BLUE, bold=True)
    label(ax, 5.68, 6.18, "DispatcherServlet  →  HandlerMapping", fs=6.4, color="black")
    label(ax, 5.68, 5.72, "AuthController  (@Controller)", fs=6.4, color="black")

    box(ax, 2.35, 3.20, 6.65, 1.55, "", L_GREEN, ec=GREEN, lw=0.8)
    label(ax, 3.55, 4.45, "Business Layer", fs=6.9, color=GREEN, bold=True)
    label(ax, 5.68, 3.70, "UserService: validation, BCrypt, session", fs=6.4, color="black")

    box(ax, 2.35, 1.25, 6.65, 1.55, "", L_ORANGE, ec=ORANGE, lw=0.8)
    label(ax, 3.55, 2.50, "Data Layer", fs=6.9, color=ORANGE, bold=True)
    label(ax, 5.68, 1.75, "JPA Repository  →  H2 Database", fs=6.4, color="black")

    # side components
    box(ax, 9.45, 5.55, 2.25, 0.65, "ViewResolver", L_PURPLE, ec=PURPLE, fs=6.9, bold=True)
    box(ax, 9.45, 4.10, 2.25, 0.65, "Thymeleaf Engine", L_TEAL, ec=TEAL, fs=6.9, bold=True)
    box(ax, 9.45, 2.35, 2.25, 0.65, "BCrypt Encoder", L_RED, ec=RED, fs=6.9, bold=True)

    # arrows
    arrow(ax, 1.65, 6.80, 2.35, 6.40)
    label(ax, 2.00, 6.72, "HTTP\nrequest", fs=5.9, ha="left", bbox=True)

    arrow(ax, 4.10, 5.15, 4.10, 4.75)
    arrow(ax, 4.10, 3.20, 4.10, 2.80)

    arrow(ax, 9.00, 6.20, 9.45, 5.95)
    label(ax, 9.18, 6.38, "ModelAndView", fs=5.8, ha="left", bbox=True)

    arrow(ax, 10.57, 5.55, 10.57, 4.75)
    label(ax, 10.78, 5.18, "render", fs=5.9, ha="left")

    arrow(ax, 9.00, 3.55, 9.45, 2.85)
    label(ax, 9.18, 3.35, "encode", fs=5.9, ha="left", bbox=True)

    label(ax, 2.35, 0.22, "Orange dashed: Tomcat.   Blue dashed: IoC container.   "
                        "Blue/green/yellow: web/business/data layers.", fs=5.8, ha="left")

    save(fig, "spring_layers_en.png")


# ---------------------------------------------------------------------------
# Figure 4: Four-step evolution of programming paradigms
# ---------------------------------------------------------------------------
def fig4():
    fig, ax = plt.subplots(figsize=(6.4, 3.55), dpi=300)
    ax.set_xlim(0, 15.0)
    ax.set_ylim(0, 8.2)
    ax.axis("off")

    label(ax, 7.5, 7.75, "Four-step evolution of programming paradigms", fs=9.5, color=NAVY, bold=True)
    label(ax, 7.5, 7.40, "Each step relieves one burden and introduces another.", fs=6.6, color=GRAY)

    cards = [
        (0.30, 4.15, "1  Procedural: C + CGI (1993)", L_BLUE, BLUE,
         ["Feature: manual control of every byte",
          "Tension: flexibility vs organization",
          "New: parsing, memory, sessions",
          "Relieved: none"]),
        (7.80, 4.15, "2  Object-Oriented: Java SE (1995)", L_GREEN, GREEN,
         ["Feature: encapsulation and layering",
          "Tension: organization vs boilerplate",
          "New: object lifecycle, threads",
          "Relieved: HTTP byte parsing"]),
        (0.30, 1.00, "3  Framework: Spring Boot (2014)", L_ORANGE, ORANGE,
         ["Feature: IoC and auto-configuration",
          "Tension: productivity vs black box",
          "New: @Autowired, filter chains",
          "Relieved: HTTP infrastructure"]),
        (7.80, 1.00, "4  Dynamic: Python Flask (2010)", L_PURPLE, PURPLE,
         ["Feature: decorator routing",
          "Tension: speed vs runtime safety",
          "New: runtime type errors",
          "Relieved: static type declarations"]),
    ]

    for x, y, head, fc, ec, lines in cards:
        box(ax, x, y, 7.0, 2.85, "", fc, ec=ec, lw=0.9)
        box(ax, x, y + 2.38, 7.0, 0.47, "", ec, ec=ec, lw=0.9)
        label(ax, x + 0.14, y + 2.615, head, fs=7.0, color="white", ha="left", bold=True)
        for i, line in enumerate(lines):
            label(ax, x + 0.16, y + 2.02 - i * 0.48, line, fs=6.4, color="black", ha="left")

    label(ax, 7.5, 0.45, "Trend: explicit control → declarative intent.   "
                         "The burden shifts from how to what.", fs=6.4, color=GRAY)

    save(fig, "paradigm_ladder_en.png")


if __name__ == "__main__":
    fig2()
    fig3()
    fig4()
