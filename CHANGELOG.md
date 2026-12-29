CHANGELOG
=========

Version 17.3.10  (uses openhtmltopdf 1.2.9)
===============

Not yet released.

Changes in Version 17.3.10
--------------------------

**Lengths (CR-011)**

- **docx4j version** This release needs docx4j 17.3.10, whose reading of each CSS unit it shares (docx4j CR-102).

- **% margins and padding** A `margin-left`, `margin-top`, `margin-bottom` or `padding-left` in `%` is now of the
  containing block's width, as in CSS: the docx's text width (or setTextWidth's), or the cell's,
  the list's or the div's.  So `margin-left: 10%` is a 0.5in indent where the text is 5in wide.
  Before, no version read it: the indent was 0, and the space before or after was 0 or the
  style's.  A `%` in `calc()`, `min()`, `max()` or `clamp()`, such as `calc(10% + 1pt)`, which
  17.3.9 left out, is read the same way.  A document with such margins will look different.

- **rem in calc()** `rem` in `calc()`, `min()`, `max()` or `clamp()` is the docx's default text size in every
  property, as docx4j 17.3.10 reads it outside them.  Outside `font-size`, 17.3.9 took it as 12pt,
  so in a docx whose default is 11pt, `margin-left: calc(2rem + 0pt)` was 24pt; it is now 22pt.

- **% line-height in calc()** `line-height: calc(150%)` or `calc(100% * 1.5)` is now one and a half lines, as `150%` is;
  17.3.9 left it out.  With a length in it too, as in `calc(100% + 6pt)`, it is a length, 100%
  being 12pt, as `1em` is.

- **docx4j.DPI and px** A CSS `px` is now 1/96in, whatever `docx4j.DPI` is.  That setting now sizes only an image
  which has no size in the HTML.  Nothing changes at its default, 96.  Set to anything else, it
  used to scale every image, whatever its unit (at 72, `width: 100mm` was 133mm), and row heights,
  and `px` in text and margins, but not table widths.  The importer logs a WARN, once, if it is
  set and an image or row has a size.  Up to 17.3.6, docx4j's HTML output wrote an image's points
  as pixels, which importing at 72 made up for; multiply those `width` and `height` attributes by
  4/3 instead.

- **ch** `font-size` in `ch` is now of the parent's font.  17.3.9 used the font of the text itself, which already
  had that size, so in 12pt text `1ch` was 3pt and `4ch` 48pt; they are 6pt and 24pt.  Only `2ch`
  came out right.  An inherited `line-height` or `letter-spacing` in `ch` is likewise of the font
  where it was set.

- **line-height over a style's** Where a block with a class has text before a nested block, the text's
  direct formatting is dropped if the class's Word style already gives it.  Its `line-height` was
  dropped where only the number was the style's: `line-height: 18pt` over a style of 1.5 lines, both
  being `w:line="360"`, could come out as 1.5 lines.  It is now dropped only where its
  `w:lineRule` is the style's too, and the two go together.

- **CSS white list** Converting such a block no longer throws a `NullPointerException` where the white list
  (`setCssWhiteList`) has none of `margin-top`, `margin-bottom` and `line-height`.


Version 17.3.9  (uses openhtmltopdf 1.2.9)
===============

20 December 2026

Contributors to this release
----------------------------

Claude Opus 5.5

Jason Harrop


Changes in Version 17.3.9
--------------------------

**openhtmltopdf 1.2.9 (CR-010)**

- **openhtmltopdf 1.2.9** openhtmltopdf, which lays out the HTML before it is converted, is now 1.2.9, up from 1.1.103
  (CR-010).  Its 1.2.0 caught up with much of today's CSS:
  - A `<style>` element in the body now applies, to the whole document, as in a browser.  Before,
    it was laid out as text, so its CSS came out as a paragraph of the docx.
  - `#rrggbbaa` and `#rgba` colours are read, and blended over white as `rgba()` is (17.3.5).
    Before, they gave no colour.
  - The selectors `:is()`, `:where()`, `:has()` and `~` match.
  - Logical properties, such as `margin-inline-start` and `border-inline-start`, are applied.
  - `color-mix()` gives its colour.
  - `white-space: break-spaces` keeps the spaces.
  - Lengths can be given in `calc()`, `min()`, `max()` and `clamp()`, and in the `ch`, `vw`,
    `vh`, `vmin` and `vmax` units.  With 1.1.103, such a declaration was dropped.

  A table with a set width and `border-spacing` (one that isn't `border-collapse: collapse`) now
  keeps the spacing inside its width, as CSS does (openhtmltopdf 1.1.124), so its columns are
  narrower.  See the next item for what Word draws.

- **border-spacing** Tables whose borders aren't collapsed are as wide in Word as the CSS says (CR-010).  Word draws
  each cell as wide as its w:tcW, and leaves `border-spacing` between cells and at the table's
  edges, outside them.  The importer wrote each column's w:tcW and w:gridCol with one
  border-spacing in, so Word drew each column one border-spacing too wide.  Each w:tcW is now the
  cell, and each w:gridCol is what Word writes for that cell when it saves the docx: the cell and
  one border-spacing, the first and last column one and a half.  A 5in table of three columns
  with `border-spacing: 10pt` was 5.97in wide in Word; Word now draws it 4.99in (5.41in with
  openhtmltopdf 1.2.9 alone).  This goes for every table that isn't `border-collapse: collapse`,
  which has openhtmltopdf's default `border-spacing` of 2px if it sets none: each of its cells is
  now 1.5pt narrower.  w:tblCellSpacing is unchanged.

- **calc() and the new units** The lengths openhtmltopdf 1.2 reads and docx4j's properties don't, those in `calc()`, `min()`,
  `max()` and `clamp()` and in `ch`, `vw`, `vh`, `vmin` and `vmax`, are resolved by the importer
  to points (CR-010).  Otherwise, a `font-size`, `margin`, `padding-left`, `line-height` or
  `letter-spacing` in one of them would be lost, and docx4j would log an ERROR ("No support for
  unit 32").  A length comes out the same in `calc()` as outside it: `em` and `%` are taken as
  docx4j takes them, so in a `font-size` they are of the docx's default text size, and elsewhere
  1em is 16px.  So `font-size: calc(1em + 2pt)` is 13pt in a docx whose default is 11pt.
  - A `%` in `calc()` is left out, except in a `font-size`, since its base, the containing
    block's width, isn't known there: the paragraph takes its style's value.
  - `vw`, `vmin` and `vmax` are of the width the HTML is laid out at (17.3.5): the docx's text
    width, or setTextWidth's, plus the body's margins.  `vh` is of openhtmltopdf's own first
    page, A4 less its 0.5in margins.
  - `ch` is the width of "0" in the font openhtmltopdf lays the text out in.

**Tables**

- **touching tables** Two tables with nothing between them (`<table>...</table><table>...</table>`, or each in its own
  div) came out as two w:tbl elements with nothing between them, too.  Word reads a table followed
  at once by another, with at most bookmarks between them, as one table, unless their style,
  float, direction or layout differ, so it opened them as one.  The importer now writes what
  Word's own HTML import writes between them: an empty paragraph whose mark is hidden
  (`<w:p><w:pPr><w:rPr><w:vanish/></w:rPr></w:pPr></w:p>`).  The tables stay two, and no empty
  line shows.  This goes for tables in a table cell too, and between the tables of two converts
  made one after another by the same importer.  It doesn't apply where a paragraph or caption
  already stands between the tables, or where DivToSdt puts either table in a content control.
  Word keeps those apart already.  Where the content a convert returns starts with a table, and
  the caller adds it after a table, the caller still has to separate them.

**docx4j 17.3.9 (docx4j CR-085)**

- **docx4j version** This release needs docx4j 17.3.9, for its DocumentDefaults (docx4j CR-085).

- **font-size: medium** CSS font-size: medium, the size of text whose HTML sets none, is the docx's default text size.
  It was the w:sz the docx's w:rPrDefault states, or else 11pt.  It is now that size as docx4j
  17.3.9's DocumentDefaults gives it: the w:sz the w:rPrDefault states; 10pt, the standard's,
  where the w:rPrDefault states no size; and 12pt, Word's, where there is no w:rPrDefault, or no
  styles part.  A docx docx4j creates states 11pt, so it imports as before.  With docx4j 17.3.8, a
  w:rPrDefault with no size gave 10pt only because docx4j wrote w:sz 20 into the styles part
  before the importer read it; docx4j 17.3.9 no longer writes it.

- **no styles part** Importing into a docx with no styles part threw a NullPointerException (in stylesToCSS).  It
  now converts, @class mapping to no Word style, and no styles part is added.

**Logging**

- **document text** The importer no longer logs the document's text at WARN.  Each text run was logged at WARN as
  it was converted; now it is logged only at DEBUG, as it already was.  The markup of a div that
  DivToSdt can't put in a content control is logged at DEBUG, not WARN; the WARN that names the
  context stays.  Quieter too, at DEBUG: "Skipping <property> .. (null value)", which was logged
  at WARN for five properties of every box, in docx and pptx alike, and the CSS made from the
  docx's styles, logged at INFO on each convert.  A document of ten text runs logged 240 lines at
  INFO; it now logs 24, none with its text.  A link whose scheme isn't allowed is still logged at
  WARN, with its href.


Version 17.3.8  (uses openhtmltopdf 1.1.103)
===============

7 December 2026

There is no docx4j-ImportXHTML 17.3.6 or 17.3.7: this release goes with docx4j 17.3.8, which it
uses.

Contributors to this release
----------------------------

Claude Opus 5.5

Jason Harrop

plantexchen


Changes in Version 17.3.8
--------------------------

**Later openhtmltopdf releases (1.1.107 to 1.2.0)**

- **page breaks** With openhtmltopdf 1.1.107 or later in place of the 1.1.103 this release uses, every convert
  threw a NullPointerException from addPageBreakBefore (#120).  From 1.1.107, openhtmltopdf
  treats page-break-before, -after and -inside as shorthands for break-before, -after and
  -inside, as CSS Fragmentation Level 3 does, and the importer read only the page-break-* names.
  It now reads both, so with 1.1.107 or later, page breaks, w:pageBreakBefore, w:keepNext and
  w:keepLines come out as they do with 1.1.103, and break-before: page, break-after: page and
  break-inside: avoid-page work too.  The same NullPointerException, on any openhtmltopdf, where
  a CSS white-list (setCssWhiteList) left out page-break-before or page-break-after, is fixed too.

- **table colspan** With openhtmltopdf 1.2.0, a cell whose colspan reaches past the table's last column made its
  row wider than the table's grid (w:tblGrid), and where the cell also has a rowspan, the rows
  below lost their part of the merged cell, so their cells moved left.  From 1.2.0 (its #301),
  openhtmltopdf makes the rest of such a span one column, as WebKit does, where it used to make
  a column for each.  A cell's w:gridSpan now counts the table's grid columns, as w:tblGrid
  does.  With openhtmltopdf 1.1.x, including the 1.1.103 this release uses, the output is
  unchanged.

**XML element depth limits**

- On Java 25, a document nested more than 100 elements deep doesn't convert.  Java 25's default
  XML limits (its conf/jaxp.properties) include jdk.xml.maxElementDepth=100, where Java 21 has
  none; Java 26 has the same limit.  For deeper documents, set -Djdk.xml.maxElementDepth to a
  larger number (0 for no limit).  docx4j's own parsers then use it too, unless docx4j.properties
  sets docx4j.xml.maxElementDepth (see docx4j 17.3.6's CHANGELOG).  The Docx4JException for a
  document that can't be parsed now gives the parser's reason after the line and column, for
  example "issues at Line 1, Col 571: JAXP00010006: The element "p" has a depth of "101" that
  exceeds the limit "100" set by "jdk.xml.maxElementDepth"."  Before, it gave only the line and
  column, as if the document weren't well-formed.

- docx4j reads a part no deeper than docx4j.xml.maxElementDepth, on any Java: 512 in docx4j
  17.3.8, which this release uses (256 in docx4j 17.3.6 and 17.3.7).  The importer can make a
  docx deeper than that (169 nested tables reach 513): it saves, but when docx4j opens it, the
  main document part comes back empty and docx4j logs the parser's error, unless that property
  is raised (0 for no limit).


Version 17.3.5  (uses openhtmltopdf 1.1.103)
===============

1 November 2026

Contributors to this release
----------------------------

Claude Opus 5.5

Cristian Vat

Jason Harrop


Changes in Version 17.3.5
--------------------------

**Tables are the size your CSS says.** Since 8.2.0, table and column widths, table indents, cell spacing and border widths were all written a third too large: a 6in table came out 8in wide. They now match the CSS. Word shrinks a table that is wider than the text to fit, so the change shows mostly on tables narrower than the text. Cell padding, and the gap between a paragraph and its border, now follow their CSS unit (pt, in, em) too. Before, the number was read as pixels whatever its unit, so `padding: 0.25in` gave almost none. There is no setting for the old sizes.

**Laid out at your page's width.** The HTML is now laid out at the width of the docx's text, where it used to be laid out at 7.1in whatever the page. So `width: 100%`, and other percentage widths of tables and images, are of the line on portrait and landscape pages alike, and a centred table is centred on it. A `width: 100%` image no longer runs into the right margin of a portrait page, and on a landscape or A3 page a table that fills its line now does. For content bound for a table cell or a header, `setTextWidth` gives another width. A document's own `@page` no longer changes it.

**Indents.** Paragraphs are no longer indented 6pt by the body's default margin, and a paragraph in a table cell no longer repeats the cell's padding or the indents of the blocks around the table. A table in an indented div is now indented with it. A table with a set width and a margin keeps its width; openhtmltopdf used to take the margin off it.

**Tall table rows are no longer cut off and no longer leave blank pages.** Every row used to be given the height it was laid out at, as a minimum. When such a row was taller than a page, Word started it on a new page and left the rest of its last page blank. In 17.3.4, a row with about 23 to 45 inches of content was cut off. A row now gets a height only where the CSS sets one on the row or one of its cells; otherwise Word sizes it to its content.

**Better CSS support.** openhtmltopdf, which lays out the HTML before it is converted, is now 1.1.103, up from 1.1.31. It understands `rgba()`, `hsl()` and `hsla()` colours, CSS variables (`var()`, with a fallback), and the `initial` and `unset` keywords, which were dropped before. Word's colours can't be transparent, so a fully transparent colour now gives no shading or border, and a partly transparent one is blended over white. Border colours are always valid hex: `transparent` used to produce invalid WordprocessingML. Cell widths may move by a fraction of a point (up to 0.35pt in what was measured).

**Faster.** Import is quicker, especially for tables. Three debug log statements converted WordprocessingML to XML even with debug logging off, which took about 40% of the time on table-heavy input. Each solid border also cost an exception. Both fixes are from Cristian Vat.

**Values out of range no longer wrap around.** Word stores each measurement in a fixed number of bits and silently wraps a value that doesn't fit, so a very large negative indent could come out positive. Such a value is now written as the nearest one Word can store, and a warning is logged (logger `org.docx4j.convert.in.xhtml.WordRange`) naming the attribute, the value and, where known, the CSS property.

**MHT and dependency updates.** apache-mime4j is now 0.8.15, which limits how many parts (512), how much nesting and how many headers a MIME message may have, to guard against messages built to exhaust memory. convertMHT stops reading at the HTML part it uses, so an MHT with hundreds of images after that part still converts. jsoup is now 1.23.2. 1.22.1 was named in two security advisories, though neither affected ImportXHTML. One change shows in convertMHT's output: a CDATA section in HTML body text is now read as HTML's parsing rules read it, as a comment, where before its content was kept as text. slf4j-api is now 2.0.20, as in docx4j 17.3.5.

Some miscellaneous fixes.  For more details see https://github.com/plutext/docx4j-ImportXHTML/blob/3dc4c58348f176456b1b8807ff55238c15173590/CHANGELOG.md



Version 17.3.4 (uses openhtmltopdf 1.1.31)
===============

Release date
------------

23 October 2026

Contributors to this release
----------------------------

Jason Harrop

Claude Opus 5.5 (mostly)

Reviewed by Claude Fable 5.1

Changes in Version 17.3.4
--------------------------

**Closer to how Word reads HTML.** Two new switches on XHTMLImporterImpl, both off by default, make the importer behave as Word does when it opens an HTML altChunk. With setDisplayNoneAsHidden, content hidden by `display: none` comes in as hidden text instead of being dropped. With setTableRowGroupsInSourceOrder, a table's thead, tbody and tfoot keep their source order. Separately, a table with a caption no longer produces a schema-invalid table nested inside another table.

**Safer with HTML you didn't write.** A link whose scheme is javascript:, vbscript:, data:, ms-msdt: or similar now comes in as plain text instead of a hyperlink. The allowed schemes are the ones docx4j's HTML output allow, and a property can add more; setLinkSchemesChecked(false) brings back the old behaviour. Internal links and image alt text are now built as objects, so a quote can no longer add attributes, and an "&" no longer silently drops a link or an image. setExternalResourcesAllowed(false) is new and stops all fetching, file: URLs included. 

**Fonts, lists and headings.** CLASS_TO_STYLE_ONLY now applies to fonts too, so styles-only output is finally possible; set docx4j-ImportXHTML.Fonts.IgnoreRunFormattingOption=true to keep the old behaviour. The importer now honours ol's type attribute, li's value attribute and the start of a nested ol, and docx4j's own numbering sees the new lists immediately. setMapHeadingsToStyles is new and uses an outline level when the document has no heading style. 

**MHT works again.** convertMHT had imported nothing since the mime4j 0.8.10 update. It now reads the first text/html part and decodes quoted-printable and base64 properly. If jsoup is on the classpath (it is now an optional dependency), convertMHT can also read HTML that isn't well-formed XML, such as Word's own MHT.

**New docx4j-ImportXHTML-bundle.** This fat jar goes beside docx4j-bundle. It holds ImportXHTML with openhtmltopdf, PDFBox, mime4j and jsoup, and nothing that docx4j-bundle already contains. Its pom depends only on docx4j-bundle. 

Some miscellaneous fixes.  For more details see https://github.com/plutext/docx4j-ImportXHTML/blob/39dde2536ee0de20d40c861934e6c1716f4460dc/CHANGELOG.md

Version 17.0.4
===============

Release date
------------

2 September 2026

Contributors to this release
----------------------------

Jason Harrop

Claude Fable 5.1

Changes in Version 17.0.4
--------------------------

Align with docx4j 17.0.4.

- Embedded MathML is now converted to native OMML in Java (new
  org.docx4j.convert.in.xhtml.math.MathMLToOmml), so equations import out of the
  box: no XSLT, and no need to supply Microsoft's non-redistributable
  MML2OMML.XSL (the old mml2omml.xslZ placeholder).  Covers runs (with
  mathvariant), fractions, radicals, scripts, n-ary, delimiters, matrices,
  prescripts, accents, group chars, phantom and enclose.  If you set the
  docx4j-ImportXHTML.mml2omml property, your own XSLT is still used instead.
  The inverse of docx4j-core's OmmlToMathML.  See CR-math-omml-mathml.

Version 17.0.3
===============

Not released.


Version 17.0.2
===============

Release date
------------

27 July 2026

Contributors to this release
----------------------------

Claude Opus 5
Jason Harrop
zyplayer

Changes in Version 17.0.2
--------------------------

Align with docx4j 17.0.2.

New CONTRIBUTING.md policy, covering AI assisted contributions, please read.

New CLAUDE.md file: Claude Code automatically reads this at the start of a session to pick up project-specific context — things like coding conventions, architecture notes, commands to run tests/builds, and other instructions — so you don't have to repeat them every time.

Issue 113: an image which can't be fetched or decoded no longer causes a NullPointerException.
New property docx4j-ImportXHTML.Images.ThrowOnMissing (default false); set true to throw
MissingImageException, instead of inserting placeholder text and continuing.

PR 114: an li which isn't in an ol|ul is treated as an ordinary block, rather than failing
the conversion.  Such markup is invalid XHTML, but well formed, and browsers render it.
It can't be bulleted or numbered, so a warning is logged.

XHTMLImageHandlerDefault.setTargetPart lets you add images as a relationship of some part
other than the main document part.  Use it when converting content destined for a header or
footer; otherwise the r:embed can't be resolved there, and the image is missing in Word.

Bumped deps
org.apache.pdfbox:fontbox ............................ 3.0.7 -> 3.0.8
org.apache.pdfbox:pdfbox ............................. 3.0.7 -> 3.0.8
org.apache.pdfbox:pdfbox-io .......................... 3.0.7 -> 3.0.8
org.apache.pdfbox:xmpbox ............................. 3.0.7 -> 3.0.8

Version 17.0.1
===============

Not released.


Version 17.0.0
===============

Release date
------------

29 June 2026

Contributors to this release
----------------------------

Jason Harrop

Changes in Version 17.0.0
--------------------------

Align with docx4j 17.0.0 release.


Version 11.5.14 (minor release) 
===============

Release date
------------

2 June 2026

Contributors to this release
----------------------------

Jason Harrop

Changes in Version 11.5.6
--------------------------

Align with docx4j 11.5.14 release; handle CyclicStylesException
Bump org.apache.pdfbox deps from 3.0.5 to 3.0.7 to align with docx4j.

Version 11.5.6 (minor release) 
===============

Release date
------------

10 October 2025

Contributors to this release
----------------------------

Jason Harrop

Changes in Version 11.5.6
--------------------------

Update pom to use docx4j 11.5.6

pom included in jars is built with flatten-maven-plugin now with flattenDependencyMode set to all.  This pulls up both direct and transitive dependencies, and uses exclusions, so that in effect there are no transitive dependencies.

pom now includes plugins: spotbugs, cyclonedx (to generate bom), owasp dependency check



Version 11.5.5 (minor release) 
===============

Release date
------------

18 September 2025


Contributors to this release
----------------------------

Jason Harrop

Changes in Version 11.5.5
--------------------------

Bump dependencies:

	docx4j 11.5.5 and its dependencies, and:
	
	io.github.openhtmltopdf:openhtmltopdf-core .......... 1.1.28 -> 1.1.31
	io.github.openhtmltopdf:openhtmltopdf-pdfbox ........ 1.1.28 -> 1.1.31

	org.apache.pdfbox:fontbox ............................. 3.0.3 -> 3.0.5
	org.apache.pdfbox:pdfbox .............................. 3.0.3 -> 3.0.5
	org.apache.pdfbox:xmpbox .............................. 3.0.3 -> 3.0.5

	jakarta.xml.bind:jakarta.xml.bind-api ................. 4.0.2 -> 4.0.4
	org.slf4j:slf4j-api ................................. 2.0.13 -> 2.0.17
	org.apache.james:apache-mime4j-core ................. 0.8.11 -> 0.8.13


Version 11.5.4 
==============

Release date
------------

17 July 2025


Contributors to this release
----------------------------

Jason Harrop


Changes in Version 11.5.4
-------------------------

Target Java 11, not 17


Version 11.5.3 (targeted Java 17)
==============

Release date
------------

7 May 2025


Contributors to this release
----------------------------

Andreas Keefer (xtermi2)

Dorian Puerta

Fabien Nicollet

Jason Harrop


Changes in Version 11.5.3
-------------------------

Migrate to io.github.openhtmltopdf, which in turn uses PDFBox 3

Also:
- expose isBidi
- added support page-break-before:always and page-break-after:always
- support for display:table, display:table-row and display:table-cell


Version 11.5.0  (Jakarta XML Binding 4.0)
==============

Release date
------------

22 July 2024


Contributors to this release
----------------------------

Jason Harrop


Changes in Version 11.5.0
-------------------------

Use Jakarta XML Binding 4.0, consistent with docx4j 11.5.0 (compare 11.4.x, which used the 3.0 API). The dep change from 3.0 to 4.0 API does not change docx4j-ImportXHTML code at all, but makes integration easier with other jars which expect the 4.0 API (for example, Spring Boot 3.3.0).

Bump certain deps



Version 11.4.10  
==============

Release date
------------

13 March 2024


Contributors to this release
----------------------------

Jason Harrop


Changes in Version 11.4.10
-------------------------

Update code to work with docx4j 11.4.10

Bump pdfbox to address font initialization errors

Bump other deps 



Version 11.4.8  
==============

Release date
------------

12 September 2022


Contributors to this release
----------------------------

Jason Harrop


Changes in Version 11.4.8 
-------------------------

MathML support (requires user-supplied mathml2omml.xslt)

Support converting altChunks of type mht (as emitted by BIRT) - proof of concept.


Version 11.4.6  (jakarta.xml.bind; parity with 8.3.2)
==============

Release date
------------

16 April 2022


Contributors to this release
----------------------------

Jason Harrop


Changes in Version 11.4.6 (multi-module)
-------------------------

11.4.6 is our first JPMS modularised release of ImportXHTML, so the jars contain module-info.class entries.

11.4.6 is compiled with Java 15, targeting Java 11.

Uses jakarta.xml.bind, rather than javax.xml.bind (hence the 11.4.x numbering); if you have existing code which imports javax.xml.bind, you'll need to search/replace across your code base, replacing javax.xml.bind  with jakarta.xml.bind

This is also a Maven multi-module project. 

From hereon, changes will generally be made to this branch first. 

Use auto-generated id value when an image is added; fixes #71, requires docx4j 11.4.6 (hence this version number)



Version 8.3.2
=============

Release date
------------

2 Dec 2021


Changes in Version 8.3.2
------------------------

Use openhtmltopdf 1.0.10; use docx4j 8.3.2


Version 8.2.1
=============

Release date
------------

15 April 2021


Changes in Version 8.2.1
------------------------

Use openhtmltopdf 1.0.8, reflection no longer necessary



Version 8.2.0
=============

Release date
------------

13 January 2021


Changes in Version 8.2.0
------------------------

Migrated from FlyingSaucer to https://github.com/danfickle/openhtmltopdf which uses pdfbox, not old iText





Version 8.0.0
=============

Release date
------------

22 April 2019


Changes in Version 8.0.0
------------------------

Compiled for Java 8; aligning with docx4j 8.0.0 release.

Depends on docx4j 8.0.0.

No substantive changes in this release. Purpose of release is to align version numbers.



Version 6.1.0
=============

Release date
------------

17 December 2018


Changes in Version 6.1.0
------------------------

Depends on docx4j 6.1.0 (6.0.1 would also work).

No substantive changes in this release. Purpose of release is to align version numbers.


Version 6.0.1
=============

Release date
------------

3 August 2018


Changes in Version 6.0.1
------------------------

Depends on docx4j 6.0.1 (since 6.0.0 should be avoided).

docx4j-ImportXHTML.Bidi.Heuristic if set to true in your
docx4j-ImportXHTML.properties file, will set bidi/rtl
for RTL text including Arabic and Hebrew. 



Version 6.0.0
=============

Release date
------------

22 July 2018


Changes in Version 6.0.0
------------------------

None. This release is identical to 3.3.6-1 (except some sample code).

Docx4j 6.x will be the last series supporting Java 6.  
(docx4j 7.x, when released, will require Java 7+) 

This release is numbered 6.0.0 to signify it supports
Java 6, and to align with docx4j's 6.0 release. 


Version 3.3.6-1
===============

Release date
------------

27 November 2017


Changes in Version 3.3.6-1
--------------------------

Avoid inserting an additional list number where mixed content is
encountered in a list item



Version 3.3.6
=============

Release date
------------

7 October 2017


Notable Changes in Version 3.3.6
---------------------------------

nested list improvements (including indentation where tables and lists are mixed)

indentation of nested divs

support max-width on image



Compatibility notes
-------------------

Version number 3.3.6 assigned, to align with corresponding docx4j release

docx4j 3.3.6 or later



Version 3.3.4 (minor release)
===============

Release date
------------

15 June 2017


Notable Changes in Version 3.3.4
---------------------------------

rFonts.setHAnsi(font) for convenient handling of chars with diacritic

Hyperlinks: handle XML predefined entities; handle trailing text in mixed content


Compatibility notes
-------------------

Version number 3.3.4 assigned, to align with docx4j release number
of same date.

docx4j 3.3.4 or later recommended (though 3.3.1 or later ought to work)



Version 3.3.1 (minor release)
===============

Release date
------------

16 August 2016


Notable Changes in Version 3.3.1
---------------------------------

For image inside table cell, remove table margins from image width 


Compatibility notes
-------------------

Uses docx4j 3.3.1 (though not heavily dependent on it)



Version 3.3.0 (minor release)
===============

Release date
------------

21 April 2016


Notable Changes in Version 3.3.0
---------------------------------

Image size (where specified in HTML)

Nested table handling

Bump dependent jar versions


Compatibility notes
-------------------

Uses docx4j 3.3.0 (though not heavily dependent on it)



Version 3.2.2
===============

Release date
------------

28 Dec 2014

Contributors to this release
----------------------------

Haarli
Jason Harrop

Notable Changes in Version 3.2.2
---------------------------------

Paragraph borders
Table cell padding (to margin) 
Support for <hr/>
Create/add p for div



Version 3.2.1
===============

Release date
------------

20 Sept 2014

Contributors to this release
----------------------------

Jason Harrop
Roded

Notable Changes in Version 3.2.1
---------------------------------

TR height support.

Support for @start, as in <ol start="5">

table cell support @valign="bottom", @style="vertical-align:bottom;"

Refactor: move table stuff into a helper class

Support for p and table elements in list item

interface DivHandler: Customisable div handling
- DivToSdt implementation: allows roundtripping of divs by ID
  See further: http://www.docx4java.org/blog/2014/09/xhtml-docx-roundtrip-content-tracking/
  and samples/DivRoundtrip.java

Convert a relative link (#) to w:hyperlink/@w:anchor (in createHyperlink method).
- Convert @id (on most elements) to bookmark
- Refactor code into new BookmarkHelper


Compatibility notes
-------------------

We will try to ensure that any formal releases of 3.2.x of docx4j and 3.2.y of ImportXHTML 
can be used together.

- https://github.com/plutext/docx4j/commit/df5d726e3359b29893153433082c13ed6c4eb56d 
  17 Sept 2014 introduces 
  
			BindingHandler bh = new BindingHandler(wordMLPackage);
			bh.setStartingIdForNewBookmarks(bookmarkId);
			
  Use of that code is commented out in the relevant samples here; those samples assume docx4j 3.2.0.
  
At some point we might add to XHTMLImporter interface in docx4j:
  
     	public AtomicInteger getBookmarkIdLast();      	
		public void setBookmarkIdNext(AtomicInteger val);
		
If we did that, a docx4j using that would need the implementation (in ImportXHTML 3.2.1 or greater).

Because a docx4j using that would not work with ImportXHTML 3.2.0, it would have to be
numbered 3.3.

But we avoid all this by leaving the XHTMLImporter interface as-is, and using that
method via reflection only.
  


Version 3.2.0
=============

Release date
------------

26 August 2014

Notable Changes in Version 3.2.0
---------------------------------

HTML 5 figure/figcaption converted to Figure SEQ field 

Support for applying Word heading styles to heading (h1, h2, h3..) elements

FontHandler, which creates default font mappings



Version 3.1.0
=============

No release, since no changes in 3.0.1


Version 3.0.1
=============


Release date
------------

8 Feb 2014

Contributors to this release
----------------------------

ai-github
Jason Harrop
leedavidr 


Notable Changes in Version 3.0.1
---------------------------------

Nil

Other Changes (non-exhaustive)
------------------------------

0d6c106 - if (color.startsWith("#")) .. Fix for plutext/docx4j#101
a452b43 - BindingTraverser.XHTML.Block.rStyle.Adopt handling in list items
6a7b6fc - NPE in indent handling fixed
e902f20 - xhtml to pptx
			Very rudimentary support for h1-3, ol|ul, li
			Write all paragraphs <a:p> into a single <p:txBody>


Version 3.0.0
=============

3.0.0 is the first release of the XHTML Import stuff as a separate project; 
so numbered to match corresponding docx4j version.


Release date
------------

26 Nov 2013

Contributors to this release
----------------------------

ai
bezda
bsl-zcs
EthanTsui
hpeng
Jason Harrop
jlesquembre
jeffbeard
fmmfonseca
meletis
pnml
siilk
tj09
tstirrat
vollewijn
zluspai


Notable Changes in Version 3.0.0
---------------------------------

Better table support, inc merged cells (pnml) and cell border support (bsl-zcs)
Font handling
Conversion of CSS class to existing matching  Word style (FormattingOption enum: CLASS_TO_STYLE_ONLY, CLASS_PLUS_OTHER, IGNORE_CLASS) 
Nested list support
Image resizing
 

Other Changes (non-exhaustive)
------------------------------

35fae5e - Handle inline images (avoid forcing new paragraph afterwards)
008604c - Ability to require a CSS property to be on a white list 
5b69f1d - addFontMapping(String cssFontFamily, RFonts rFonts) 
3b11904 - tables: import cell border styles (bsl-zcs) 
bcfe159 - XHTML import hyperlink named anchors to bookmarks 
e486b05 - XHTMLImporter: improve logging; better support for pixel unit in Indent and SpaceAfter. 
6a02270 - Support underline in XHTML import. 
e0034b2 - XHTML importer for presentation slide notes, needs work on element positioning to support imports of slides (bezda)
c297662 - XHTML: margin-bottom -> space-after
7d8af58 - XHTML table import: support for adjacent vertically merged cells and cells merged both vertically and horizontally (pnml)
5553600 - fixed vertical merging of table cells in xhtml importer (cherry-picked from 05fdacb)
