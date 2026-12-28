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

import java.math.BigInteger;
import java.util.LinkedList;
import java.util.Map;

import jakarta.xml.bind.JAXBException;

import org.docx4j.UnitsOfMeasurement;
import org.docx4j.XmlUtils;
import org.docx4j.jaxb.Context;
import org.docx4j.model.listnumbering.ListNumberingDefinition;
import org.docx4j.model.properties.paragraph.Indent;
import org.docx4j.openpackaging.exceptions.InvalidOperationException;
import org.docx4j.openpackaging.parts.WordprocessingML.NumberingDefinitionsPart;
import com.openhtmltopdf.css.constants.CSSName;
import com.openhtmltopdf.css.constants.IdentValue;
import com.openhtmltopdf.css.parser.PropertyValue;
import com.openhtmltopdf.css.style.derived.LengthValue;
import com.openhtmltopdf.layout.Styleable;
import com.openhtmltopdf.render.BlockBox;
import com.openhtmltopdf.render.Box;
import org.docx4j.wml.CTLongHexNumber;
import org.docx4j.wml.Jc;
import org.docx4j.wml.Lvl;
import org.docx4j.wml.NumFmt;
import org.docx4j.wml.NumberFormat;
import org.docx4j.wml.Numbering;
import org.docx4j.wml.ObjectFactory;
import org.docx4j.wml.P;
import org.docx4j.wml.PPr;
import org.docx4j.wml.PPrBase;
import org.docx4j.wml.PPrBase.Ind;
import org.docx4j.wml.PPrBase.NumPr;
import org.docx4j.wml.PPrBase.NumPr.Ilvl;
import org.docx4j.wml.PPrBase.NumPr.NumId;
import org.docx4j.wml.RFonts;
import org.docx4j.wml.RPr;
import org.docx4j.wml.Numbering.Num;
import org.docx4j.wml.Numbering.Num.AbstractNumId;
import org.docx4j.wml.Numbering.Num.LvlOverride;
import org.docx4j.wml.Numbering.Num.LvlOverride.StartOverride;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.w3c.dom.Element;
import org.w3c.dom.css.CSSPrimitiveValue;
import org.w3c.dom.css.CSSValue;

public class ListHelper {

	public static Logger log = LoggerFactory.getLogger(ListHelper.class);

	public ListHelper(XHTMLImporterImpl importer, NumberingDefinitionsPart ndp) {
		this.importer=importer;
		this.ndp=ndp;
	}

	/**
	 * The indentation after the number, typically the same
	 * as the hanging indent, which lines up subsequent paragraphs.
	 */
	protected static final int INDENT_AFTER = 360;
	
	private XHTMLImporterImpl importer;

	// Commented out for now; See list.txt
//	public static final String XHTML_AbstractNum_For_OL = "XHTML_AbstractNum_For_OL";
//	public static final String XHTML_AbstractNum_For_UL = "XHTML_AbstractNum_For_UL";

	private ObjectFactory wmlObjectFactory  = Context.getWmlObjectFactory();

	private NumberingDefinitionsPart ndp;

	private LinkedList<BlockBox> listStack = new LinkedList<BlockBox>();
	// These are the incoming ul and ol.
	// Generally, these will be BlockBox (display:inline or display:inline-block).
	// <ul style="display:inline"> hides them entirely..

	// The current list
	private Numbering.AbstractNum abstractList;
	
	private Numbering.Num getConcreteList() {
		return listItemStateStack.peek().concreteList;
	}

	protected void pushListStack(BlockBox ca) {
		listStack.push(ca);
		pushListItemStateStack();

	}
	protected BlockBox popListStack() {
		BlockBox box = listStack.pop();
		if (listStack.size()==0) {
			// We're not in a list any more
			log.debug("outside list");
		}
		listItemStateStack.pop();
		return box;
	}
	protected BlockBox peekListStack() {
		return listStack.peek();
	}

	protected int getDepth() {
		return listStack.size();
	}



	/**
	 *  The ListItemContentState helps us handle structures such as:
	 *
	 *  <li>
	 *     <p>this item gets the bullet</p>
	 *     <p>this one needs to be indented</p>
	 *  </li>
	 *
	 *  ListItemContentState needs to be re-inited as we enter
	 *  each list item.
	 *  
	 *  It is also useful for complex list structures
	 *  (multiple overrides for a given level)
	 */
	private LinkedList<ListItemContentState> listItemStateStack = new LinkedList<ListItemContentState>();

