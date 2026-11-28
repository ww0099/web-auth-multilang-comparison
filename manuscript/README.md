# Manuscript build tooling

This folder contains the scripts used to build the English manuscript submitted to
*Frontiers of Computer Science*. The manuscript source (`content.py`), the compiled
`.docx`/`.pdf`, and the author photo are intentionally not committed to this public
repository. They are kept locally until editorial acceptance, so that the submission
is not disclosed as a preprint.

## Files

| File | Purpose |
|---|---|
| `content.template.py` | Template for the manuscript content module |
| `build_docx.py` | Builds the FCS-format Word manuscript |
| `make_fig1.py` | Redraws Fig. 1 (CGI request-processing model) in English |
| `verify_docx.py` | Structural checks (figures, tables, references, headers) |
| `scan_text.py` | Checks spacing, control characters, and templated phrasing |
| `figures/` | Figures 1–4 used by the manuscript |

## Build

1. Copy `content.template.py` to `content.py`.
2. Fill in the manuscript text, tables, figures, and reference keys.
3. Place the author photo at `figures/author_photo.png` (not committed).
4. Run `python build_docx.py`.
5. Export the generated `.docx` to PDF with Word or LibreOffice.

## Checks

```bash
python verify_docx.py
python scan_text.py
```

## Dependencies

- Python 3.10+
- `python-docx`, `Pillow`, `matplotlib`

## Notes

- Figures 2–4 are the original bilingual diagrams; Fig. 1 is generated in English.
- `content.py`, `*.docx`, `*.pdf`, and the author photo are ignored by `.gitignore`.
