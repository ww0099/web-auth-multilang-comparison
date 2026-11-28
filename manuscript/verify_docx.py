# -*- coding: utf-8 -*-
"""Verify the generated manuscript."""
import os
import re
import sys
import io
from docx import Document
from docx.oxml.ns import qn

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding='utf-8')

BASE = os.path.dirname(os.path.abspath(__file__))
PATH = os.path.join(BASE, "FCS_Manuscript_EN.docx")

doc = Document(PATH)

all_text = []
for p in doc.paragraphs:
    all_text.append(p.text)
for t in doc.tables:
    for row in t.rows:
        for cell in row.cells:
            all_text.append(cell.text)
for sec in doc.sections:
    for p in sec.header.paragraphs:
        all_text.append("[HEADER] " + p.text)
    for p in sec.footer.paragraphs:
        all_text.append("[FOOTER] " + p.text)
blob = "\n".join(all_text)

print("=== FORBIDDEN STRINGS ===")
forbid = ["齐齐哈尔", "Qiqihar", "工程学院", "专业实践", "学年论文", "本科生",
          "二〇二六", "指导教师", "学号", "校徽", "University", "College"]
for s in forbid:
    print(f"  {s!r}: {'FOUND' if s in blob else 'ok'}")

print("=== RESIDUAL CITATION TOKENS ===")
print("  [[...]]:", len(re.findall(r"\[\[[^\]]+\]\]", blob)))

print("=== COUNTS ===")
print("  paragraphs:", len(doc.paragraphs))
print("  tables:", len(doc.tables))
print("  inline shapes (figures):", len(doc.inline_shapes))
print("  references ([n] paragraphs):",
      len([p for p in doc.paragraphs if re.match(r"^\[\d+\] ", p.text)]))
print("  sections:", len(doc.sections))

print("=== SECTION SETUP ===")
for i, s in enumerate(doc.sections):
    print(f"  section {i}: page {s.page_width.cm:.1f}x{s.page_height.cm:.1f} cm, "
          f"margins L/R/T/B = {s.left_margin.cm:.1f}/{s.right_margin.cm:.1f}/"
          f"{s.top_margin.cm:.1f}/{s.bottom_margin.cm:.1f} cm")

print("=== HEADER/FOOTER TEXT ===")
for i, s in enumerate(doc.sections):
    htxt = " | ".join(p.text for p in s.header.paragraphs if p.text.strip())
    ftxt = " | ".join(p.text for p in s.footer.paragraphs if p.text.strip())
    print(f"  section {i}: header={htxt!r} footer={ftxt!r}")
    # check PAGE field
    xml = s.footer.paragraphs[0]._p.xml
    print("    footer has PAGE field:", "PAGE" in xml)

print("=== TABLE BORDERS (first table) ===")
tblPr = doc.tables[0]._tbl.tblPr
b = tblPr.find(qn("w:tblBorders"))
if b is not None:
    for edge in ("top", "bottom", "left", "right", "insideH", "insideV"):
        e = b.find(qn(f"w:{edge}"))
        if e is not None:
            print(f"  {edge}: {e.get(qn('w:val'))}")

print("=== FIRST 45 PARAGRAPHS ===")
for p in doc.paragraphs[:45]:
    if p.text.strip():
        print(f"  [{p.style.name}] {p.text[:110]}")

print("=== LAST 30 PARAGRAPHS ===")
for p in doc.paragraphs[-30:]:
    if p.text.strip():
        print(f"  [{p.style.name}] {p.text[:110]}")
