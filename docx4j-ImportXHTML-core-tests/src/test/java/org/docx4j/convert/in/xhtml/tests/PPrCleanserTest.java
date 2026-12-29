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

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.Collections;
import java.util.List;

import org.docx4j.XmlUtils;
import org.docx4j.convert.in.xhtml.XHTMLImporterImpl;
import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.wml.P;
import org.docx4j.wml.PPrBase.Spacing;
import org.docx4j.wml.Style;
import org.junit.Assert;
import org.junit.Test;

/**
 * Direct formatting which the paragraph's style already gives is dropped (PPrCleanser): w:line
 * only together with its w:lineRule, since the same number is another height under another
 * rule, 360 being 1.5 lines (auto) or 18pt (atLeast, exact) (CR-011 D4).
 *
 * The cleanser is reached for the text before a nested block, in a block with a class, so that's
 * what is converted here; a plain p with a class isn't cleansed (CR-011 §2.3).
 */
public class PPrCleanserTest {

	@Test
	public void lengthOverMultiple() throws Exception {
		// was no w:spacing at all, so the style's 1.5 lines
		Assert.assertEquals("line=360 atLeast", spacing("before=0 after=0 line=360 lineRule=auto", "line-height: 18pt"));
		Assert.assertEquals("no w:lineRule is auto",
				"line=360 atLeast", spacing("before=0 after=0 line=360", "line-height: 18pt"));
	}

	@Test
	public void multipleOverLength() throws Exception {
		Assert.assertEquals("line=360 auto", spacing("before=0 after=0 line=360 lineRule=atLeast", "line-height: 1.5"));
		Assert.assertEquals("line=360 auto", spacing("before=0 after=0 line=360 lineRule=exact", "line-height: 1.5"));
	}

	@Test
	public void atLeastOverExact() throws Exception {
		Assert.assertEquals("line=360 atLeast", spacing("before=0 after=0 line=360 lineRule=exact", "line-height: 18pt"));
	}

	@Test
	public void sameAsTheStyle() throws Exception {
		Assert.assertNull(spacing("before=0 after=0 line=360 lineRule=auto", "line-height: 1.5"));
		Assert.assertNull(spacing("before=0 after=0 line=360", "line-height: 1.5"));
		Assert.assertNull(spacing("before=0 after=0 line=360 lineRule=atLeast", "line-height: 18pt"));
	}

	/**
	 * Where w:line goes, its w:lineRule goes too, whatever else w:spacing has.
	 */
	@Test
	public void noLoneRule() throws Exception {
		Assert.assertEquals("before=0", spacing("before=120 after=0 line=360 lineRule=auto", "line-height: 1.5"));
		Assert.assertEquals("before=0", spacing("before=120 after=0 line=360 lineRule=atLeast", "line-height: 18pt"));
	}

	/**
	 * With a CSS white list, a paragraph can have no w:spacing to cleanse.
	 */
	@Test
	public void noSpacing() throws Exception {
		XHTMLImporterImpl.setCssWhiteList(Collections.singleton("text-align"));
		try {
			Assert.assertNull(spacing("before=0 after=0 line=360 lineRule=auto", "line-height: 18pt"));
		} finally {
			XHTMLImporterImpl.setCssWhiteList(null);
		}
	}

	/**
	 * @param style the w:spacing of the paragraph style A, without its w: prefixes and quotes
	 * @return the w:spacing of the text before the nested block, or null if it has none
	 */
	private static String spacing(String style, String css) throws Exception {
		WordprocessingMLPackage pkg = WordprocessingMLPackage.createPackage();
		pkg.getMainDocumentPart().getStyleDefinitionsPart().getJaxbElement().getStyle().add(
				(Style)XmlUtils.unmarshalString("<w:style xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\""
				+ " w:type=\"paragraph\" w:customStyle=\"1\" w:styleId=\"A\"><w:name w:val=\"A\"/><w:pPr><w:spacing "
				+ style.replaceAll("(\\w+)=(\\w+)", "w:$1=\"$2\"") + "/></w:pPr></w:style>"));
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		pkg.save(out);
		pkg = WordprocessingMLPackage.load(new ByteArrayInputStream(out.toByteArray()));

		List<Object> content = new XHTMLImporterImpl(pkg).convert("<html xmlns=\"http://www.w3.org/1999/xhtml\"><body>"
				+ "<div class=\"A\" style=\"" + css + "\">a<p>b</p></div></body></html>", null);
		P p = (P)content.get(0);
		String xml = XmlUtils.marshaltoString(p);
		Assert.assertTrue(xml, xml.contains(">a</w:t>"));
		Assert.assertEquals(xml, "A", p.getPPr().getPStyle().getVal());

		Spacing spacing = p.getPPr().getSpacing();
		if (spacing == null) return null;
		StringBuilder sb = new StringBuilder();
		if (spacing.getBefore() != null) sb.append(" before=").append(spacing.getBefore());
		if (spacing.getAfter() != null) sb.append(" after=").append(spacing.getAfter());
		if (spacing.getLine() != null) sb.append(" line=").append(spacing.getLine());
		if (spacing.getLineRule() != null) sb.append(' ').append(spacing.getLineRule().value());
		return sb.toString().trim();
	}
}
