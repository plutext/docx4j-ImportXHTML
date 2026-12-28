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
import java.math.BigInteger;
import java.util.List;

import org.docx4j.TraversalUtil;
import org.docx4j.XmlUtils;
import org.docx4j.convert.in.xhtml.XHTMLImporterImpl;
import org.docx4j.finders.ClassFinder;
import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.openpackaging.parts.WordprocessingML.MainDocumentPart;
import org.docx4j.openpackaging.parts.WordprocessingML.StyleDefinitionsPart;
import org.docx4j.wml.HpsMeasure;
import org.docx4j.wml.R;
import org.docx4j.wml.RPr;
import org.junit.Assert;
import org.junit.Test;

/**
 * CSS font-size: medium is the docx's default text size, as docx4j's DocumentDefaults gives it:
 * the size its w:rPrDefault states; where that states none, the standard's 10pt; where there is
 * no w:rPrDefault, or no styles part, Word's 12pt.  A docx with no styles part converts, and
 * doesn't get one.
 */
public class DocumentDefaultsTest {

	private static final String HTML = "<html xmlns=\"http://www.w3.org/1999/xhtml\"><body>"
			+ "<p>plain</p>"
			+ "<p style=\"font-size: 2em\">double</p>"
			+ "<p class=\"Title\">titled</p>"
			+ "</body></html>";

	@Test
	public void statedSize() throws Exception {
		WordprocessingMLPackage pkg = WordprocessingMLPackage.createPackage();
		// not createPackage()'s own size, which is 11pt or 12pt by docx4j version (its CR-103)
		RPr rPr = pkg.getMainDocumentPart().getStyleDefinitionsPart().getJaxbElement().getDocDefaults().getRPrDefault().getRPr();
		HpsMeasure size = new HpsMeasure();
		size.setVal(BigInteger.valueOf(26));
		rPr.setSz(size);
		rPr.setSzCs(size);
		pkg = reload(pkg);
		List<Object> content = new XHTMLImporterImpl(pkg).convert(HTML, null);
		Assert.assertEquals(26, sz(content, "plain"));
		Assert.assertEquals(52, sz(content, "double"));
	}

	@Test
	public void rPrDefaultWithoutSize() throws Exception {
		WordprocessingMLPackage pkg = WordprocessingMLPackage.createPackage();
		RPr rPr = pkg.getMainDocumentPart().getStyleDefinitionsPart().getJaxbElement().getDocDefaults().getRPrDefault().getRPr();
		rPr.setSz(null);
		rPr.setSzCs(null);
		pkg = reload(pkg);
		List<Object> content = new XHTMLImporterImpl(pkg).convert(HTML, null);
		Assert.assertEquals(20, sz(content, "plain"));
		Assert.assertEquals(40, sz(content, "double"));
	}

	@Test
	public void noDocDefaults() throws Exception {
		WordprocessingMLPackage pkg = WordprocessingMLPackage.createPackage();
		pkg.getMainDocumentPart().getStyleDefinitionsPart().getJaxbElement().setDocDefaults(null);
		pkg = reload(pkg);
		List<Object> content = new XHTMLImporterImpl(pkg).convert(HTML, null);
		Assert.assertEquals(24, sz(content, "plain"));
		Assert.assertEquals(48, sz(content, "double"));
	}

	@Test
	public void noStylesPart() throws Exception {
		WordprocessingMLPackage pkg = WordprocessingMLPackage.createPackage();
		MainDocumentPart mdp = pkg.getMainDocumentPart();
		StyleDefinitionsPart sdp = mdp.getStyleDefinitionsPart();
		mdp.getRelationshipsPart().removePart(sdp.getPartName());
		pkg = reload(pkg);
		Assert.assertNull(pkg.getMainDocumentPart().getStyleDefinitionsPart());

		// before, a NullPointerException in stylesToCSS
		List<Object> content = new XHTMLImporterImpl(pkg).convert(HTML, null);
		Assert.assertEquals(24, sz(content, "plain"));
		Assert.assertEquals(48, sz(content, "double"));
		Assert.assertNotNull(text(content, "titled"));
		Assert.assertNull("no styles part added", pkg.getMainDocumentPart().getStyleDefinitionsPart());
	}

	private static WordprocessingMLPackage reload(WordprocessingMLPackage pkg) throws Exception {
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		pkg.save(out);
		return WordprocessingMLPackage.load(new ByteArrayInputStream(out.toByteArray()));
	}

	/**
	 * @return the w:sz of the run whose text is text
	 */
	private static int sz(List<Object> content, String text) {
		R r = text(content, text);
		Assert.assertNotNull(text, r);
		Assert.assertNotNull(text + ": no w:sz in " + XmlUtils.marshaltoString(r), r.getRPr().getSz());
		return r.getRPr().getSz().getVal().intValue();
	}

	private static R text(List<Object> content, String text) {
		ClassFinder finder = new ClassFinder(R.class);
		new TraversalUtil(content, finder);
		for (Object o : finder.results) {
			R r = (R)o;
			if (XmlUtils.marshaltoString(r).contains(">" + text + "</w:t>")) return r;
		}
		return null;
	}
}
