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

import org.docx4j.XmlUtils;
import org.docx4j.convert.in.xhtml.XHTMLImporterImpl;
import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.junit.Assert;
import org.junit.Test;

/**
 * A &lt;style&gt; element in the body (CR-010).  openhtmltopdf 1.1.x read &lt;style&gt; only in
 * the head, and laid one in the body out as text, so its CSS came out as a paragraph of the
 * docx.  From 1.2.0, its CSS applies to the whole document, as a browser's does, and it isn't
 * laid out.
 */
public class StyleInBodyTest {

	private static final String STYLE = "<style>.x { color: #ff0000 }</style>";

	@Test
	public void appliedNotText() throws Exception {
		String xml = convert("<p>before</p>" + STYLE + "<p class=\"x\">after</p>");
		Assert.assertFalse(xml, xml.contains("color: #ff0000"));
		Assert.assertEquals(xml, 2, count(xml, "</w:p>"));
		Assert.assertTrue(xml, red(xml, "after"));
		Assert.assertFalse(xml, red(xml, "before"));
	}

	/** It applies to the content before it too, as in a browser. */
	@Test
	public void appliesBeforeIt() throws Exception {
		String xml = convert("<p class=\"x\">before</p>" + STYLE);
		Assert.assertFalse(xml, xml.contains("color: #ff0000"));
		Assert.assertEquals(xml, 1, count(xml, "</w:p>"));
		Assert.assertTrue(xml, red(xml, "before"));
	}

	@Test
	public void inBlocksCellsAndRuns() throws Exception {
		String xml = convert("<div>" + STYLE + "<p class=\"x\">DIV</p></div>"
				+ "<table><tr><td>" + STYLE + "<p class=\"x\">CELL</p></td></tr></table>"
				+ "<ul><li>" + STYLE + "<span class=\"x\">ITEM</span></li></ul>"
				+ "<p>run <span>" + STYLE + "</span><span class=\"x\">SPAN</span></p>");
		Assert.assertFalse(xml, xml.contains("color: #ff0000"));
		for (String text : new String[] {"DIV", "CELL", "ITEM", "SPAN"}) {
			Assert.assertTrue(text + ": " + xml, red(xml, text));
		}
	}

	/** Whether the run holding text has w:color FF0000 */
	private static boolean red(String xml, String text) {
		int t = xml.indexOf(">" + text + "<");
		return t >= 0 && xml.substring(xml.lastIndexOf("<w:r>", t), t).contains("<w:color w:val=\"FF0000\"/>");
	}

	private static String convert(String body) throws Exception {
		return marshal(new XHTMLImporterImpl(WordprocessingMLPackage.createPackage()).convert(
				"<html xmlns=\"http://www.w3.org/1999/xhtml\"><body>" + body + "</body></html>", null));
	}

	private static int count(String s, String sub) {
		int n = 0;
		for (int i = s.indexOf(sub); i >= 0; i = s.indexOf(sub, i + 1)) n++;
		return n;
	}

	private static String marshal(List<Object> content) {
		StringBuilder sb = new StringBuilder();
		for (Object o : content) sb.append(XmlUtils.marshaltoString(o, true, false));
		return sb.toString();
	}
}