	class ListItemContentState {

		/**
		 * Store this at each level, so that
		 * when we go up a level we can resume using
		 * the previous (if different) concrete list
		 * where appropriate.
		 */
		private Numbering.Num concreteList;
		
		/**
		 * In this list item, is this the content to be displayed
		 * on the same line as the bullet/number? (versus an 
		 * additional indented paragraph or table etc)
		 */
		protected boolean isFirstChild = true;
		
		/**
		 * Facilitate special handling for case li/p[1]
		 */
		protected boolean haveMergedFirstP = false;
		
		/**
		 * Are we at the first list item in this level?
		 */
		protected boolean isFirstItem = true;

		void init() {
			isFirstChild = true;
			haveMergedFirstP = false;
		}

	}

	protected ListItemContentState peekListItemStateStack() {
		return listItemStateStack.peek();
	}
	private void pushListItemStateStack() {
		
		// Init with current concrete list
		Numbering.Num currentConcreteList=null;
		if (peekListItemStateStack()!=null) {
			currentConcreteList = peekListItemStateStack().concreteList;
		}
		listItemStateStack.push(new ListItemContentState());
		peekListItemStateStack().concreteList = currentConcreteList; 
	}


	/**
	 * Creates a new empty abstract list.
	 *
	 * @return
	 * @throws JAXBException
	 */
	protected Numbering.AbstractNum createNewAbstractList() {

		// Create object for abstractNum
		Numbering.AbstractNum numberingabstractnum = Context.getWmlObjectFactory().createNumberingAbstractNum();
//	    numbering.getAbstractNum().add( numberingabstractnum);
		numberingabstractnum.setAbstractNumId( BigInteger.valueOf( 0) );

//	        // Create object for nsid
//	        CTLongHexNumber longhexnumber = Context.getWmlObjectFactory().createCTLongHexNumber();
//	        numberingabstractnum.setNsid(longhexnumber);
//	            longhexnumber.setVal( "3DEB26AB");

		// Create object for multiLevelType
		Numbering.AbstractNum.MultiLevelType numberingabstractnummultileveltype = Context.getWmlObjectFactory().createNumberingAbstractNumMultiLevelType();
		numberingabstractnum.setMultiLevelType(numberingabstractnummultileveltype);
		numberingabstractnummultileveltype.setVal( "multilevel");

//	        // Create object for tmpl
//	        CTLongHexNumber longhexnumber2 = Context.getWmlObjectFactory().createCTLongHexNumber();
//	        numberingabstractnum.setTmpl(longhexnumber2);
//	            longhexnumber2.setVal( "0C090023");

		return numberingabstractnum;
	}


	private Lvl getLevel(Numbering.AbstractNum theList, int level) {

		if (level>8) level=8;

		for (Lvl lvl : theList.getLvl() ) {
			if (lvl.getIlvl().intValue()==level) return lvl;
		}
		return null;
	}

	private NumberFormat getNumberFormatFromCSSListStyleType(String listStyleType) {

		//  disc | circle | square |
		// decimal | decimal-leading-zero | lower-roman | upper-roman |
		// lower-greek | lower-latin | upper-latin | armenian | georgian |
		// lower-alpha | upper-alpha | none | inherit
		if ( listStyleType.equals("disc")
			 || listStyleType.equals("circle")
			 || listStyleType.equals("square")
				) {
			return NumberFormat.BULLET;
		}

		if ( listStyleType.equals("decimal")) return NumberFormat.DECIMAL;

		if ( listStyleType.equals("decimal-leading-zero")) return NumberFormat.DECIMAL_ZERO;

		if ( listStyleType.equals("lower-roman")) return NumberFormat.LOWER_ROMAN;
		if ( listStyleType.equals("upper-roman")) return NumberFormat.UPPER_ROMAN;

		if ( listStyleType.equals("lower-greek")) return NumberFormat.DECIMAL;  // no match

		if ( listStyleType.equals("lower-latin")) return NumberFormat.LOWER_LETTER;
		if ( listStyleType.equals("upper-latin")) return NumberFormat.UPPER_LETTER;

		if ( listStyleType.equals("armenian")) return NumberFormat.DECIMAL;  // no match
		if ( listStyleType.equals("georgian")) return NumberFormat.DECIMAL;  // no match

		if ( listStyleType.equals("lower-alpha")) return NumberFormat.LOWER_LETTER;
		if ( listStyleType.equals("upper-alpha")) return NumberFormat.UPPER_LETTER;

		if ( listStyleType.equals("none")) return NumberFormat.NONE;
		if ( listStyleType.equals("inherit")) return NumberFormat.DECIMAL; // TODO FIXME -

		return NumberFormat.DECIMAL; // appropriate fallback?

	}

