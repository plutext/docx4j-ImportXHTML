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

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.imageio.ImageIO;

import org.docx4j.UnitsOfMeasurement;
import org.docx4j.XmlUtils;
import org.docx4j.convert.in.xhtml.XHTMLImporterImpl;
import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/**
 * A CSS px is 1/96in, whatever docx4j.DPI is: that sizes only an image with no size in the HTML
 * (CR-011 D5, D7).  px in text, margins and rows is docx4j's to convert, from 17.3.10.
 *
 * docx4j reads the setting once per JVM, so each test converts in one of its own, with a
 * docx4j.properties first on its classpath.
 */
public class DpiSettingTest {

	/** For an image of 96 by 48 pixels in a 5in line, its size in inches at any setting */
	private static final String[][] IMAGES = {
			{"<img width='96' height='48'/>", "1.00 x 0.50"},
			{"<img style='width: 96px'/>", "1.00 x 0.50"},
			{"<img style='width: calc(90px + 6px)'/>", "1.00 x 0.50"},
			{"<img style='width: 1in'/>", "1.00 x 0.50"},
			{"<img style='width: 25.4mm; height: 12.7mm'/>", "1.00 x 0.50"},
			{"<img style='width: 6em'/>", "1.00 x 0.50"},
			{"<img width='20%'/>", "1.00 x 0.50"},
			{"<img style='width: 1in; height: 48px'/>", "1.00 x 0.50"},
			{"<img width='96' height='48' style='max-width: 100%; height: auto'/>", "1.00 x 0.50"},
			{"<img style='width: 470px; max-width: 100%'/>", "4.90 x 2.45"},
			{"<img style='width: 490px; max-width: 100%'/>", "5.00 x 2.50"},
			{"<img style='width: 192px; max-width: 1in'/>", "1.00 x 0.50"},
			{"<img style='width: 48px; min-width: 1in'/>", "1.00 x 0.50"},
	};

	/** The same image with no size, at 72, 96 and 120 */
	private static final String[][] UNSIZED = {
			{"<img/>", "1.33 x 0.67", "1.00 x 0.50", "0.80 x 0.40"},
			{"<img style='max-width: 100%'/>", "1.33 x 0.67", "1.00 x 0.50", "0.80 x 0.40"},
			{"<img style='max-width: 0.5in'/>", "0.50 x 0.25", "0.50 x 0.25", "0.50 x 0.25"},
			{"<img style='max-width: 48px'/>", "0.50 x 0.25", "0.50 x 0.25", "0.50 x 0.25"},
	};

	/** What a length is written as, at any setting */
	private static final String[][] LENGTHS = {
			{"<p style='margin-left: 96px'>text</p>", "<w:ind w:left=\"1440\"/>"},
			{"<p style='margin-left: calc(96px + 0pt)'>text</p>", "<w:ind w:left=\"1440\"/>"},
			{"<p style='line-height: 24px'>text</p>", "w:line=\"360\" w:lineRule=\"atLeast\""},
			{"<p style='line-height: calc(24px + 0pt)'>text</p>", "w:line=\"360\" w:lineRule=\"atLeast\""},
			{"<p style='font-size: 16px'>text</p>", "<w:sz w:val=\"24\"/>"},
			{"<p style='font-size: calc(16px + 0pt)'>text</p>", "<w:sz w:val=\"24\"/>"},
			{row("height: 96px"), "<w:trHeight w:val=\"1440\" w:hRule=\"atLeast\"/>"},
			{row("height: 1in"), "<w:trHeight w:val=\"1440\" w:hRule=\"atLeast\"/>"},
			{row("width: 96px"), "<w:tcW w:w=\"1440\" w:type=\"dxa\"/>"},
	};

	private static String row(String css) {
		return "<table><tr><td style='padding: 0; " + css + "'>text</td></tr></table>";
	}

	@Rule
	public TemporaryFolder folder = new TemporaryFolder();

	@Test
	public void at72() throws Exception {
		check(72, 1);
	}

	/** docx4j's default */
	@Test
	public void at96() throws Exception {
		check(96, 2);
	}

	@Test
	public void at120() throws Exception {
		check(120, 3);
	}

	/** Nothing has changed for those who set it for images with no size, so there's no WARN */
	@Test
	public void noWarningForUnsizedImages() throws Exception {
		List<String> lines = convertAt(72, "unsized");
		Assert.assertTrue(lines.toString(), lines.contains("<img/>: 1.33 x 0.67"));
		Assert.assertEquals("WARNs: 0", lines.get(lines.size() - 1));
	}

