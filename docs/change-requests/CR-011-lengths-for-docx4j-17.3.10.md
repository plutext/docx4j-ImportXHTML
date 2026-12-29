# CR-011: lengths for docx4j 17.3.10: rem and % in calc(), % of the containing block, line rules kept, and image sizes

Status: ACCEPTED 2026-12-23 (Jason: "CR-011 decisions as recommended, except D7. Won't
ImportXHTML 17.3.10 require docx4j 17.3.10?", then "D7 (b)"): D1 to D6 (a); D7 (b), sharing
docx4j's `CssLength`, which also gives `px` in `calc()` docx4j's reading (§2.6). Committed in
ee3f0d4. Phase 1 done 2026-12-29 (Jason: "implement phase 1"; §4), committed in a5e7178. Phase 2 done the same day (§4), committed in 2ab10fd. D5 and D7 revised the same day (§5): a `px` is 1/96in, and `docx4j.DPI` sizes only an image with no size. Phase 3 done that way (§4), committed in c327f28, on docx4j's half, 3cb8ae96b. Phase 4 done the same day (§4), committed in 5270c1e. Phase 5, the release, waits on docx4j 17.3.10. Proposed 2026-12-23 (Jason: "let's do those next steps", of the 17.3.10 list in CR-010
§4, phase 4). Drafted by Claude Opus 5.5 in the docx4j-ImportXHTML session, with each finding
measured first (§2), and a prototype of all four changes run against the suite (§2.5).
Scope:
- docx4j CR-102's hand-off (docx4j/CR-102.2): `rem` outside `font-size`, and a `line-height` in
  `calc()` with a `%` in it, in `CssLengths`;
- CR-010's D6, looked at again after its phase 2: a `%` margin or padding, plain or in `calc()`,
  of the containing block's width;
- `PPrCleanser`: `w:line` compared and dropped with its `w:lineRule`;
- issue #68's leftover: an image with a size no longer scaled by `docx4j.DPI`, whatever its unit,
  nor a row's height (D5, as revised);
- tests for what docx4j CR-102 changes in the output;
- the release, 17.3.10, against docx4j 17.3.10, and the CHANGELOG.

Not in scope:
- `PPrCleanser`'s call condition, which means it runs for almost no paragraph (§2.3; D4);
- `text-indent`, which no version writes;
- the pptx path's own length conversion.

Branch: `VERSION_17_3_10` (bed2c26: 17.3.10-SNAPSHOT, on docx4j 17.3.10-SNAPSHOT). Phases (§4):
1. lengths: `rem`, `%` in `line-height`, `%` of the containing block;
2. `PPrCleanser`;
3. images;
4. tests for docx4j CR-102's output;
5. the release.

## 1. Background

ImportXHTML 17.3.9 (CR-010) resolves the lengths openhtmltopdf 1.2 reads and docx4j can't:
`calc()`, `min()`, `max()`, `clamp()`, and the `ch` and viewport units. It resolves them in
`CssLengths` as docx4j 17.3.9 reads each unit outside `calc()`, so a length comes out the same
in `calc()` as outside it (CR-010 D4).

docx4j CR-102 (done 2026-12-20, 688e30bd2; docx4j 17.3.10) changes how docx4j reads lengths
outside `calc()`:
- every absolute unit exactly;
- `em` a fixed 12pt and `ex` 6pt outside `font-size`, as Word's own HTML import takes them;
- `rem` the document's default size (FontSize's medium), in every property;
- a `line-height` in a length is written with `w:lineRule` atLeast, and `%` and a unitless number
  as multiples (`auto`);
- a unit it doesn't read writes nothing, not 0.

Its phase 2 handed ImportXHTML four things: `rem` in `CssLengths`; a `line-height` in `calc()`
of `%` and numbers alone, passed as a `%`; `PPrCleanser`'s `w:lineRule`; and tests for what moved.
Jason added two more on 2026-12-20: CR-010 D6's `%` work ("D6 as now recommended"), and the
`docx4j.DPI` leftover from issue #68 ("the docx4j.DPI leftover should go on the 17.3.10 list").

