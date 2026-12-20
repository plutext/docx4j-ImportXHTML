# CR-010: openhtmltopdf 1.2.9, the lengths docx4j can't read, and columns in the separate-borders model

Status: DONE 2026-12-20, released in docx4j-ImportXHTML 17.3.9 (§4, phase 4). Accepted 2026-12-20
(Jason: "CR-010 decisions as recommended"):
- D1 1.2.9;
- D2 (a) the fix in ImportXHTML;
- D3 (a) docx4j's own unit gaps to the docx4j session as a finding;
- D4 (a) `em` and `%` in `calc()` as docx4j takes them outside it;
- D5 (a) every length the importer hands docx4j;
- D6 (a) a `%` in `calc()` left out, except for `font-size`;
- D7 (a) phase 3's columns;
- D8 (a) 17.3.9.

Phases 1 to 3 done 2026-12-20 (Jason: "CR-010 phases 1 to 3"), committed in c990239: the suite passes
(248 tests), and each phase's converts changed only as §4 says. D6 (a) kept for 17.3.9 after a
second look; its `%` work goes in the release against docx4j 17.3.10 (§5, D6; §4, phase 4).
Phase 4 done 2026-12-20: 17.3.9, release commit 993ba77, on Central the same day. Proposed
2026-12-20. Jason, on the bump check (§2): "yes, bump to 1.2.9 as a CR; include The calc()
font-size fix - we need to decide whether it goes in docx4j or in ImportXHTML. Investigate
whether the table column widths change brings us closer to word or not." D1 was decided by that. Phase 0 done 2026-12-20 on the Word bridge
(Jason: "do it"; set cr010-r1, Word 16.0.20326.20440): every case as predicted, to 0.01in, and
5c fitted (H2) (§4; evidence round 4). The CR, its builder, the evidence and
`dev_docs/fidelity-oracles.md` were committed in 5c5b643. Word's re-save showed that it takes `w:tcW` as the cell
and rewrites `w:gridCol` with the spacing in, so phase 3 writes both that way (§2.6). Drafted by
Claude Opus 5.5 in the docx4j-ImportXHTML session, with each finding measured first (§2).
Scope:
- `openhtmltopdf-core` and `-pdfbox` from 1.1.103 to 1.2.9;
- the lengths 1.2 parses and docx4j's properties don't read: `calc()`, `min()`, `max()`,
  `clamp()`, and the `ch`, `vw`, `vh`, `vmin` and `vmax` units;
- the width ImportXHTML writes for a column of a table in the separate-borders model;
- tests in core-tests, and the CHANGELOG.

Not in scope:
- the pptx path, whose `XHTMLtoPPTX` has its own copy of the length conversion;
- docx4j's own unit gaps (§2.4), which are D3's question for docx4j;
- `text-indent`, which no version writes;
- the 115-twip `w:tblInd` the importer gives a table with a left border (§2.6).

Branch: `VERSION_17_3_9`. Phases (§4):
0. a Word check;
1. the bump;
2. the lengths;
3. the columns;
4. the release.

## 1. Background

ImportXHTML has pinned openhtmltopdf 1.1.103 since 17.3.5. CR-006 D6 takes a newer release "only
for a reason, such as a fix", with phase 0's comparison rerun on it. Since then, 36 releases
have come out, 1.1.104 (28 October) to 1.2.9 (18 December), one for each merge upstream. Users
override the pin: #120's reporter ran 17.3.5 on 1.1.107 and 1.2.0. The NullPointerException
they found (38d9a5a), and 1.2.0's colspan change (010a028), are fixed already, and both are in
17.3.8.

