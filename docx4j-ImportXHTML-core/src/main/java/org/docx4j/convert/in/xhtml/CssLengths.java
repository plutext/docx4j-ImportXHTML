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
package org.docx4j.convert.in.xhtml;

import org.docx4j.model.properties.run.FontSize;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.openhtmltopdf.css.constants.CSSName;
import com.openhtmltopdf.css.parser.CSSPrimitiveValue;
import com.openhtmltopdf.css.parser.CalcExpression;
import com.openhtmltopdf.css.parser.PropertyValue;
import com.openhtmltopdf.css.style.CalculatedStyle;
import com.openhtmltopdf.css.style.derived.LengthValue;
import com.openhtmltopdf.layout.LayoutContext;

/**
 * The lengths openhtmltopdf 1.2 reads and docx4j's properties don't (CR-010): calc(), min(),
 * max() and clamp(), and the ch, vw, vh, vmin and vmax units.  openhtmltopdf gives them unit
 * codes 27 to 32, past the W3C's, and a calc() length has no number at all, so docx4j would log
 * an error and write nothing.  This resolves each to points, which docx4j reads.
 *
 * <p>em, ex, rem and % are taken as docx4j takes them outside calc() (CR-010 D4), so a length
 * comes out the same in calc() as outside it: for font-size, of the docx's medium (docx4j's
 * FontSize); for other properties, 1em as 16px.  ch and the viewport units are as openhtmltopdf
 * lays them out.  A % in calc() for a property other than font-size has the containing block's
 * width as its base, which isn't known here, so it's left out (D6), as openhtmltopdf 1.1's parser
 * left out the whole declaration.</p>
 *
 * <p>Loaded only for a unit code from 27 to 32, which an openhtmltopdf before 1.2 never gives;
 * those codes are compile-time constants.  So the importer still runs on 1.1.x.</p>
 */
class CssLengths {

	private static final Logger log = LoggerFactory.getLogger(CssLengths.class);

	/** 1em, outside font-size, as docx4j's Indent, SpaceBefore and LineSpacing take it: 16px */
	private static final float EM_POINTS = 12f;

	private CssLengths() {
	}

	/**
	 * @return whether openhtmltopdf's unit code is one of 1.2's: CSS_CH to CSS_CALC
	 */
	static boolean isOne(short type) {
		return type >= CSSPrimitiveValue.CSS_CH && type <= CSSPrimitiveValue.CSS_CALC;
	}

	/**
	 * @return the length in points, or in inches for line-height, since docx4j's LineSpacing
	 * doesn't read points; or null, where it can't be resolved here: a percentage in calc() for a
	 * property other than font-size, or an expression that doesn't evaluate.
	 */
	static PropertyValue resolve(CSSName name, LengthValue val, CalculatedStyle style, XHTMLImporterImpl importer) {
		boolean fontSize = name == CSSName.FONT_SIZE;
		CalcExpression calc = val.getCalc();
		if (calc != null && calc.hasPercentage() && !fontSize) {
			log.debug("{}: {} left out: a percentage in calc() is a percentage of the containing block", name, val.asString());
			return null;
		}
		float pt;
		try {
			LayoutContext c = importer.getRenderer().getLayoutContext();
			CalcExpression.Resolver resolver = (type, value, text) -> points(name, fontSize, type, value, text, style, c);
			pt = calc == null ? resolver.resolve(val.getLengthPrimitiveType(), val.asFloat(), val.asString())
					: calc.evaluate(resolver);
		} catch (Exception e) {
			log.debug("{}: {} not resolved: {}", name, val.asString(), e.toString());
			return null;
		}
		if (Float.isNaN(pt) || Float.isInfinite(pt)) {
			log.debug("{}: {} not resolved", name, val.asString());
			return null;
		}
		if (name == CSSName.LINE_HEIGHT) {
			return new PropertyValue(CSSPrimitiveValue.CSS_IN, pt / 72f, (pt / 72f) + "in");
		}
		return new PropertyValue(CSSPrimitiveValue.CSS_PT, pt, pt + "pt");
	}

	/**
	 * One length, in points: absolute units exactly; em, ex, rem and % as docx4j takes them; ch
	 * and the viewport units as openhtmltopdf lays them out.
	 */
	private static float points(CSSName name, boolean fontSize, short type, float value, String text,
			CalculatedStyle style, LayoutContext c) {
		float em = fontSize ? medium() : EM_POINTS;
		switch (type) {
		case CSSPrimitiveValue.CSS_PT: return value;
		case CSSPrimitiveValue.CSS_PX: return value * 0.75f;
		case CSSPrimitiveValue.CSS_IN: return value * 72f;
		case CSSPrimitiveValue.CSS_CM: return value * 72f / 2.54f;
		case CSSPrimitiveValue.CSS_MM: return value * 72f / 25.4f;
		case CSSPrimitiveValue.CSS_PC: return value * 12f;
		case CSSPrimitiveValue.CSS_EMS: return value * em;
		case CSSPrimitiveValue.CSS_EXS: return value * em / 2;
		case CSSPrimitiveValue.CSS_REMS: return value * em;
		case CSSPrimitiveValue.CSS_PERCENTAGE: return value * em / 100; // font-size only (resolve)
		default:
			float dots = LengthValue.calcFloatProportionalValue(style, name, text, value, type, 0, c);
			return dots * 72f / c.getSharedContext().getDPI(); // as XHTMLImporterImpl.layoutDotsToTwip
		}
	}

	/** The docx's medium, in points: FontSize's, as XHTMLImporterImpl sets it for each convert */
	private static float medium() {
		return FontSize.mediumHalfPts.get() == null ? 11f : FontSize.mediumHalfPts.get().floatValue() / 2;
	}
}