	private String getLvlTextFromCSSListStyleType(String listStyleType, int level) {

		if ( listStyleType.equals("disc")) {
			return "";
		}
		if ( listStyleType.equals("circle")) {
			return "o";
		}
		if ( listStyleType.equals("square")) {
			return "";
		}

		return "%"+level+".";
	}

	private RFonts geRFontsForCSSListStyleType(String listStyleType) {
		RFonts rfonts = null;
		if (listStyleType.equals("disc")) {
			rfonts = wmlObjectFactory.createRFonts();
			rfonts.setAscii("Symbol");
			rfonts.setHint(org.docx4j.wml.STHint.DEFAULT);
			rfonts.setHAnsi("Symbol");
		}
		if (listStyleType.equals("circle")) {
			rfonts = wmlObjectFactory.createRFonts();
			rfonts.setAscii("Courier New");
			rfonts.setHint(org.docx4j.wml.STHint.DEFAULT);
			rfonts.setHAnsi("Courier New");
			rfonts.setCs("Courier New");
		}
		if (listStyleType.equals("square")) {
			rfonts = wmlObjectFactory.createRFonts();
			rfonts.setAscii("Wingdings");
			rfonts.setHint(org.docx4j.wml.STHint.DEFAULT);
			rfonts.setHAnsi("Wingdings");
		}
		return rfonts;
	}

	/**
	 * Create an Ind object.  For the list item itself, 
	 * we'll want it hanging.  For any additional 
	 * paragraphs in the list item, it should be a simple 
	 * indent (ie not hanging)  
	 * @param twip
	 * @return
	 */
	protected Ind createIndent(int twip, boolean hanging) {

		if (twip < 40) twip = 40;  // TMP FIXME!

		Ind ind = Context.getWmlObjectFactory().createPPrBaseInd();

		if (hanging) {
			ind.setLeft(WordRange.IND_LEFT.clamp(twip+360, "a list's indent") );
			ind.setHanging(BigInteger.valueOf(360) );
		} else {
			ind.setLeft(WordRange.IND_LEFT.clamp(twip, "a list's indent") );			
		}
		return ind;
	}

	protected int getSelfAndAncestorIndentation() {

		// Indentation.  Sum of padding-left and margin-left on ancestor ol|ul
		// Expectation is that one or other would generally be used.
		int totalPadding = 0;
		for(BlockBox bb : listStack) {

//			log.debug(bb.getElement().getLocalName());

			LengthValue padding = (LengthValue)bb.getStyle().valueByName(CSSName.PADDING_LEFT);
			PropertyValue val = importer.lengthForDocx4j(CSSName.PADDING_LEFT, padding, bb.getStyle(), bb); 
			if (val!=null) totalPadding +=Indent.getTwip(new DomCssValueAdaptor( val));

//			log.debug("+padding-left: " + totalPadding);

			Object marginObj = bb.getStyle().valueByName(CSSName.MARGIN_LEFT);
			if (marginObj instanceof LengthValue) {
				LengthValue margin = (LengthValue)marginObj;
				val = importer.lengthForDocx4j(CSSName.MARGIN_LEFT, margin, bb.getStyle(), bb); 
				if (val!=null) totalPadding +=Indent.getTwip(new DomCssValueAdaptor( val));
			} else if (marginObj instanceof IdentValue) {
				// eg margin-left: auto (effect is like justification, see https://www.hongkiat.com/blog/css-margin-auto/
				log.debug("Ignoring MARGIN_LEFT " +  ((IdentValue)marginObj).asString());
			}

//			log.debug("+margin-left: " + totalPadding);
			
			// TODO: CSSName.BORDER_LEFT_WIDTH if CSSName.BORDER_LEFT_STYLE is not none
		}
		return totalPadding;
	}

