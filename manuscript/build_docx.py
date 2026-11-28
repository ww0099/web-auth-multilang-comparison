# -*- coding: utf-8 -*-
"""Build the FCS-format Word manuscript from content.py."""
import os
import re
import sys
import io

from docx import Document
from docx.shared import Pt, Cm, RGBColor
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.enum.section import WD_ORIENT
from docx.oxml.ns import qn
from docx.oxml import OxmlElement

from content import BLOCKS

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding='utf-8')

BASE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(BASE, "FCS_Manuscript_EN.docx")

TNR = "Times New Roman"
MONO = "Consolas"
BLACK = RGBColor(0, 0, 0)

# ---------------------------------------------------------------------------
# References (FCS citation-sequence style, journal names spelled out in full)
# ---------------------------------------------------------------------------
REFS = {
    "brooks1987": "Brooks F P. No silver bullet—essence and accidents of software engineering. Computer, 1987, 20(4): 10–19",
    "rfc7230": "Fielding R, Reschke J. RFC 7230: Hypertext Transfer Protocol (HTTP/1.1): Message syntax and routing. IETF, 2014",
    "rfc6265": "Barth A. RFC 6265: HTTP state management mechanism. IETF, 2011",
    "kr1988": "Kernighan B W, Ritchie D M. The C Programming Language. 2nd ed. Englewood Cliffs, NJ: Prentice Hall, 1988",
    "bloch2018": "Bloch J. Effective Java. 3rd ed. Boston, MA: Addison-Wesley, 2018",
    "johnson2002": "Johnson R. Expert One-on-One J2EE Design and Development. Indianapolis, IN: Wrox Press, 2002",
    "springdocs": "Spring Team. Spring Boot reference documentation (version 3.3.x). https://docs.spring.io/spring-boot/documentation/, 2024",
    "pep3333": "Eby P J. PEP 3333: Python Web Server Gateway Interface v1.0.1. https://peps.python.org/pep-3333/, 2010",
    "flaskdocs": "Pallets Project. Flask documentation (version 3.1.x). https://flask.palletsprojects.com/, 2024",
    "grinberg2018": "Grinberg M. Flask Web Development: Developing Web Applications with Python. 2nd ed. Sebastopol, CA: O'Reilly Media, 2018",
    "provos1999": "Provos N, Mazières D. A future-adaptable password scheme. In: Proceedings of the 1999 USENIX Annual Technical Conference. 1999, 81–91",
    "owasp": "OWASP Foundation. Password storage cheat sheet. https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html, 2024",
    "walls2022": "Walls C. Spring in Action. 6th ed. Shelter Island, NY: Manning Publications, 2022",
    "grinbergtutorial": "Grinberg M. The Flask mega-tutorial. https://blog.miguelgrinberg.com/post/the-flask-mega-tutorial-part-i-hello-world, 2024",
    "realpython": "Real Python. Flask by example: tutorials on Flask web development. https://realpython.com/tutorials/flask/, 2024",
    "baeldung": "Baeldung. Spring Boot tutorials: learn Spring Boot. https://www.baeldung.com/spring-boot, 2024",
    "martin2017": "Martin R C. Clean Architecture: A Craftsman's Guide to Software Structure and Design. Boston, MA: Prentice Hall, 2017",
    "guzdial2015": "Guzdial M. Learner-Centered Design of Computing Education: Research on Computing for Everyone. San Rafael, CA: Morgan & Claypool, 2015",
    "norvig2001": "Norvig P. Teach yourself programming in ten years. https://norvig.com/21-days.html, 2001",
}

CITE_RE = re.compile(r"\[\[([^\]]+)\]\]")


def block_texts(block):
    """Yield every text field of a block in reading order."""
    t = block["type"]
    if t in ("title", "authors", "affil", "corr", "abstract", "keywords",
             "h1", "h2", "h3", "p", "code"):
        yield block["text"]
    elif t == "figure":
        yield block["caption"]
    elif t == "table":
        yield block["caption"]
        for h in block["header"]:
            yield h
        for row in block["rows"]:
            for cell in row:
                yield cell