1.2.0 is a single upstream PR (openhtmltopdf #310), a "CSS catch-up". It adds:
- `calc()`, `min()`, `max()` and `clamp()`;
- the `ch` and viewport units;
- `#rrggbbaa` colours;
- `:is()`, `:where()`, `:has()` and `~`;
- logical properties;
- `color-mix()`;
- `<style>` and `<link>` in the body.

Most of the other releases are PDF-only: PDF/UA tagging, PDF/A, footnotes and pagination.

## 2. Measured (2026-12-20)

Against `VERSION_17_3_9` at ee86ca3 (docx4j 17.3.9-SNAPSHOT), with the openhtmltopdf jars swapped
on core-tests' classpath. Probes and outputs:
- the bump: `~/claude-scratch-archive/docx4j-ImportXHTML/ohtp-1.2.9-bump-2026-12-20/`;
- the length probes, the prototype and the grid probe: in the same folder (§2.4 to §2.6).

### 2.1 The packaging

1.2.9's poms declare the same dependencies as 1.1.103's: PDFBox and xmpbox 3.0.8, and graphics2d
3.0.1. The licence is the same, LGPL 2.1 or later, so `legals/NOTICE` is unchanged. The classes
are still Java 8 bytecode. Neither jar has a `module-info`, so the automatic module names come
from the file names, unchanged: `openhtmltopdf.core` and `openhtmltopdf.pdfbox`.

There's no security reason either way. Both versions use PDFBox 3.0.8, and the one CVE in these
release notes (freemarker) is in upstream's examples module.

### 2.2 The suite

JUnitCore over core-tests' 40 classes, with `-ea`, and every convert dumped by CR-006's hook:
230 tests pass on both versions. Of the 444 converts both versions make, 4 differ:
- `BreakWordTest.breakWordInATableCell` and both `TableCellMergeTest` merges: openhtmltopdf #301
  (1.1.123), the colspan past the grid's end that 010a028 handles;
- `TableSeparatorTest.notBetweenContentControls`: `w:sdt` ids only, which are random.

`PageBreakTest.cssFragmentationSpellings` converts on 1.2.9 only. It skips before 1.1.107.

### 2.3 New CSS

A probe of 22 cases of CSS that's new since 1.1.103. Neither version throws on any of them.

| Case | 1.1.103 | 1.2.9 |
|---|---|---|
| `<style>` in the body | its CSS written as a paragraph of text | applied; no text |
| `color: #ff000080` | black | `FF7F7F` (blended over white, as CR-006) |
| `p:is(.a, .b)`, `td:has(b)`, `p.a ~ p.c` | not applied | applied |
| `margin-inline-start: 36pt` | no indent | `w:ind` 720 |
| `border-inline-start` | none | `w:pBdr/w:left` |
| `color-mix(in srgb, red 50%, blue)` | black | `800080` |
| `text-decoration: underline wavy` | none | `w:u single` |
| `white-space: break-spaces` | spaces collapsed | kept |
| `calc()` table and cell widths | ignored | laid out |
| fixed-width tables with border-spacing | columns as §2.6 | narrower by n+1 border-spacings in all (§2.6) |
| `font-size`, margins and the like in `calc()`, `ch` or `vw` | dropped by the parser | lost, with docx4j ERRORs (§2.4) |

These come out the same on both versions:
- `var()` works on both, and an `@layer` rule loses to an unlayered one on both;
- gradients, `opacity`, `text-shadow` and a string `list-style-type` are not written by either;
- `width: fit-content`, and right-to-left tables and lists, come out the same.

### 2.4 Lengths docx4j can't read

The importer hands each length to a docx4j property (`FontSize`, `Indent`, `SpaceBefore`,
`SpaceAfter`, `LineSpacing`, `Spacing`) as a W3C DOM `CSSPrimitiveValue`, through
`DomCssValueAdaptor`. There are seven such places:
- `getCascadedProperties`;
- `getBBIndentContrib`, for `padding-left` and `margin-left`;
- `ListHelper`, in four places, for the same two properties.

The W3C unit codes stop at 25. 1.2 gives its new units its own codes:
- 27 `CSS_CH`;
- 28 to 31 `CSS_VW`, `CSS_VH`, `CSS_VMIN` and `CSS_VMAX`;
- 32 `CSS_CALC`.

A `calc()` length has no number at all: `LengthValue.asFloat()` returns NaN. On 1.1.103, the
parser dropped these declarations, so the cascade fell back to the next value. On 1.2.9 they reach
docx4j, which logs ERROR "No support for unit 32" (or "TODO FontSize Handle units: 32") and
writes nothing.

`font-size`, with the docx's medium at 11pt (`w:sz` in half-points; "nested" means inside a
`font-size: 20pt` div):

| Value | 1.1.103 alone / nested | 1.2.9 | Prototype (§2.5) |
|---|---|---|---|
| `calc(10pt + 4pt)` | 22 / 40 | none / none | 28 / 28 |
| `calc(1em + 2pt)` | 22 / 40 | none | 26 / 26 |
| `calc(150% - 2pt)` | 22 / 40 | none | 29 / 29 |
| `3vw` | 22 / 40 | none | 28 / 28 |
| `2ch` | 22 / 40 | none | 24 / 40 |
| `clamp(10pt, 2vw, 20pt)` | 22 / 40 | none | 20 / 20 |
| `min(30pt, 2em)` | 22 / 40 | none | 44 / 44 |

On 1.1.103, the value was never the one written in `calc()`: it was the parent's (20pt nested)
or medium. On 1.2.9, with no `w:sz`, the text takes its paragraph style's size: 11pt even
inside the 20pt div.

Other properties (1.1.103 / 1.2.9 / prototype):
- `margin-left`:
  - `calc(0.5in + 18pt)`: `w:ind` 0 / 0 with an ERROR / 1080;
  - `4ch`: 0 / 0 / 480;
  - `10vw`: 0 / 0 / 927;
  - `calc(10% + 1pt)`: 0 / 0 / 0, left out (D6).
- `margin-top: calc(6pt + 6pt)`: `w:spacing/@w:before` 269 (the default stylesheet's 1em) / 0 /
  240.
- `margin-bottom: 2vh`: `@w:after` 269 / 0 / 308.
- `line-height: calc(12pt + 6pt)`: none / none / `w:line` 360.
- `letter-spacing: calc(1pt + 1pt)`: none / none / `w:spacing` 40.
- A cell's `padding-left` and a table's `margin-left` in `calc()`: 1.1.103 drops them, while
  1.2.9 is right without the prototype (`w:tcMar` 240, `w:tblInd` 720). The importer reads both
  from the layout, not through docx4j.

**Where the fix can go (D2).** docx4j's properties see a unit code and a number:
- For codes 27 to 32 they would have to take openhtmltopdf's private numbering into the W3C
  interface.
- Evaluating them needs what only the layout has: the parent's font (`em`, and `ch`'s glyph
  width), the font's metrics (`ch`), the viewport (`vw`), and for `calc()`, the expression, which
  openhtmltopdf keeps as a `CalcExpression`.

