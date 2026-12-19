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

import java.io.File;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.docx4j.XmlUtils;
import org.docx4j.convert.in.xhtml.XHTMLImporterImpl;
import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.openpackaging.parts.WordprocessingML.MainDocumentPart;
import org.docx4j.wml.Tbl;
import org.docx4j.wml.TblGridCol;
import org.docx4j.wml.TblWidth;
import org.docx4j.wml.Tc;
import org.docx4j.wml.Tr;

/**
 * The Word check for CR-010 (phase 0): how wide Word draws a table in the separate-borders
 * model, as ImportXHTML writes it on openhtmltopdf 1.1.103 and on 1.2.9, and with each column
 * less one border-spacing.
 *
 * <p>openhtmltopdf's column positions step by a column's cell and one border-spacing, and
 * ImportXHTML writes each step as the column's w:gridCol and w:tcW. Word draws a cell as wide
 * as its column and leaves twice w:tblCellSpacing between cells and at the table's edges (CR-008
 * round 1), so each column is one border-spacing wider than the CSS's. openhtmltopdf 1.1.124
 * keeps the border-spacing inside a table's set width, which 1.1.103 didn't.</p>
 *
 * <p>Cases, each converted on the openhtmltopdf on the classpath, which must be 1.2.9 ("b"):</p>
 * <ul>
 * <li>R: a 5in table, collapsed borders, as a ruler;</li>
 * <li>1: width 5in, border-spacing 10pt, three columns;</li>
 * <li>2: width 5in, border="1", so openhtmltopdf's default 2px border-spacing;</li>
 * <li>3: an auto-width table, border-spacing 10pt (the same on 1.1.103);</li>
 * <li>4: as 1, with a colspan="2" cell in its first row;</li>
 * <li>5: width 100%, border-spacing 10pt (the same on 1.1.103).</li>
 * </ul>
 * <p>"a" has 1.1.103's widths, measured on 2026-12-20; "c" is "b" with each w:gridCol, and each
 * w:tcW in dxa, less twice w:tblCellSpacing.  The same tables are written as XHTML, for Word's
 * own HTML import.</p>
 *
 * <p>The predictions are in CR-010 §4, and the results go in
 * {@code src/test/resources/word-check/evidence/word-open-results.md}.</p>
 *
 * <p>Usage: {@code BorderSpacingProbeBuilder <outDir>} writes {@code cr010-border-spacing-r1.docx},
 * {@code cr010-border-spacing-r1.html} and {@code README.txt}. Not a test: run it from the test
 * classpath, with openhtmltopdf 1.2.9.</p>
 */
public class BorderSpacingProbeBuilder {

	static final String NAME = "cr010-border-spacing-r1";

	static final String TD = "<td style=\"border:1px solid black\">";
	static final String SEPARATE = "border-spacing:10pt;border:1px solid black";
	static final String ROW = "<tr>" + TD + "a</td>" + TD + "b</td>" + TD + "c</td></tr>";

	static final String RULER = "<table style=\"width:5in;border-collapse:collapse\">" + ROW + "</table>";
	static final String CASE1 = "<table style=\"width:5in;" + SEPARATE + "\">" + ROW + "</table>";
	static final String CASE2 = "<table border=\"1\" style=\"width:5in\"><tr><td>a</td><td>b</td><td>c</td></tr></table>";
	static final String CASE3 = "<table style=\"" + SEPARATE + "\"><tr>" + TD + "alpha</td>" + TD + "b</td>" + TD + "gamma delta</td></tr></table>";
	static final String CASE4 = "<table style=\"width:5in;" + SEPARATE + "\"><tr><td colspan=\"2\" style=\"border:1px solid black\">ab</td>"
			+ TD + "c</td></tr>" + ROW + "</table>";
	static final String CASE5 = "<table style=\"width:100%;" + SEPARATE + "\">" + ROW + "</table>";

	/** What 1.2.9 writes for case 1; the builder checks it's running on 1.2.9 by it. */
	static final int[] CASE1_ON_129 = {2270, 2429, 2271};

	/** What 1.1.103 writes for cases 1 and 2 (measured 2026-12-20, SpacingGridProbe). */
	static final int[] CASE1_ON_1103 = {2531, 2708, 2532};
	static final int[] CASE2_ON_1103 = {2360, 2538, 2362};

