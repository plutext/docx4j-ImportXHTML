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

import org.docx4j.model.properties.CssLength;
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
 * <p>Each unit is read as docx4j's {@link CssLength} reads it outside calc() (CR-010 D4, CR-011
 * D7), so a length comes out the same in calc() as outside it: the absolute units exactly, px
 * being 1/96in; 1em a fixed 12pt and 1ex 6pt, except in font-size, where em, ex and % are of the
 * docx's default size; rem of that size in every property.  ch and the viewport units are as
 * openhtmltopdf lays them out.</p>
 *
 * <p>A % margin or padding is of the containing block's width, which the caller gives; without it,
 * the property is left out.  A line-height of % and numbers alone stays a %, which docx4j writes as
 * a multiple; with a length in it too, it's a length, and its % is of 1em (CR-011).</p>
 *
 * <p>openhtmltopdf 1.2's own classes and methods are used only for a unit code from 27 to 32, which
 * an openhtmltopdf before 1.2 never gives; those codes are compile-time constants.  So the importer
 * still runs on 1.1.x.</p>
 */
class CssLengths {

	private static final Logger log = LoggerFactory.getLogger(CssLengths.class);

	private CssLengths() {
	}

	/**
	 * @return whether openhtmltopdf's unit code is one of 1.2's: CSS_CH to CSS_CALC
	 */
	static boolean isOne(short type) {
		return type >= CSSPrimitiveValue.CSS_CH && type <= CSSPrimitiveValue.CSS_CALC;
	}

	/**
	 * @return whether the property's % is of the containing block's width: a margin or padding
	 */
	static boolean isOfContainingBlock(CSSName name) {
		return name == CSSName.MARGIN_TOP || name == CSSName.MARGIN_RIGHT
				|| name == CSSName.MARGIN_BOTTOM || name == CSSName.MARGIN_LEFT
				|| name == CSSName.PADDING_TOP || name == CSSName.PADDING_RIGHT
				|| name == CSSName.PADDING_BOTTOM || name == CSSName.PADDING_LEFT;
	}

	/**
	 * @param blockWidth the containing block's width in points, for a margin or padding; NaN if
	 * it isn't known
	 * @return the length in points; a line-height of % and numbers alone as a %; or null, where it
	 * can't be resolved here: a % whose base isn't known, or an expression that doesn't evaluate.
	 */
	static PropertyValue resolve(CSSName name, LengthValue val, CalculatedStyle style, XHTMLImporterImpl importer,
			float blockWidth) {
		CalcExpression calc = val.getCalc();
		float percentBase = isOfContainingBlock(name) ? blockWidth
				: name == CSSName.FONT_SIZE || name == CSSName.LINE_HEIGHT ? em(name)
				: Float.NaN; // what 100% is, in points
		if (calc != null && calc.hasPercentage() && Float.isNaN(percentBase)) {
			log.debug("{}: {} left out: what its percentage is of isn't known here", name, val.asString());
			return null;
		}
		float pt;
		try {
			if (name == CSSName.LINE_HEIGHT && calc != null && calc.hasPercentage()) {
				// NaN for a length makes the whole expression NaN, min() and max() included
				float percent = calc.evaluate((type, value, text) ->
						type == CSSPrimitiveValue.CSS_PERCENTAGE ? value : Float.NaN);
				if (isNumber(percent)) {
					return new PropertyValue(CSSPrimitiveValue.CSS_PERCENTAGE, percent, percent + "%");
				}
			}
			LayoutContext c = importer.getRenderer().getLayoutContext();
			CalculatedStyle declaring = declaringStyle(name, val, style);
			CalcExpression.Resolver resolver = (type, value, text) -> points(name, type, value, text, declaring, c, percentBase);
			pt = calc == null ? resolver.resolve(val.getLengthPrimitiveType(), val.asFloat(), val.asString())
					: calc.evaluate(resolver);
		} catch (Exception e) {
			log.debug("{}: {} not resolved: {}", name, val.asString(), e.toString());
			return null;
		}
		if (!isNumber(pt)) {
			log.debug("{}: {} not resolved", name, val.asString());
			return null;
		}
		return new PropertyValue(CSSPrimitiveValue.CSS_PT, pt, pt + "pt");
	}

	/**
	 * One length, in points: ch and the viewport units as openhtmltopdf lays them out, any other
	 * unit as docx4j's CssLength reads it
	 */
	private static float points(CSSName name, short type, float value, String text,
			CalculatedStyle style, LayoutContext c, float percentBase) {
		Double twips = CssLength.absoluteTwips(value, type);
		if (twips != null) {
			return (float) (twips / 20);
		}
		switch (type) {
		case CSSPrimitiveValue.CSS_EMS: return value * em(name);
		case CSSPrimitiveValue.CSS_EXS: return value * em(name) / 2;
		case CSSPrimitiveValue.CSS_REMS: return value * defaultSize();
		case CSSPrimitiveValue.CSS_PERCENTAGE: return value / 100 * percentBase;
		default:
			float dots = LengthValue.calcFloatProportionalValue(style, name, text, value, type, 0, c);
			return dots * 72f / c.getSharedContext().getDPI(); // as XHTMLImporterImpl.layoutDotsToTwip
		}
	}

	/**
	 * The style the value was declared in, since ch is of that style's font (its parent's, for
	 * font-size), not the font of whatever inherits it.  An inherited value is the parent's own object.
	 */
	private static CalculatedStyle declaringStyle(CSSName name, LengthValue val, CalculatedStyle style) {
		while (style.getParent() != null && style.getParent().valueByName(name) == val) {
			style = style.getParent();
		}
		return style;
	}

	/** 1em, in points */
	private static float em(CSSName name) {
		return name == CSSName.FONT_SIZE ? defaultSize() : CssLength.EM_TWIPS / 20f;
	}

	/** The docx's default size, in points: docx4j's, as XHTMLImporterImpl sets it for each convert */
	private static float defaultSize() {
		return CssLength.defaultHalfPoints() / 2f;
	}

	private static boolean isNumber(float f) {
		return !Float.isNaN(f) && !Float.isInfinite(f);
	}
}