	/**
	 * The indentation of this object, plus its ancestors in the list stack 
	 * 
	 * @param styleable
	 * @return
	 */
	protected int getAbsoluteIndent(Styleable styleable) {

		if (styleable== peekListStack()) {
			return getSelfAndAncestorIndentation();
		}
		
		int totalPadding = 0;
		Box box = styleable instanceof Box ? (Box)styleable : null; // for a % margin or padding
		LengthValue padding = (LengthValue)styleable.getStyle().valueByName(CSSName.PADDING_LEFT);
		PropertyValue val = importer.lengthForDocx4j(CSSName.PADDING_LEFT, padding, styleable.getStyle(), box); 
		if (val!=null) totalPadding +=Indent.getTwip(new DomCssValueAdaptor(val));

		Object marginObj = styleable.getStyle().valueByName(CSSName.MARGIN_LEFT);
		if (marginObj instanceof LengthValue) {
			LengthValue margin = (LengthValue)marginObj;
			val = importer.lengthForDocx4j(CSSName.MARGIN_LEFT, margin, styleable.getStyle(), box); 
			if (val!=null) totalPadding +=Indent.getTwip(new DomCssValueAdaptor( val));
		} else if (marginObj instanceof IdentValue) {
			// eg margin-left: auto (effect is like justification, see https://www.hongkiat.com/blog/css-margin-auto/
			log.debug("Ignoring MARGIN_LEFT " +  ((IdentValue)marginObj).asString());
		}

		totalPadding +=getSelfAndAncestorIndentation();

		return totalPadding;
	}



	private Lvl createLevel(int level, Map<String, PropertyValue> cssMap) {

//		System.out.println("creating level" + level);
//		(new Throwable()).printStackTrace();

		if (level>8) level=8; // Word can't open a document with Ilvl>8

		// Create object for lvl
		Lvl lvl = wmlObjectFactory.createLvl();
		lvl.setIlvl( BigInteger.valueOf( level) );

//            // Create object for pStyle
//            Lvl.PStyle lvlpstyle = wmlObjectFactory.createLvlPStyle();
//            lvl.setPStyle(lvlpstyle);
//                lvlpstyle.setVal( "Heading1");

		// Create object for pPr
		PPr ppr = wmlObjectFactory.createPPr();
		lvl.setPPr(ppr);

		ppr.setInd(createIndent(getSelfAndAncestorIndentation(), true));

		// Create object for numFmt
		NumFmt numfmt = wmlObjectFactory.createNumFmt();
		lvl.setNumFmt(numfmt);
		numfmt.setVal(
				getNumberFormatFromCSSListStyleType(
						cssMap.get("list-style-type" ).getCssText()));


		// Create object for lvlText
		Lvl.LvlText lvllvltext = wmlObjectFactory.createLvlLvlText();
		lvl.setLvlText(lvllvltext);
		lvllvltext.setVal( getLvlTextFromCSSListStyleType(
				cssMap.get("list-style-type" ).getCssText(),
				level+1));

		// Bullets have an associated font
		RFonts rfonts = geRFontsForCSSListStyleType(cssMap.get("list-style-type" ).getCssText());
		if (rfonts!=null) {
			RPr rpr = wmlObjectFactory.createRPr();
			rpr.setRFonts(rfonts);
			lvl.setRPr(rpr);
		}


		// Create object for lvlJc
		Jc jc = wmlObjectFactory.createJc();
		lvl.setLvlJc(jc);
		jc.setVal(org.docx4j.wml.JcEnumeration.LEFT);

		// Create object for start
		Lvl.Start lvlstart = wmlObjectFactory.createLvlStart();
		lvl.setStart(lvlstart);

		lvlstart.setVal( BigInteger.valueOf( getStart()) );

		return lvl;

	}
	
	/**
	 * The current list's @start, else 1.
	 */
	private long getStart() {
		Element listEl = listStack.peek().getElement();
		if (listEl.hasAttribute("start") ) {
			Long start = parseNumber(listEl.getAttribute("start"));
			if (start!=null) return start;
			log.warn("Can't parse number from @start=" + listEl.getAttribute("start"));
		}
		return 1;
	}
	
	/**
	 * A number Word can start a list at (0 or more), or null
	 */
	private static Long parseNumber(String s) {
		try {
			long n = Long.parseLong(s.trim());
			return n<0 ? null : n;
		} catch (NumberFormatException nfe) {
			return null;
		}
	}
	
	private LvlOverride findOverride(int lvl) {
		
//		NumFmt numFmt = null;
		
		for (LvlOverride lo : getConcreteList().getLvlOverride() ) {
			
			if (lo.getIlvl().intValue()==lvl) {
				// this is the level we are looking for
				return  lo;
			}
		}
		return null;
	}