	public static void main(String[] args) throws Exception {

		File outDir = new File(args[0]);
		outDir.mkdirs();

		WordprocessingMLPackage pkg = WordprocessingMLPackage.createPackage(); // A4 portrait, a 6.27in line
		MainDocumentPart mdp = pkg.getMainDocumentPart();
		mdp.getContent().add(mdp.createStyledParagraphOfText("Title", "ImportXHTML CR-010: Word check, round 1"));
		mdp.addParagraphOfText("A4 portrait, 1in margins. README.txt says what to look at.");
		List<String> report = new ArrayList<>();

		report.add("R  " + describe(addCase(pkg, "R", "a 5in table, collapsed borders (ruler)", RULER)));

		List<Object> b1 = convert(pkg, CASE1);
		if (!Arrays.equals(CASE1_ON_129, grid(table(b1)))) {
			throw new IllegalStateException("Case 1's grid is " + Arrays.toString(grid(table(b1)))
					+ ", not 1.2.9's " + Arrays.toString(CASE1_ON_129) + ": run this on openhtmltopdf 1.2.9");
		}
		report.add("1a " + describe(setGrid(addCase(pkg, "1a", "5in, border-spacing 10pt, as 1.1.103 writes it", CASE1), CASE1_ON_1103)));
		report.add("1b " + describe(addCase(pkg, "1b", "5in, border-spacing 10pt, as 1.2.9 writes it", CASE1)));
		report.add("1c " + describe(lessSpacing(addCase(pkg, "1c", "5in, border-spacing 10pt, each column less one border-spacing", CASE1))));

		report.add("2a " + describe(setGrid(addCase(pkg, "2a", "5in, border=\"1\" (2px spacing), as 1.1.103 writes it", CASE2), CASE2_ON_1103)));
		report.add("2b " + describe(addCase(pkg, "2b", "5in, border=\"1\" (2px spacing), as 1.2.9 writes it", CASE2)));
		report.add("2c " + describe(lessSpacing(addCase(pkg, "2c", "5in, border=\"1\" (2px spacing), each column less one border-spacing", CASE2))));

		report.add("3b " + describe(addCase(pkg, "3b", "auto width, border-spacing 10pt, as 1.1.103 and 1.2.9 write it", CASE3)));
		report.add("3c " + describe(lessSpacing(addCase(pkg, "3c", "auto width, border-spacing 10pt, each column less one border-spacing", CASE3))));

		report.add("4b " + describe(addCase(pkg, "4b", "5in, a colspan=\"2\" cell, as 1.2.9 writes it", CASE4)));
		report.add("4c " + describe(lessSpacing(addCase(pkg, "4c", "5in, a colspan=\"2\" cell, each column less one border-spacing", CASE4))));

		report.add("5b " + describe(addCase(pkg, "5b", "width 100%, border-spacing 10pt, as 1.1.103 and 1.2.9 write it", CASE5)));
		report.add("5c " + describe(lessSpacing(addCase(pkg, "5c", "width 100%, border-spacing 10pt, each column less one border-spacing", CASE5))));

		pkg.save(new File(outDir, NAME + ".docx"));
		Files.write(new File(outDir, NAME + ".html").toPath(), html().getBytes(StandardCharsets.UTF_8));
		Files.write(new File(outDir, "README.txt").toPath(), readme(report).getBytes(StandardCharsets.UTF_8));
		System.out.println("Wrote " + NAME + ".docx, " + NAME + ".html and README.txt to " + outDir);
		for (String r : report) System.out.println("  " + r);
	}

	/** Adds the case's heading, with its token, then the table. */
	static Tbl addCase(WordprocessingMLPackage pkg, String id, String what, String table) throws Exception {
		MainDocumentPart mdp = pkg.getMainDocumentPart();
		mdp.getContent().add(mdp.createStyledParagraphOfText("Heading2", "Case " + id + ": " + what + " (R1_" + id + ")"));
		List<Object> content = convert(pkg, table);
		mdp.getContent().addAll(content);
		return table(content);
	}

	static List<Object> convert(WordprocessingMLPackage pkg, String table) throws Exception {
		return new ArrayList<>(new XHTMLImporterImpl(pkg).convert(
				"<html xmlns=\"http://www.w3.org/1999/xhtml\"><body>" + table + "<p>After the table.</p></body></html>", null));
	}

	static Tbl table(List<Object> content) {
		for (Object o : content) {
			if (XmlUtils.unwrap(o) instanceof Tbl) return (Tbl) XmlUtils.unwrap(o);
		}
		throw new IllegalStateException("no table");
	}

	static int[] grid(Tbl tbl) {
		return tbl.getTblGrid().getGridCol().stream().mapToInt(c -> c.getW().intValue()).toArray();
	}

	/** Sets the grid and each unspanned cell's w:tcW to the widths given (one row of cells each). */
	static Tbl setGrid(Tbl tbl, int[] widths) {
		List<TblGridCol> cols = tbl.getTblGrid().getGridCol();
		for (int i = 0; i < widths.length; i++) cols.get(i).setW(BigInteger.valueOf(widths[i]));
		for (Object row : tbl.getContent()) {
			int i = 0;
			for (Object cell : ((Tr) XmlUtils.unwrap(row)).getContent()) {
				TblWidth tcW = ((Tc) XmlUtils.unwrap(cell)).getTcPr().getTcW();
				if (TblWidth.TYPE_DXA.equals(tcW.getType())) tcW.setW(BigInteger.valueOf(widths[i]));
				i++;
			}
		}
		return tbl;
	}

