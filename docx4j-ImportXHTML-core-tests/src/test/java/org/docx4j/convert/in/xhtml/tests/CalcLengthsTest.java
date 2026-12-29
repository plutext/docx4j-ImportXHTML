/*
 *  This file is part of the docx4j-ImportXHTML library.
 *
 *  Copyright 2011-2026, Plutext Pty Ltd, and contributors.
 *  Portions contributed before 15 July 2013 formed part of docx4j 
 *  and were contributed under ASL v2 (a copy of which is incorporated
 *  herein by reference and applies to those portions). 
 *   
 *  This library as a whole is licensed under the GNU Lesser General 
 *  Public License as published by the Free Software Foundation; 
    version 2.1.
    
    This library is free software; you can redistribute it and/or
    modify it under the terms of the GNU Lesser General Public
    License as published by the Free Software Foundation; either
    version 2.1 of the License, or (at your option) any later version.

    This library is distributed in the hope that it will be useful,
    but WITHOUT ANY WARRANTY; without even the implied warranty of
    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU
    Lesser General Public License for more details.

    You should have received a copy of the GNU Lesser General Public
    License along with this library (see legals/LICENSE); if not, 
    see http://www.gnu.org/licenses/lgpl-2.1.html
    
 */
package org.docx4j.convert.in.xhtml.tests;

import java.math.BigInteger;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.docx4j.XmlUtils;
import org.docx4j.convert.in.xhtml.XHTMLImporterImpl;
import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.junit.Assert;
import org.junit.Test;

/**
 * The lengths openhtmltopdf 1.2 reads and docx4j's properties don't (CR-010): calc(), min(),
 * max() and clamp(), and the ch, vw, vh, vmin and vmax units.  openhtmltopdf 1.1's parser dropped
 * them, so the cascade fell back to the next value; on 1.2 they reached docx4j, which logged an
 * ERROR and wrote nothing.  The importer now resolves them to points.
 *
 * <p>A length comes out the same in calc() as outside it (D4), as docx4j's CssLength reads it
 * (CR-011): em and ex, for font-size, of the docx's default size (11pt here, DEFAULT_SIZE),
 * and for other properties, 1em as 12pt; rem of the docx's default size in every property.  A %
 * margin or padding, in calc() or not, is of the containing block's width, and a line-height's % is
 * a multiple.  The viewport, which vw and the like are of, is the width the HTML is laid out at.</p>
 */
public class CalcLengthsTest {

	/** 5in, with no body margin: the viewport */
	private static final int TEXT_WIDTH = 7200;

	/** The docx's default size, 11pt, in half-points: stated, since createPackage()'s has changed (docx4j CR-103) */
	private static final int DEFAULT_SIZE = 22;

	@Test
	public void fontSize() throws Exception {
		assertSame("font-size", "calc(10pt + 4pt)", "14pt");
		assertSame("font-size", "calc(2 * 7pt)", "14pt");
		assertSame("font-size", "calc(1em + 2pt)", "13pt");
		assertSame("font-size", "calc(150% - 2pt)", "14.5pt");
		assertSame("font-size", "min(30pt, 2em)", "2em");
		assertSame("font-size", "max(10pt, 1em)", "1em");
		assertSame("font-size", "clamp(10pt, 1vw, 20pt)", "10pt");
		assertSame("font-size", "clamp(10pt, 5vw, 20pt)", "18pt");
		assertSame("font-size", "clamp(10pt, 10vw, 20pt)", "20pt");
		Assert.assertEquals("28", sz(p("font-size: calc(10pt + 4pt)")));
		Assert.assertEquals("26", sz(p("font-size: calc(1em + 2pt)")));
	}

