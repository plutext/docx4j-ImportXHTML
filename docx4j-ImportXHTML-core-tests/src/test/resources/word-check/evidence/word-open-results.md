# Word-open results

Word checks of docx4j-ImportXHTML's output, one dated section per round, newest last. Each round's
predictions are in its CR before the run. Word's own files (its PDF or re-save) stay on the share,
`~/vbShares/Office 2016/__tmp/`, and aren't committed. The conventions are docx4j's (its
`docx4j-core-tests/src/test/resources/text-extraction/phase0/evidence/word-open-results.md`).

## Round 1: CR-007 and CR-008 phase 0, 28 October 2026

- Specimen: `word-check-cr007-cr008.docx`, SHA-256
  `47b92811fdc715a7fa10c1387d03f591a07477b533dc67b8d21f782070231aae`. Built by a scratch program,
  `WordCheck.java`, archived with the docx in
  `~/claude-scratch-archive/docx4j-ImportXHTML/cr008-units-2026-10-28/` (no builder in this tree
  then). Each case was converted at c162792, then the CR's value was set by hand.
- Word: Word for Microsoft 365, as the PDF's producer says. The version and build weren't
  recorded. No prompt or repair was reported.
- Returned: the document saved as PDF, `__tmp/word-check-cr007-cr008.pdf`, SHA-256
  `9799b8e22edd696793d94e5b20891f8d24bcdc3f46c611113ee6e87b44a52053`. It was measured by rendering
  it at 720 dpi and scanning for ink (the archive's `src/runs.py`, about 0.1pt), with pdftotext for
  the lines on each page.

| Case | Looked for | Word 365 |
|---|---|---|
| 1a `w:trHeight` 45600 atLeast, 85 lines | cut off? | read as exact (996.8pt); the row starts a new page, doesn't break, and runs off the paper; lines 1 to 27 show, 28 to 85 on no page |
| 1b 32767 atLeast | every line | all 85, across four pages (24, 24, 24, 13); but the row starts on the page after its heading, and the cell runs on, empty, about 348pt below line 85 to the bottom margin |
| 2a `w:space` 45 | read as 13? | border 18.0pt nearer the text than 2b's, across and down: 13 |
| 2b `w:space` 31 | 31 | 31 |
| 3a border `w:sz` 400 | read as 144 (18pt)? | 18.0pt |
| 3b `w:sz` 255 | 31.9pt | 31.7pt |
| 4a table 6in written 5760 + 5760 | 8 in? | 6.27 in, the text's width |
| 4b 4320 + 4320 | 6 in | 6.02 in (with the borders) |
| 5a a table that fills its line, 13414 + 220 | kept, or fitted to the text? | fitted: 6.27 in, ending at the right margin |
| 5b 10061 + 165 | as 5a | fitted, as 5a |
| 6a `w:tblCellSpacing` 133 | gap twice the value? | 13.0 to 13.5pt between cells, and between the table's border and a cell |
| 6b 100 | 10pt | 9.6 to 10.1pt |
| 7a p double border `w:sz` 32 | each line's width? | two 3.9pt lines, 3.8pt apart (11.6pt) |
| 7b `w:sz` 8 | 3pt in all | two 1.0pt lines, 0.9pt apart (2.9pt) |

Recorded in CR-007 and CR-008, §4, phase 0.

## Round 2: CR-007 D6, 28 October 2026

- Specimen: `__tmp/xhtml-cr007/round2/cr007-tall-row-r2.docx`, with its `README.txt`. SHA-256
  `5a9d84bf3660afc292f5696ce36d8f3ddeef63706994286b5a092066dd2d5542`. Built by
  `TallRowProbeBuilder` (this module's test tree, uncommitted then) on 80e4a12. Case A's row was
  written 45600 and set to 32767; case D's is as written, 21690.
- Predictions: CR-007 §4, round 2.
- Word: Version 2608 (Build 20326.20232). No prompt or repair was reported.
- Returned: Jason's notes, `__tmp/xhtml-cr007/round2/result.txt` (A, B and D "Correct"; C "not
  sure about the 6.9 in, but there is empty space below line 85"), and the document saved as PDF,
  `cr007-tall-row-r2.pdf`, SHA-256
  `ebc4249fc3c075186070067f761551da7caa6e2646f69ec93a96f562e2147bff`. Measured as round 1. "Empty"
  is from the last line's text to the cell's bottom border, less B's 17.1pt, the ordinary gap.

| Case | Looked for | Word 365 |
|---|---|---|
| A 85 lines, 32767 atLeast | as round 1's 1b | as 1b: the heading's page is otherwise empty; 24, 24, 24, 13 lines; the cell runs on to the bottom margin (770.2pt), 330.6pt empty; R2A_AFTER on the next page |
| B 85 lines, no `w:trHeight` | starts under its heading, ends at line 85 | yes: 23 lines under the heading, then 24, 24, 14; the cell ends 17.1pt below line 85, with R2B_AFTER straight after |
| C 85 lines, 10000 atLeast (500pt) | last part at least 500pt (H1), or none (H2)? | H1: lines as B, but the last part is 503.7pt tall (72.0 to 575.7pt), 108.0pt empty below line 85; R2C_AFTER after it on the same page |
| D 40 lines, 21690 atLeast (as written today) | as A | as A: the heading's page is otherwise empty; 24 and 16 lines; the cell runs on to the bottom margin, 246.6pt empty; R2D_AFTER on the next page |

Recorded in CR-007 §4, round 2, and §5, D6.

## Round 3: CR-009 phase 0, 1 November 2026

- Specimen: `__tmp/xhtml-cr009/round1/cr009-layout-width-r1.docx`, with its `README.txt`. SHA-256
  `7e3f784eb5f38e6fef2909255368614d95fdf46bfa68a53f11122ca943b4a087`. Built by
  `LayoutWidthProbeBuilder` (this module's test tree, uncommitted then) on CR-009 phase 1's code,
  uncommitted on a1bb15d with #118 and #119. Each case was converted with `setTextWidth` set to
  7.1in, as 17.3.5 laid out before CR-009, or to the line. The builder then made 4b's widths a
  third larger than 4a's, as 17.3.4 wrote them.
- Predictions: CR-009 §4, phase 0.
- Word: Word for Microsoft 365, as the PDF's producer says. The version and build weren't given.
  No prompt or repair was reported.
- Returned: Jason's note, "__tmp/xhtml-cr009/round1/ is good i think (3a?)", and the document
  saved as PDF, `cr009-layout-width-r1-word365.pdf`, SHA-256
  `3c5f5a9426f5799744abe192d1f4cc43b8f0b7b5d554a48127a8a3523dfe4005`. Measured as round 1.
  Positions are from the paper's left edge. The text runs from 72.0 to 523.4pt on the A4 page and
  from 72.0 to 720.0pt on the Letter landscape one. Each section's red ruler runs about 1.5pt past
  the text on each side (70.6 to 525.1pt, and 70.6 to 721.7pt).

| Case | Looked for | Word 365 |
|---|---|---|
| 1a A4, `width: 100%` table written 10229 (7.10in) | fitted to the line? | fitted: 72.0 to 523.4pt (6.27in), margin to margin |
| 1b written 9027 (6.27in) | as 1a | as 1a |
| 2a A4, `width: 100%` image, 7.10 × 1.78in | runs 0.83in into the margin, or shrunk? | kept: 72.0 to 583.5pt (7.10in), 128.0pt (1.78in) tall, so 60.1pt (0.83in) past the right margin and 11.9pt short of the paper's edge |
| 2b 6.27 × 1.57in | the line | 72.0 to 523.2pt (6.27in), 112.9pt tall |
| 3a A4, a centred 2in table, `w:tblInd` 3652 | about 0.4in right of centre | 254.7 to 401.7pt: 182.7pt in from the left margin and 121.7pt from the right, its centre 30.5pt (0.42in) right of the line's |
| 3b `w:tblInd` 3051 | centred | 224.5 to 371.7pt, at the top of page 2: 152.5pt and 151.7pt from the margins, centred to 0.4pt |
| 4a Letter landscape, `width: 100%` table written 10229 (7.10in) | kept, 1.9in short of the margin | kept: 72.0 to 584.3pt (7.12in with its borders), 135.7pt (1.88in) short of the right margin |
| 4b written 13638 (9.47in), as 17.3.4 | fitted to the line | fitted: 72.0 to 720.0pt (9.00in) |
| 4c written 12960 (9.00in) | the line | 72.0 to 720.0pt |

Recorded in CR-009 §4, phase 0.

## Round 4: CR-010 phase 0, 20 December 2026

- Specimens: `cr010-border-spacing-r1.docx`, SHA-256
  `6805fcc4011486ce22b56f74ef81988040d1a7302d1073e06d9b6fef167fda73`, and
  `cr010-border-spacing-r1.html`, SHA-256
  `627c69481dfe3e47dcd726f3c493fb80276d242b4f19594ae649121fc26197e4`, with a `README.txt`, first
  put on the share in `__tmp/xhtml-cr010/round1/`.
  - Built by `BorderSpacingProbeBuilder` (this module's test tree, uncommitted then) on
    openhtmltopdf 1.2.9, at ee86ca3. It was committed in 5c5b643, and deleted with CR-010 phase 3,
    whose grid it couldn't build round 1 from.
  - Each case's "a" has 1.1.103's widths, as measured, and "b" 1.2.9's. "c" is "b" with each
    `w:gridCol`, and each `w:tcW` in dxa, less one border-spacing.
  - The html holds the same tables, for Word's own HTML import.
- Predictions: CR-010 §4, phase 0.
- Run on the Word bridge, not by hand (Jason: "do it"), as set `cr010-r1`, staged from copies of
  the specimens. Each job opened its input in Word and saved it as docx and as PDF.
  - The VM approved the .html input (its go 921, Jason's approval at 07:36). The run was 07:36:45
    to 07:38:54 AEDT.
  - Bridge 958f35f; Word 16.0.20326.20440.
  - Both opens were silent: no conversion or encoding prompt, no dialog, no repair.
  - The VM has since ruled that bridge inputs mustn't be taken from `__tmp` on the share. The next
    round's are built in a scratchpad.
- Returned (`~/claude-scratch-archive/docx4j-ImportXHTML/cr010-r1-results/`):
  - the docx, as PDF (3 pages, A4), SHA-256
    `271b75d85cd233da786d472db7bca5058794b1533c27996ac5f95d2a179eb693`;
  - the docx, re-saved as docx, `05ffdcc47315b1936a3ad6dc1e848197b0a1b557de432ffa284e6af6e6b511d1`;
  - the html, as PDF (1 page, A4), `d2db161f9de961899ed7e8360c7e729006bffbd407c2fd3c64909b38c112f86b`;
  - the html, saved as docx, `67e6e3c5fb07898d33b1b1b14dcd1a0b9028ff0a5fe01bce91da22a612a0842d`.
- Measured as round 1, at 720 dpi, along the row of each table's first cell text (`measured/`).
  Widths are from the table's left border to its right border, outside edges. The line is 6.27in
  in both PDFs.

| Case | Looked for | Word 365 |
|---|---|---|
| R `width: 5in`, collapsed, 7185 | 5.00in | 5.00in (360.2pt), at the margin |
| 1a 5in, `border-spacing: 10pt`, 7771, `w:tblCellSpacing` 100 | 5.97in | 5.97in (429.5pt); 9.8 to 10.3pt between cells and at the edges |
| 1b 6970 | 5.42in | 5.41in (389.4pt) |
| 1c 6370 | 5.00in | 4.99in (359.4pt), as R to 0.8pt |
| 2a 5in, `border="1"` (2px), 7260, 15 | 5.15in | 5.14in (370.0pt); 1.2 to 1.7pt between cells and at the edges |
| 2b 7140 | 5.06in | 5.06in (364.0pt) |
| 2c 7050 | 5.00in | 4.99in (359.4pt) |
| 3b auto width, 10pt, 2656 | 2.42in | 2.41in (173.8pt) |
| 3c 2056 | 2.00in, each cell on one line | 2.00in (143.8pt); each cell on one line |
| 4b as 1, a `colspan="2"` cell, 6970 | 5.42in | 5.41in (389.4pt) |
| 4c 6370 | 5.00in, "ab" over a, b and the gap | 4.99in (359.4pt); "ab" spans a, b and the gap |
| 5b `width: 100%`, 8797 | fitted, ends at the right margin | fitted: 6.19in (445.9pt) from 0.08in in, ending at the right margin |
| 5c 8197 | H1 0.08in past the margin, or H2 fitted | H2: as 5b |

Every table but R starts 0.08in (77.8pt) right of the margin, as its `w:tblInd` 115 says.

**What Word stores (its re-save of the docx).**
- `w:tcW`, `w:tblCellSpacing` and `w:tblInd` are kept as written.
- `w:gridCol` is rewritten from the `w:tcW`s. The grid's lines run through the middle of each
  gap between cells, and the first and last columns take the gaps at the table's edges. With
  the border-spacing (twice `w:tblCellSpacing`):
  - a middle column is its cell plus one border-spacing;
  - the first and last are their cell plus one and a half.

  1a's 2531, 2708, 2532 become 2831, 2908, 2832; 2a's 2360, 2538, 2362 become 2405, 2568, 2407.
- So in Word's model `w:tcW` is the cell's width, and the grid spans the whole table, spacing
  included. Word drew each cell at its `w:tcW`.

**Word's own HTML import of the same tables** (the html, saved as docx and PDF):
- Its section is A4 (11906 × 16838) with 1in margins, so the line is the docx's, 1 twip apart.
  `settings.xml` has no `w:view`.
- `w:tblW`:
  - `width: 5in` gives 7200 dxa;
  - `width: 100%` gives 5000 pct;
  - auto width gives auto.
- Every `w:tcW` is auto. The `w:gridCol`s add up to the `w:tblW`: 7200, or 9010 for 100%.
- `border-spacing: 10pt` is not read. Every table but R gets `w:tblCellSpacing` 15, the HTML
  default `cellspacing` of 2px, on the table and on each row.
- `w:tblCellMar` is 15 all round (the cells' 1px padding). There is no `w:tblInd`.

| Table | Word 365 (its import) |
|---|---|
| R | 5.01in (360.9pt), at the margin |
| 1 (10pt) | 5.02in (361.1pt), at the margin; 1.2 to 1.7pt between cells |
| 2 (`border="1"`) | 4.99in (359.2pt), 0.03in in (an outset border) |
| 3 (auto) | 1.52in (109.5pt) |
| 4 (colspan) | 5.02in (361.1pt) |
| 5 (100%) | 6.27in (451.7pt), margin to margin |

Recorded in CR-010 §2.6 and §4, phase 0.