	void addNumbering(P p, Element e, Map<String, PropertyValue> cssMap) {
		
		log.debug("add");

		if (getConcreteList()==null) {
			// We've just entered a list, so create a new one
			abstractList = createNewAbstractList();
			listItemStateStack.peek().concreteList = ndp.addAbstractListNumberingDefinition(abstractList); 
			numberingChanged = true;

			log.debug("Using abstractList " + abstractList.getAbstractNumId().intValue());
		}
		// sanity check
//		else if ( concreteList.getAbstractNumId().getVal()!=abstractList.getAbstractNumId()) {
//			throw new RuntimeException("concrete list points to " + concreteList.getAbstractNumId().getVal().intValue()
//					+ " not " + abstractList.getAbstractNumId().intValue());
//		}

		// Do we have a definition for this level yet?
		Lvl lvl = getLevel(abstractList, listStack.size()-1);
		if (lvl==null) {
			// Nope, need to create it
			int level = listStack.size()-1;
			ndp.addAbstractListNumberingDefinitionLevel(abstractList, createLevel(level, cssMap));
			numberingChanged = true;
			//log.debug("ADDED LEVEL " + level);
			//lvl = getLevel(abstractList, listStack.size()-1);
			
			// ready for next item
			peekListItemStateStack().isFirstItem = false;
		}
		else
		{
			log.debug("Numbering definition exists for this level " + lvl.getIlvl().intValue()
					  + " in abstractList " + abstractList.getAbstractNumId().intValue());
			
			// Can we re-use it?
			NumFmt numfmtExisting = null;
			LvlOverride lo = findOverride(listStack.size()-1);
				// That looks at the current concrete list.
				// We could also look at other concrete lists pointing at the same abstract list, 
				// but that's a TODO if necessary
			if (lo!=null && lo.getLvl()!=null) { // an override may be a startOverride alone
				Lvl overrideLvlTmp = lo.getLvl();
				if (overrideLvlTmp.getNumFmt()!=null) {
					numfmtExisting = overrideLvlTmp.getNumFmt();
				} 
			}
			if (numfmtExisting==null) {
				numfmtExisting=lvl.getNumFmt();
			}

			NumberFormat specified = getNumberFormatFromCSSListStyleType(
					cssMap.get("list-style-type" ).getCssText());
			
			if (peekListItemStateStack().isFirstItem // and level already exists,
					|| numfmtExisting ==null
					|| numfmtExisting.getVal()!=specified  ) {

				// can't re-use..
				
				if (log.isDebugEnabled() ) {
					
					if (numfmtExisting ==null) {
						log.debug(".. but it doesn't override formatting" ); 
					} else if (numfmtExisting.getVal()!=specified) {
						log.debug(".. but it is different: "  + specified.value() 
							+ " vs " + numfmtExisting.getVal().value()  );						
					}
					if (peekListItemStateStack().isFirstItem) {
						log.debug(".. but it is a new HTML list");	

						/* Handles this case:
						 * 
							<ol >
							    <li>foo
							            <ol style="list-style-type: lower-alpha">
							                <li>Should be step A
							                </li>
							            </ol>
							            <!-- restart without a new list item parent -->
							            <ol style="list-style-type: lower-alpha">
							                <li>Step A Again
							                <li>Step B</li>
							            </ol>
							    </li>
							</ol>
							
							It will also trigger if there is a new list item parent,
							in which case we are unnecessarily creating an override.
 
					 */
						
					}
				}
					
				peekListItemStateStack().isFirstItem = false;
				
				// do we have a suitable override?
				// at present, we define a new override each time

				// if not, we need to add an override
				// docx4j provides machinery to restart numbering
				int ilvl = lvl.getIlvl().intValue();
				log.debug("concrete list points at abstract " + getConcreteList().getAbstractNumId().getVal().longValue());
				long newNumId = ndp.restart(getConcreteList().getNumId().longValue(), ilvl,
			    		/* restart at */ getStart());
				numberingChanged = true;
				// retrieve it
				ListNumberingDefinition listDef = ndp.getInstanceListDefinitions().get(""+newNumId);

				listItemStateStack.peek().concreteList = listDef.getNumNode();
				log.debug("new concrete list " + getConcreteList().getNumId().intValue() +", pointing at " + getConcreteList().getAbstractNumId().getVal().longValue() );
				// TODO code below is copy/pasted.  Should extract method.

				// Create object for lvl
				Lvl overrideLvl = wmlObjectFactory.createLvl();
				overrideLvl.setIlvl( BigInteger.valueOf( ilvl) );

				// Create object for pPr
				PPr ppr = wmlObjectFactory.createPPr();
				overrideLvl.setPPr(ppr);

				ppr.setInd(createIndent(getSelfAndAncestorIndentation(), true));

				// Create object for numFmt
				NumFmt numfmt = wmlObjectFactory.createNumFmt();
				overrideLvl.setNumFmt(numfmt);
				numfmt.setVal(
						getNumberFormatFromCSSListStyleType(
								cssMap.get("list-style-type" ).getCssText()));


				// Create object for lvlText
				Lvl.LvlText lvllvltext = wmlObjectFactory.createLvlLvlText();
				overrideLvl.setLvlText(lvllvltext);
				lvllvltext.setVal( getLvlTextFromCSSListStyleType(
						cssMap.get("list-style-type" ).getCssText(),
						ilvl+1));

				// Bullets have an associated font
				RFonts rfonts = geRFontsForCSSListStyleType(cssMap.get("list-style-type" ).getCssText());
				if (rfonts!=null) {
					RPr rpr = wmlObjectFactory.createRPr();
					rpr.setRFonts(rfonts);
					overrideLvl.setRPr(rpr);
				}

				listDef.getNumNode().getLvlOverride().get(0).setLvl(overrideLvl);

			} else {
				log.debug(".. using pre-existing definition ");				
			}

		}

		// An li's @value: this item, and the ones after it, number on from there
		if (e!=null 
				&& e.hasAttribute("value")
				&& listStack.peek().getElement().getNodeName().equals("ol")) {
			Long value = parseNumber(e.getAttribute("value"));
			if (value==null) {
				log.warn("Can't parse number from @value=" + e.getAttribute("value"));
			} else {
				restartAt(Math.min(listStack.size()-1, 8), value);
			}
		}

		setNumbering(p.getPPr(), getConcreteList().getNumId());

	}
	