The importer has all of these. It holds the `CalculatedStyle` and the `LayoutContext`, and 1.2's
`LengthValue.getCalc()` and `LengthValue.calcFloatProportionalValue` are public.

**The viewport.** openhtmltopdf's PDF renderer sets 1.2's `StyleReference.setViewport`;
`DocxRenderer` doesn't. So on 1.2.9 every viewport unit is 0 in the importer's layout: a
`width: 50vw` table is laid out 0 wide.

**docx4j's own gaps, on both versions (D3).**
- `FontSize` reads only identifiers and `px`, `em`, `ex` and `pt`. A font size in `%`, `in`,
  `cm`, `mm`, `pc` or `rem` gets no `w:sz`, with an ERROR.
- `LineSpacing` doesn't read `pt` or `px`.
- `Indent`, `SpaceBefore` and the like take `em` as 16px, while `FontSize` takes it as the
  docx's medium.

These need no layout, so they're docx4j's to fix. They don't block this CR.

### 2.5 The prototype

In a scratch copy, not in the tree:
- **`CssLengths`,** a new package-private class, resolves a 1.2 length to points:
  - It evaluates `calc()` with a resolver for each of its terms.
  - Absolute units convert exactly.
  - `em`, `ex`, `rem` and `%` are taken as docx4j takes them outside `calc()` (D4). For
    `font-size`, that's the docx's medium, `FontSize.mediumHalfPts`. For the other properties,
    1em is 16px.
  - `ch` and the viewport units are left to openhtmltopdf's `calcFloatProportionalValue`.
  - A `%` inside `calc()` for a property other than `font-size` gives null, so it's left out
    (D6).
  - `line-height` is given in inches, because docx4j's `LineSpacing` doesn't read points.
- **`XHTMLImporterImpl.lengthForDocx4j`.** All seven sites call it. It hands any other length on
  as before.
- **`DocxRenderer.layout`** sets the viewport to the layout's extents: CR-009's width, and the
  height of openhtmltopdf's first page. A `NoSuchMethodError` there is caught.
- **It still runs on 1.1.x.** `CssLengths` is loaded only for codes 27 to 32, and the unit
  constants are compile-time constants, so a 1.1.x openhtmltopdf never loads anything of 1.2's.

Results:
- **On 1.2.9:** the suite passes (230 tests). Its 445 converts are identical to plain 1.2.9's,
  apart from the random `w:sdt` ids. The new units log no ERRORs. The probes give §2.4's
  prototype column.
- **On 1.1.103,** compiled against 1.2.9: the length probe and the CSS probe are identical to
  HEAD's.

### 2.6 Columns in the separate-borders model

**openhtmltopdf.** A table's column positions step by each column's cell (its border box) plus
one `border-spacing` (`TableBox`, on both versions: `pos += calcWidth[i] + hspacing`).
`TableHelper` writes each step as the column's `w:gridCol` and its cells' `w:tcW`.

**Word.** CR-008's round 1 has Word's gaps: twice `w:tblCellSpacing` between cells, and between
a cell and the table's border. `TableHelper` halves the CSS's `border-spacing` into
`w:tblCellSpacing` for that reason. Round 1's PDF, measured again for this CR (6b: `w:gridCol`
579 = 28.95pt, `w:tblCellSpacing` 100, two columns), shows how wide Word draws a cell:
- Word draws each cell as wide as its `w:tcW`, which there equals its `w:gridCol`: 28.8pt
  between its borders.
- It adds the gaps outside the cells: 9.7pt and 10.1pt.
- The table is 88.8pt.

So in Word, a table with n columns and spacing s is Σ `w:tcW` + (n+1)·s + its borders. As
written by the importer, Σ `w:tcW` = Σ `w:gridCol`. Phase 0 confirms this and refines it (below).

What's written and what Word should draw (n columns, spacing s, a CSS width W):

| | `w:gridCol` sum | Word's table |
|---|---|---|
| CSS | (cells) | W |
| 1.1.103, a set width | W less the table's borders, then + n·s | W + (2n+1)·s |
| 1.2.9, a set width (1.1.124 keeps the spacing inside W) | W − (n+1)·s, less borders, + n·s | W + n·s |
| 1.2.9, each column less one s (phase 3) | the cells | W |

1.1.124's change only reaches a table with a set width in a length. `width: 100%` and auto-width
tables come out the same on both versions. For a `width: 5in` table with three columns and
`border-spacing: 10pt`, Word draws:
- 5.97in from 1.1.103;
- 5.42in from 1.2.9;
- 5.00in with phase 3.