	/** em in calc() is the docx's medium, as docx4j takes 1em, whatever the parent's size (D4) */
	@Test
	public void fontSizeNested() throws Exception {
		for (String value : new String[] {"calc(10pt + 4pt)", "calc(1em + 2pt)", "clamp(10pt, 5vw, 20pt)"}) {
			Assert.assertNotNull(value, sz(p("font-size: " + value)));
			Assert.assertEquals(value, sz(p("font-size: " + value)),
					sz(convert("<div style=\"font-size: 20pt\"><p style=\"font-size: " + value + "\">t</p></div>")));
		}
	}

	/** vw is of the width the HTML is laid out at; ch is the advance of 0 in the parent's font */
	@Test
	public void fontSizeVwAndCh() throws Exception {
		Assert.assertEquals("36", sz(p("font-size: 5vw"))); // 18pt
		String alone = sz(p("font-size: 2ch"));
		String nested = sz(convert("<div style=\"font-size: 20pt\"><p style=\"font-size: 2ch\">t</p></div>"));
		Assert.assertNotNull(alone);
		Assert.assertEquals(Integer.parseInt(alone) * 20 / 12, Integer.parseInt(nested)); // openhtmltopdf's medium is 12pt
	}

	/**
	 * The size openhtmltopdf lays the text out at: a cell 5em wide shows it.  ch is of the parent's
	 * font, not the font of the text, which has inherited the size (at 4ch, that gave 48pt for 24pt)
	 */
	@Test
	public void fontSizeChAsLaidOut() throws Exception {
		for (String value : new String[] {"1ch", "2ch", "4ch", "calc(4ch + 2pt)", "max(1pt, 3ch)"}) {
			for (String size : new String[] {"12pt", "20pt"}) {
				String xml = convert("<table style=\"font-size: " + size + "\"><tr><td style=\"padding: 0; width: 5em; font-size: "
						+ value + "\">t<b>u</b></td></tr></table>");
				Matcher m = Pattern.compile("<w:tcW w:w=\"(\\d+)\"").matcher(xml);
				Assert.assertTrue(xml, m.find());
				String halfPoints = String.valueOf(Math.round(Integer.parseInt(m.group(1)) / 50f));
				Assert.assertEquals(value + " in " + size, halfPoints, sz(xml));
				Assert.assertEquals(value + " in " + size, halfPoints, sz(xml.substring(xml.indexOf("<w:b/>"))));
			}
		}
	}

	/** An inherited ch is of the font where it was declared */
	@Test
	public void inheritedCh() throws Exception {
		for (String property : new String[] {"line-height", "letter-spacing"}) {
			Pattern spacing = Pattern.compile(property.equals("line-height") ? "w:line=\"\\d+\"" : "<w:spacing w:val=\"\\d+\"/>");
			Matcher declared = spacing.matcher(p("font-size: 20pt; " + property + ": 3ch"));
			Matcher inherited = spacing.matcher(convert(
					"<div style=\"font-size: 20pt; " + property + ": 3ch\"><p style=\"font-size: 10pt\">t</p></div>"));
			Assert.assertTrue(property, declared.find());
			Assert.assertTrue(property, inherited.find());
			Assert.assertEquals(declared.group(), inherited.group());
		}
	}

	@Test
	public void paragraph() throws Exception {
		assertSame("margin-left", "calc(0.5in + 18pt)", "54pt");
		assertSame("margin-left", "calc(2em + 0pt)", "2em");
		assertSame("margin-top", "calc(6pt + 6pt)", "12pt");
		assertSame("margin-bottom", "max(6pt, 12pt)", "12pt");
		assertSame("line-height", "calc(12pt + 6pt)", "18pt");
		assertSame("letter-spacing", "calc(1pt + 1pt)", "2pt");
		Assert.assertTrue(p("margin-left: calc(0.5in + 18pt)"), p("margin-left: calc(0.5in + 18pt)").contains("<w:ind w:left=\"1080\"/>"));
		Assert.assertTrue(p("margin-top: calc(6pt + 6pt)"), p("margin-top: calc(6pt + 6pt)").contains("w:before=\"240\""));
		Assert.assertTrue(p("line-height: calc(12pt + 6pt)"), p("line-height: calc(12pt + 6pt)").contains("w:line=\"360\""));
		Assert.assertTrue(p("letter-spacing: calc(1pt + 1pt)"), p("letter-spacing: calc(1pt + 1pt)").contains("<w:spacing w:val=\"40\"/>"));
	}

