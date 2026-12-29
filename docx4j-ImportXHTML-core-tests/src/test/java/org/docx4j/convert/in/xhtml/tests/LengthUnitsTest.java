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
 * What each CSS unit is written as, in each property docx4j converts (CR-011 D6).  The readings are
 * docx4j 17.3.10's (its CR-102), as measured in Word's own HTML import: the absolute units exactly;
 * 1em a fixed 12pt and 1ex 6pt, except in font-size, where em, ex and % are of the docx's default
 * size; rem of that size in every property; and a line-height with a unit a minimum (atLeast), while
 * a % or a number is a multiple (auto).  A change on either side shows here.
 *
 * <p>For calc() and the units docx4j doesn't read, see CalcLengthsTest; for table widths, cell
 * margins and borders, which come from the layout, CssLengthsTest.</p>
 */
public class LengthUnitsTest {

	/** 5in */
	private static final int TEXT_WIDTH = 7200;

	/** The docx's default size, 11pt, in half-points: stated, since createPackage()'s may change */
	private static final int DEFAULT_SIZE = 22;

	/** One length in each unit, and its twips, outside font-size and line-height */
	private static final String[][] TWIPS = {
			{"2in", "2880"}, {"2cm", "1134"}, {"10mm", "567"}, {"24pt", "480"}, {"3pc", "720"}, {"24px", "360"},
			{"2em", "480"}, {"2ex", "240"}, {"2rem", "440"}, {"0.5pt", "10"}, {"0", "0"}};

	@Test
	public void lineHeightWithAUnit() throws Exception {
		String[][] cases = {{"0.25in", "360"}, {"1cm", "567"}, {"6mm", "340"}, {"18pt", "360"}, {"1.5pc", "360"},
				{"24px", "360"}, {"1.5em", "360"}, {"2ex", "240"}, {"1.5rem", "330"}};
		for (String[] c : cases) {
			assertContains(c[0], "w:line=\"" + c[1] + "\" w:lineRule=\"atLeast\"", p("line-height: " + c[0]));
		}
	}

	@Test
	public void lineHeightMultiple() throws Exception {
		String[][] cases = {{"150%", "360"}, {"100%", "240"}, {"1.5", "360"}, {"1", "240"}};
		for (String[] c : cases) {
			assertContains(c[0], "w:line=\"" + c[1] + "\" w:lineRule=\"auto\"", p("line-height: " + c[0]));
		}
	}

	/** So the rule goes with the number, where the paragraph inherits both */
	@Test
	public void lineHeightInherited() throws Exception {
		assertContains("0.25in", "w:line=\"360\" w:lineRule=\"atLeast\"",
				convert("<div style=\"line-height: 0.25in\"><p>t</p></div>"));
		assertContains("1.5", "w:line=\"360\" w:lineRule=\"auto\"",
				convert("<div style=\"line-height: 1.5\"><p>t</p></div>"));
	}

	@Test
	public void indents() throws Exception {
		for (String[] c : TWIPS) {
			assertContains("margin-left: " + c[0], "<w:ind w:left=\"" + c[1] + "\"/>", p("margin-left: " + c[0]));
			assertContains("padding-left: " + c[0], "<w:ind w:left=\"" + c[1] + "\"/>", p("padding-left: " + c[0]));
		}
		assertContains("-1cm", "<w:ind w:left=\"-567\"/>", p("margin-left: -1cm"));
		assertContains("-1rem", "<w:ind w:left=\"-220\"/>", p("margin-left: -1rem"));
	}

	@Test
	public void spaceBeforeAndAfter() throws Exception {
		for (String[] c : TWIPS) {
			assertContains("margin-top: " + c[0], "w:before=\"" + c[1] + "\"", p("margin-top: " + c[0]));
			assertContains("margin-bottom: " + c[0], "w:after=\"" + c[1] + "\"", p("margin-bottom: " + c[0]));
		}
	}

	@Test
	public void letterSpacing() throws Exception {
		String[][] cases = {{"0.1in", "144"}, {"0.1cm", "57"}, {"1mm", "57"}, {"2pt", "40"}, {"0.1pc", "24"},
				{"2px", "30"}, {"0.1em", "24"}, {"0.1ex", "12"}, {"0.1rem", "22"}, {"-1pt", "-20"}};
		for (String[] c : cases) {
			assertContains(c[0], "<w:spacing w:val=\"" + c[1] + "\"/>", p("letter-spacing: " + c[0]));
		}
	}