**So 1.2.9 brings Word closer, but not all the way.** The rest, one border-spacing per column, is
ImportXHTML's own. It writes the column's step, not its cell. It does so on every version and in
every table in the separate-borders model. That includes openhtmltopdf's default
`border-spacing: 2px` (`w:tblCellSpacing` 15), where each column is 30 twips (1.5pt) too wide.
That default comes with every table that isn't `border-collapse: collapse`. In the suite, 168 of
the 445 converts have such a table.

Phase 0 checks this in Word, and also asks for Word's own HTML import of the same tables.

**Phase 0's result (2026-12-20, §4).** Word drew every case as predicted, to 0.01in. A 5in table
is 5.97in from 1.1.103, 5.41in from 1.2.9, and 4.99in with each column less one border-spacing.
Word's own import of the same HTML draws it 5.02in.

Word's re-save refines the model:
- Word takes `w:tcW` as the cell's width.
- It rewrites `w:gridCol` from the `w:tcW`s. The grid's lines run through the middle of each
  gap between cells, and the first and last columns take the gaps at the table's edges.
  - A middle column is its cell plus one border-spacing.
  - The first and last are their cell plus one and a half.
  - So the grid spans the whole table: 1a's 2531, 2708, 2532 became 2831, 2908, 2832.
- The importer's `w:gridCol` = `w:tcW` hid this in CR-008's round 1.

So phase 3 writes:
- each `w:tcW` as the cell, which is the column's step less one border-spacing;
- each `w:gridCol` as Word rewrites it, which is the step, plus half a border-spacing on the first
  and on the last column.

Word's own import differs from ImportXHTML in three ways, none of them in scope:
- It doesn't read CSS `border-spacing`: every table gets `w:tblCellSpacing` 15, the HTML default
  of 2px.
- It writes the CSS width as `w:tblW` (7200 dxa, or 5000 pct for 100%), with every `w:tcW` auto.
- It writes no `w:tblInd`, so its tables start at the margin.

**Also seen, not in scope.** Round 1's PDF puts a table's left border 5.8pt right of the margin.
The importer gives a table with a left border `w:tblInd` 115 "to align the left edge of table
with text". That's an older Word's rule: with `compatibilityMode` 15, as docx4j's packages
have, Word 365 draws the border at `w:tblInd`. CSS puts it at the margin.

## 3. The change

- **The pins:** `openhtmltopdf-core` and `-pdfbox` at 1.2.9 (D1).
- **The lengths (D2 to D6):** §2.5's prototype, with tests.
- **The columns (D7):** in the separate-borders model:
  - each `w:tcW` is the cell, the column's step less one border-spacing;
  - each `w:gridCol` is as Word rewrites it, the step plus half a border-spacing on the first and
    last columns (§2.6, phase 0).

  `w:tblCellSpacing` is unchanged.

## 4. Phases

### Phase 0: a Word check

Builder `BorderSpacingProbeBuilder` (core-tests; committed in 5c5b643, deleted with phase 3),
run on 1.2.9. On the share:
`__tmp/xhtml-cr010/round1/`. SHA-256:
- `cr010-border-spacing-r1.docx`: `6805fcc4011486ce22b56f74ef81988040d1a7302d1073e06d9b6fef167fda73`;
- `.html`: `627c69481dfe3e47dcd726f3c493fb80276d242b4f19594ae649121fc26197e4`;
- `README.txt`: `29ae020228d4c4c6c2f951f7af1697c67325aaaf237f6000258f1b2b2b2c098a`.

The docx is A4 portrait (a 6.27in line), with `compatibilityMode` 15. Each case is a three-column
table of cells a, b and c:
- "a" has 1.1.103's widths;
- "b" is 1.2.9's;
- "c" is "b" with each column less one border-spacing.

Predictions (widths from border to border, outside edges, borders about 0.02in):