	@Test
	public void paragraphVwVhAndCh() throws Exception {
		Assert.assertTrue(p("margin-left: 10vw"), p("margin-left: 10vw").contains("<w:ind w:left=\"720\"/>"));
		Assert.assertTrue(p("margin-left: 10vmin"), p("margin-left: 10vmin").contains("<w:ind w:left=\"720\"/>"));
		assertSame("margin-left", "calc(5vw + 5vw)", "10vw");
		assertSame("margin-left", "4ch", "calc(2ch * 2)");
		// vh is of openhtmltopdf's own first page, A4 less its 0.5in margins (10.69in): the docx's
		// text height isn't given to the layout
		Assert.assertTrue(p("margin-bottom: 2vh"), p("margin-bottom: 2vh").contains("w:after=\"308\""));
		Assert.assertTrue(p("margin-left: 4ch"), p("margin-left: 4ch").matches(".*<w:ind w:left=\"[1-9][0-9]*\"/>.*"));
	}

	/** A margin or padding's % is of the containing block's width (CR-011 D3; left out in 17.3.9) */
	@Test
	public void percentOfTheContainingBlock() throws Exception {
		// at 5in
		assertContains("<w:ind w:left=\"720\"/>", p("margin-left: 10%"));
		assertContains("<w:ind w:left=\"740\"/>", p("margin-left: calc(10% + 1pt)"));
		assertContains("<w:ind w:left=\"720\"/>", p("padding-left: 10%"));
		assertContains("w:before=\"720\"", p("margin-top: 10%"));
		assertContains("w:before=\"740\"", p("margin-top: calc(10% + 1pt)"));
		assertContains("w:after=\"360\"", p("margin-bottom: 5%"));
		assertSame("margin-left", "-10%", "-36pt");
		assertSame("margin-left", "0%", "0");
		assertSame("margin-left", "min(10%, 1in)", "10%");
		// in a 3in cell
		assertContains("<w:ind w:left=\"432\"/>", in3inCell("margin-left: 10%"));
		assertContains("<w:ind w:left=\"452\"/>", in3inCell("margin-left: calc(10% + 1pt)"));
		assertContains("w:before=\"432\"", in3inCell("margin-top: 10%"));
		assertContains("w:before=\"452\"", in3inCell("margin-top: calc(10% + 1pt)"));
		// for font-size, it's of the docx's default size
		Assert.assertEquals("29", sz(p("font-size: calc(150% - 2pt)")));
	}

	/** Of the block the div, list or item is in, where the paragraph's indent adds it up */
	@Test
	public void percentIndents() throws Exception {
		assertContains("<w:ind w:left=\"720\"/>", convert("<div style=\"margin-left: 10%\"><p>t</p></div>"));
		assertContains("<w:ind w:left=\"720\"/>", convert("<div style=\"padding-left: 10%\"><p>t</p></div>"));
		assertContains("<w:ind w:left=\"740\"/>", convert("<div style=\"padding-left: calc(10% + 1pt)\"><p>t</p></div>"));
		// 20% of 5in, then 10% of the 4in left
		assertContains("<w:ind w:left=\"2016\"/>", convert("<div style=\"margin-left: 20%\"><p style=\"margin-left: 10%\">t</p></div>"));

		for (String[] pair : new String[][] {
				{"margin-left: 10%", "margin-left: 36pt"},
				{"margin-left: calc(10% + 1pt)", "margin-left: 37pt"},
				{"padding-left: 10%", "padding-left: 36pt"},
				{"padding-left: calc(10% + 1pt)", "padding-left: 37pt"}}) {
			for (String list : new String[] {"ul", "ol"}) {
				Assert.assertEquals(list + " " + pair[0],
						convert("<" + list + " style=\"" + pair[1] + "\"><li>t</li></" + list + ">"),
						convert("<" + list + " style=\"" + pair[0] + "\"><li>t</li></" + list + ">"));
				// the item's containing block is the list, 6in - 1in wide here
				String open = "<div style=\"width: 6in\"><" + list + " style=\"margin: 0; padding-left: 1in\"><li style=\"";
				String close = "\">t</li></" + list + "></div>";
				Assert.assertEquals(list + " li " + pair[0], convert(open + pair[1] + close), convert(open + pair[0] + close));
			}
		}
		Assert.assertNotEquals(convert("<ul><li>t</li></ul>"), convert("<ul style=\"margin-left: 10%\"><li>t</li></ul>"));
	}