	/** In half-points, rounded to the nearest: 13px is 9.75pt */
	@Test
	public void fontSize() throws Exception {
		String[][] cases = {{"0.25in", "36"}, {"1cm", "57"}, {"5mm", "28"}, {"15pt", "30"}, {"1.5pc", "36"},
				{"20px", "30"}, {"13px", "20"}, {"1.5em", "33"}, {"2ex", "22"}, {"2rem", "44"}, {"150%", "33"}};
		for (String[] c : cases) {
			Assert.assertEquals(c[0], c[1], sz(p("font-size: " + c[0])));
			Assert.assertEquals(c[0], c[1], sz(convert("<p><span style=\"font-size: " + c[0] + "\">t</span></p>")));
		}
	}

	/** Only rem, and for font-size em, ex and %, follow the docx's default size */
	@Test
	public void anotherDefaultSize() throws Exception {
		String[][] indents = {{"2rem", "560"}, {"2em", "480"}, {"2ex", "240"}, {"24pt", "480"}};
		for (String[] c : indents) {
			assertContains(c[0], "<w:ind w:left=\"" + c[1] + "\"/>", convert(28, "<p style=\"margin-left: " + c[0] + "\">t</p>"));
		}
		String[][] lines = {{"1.5rem", "420"}, {"1.5em", "360"}, {"18pt", "360"}};
		for (String[] c : lines) {
			assertContains(c[0], "w:line=\"" + c[1] + "\" w:lineRule=\"atLeast\"",
					convert(28, "<p style=\"line-height: " + c[0] + "\">t</p>"));
		}
		String[][] sizes = {{"2rem", "56"}, {"1.5em", "42"}, {"2ex", "28"}, {"150%", "42"}, {"15pt", "30"}};
		for (String[] c : sizes) {
			Assert.assertEquals(c[0], c[1], sz(convert(28, "<p style=\"font-size: " + c[0] + "\">t</p>")));
		}
	}

	/**
	 * openhtmltopdf's parser drops a declaration in any other unit, so the one before it stands.  If a
	 * later openhtmltopdf reads one of these, this fails: docx4j wouldn't know its unit code, and would
	 * write nothing, so CssLengths would have to resolve it, as it does ch and vw (CR-010).
	 */
	@Test
	public void unitsNotRead() throws Exception {
		for (String unit : new String[] {"Q", "lh", "rlh", "cap", "ic", "rch", "rex", "vi", "vb", "svw", "lvw", "dvw",
				"svh", "lvh", "dvh", "cqw"}) {
			for (String[] c : new String[][] {{"margin-left", "36pt"}, {"margin-top", "36pt"}, {"line-height", "18pt"},
					{"letter-spacing", "2pt"}, {"font-size", "15pt"}}) {
				String before = c[0] + ": " + c[1];
				Assert.assertEquals(c[0] + ": 2" + unit, p(before), p(before + "; " + c[0] + ": 2" + unit));
			}
		}
	}

	private static void assertContains(String css, String expected, String xml) {
		Assert.assertTrue(css + ": " + expected + " in " + xml, xml.contains(expected));
	}

	private static String p(String style) throws Exception {
		return convert("<p style=\"" + style + "\">t</p>");
	}

	private static String sz(String xml) {
		Matcher m = Pattern.compile("<w:sz w:val=\"(\\d+)\"/>").matcher(xml);
		return m.find() ? m.group(1) : null;
	}

	private static String convert(String body) throws Exception {
		return convert(DEFAULT_SIZE, body);
	}

	private static String convert(int defaultSize, String body) throws Exception {
		WordprocessingMLPackage pkg = WordprocessingMLPackage.createPackage();
		pkg.getMainDocumentPart().getStyleDefinitionsPart().getJaxbElement().getDocDefaults()
				.getRPrDefault().getRPr().getSz().setVal(BigInteger.valueOf(defaultSize));
		XHTMLImporterImpl importer = new XHTMLImporterImpl(pkg);
		importer.setTextWidth(TEXT_WIDTH);
		List<Object> content = importer.convert("<html xmlns=\"http://www.w3.org/1999/xhtml\">"
				+ "<head><style>body { margin: 0 }</style></head><body>" + body + "</body></html>", null);
		StringBuilder sb = new StringBuilder();
		for (Object o : content) sb.append(XmlUtils.marshaltoString(o, true, false));
		return sb.toString();
	}
}