| Case | Written (`w:gridCol` sum, `w:tblCellSpacing`) | Word |
|---|---|---|
| R: `width: 5in`, collapsed (a ruler) | 7185, 0 | 5.00in |
| 1a: `width: 5in`, `border-spacing: 10pt` | 7771, 100 | 5.97in |
| 1b | 6970, 100 | 5.42in |
| 1c | 6370, 100 | 5.00in, as R; 10pt between cells and at the edges |
| 2a: `width: 5in`, `border="1"` (2px) | 7260, 15 | 5.15in |
| 2b | 7140, 15 | 5.06in |
| 2c | 7050, 15 | 5.00in; 1.5pt between cells |
| 3b: auto width, 10pt (also 1.1.103's) | 2656, 100 | 2.42in |
| 3c | 2056, 100 | 2.00in, openhtmltopdf's own width; each cell's text on one line |
| 4b: as 1, a `colspan="2"` cell | 6970, 100 | 5.42in |
| 4c | 6370, 100 | 5.00in; "ab" spans columns a and b and the 10pt between them |
| 5b: `width: 100%`, 10pt (also 1.1.103's) | 8797, 100 | wider than the line, so fitted: ends at the right margin |
| 5c | 8197, 100 | 6.27in from 0.08in in, so 0.08in past the margin (H1), or fitted as 5b (H2) |

Every table but R starts 0.08in right of the margin (`w:tblInd` 115, §2.6).

The same tables are in `cr010-border-spacing-r1.html`, for Word's own HTML import, with no
prediction. Asked back:
- Word's build;
- the docx saved as PDF;
- the HTML saved as PDF and as a docx.

They'll be measured at 720 dpi and recorded in `word-check/evidence/word-open-results.md`.

**Done 2026-12-20, every case as predicted** (evidence, round 4).
- **How it ran:** on the Word bridge instead of by hand (Jason: "do it"), as set cr010-r1, with
  Word 16.0.20326.20440. Both opens, the docx and the html, were silent.
- **Measured** at 720 dpi:
  - R: 5.00in.
  - 1a, 1b, 1c: 5.97in, 5.41in, 4.99in, with 10pt gaps.
  - 2a, 2b, 2c: 5.14in, 5.06in, 4.99in, with 1.2 to 1.7pt gaps.
  - 3b, 3c: 2.41in and 2.00in, each cell on one line.
  - 4b, 4c: 5.41in and 4.99in, "ab" spanning a, b and the gap between them.
  - 5b: fitted, ending at the right margin.
  - 5c: fitted as 5b (H2).
  - Every table but R starts 0.08in in.
- **Word's re-save** keeps `w:tcW` and rewrites `w:gridCol` (§2.6).
- **Word's own HTML import** draws the 5in tables 4.99 to 5.02in, and the 100% table margin to
  margin, all from the margin. It drops `border-spacing: 10pt` for 2px (§2.6).

### Phase 1: the bump

- **The pins.** `-core`'s pom moves `openhtmltopdf-core` and `-pdfbox` to 1.2.9.
- **Tests.**
  - A `<style>` in the body is applied and isn't written as text.
  - `#rrggbbaa` is blended, as `rgba()` is (CR-006).
  - `PageBreakTest.cssFragmentationSpellings` now runs instead of skipping.
- **The suite's converts** are compared with 1.1.103's, as §2.2 did.
- **The CHANGELOG** names 1.2.9 and why: the bug with `<style>` in the body, the newer CSS, and
  the columns of a fixed-width table with border-spacing narrowing (§2.6).

**Done 2026-12-20.**
- **The suite** passes, 234 tests with phase 1's. Its converts against ee86ca3's on 1.1.103 differ
  in the same 4 as §2.2, and `PageBreakTest.cssFragmentationSpellings` now converts. Against
  §2.2's 1.2.9 run, only the `w:sdt` ids differ.
- **Tests:**
  - `StyleInBodyTest`, new: a `<style>` in the body is applied, also to the content before it,
    and in a div, a cell, a list item and a span, and none of its CSS is written as text.
  - `ColorAlphaTest.hexWithAlpha`: `#rrggbbaa` and `#rgba` in text, shading, a cell and a
    border, blended as `rgba()` is, and none where the alpha is 0.
  - All 4 fail on 1.1.103.

### Phase 2: the lengths

§2.5's prototype, as D2 to D6 decide. Tests:
- `font-size` in `calc()`, `clamp()`, `vw` and `ch`, alone and nested;
- `margin-left`, `margin-top` and `margin-bottom`, `line-height` and `letter-spacing` in them;
- a `%` inside `calc()` for a margin, left out;
- a list item's indent, which goes through `ListHelper`.

The `DocxRenderer` viewport goes in this phase too.

**Done 2026-12-20.** As §2.5, with `CssLengths` in core (package-private), and
`XHTMLImporterImpl.lengthForDocx4j` at the seven sites.
- **The length probe** gives the prototype's output exactly. The only ERRORs left are docx4j's
  own `FontSize` gaps (D3). On 1.1.103, the length probe and the CSS probe give HEAD's output
  exactly.
- **The suite's converts** are phase 1's, but for the random `w:sdt` ids.
- **Tests:** `CalcLengthsTest`, new, 8 tests. Each states a length in `calc()` or a 1.2 unit
  against the plain length it equals (D4). With `setTextWidth` at 5in and no body margin, `vw`
  is exact. It covers `font-size` alone and nested, the paragraph's properties, indents through
  `getBBIndentContrib` and `ListHelper`, D6, and tables. All 8 fail without phase 2.
- **D6, seen in the tests.** A `%` in `calc()` is left out, so the paragraph takes its style's
  value. For `margin-top` on a `p`, that means no `w:before`, where 1.1.103's parser dropped the
  declaration and the default stylesheet's 1em (269) applied. Only a re-cascade could give that
  back.

### Phase 3: the columns

As D7 decides. In `TableHelper`, for a separate-borders table:
- **`w:tcW`** is the column's step less one border-spacing, the cell, and never less than 0. That
  floor matters at `border-spacing: 32767`'s clamp (CR-007). A spanned cell's `w:tcW` stays
  auto, as now.
- **`w:gridCol`** is the step, with half a border-spacing more on the first and on the last
  column: what Word's re-save writes for those `w:tcW`s (§2.6). A one-column table's column gets
  a whole border-spacing more.

**Done 2026-12-20.** `TableHelper.borderSpacing` gives the spacing, 0 when collapsed:
- the first column gets half of it, rounded as `w:tblCellSpacing` is;
- the last gets the rest, so the grid adds up to the whole table.

Results:
- **The converts.** Of the 557 converts that both phase 2 and phase 3 make (with the tests
  below), 171 change, all in widths only:
  - every `w:tcW` in dxa narrows by one border-spacing: 308 cells by 30, others by 60, 200, 240
    or 360;
  - every edge `w:gridCol` widens by half a spacing (15), and no middle one changes;
  - a one-column table's column widens by a whole one.
  - The 15 spanned cells' `w:tcW` stay auto.
  - At `border-spacing: 4000pt`, the cell's `w:tcW` is its own 150 twips, where it was the step
    clamped to 32767.
- **Tests:**
  - `WordRangeTest.tableWidths` states the cell's 120120, which was 120150.
  - `BorderSpacingTest`, new, 6 tests: phase 0's case 1 gives `w:tcW` 2070, 2229, 2071 and Word's
    re-save grid 2370, 2429, 2371, which adds up to 5in as Word draws it. It also covers the
    default 2px, auto and 100% widths, one column, a colspan, and collapsed borders, unchanged.
    5 of the 6 fail on phase 2's `TableHelper`.
  - `BorderSpacingProbeBuilder` (phase 0) is deleted (Jason, 2026-12-20). It couldn't build
    round 1 from phase 3's grid, and the round's files are on the share with their SHA-256. It
    stays in 5c5b643.

About 168 of the suite's converts change: each `w:tcW` narrows by 30 twips, and the two edge
`w:gridCol`s widen by 15. The tests that state those widths change.

### Phase 4: the release

17.3.9 (D8). docx4j 17.3.9 is on Maven Central (17 December, tag `docx4j-17.3.9`), with
CR-085 (ba539932e), which ee86ca3 needs. So the pom's `version.docx4j` can go from
17.3.9-SNAPSHOT to 17.3.9 with the release commit.

**Released 2026-12-20** as 17.3.9, with docx4j CR-085's two fixes (ee86ca3), the separator
between touching tables (0c0494a) and the logging change (35d9802).
- **The release commit** is 993ba77 ("prepare for 17.3.9 release"), against docx4j 17.3.9, tagged
  `docx4j-ImportXHTML-17.3.9`. Its CHANGELOG heading names openhtmltopdf 1.2.9. Before it,
  `clean verify` passed on Java 21, 25, 26 and 27: 248 tests, and BundleIT's 3, with no failures
  (`~/claude-scratch-archive/docx4j-ImportXHTML/release-17.3.9-2026-12-20/`).
- **On Central:** docx4j-ImportXHTML-core and docx4j-ImportXHTML-bundle 17.3.9. Each has its
  sources, javadoc and CycloneDX files, and is signed with Jason's key (4F12076D...AFA87A3B).
  Checked the same day:
  - -core's sources jar is 993ba77's `src/main/java`, file for file. Its classes are Java 11
    bytecode.
  - -core's pom names openhtmltopdf 1.2.9, docx4j 17.3.9, slf4j-api 2.0.20, mime4j 0.8.15 and
    PDFBox 3.0.8. It names 31 dependencies, as 17.3.8's did, and not jsoup.
  - The bundle holds openhtmltopdf 1.2.9, graphics2d 3.0.1, pdfbox and xmpbox 3.0.8, mime4j
    0.8.15 and jsoup 1.23.2. Its pom's one dependency is docx4j-bundle 17.3.9.
- **Next:** `VERSION_17_3_10`, from bed2c26 ("prepare for next dev iteration": 17.3.10-SNAPSHOT,
  on docx4j 17.3.10-SNAPSHOT).

**Then a release against docx4j 17.3.10** (Jason, 2026-12-20: "we will make a release suitable
for 17.3.9, then a subsequent release against docx4j 17.3.10"). It takes docx4j CR-102's hand-off
(D3), which isn't this CR's:
- `CssLengths` takes `rem` outside `font-size` as the document's default size, as docx4j's classes
  will (CR-102's D5 (b)), so a length still comes out the same inside `calc()` and outside (D4).
  `em` stays 12pt: Word's own HTML import takes `em` outside `font-size` as a fixed 12pt whatever the
  text's size, and CR-102's D3 is now (b), docx4j's 12pt kept.
- A `line-height` in `calc()` made only of `%` and numbers is passed as a `%`, a multiple. Under
  CR-102, as Word's import has it, a `line-height` in `em`, `ex`, `rem` or an absolute unit is a
  length with `w:lineRule` atLeast, and only `%` and a unitless number stay multiples. This CR
  passes a `line-height` in `calc()` in inches, so one with any of those units in it is already
  right on docx4j 17.3.10 (`calc(1.5em)`: 360 atLeast, as a plain `1.5em`). One of numbers alone
  already goes as a number (`calc(1.5 * 1)`: 360 auto). But one with a `%` in it is left out (D6):
  `calc(150%)` writes nothing, where a plain `150%` is 360 auto.
- `PPrCleanser` compares `w:lineRule` as well as `w:line`. It drops a paragraph's `w:line` where the
  style's is the same number, whatever either rule, so a direct "360 atLeast" over a style's "360
  auto" would be lost (docx4j-76). Today the importer writes no rule, so only a style whose own
  rule isn't auto, as a template's may be, shows it.
- `CssLengths` may share docx4j's new public `CssLength` (its units, `EM_TWIPS`, `CSS_REMS` and
  `defaultHalfPoints()`), and pass a `line-height` in pt, which `LineSpacing` now reads.
- New tests for what CR-102 changes in the output. No existing test fails: built against docx4j
  17.3.10-SNAPSHOT (28b5a4e91) on 2026-12-21, all 248 still pass. They check `w:line` but not
  `w:lineRule`, and none uses a unit that docx4j 17.3.9 didn't read. What moved (probe in
  `~/claude-scratch-archive/docx4j-ImportXHTML/cr102-handoff-2026-12-21/`):
  - a `line-height` in `em`, `ex`, `in`, `mm` or `pt` gets `w:lineRule` atLeast, and `pt` is
    written for the first time. A `%` or a unitless number gets `auto`;
  - a margin in `pc` or `rem` has a value where it was 0 (`3pc` 720, `2rem` 440), and `cm` is
    exact (`2cm` 1134, was 1135);
  - a `font-size` in `%`, `in`, `cm` or `rem` is written where nothing was (`150%` 33 half-points,
    `2rem` 44), and `px` rounds to the half-point (`13px` 20, was 19);
  - a margin in a unit docx4j doesn't read writes nothing, not 0 (CR-102's D6).

docx4j's side is built: 688e30bd2 on docx4j VERSION_17_3_10 (CR-102 §5 and §11).

Also in that release (Jason, 2026-12-20: "the docx4j.DPI leftover should go on the 17.3.10 list"),
from issue #68: an image's size goes through `docx4j.DPI` (`dotsToTwip`, since 89a2b0c), so where
docx4j.properties sets it to other than 96, an image sized in `mm`, `cm` or `in` is scaled too (at
72, 100mm is 133mm; at 120, 80mm). `px` sizes keep following `docx4j.DPI`, as 89a2b0c meant;
absolute units convert exactly, as table widths have since CR-008. Probe:
`~/claude-scratch-archive/docx4j-ImportXHTML/issue68-2026-12-20/`.

What Word's import does, and CR-102's decisions after its phase 0, are in docx4j's CR-102 §10 and §5
(92dc2af7f; Jason, in the docx4j session: "re-opened decisions as now recommended").

It takes D6's `%` too, with the box (D6): a `%` margin or padding, in `calc()` or not, of the
containing block's width; a `%` in a `line-height` in `calc()`, as a multiple.

## 5. Decisions (for Jason; each with a recommendation)

Decided 2026-12-20 (Jason: "CR-010 decisions as recommended").

- **D1. The version.** 1.2.9.

  **Decided 2026-12-20 (Jason): "bump to 1.2.9".**
- **D2. Where the fix for the 1.2 lengths goes.**
  - (a) ImportXHTML, which resolves them to an absolute length before docx4j sees them (§2.5).
  - (b) docx4j, whose properties would learn openhtmltopdf's codes 27 to 32.

  **Recommended: (a).** Only the layout knows the parent's font, the font's metrics and the
  viewport, and only openhtmltopdf has the `calc()` expression. docx4j's properties take W3C
  values, which have no codes for these units. docx4j would need no change and no release for
  (a).

  **Decided 2026-12-20 (Jason): (a).**
- **D3. docx4j's own gaps** (§2.4: `FontSize` in `%`, `in`, `cm`, `mm`, `pc` and `rem`;
  `LineSpacing` in `pt` and `px`).
  - (a) Send them to the docx4j session as a finding, for a docx4j CR of its own.
  - (b) Leave them.

  **Recommended: (a).** They lose a font size on every version, and they need nothing from the
  layout. They don't block this CR. Under (a), this session sends the finding at Jason's word.

  **Decided 2026-12-20 (Jason): (a).** Sent the same day. docx4j accepted it as its CR-102
  (623e3c3df, for docx4j 17.3.10); ImportXHTML's part follows in the release after this one
  (phase 4).
