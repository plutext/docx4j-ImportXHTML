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
import java.util.Map;

import org.docx4j.XmlUtils;
import org.docx4j.convert.in.xhtml.DivToSdt;
import org.docx4j.convert.in.xhtml.XHTMLImporterImpl;
import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.wml.CTBookmark;
import org.docx4j.wml.CTMarkupRange;
import org.docx4j.wml.P;
import org.docx4j.wml.PPr;
import org.docx4j.wml.SdtBlock;
import org.docx4j.wml.Tbl;
import org.docx4j.wml.Tc;
import org.docx4j.wml.Tr;
import org.junit.Assert;
import org.junit.Test;
import org.w3c.dom.Element;

/**
 * Word reads a table followed at once by another (with at most bookmarks between them) as
 * one table, so the importer writes what Word's own HTML import writes between them: an
 * empty paragraph whose mark is hidden, which keeps them two and shows no empty line.
 */
public class TableSeparatorTest {

	private static final String A = "<table border=\"1\"><tr><td>A</td></tr></table>";
	private static final String B = "<table border=\"1\"><tr><td>B</td></tr></table>";
	private static final String C = "<table border=\"1\"><tr><td>C</td></tr></table>";

	@Test
	public void backToBack() throws Exception {
		List<Object> content = convert(A + "\n " + B);
		Assert.assertEquals("tbl separator tbl", blocks(content));
		P separator = (P)content.get(1);
		Assert.assertTrue(separator.getContent().isEmpty());
		PPr pPr = separator.getPPr();
		Assert.assertTrue(pPr.getRPr().getVanish().isVal());
		pPr.setRPr(null);
		Assert.assertEquals("the mark's w:vanish is all the paragraph has",
				XmlUtils.marshaltoString(new PPr()), XmlUtils.marshaltoString(pPr));
	}

	@Test
	public void three() throws Exception {
		Assert.assertEquals("p tbl separator tbl separator tbl p", blocks(convert("<p>before</p>" + A + B + C + "<p>after</p>")));
	}

	@Test
	public void eachInADiv() throws Exception {
		Assert.assertEquals("tbl separator tbl", blocks(convert("<div>" + A + "</div><div>" + B + "</div>")));
	}

	@Test
	public void inACell() throws Exception {
		List<Object> content = convert("<table><tr><td>" + A + B + "</td></tr></table>");
		Tc tc = (Tc)XmlUtils.unwrap(((Tr)((Tbl)content.get(0)).getContent().get(0)).getContent().get(0));
		// a cell ends in a paragraph, an ordinary one
		Assert.assertEquals("tbl separator tbl p", blocks(tc.getContent()));
	}

	@Test
	public void bookmarksStayWithTheirTables() throws Exception {
		Assert.assertEquals("bookmarkStart tbl bookmarkEnd separator bookmarkStart tbl bookmarkEnd",
				blocks(convert(A.replace("<table", "<table id=\"a\"") + B.replace("<table", "<table id=\"b\""))));
	}

	@Test
	public void notWhereSomethingStandsBetween() throws Exception {
		Assert.assertEquals("tbl p tbl", blocks(convert(A + "<p>text</p>" + B)));
		Assert.assertEquals("tbl p tbl", blocks(convert(A + "<p></p>" + B))); // the author's
		Assert.assertEquals("tbl p tbl", blocks(convert(A + "<table border=\"1\"><caption>caption</caption><tr><td>B</td></tr></table>")));
	}

	@Test
	public void notBetweenContentControls() throws Exception {
		// a table in a content control and one outside it, or in another, are two already
		XHTMLImporterImpl importer = new XHTMLImporterImpl(WordprocessingMLPackage.createPackage());
		importer.setDivHandler(new DivToSdt());
		List<Object> content = importer.convert(html("<div>" + A + "</div><div>" + B + "</div>"), null);
		Assert.assertFalse(blocks(content), blocks(content).contains("separator"));
		for (Object o : content) {
			if (XmlUtils.unwrap(o) instanceof SdtBlock) {
				Assert.assertEquals("tbl", blocks(((SdtBlock)XmlUtils.unwrap(o)).getSdtContent().getContent()));
			}
		}
	}

	@Test
	public void hiddenWithAHiddenTable() throws Exception {
		XHTMLImporterImpl importer = new XHTMLImporterImpl(WordprocessingMLPackage.createPackage());
		importer.setDisplayNoneAsHidden(true);
		List<Object> content = importer.convert(html(A + B.replace("<table", "<table style=\"display: none\"")), null);
		Assert.assertEquals("tbl separator tbl", blocks(content));
		Map<Element, List<Object>> hidden = importer.getHiddenContent();
		Assert.assertEquals(1, hidden.size());
		// so a caller who removes the hidden table removes its separator too
		Assert.assertEquals("separator tbl", blocks(hidden.values().iterator().next()));
	}

	private static List<Object> convert(String body) throws Exception {
		return new XHTMLImporterImpl(WordprocessingMLPackage.createPackage()).convert(html(body), null);
	}

	private static String html(String body) {
		return "<html xmlns=\"http://www.w3.org/1999/xhtml\"><body>" + body + "</body></html>";
	}

	/**
	 * @return the blocks' kinds: tbl, p, separator (an empty paragraph whose mark is hidden),
	 * bookmarkStart, bookmarkEnd, sdt
	 */
	private static String blocks(List<Object> content) {
		StringBuilder sb = new StringBuilder();
		for (Object o : content) {
			o = XmlUtils.unwrap(o);
			if (sb.length()>0) sb.append(' ');
			if (o instanceof Tbl) {
				sb.append("tbl");
			} else if (o instanceof P) {
				P p = (P)o;
				boolean hiddenMark = p.getPPr()!=null && p.getPPr().getRPr()!=null
						&& p.getPPr().getRPr().getVanish()!=null;
				sb.append(hiddenMark && p.getContent().isEmpty() ? "separator" : "p");
			} else if (o instanceof CTBookmark) {
				sb.append("bookmarkStart");
			} else if (o instanceof CTMarkupRange) {
				sb.append("bookmarkEnd");
			} else if (o instanceof SdtBlock) {
				sb.append("sdt");
			} else {
				sb.append(o.getClass().getSimpleName());
			}
		}
		return sb.toString();
	}
}
