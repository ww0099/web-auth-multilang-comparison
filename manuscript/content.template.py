# -*- coding: utf-8 -*-
"""
Template for the manuscript content module.

Copy this file to `content.py` and fill in the manuscript. Citation tokens use
[[key]] or [[key1,key2]]; build_docx.py renumbers them in order of first
appearance and emits the reference list from its REFS table.
"""


def C(*lines):
    return "\n".join(lines)


BLOCKS = []


def TITLE(t): BLOCKS.append({"type": "title", "text": t})
def AUTHORS(t): BLOCKS.append({"type": "authors", "text": t})
def AFFIL(t): BLOCKS.append({"type": "affil", "text": t})
def CORR(t): BLOCKS.append({"type": "corr", "text": t})
def ABSTRACT(t): BLOCKS.append({"type": "abstract", "text": t})
def KEYWORDS(t): BLOCKS.append({"type": "keywords", "text": t})
def H1(t): BLOCKS.append({"type": "h1", "text": t})
def H2(t): BLOCKS.append({"type": "h2", "text": t})
def H3(t): BLOCKS.append({"type": "h3", "text": t})
def P(t): BLOCKS.append({"type": "p", "text": t})
def CODE(t): BLOCKS.append({"type": "code", "text": t})


def FIG(path, caption, width_cm):
    BLOCKS.append({"type": "figure", "path": path, "caption": caption, "width_cm": width_cm})


def TABLE(caption, header, rows, widths=None, font_size=8.5, code_cols=None):
    BLOCKS.append({
        "type": "table",
        "caption": caption,
        "header": header,
        "rows": rows,
        "widths": widths,
        "font_size": font_size,
        "code_cols": code_cols or [],
    })


def BIO(photo, text):
    BLOCKS.append({"type": "bio", "photo": photo, "text": text})


# ---------------------------------------------------------------------------
# Front matter
# ---------------------------------------------------------------------------

TITLE("Your manuscript title")

AUTHORS("Given Family^1")

AFFIL("^1 Affiliation, City, Country")

CORR("Corresponding author: Given Family, e-mail: name@example.com")

ABSTRACT("Write a single unstructured abstract of about 300 words here.")

KEYWORDS("keyword one; keyword two; keyword three; keyword four")


# ---------------------------------------------------------------------------
# Main text
# ---------------------------------------------------------------------------

H1("1 Introduction")

P("Write the introduction here. Cite references as [[key]].")

H2("1.1 Example subsection")

P("Write a subsection here.")

# Example table:
# TABLE(
#     "Table 1 Example table",
#     ["Column A", "Column B"],
#     [["row 1", "value"], ["row 2", "value"]],
#     widths=[8.0, 8.0],
# )

# Example figure:
# FIG("figures/cgi_model.png", "Fig. 1 Example caption.", 15.0)


# ---------------------------------------------------------------------------
# Back matter
# ---------------------------------------------------------------------------

H1("Acknowledgements")

P("Acknowledgements text.")

H1("Competing interests")

P("The author declares that there are no competing interests or financial conflicts to disclose.")

H1("Appendix A Source code")

P("Repository link and reproduction notes.")

H1("Author biography")

BIO(
    "figures/author_photo.png",
    "Author biography (no more than 120 words).",
)