	private void check(int dpi, int column) throws Exception {
		List<String> expected = new ArrayList<>();
		expected.add("docx4j.DPI " + dpi);
		for (String[] image : UNSIZED) expected.add(image[0] + ": " + image[column]);
		for (String[] image : IMAGES) expected.add(image[0] + ": " + image[1]);
		for (String[] length : LENGTHS) expected.add(length[0] + ": " + length[1]);
		expected.add("WARNs: " + (dpi == 96 ? 0 : 1));
		Assert.assertEquals(String.join("\n", expected), String.join("\n", convertAt(dpi, "all")));
	}

	/**
	 * @return what main writes, in a JVM whose docx4j.DPI is dpi, and how many WARNs the importer logged
	 */
	private List<String> convertAt(int dpi, String what) throws Exception {
		Files.write(folder.newFile("docx4j.properties").toPath(),
				("docx4j.DPI=" + dpi).getBytes(StandardCharsets.ISO_8859_1));
		File out = folder.newFile("out.txt");
		File log = folder.newFile("log.txt");
		ProcessBuilder pb = new ProcessBuilder(
				System.getProperty("java.home") + File.separator + "bin" + File.separator + "java",
				"-Djava.awt.headless=true",
				"-Dorg.slf4j.simpleLogger.log." + XHTMLImporterImpl.class.getName() + "=warn",
				DpiSettingTest.class.getName(), out.getPath(), what);
		// Maven runs the tests on the module path, an IDE perhaps not
		pb.environment().put("CLASSPATH", String.join(File.pathSeparator, folder.getRoot().getPath(),
				new File(DpiSettingTest.class.getProtectionDomain().getCodeSource().getLocation().toURI()).getPath(),
				System.getProperty("jdk.module.path", ""), System.getProperty("java.class.path", "")));
		pb.redirectErrorStream(true).redirectOutput(log);
		Process process = pb.start();
		try {
			boolean ended = process.waitFor(2, TimeUnit.MINUTES);
			String output = new String(Files.readAllBytes(log.toPath()));
			Assert.assertTrue("still running: " + output, ended);
			Assert.assertEquals(output, 0, process.exitValue());
		} finally {
			process.destroyForcibly();
		}
		List<String> lines = new ArrayList<>(Files.readAllLines(out.toPath(), StandardCharsets.UTF_8));
		int warnings = 0;
		for (String line : new String(Files.readAllBytes(log.toPath())).split("\\R")) {
			if (line.contains("WARN") && line.contains("XHTMLImporterImpl") && line.contains("docx4j.DPI is " + dpi)) warnings++;
		}
		lines.add("WARNs: " + warnings);
		return lines;
	}

	/**
	 * @param args the file to write to, one line for each convert; and all, or unsized for only the
	 * images with no size
	 */
	public static void main(String[] args) throws Exception {
		ByteArrayOutputStream png = new ByteArrayOutputStream();
		ImageIO.write(new BufferedImage(96, 48, BufferedImage.TYPE_INT_RGB), "png", png);
		String src = " src='data:image/png;base64," + Base64.getEncoder().encodeToString(png.toByteArray()) + "'";

		List<String> lines = new ArrayList<>();
		lines.add("docx4j.DPI " + UnitsOfMeasurement.DPI);
		boolean all = args[1].equals("all");
		List<String[]> images = new ArrayList<>(Arrays.asList(UNSIZED));
		if (all) images.addAll(Arrays.asList(IMAGES));
		for (String[] image : images) {
			String xml = convert(image[0].replace("<img", "<img" + src));
			Matcher m = Pattern.compile("<wp:extent cx=\"(\\d+)\" cy=\"(\\d+)\"").matcher(xml);
			lines.add(image[0] + ": " + (m.find() ? String.format(Locale.ROOT, "%.2f x %.2f",
					Long.parseLong(m.group(1)) / 914400d, Long.parseLong(m.group(2)) / 914400d) : xml));
		}
		if (all) {
			for (String[] length : LENGTHS) {
				String xml = convert(length[0]);
				lines.add(length[0] + ": " + (xml.contains(length[1]) ? length[1] : lengths(xml)));
			}
		}
		Files.write(new File(args[0]).toPath(), lines, StandardCharsets.UTF_8);
	}

	private static String convert(String body) throws Exception {
		XHTMLImporterImpl importer = new XHTMLImporterImpl(WordprocessingMLPackage.createPackage());
		importer.setTextWidth(7200); // 5in
		return XmlUtils.marshaltoString(importer.convert("<html xmlns='http://www.w3.org/1999/xhtml'>"
				+ "<head><style>body { margin: 0 }</style></head><body>" + body + "</body></html>", null).get(0), true, false);
	}

	/** What was written instead, for the failure's message */
	private static String lengths(String xml) {
		Matcher m = Pattern.compile("<w:(ind|spacing|sz|trHeight|tcW) [^>]*>").matcher(xml);
		StringBuilder sb = new StringBuilder("not found; ");
		while (m.find()) sb.append(m.group());
		return sb.toString();
	}
}