	/**
	 * Continue the current list in a new w:num, which starts level ilvl at value.
	 * The current num's level overrides come too, so that its formatting carries on.
	 */
	private void restartAt(int ilvl, long value) {
		
		Numbering.Num current = getConcreteList();
		long newNumId = ndp.restart(current.getNumId().longValue(), ilvl, value);
		numberingChanged = true;
		Numbering.Num newNum = ndp.getInstanceListDefinitions().get(""+newNumId).getNumNode();
		LvlOverride restart = newNum.getLvlOverride().get(0);
		
		for (LvlOverride lo : current.getLvlOverride()) {
			if (lo.getIlvl().intValue()==ilvl) {
				if (lo.getLvl()!=null) {
					restart.setLvl(XmlUtils.deepCopy(lo.getLvl()));
				}
			} else {
				newNum.getLvlOverride().add(XmlUtils.deepCopy(lo));
			}
		}
		listItemStateStack.peek().concreteList = newNum;
	}


	private boolean numberingChanged = false;
	
	/**
	 * docx4j's NumberingDefinitionsPart caches a definition for each w:num, made from its
	 * abstract numbering's levels and its own overrides as they were then.  We add levels
	 * and overrides after the w:num, so once a convert has changed the numbering, rebuild
	 * that cache; otherwise docx4j's own numbering (its Emulator, its text extraction) 
	 * finds no levels for these lists.
	 */
	protected void refreshNumberingDefinitions() {
		if (numberingChanged) {
			ndp.initialiseMaps();
			numberingChanged = false;
		}
	}

	protected void setNumbering(PPr pPr, BigInteger numId) {

		// Create and add <w:numPr>
		NumPr numPr =  Context.getWmlObjectFactory().createPPrBaseNumPr();
		pPr.setNumPr(numPr);

		// The <w:numId> element
		NumId numIdElement = Context.getWmlObjectFactory().createPPrBaseNumPrNumId();
		numPr.setNumId(numIdElement);
		numIdElement.setVal( numId ); // point to the correct list

		// The <w:ilvl> element
		Ilvl ilvlElement = Context.getWmlObjectFactory().createPPrBaseNumPrIlvl();
		numPr.setIlvl(ilvlElement);
		ilvlElement.setVal(BigInteger.valueOf(this.listStack.size()-1));

		// TMP: don't let this override our numbering
//	    p.getPPr().setInd(null);

	}



}