- **D4. `em`, `ex`, `rem` and `%` inside `calc()`.**
  - (a) As docx4j takes them outside `calc()`. For `font-size`, the docx's medium, so
    `calc(1.5em)` is `1.5em`, and `calc(1em + 2pt)` is 13pt on an 11pt docx. For the other
    properties, 1em is 16px.
  - (b) As openhtmltopdf computes them: CSS's parent-relative sizes, from its own medium of 12pt
    (16px).

  **Recommended: (a).** A length in `calc()` comes out as the same length outside it does.
  Under (b), `calc(1em)` would be 12pt where `1em` is 11pt. That (a) ignores the parent, as
  docx4j's `em` does, is docx4j's own TODO, not this CR's.

  **Decided 2026-12-20 (Jason): (a).**
- **D5. Which properties.**
  - (a) Every length the importer hands docx4j: `font-size`, `margin-*`, `padding-left`,
    `line-height` and `letter-spacing`, at all seven sites.
  - (b) `font-size` only.

  **Recommended: (a).** It's the same code at each site and the same regression. Under (b), a
  margin in `calc()` still logs an ERROR and is lost.

  **Decided 2026-12-20 (Jason): (a).**
- **D6. A `%` inside `calc()` for a property other than `font-size`.** Its base is the
  containing block's width, which the importer doesn't pass to these sites.
  - (a) Leave it out, as 1.1.103's parser did.
  - (b) Resolve it against the containing block, passing the box to every site.

  **Recommended: (a).** It's rare, and (b) means changing the importer's signatures for it.

  **Decided 2026-12-20 (Jason): (a).**

  **Looked at again after phase 2, and (a) kept for 17.3.9 (Jason, 2026-12-20: "D6 as now
  recommended").** Phase 2's tests showed (a) doesn't give 1.1.103's output. 1.1.103's parser
  dropped the declaration, so the next rule in the cascade applied: for a `p`'s `margin-top`, the
  default stylesheet's 1em (269). Leaving the value out gives the paragraph style's instead. Neither
  is CSS's value. What was found:
  - Every site has the layout box, and `Box.getContainingBlockWidth()` is the base of a `%` margin
    or padding. So (b) is cheap: a `getCascadedProperties` that takes the box, beside the public one.
    A prototype gives CSS's value (740 twips for `margin-top: calc(10% + 1pt)` at 5in, 452 in a 3in
    cell) and changes no other convert in the suite.
  - A plain `%` margin or padding is wrong on every version: docx4j's `SpaceBefore` and `Indent`
    don't read `%`, so they write 0 and log "No support for unit 2". The prototype can resolve it
    too (720 for `10%`).
  - A `%` in `line-height` is of the font size, not the containing block. Taken as a multiple of
    1em, as D4 takes `em`, `calc(150%)` gives 360, as a plain `150%` does.

  Both, with `line-height`, go in the release against docx4j 17.3.10 (phase 4), with docx4j
  CR-102's hand-off: they change the same code and tests, and CR-102's D6 changes what a plain `%`
  gives (nothing, instead of 0). The prototype is in the archive
  (`ohtp-1.2.9-bump-2026-12-20/phases-1-3/d6/`).