	/** rem is the docx's default size in every property, as docx4j reads it outside calc() (CR-011 D1) */
	@Test
	public void rem() throws Exception {
		assertSame("margin-left", "calc(2rem + 0pt)", "2rem");
		assertSame("margin-top", "calc(1rem + 1rem)", "2rem");
		assertSame("line-height", "calc(1.5rem)", "1.5rem");
		assertSame("font-size", "calc(1.5rem + 0pt)", "1.5rem");
		assertContains("<w:ind w:left=\"440\"/>", p("margin-left: calc(2rem + 0pt)")); // 11pt
		assertContains("w:line=\"330\" w:lineRule=\"atLeast\"", p("line-height: calc(1.5rem)"));
		Assert.assertEquals("33", sz(p("font-size: calc(1.5rem + 0pt)")));
		// while 1em is 12pt, outside font-size
		assertContains("<w:ind w:left=\"480\"/>", p("margin-left: calc(2em + 0pt)"));
		assertContains("<w:ind w:left=\"240\"/>", p("margin-left: calc(2ex + 0pt)"));
	}

	/** So it follows a docx whose default size isn't 11pt */
	@Test
	public void remOfAnotherDefaultSize() throws Exception {
		for (String value : new String[] {"2rem", "calc(2rem + 0pt)"}) {
			String xml = convert(docx(28), "<p style=\"margin-left: " + value + "\">t</p>");
			assertContains("<w:ind w:left=\"560\"/>", xml); // 14pt
		}
	}

	/** A % and numbers alone are a multiple, as a plain % is; with a length, a length (CR-011 D2) */
	@Test
	public void lineHeightPercent() throws Exception {
		assertSame("line-height", "calc(150%)", "150%");
		assertSame("line-height", "calc(100% * 1.5)", "150%");
		assertSame("line-height", "calc(100% + 50%)", "150%");
		assertSame("line-height", "clamp(100%, 200%, 150%)", "150%");
		assertSame("line-height", "calc(3 / 2)", "1.5");
		assertContains("w:line=\"360\" w:lineRule=\"auto\"", p("line-height: calc(150%)"));
		assertContains("w:line=\"360\" w:lineRule=\"atLeast\"", p("line-height: calc(100% + 6pt)"));
		assertContains("w:line=\"360\" w:lineRule=\"atLeast\"", p("line-height: max(18pt, 100%)"));
	}

	/** In a block around the paragraph, and in a list, whose indent ListHelper adds up */
	@Test
	public void indents() throws Exception {
		for (String[] pair : new String[][] {
				{"margin-left: calc(0.5in + 18pt)", "margin-left: 54pt"},
				{"padding-left: calc(30pt + 6pt)", "padding-left: 36pt"},
				{"padding-left: min(1in, 36pt)", "padding-left: 36pt"},
				{"margin-left: 10vw", "margin-left: 0.5in"}}) {
			Assert.assertEquals(pair[0], 
					convert("<div style=\"" + pair[1] + "\"><p>t</p></div>"),
					convert("<div style=\"" + pair[0] + "\"><p>t</p></div>"));
			Assert.assertEquals(pair[0], 
					convert("<ul style=\"" + pair[1] + "\"><li>t</li></ul>"),
					convert("<ul style=\"" + pair[0] + "\"><li>t</li></ul>"));
			Assert.assertEquals(pair[0], 
					convert("<ol><li style=\"" + pair[1] + "\">t</li></ol>"),
					convert("<ol><li style=\"" + pair[0] + "\">t</li></ol>"));
			Assert.assertEquals(pair[0], 
					convert("<div style=\"" + pair[1] + "\"><ul><li>t</li></ul></div>"),
					convert("<div style=\"" + pair[0] + "\"><ul><li>t</li></ul></div>"));
		}
	}