def assign_numbers():
    order = []
    seen = {}
    for block in BLOCKS:
        for text in block_texts(block):
            for m in CITE_RE.finditer(text):
                for key in m.group(1).split(","):
                    key = key.strip()
                    if key not in seen:
                        seen[key] = len(order) + 1
                        order.append(key)
    # validate
    for key in order:
        if key not in REFS:
            raise KeyError("Missing reference definition: " + key)
    unused = [k for k in REFS if k not in seen]
    if unused:
        print("WARNING unused references:", unused)
    return seen, order


def format_numbers(nums):
    nums = sorted(set(nums))
    parts = []
    i = 0
    while i < len(nums):
        j = i
        while j + 1 < len(nums) and nums[j + 1] == nums[j] + 1:
            j += 1
        if j - i >= 2:
            parts.append(f"{nums[i]}–{nums[j]}")
        else:
            parts.extend(str(n) for n in nums[i:j + 1])
        i = j + 1
    return "[" + ",".join(parts) + "]"


def render_citations(text, seen):
    def repl(m):
        nums = [seen[k.strip()] for k in m.group(1).split(",")]
        return format_numbers(nums)
    return CITE_RE.sub(repl, text)


# ---------------------------------------------------------------------------
# Low-level helpers
# ---------------------------------------------------------------------------

def set_run_font(run, name=TNR, size=None, bold=None, italic=None, color=BLACK):
    run.font.name = name
    rpr = run._element.get_or_add_rPr()
    rfonts = rpr.find(qn("w:rFonts"))
    if rfonts is None:
        rfonts = OxmlElement("w:rFonts")
        rpr.append(rfonts)
    for attr in ("w:ascii", "w:hAnsi", "w:eastAsia", "w:cs"):
        rfonts.set(qn(attr), name)
    if size is not None:
        run.font.size = Pt(size)
    if bold is not None:
        run.font.bold = bold
    if italic is not None:
        run.font.italic = italic
    if color is not None:
        run.font.color.rgb = color


def add_superscript_text(paragraph, text, size=12):
    """Render '^N' markers as superscript."""
    pos = 0
    for m in re.finditer(r"\^(\S+)", text):
        if m.start() > pos:
            r = paragraph.add_run(text[pos:m.start()])
            set_run_font(r, size=size)
        r = paragraph.add_run(m.group(1))
        set_run_font(r, size=size)
        r.font.superscript = True
        pos = m.end()
    if pos < len(text):
        r = paragraph.add_run(text[pos:])
        set_run_font(r, size=size)


def shade_paragraph(p, fill="F2F2F2"):
    """Insert w:shd in schema order (before tabs/spacing/ind/jc/...)."""
    pPr = p._p.get_or_add_pPr()
    for old in pPr.findall(qn("w:shd")):
        pPr.remove(old)
    shd = OxmlElement("w:shd")
    shd.set(qn("w:val"), "clear")
    shd.set(qn("w:color"), "auto")
    shd.set(qn("w:fill"), fill)
    successors = (
        "w:tabs", "w:suppressAutoHyphens", "w:kinsoku", "w:wordWrap",
        "w:overflowPunct", "w:topLinePunct", "w:autoSpaceDE", "w:autoSpaceDN",
        "w:bidi", "w:adjustRightInd", "w:snapToGrid", "w:spacing", "w:ind",
        "w:contextualSpacing", "w:mirrorIndents", "w:suppressOverlap", "w:jc",
        "w:textDirection", "w:textAlignment", "w:textboxTightWrap",
        "w:outlineLvl", "w:divId", "w:cnfStyle", "w:rPr", "w:sectPr",
        "w:pPrChange",
    )
    for tag in successors:
        el = pPr.find(qn(tag))
        if el is not None:
            el.addprevious(shd)
            return
    pPr.append(shd)


def add_page_number(paragraph):
    paragraph.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = paragraph.add_run()
    set_run_font(run, size=9)
    fld1 = OxmlElement("w:fldChar")
    fld1.set(qn("w:fldCharType"), "begin")
    instr = OxmlElement("w:instrText")
    instr.set(qn("xml:space"), "preserve")
    instr.text = " PAGE "
    fld2 = OxmlElement("w:fldChar")
    fld2.set(qn("w:fldCharType"), "separate")
    t = OxmlElement("w:t")
    t.text = "1"
    fld3 = OxmlElement("w:fldChar")
    fld3.set(qn("w:fldCharType"), "end")
    for el in (fld1, instr, fld2, t, fld3):
        run._r.append(el)


