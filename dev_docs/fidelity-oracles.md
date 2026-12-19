# What ImportXHTML's output is judged against

Written 2026-12-20, after CR-010's Word check. Jason asked: "what is the best oracle: should we be
trying to match Word's html import (it depends how good it is), or do we compare our ImportXHTML
docx converted to pdf via Word, with openhtmltopdf pdf? if the 2 differ, which do we target?"

Short answer: the target is how a browser draws the HTML, and openhtmltopdf's own rendering is a
cheaper stand-in for it. Word's HTML import is the oracle for how Word itself encodes a thing in
WordML, not for how the result should look. Where they disagree on how the page looks, the
browser wins.

## The candidates

### 1. How a browser draws the HTML: the target for appearance

The thing being judged is the docx as Word draws it (Word's PDF of our output). It should look
the way the HTML looks.
- Authors write CSS against browsers and preview in them, so CSS's behaviour as a browser
  renders it is the contract.
- Compare at the docx's text width (CR-009 lays the HTML out there), and allow for pagination:
  a browser renders one long page, Word paginates.
- Chrome is the natural reference. openhtmltopdf aims to match it, and its PR template asks for a
  before/after/Chrome image.

### 2. openhtmltopdf's own rendering: a stand-in, and a diagnostic

openhtmltopdf is ImportXHTML's layout engine, and its `-pdfbox` module can render the same HTML to
PDF in-process. Comparing Word's PDF of our docx with it tests the translation from openhtmltopdf's
box tree to WML. When a case is wrong, that tells you which half the bug is in:
- layout and docx agree, but both are wrong: openhtmltopdf's bug;
- layout right, docx wrong: ImportXHTML's.

It isn't the target, because where openhtmltopdf itself is wrong it misleads. CR-010's 5in table
is the example. openhtmltopdf 1.1.103 kept `border-spacing` outside a table's set width (fixed in
1.1.124), so by its own column positions that table was about 5.56in. A comparison against it would have
called a docx at that width right.

### 3. Word's own HTML import: the oracle for encoding

Word can open an HTML file and save it as docx. Round 4 did it on the Word bridge (CR-010,
`word-check/evidence/word-open-results.md`). It shows how Word expresses a thing natively. A docx
written that way edits well in Word and matches what users get when they paste HTML.

It's a poor oracle for appearance. It's an old, lossy HTML filter, which knows little CSS3. In
round 4:
- It dropped `border-spacing: 10pt` and used the HTML default of 2px (`w:tblCellSpacing` 15).
- It got `width: 5in` right (5.02in) only because `width` is CSS it reads.

Matching it would copy its losses.

What it's good for, so far:
- the empty paragraph with a hidden mark that Word writes between touching tables (docx4j CR-098,
  core-ts CR-038 phase 0), which ImportXHTML now writes too (0c0494a);
- a table's CSS width as `w:tblW`: dxa for a length, `pct` 5000 for 100%, with each `w:tcW` auto;
- `w:gridCol` that includes the cell spacing. Word's re-save of any docx writes it that way too:
  - the grid's lines run through the middle of each gap between cells;
  - a middle column is its cell plus one border-spacing;
  - the first and last columns are their cell plus one and a half;
- no `w:tblInd`: its tables start at the margin.

## When they differ

1. **Appearance:** the browser's rendering is the target. Judge Word's PDF of our docx against it.
2. **Encoding:** where several encodings look the same in Word, use the one Word's import, or its
   re-save, writes.
3. **CSS that WordML can't express** (gradients, flexbox, and the like): Word's import shows how
   Word itself degrades it. Follow that, and document it.
4. **openhtmltopdf and the browser disagree:** that's openhtmltopdf's bug. Report it upstream, and
   work around it here only if that's cheap. Taking a newer openhtmltopdf with the fix is the usual
   way (CR-006 D6, CR-010).

## Applied to CR-010 (tables in the separate-borders model)

Round 4, a `width: 5in` table with three columns and `border-spacing: 10pt`, as Word draws it:

| Written by | Width in Word | Gaps |
|---|---|---|
| ImportXHTML on openhtmltopdf 1.1.103 | 5.97in | 10pt |
| ImportXHTML on 1.2.9 | 5.41in | 10pt |
| 1.2.9, each column less one border-spacing (CR-010 phase 3) | 4.99in | 10pt |
| Word's own import of the HTML | 5.02in | about 1.5pt |
| CSS (a browser) | 5.00in | 10pt |

- **Phase 3 is right by rule 1.** It matches the CSS's width and keeps the 10pt gaps, which Word's
  import loses.
- **Its encoding follows rule 2.** `w:tcW` is the cell, and `w:gridCol` is what Word's re-save
  writes.
- **The 0.08in indent** (`w:tblInd` 115 on a table with a left border) is wrong by both oracles: a
  browser and Word's import both put the table at the margin. It was an older Word's rule for
  lining a border up with the text. With `compatibilityMode` 15, Word 365 draws the border at
  `w:tblInd`. It's the strongest candidate for a small follow-up.
- **`w:tblW` instead of fixed `w:tcW`s** is an encoding choice for later. It looks the same at
  the width it was laid out at, but a `pct` width follows the page if the section changes.

## Doing it

- **Word's PDF of our docx, and Word's import of the HTML:** the Word bridge, through the
  docx4j-portfolio session, as in round 4. Build its inputs in a scratchpad and stage them from
  there, never from `__tmp` on the share, which holds customer material (the VM's rule,
  2026-12-20). A `save` job with formats docx and pdf gives both Word's re-save and its drawing.
- **openhtmltopdf's PDF:** in-process, through `openhtmltopdf-pdfbox`, laid out at the same width.
- **A browser's PDF:** headless Chrome's print to PDF at the same page and margins, if one is
  installed where the comparison runs.
- **Measuring:** render each PDF at 720 dpi and scan rows or columns for ink
  (`~/claude-scratch-archive/docx4j-ImportXHTML/cr008-units-2026-10-28/src/runs.py`, and round 4's
  `cr010-r1-results/measured/tables.py`), with `pdftotext -bbox` to find each case by a token in
  its heading.
- **Recording:** a dated round in `word-check/evidence/word-open-results.md`, with predictions in
  the CR first, as that file's header describes.

A harness that does the three renderings and compares them programmatically, one HTML corpus at a
time, would make this routine. That would be a CR of its own.