	/** The importer reads these from the layout, which takes calc() and the viewport units */
	@Test
	public void tables() throws Exception {
		String xml = convert("<table style=\"width: 50vw; border-collapse: collapse\"><tr><td style=\"padding: 0\">t</td></tr></table>");
		Assert.assertTrue(xml, xml.contains("<w:gridCol w:w=\"3600\"/>"));
		xml = convert("<table style=\"width: calc(50% + 1in); border-collapse: collapse\"><tr><td style=\"padding: 0\">t</td></tr></table>");
		Assert.assertTrue(xml, xml.contains("<w:gridCol w:w=\"5040\"/>"));
		xml = convert("<table style=\"margin-left: calc(36pt + 0pt)\"><tr><td style=\"padding-left: calc(6pt + 6pt)\">t</td></tr></table>");
		Assert.assertTrue(xml, xml.contains("<w:tblInd w:w=\"720\" w:type=\"dxa\"/>"));
		Assert.assertTrue(xml, xml.contains("<w:left w:w=\"240\" w:type=\"dxa\"/>"));
	}

	private static void assertContains(String expected, String xml) {
		Assert.assertTrue(expected + " in " + xml, xml.contains(expected));
	}

	private static String in3inCell(String style) throws Exception {
		return convert("<table style=\"border-collapse: collapse\"><tr><td style=\"width: 3in; padding: 0\">"
				+ "<p style=\"" + style + "\">t</p></td></tr></table>");
	}

	private static void assertSame(String property, String value, String plain) throws Exception {
		Assert.assertEquals(property + ": " + value, p(property + ": " + plain), p(property + ": " + value));
	}

	private static String p(String style) throws Exception {
		return convert("<p style=\"" + style + "\">t</p>");
	}

	private static String sz(String xml) {
		Matcher m = Pattern.compile("<w:sz w:val=\"(\\d+)\"/>").matcher(xml);
		return m.find() ? m.group(1) : null;
	}

	/** The content, and the numbering part, which has a list's indents */
	private static String convert(String body) throws Exception {
		return convert(docx(DEFAULT_SIZE), body);
	}

	/** A docx whose default size is this many half-points */
	private static WordprocessingMLPackage docx(int defaultSize) throws Exception {
		WordprocessingMLPackage pkg = WordprocessingMLPackage.createPackage();
		pkg.getMainDocumentPart().getStyleDefinitionsPart().getJaxbElement().getDocDefaults()
				.getRPrDefault().getRPr().getSz().setVal(BigInteger.valueOf(defaultSize));
		return pkg;
	}

	private static String convert(WordprocessingMLPackage pkg, String body) throws Exception {
		XHTMLImporterImpl importer = new XHTMLImporterImpl(pkg);
		importer.setTextWidth(TEXT_WIDTH);
		List<Object> content = importer.convert("<html xmlns=\"http://www.w3.org/1999/xhtml\">"
				+ "<head><style>body { margin: 0 }</style></head><body>" + body + "</body></html>", null);
		StringBuilder sb = new StringBuilder();
		for (Object o : content) sb.append(XmlUtils.marshaltoString(o, true, false));
		if (pkg.getMainDocumentPart().getNumberingDefinitionsPart() != null) {
			sb.append(XmlUtils.marshaltoString(pkg.getMainDocumentPart().getNumberingDefinitionsPart().getJaxbElement(), true, false));
		}
		return sb.toString();
	}
}