	/** Takes twice w:tblCellSpacing, one border-spacing, off each w:gridCol and each w:tcW in dxa. */
	static Tbl lessSpacing(Tbl tbl) {
		BigInteger spacing = tbl.getTblPr().getTblCellSpacing().getW().multiply(BigInteger.valueOf(2));
		for (TblGridCol col : tbl.getTblGrid().getGridCol()) col.setW(col.getW().subtract(spacing));
		for (Object row : tbl.getContent()) {
			for (Object cell : ((Tr) XmlUtils.unwrap(row)).getContent()) {
				TblWidth tcW = ((Tc) XmlUtils.unwrap(cell)).getTcPr().getTcW();
				if (TblWidth.TYPE_DXA.equals(tcW.getType())) tcW.setW(tcW.getW().subtract(spacing));
			}
		}
		return tbl;
	}

	static String describe(Tbl tbl) {
		int[] grid = grid(tbl);
		int sum = Arrays.stream(grid).sum();
		int spacing = tbl.getTblPr().getTblCellSpacing() == null ? 0 : tbl.getTblPr().getTblCellSpacing().getW().intValue();
		int ind = tbl.getTblPr().getTblInd() == null ? 0 : tbl.getTblPr().getTblInd().getW().intValue();
		return String.format("gridCol %s = %d; tblCellSpacing %d; tblInd %d", Arrays.toString(grid), sum, spacing, ind);
	}

	static String html() {
		String[][] cases = {{"R", RULER}, {"1", CASE1}, {"2", CASE2}, {"3", CASE3}, {"4", CASE4}, {"5", CASE5}};
		StringBuilder sb = new StringBuilder("<!DOCTYPE html>\n<html xmlns=\"http://www.w3.org/1999/xhtml\"><head><meta charset=\"utf-8\"/>"
				+ "<title>ImportXHTML CR-010: Word's HTML import</title></head><body>\n"
				+ "<h1>ImportXHTML CR-010: Word's own HTML import, round 1</h1>\n");
		for (String[] c : cases) {
			sb.append("<h2>Case ").append(c[0]).append(" (R1_W").append(c[0]).append(")</h2>\n").append(c[1]).append("\n<p>After the table.</p>\n");
		}
		return sb.append("</body></html>\n").toString();
	}

	static String readme(List<String> report) {
		return "docx4j-ImportXHTML CR-010: Word check, round 1\n"
			+ "Built by BorderSpacingProbeBuilder (docx4j-ImportXHTML-core-tests) on openhtmltopdf 1.2.9.\n"
			+ "As written:\n  " + String.join("\n  ", report) + "\n"
			+ "\n"
			+ "1. Open " + NAME + ".docx in Word 365 normally, not with Open and Repair. It is A4\n"
			+ "   portrait with 1in margins, so the line is 6.27in. Each case has a heading \"Case X\"\n"
			+ "   with a token R1_X, then a table of cells a, b, c. Widths below are from the table's\n"
			+ "   left border to its right border, outside edges.\n"
			+ "\n"
			+ "   Expected (CR-010 section 4):\n"
			+ "   R.  The ruler: 5.00in (5in and its borders).\n"
			+ "   1a. 5.97in. 1b. 5.42in. 1c. 5.00in, as long as R. In each, 10pt between cells and\n"
			+ "       between a cell and the table's border.\n"
			+ "   2a. 5.15in. 2b. 5.06in. 2c. 5.00in. 1.5pt between cells.\n"
			+ "   3b. 2.42in. 3c. 2.00in. The text in each cell on one line.\n"
			+ "   4b. 5.42in. 4c. 5.00in. In row 1, the cell \"ab\" spans columns a and b and the\n"
			+ "       10pt between them.\n"
			+ "   5b. Fitted to the line: ends at the right margin.\n"
			+ "   5c. 6.27in, starting 0.08in in, so 0.08in past the right margin; or fitted, as 5b.\n"
			+ "   Each table except R starts 0.08in right of the left margin (w:tblInd 115).\n"
			+ "\n"
			+ "2. Open " + NAME + ".html in Word too (File > Open), for Word's own import of the same\n"
			+ "   tables (cases R and 1 to 5, tokens R1_WR to R1_W5). Nothing expected: it's the\n"
			+ "   reference for what Word itself makes of them.\n"
			+ "\n"
			+ "Send back:\n"
			+ "- Word's version and build (File > Account > About Word), and any prompt or repair;\n"
			+ "- the docx saved from Word as PDF, beside this README: " + NAME + "-word365.pdf;\n"
			+ "- the html saved from Word as PDF, " + NAME + "-html-word365.pdf, and as Word\n"
			+ "  Document, " + NAME + "-html-word365.docx (what Word stores for its import);\n"
			+ "- anything that differs from the expectations above, in a sentence.\n";
	}

}