## 2. Measured (2026-12-23)

On `VERSION_17_3_10` at 158b6ea, against docx4j 17.3.10-SNAPSHOT installed from docx4j's
`VERSION_17_3_10` at 28b5a4e91, at a 5in text width with `body { margin: 0 }`. Probes in
`~/claude-scratch-archive/docx4j-ImportXHTML/cr011-lengths-2026-12-23/`.

The suite passes as it is: 248 tests, and BundleIT's 3. Its tests check `w:line` but not
`w:lineRule`, and none uses a unit docx4j 17.3.9 didn't read (CR-010 §4, phase 4).

### 2.1 rem and % in calc()

| CSS | plain | in `calc()` |
|---|---|---|
| `margin-left: 2rem` | 440 | 480 |
| `line-height: 1.5rem` | 330 atLeast | 360 atLeast |
| `line-height: 150%` | 360 auto | nothing (`calc(150%)`, `calc(100% * 1.5)`) |
| `line-height: 1.5` | 360 auto | 360 auto (`calc(1.5)`, `calc(3 / 2)`) |
| `line-height` with a length and a `%` | | nothing (`calc(100% + 6pt)`) |
| `margin-left: 2ex`, `font-size: 2rem` | 240, 44 | the same |

`CssLengths` takes `rem` as 1em, which is 12pt outside `font-size`; docx4j 17.3.10 takes it as the
default size, 11pt in a docx docx4j creates. A `%` in a `line-height` in `calc()` is left out, by
CR-010's D6 (a). A `calc()` of numbers alone already reaches docx4j as a number.

### 2.2 % of the containing block

A `%` margin or padding is of the containing block's width, in CSS. docx4j's `Indent` and
`SpaceBefore` don't read `%`, and `CssLengths` leaves one in `calc()` out (CR-010 D6 (a)). So:

| CSS | where | now | CSS's value |
|---|---|---|---|
| `margin-left: 10%` | `p` at 5in | 0 | 720 |
| `margin-left: calc(10% + 1pt)` | `p` at 5in | 0 | 740 |
| `margin-top: 10%` | `p` at 5in | nothing | 720 |
| `margin-bottom: 5%` | `p` at 5in | nothing | 360 |
| `padding-left: 10%` | `p`, or a `div` round one | 0 | 720 |
| `margin-left: 10%` | `ul` | 960, as with no margin | 1680 |
| `padding-left: 10%` | `ul` | 400 | 1080 |
| `margin-top: 10%` | `p` in a 3in cell | nothing | 432 |

"Nothing" is docx4j 17.3.10's: a margin it can't read writes nothing (CR-102 D6), so the
paragraph takes its style's. docx4j 17.3.9 wrote 0, with an ERROR.

Every site has the layout box, and `Box.getContainingBlockWidth()` is the base. CR-010's D6
prototype (`ohtp-1.2.9-bump-2026-12-20/phases-1-3/d6/`) showed it, and this CR's carries it
forward.

### 2.3 PPrCleanser

`PPrCleanser` drops direct formatting that a paragraph's style already gives. It compares
`w:line` with the style's, but not `w:lineRule`, and drops only `w:line`. So where they differ, the
rule is left alone or lost:

| style | CSS | now | after |
|---|---|---|---|
| 360 auto | `line-height: 18pt` | `w:lineRule` atLeast, no `w:line` | 360 atLeast |
| 360 atLeast | `line-height: 1.5` | `w:lineRule` auto, no `w:line` | 360 auto |
| 360 auto | `line-height: 1.5` | `w:lineRule` auto, no `w:line` | neither (the style's) |

Word takes `w:spacing`'s attributes one at a time, so a lone `w:lineRule` with the style's
`w:line` gives the right height. But where `w:before` and `w:after` match the style's too, the whole
`w:spacing` is dropped, and the rule with it: with a style of before 0, after 0 and 360 auto,
`line-height: 18pt` comes out 1.5 lines.

The cleanser runs far less often than its comment says. `addParagraphProperties` calls it where
`getCurrentParagraph(false)` has a `w:pStyle`, but the `w:pStyle` is on the new `pPr`, which isn't
on that paragraph yet. Of the cases probed, only the text before a nested block in a block with a
class reached it (`<div class="A">a<p>b</p></div>`, for "a"). A plain `<p class="A">` is never
cleansed. Fixing that would change `CLASS_PLUS_OTHER`'s output wherever a style is used: D4.

### 2.4 Images and docx4j.DPI

(D5 was revised on 2026-12-29: every row below with a size now comes out as at 96, and only "no
size" follows the setting.)

An image's size goes through `dotsToTwip`, by `docx4j.DPI` (89a2b0c), whatever its unit. (This
said that only the `px` sizes were meant to follow it. Not so: 89a2b0c's own `ImageAddTest` has
1in and 20pt follow it too. Found in phase 3, §4.) A 96 by 48 pixel image:

| HTML | `docx4j.DPI` 96 | 72 now | 72 after | 120 now | 120 after |
|---|---|---|---|---|---|
| no size | 1.00in | 1.33 | 1.33 | 0.80 | 0.80 |
| `width="192" height="96"` | 2.00 | 2.67 | 2.67 | 1.60 | 1.60 |
| `width: 192px` | 2.00 | 2.67 | 2.67 | 1.60 | 1.60 |
| `width: 2in` | 2.00 | 2.67 | 2.00 | 1.60 | 2.00 |
| `width: 100mm` | 3.94 | 5.25 | 3.94 | 3.15 | 3.94 |
| `width: 50%` (5in) | 2.50 | 3.33 | 2.50 | 2.00 | 2.50 |
| `width: 10em` | 1.67 | 2.22 | 1.67 | 1.33 | 1.67 |
| `max-width: 1in`, no size | 1.00 | 1.33 | 1.00 | 0.80 | 0.80 |

At 96 nothing changes. An image with no size has no layout size, so docx4j sizes it from its
pixels; `max-width` only caps that, and the cap was scaled too (1.33in at 72).

### 2.5 The prototype

All four changes, in a scratch copy of `CssLengths`, `XHTMLImporterImpl`, `ListHelper` and
`PPrCleanser` (`proto-src/` in the archive):
- every row of §2.1 to §2.4 gives its "after" or CSS value;
- the suite: 248 run, and 1 fails, `CalcLengthsTest.percentInCalcLeftOut`, which asserts CR-010's
  D6 (a). Of the 558 converts both runs make, 556 are identical, 1 differs in its random `w:sdt`
  ids only, and the other is that test's.

D7 (b)'s variant (`proto-b-src/`): `CssLengths` takes its units from docx4j's `CssLength`, and
passes a `line-height` in pt. It gives §2.6's `px` as docx4j does, and the suite's converts are
the first prototype's, apart from the random `w:sdt` ids.

### 2.6 px in calc() at a docx4j.DPI other than 96

(D7 was revised with D5: `px` is 1/96in in `calc()` and out, so all of these come out as at 96.)

docx4j 17.3.10's `CssLength` reads `px` by `docx4j.DPI` (`UnitsOfMeasurement.pxToTwipDouble`).
`CssLengths` takes it as 0.75pt, whatever the setting:

| CSS | `docx4j.DPI` 96 | 72, plain | 72, in `calc(… + 0pt)` now | after, D7 (b) |
|---|---|---|---|---|
| `margin-left: 96px` | 1440 | 1920 | 1440 | 1920 |
| `line-height: 24px` | 360 atLeast | 480 | 360 | 480 |
| `font-size: 16px` | 24 | 32 | 24 | 32 |

So at 72, a length in `px` comes out one size outside `calc()` and another in it, against
CR-010's D4.

## 3. The change

- **`CssLengths`** (D1 to D3, D7):
  - its units are docx4j's `CssLength`'s: the absolute units exactly, `px` as 1/96in; `em`
    12pt and `ex` 6pt outside `font-size`; and a `line-height` passed in pt;
  - `rem` is the docx's default size (`CssLength.defaultHalfPoints()`) in every property;
  - a `line-height` in `calc()` with a `%` and no length is passed as that `%`, which docx4j writes
    as a multiple. One with a length in it is a length, its `%` taken as of 1em (12pt), as an `em`
    is;
  - a `%` margin or padding, plain or in `calc()`, is of the containing block's width, where the
    caller gives it. A plain one is resolved in `lengthForDocx4j`, not in `CssLengths`, which
    needs openhtmltopdf 1.2 for it (§4, phase 1).
- **`XHTMLImporterImpl`** (D3): `getCascadedProperties` and `lengthForDocx4j` take the box, as
  overloads beside the existing ones. The block's paragraph properties and the indent sites pass
  it, in `XHTMLImporterImpl` and `ListHelper`.
- **`PPrCleanser`** (D4): drops `w:line` only where the style's is the same number under the same
  rule (no rule is auto), and its `w:lineRule` with it. It keeps a `w:spacing` that has only a rule.
- **Images and rows** (D5, as revised): a size in the HTML, in any unit, is the size laid out,
  which has 96 pixels to the inch. `docx4j.DPI` sizes only an image with no size, which docx4j does
  (`createImageInline`). A WARN, once, where the setting isn't 96 and an image or a row has a size.
- **docx4j's half** (D5, D7): `CssLength` reads a `px` as 1/96in, with a WARN of its own, which speaks
  of a `px` in text or a margin. The importer's speaks of an image or a row sized in any unit, which
  doesn't go through `CssLength`. The two halves are for the same release: either alone would have
  text and images disagree at a setting other than 96.

## 4. Phases

### Phase 1: lengths

D1 to D3. Tests in core-tests:
- `CalcLengthsTest.percentInCalcLeftOut` becomes `percentOfTheContainingBlock`: 720 and 740 at 5in,
  432 and 452 in a 3in cell;
- `rem` the same in `calc()` and outside, for margins, `font-size` and `line-height`;
- `calc(150%)` and `calc(100% * 1.5)` as `150%` (360 auto); `calc(100% + 6pt)` 360 atLeast;
- plain `%` margins and padding, in a `p`, a `div` and a list.

**Done 2026-12-29.** As §2.5's second prototype (`proto-b-src/`), its phase 1 part only, with
one change.
- **The change: openhtmltopdf 1.1.x.** The prototype sent a plain `%` margin to `CssLengths`,
  which calls 1.2's `LengthValue.getCalc()`, so on 1.1.103 `margin-left: 10%` threw a
  NoSuchMethodError, against CR-010's guard. `lengthForDocx4j` now resolves a plain `%` itself.
  On 1.1.103, the probe converts, a plain `%` has its CSS value, and nothing else differs from
  HEAD's output.
- **The probe** gives the prototype's output exactly on 1.2.9 (§2.1, §2.2). At `docx4j.DPI` 72,
  `px` comes out the same in `calc()` as outside it (§2.6); its test comes with phase 3's.
- **The suite** passes: 252 tests, and BundleIT's 3.
- **docx4j's branch since the measurements.** The runs above are on the snapshot §2 used
  (28b5a4e91's). On docx4j's `VERSION_17_3_10` at 6ba991b67, 251 of the 252 pass. docx4j CR-103
  (d517fc0d3) gave `createPackage()` Word 365's styles, whose default size is 12pt, not 11pt.
  `CalcLengthsTest` states its own default size, so it passes on both.
  `DocumentDefaultsTest.statedSize` fails there, with this phase or without: it takes
  `createPackage()`'s default to be 11pt. Fixed separately in ca378a7: it states its own, 13pt.
- **The suite's converts.** Of the tests that aren't new, only one convert differs from HEAD's,
  and only in its random `w:sdt` ids.
- **Tests:** `CalcLengthsTest` has `percentOfTheContainingBlock` in place of
  `percentInCalcLeftOut`, and four new tests: `percentIndents`, `rem`, `remOfAnotherDefaultSize`
  (a docx whose default is 14pt) and `lineHeightPercent`. All 5 fail without phase 1.

### Phase 2: PPrCleanser

D4. A test with a style of before 0, after 0 and 360 auto, and `line-height: 18pt`, in the case
§2.3 shows reaching the cleanser; and the reverse, with an atLeast style.

**Done 2026-12-29.** As the prototype (`proto-b-src/`'s `PPrCleanser`).
- **Also fixed: a NullPointerException.** The cleanser took the paragraph to have a `w:spacing`.
  With a CSS white list (`setCssWhiteList`) that has none of `margin-top`, `margin-bottom` and
  `line-height`, it has none, and converting `<div class="A">a<p>b</p></div>` threw. The
  prototype's null check fixes it.
- **Tests:** a new class, `PPrCleanserTest`, of 6. Five fail without this phase:
  `lengthOverMultiple`, `multipleOverLength`, `atLeastOverExact`, `noLoneRule` and `noSpacing`.
  The other, `sameAsTheStyle`, holds what must still be dropped.
- **The suite** passes: 258 tests, and BundleIT's 3. The 258 also pass on docx4j's
  `VERSION_17_3_10` at 16fcce99f, `DocumentDefaultsTest.statedSize` (phase 1) among them.
- **The suite's converts.** Outside the new class, only one differs from phase 1's, and only in
  its random `w:sdt` ids.

### Phase 3: images

D5. At `docx4j.DPI` 96 the sizes don't change, and `UnitsOfMeasurement.DPI` is read once per JVM.
So the test converts §2.4's cases in a JVM of its own, with a `docx4j.properties` setting 72. The
same JVM converts §2.6's `px` in `calc()` (D7).

**Revised 2026-12-29** with D5: a size in the HTML is exact in any unit, `px` included, and so is a
row's height.

**Built 2026-12-29.** docx4j's half is 3cb8ae96b (docx4j CR-102), of the same day.
- **Images:** `addImage` takes the size laid out through `layoutDotsToTwip`, as tables do, and
  `dotsToTwip` is gone.
- **Rows:** a row's height was scaled by the setting too, whatever its unit: at 72, a cell 96px wide
  and 1in high was 1in wide in a row of 1.33in. It goes through `layoutDotsToTwip` as well. At 96
  it can differ by a twip, where the exact height is half a twip (10.1px is 151.5): such a tie now
  rounds up, and could round down.
- **`px` in text, margins and `calc()`** is docx4j's to change: no code here.
- **Tests:** a new class, `DpiSettingTest`, converts in a JVM each for 72, 96 and 120: 13 images with
  a size, 4 without, and 9 lengths of text, rows and cells. It also counts the WARNs. On docx4j as it
  is (the installed snapshot, 28b5a4e91's), 72 and 120 fail, on the 6 lengths in `px` that docx4j
  converts. On 3cb8ae96b all pass.
- **ImageAddTest and ImageResizeTest** had sizes follow the setting, 1in and 20pt included, as
  89a2b0c wrote them. They now expect the same at any setting. The build runs them at 96, where
  they pass either way.
- **The suite:** 273 tests with phase 4's, all passing on 3cb8ae96b, built in a scratch clone; on the
  installed snapshot, which is older, all but the two. BundleIT's 3 pass on that snapshot.
- **At 96:** 4,785 combinations of width, height, limits, `display` and `box-sizing` give an image
  the size they did, byte for byte, on openhtmltopdf 1.2.9 and 1.1.103. Of the suite's converts, one
  differs from phase 2's, and only in its random `w:sdt` ids.
- **Found, not changed**, all at any setting:
  - an `img` with `display: block` and no width is stretched to the width of its containing block
    (a 96 pixel image is 5in wide in a 5in line);
  - `max-width` is ignored on an image with a height and no width, and `max-height` on one with no
    size;
  - with a `max-height` in `%`, in a block of no stated height, openhtmltopdf lays the image out 0
    high. If its height was its only size, it counts as having none.
- **Two earlier versions** of this phase weren't committed. One, the prototype's, took each image as
  in pixels or not. The other applied the CSS again at another setting, each length in its own
  unit. That one is right for D5 (a), and is kept in the archive (`fallback-imageTwips/`).

### Phase 4: tests for docx4j CR-102's output

D6. A test class for what each unit writes on docx4j 17.3.10 (CR-010 §4, phase 4):
- a `line-height` in `em`, `ex`, `in`, `mm` or `pt`: atLeast; in `%` or a number: auto;
- margins in `pc` and `rem`, and `cm` exactly;
- `font-size` in `%`, `in`, `cm` and `rem`, and `px` rounded to the half-point;
- a margin in a unit docx4j doesn't read: nothing.

**Done 2026-12-29** (Jason: "yes start Phase 4"). It doesn't depend on phase 3.
- **`LengthUnitsTest`** (9 tests): every unit in `line-height`, `margin-left`, `padding-left`,
  `margin-top`, `margin-bottom`, `letter-spacing` and `font-size`, each to its exact number, and
  `w:lineRule` with `w:line`. It states its default size, 11pt (docx4j CR-103), and repeats `rem`, and
  `font-size` in `em`, `ex` and `%`, in a docx of 14pt.
- **The last item can't happen from HTML.** openhtmltopdf's parser drops a declaration in a unit it
  doesn't know, so the one before it stands. The units it does know all have a value now, the `%`
  margin since phase 1. So the test is that 16 such units (`Q`, `lh`, `dvh` and the like) leave the
  earlier declaration standing. If a later openhtmltopdf reads one, the test fails, which is the
  notice CR-010 didn't have for `calc()` and `ch`.
- **Found and fixed: `ch`,** as 17.3.9 has it. openhtmltopdf takes a `font-size` in `ch` as of the
  parent's font. `CssLengths` gave it the style of the text, which has inherited the size, so the
  size was applied twice: in 12pt text `1ch` was 3pt, not 6, and `4ch` 48pt, not 24. At `2ch` the two
  agree, and `2ch` was all CR-010's test had. An inherited `line-height` or `letter-spacing` in `ch`
  was of the inheriting text's font. `CssLengths` now goes up to the style the value was declared
  in. Two tests in `CalcLengthsTest`: one against the size openhtmltopdf lays out (from a cell's
  width in `em`), one for inheritance.
- **Checks:**
  - 269 tests without phase 3's, 273 with: all pass on docx4j 3cb8ae96b. BundleIT's 3 pass on the
    installed snapshot.
  - The two `ch` tests fail on the code before the fix. No other convert in the suite changes, but
    for one's random `w:sdt` ids.
  - `LengthUnitsTest` passes on openhtmltopdf 1.1.103 too, and 8 of its 9 tests fail on docx4j
    17.3.9, whose readings CR-102 changed.

### Phase 5: the release

17.3.10, once docx4j 17.3.10 is on Maven Central: the pom's `version.docx4j` from
17.3.10-SNAPSHOT to 17.3.10, and the CHANGELOG. docx4j 17.3.10 must have its half of D5 (phase 3).
The reply on #68 says an image's size follows `docx4j.DPI`, which 17.3.10 ends: a follow-up there, if
Jason wants one.

## 5. Decisions (for Jason; each with a recommendation)

Decided 2026-12-23: D1 to D6 (Jason: "CR-011 decisions as recommended, except D7"), then D7
(Jason: "D7 (b)").

- **D1. `rem` outside `font-size`.**
  - (a) The docx's medium, as docx4j 17.3.10 reads a plain `rem` (CR-102 D5 (b)).
  - (b) 12pt, as now.

  **Recommended: (a).** It's docx4j CR-102's hand-off, and keeps CR-010's D4: a length comes out
  the same in `calc()` as outside it.

  **Decided 2026-12-23 (Jason): (a).**
- **D2. A `%` in a `line-height` in `calc()`.**
  - (a) With no length in it, passed as a `%`, a multiple, as a plain `%` is; with a length, its
    `%` of 1em, a length.
  - (b) (a)'s first half only; one with a length in it stays left out.

  **Recommended: (a).** `calc(150%)` is 150% (CR-102's hand-off). Taking the `%` of 1em where
  there's a length is how CR-010's D4 takes `em` in `calc()`, and CSS has a `line-height`'s `%` of
  the font size.

  **Decided 2026-12-23 (Jason): (a).**
- **D3. A `%` margin or padding, plain or in `calc()`.**
  - (a) Of the containing block's width, as CSS has it (§2.2).
  - (b) Left out, as now: docx4j 17.3.10 writes nothing.

  **Recommended: (a).** It's CR-010's D6 (b), which Jason put in this release ("D6 as now
  recommended"). It's CSS's value, every site has the box, and no other convert in the suite
  changes.

  **Decided 2026-12-23 (Jason): (a).**
- **D4. `PPrCleanser`.**
  - (a) Compare `w:line` with its `w:lineRule`, and drop them together (§3).
  - (b) (a), and fix the call condition, so that every paragraph with a style is cleansed.

  **Recommended: (a).** It's the hand-off, and cheap. (b) would drop direct formatting that
  duplicates a style in every `CLASS_PLUS_OTHER` document, a change of output wide enough for a
  CR of its own. Under (a), the finding is recorded here for that.

  **Decided 2026-12-23 (Jason): (a).**
- **D5. Images and `docx4j.DPI`.**
  - (a) `docx4j.DPI` for an image sized in pixels only; any other unit exact (§2.4).
  - (b) Every image exact: `docx4j.DPI` no longer sizes images.
  - (c) As now.

  **Recommended: (a).** `px` keeps following `docx4j.DPI`, as 89a2b0c meant and as docx4j's
  CR-102 has `px`. `mm`, `in`, `%` and `em` are what they say, as table widths are. At 96 nothing
  changes.

  **Decided 2026-12-23 (Jason): (a).**

  **Reviewed 2026-12-29** (Jason: "have fable review the D5 reasoning - let's do what is most
  correct and expected"). "As 89a2b0c meant" is false: that commit's own `ImageAddTest` has 1in and
  20pt follow the setting too. The review kept (a) on other grounds, chiefly that docx4j reads
  `px` by the setting in text and margins, so that under (b) one `px` would be two sizes in one
  paragraph. (a) still left a 192px image 2.67in wide in a 192px cell of 2in, at 72.

  **Reopened 2026-12-29** (Jason: "Word lays it out at 300 or 600 depending on the default printer?
  [...] we can rethink docx4j.DPI if there is a better approach"). Three numbers had been taken
  together:
  - **a CSS `px`,** which CSS fixes at 1/96in. Word's HTML import takes it so: 24px is 360 twips,
    with a 300 dpi default printer (docx4j CR-102 §10; no image was in that round);
  - **the resolution of a picture** that states no size: a choice, and what docx4j PR 281 (1f6291f61)
    made `docx4j.DPI` for;
  - **Word's printer grid,** 300 or 600 dpi, which is where Word draws, not where it lays out
    (docx4j-portfolio's `docs/word_device_grid.md`). An import writes twips and EMU, so it has no
    part here. docx4j has `docx4j.convert.out.fo.deviceResolution` for it.

  **Revised: (d).** A `px` is 1/96in in docx4j and here, so an image with a size is exact in any
  unit. `docx4j.DPI` sizes only an image with none. This is (b) with docx4j's `px` changed too,
  which answers the objection to (b).
  - docx4j's HTML output has written `px` at 96 since 17.3.7, and table widths here have been at 96
    since CR-008; now text, margins, rows and images agree with them.
  - **Against it:** HTML saved by docx4j up to 17.3.6 has an image's points as pixels, and importing
    at 72 made up for that. And at 72, a 96 pixel image is 1.33in with no size, and 1.00in with
    `width="96"`. Bypassing `createImageInline` would change the one use known to be wanted.
  - A clearly named property for a picture's resolution, with `docx4j.DPI` as its fallback, is for
    a later release.
  - Fable reviewed this too, and agreed, adding the WARN, the row heights and the property's
    comment in docx4j's sample `docx4j.properties`.

  **Decided 2026-12-29 (Jason): (d)** ("yes, rework as proposed, and also message the docx4j
  session"). docx4j's half was proposed to its session the same day, and Jason approved it there ("do
  the docx4j half of the css pixels fix").
- **D6. Tests for CR-102's output.**
  - (a) A test class of its own, as phase 4.
  - (b) None: docx4j's own tests cover it.

  **Recommended: (a).** ImportXHTML is how the units reach docx4j. A test here would show a
  change of either side's.

  **Decided 2026-12-23 (Jason): (a).**
- **D7. docx4j's new public `CssLength`.**
  - (a) Not shared: `CssLengths` keeps its own 12pt, `px` as 0.75pt, FontSize's medium, and a
    `line-height` in inches.
  - (b) Shared: `CssLength.absoluteTwips` for the absolute units and `px`, `EM_TWIPS` and
    `EX_TWIPS`, `defaultHalfPoints()` for `rem` and `font-size`'s base, and a `line-height` in pt,
    which `LineSpacing` reads from 17.3.10.

  **Recommended first: (a)**, so that `CssLengths` would load on a docx4j before 17.3.10.

  **Reopened 2026-12-23 (Jason): "Won't ImportXHTML 17.3.10 require docx4j 17.3.10?"** It will.
  17.3.9 already needs docx4j 17.3.9, for its `getDocumentDefaults()` (docx4j CR-085, ab4ea1dfa;
  ImportXHTML ee86ca3), and its CHANGELOG says so. 17.3.10 needs 17.3.10's readings for D1's
  `rem` to match a plain one, and phase 4's tests assert them. So (a) buys nothing.

  **Recommended now: (b).** One reading of each unit, docx4j's, inside `calc()` and out, as
  CR-010's D4 means; if docx4j changes one, `CssLengths` follows. It also fixes §2.6: `px` in
  `calc()` follows `docx4j.DPI`, as a plain `px` does. The variant changes no convert in the suite
  (§2.5).

  **Decided 2026-12-23 (Jason): (b).**

  **Revised 2026-12-29 with D5:** still (b), one reading of each unit; docx4j's `px` becomes 1/96in,
  and `px` in `calc()` with it.

## 6. Risks

- **A `%` margin now has a value.** Where a document has `margin-left: 10%`, its paragraphs
  move. That's CSS's value, but it's new to every version. The suite has no such margin.
- **A `docx4j.DPI` other than 96.** Images with a size, row heights, and `px` in text and margins
  change there: at 72 they are three quarters of what they were. That is D5, as revised; a WARN and
  the CHANGELOG say so. A GitHub code search found the setting only at 96, but docx4j's sample file
  has it at 96, and the search covers public code only.
- **docx4j 17.3.10 required** (D7 (b)): on an older docx4j, `CssLengths` can't load
  `CssLength`, so a `calc()`, a 1.2 unit or a `%` margin would throw. 17.3.9 already needs docx4j
  17.3.9; the CHANGELOG says which docx4j each release needs.
- **The containing block's width** is the layout's, at the docx's text width (CR-009). In a table
  cell it's the cell's, as openhtmltopdf lays it out.

## 7. Sources

- docx4j CR-102: `docs/developer/change-requests/CR-102-css-length-units-in-property-classes.md`
  in docx4j, §5, §10 and §11; 688e30bd2, 4fd979716.
- CR-010 §4, phase 4, and §5, D6; its D6 prototype in
  `~/claude-scratch-archive/docx4j-ImportXHTML/ohtp-1.2.9-bump-2026-12-20/phases-1-3/d6/`.
- Issue #68: `~/claude-scratch-archive/docx4j-ImportXHTML/issue68-2026-12-20/`.
- This CR's probes, prototype and suite runs:
  `~/claude-scratch-archive/docx4j-ImportXHTML/cr011-lengths-2026-12-23/`.