def format_table(table, widths_cm, top=30, bottom=30, left=80, right=80):
    """Rebuild tblPr in schema order and apply three-line borders."""
    tblPr = table._tbl.tblPr
    for child in list(tblPr):
        tblPr.remove(child)

    # 1) table width
    tblW = OxmlElement("w:tblW")
    tblW.set(qn("w:w"), str(int(sum(widths_cm) / 2.54 * 1440)))
    tblW.set(qn("w:type"), "dxa")
    tblPr.append(tblW)

    # 2) alignment
    jc = OxmlElement("w:jc")
    jc.set(qn("w:val"), "center")
    tblPr.append(jc)

    # 3) borders: only top and bottom, no vertical rules
    borders = OxmlElement("w:tblBorders")
    for edge in ("top", "left", "bottom", "right", "insideH", "insideV"):
        el = OxmlElement(f"w:{edge}")
        if edge in ("top", "bottom"):
            el.set(qn("w:val"), "single")
            el.set(qn("w:sz"), "12")
            el.set(qn("w:space"), "0")
            el.set(qn("w:color"), "000000")
        else:
            el.set(qn("w:val"), "nil")
        borders.append(el)
    tblPr.append(borders)

    # 4) fixed layout
    layout = OxmlElement("w:tblLayout")
    layout.set(qn("w:type"), "fixed")
    tblPr.append(layout)

    # 5) cell margins
    mar = OxmlElement("w:tblCellMar")
    for side, val in (("top", top), ("left", left), ("bottom", bottom), ("right", right)):
        el = OxmlElement(f"w:{side}")
        el.set(qn("w:w"), str(val))
        el.set(qn("w:type"), "dxa")
        mar.append(el)
    tblPr.append(mar)

    # grid widths
    grid = table._tbl.tblGrid
    for gc, w in zip(grid.gridCol_lst, widths_cm):
        gc.set(qn("w:w"), str(int(w / 2.54 * 1440)))

    # bottom border under the header row, inserted before vAlign
    for cell in table.rows[0].cells:
        tcPr = cell._tc.get_or_add_tcPr()
        for old in tcPr.findall(qn("w:tcBorders")):
            tcPr.remove(old)
        tc = OxmlElement("w:tcBorders")
        bottom_el = OxmlElement("w:bottom")
        bottom_el.set(qn("w:val"), "single")
        bottom_el.set(qn("w:sz"), "8")
        bottom_el.set(qn("w:space"), "0")
        bottom_el.set(qn("w:color"), "000000")
        tc.append(bottom_el)
        vAlign = tcPr.find(qn("w:vAlign"))
        if vAlign is not None:
            vAlign.addprevious(tc)
        else:
            tcPr.append(tc)


def format_plain_table(table, widths_cm, top=20, bottom=20, left=40, right=40):
    """Borderless fixed-layout table used for the author-biography layout."""
    tblPr = table._tbl.tblPr
    for child in list(tblPr):
        tblPr.remove(child)

    tblW = OxmlElement("w:tblW")
    tblW.set(qn("w:w"), str(int(sum(widths_cm) / 2.54 * 1440)))
    tblW.set(qn("w:type"), "dxa")
    tblPr.append(tblW)

    jc = OxmlElement("w:jc")
    jc.set(qn("w:val"), "center")
    tblPr.append(jc)

    borders = OxmlElement("w:tblBorders")
    for edge in ("top", "left", "bottom", "right", "insideH", "insideV"):
        el = OxmlElement(f"w:{edge}")
        el.set(qn("w:val"), "nil")
        borders.append(el)
    tblPr.append(borders)

    layout = OxmlElement("w:tblLayout")
    layout.set(qn("w:type"), "fixed")
    tblPr.append(layout)

    mar = OxmlElement("w:tblCellMar")
    for side, val in (("top", top), ("left", left), ("bottom", bottom), ("right", right)):
        el = OxmlElement(f"w:{side}")
        el.set(qn("w:w"), str(val))
        el.set(qn("w:type"), "dxa")
        mar.append(el)
    tblPr.append(mar)

    grid = table._tbl.tblGrid
    for gc, w in zip(grid.gridCol_lst, widths_cm):
        gc.set(qn("w:w"), str(int(w / 2.54 * 1440)))


