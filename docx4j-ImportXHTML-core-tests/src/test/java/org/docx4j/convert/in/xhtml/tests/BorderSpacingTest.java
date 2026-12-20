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

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.docx4j.XmlUtils;
import org.docx4j.convert.in.xhtml.XHTMLImporterImpl;
import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.junit.Assert;
import org.junit.Test;

/**
 * Columns in the separate-borders model (CR-010 phase 3), a table that isn't
 * border-collapse: collapse.  Word draws each cell as wide as its w:tcW, and leaves twice
 * w:tblCellSpacing, one border-spacing, between cells and at the table's edges, outside them.
 * openhtmltopdf steps each column by its cell plus one border-spacing.  So w:tcW is the step less
 * one border-spacing, and w:gridCol is what Word's re-save writes for those cells: the grid's
 * lines run through the middle of each gap, so a middle column is its cell plus one
 * border-spacing, and the first and last one and a half (CR-010 §2.6, phase 0).  Before, both
 * were the step, and Word drew a table one border-spacing a column too wide.
 */
public class BorderSpacingTest {

	private static final String TD = "<td style=\"border:1px solid black\">";
	private static final String ROW = "<tr>" + TD + "a</td>" + TD + "b</td>" + TD + "c</td></tr>";
	private static final String SEPARATE = "border-spacing:10pt;border:1px solid black";

	/** Phase 0's case 1, which Word drew 4.99in wide */
	@Test
	public void setWidth() throws Exception {
		String xml = convert("<table style=\"width:5in;" + SEPARATE + "\">" + ROW + "</table>");
		Assert.assertTrue(xml, xml.contains("<w:tblCellSpacing w:w=\"100\" w:type=\"dxa\"/>"));
		Assert.assertEquals(xml, list(2070, 2229, 2071), tcW(xml));
		Assert.assertEquals(xml, list(2370, 2429, 2371), gridCol(xml));
		// as Word draws it: the cells, four border-spacings and the table's 1px borders, 5in
		int cells = 0;
		for (int w : tcW(xml)) cells += w;
		Assert.assertEquals(xml, 7200, cells + 4 * 200 + 2 * 15);
	}

	/** openhtmltopdf's default, 2px, which every table not collapsed has */
	@Test
	public void defaultSpacing() throws Exception {
		String xml = convert("<table>" + ROW + "</table>");
		Assert.assertTrue(xml, xml.contains("<w:tblCellSpacing w:w=\"15\" w:type=\"dxa\"/>"));
		assertGrid(xml, 30);
		xml = convert("<table border=\"1\" style=\"width:5in\"><tr><td>a</td><td>b</td><td>c</td></tr></table>");
		assertGrid(xml, 30);
	}

	@Test
	public void autoAndPercentWidths() throws Exception {
		assertGrid(convert("<table style=\"" + SEPARATE + "\"><tr>" + TD + "alpha</td>" + TD + "b</td>"
				+ TD + "gamma delta</td></tr></table>"), 200);
		assertGrid(convert("<table style=\"width:100%;" + SEPARATE + "\">" + ROW + "</table>"), 200);
	}

	/** The column takes the gaps at both edges */
	@Test
	public void oneColumn() throws Exception {
		String xml = convert("<table style=\"" + SEPARATE + "\"><tr>" + TD + "x</td></tr></table>");
		Assert.assertEquals(xml, 1, gridCol(xml).size());
		Assert.assertEquals(xml, tcW(xml).get(0) + 400, (int)gridCol(xml).get(0));
	}

	/** A spanned cell's w:tcW is auto, as before */
	@Test
	public void colspan() throws Exception {
		String xml = convert("<table style=\"width:5in;" + SEPARATE + "\"><tr><td colspan=\"2\" style=\"border:1px solid black\">ab</td>"
				+ TD + "c</td></tr>" + ROW + "</table>");
		Assert.assertTrue(xml, xml.contains("<w:tcW w:w=\"0\" w:type=\"auto\"/>"));
		Assert.assertEquals(xml, list(2370, 2429, 2371), gridCol(xml));
		Assert.assertEquals(xml, list(2071, 2070, 2229, 2071), tcW(xml));
	}

	/** Collapsed borders have no spacing: each w:tcW is its w:gridCol */
	@Test
	public void collapsed() throws Exception {
		String xml = convert("<table style=\"width:5in;border-collapse:collapse\">" + ROW + "</table>");
		Assert.assertEquals(xml, gridCol(xml), tcW(xml));
	}

	/** Each w:gridCol is its cell's w:tcW and one border-spacing, the first and last one and a half */
	private static void assertGrid(String xml, int spacing) {
		List<Integer> tcW = tcW(xml);
		List<Integer> grid = gridCol(xml);
		Assert.assertEquals(xml, grid.size(), tcW.size());
		for (int i = 0; i < grid.size(); i++) {
			int edges = (i == 0 ? spacing / 2 : 0) + (i == grid.size() - 1 ? spacing / 2 : 0);
			Assert.assertEquals(i + ": " + xml, tcW.get(i) + spacing + edges, (int)grid.get(i));
		}
	}

	private static List<Integer> tcW(String xml) {
		return widths(xml, "<w:tcW w:w=\"(\\d+)\" w:type=\"dxa\"/>");
	}

	private static List<Integer> gridCol(String xml) {
		return widths(xml, "<w:gridCol w:w=\"(\\d+)\"/>");
	}

	private static List<Integer> widths(String xml, String regex) {
		List<Integer> widths = new ArrayList<>();
		Matcher m = Pattern.compile(regex).matcher(xml);
		while (m.find()) widths.add(Integer.valueOf(m.group(1)));
		return widths;
	}

	private static List<Integer> list(Integer... widths) {
		return java.util.Arrays.asList(widths);
	}

	private static String convert(String body) throws Exception {
		List<Object> content = new XHTMLImporterImpl(WordprocessingMLPackage.createPackage()).convert(
				"<html xmlns=\"http://www.w3.org/1999/xhtml\"><body>" + body + "</body></html>", null);
		StringBuilder sb = new StringBuilder();
		for (Object o : content) sb.append(XmlUtils.marshaltoString(o, true, false));
		return sb.toString();
	}
}
