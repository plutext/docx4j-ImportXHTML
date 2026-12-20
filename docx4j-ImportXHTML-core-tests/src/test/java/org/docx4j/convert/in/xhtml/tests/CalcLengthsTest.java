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
 * <p>A length comes out the same in calc() as outside it (D4): em, ex, rem and % as docx4j takes
 * them, so for font-size, of the docx's medium (11pt in a docx docx4j creates), and for other
 * properties, 1em as 16px.  A % in calc() for a property other than font-size is left out (D6).
 * The viewport, which vw and the like are of, is the width the HTML is laid out at.</p>
 */
public class CalcLengthsTest {

	/** 5in, with no body margin: the viewport */
	private static final int TEXT_WIDTH = 7200;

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

	@Test
	public void paragraph() throws Exception {
		assertSame("margin-left", "calc(0.5in + 18pt)", "54pt");
		assertSame("margin-left", "calc(2em + 0pt)", "2em");
		assertSame("margin-top", "calc(6pt + 6pt)", "12pt");
		assertSame("margin-bottom", "max(6pt, 12pt)", "12pt");
		assertSame("line-height", "calc(12pt + 6pt)", "0.25in"); // docx4j's LineSpacing doesn't read pt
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

	/**
	 * Its base is the containing block's width, which isn't known where docx4j reads it (D6).
	 * The property is left out, so the paragraph takes its style's: openhtmltopdf 1.1's parser
	 * dropped the declaration instead, so a p's margin-top was the default stylesheet's 1em.
	 */
	@Test
	public void percentInCalcLeftOut() throws Exception {
		assertSame("margin-left", "calc(10% + 1pt)", "0");
		String xml = p("margin-top: calc(10% + 1pt)");
		Assert.assertTrue(xml, xml.contains("<w:spacing w:after=\"269\"/>"));
		Assert.assertEquals("29", sz(p("font-size: calc(150% - 2pt)")));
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
		WordprocessingMLPackage pkg = WordprocessingMLPackage.createPackage();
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