def normalize_widths(widths, total=16.0):
    if not widths:
        return None
    s = sum(widths)
    return [w * total / s for w in widths]


def add_cell_text(cell, text, bold=False, size=8.5, code=False):
    cell.vertical_alignment = 1  # center
    p = cell.paragraphs[0]
    p.alignment = WD_ALIGN_PARAGRAPH.LEFT
    pf = p.paragraph_format
    pf.space_before = Pt(1)
    pf.space_after = Pt(1)
    pf.line_spacing = 1.0
    pf.first_line_indent = Cm(0)
    lines = str(text).split("\n")
    for i, line in enumerate(lines):
        r = p.add_run(line)
        set_run_font(r, name=(MONO if code else TNR), size=size, bold=bold)
        if i < len(lines) - 1:
            r.add_break()


# ---------------------------------------------------------------------------
# Document construction
# ---------------------------------------------------------------------------

def build():
    seen, order = assign_numbers()

    doc = Document()
    sec = doc.sections[0]
    sec.orientation = WD_ORIENT.PORTRAIT
    sec.page_width = Cm(21.0)
    sec.page_height = Cm(29.7)
    sec.left_margin = Cm(2.5)
    sec.right_margin = Cm(2.5)
    sec.top_margin = Cm(2.5)
    sec.bottom_margin = Cm(2.5)
    sec.header_distance = Cm(1.2)
    sec.footer_distance = Cm(1.2)

    normal = doc.styles["Normal"]
    normal.font.name = TNR
    normal.font.size = Pt(11)
    normal.font.color.rgb = BLACK
    rpr = normal.element.get_or_add_rPr()
    rfonts = rpr.find(qn("w:rFonts"))
    if rfonts is None:
        rfonts = OxmlElement("w:rFonts")
        rpr.append(rfonts)
    for attr in ("w:ascii", "w:hAnsi", "w:eastAsia", "w:cs"):
        rfonts.set(qn(attr), TNR)
    normal.paragraph_format.line_spacing = 1.5
    normal.paragraph_format.space_after = Pt(6)

    # footer: page number only; header intentionally empty
    footer_p = sec.footer.paragraphs[0]
    add_page_number(footer_p)
    sec.header.is_linked_to_previous = False
    for p in sec.header.paragraphs:
        p.text = ""

    core = doc.core_properties
    core.title = BLOCKS[0]["text"]
    core.author = "[Author Name]"
    core.subject = "Frontiers of Computer Science submission"

    refs_done = False

    def render_references():
        nonlocal refs_done
        if refs_done:
            return
        refs_done = True
        h = doc.add_paragraph()
        h.paragraph_format.space_before = Pt(18)
        h.paragraph_format.space_after = Pt(8)
        h.paragraph_format.keep_with_next = True
        r = h.add_run("References")
        set_run_font(r, size=14, bold=True)
        for i, key in enumerate(order, start=1):
            p = doc.add_paragraph()
            pf = p.paragraph_format
            pf.left_indent = Cm(0.8)
            pf.first_line_indent = Cm(-0.8)
            pf.line_spacing = 1.0
            pf.space_after = Pt(3)
            pf.alignment = WD_ALIGN_PARAGRAPH.LEFT
            r = p.add_run(f"[{i}] {REFS[key]}")
            set_run_font(r, size=9)

    for block in BLOCKS:
        t = block["type"]

        if t == "h1" and block["text"].startswith("Appendix") and not refs_done:
            render_references()

        if t == "title":
            p = doc.add_paragraph()
            p.alignment = WD_ALIGN_PARAGRAPH.CENTER
            pf = p.paragraph_format
            pf.space_before = Pt(0)
            pf.space_after = Pt(14)
            pf.line_spacing = 1.2
            pf.first_line_indent = Cm(0)
            r = p.add_run(block["text"])
            set_run_font(r, size=18, bold=True)

        elif t == "authors":
            p = doc.add_paragraph()
            p.alignment = WD_ALIGN_PARAGRAPH.CENTER
            p.paragraph_format.space_after = Pt(4)
            p.paragraph_format.first_line_indent = Cm(0)
            add_superscript_text(p, block["text"], size=12)

        elif t == "affil":
            p = doc.add_paragraph()
            p.alignment = WD_ALIGN_PARAGRAPH.CENTER
            p.paragraph_format.space_after = Pt(2)
            p.paragraph_format.first_line_indent = Cm(0)
            add_superscript_text(p, block["text"], size=9)

        elif t == "corr":
            p = doc.add_paragraph()
            p.alignment = WD_ALIGN_PARAGRAPH.CENTER
            p.paragraph_format.space_after = Pt(14)
            p.paragraph_format.first_line_indent = Cm(0)
            r = p.add_run(block["text"])
            set_run_font(r, size=9)

        elif t == "abstract":
            h = doc.add_paragraph()
            h.paragraph_format.space_before = Pt(6)
            h.paragraph_format.space_after = Pt(4)
            h.paragraph_format.first_line_indent = Cm(0)
            r = h.add_run("Abstract")
            set_run_font(r, size=11, bold=True)
            p = doc.add_paragraph()
            p.alignment = WD_ALIGN_PARAGRAPH.JUSTIFY
            pf = p.paragraph_format
            pf.first_line_indent = Cm(0)
            pf.line_spacing = 1.25
            pf.space_after = Pt(10)
            r = p.add_run(render_citations(block["text"], seen))
            set_run_font(r, size=10)

        elif t == "keywords":
            p = doc.add_paragraph()
            p.alignment = WD_ALIGN_PARAGRAPH.JUSTIFY
            pf = p.paragraph_format
            pf.first_line_indent = Cm(0)
            pf.line_spacing = 1.25
            pf.space_after = Pt(14)
            r = p.add_run("Keywords: ")
            set_run_font(r, size=10, bold=True)
            r = p.add_run(block["text"])
            set_run_font(r, size=10)

        elif t in ("h1", "h2", "h3"):
            p = doc.add_paragraph()
            pf = p.paragraph_format
            pf.first_line_indent = Cm(0)
            pf.keep_with_next = True
            pf.alignment = WD_ALIGN_PARAGRAPH.LEFT
            if t == "h1":
                pf.space_before = Pt(18)
                pf.space_after = Pt(8)
                pf.line_spacing = 1.2
                r = p.add_run(block["text"])
                set_run_font(r, size=14, bold=True)
            elif t == "h2":
                pf.space_before = Pt(12)
                pf.space_after = Pt(5)
                pf.line_spacing = 1.2
                r = p.add_run(block["text"])
                set_run_font(r, size=12, bold=True)
            else:
                pf.space_before = Pt(10)
                pf.space_after = Pt(4)
                pf.line_spacing = 1.2
                r = p.add_run(block["text"])
                set_run_font(r, size=11, bold=True, italic=True)

        elif t == "p":
            p = doc.add_paragraph()
            p.alignment = WD_ALIGN_PARAGRAPH.JUSTIFY
            pf = p.paragraph_format
            pf.first_line_indent = Cm(0.75)
            pf.line_spacing = 1.5
            pf.space_after = Pt(6)
            r = p.add_run(render_citations(block["text"], seen))
            set_run_font(r, size=11)

        elif t == "code":
            p = doc.add_paragraph()
            pf = p.paragraph_format
            pf.first_line_indent = Cm(0)
            pf.left_indent = Cm(0.2)
            pf.line_spacing = 1.0
            pf.space_before = Pt(4)
            pf.space_after = Pt(8)
            shade_paragraph(p)
            lines = block["text"].split("\n")
            for i, line in enumerate(lines):
                r = p.add_run(line)
                set_run_font(r, name=MONO, size=8.5)
                if i < len(lines) - 1:
                    r.add_break()

        elif t == "figure":
            p = doc.add_paragraph()
            p.alignment = WD_ALIGN_PARAGRAPH.CENTER
            p.paragraph_format.space_before = Pt(8)
            p.paragraph_format.space_after = Pt(4)
            p.paragraph_format.first_line_indent = Cm(0)
            p.paragraph_format.keep_with_next = True
            run = p.add_run()
            run.add_picture(block["path"], width=Cm(min(block["width_cm"], 16.0)))
            cap = doc.add_paragraph()
            cap.alignment = WD_ALIGN_PARAGRAPH.CENTER
            cpf = cap.paragraph_format
            cpf.first_line_indent = Cm(0)
            cpf.space_after = Pt(10)
            cpf.line_spacing = 1.15
            r = cap.add_run(render_citations(block["caption"], seen))
            set_run_font(r, size=8.5)

        elif t == "bio":
            widths = [2.9, 13.1]
            table = doc.add_table(rows=1, cols=2)
            table.alignment = WD_TABLE_ALIGNMENT.CENTER
            table.autofit = False
            for ci, w in enumerate(widths):
                table.rows[0].cells[ci].width = Cm(w)

            left_cell, right_cell = table.rows[0].cells
            left_cell.vertical_alignment = 1
            right_cell.vertical_alignment = 1

            lp = left_cell.paragraphs[0]
            lp.alignment = WD_ALIGN_PARAGRAPH.CENTER
            lpf = lp.paragraph_format
            lpf.first_line_indent = Cm(0)
            lpf.space_before = Pt(0)
            lpf.space_after = Pt(0)
            lpf.line_spacing = 1.0
            lp.add_run().add_picture(block["photo"], width=Cm(2.5))

            rp = right_cell.paragraphs[0]
            rp.alignment = WD_ALIGN_PARAGRAPH.JUSTIFY
            rpf = rp.paragraph_format
            rpf.first_line_indent = Cm(0)
            rpf.space_before = Pt(0)
            rpf.space_after = Pt(0)
            rpf.line_spacing = 1.15
            rr = rp.add_run(block["text"])
            set_run_font(rr, size=10)

            format_plain_table(table, widths)
            gap = doc.add_paragraph()
            gap.paragraph_format.space_after = Pt(2)
            gap.paragraph_format.space_before = Pt(0)
            gap.paragraph_format.line_spacing = 1.0
            set_run_font(gap.add_run(""), size=4)

        elif t == "table":
            cap = doc.add_paragraph()
            cap.alignment = WD_ALIGN_PARAGRAPH.CENTER
            cpf = cap.paragraph_format
            cpf.first_line_indent = Cm(0)
            cpf.space_before = Pt(6)
            cpf.space_after = Pt(4)
            cpf.keep_with_next = True
            r = cap.add_run(render_citations(block["caption"], seen))
            set_run_font(r, size=9, bold=True)

            ncol = len(block["header"])
            table = doc.add_table(rows=1, cols=ncol)
            table.alignment = WD_TABLE_ALIGNMENT.CENTER
            table.autofit = False
            widths = normalize_widths(block["widths"], total=16.0)
            if widths:
                for ci, w in enumerate(widths):
                    table.rows[0].cells[ci].width = Cm(w)

            fs = block.get("font_size", 8.5)
            code_cols = set(block.get("code_cols", []))
            for ci, htxt in enumerate(block["header"]):
                add_cell_text(table.rows[0].cells[ci], htxt, bold=True, size=fs)

            for row in block["rows"]:
                cells = table.add_row().cells
                for ci, val in enumerate(row):
                    add_cell_text(cells[ci], val, bold=False, size=fs,
                                  code=(ci in code_cols))

            if widths:
                for row in table.rows:
                    for ci, w in enumerate(widths):
                        row.cells[ci].width = Cm(w)

            format_table(table, widths or [16.0 / ncol] * ncol)

            # repeat header row
            trPr = table.rows[0]._tr.get_or_add_trPr()
            th = OxmlElement("w:tblHeader")
            th.set(qn("w:val"), "true")
            trPr.append(th)

            # small gap after the table
            gap = doc.add_paragraph()
            gap.paragraph_format.space_after = Pt(2)
            gap.paragraph_format.space_before = Pt(0)
            gap.paragraph_format.line_spacing = 1.0
            r = gap.add_run("")
            set_run_font(r, size=4)

    render_references()

    doc.save(OUT)
    print("Saved:", OUT)
    print("Paragraphs:", len(doc.paragraphs), "Tables:", len(doc.tables))
    print("References cited:", len(order))
    for i, k in enumerate(order, 1):
        print(f"  [{i}] {k}")


if __name__ == "__main__":
    build()