- **D7. The columns, after phase 0.**
  - (a) Phase 3: each column less one border-spacing, if Word draws phase 0 as predicted.
  - (b) Leave them, and say in the CHANGELOG that 1.2.9 narrows fixed-width tables.

  **Recommended: (a).** Phase 0 shows Word drawing it at the CSS's width: 4.99in for 5in, where
  1.2.9 as it is gives 5.41in and 1.1.103 5.97in. Word's own import of the same HTML gives
  5.02in. Its `w:gridCol` follows Word's own re-save (§2.6). It changes about 168 of the suite's
  converts by 1.5pt a column, as in phase 0's case 2, where Word drew 4.99in.

  **Decided 2026-12-20 (Jason): (a).**
- **D8. The release.**
  - (a) 17.3.9, on docx4j 17.3.9.
  - (b) A later one.

  **Recommended: (a).** 17.3.9 is unreleased, and docx4j 17.3.9, which it needs, is out. The
  `<style>` fix and the lengths are worth having in it.

  **Decided 2026-12-20 (Jason): (a).**

## 6. Risks

- **Upstream moves quickly.** There's one release per merge, and 1.2.9 was two days old when
  measured. As CR-006 D6 has it, this CR ships the version it measured, and later ones only for a
  reason.
- **1.2.0 is large.** #310 added about fifteen features in one PR. The suite and §2.3's probe
  find no regression besides §2.4's. A document using CSS neither covers could still change.
