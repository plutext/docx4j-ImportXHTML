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

import java.util.Collections;
import java.util.List;

import org.docx4j.XmlUtils;
import org.docx4j.convert.in.xhtml.XHTMLImporterImpl;
import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.junit.Assert;
import org.junit.Assume;
import org.junit.Test;

import com.openhtmltopdf.css.constants.CSSName;

/**
 * page-break-before and page-break-after give a page break, w:pageBreakBefore or w:keepNext.
 * From openhtmltopdf 1.1.107, they are shorthands for break-before and break-after, which the
 * importer reads them by; before, every convert threw a NullPointerException (#120).
 * PageBreakInsideTest has page-break-inside.
 */
public class PageBreakTest {

	private static final String PAGE_BREAK = "<w:br w:type=\"page\"/>";

	@Test
	public void issue120() throws Exception {
		List<Object> content = new XHTMLImporterImpl(WordprocessingMLPackage.createPackage()).convert(
				"<html xmlns=\"http://www.w3.org/1999/xhtml\"><head><title>Minimal reproducer</title></head>"
				+ "<body><p>One plain paragraph.</p></body></html>", null);
		String xml = marshal(content);
		Assert.assertTrue(xml, xml.contains("One plain paragraph."));
		Assert.assertFalse(xml, xml.contains(PAGE_BREAK) || xml.contains("pageBreakBefore") || xml.contains("keepNext"));
	}

	@Test
	public void beforeAParagraph() throws Exception {
		String xml = convert("<p>FIRST</p><p style=\"page-break-before: always\">SECOND</p>");
		Assert.assertEquals(xml, 1, count(xml, "<w:pageBreakBefore/>"));
		Assert.assertTrue(xml, between(xml, "FIRST", "<w:pageBreakBefore/>", "SECOND"));
	}

	@Test
	public void beforeAndAfterADiv() throws Exception {
		String xml = convert("<p>FIRST</p><div style=\"page-break-before: always; page-break-after: always\"><p>IN THE DIV</p></div><p>LAST</p>");
		Assert.assertEquals(xml, 2, count(xml, PAGE_BREAK));
		Assert.assertTrue(xml, between(xml, "FIRST", PAGE_BREAK, "IN THE DIV"));
		Assert.assertTrue(xml, between(xml, "IN THE DIV", PAGE_BREAK, "LAST"));
	}

	@Test
	public void afterAvoid() throws Exception {
		String xml = convert("<p style=\"page-break-after: avoid\">KEEP</p><p>NEXT</p>");
		Assert.assertEquals(xml, 1, count(xml, "<w:keepNext/>"));
		Assert.assertTrue(xml, xml.indexOf("<w:keepNext/>") < xml.indexOf("KEEP"));
	}

	@Test
	@SuppressWarnings("deprecation")
	public void whiteListWithoutPageBreaks() throws Exception {
		// page-break-before off the white-list gave the same NullPointerException, on any openhtmltopdf
		XHTMLImporterImpl.setCssWhiteList(Collections.singleton("color"));
		try {
			String xml = convert("<div style=\"page-break-before: always\"><p>IN THE DIV</p></div>");
			Assert.assertTrue(xml, xml.contains("IN THE DIV"));
			Assert.assertFalse(xml, xml.contains(PAGE_BREAK));
		} finally {
			XHTMLImporterImpl.setCssWhiteList(null);
		}
	}

	@Test
	public void cssFragmentationSpellings() throws Exception {
		// openhtmltopdf before 1.1.107 takes only auto and column for break-before and break-after
		Assume.assumeTrue("openhtmltopdf before 1.1.107", CSSName.getByPropertyName("break-inside") != null);
		String xml = convert("<p style=\"break-before: page\">PAGE</p>"
				+ "<div style=\"break-after: page\"><p>IN THE DIV</p></div>"
				+ "<p style=\"break-inside: avoid-page\">AVOID PAGE</p>"
				+ "<p style=\"break-after: column\">COLUMN</p><p>LAST</p>");
		Assert.assertEquals(xml, 1, count(xml, "<w:pageBreakBefore/>"));
		Assert.assertTrue(xml, xml.indexOf("<w:pageBreakBefore/>") < xml.indexOf("PAGE"));
		Assert.assertEquals(xml, 1, count(xml, PAGE_BREAK));
		Assert.assertTrue(xml, between(xml, "IN THE DIV", PAGE_BREAK, "AVOID PAGE"));
		Assert.assertEquals(xml, 1, count(xml, "<w:keepLines/>"));
		Assert.assertTrue(xml, between(xml, PAGE_BREAK, "<w:keepLines/>", "AVOID PAGE"));
	}

	private static String convert(String body) throws Exception {
		return marshal(new XHTMLImporterImpl(WordprocessingMLPackage.createPackage()).convert(
				"<html xmlns=\"http://www.w3.org/1999/xhtml\"><body>" + body + "</body></html>", null));
	}

	private static boolean between(String s, String before, String sub, String after) {
		int i = s.indexOf(sub, s.indexOf(before));
		return s.indexOf(before) >= 0 && i >= 0 && i < s.indexOf(after);
	}

	private static int count(String s, String sub) {
		int n = 0;
		for (int i = s.indexOf(sub); i >= 0; i = s.indexOf(sub, i + 1)) n++;
		return n;
	}

	private static String marshal(List<Object> content) {
		StringBuilder sb = new StringBuilder();
		for (Object o : content) sb.append(XmlUtils.marshaltoString(o, true, true));
		return sb.toString();
	}
}