- **Fixed-width tables change** under phase 1 (1.1.124), and under phase 3 every table in the
  separate-borders model does. Phase 0 covers both in Word.
- **`vh` is a guess.** The viewport's height is openhtmltopdf's first page (A4 less 0.5in), not
  the docx's text height, which `DocxRenderer` isn't given (CR-009 gave it only the width).
- **Older openhtmltopdf.** The code is built and tested on 1.2.9. It runs on 1.1.x by the guards
  in §2.5, checked by the probes. The suite isn't run there.
- **Word is checked in one build,** for the columns only. The lengths are written as ordinary
  `w:sz`, `w:ind` and `w:spacing` values, which Word already reads.

## 7. Sources

- openhtmltopdf releases 1.1.104 to 1.2.9: https://github.com/openhtmltopdf/openhtmltopdf/releases
- #310, the CSS catch-up (1.2.0): https://github.com/openhtmltopdf/openhtmltopdf/pull/310
- #304, border-spacing inside a table's width (1.1.124): https://github.com/openhtmltopdf/openhtmltopdf/pull/304
- 1.2.9's sources: `openhtmltopdf-core-1.2.9-sources.jar` on Maven Central (`CSSPrimitiveValue`,
  `CalcExpression`, `LengthValue`, `TableBox`, `StyleReference`).
- CR-006 (the pin and D6), CR-008 (round 1: `w:tblCellSpacing`), CR-009 (the layout's width).
