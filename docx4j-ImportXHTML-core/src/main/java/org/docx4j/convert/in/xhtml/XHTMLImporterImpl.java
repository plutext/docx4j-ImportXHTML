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

import java.awt.Rectangle;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.StringReader;
import java.math.BigInteger;
import java.net.MalformedURLException;
import java.net.URL;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.text.Bidi;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.JAXBElement;
import jakarta.xml.bind.JAXBException;
import jakarta.xml.bind.Unmarshaller;

import javax.xml.transform.Source;
import javax.xml.transform.Templates;
import javax.xml.transform.TransformerConfigurationException;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamSource;

import org.apache.james.mime4j.MimeException;
import org.apache.james.mime4j.parser.ContentHandler;
import org.apache.james.mime4j.parser.MimeStreamParser;
import org.apache.james.mime4j.stream.BodyDescriptor;
import org.apache.james.mime4j.stream.MimeConfig;
import org.docx4j.Docx4jProperties;
import org.docx4j.UnitsOfMeasurement;
import org.docx4j.XmlUtils;
import org.docx4j.convert.in.xhtml.renderer.Docx4jUserAgent;
import org.docx4j.convert.in.xhtml.renderer.DocxRenderer;
import org.docx4j.convert.out.html.HtmlCssHelper;
import org.docx4j.jaxb.Context;
import org.docx4j.math.CTOMathPara;
import org.docx4j.model.PropertyResolver;
import org.docx4j.model.structure.SectionWrapper;
import org.docx4j.model.properties.Property;
import org.docx4j.model.properties.PropertyFactory;
import org.docx4j.model.properties.paragraph.AbstractParagraphProperty;
import org.docx4j.model.properties.paragraph.Indent;
import org.docx4j.model.properties.run.AbstractRunProperty;
import org.docx4j.model.properties.run.FontSize;
import org.docx4j.openpackaging.exceptions.CyclicStylesException;
import org.docx4j.openpackaging.exceptions.Docx4JException;
import org.docx4j.openpackaging.exceptions.InvalidFormatException;
import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.openpackaging.parts.WordprocessingML.NumberingDefinitionsPart;
import org.docx4j.openpackaging.parts.WordprocessingML.StyleDefinitionsPart;
import org.docx4j.openpackaging.parts.relationships.Namespaces;
import org.docx4j.openpackaging.parts.relationships.RelationshipsPart;
import org.docx4j.utils.ResourceUtils;
import org.docx4j.wml.Body;
import org.docx4j.wml.BooleanDefaultTrue;
import org.docx4j.wml.Br;
import org.docx4j.wml.CTBookmark;
import org.docx4j.wml.CTMarkupRange;
import org.docx4j.wml.CTSimpleField;
import org.docx4j.wml.ContentAccessor;
import org.docx4j.wml.P;
import org.docx4j.wml.P.Hyperlink;
import org.docx4j.wml.PPr;
import org.docx4j.wml.PPrBase;
import org.docx4j.wml.PPrBase.Ind;
import org.docx4j.wml.PPrBase.NumPr;
import org.docx4j.wml.PPrBase.PStyle;
import org.docx4j.wml.ParaRPr;
import org.docx4j.wml.R;
import org.docx4j.wml.RFonts;
import org.docx4j.wml.RPr;
import org.docx4j.wml.RStyle;
import org.docx4j.wml.Style;
import org.docx4j.wml.Tbl;
import org.docx4j.wml.Tc;
import org.docx4j.wml.Text;
import org.docx4j.wml.Tr;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.w3c.dom.Document;
import org.w3c.dom.DocumentFragment;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.css.CSSPrimitiveValue;
//import org.w3c.dom.css.CSSPrimitiveValue;
//import org.w3c.dom.css.CSSValue;
import org.xml.sax.InputSource;

import com.openhtmltopdf.css.constants.CSSName;
import com.openhtmltopdf.css.newmatch.CascadedStyle;
import com.openhtmltopdf.css.sheet.PropertyDeclaration;
import com.openhtmltopdf.css.sheet.StylesheetInfo;
import com.openhtmltopdf.css.constants.IdentValue;
import com.openhtmltopdf.css.parser.PropertyValue;
import com.openhtmltopdf.css.style.CalculatedStyle;
import com.openhtmltopdf.css.style.DerivedValue;
import com.openhtmltopdf.css.style.FSDerivedValue;
import com.openhtmltopdf.css.parser.FSColor;
import com.openhtmltopdf.css.style.derived.ColorValue;
import com.openhtmltopdf.css.style.derived.CountersValue;
import com.openhtmltopdf.css.style.derived.FunctionValue;
import com.openhtmltopdf.css.style.derived.LengthValue;
import com.openhtmltopdf.css.style.derived.ListValue;
import com.openhtmltopdf.css.style.derived.NumberValue;
import com.openhtmltopdf.css.style.derived.StringValue;
import com.openhtmltopdf.layout.Styleable;
import com.openhtmltopdf.newtable.TableBox;
import com.openhtmltopdf.outputdevice.helper.ExternalResourceControlPriority;
import com.openhtmltopdf.render.AnonymousBlockBox;
import com.openhtmltopdf.render.BlockBox;
import com.openhtmltopdf.render.BlockBox.ContentType;
import com.openhtmltopdf.render.Box;
import com.openhtmltopdf.render.InlineBox;
import com.openhtmltopdf.resource.XMLResource;

import static org.docx4j.wml.STBrType.PAGE;

/**
 * Convert XHTML + CSS to WordML content.  Can convert an entire document, 
 * or a fragment consisting of one or more block level objects.
 * 
 * Your XHTML must be well formed XML!  
 * 
 * For usage examples, please see org.docx4j.samples/XHTMLImportFragment, 
 * and XHTMLImportDocument 
 * 
 * For best results, be sure to include src/main/resources on your classpath. 
 * 
 * Includes support for:
 * - paragraph and run formatting
 * - tables
 * - images
 * - lists (ordered, unordered)#
 * 
 * People complain flying-saucer is slow
 * (due to DTD related network lookups).
 * See http://stackoverflow.com/questions/5431646/is-there-any-way-improve-the-performance-of-flyingsaucer
 * 
 * Looking at FSEntityResolver, the problem is that there
 * is no resources/schema on dir anymore which can be put on
 * the classpath.  Once this problem is fixed, things work better.
 * 
 * TODO:
 * - insert, delete
 * - space-before, space-after unrecognized CSS property
 * 
 * @author jharrop
 * @since 2.8
 *
 */
public class XHTMLImporterImpl implements XHTMLImporter {
	
	public static Logger log = LoggerFactory.getLogger(XHTMLImporterImpl.class);		

	private XHTMLImporterImpl() {}

    protected WordprocessingMLPackage wordMLPackage;
    private RelationshipsPart rp;
    private NumberingDefinitionsPart ndp;
    
	static Templates mathXSLT;	
	
	/**
	 * Opt-in XSLT MathML→OMML path, used only when the caller sets the
	 * {@code docx4j-ImportXHTML.mml2omml} property to their own stylesheet.
	 * By default MathML is converted natively by {@link org.docx4j.convert.in.xhtml.math.MathMLToOmml}
	 * (no XSLT, no Microsoft MML2OMML.XSL), so this is rarely needed.
	 */
	public static Templates getMathXSLT() throws IOException, TransformerConfigurationException {

		if (mathXSLT==null) {

			Source xsltSource  = new StreamSource(
					ResourceUtils.getResourceViaProperty("docx4j-ImportXHTML.mml2omml",
							"mml2omml.xslZ")
					);

			// User-supplied mml2omml.xsl XSLT (only reached when the property above
			// is set), possibly
			// https://raw.githubusercontent.com/MartinPaulEve/meTypeset/master/docx/utils/maths/mml2omml.xsl
    		/* You need to add the template:
    		 * 
				  <xsl:template match="/|*">
				    <oMath>
				      <xsl:apply-templates mode="mml"  />
				    </oMath>
				  </xsl:template>

    		 */
			
			mathXSLT = XmlUtils.getTransformerTemplate(xsltSource);
		}
		
		return mathXSLT;
		
	}
    
	
	public XHTMLImporterImpl(WordprocessingMLPackage wordMLPackage) throws Docx4JException {
		
		displayFormattingOptionSettings();
		
    	this.wordMLPackage= wordMLPackage;
    	rp = wordMLPackage.getMainDocumentPart().getRelationshipsPart();
    	ndp = wordMLPackage.getMainDocumentPart().getNumberingDefinitionsPart();
		if (ndp==null) {
			log.debug("No NumberingDefinitions part - so adding");
			try {
				ndp = new NumberingDefinitionsPart();
				wordMLPackage.getMainDocumentPart().addTargetPart(ndp);
				ndp.setJaxbElement( Context.getWmlObjectFactory().createNumbering() );				
			} catch (InvalidFormatException e1) {
				// Won't happen
				e1.printStackTrace();
			}
		}

    	listHelper = new ListHelper(this, ndp);
    	tableHelper = new TableHelper(this);
    	
    	
		if (hyperlinkStyleId !=null && wordMLPackage instanceof WordprocessingMLPackage) {
			((WordprocessingMLPackage)wordMLPackage).getMainDocumentPart().getPropertyResolver().activateStyle(hyperlinkStyleId);
		}
		
		initStyleMap(wordMLPackage.getMainDocumentPart().getStyleDefinitionsPart());
		
		imports = Context.getWmlObjectFactory().createBody();
		contentContextStack.push(imports);
		
		bookmarkHelper = new BookmarkHelper(wordMLPackage);
    }	
	
	/**
	 * Configure, how the Importer styles hyperlinks
	 * 
	 * If hyperlinkStyleId is set to <code>null</code>, hyperlinks are
	 * styled using just the CSS. This is the default behavior.
	 * 
	 * If hyperlinkStyleId is set to <code>"someWordHyperlinkStyleName"</code>, 
	 * that style is used. The default Word hyperlink style name is "Hyperlink".
	 * It is currently your responsibility to define that style in your
	 * styles definition part.
	 * 
	 * @param hyperlinkStyleID
	 *            The style to use for hyperlinks (eg Hyperlink)
	 */
	public void setHyperlinkStyle (
			String hyperlinkStyleID) {
		hyperlinkStyleId = hyperlinkStyleID;
	}
	private String hyperlinkStyleId = null;	
	
	
    /**
	 * If you have your own implementation of the XHTMLImageHandler interface
	 * which you'd like to use.
	 */
	public void setXHTMLImageHandler(XHTMLImageHandler xHTMLImageHandler) {
		this.xHTMLImageHandler = xHTMLImageHandler;
	}
	
	private XHTMLImageHandler xHTMLImageHandler = new XHTMLImageHandlerDefault(this);
	
	/**
	 * Whether the importer may fetch the resources a document refers to: stylesheets
	 * (link and @import), images, fonts and so on, by any protocol, file: included.
	 * Default true.
	 *
	 * <p>When false, nothing is fetched: the renderer's user agent refuses every
	 * external resource, and an img whose src isn't a data: URI is left out, without
	 * calling the XHTMLImageHandler and without "[MISSING IMAGE ...]" text.  data: images
	 * are still added.  style elements and attributes, and the default stylesheet,
	 * still apply.
	 *
	 * <p>This is not about the document itself: convert(URL) and convert(File) still
	 * read the URL or file they are given.
	 *
	 * @since 17.3.4
	 */
	public void setExternalResourcesAllowed(boolean allowed) {
		this.externalResourcesAllowed = allowed;
	}

	/**
	 * @since 17.3.4
	 */
	public boolean isExternalResourcesAllowed() {
		return externalResourcesAllowed;
	}

	private boolean externalResourcesAllowed = true;

	/**
	 * Whether an a/@href is checked before it becomes a link.  Default true: a target whose
	 * scheme {@link LinkSchemes} doesn't allow (javascript:, vbscript:, data:, ms-msdt: and
	 * the like) gives no link, its text kept, as if the a had no href; the first one refused
	 * in each convert is logged at WARN.  A fragment (#name) is always allowed.
	 *
	 * <p>Set false to keep every target as written, as Word does when it imports an HTML
	 * altChunk: for example to inspect a document's links, rather than to pass them on.
	 * See docs/change-requests/CR-005.
	 *
	 * @since 17.3.4
	 */
	public void setLinkSchemesChecked(boolean checked) {
		this.linkSchemesChecked = checked;
	}

	/**
	 * @since 17.3.4
	 */
	public boolean isLinkSchemesChecked() {
		return linkSchemesChecked;
	}

	private boolean linkSchemesChecked = true;

	/** Whether this convert has logged a refused link yet */
	private boolean linkRefused;

	/**
	 * @return href, or "" where its scheme isn't allowed, so that the a is imported as if it had
	 * no href
	 */
	private String checkedHref(String href) {
		if (!linkSchemesChecked
				|| href == null || href.trim().equals("")
				|| LinkSchemes.isAllowed(href)) {
			return href;
		}
		if (linkRefused) {
			log.debug("Not a link, since its scheme isn't allowed: " + href);
		} else {
			log.warn("Not a link, since its scheme isn't allowed (see LinkSchemes; others may follow): " + href);
			linkRefused = true;
		}
		return "";
	}

	/**
	 * Whether content which CSS display: none hides is imported as hidden text
	 * (w:vanish), as Word imports it from an HTML altChunk.  Default false: such content
	 * is left out, as before.
	 *
	 * <p>When true, each element whose display: none comes from the author (a style
	 * attribute, a style element or a linked stylesheet; not the default stylesheet, so
	 * head and script stay out) is laid out with its default display, and what it
	 * produces gets w:vanish: on the runs, and on the paragraph marks of paragraphs it
	 * produces wholly.  A row whose tr, thead, tbody, tfoot or table is hidden also
	 * gets w:trPr/w:hidden.  An element inside a hidden one whose display the author sets to
	 * anything but none or inherit shows again, with its content, as in Word.
	 * w:vanish is applied whatever the FormattingOption.
	 *
	 * <p>The cascade is openhtmltopdf's, for print media; a caller who wants Word's
	 * rules (which apply no @media rule, and ignore some selectors) rewrites the style
	 * elements first.  The style attributes of the document being converted are changed
	 * for the length of the convert, and restored.
	 *
	 * @see #getHiddenContent()
	 * @since 17.3.4
	 */
	public void setDisplayNoneAsHidden(boolean displayNoneAsHidden) {
		this.displayNoneAsHidden = displayNoneAsHidden;
	}

	/**
	 * @since 17.3.4
	 */
	public boolean isDisplayNoneAsHidden() {
		return displayNoneAsHidden;
	}

	private boolean displayNoneAsHidden = false;

	/**
	 * Whether a table's row groups (thead, tbody, tfoot, and rows directly in the
	 * table) are imported in the order the source has them, as Word imports an HTML
	 * altChunk.  Default false: the first thead (or other display: table-header-group)
	 * comes first and the first tfoot (or table-footer-group) last, as a browser lays
	 * them out.  Only the order of the row groups changes; the rows in each, and their
	 * cells, are as before.  With setDisplayNoneAsHidden, a hidden tfoot stays where
	 * it is, too.
	 *
	 * @since 17.3.4
	 */
	public void setTableRowGroupsInSourceOrder(boolean tableRowGroupsInSourceOrder) {
		this.tableRowGroupsInSourceOrder = tableRowGroupsInSourceOrder;
	}

	/**
	 * @since 17.3.4
	 */
	public boolean isTableRowGroupsInSourceOrder() {
		return tableRowGroupsInSourceOrder;
	}

	private boolean tableRowGroupsInSourceOrder = false;

	private DisplayNoneHelper displayNoneHelper = new DisplayNoneHelper(false);

	/**
	 * What the last convert imported as hidden text (see setDisplayNoneAsHidden), by the
	 * element it came from.
	 *
	 * <p>Each key is an outermost hidden element which produced content, in document
	 * order: an element inside a hidden one is reported through the outer one, unless an
	 * element between them shows its content again.  An element which produced nothing is
	 * absent.  Each value is what that element produced, in order: the paragraphs and
	 * tables it produced wholly (not again the paragraphs inside such a table), and its
	 * hidden runs in other paragraphs.
	 *
	 * <p>The keys are elements of the document laid out: the caller's own, when
	 * convert(Node) is given a Document; for any other Node, the importer lays out a copy
	 * (importNode), so they are the copy's; for the other convert methods, the importer's
	 * own parse.
	 *
	 * <p>Empty when the option is off; replaced by each convert.
	 *
	 * @since 17.3.4
	 */
	public Map<Element, List<Object>> getHiddenContent() {
		return displayNoneHelper.getHiddenContent();
	}

	@Override
	public void setMaxWidth(int maxWidth, String tableStyle) {
	    xHTMLImageHandler.setMaxWidth(maxWidth, tableStyle);
	}

	private Integer textWidth = null;

	/**
	 * The width of the text the converted content will go into, in twips.  The XHTML is laid
	 * out at this width, so width: 100% and the other percentage widths of tables and images
	 * are of it, and a centred table is centred on it.  The body's own margins, border and
	 * padding lie outside it, as the page's margins do.
	 *
	 * <p>By default (null), it's the writable width of the package's last section, where
	 * content is usually added; a package with no sectPr is laid out on openhtmltopdf's A4,
	 * less 0.5in margins.  Set it for content bound for somewhere narrower or wider: a table
	 * cell, a header, or another section.  The document's own @page doesn't change it (CR-009).
	 *
	 * @param twips the width, or null for the last section's
	 * @since 17.3.5
	 */
	public void setTextWidth(Integer twips) {
		this.textWidth = twips;
	}

	/**
	 * @return the width given to setTextWidth, in twips, or null for the last section's
	 * @since 17.3.5
	 */
	public Integer getTextWidth() {
		return textWidth;
	}

	/**
	 * The text width for the layout, in the renderer's dots, or -1 for openhtmltopdf's own page.
	 */
	private int textWidthInDots() {
		Integer twips = textWidth;
		if (twips==null && wordMLPackage!=null) {
			List<SectionWrapper> sections = wordMLPackage.getDocumentModel().getSections();
			if (!sections.isEmpty()) {
				twips = sections.get(sections.size()-1).getPageDimensions().getWritableWidthTwips();
			}
		}
		if (twips==null || twips<=0) {
			return -1;
		}
		return Math.round(twips * renderer.getSharedContext().getDPI() / 1440f);
	}
	
	
	
	// Extension point, for example DivToSdt
	private DivHandler divHandler;
	
	public void setDivHandler(DivHandler divHandler) {
		this.divHandler = divHandler;
	}
	
	
	
	private Body imports = null; 
    
    
    
    private ListHelper listHelper;
    
    protected ListHelper getListHelper() {
		return listHelper;
	}
	private TableHelper tableHelper;
    
	protected TableHelper getTableHelper() {
	    return tableHelper;
	}
	
    private DocxRenderer renderer;
    
    /**
	 * @return the renderer
     * @throws CyclicStylesException 
	 */
	protected DocxRenderer getRenderer() throws CyclicStylesException {
		if (renderer==null) {
			
			if (paragraphFormatting==FormattingOption.CLASS_PLUS_OTHER
					|| paragraphFormatting==FormattingOption.CLASS_TO_STYLE_ONLY ) {
					// Not strictly necessary in the CLASS_TO_STYLE_ONLY case
				
				renderer = new DocxRenderer(stylesToCSS());
				
			} else {			
				renderer = new DocxRenderer();
			}
			
		}
		
		if (!externalResourcesAllowed) {
			// Here rather than at creation, so it also covers a renderer given to setRenderer
			Docx4jUserAgent userAgent = renderer.getDocx4jUserAgent();
			for (ExternalResourceControlPriority priority : ExternalResourceControlPriority.values()) {
				userAgent.setAccessController(priority, (uri, type) -> false);
			}
		}
		
		return renderer;
	}

	/**
	 * After a failure before layoutAndTraverse (which closes the renderer itself): close
	 * the renderer, so that the next convert gets a fresh one rather than this one, with
	 * its PDDocument open and the access controllers of the failed convert installed.
	 * (The renderer is created before the parse rather than after it, since creating it
	 * registers the SharedContext openhtmltopdf's XMLResource.load wants on the thread.)
	 */
	private void discardRenderer() {
		if (renderer != null) {
			renderer.close();
			renderer = null;
		}
	}

	/**
	 * @param renderer the renderer to set
	 */
	public void setRenderer(DocxRenderer renderer) {
		this.renderer = renderer;
	}
	
    /**
	 * Map a font family, for example "Century Gothic" in:
	 * 
	 *    font-family:"Century Gothic", Helvetica, Arial, sans-serif;
	 * 
	 * to a w:rFonts object, for example:
	 * 
	 *    <w:rFonts w:ascii="Arial Black" w:hAnsi="Arial Black"/>
	 * 
	 * Assuming style font-family:"Century Gothic", Helvetica, Arial, sans-serif;
	 * the first font family for which there is a mapping is the one
	 * which will be used. 
	 * 
	 * xhtml-renderer's CSSName defaults font-family: serif
	 * 
	 * It is your responsibility to ensure a suitable font is available 
	 * on the target system (or embedded in the docx package).  If we 
	 * (eventually) support CSS @font-face, docx4j could do that
	 * for you (at least for font formats we can convert to something
	 * embeddable).
	 * 
	 * You should set these up once, for all your subsequent 
	 * imports, since some stuff is cached and currently won't get updated
	 * if you add fonts later.
	 * 
	 * @since 3.0
	 */
	public static void addFontMapping(String cssFontFamily, RFonts rFonts) {
		FontHandler.addFontMapping(cssFontFamily, rFonts);
	}

	public static void addFontMapping(String cssFontFamily, String font) {
		
		FontHandler.addFontMapping(cssFontFamily, font);
	}

	/**
	 * @param runFormatting
	 *            the runFormatting to set
	 */
	public void setRunFormatting(FormattingOption runFormatting) {
		this.runFormatting = runFormatting;
	}
	private FormattingOption runFormatting = FormattingOption.CLASS_PLUS_OTHER;

	/**
	 * @param paragraphFormatting
	 *            the paragraphFormatting to set
	 */
	public void setParagraphFormatting(
			FormattingOption paragraphFormatting) {
		this.paragraphFormatting = paragraphFormatting;
	}
	private FormattingOption paragraphFormatting = FormattingOption.CLASS_PLUS_OTHER;

	/**
	 * @param tableFormatting the tableFormatting to set
	 */
	public void setTableFormatting(FormattingOption tableFormatting) {
		this.tableFormatting = tableFormatting;
	}
	private FormattingOption tableFormatting = FormattingOption.CLASS_PLUS_OTHER;

	protected FormattingOption getTableFormatting() {
		return tableFormatting;
	}

	private void displayFormattingOptionSettings() {
		log.info("tableFormatting: " + tableFormatting);
		log.info("paragraphFormatting: " + paragraphFormatting);
		log.info("runFormatting: " + runFormatting);
	}
	
	/**
	 * If the CSS white list is non-null,
	 * a CSS property will only be honoured if it is on the list.
	 * 
	 * Useful where suitable default values aren't being provided via
	 * @class, or direct values are otherwise providing unwanted results.
	 * 
	 * Using this should be a last resort.
	 * 
	 * @param cssWhiteList the cssWhiteList to set
	 */
	@Deprecated
	public static void setCssWhiteList(Set<String> cssWhiteList) {
		XHTMLImporterImpl.cssWhiteList = cssWhiteList;
	}
	private static Set<String> cssWhiteList = null;



	
	private HeadingHandler headingHandler = null;
	
	/**
	 * Whether h1 to h6 get Word's heading styles: hN gets the paragraph style named
	 * "heading N", whatever its id (so a localised template works too), where the
	 * package defines one; otherwise w:outlineLvl N-1, so that the heading still shows
	 * in the navigation pane and a table of contents.  No style is added to the package.
	 * 
	 * <p>A heading whose @class names a paragraph style keeps that style instead.  Under
	 * CLASS_PLUS_OTHER, the CSS (including the default stylesheet's font size and 
	 * weight) is still applied as direct formatting over the style.
	 * 
	 * <p>Default: the property docx4j-ImportXHTML.Element.Heading.MapToStyle, else false.
	 * 
	 * @since 17.3.4
	 */
	public void setMapHeadingsToStyles(boolean mapHeadingsToStyles) {
		this.mapHeadingsToStyles = mapHeadingsToStyles;
	}
	
	/**
	 * @since 17.3.4
	 */
	public boolean isMapHeadingsToStyles() {
		return mapHeadingsToStyles;
	}
	
	private boolean mapHeadingsToStyles = ImportXHTMLProperties.getProperty("docx4j-ImportXHTML.Element.Heading.MapToStyle", false);
	
	private BookmarkHelper bookmarkHelper; 
	
	//@Override
	public AtomicInteger getBookmarkIdLast() // actually, this returns that incremented by 1.
	{  
		return bookmarkHelper.getBookmarkId();
	}

	/* 
	 * Support injecting a starting bookmark value, so bookmark numbers
	 * can be managed across invocations.
	 * 
	 * @see org.docx4j.convert.in.xhtml.XHTMLImporter#setBookmarkIdNext(java.util.concurrent.atomic.AtomicInteger)
	 */
	//@Override
	public void setBookmarkIdNext(AtomicInteger val) {
		bookmarkHelper.setBookmarkId(val);		
	}
	
	
	private CTMarkupRange markuprange;
	

	/**
	 * Use the default font size in this docx, as equivalent of CSS font-size: medium:
	 * the w:sz its w:rPrDefault states; where its w:rPrDefault states none, the standard's
	 * 10pt; and where it has no w:rPrDefault (or no styles part), Word's 12pt, as docx4j's
	 * DocumentDefaults gives them.
	 * @since 3.0
	 */
	private void setDefaultFontSize() {
		
		RPr rPr = wordMLPackage.getMainDocumentPart().getDocumentDefaults().getRPr();
		FontSize.mediumHalfPts.set(rPr.getSz()!=null ? rPr.getSz().getVal() : BigInteger.valueOf(20));
	}
	
	private void unsetDefaultFontSize() {
		FontSize.mediumHalfPts.remove(); // remove thread local var when we're done
	}
	
	java.util.Map<String, org.docx4j.wml.Style> stylesByID = new java.util.HashMap<String, org.docx4j.wml.Style>();
    private void initStyleMap(StyleDefinitionsPart sdp) {
    	
    	if (sdp==null) return;

    	org.docx4j.wml.Styles styles = sdp.getJaxbElement();
    	
		for ( org.docx4j.wml.Style s : styles.getStyle() ) {				
			stylesByID.put(s.getStyleId(), s);				
		}
    }
	
	/**
	 * Where @class is to be used as a mapping to an existing Word style,
	 * we also want FS to use that Word style in the CSS it is applying
	 * (since if this does not happen, some of the CSS applied will be 
	 * default CSS, and this will overwrite the intended style with direct
	 * formatting assuming CLASS_PLUS_OTHER) 
	 * @param pkg
	 * @return
	 * @throws CyclicStylesException 
	 */
	private String stylesToCSS() throws CyclicStylesException {
		
		StyleDefinitionsPart sdp = wordMLPackage.getMainDocumentPart().getStyleDefinitionsPart();
		if (sdp==null) return ""; // no styles part, so no Word style for @class to map to
		String css = sdp.getCss();
		
		if (css==null) {
			StringBuilder result = new StringBuilder();
			HtmlCssHelper.createCssForStyles(wordMLPackage, wordMLPackage.getMainDocumentPart().getStyleTree(), result);
			css = result.toString();
			sdp.setCss(css);
		}
		
		log.debug(css);
		
		return css;
	}
    

    /**
     * Convert the well formed XHTML contained in file to a list of WML objects.
     * 
     * @param file
     * @param baseUrl
     * @param wordMLPackage
     * @return
     * @throws Docx4JException if the XHTML isn't well-formed (from 17.3.4; before, openhtmltopdf's
     *         unchecked XRRuntimeException), or can't be converted
     */
    public List<Object> convert(File file, String baseUrl) throws Docx4JException {

        File parent = file.getAbsoluteFile().getParentFile();
        String uri;
        String base;
        try {
            uri = file.toURI().toURL().toExternalForm();
            base = (parent == null ? "" : parent.toURI().toURL().toExternalForm());
        } catch (MalformedURLException e) {
            throw new Docx4JException("Malformed URL", e);
        }

        renderer = getRenderer();
        renderer.setDocument(loadDocument(uri), base);

        return layoutAndTraverse();
    }

    /**
     * Convert the well formed XHTML from the specified SAX InputSource
     * 
     * @param is
     * @param baseUrl
     * @param wordMLPackage
     * @return
     * @throws Docx4JException if the XHTML isn't well-formed (from 17.3.4; before, openhtmltopdf's
     *         unchecked XRRuntimeException), or can't be converted
     */
    public List<Object> convert(InputSource is,  String baseUrl) throws Docx4JException {

        renderer = getRenderer(); // before the parse: XMLResource.load wants its SharedContext on the thread
        
        Document dom;
        try {
        	dom = XMLResource.load(is).getDocument();
        } catch (com.openhtmltopdf.util.XRRuntimeException xre) {
        	discardRenderer();
        	throw notWellFormed(xre);
        }
        renderer.setDocument(dom, baseUrl);
        
        return layoutAndTraverse();
    }

    /**
     * Convert the HTML in an MHT (MIME HTML, for example an altChunk): its first text/html 
     * part, transfer-decoded (quoted-printable or base64).  The encoding is taken from a 
     * byte order mark, else from the part's declared charset, else detected as for
     * convert(InputStream, String).
     * 
     * <p>The part is parsed as XML.  Where it isn't well-formed (Word's own MHT is HTML, 
     * not XHTML), it is parsed as HTML with jsoup, an optional dependency, if jsoup is 
     * on the classpath (on the module path: --add-modules org.jsoup); otherwise this 
     * throws a Docx4JException.  (Since 17.3.4.)
     * 
     * @param is
     * @param baseUrl
     * @return
     * @throws Docx4JException
     */
    public List<Object> convertMHT(InputStream is, String baseUrl) throws Docx4JException {
    	
    	// First, extract HTML from the MHT.  Only the first text/html part is used, so
    	// stop there: the parts after it aren't read, nor counted against mime4j's limits
    	// (from 0.8.15, 512 parts).  The parser's own stop() only drops what it has buffered.
    	MHTContentHandler handler = new MHTContentHandler() {
    		@Override
    		public void body(BodyDescriptor bd, InputStream is) throws MimeException, IOException {
    			super.body(bd, is);
    			if (getBodyBytes()!=null) throw new HtmlPartRead();
    		}
    	};
    	MimeStreamParser parser = new MimeStreamParser();
    	parser.setContentDecoding(true);
    	parser.setContentHandler(handler);
    	try {
    		parser.parse(is);
    	} catch (HtmlPartRead done) {
    		// the rest of the MHT is left unread
    	} catch (MimeException | IOException e) {
    		throw new Docx4JException(e.getMessage(), e);
    	}
    	byte[] html = handler.getBodyBytes();
    	if (html==null) {
    		log.error("No text/html part in mht");
    		throw new Docx4JException("No text/html part in mht");
    	}
    	
    	// A byte order mark wins over the declared charset: BIRT writes UTF-8 with a BOM,
    	// but declares gb2312.  mime4j reports us-ascii where no charset is declared, so 
    	// for that, let the XML parser detect the encoding (us-ascii is a subset of UTF-8).
    	Charset charset = null;
    	String declared = handler.getCharset();
    	if (!startsWithBOM(html) 
    			&& declared!=null && !"us-ascii".equalsIgnoreCase(declared)) {
    		try {
    			charset = Charset.forName(declared);
    		} catch (IllegalArgumentException e) { // IllegalCharsetNameException, UnsupportedCharsetException
    			log.warn("Unsupported charset '" + declared + "' in mht; detecting the encoding instead");
    		}
    	}
    	Document dom;
    	try {
    		dom = (charset==null ? XMLResource.load(new ByteArrayInputStream(html))
    				: XMLResource.load(new InputStreamReader(new ByteArrayInputStream(html), charset))).getDocument();
    	} catch (com.openhtmltopdf.util.XRRuntimeException xre) {
    		// Not well-formed XML; Word's own MHT, for one, is HTML
    		if (!isJsoupAvailable()) {
    			throw new Docx4JException("The HTML in the mht isn't well-formed XML; to read it as HTML, "
    					+ "add jsoup (org.jsoup:jsoup) to the classpath", xre);
    		}
    		log.info("The HTML in the mht isn't well-formed XML (" + xre.getMessage() + "), so reading it with jsoup");
    		try {
    			dom = JsoupHtml.parse(html, charset, baseUrl);
    		} catch (IOException ioe) {
    			throw new Docx4JException(ioe.getMessage(), ioe);
    		}
    	}
    	return convert(dom, baseUrl);
    }
    
    /** Ends convertMHT's parse once the text/html part is read. */
    private static final class HtmlPartRead extends MimeException {
    	private static final long serialVersionUID = 1L;
    	HtmlPartRead() {
    		super("text/html part read");
    	}
    }
    
    /**
     * Whether jsoup, an optional dependency, is on the classpath (or, on the module path,
     * resolved, for example with --add-modules org.jsoup).  Named as a string, so that
     * nothing here needs jsoup.
     */
    private static boolean isJsoupAvailable() {
    	try {
    		Class.forName("org.jsoup.Jsoup", false, XHTMLImporterImpl.class.getClassLoader());
    		return true;
    	} catch (ClassNotFoundException | LinkageError e) {
    		return false;
    	}
    }
    
    private static boolean startsWithBOM(byte[] b) {
    	return (b.length>=3 && (b[0]&0xFF)==0xEF && (b[1]&0xFF)==0xBB && (b[2]&0xFF)==0xBF) // UTF-8
    			|| (b.length>=2 && (b[0]&0xFF)==0xFE && (b[1]&0xFF)==0xFF) // UTF-16BE
    			|| (b.length>=2 && (b[0]&0xFF)==0xFF && (b[1]&0xFF)==0xFE); // UTF-16LE
    }
    
    /**
     * @param is
     * @param baseUrl
     * @param wordMLPackage
     * @return
     * @throws Docx4JException if the XHTML isn't well-formed (from 17.3.4; before, openhtmltopdf's
     *         unchecked XRRuntimeException), or can't be converted
     */
    public List<Object> convert(InputStream is, String baseUrl) throws Docx4JException {

        renderer = getRenderer(); // before the parse: XMLResource.load wants its SharedContext on the thread
        
        Document dom;
        try {
        	dom = XMLResource.load(is).getDocument();
        } catch (com.openhtmltopdf.util.XRRuntimeException xre) {
        	discardRenderer();
        	throw notWellFormed(xre);
        }
        renderer.setDocument(dom, baseUrl);

        return layoutAndTraverse();
    }
    
    /**
     * Convert the XHTML in node: a Document, or an Element or DocumentFragment, which is
     * copied into a new document (a fragment of several nodes, in a div).
     * 
     * @param node
     * @param baseUrl
     * @return
     * @throws Docx4JException for any other kind of node, or where the XHTML can't be converted
     */
    public List<Object> convert(Node node,  String baseUrl) throws Docx4JException {

        Document doc = documentFor(node);
        renderer = getRenderer();
        renderer.setDocument( doc, baseUrl );
        return layoutAndTraverse();
    }

    /**
     * The document convert(Node) imports: the Document itself; an Element, copied into a
     * new document as its root; a DocumentFragment likewise where it holds one element, else
     * its children in a div, since a document has one root.
     *
     * @throws Docx4JException for any other kind of node (text, a comment, an attribute),
     *         which can't be a document's root
     */
    private static Document documentFor(Node node) throws Docx4JException {
        if (node instanceof Document) {
            return (Document) node;
        }
        Document doc = XmlUtils.neww3cDomDocument();
        if (node instanceof Element) {
            doc.appendChild(doc.importNode(node, true));
            return doc;
        }
        if (node instanceof DocumentFragment) {
            Element element = null;
            int elements = 0;
            boolean text = false;
            for (Node n = node.getFirstChild(); n != null; n = n.getNextSibling()) {
                if (n instanceof Element) {
                    elements++;
                    element = (Element) n;
                } else if ((n.getNodeType() == Node.TEXT_NODE || n.getNodeType() == Node.CDATA_SECTION_NODE)
                        && !n.getNodeValue().trim().isEmpty()) {
                    text = true;
                }
            }
            if (elements == 1 && !text) {
                doc.appendChild(doc.importNode(element, true));
            } else {
                String ns = element == null ? "http://www.w3.org/1999/xhtml" : element.getNamespaceURI();
                Element div = ns == null ? doc.createElement("div") : doc.createElementNS(ns, "div");
                doc.appendChild(div);
                for (Node n = node.getFirstChild(); n != null; n = n.getNextSibling()) {
                    div.appendChild(doc.importNode(n, true));
                }
            }
            return doc;
        }
        throw new Docx4JException("convert(Node) takes a Document, an Element or a DocumentFragment, not "
                + node.getClass().getSimpleName() + " " + node.getNodeName());
    }
    
    /**
     * @param reader
     * @param baseUrl
     * @param wordMLPackage
     * @return
     * @throws Docx4JException if the XHTML isn't well-formed (from 17.3.4; before, openhtmltopdf's
     *         unchecked XRRuntimeException), or can't be converted
     */
    public List<Object> convert(Reader reader,  String baseUrl) throws Docx4JException {

        renderer = getRenderer(); // before the parse: XMLResource.load wants its SharedContext on the thread
        
        Document dom;
        try {
        	dom = XMLResource.load(reader).getDocument();
        } catch (com.openhtmltopdf.util.XRRuntimeException xre) {
        	discardRenderer();
        	throw notWellFormed(xre);
        }
        renderer.setDocument(dom, baseUrl);
        
        return layoutAndTraverse();
    }
    
//    /**
//     * @param source
//     * @param baseUrl
//     * @param wordMLPackage
//     * @return
//     * @throws IOException
//     */
//    public List<Object> convert(Source source,  String baseUrl) throws Docx4JException {
//    	    	
//        renderer = getRenderer();
//                
//        Document dom = XMLResource.load(source).getDocument();        
//        renderer.setDocument(dom, baseUrl);
//
//        renderer.layout();
//                    
//        traverse(renderer.getRootBox(),  null);
//        
//        return imports.getContent();    	
//    }
    
    //public List<Object> convert(XMLEventReader reader) throws IOException {
    //public List<Object> convert(XMLStreamReader reader) throws IOException {
    
    /**
     * Convert the well formed XHTML found at the specified URI to a list of WML objects.
     * 
     * @param url
     * @param wordMLPackage
     * @return
     * @throws Docx4JException if the XHTML isn't well-formed (from 17.3.4; before, openhtmltopdf's
     *         unchecked XRRuntimeException), or can't be converted
     */
    public List<Object> convert(URL url) throws Docx4JException {

        renderer = getRenderer();
        
        String urlString = url.toString();
        Document dom =loadDocument(urlString);
        renderer.setDocument(dom, urlString);
        return layoutAndTraverse();
    }

    /**
     * Read the document given to convert(File) or convert(URL).  The renderer's user
     * agent reads it, except when external resources aren't allowed: that user agent
     * then refuses every URI, this one included.  Read as UTF-8, as the user agent does.
     */
    private Document loadDocument(String uri) throws Docx4JException {
        try {
            Document dom;
            if (externalResourcesAllowed) {
                // null, not an exception, where the user agent can't open it (it logs)
                dom = renderer.loadDocument(uri);
                if (dom == null) {
                    throw new Docx4JException("Couldn't read " + uri);
                }
            } else {
                try (Reader reader = new InputStreamReader(new URL(uri).openStream(), StandardCharsets.UTF_8)) {
                    dom = XMLResource.load(reader).getDocument();
                } catch (IOException e) {
                    throw new Docx4JException("Couldn't read " + uri, e);
                }
            }
            return dom;
        } catch (com.openhtmltopdf.util.XRRuntimeException xre) {
            discardRenderer();
            throw notWellFormed(xre);
        } catch (Docx4JException | RuntimeException e) {
            discardRenderer();
            throw e;
        }
    }

    /**
     * The Docx4JException for a document openhtmltopdf's XMLResource couldn't parse, with the
     * line and column where it isn't well-formed, or where it passed one of the JDK's XML limits,
     * and the parser's reason.  XMLResource throws its own unchecked XRRuntimeException; every
     * convert that parses gives this instead (CR-005), as convert(String) always did.
     */
    private static Docx4JException notWellFormed(com.openhtmltopdf.util.XRRuntimeException xre) {
    	// javax.xml.transform.TransformerException te
    	Throwable t = xre.getCause();
    	if (t instanceof javax.xml.transform.TransformerException) {
        	log.error(t.getMessage(), t);
        	// eg content of elements must consist of well-formed character data or markup.
        	// or a JDK limit, such as Java 25's jdk.xml.maxElementDepth=100 (JAXP00010006)
        	Throwable t2 = ((javax.xml.transform.TransformerException)t).getCause();
        	if (t2 instanceof org.xml.sax.SAXParseException) {
        		return new Docx4JException(
	        			"issues at Line " + ((org.xml.sax.SAXParseException)t2).getLineNumber() 
	        			+ ", Col " + ((org.xml.sax.SAXParseException)t2).getColumnNumber()
	        			+ ": " + t2.getMessage(), t);
        	}
    		return new Docx4JException(
        			((javax.xml.transform.TransformerException)t).getLocationAsString(), t);
    	}
    	log.error(xre.getMessage(), xre);
    	return new Docx4JException(xre.getMessage(), xre);
    }

    /**
     * 
     * Convert the well formed XHTML contained in the string to a list of WML objects.
     * 
     * @param content
     * @param baseUrl
     * @param wordMLPackage
     * @return
     */
    public List<Object> convert(String content,  String baseUrl) throws Docx4JException {
    	
    	/* Test for and if present remove BOM, which causes "SAXParseException: Content is not allowed in prolog"
    	 * See further:
    	 *     http://stackoverflow.com/questions/4897876/reading-utf-8-bom-marker
    	 *     http://www.unicode.org/faq/utf_bom.html#BOM
    	 */
    	
    	int firstChar = content.codePointAt(0);
    	if (firstChar==0xFEFF) {
    		log.info("Removing BOM..");
    		content = content.substring(1);
    	}
    	
        renderer = getRenderer(); // before the parse: XMLResource.load wants its SharedContext on the thread
        
        InputSource is = new InputSource(new BufferedReader(new StringReader(content)));
        
        Document dom;
        try {
        	dom = XMLResource.load(is).getDocument();
        } catch  ( com.openhtmltopdf.util.XRRuntimeException xre) {
        	discardRenderer();
        	throw notWellFormed(xre);
        }
        
        renderer.setDocument(dom, baseUrl);
        return layoutAndTraverse();
    }

    /**
     * Lay the document out, then walk the resulting box tree, converting it to
     * WML.  Common to the convert methods, each of which has set a document on
     * the renderer.
     *
     * <br>The renderer is discarded once we're done with it, since it is good
     * for a single run only, and it holds a PDDocument (which the font resolver
     * requires) which would otherwise be retained for the life of this importer.
     *
     * @return the content converted so far
     */
    private List<Object> layoutAndTraverse() throws Docx4JException {

        displayNoneHelper = new DisplayNoneHelper(displayNoneAsHidden);
        linkRefused = false;
        int start = imports.getContent().size();
        try {
            displayNoneHelper.prepare(renderer); // before layout
            renderer.setTextWidth(textWidthInDots()); // the docx's text, not openhtmltopdf's A4 (CR-009)
            renderer.layout();

            traverse(renderer.getRootBox(), null);

            listHelper.refreshNumberingDefinitions();
            displayNoneHelper.apply(imports.getContent().subList(start, imports.getContent().size()));

        } finally {
            displayNoneHelper.restore();
            renderer.close();
            // so that a subsequent convert doesn't reuse the closed renderer
            renderer = null;
        }

        return imports.getContent();
    }

    public Map<String, PropertyValue> getCascadedProperties(CalculatedStyle cs) {
    	return getCascadedProperties(cs, null);
    }

    /**
     * @param box the box whose style cs is, for a % margin or padding, which is of its containing
     * block's width (CR-011); if null, such a property is left out
     */
    Map<String, PropertyValue> getCascadedProperties(CalculatedStyle cs, Box box) {
    	
    	// Similar to renderer.getLayoutContext().getSharedContext().getCss().getCascadedPropertiesMap(e)?
    	
    	// or use getStyle().valueByName directly; see TableHelper for example

    	
    	Map<String, PropertyValue> cssMap = new HashMap<String, PropertyValue>();
    	
    	
    	FSDerivedValue[] derivedValues = cs.getderivedValuesById();
        for (int i = 0; i < derivedValues.length; i++) {
        	        	
            CSSName name = CSSName.getByID(i);
            
            if (name.toString().startsWith("-fs")) continue;
            
            if (cssWhiteList!=null) {
            	if (cssWhiteList.contains(name.toString())) {
//            		log.debug("Whitelist: contains " + name.toString() );
            	} else {
            		continue; // ignore it
            	}
            }
                        
            FSDerivedValue val = cs.valueByName(name); // walks parents as necessary to get the value
            
        	// An IdentValue represents a string that you can assign to a CSS property,
        	// where the string is one of several enumerated values. 
        	// font-size could be a IdentValue (eg medium) or a LengthValue (eg 12px) 
            
            if (val == null) {
            	
            	log.debug("Skipping " +  name.toString() + " .. (null value)" );            	
            	
            } else {
            	
        		//System.out.println(val.getClass().getName() + ": " + name + " = " + val.asString());
            	if (log.isDebugEnabled()) {
            		log.debug(val.getClass().getName() + ": " + name + " = " + val.asString());
            	}
            	
            	if (val instanceof IdentValue) {

		        	// Workaround for docx4j < 8.3, which doesn't handle start|end
		        	if (name.toString().equals("text-align")
		        			&& (val.asString().equals("start")
		        					|| val.asString().equals("end"))) {
		        		
						PropertyValue val2; 
		        		if (val.asString().equals("start")) {
		        			// Not bidi aware; assume ltr
		        			val2 = new PropertyValue(CSSPrimitiveValue.CSS_IDENT, "left", "left"); 
		        		} else {
		        			val2 = new PropertyValue(CSSPrimitiveValue.CSS_IDENT, "right", "right"); 		        			
		        		}
			        	cssMap.put(name.toString(), val2 );
		        		
		        	} else {
            		
						PropertyValue val2 = new PropertyValue( (IdentValue)val ); 
		//				PropertyValue val2 = new PropertyValue(CSSPrimitiveValue.CSS_IDENT, val.asString(), val.asString()); 
			        	cssMap.put(name.toString(), val2 );
		        	}
	        	
	            } else if (val instanceof ColorValue) {
	            	
	            	// none where fully transparent, else opaque (CR-006): Word's colours have no alpha
	            	FSColor color = CssColorForWord.opaque(((ColorValue)val).asColor());
	            	if (color!=null) {
	            		cssMap.put(name.toString(), new PropertyValue(color) );
	            	}

	
	            } else if (val instanceof LengthValue) {

	    			PropertyValue val2 = lengthForDocx4j(name, (LengthValue)val, cs, box); 
	            	if (val2!=null) cssMap.put(name.toString(), val2 );
	            	
	            } else if (val instanceof NumberValue) {
	            	
	    			PropertyValue val2 = new PropertyValue(((NumberValue)val).getCssSacUnitType() , val.asFloat(), val.asString()); 
	            	cssMap.put(name.toString(), val2 );
	
	            } else if (val instanceof StringValue) {
	            	
	    			PropertyValue val2 = new PropertyValue(((StringValue)val).getCssSacUnitType() , val.asString(), val.asString()); 
	            	cssMap.put(name.toString(), val2 );
	
	            } else if (val instanceof ListValue) {
	            	
	    			PropertyValue val2 = new PropertyValue( ((ListValue)val).getValues() ); 
	            	cssMap.put(name.toString(), val2 );
	
	            } else if (val instanceof CountersValue) {
	            	
	            	boolean unused = false;
	    			PropertyValue val2 = new PropertyValue( ((CountersValue)val).getValues(), unused ); 
	            	cssMap.put(name.toString(), val2 );
	
	            } else if (val instanceof FunctionValue) {
	            	
	    			PropertyValue val2 = new PropertyValue( ((FunctionValue)val).getFunction() ); 
	            	cssMap.put(name.toString(), val2 );
	            	
	            }  else 
	            	if (val instanceof DerivedValue) {   
	            		
	            	// We should've handled all known types of abstract class DerivedValue above!
	            	log.warn("TODO handle DerivedValue type " +  val.getClass().getName() 
	            			+ " with name  " + name + " = " + val.asString());
	    			PropertyValue val2 = new PropertyValue( ((DerivedValue)val).getCssSacUnitType() , val.asString(), val.asString()); 
	            	cssMap.put(name.toString(), val2 );
            	
	            } else  {
	            	
	            	log.warn("TODO Skipping " +  name.toString() + " .. " + val.getClass().getName() );
	            }
            }
        }

        legacyPageBreaks(cs, cssMap);

        return cssMap;

    }

    /** Each break-* longhand, and the page-break-* name docx4j and this importer read it by. */
    private static final String[][] LEGACY_PAGE_BREAKS = {
    		{"break-before", "page-break-before"},
    		{"break-after", "page-break-after"},
    		{"break-inside", "page-break-inside"}};

    /**
     * From openhtmltopdf 1.1.107, page-break-before, -after and -inside are legacy shorthands for
     * break-before, -after and -inside, as in CSS Fragmentation Level 3, so a CalculatedStyle has
     * only the break-* longhands, and page-break-before: always is break-before: page (#120).
     * docx4j's PropertyFactory and this importer read the page-break-* names, so each goes there,
     * in CSS 2's values.  Before 1.1.107, the page-break-* properties are there already.
     */
    private static void legacyPageBreaks(CalculatedStyle cs, Map<String, PropertyValue> cssMap) {
    	for (String[] names : LEGACY_PAGE_BREAKS) {
    		if (cssMap.containsKey(names[1])) continue; // openhtmltopdf before 1.1.107
    		if (cssWhiteList!=null
    				&& !cssWhiteList.contains(names[1]) && !cssWhiteList.contains(names[0])) continue;
    		CSSName longhand = CSSName.getByPropertyName(names[0]); // no break-inside before 1.1.107
    		if (longhand==null) continue;
    		FSDerivedValue val = cs.valueByName(longhand);
    		if (!(val instanceof IdentValue)) continue;
    		String ident = val.asString();
    		if ("page".equals(ident)) {
    			cssMap.put(names[1], new PropertyValue(IdentValue.ALWAYS));
    		} else if ("avoid-page".equals(ident)) {
    			cssMap.put(names[1], new PropertyValue(IdentValue.AVOID));
    		} else if (!"column".equals(ident) && !"avoid-column".equals(ident)) {
    			cssMap.put(names[1], new PropertyValue((IdentValue)val)); // auto, avoid, always, left, right
    		}
    	}
    }
    

    /**
     * A length as docx4j's properties take it.  The lengths openhtmltopdf 1.2 reads and docx4j
     * doesn't, calc(), min(), max() and clamp(), and ch, vw, vh, vmin and vmax, are resolved to
     * points (CssLengths, CR-010), as is a % margin or padding (CR-011); any other is handed on as
     * it is.
     * 
     * @param box the box whose style it is, for a % margin or padding, which is of its containing
     * block's width; may be null
     * @return null where such a length can't be resolved, so the property is left out
     */
    PropertyValue lengthForDocx4j(CSSName name, LengthValue val, CalculatedStyle style, Box box) {
    	short type = val.getLengthPrimitiveType();
    	if (CssLengths.isOne(type)) {
    		return CssLengths.resolve(name, val, style, this, 
    				CssLengths.isOfContainingBlock(name) ? containingBlockWidth(box) : Float.NaN);
    	}
    	if (type==CSSPrimitiveValue.CSS_PERCENTAGE && CssLengths.isOfContainingBlock(name)) {
    		// here, not in CssLengths.resolve, which needs openhtmltopdf 1.2
    		float pt = val.asFloat() / 100 * containingBlockWidth(box);
    		return Float.isNaN(pt) ? null : new PropertyValue(CSSPrimitiveValue.CSS_PT, pt, pt + "pt");
    	}
    	return new PropertyValue(type, val.asFloat(), val.asString());
    }

    /**
     * @return the width of the box's containing block, in points, as openhtmltopdf laid it out; 
     * NaN if it isn't known
     */
    private float containingBlockWidth(Box box) {
    	if (box==null || box.getContainingBlock()==null) return Float.NaN;
    	try {
    		return layoutDotsToTwip(box.getContainingBlockWidth()) / 20;
    	} catch (CyclicStylesException e) {
    		log.debug("containing block's width: {}", e.toString());
    		return Float.NaN;
    	}
    }

    public static short getLengthPrimitiveType(FSDerivedValue val) {
    	
    	if (val instanceof LengthValue) {
    		return ((LengthValue) val).getLengthPrimitiveType();
    	} else {
    		throw new RuntimeException("Unexpected type " + val.getClass().getName());
    	}
    }
    
    /**
     * The Block level elements that our content may go into, ie
     * Body, Table, Tr, Td.
     * 
     *  P and P.Hyperlink are NOT added to contentContextStack.
     */
    private LinkedList<ContentAccessor> contentContextStack = new LinkedList<ContentAccessor>();
    
	protected LinkedList<ContentAccessor> getContentContextStack() {
		return contentContextStack;
	}
    
    private void pushBlockStack(ContentAccessor ca) {
    	
    	//log.debug("pushed " + ca.getClass().getSimpleName());
    	
    	contentContextStack.push(ca);
    	attachmentPointP = null;
    }
    private ContentAccessor popBlockStack() {
    	
    	//log.debug("popping " + contentContextStack.peek().getClass().getSimpleName());
    	
    	attachmentPointP = null;
    	return contentContextStack.pop();
    }
    

    
    // Our runs may go into a P, or a hyperlink.
    // Currently the approach to tracking this is simple.
    // The content goes into a P, unless the hyperlink object is non-null.
    // And we clear the P object whenever we transition in/out of a tc,
    // or away from body level.
    
    P attachmentPointP = null;
    P.Hyperlink attachmentPointH = null;
    private P getCurrentParagraph(boolean create) {
    	
    	if (attachmentPointP !=null) {
    		if (create) displayNoneHelper.paragraph(attachmentPointP); // a block may take over its parent's paragraph
    		return attachmentPointP;  
    	}
    	if (create) {
//    		log.debug("defining new p", new Throwable());
			P newP = Context.getWmlObjectFactory().createP();
			attachmentPointP = newP;
			this.contentContextStack.peek().getContent().add(newP);
			displayNoneHelper.paragraph(newP);
            return newP;
    	} else {
    		return null;
    	}
    }
    
    private ContentAccessor getListForRun() {
    	
    	if (attachmentPointH!=null) return attachmentPointH;
    	return getCurrentParagraph(true);
    }

    /**
     * Word reads a table followed at once by another, with at most bookmarks between them,
     * as one table, unless their style, float, direction or layout differ.  So before a
     * table which would follow a table, write what Word's own HTML import writes there: an
     * empty paragraph whose mark is hidden (w:vanish).  The tables stay two, and no empty
     * line shows.  Bookmarks the new table starts stay next to it.
     */
    private void separateFromPreviousTable(ContentAccessor contentContext) {

    	List<Object> content = contentContext.getContent();
    	int at = content.size();
    	while (at>0 && XmlUtils.unwrap(content.get(at-1)) instanceof CTBookmark) at--; // starts, for the new table
    	int i = at;
    	while (i>0 && XmlUtils.unwrap(content.get(i-1)) instanceof CTMarkupRange) i--; // ends, for the previous one
    	if (i==0 || !(XmlUtils.unwrap(content.get(i-1)) instanceof Tbl)) return;

    	ParaRPr markRPr = Context.getWmlObjectFactory().createParaRPr();
    	markRPr.setVanish(new BooleanDefaultTrue());
    	PPr pPr = Context.getWmlObjectFactory().createPPr();
    	pPr.setRPr(markRPr);
    	P p = Context.getWmlObjectFactory().createP();
    	p.setPPr(pPr);
    	content.add(at, p);
    	displayNoneHelper.created(p); // hidden content with the table after it, if that is hidden
    }
    


    
    private void traverse(Box box, TableProperties tableProperties) throws Docx4JException {
    	setDefaultFontSize();
    	traverse( box, null,  tableProperties);
    	unsetDefaultFontSize();
    }    
    
    private void traverse(Box box,  Box parent, TableProperties tableProperties) throws Docx4JException {
    	
        log.debug(box.getClass().getName() );
        if (box instanceof BlockBox) {
        	        	
        	displayNoneHelper.enter((BlockBox)box);
        	try {
        		traverseBlockBox( box,   parent,  tableProperties);
        	} finally {
        		displayNoneHelper.leave();
        	}
            
        } else if (box instanceof AnonymousBlockBox) {
            log.debug("AnonymousBlockBox");            
        } else {
        	log.warn(box.getClass().getName());
        }
            
    }
    
    private void traverseBlockBox(Box box,  Box parent, TableProperties tableProperties) throws Docx4JException {

    	boolean mustPop = false;
        BlockBox blockBox = ((BlockBox)box);
    	
        Element e = box.getElement(); 
        if (e==null) {
        	// Shouldn't happen
            log.debug("<NULL>");
        } else {            
//            log.debug("BB"  + "<" + e.getNodeName() + " " + box.getStyle().toStringMine() );
            log.debug(box.getStyle().getStringProperty(CSSName.DISPLAY) );
//                log.debug(box.getElement().getAttribute("class"));            	
        }
        
        // bookmark start?
        CTMarkupRange markupRangeForID = null;
        if (box instanceof com.openhtmltopdf.newtable.TableSectionBox
        		|| blockBox.isFromCaptionedTable()) {
        	// ignore, since <table id = ..
        	// generates TableBox<table and TableSectionBox<table
        	// (and, for a table with a caption, the wrapper below)
        	// but we only want a single bookmark
        } else if(box instanceof com.openhtmltopdf.newtable.TableBox) {

        	// null P, so it bookmark is a P sibling
        	markupRangeForID = bookmarkHelper.anchorToBookmark(e, bookmarkNamePrefix, 
            		null, this.contentContextStack.peek());
        	
        } else {
        	
        	markupRangeForID = bookmarkHelper.anchorToBookmark(e, bookmarkNamePrefix, 
        		getCurrentParagraph(false), this.contentContextStack.peek());
        }
        
        if (markupRangeForID!=null) {
            log.debug("Added bookmark for "+ box.getClass().getName()  + "<" + e.getNodeName() );//+ " " + box.getStyle().toStringMine() );
        }
        
        // Don't add a new paragraph if this BlockBox is display: inline
        if (e!=null) {
            
        	//Map cssMap = styleReference.getCascadedPropertiesMap(e);
            Map<String, PropertyValue> cssMap = getCascadedProperties(box.getStyle(), box);
			List<String> tableElements = Arrays.asList("table","table-row","table-cell");
			String display = box.getStyle().getStringProperty(CSSName.DISPLAY);
        	
        	/* Sometimes, when it is display: inline, the following is not set:
            	CSSValue cssValue = (CSSValue)cssMap.get("display");
            	if (cssValue !=null) {
            		log.debug(cssValue.getCssText() );
            	}
            */
        	// So do it this way ...
            if (blockBox.isFromCaptionedTable()) {
            	// openhtmltopdf (BoxBuilder.reorderTableContent) wraps a table which has a
            	// <caption> in an anonymous block box carrying the table element: its children
            	// are the top caption(s), the TableBox, then the bottom caption(s).
            	// Emit nothing for the wrapper: its children yield the caption paragraph(s)
            	// and the w:tbl as siblings, in caption-side order.
            	log.debug("captioned table wrapper");
            } else if (e.getNodeName().equals("div") &&
				!tableElements.contains(display)) {
            	
            	if (divHandler!=null) {
            		ContentAccessor ca = divHandler.enter(blockBox, this.contentContextStack.peek());
            		if (ca!=null) {
            			pushBlockStack(ca);
            			mustPop = true;
            		}
            	}
            	
            	/* consider:
            	 * 
            	 *     <li><div>ListItem2</div></li>
            	 * 
            	 * That div has eg list-style-type: decimal; but display: block; 
            	 * and won't have written the number yet, so handle this
            	 * 
            	 */
            	if (/* its a block (the inline case is ok; list-item is TBD) */
            			box.getStyle().getStringProperty(CSSName.DISPLAY).equals("block")
            			
            		/* and we have an inherited definition */
            			&& this.getCurrentParagraph(false)!=null
            			&& this.getCurrentParagraph(false).getPPr()!=null 
            			&& this.getCurrentParagraph(false).getPPr().getNumPr()!=null 
            			) {
            		NumPr numPr = this.getCurrentParagraph(false).getPPr().getNumPr();
                	this.getCurrentParagraph(true).setPPr(this.getPPr(blockBox, cssMap));
                	this.getCurrentParagraph(false).getPPr().setNumPr(numPr);
                	/* actually, we should be using the definition found here, 
                	 * since it could be intended to override! 
                	 * 
                	 * But currently we only write a list definition at line ~1100 where isListItem.
                	 * so for now we don't support overriding the list definition
                	 * */ 
            	} else {
            		// usual case
                	this.getCurrentParagraph(true).setPPr(this.getPPr(blockBox, cssMap));
            		
            	}
            	
            } else if (box.getStyle().getStringProperty(CSSName.DISPLAY).equals("inline") ) {
        		
//                	// Don't add a paragraph for this, unless ..
//                	if (currentP==null) {
//                		currentP = Context.getWmlObjectFactory().createP();
//    		            contentContext.getContent().add(currentP);
//    		            paraStillEmpty = true;
//                	}            		
        	} else if (e.getNodeName().equals("ol")
        			|| e.getNodeName().equals("ul") ) {
        		
        		log.info("entering list");
        		listHelper.pushListStack(blockBox);
        		
            	
        	} else if (box instanceof com.openhtmltopdf.newtable.TableSectionBox) {
            	// nb, both TableBox and TableSectionBox 
            	// have node name 'table' (or can have),
        		// so this else clause is before the TableBox one,
        		// to avoid a class cast exception
        		
        		// eg <tbody color: #000000; background-color: transparent; background-image: none; background-repeat: repeat; background-attachment: scroll; background-position: [0%, 0%]; background-size: [auto, auto]; border-collapse: collapse; -fs-border-spacing-horizontal: 0; -fs-border-spacing-vertical: 0; -fs-font-metric-src: none; -fs-keep-with-inline: auto; -fs-page-width: auto; -fs-page-height: auto; -fs-page-sequence: auto; -fs-pdf-font-embed: auto; -fs-pdf-font-encoding: Cp1252; -fs-page-orientation: auto; -fs-table-paginate: auto; -fs-text-decoration-extent: line; bottom: auto; caption-side: top; clear: none; ; content: normal; counter-increment: none; counter-reset: none; cursor: auto; ; display: table-row-group; empty-cells: show; float: none; font-style: normal; font-variant: normal; font-weight: normal; font-size: medium; line-height: normal; font-family: serif; -fs-table-cell-colspan: 1; -fs-table-cell-rowspan: 1; height: auto; left: auto; letter-spacing: normal; list-style-type: disc; list-style-position: outside; list-style-image: none; max-height: none; max-width: none; min-height: 0; min-width: 0; orphans: 2; ; ; ; overflow: visible; page: auto; page-break-after: auto; page-break-before: auto; page-break-inside: auto; position: static; ; right: auto; src: none; table-layout: auto; text-align: left; text-decoration: none; text-indent: 0; text-transform: none; top: auto; ; vertical-align: middle; visibility: visible; white-space: normal; word-wrap: normal; widows: 2; width: auto; word-spacing: normal; z-index: auto; border-top-color: #000000; border-right-color: #000000; border-bottom-color: #000000; border-left-color: #000000; border-top-style: none; border-right-style: none; border-bottom-style: none; border-left-style: none; border-top-width: 2px; border-right-width: 2px; border-bottom-width: 2px; border-left-width: 2px; margin-top: 0; margin-right: 0; margin-bottom: 0; margin-left: 0; padding-top: 0; padding-right: 0; padding-bottom: 0; padding-left: 0; 
        		log.debug(".. processing <tbody");
        		
        		// Do nothing here for now .. the switch statement below traverses children
        		
        		// TODO: give effect to this CSS

        	} else if (box instanceof com.openhtmltopdf.newtable.TableBox)  {
            	
        		log.debug(".. processing table");  // what happened to <colgroup><col style="width: 2.47in;" /><col style="width: 2.47in;" /> 
        		
        		/*
        		 * A table with a <caption> reaches here as a child of an anonymous
        		 * BlockBox carrying the same table element (isFromCaptionedTable),
        		 * whose other children are the caption(s); that wrapper is handled
        		 * above as transparent, so the caption is a paragraph beside this w:tbl.
        		 * (Older notes: https://github.com/plutext/flyingsaucer/issues/1)
        		 */

        		// eg <table color: #000000; background-color: transparent; background-image: none; background-repeat: repeat; background-attachment: scroll; background-position: [0%, 0%]; background-size: [auto, auto]; 
        		//           border-collapse: collapse; -fs-border-spacing-horizontal: 2px; -fs-border-spacing-vertical: 2px; -fs-font-metric-src: none; -fs-keep-with-inline: auto; -fs-page-width: auto; -fs-page-height: auto; -fs-page-sequence: auto; -fs-pdf-font-embed: auto; -fs-pdf-font-encoding: Cp1252; -fs-page-orientation: auto; -fs-table-paginate: auto; -fs-text-decoration-extent: line; bottom: auto; caption-side: top; clear: none; ; content: normal; counter-increment: none; counter-reset: none; cursor: auto; ; display: table; empty-cells: show; float: none; font-style: normal; font-variant: normal; font-weight: normal; font-size: medium; line-height: normal; font-family: serif; -fs-table-cell-colspan: 1; -fs-table-cell-rowspan: 1; height: auto; left: auto; letter-spacing: normal; list-style-type: disc; list-style-position: outside; list-style-image: none; max-height: none; max-width: none; min-height: 0; min-width: 0; orphans: 2; ; ; ; overflow: visible; page: auto; page-break-after: auto; page-break-before: auto; page-break-inside: auto; position: relative; ; right: auto; src: none; 
        		//           table-layout: fixed; text-align: left; text-decoration: none; text-indent: 0; text-transform: none; top: auto; ; vertical-align: baseline; visibility: visible; white-space: normal; word-wrap: normal; widows: 2; width: auto; word-spacing: normal; z-index: auto; border-top-color: #000000; border-right-color: #000000; border-bottom-color: #000000; border-left-color: #000000; border-top-style: solid; border-right-style: solid; border-bottom-style: solid; border-left-style: solid; border-top-width: 1px; border-right-width: 1px; border-bottom-width: 1px; border-left-width: 1px; margin-top: 0; margin-right: 0; margin-bottom: 0; margin-left: 0in; padding-top: 0; padding-right: 0; padding-bottom: 0; padding-left: 0;
        		
//            		if (this.contentContextStack.peek() instanceof Tr) {
//            			popStack();
//            		}
//            		if (this.contentContextStack.peek() instanceof Tbl) {
//            			popStack();
//            		}
        		
        		ContentAccessor contentContext = this.contentContextStack.peek();
        		tableHelper.nestedTableHierarchyFix(contentContext,parent);
        		
        		// If we added a p for a div, but its empty, then remove it 
        		P currentP = getCurrentParagraph(false);
        		if (currentP!=null
        				&& currentP.getContent().size()==0) {
        			// remove it
        			contentContext.getContent().remove(currentP);
        		}
        		separateFromPreviousTable(contentContext);
        		
        		Tbl tbl = Context.getWmlObjectFactory().createTbl();
        		contentContext.getContent().add(tbl);
        		displayNoneHelper.created(tbl);
	            pushBlockStack(tbl);
	            mustPop = true;
	            
	            TableBox tableBox = (com.openhtmltopdf.newtable.TableBox)box;
	            
	    		tableProperties = new TableProperties();
	    		tableProperties.setTableBox(tableBox);
	    		tableProperties.setColumnPos(tableHelper.columnPositions(tableBox)); // a set width keeps its margins (#119)

//		    		log.debug("parent " + parent.getClass().getSimpleName());
//		    		log.debug("parent " + parent.getElement().getNodeName());
	    		
	    		/*
	    		boolean isNested = (parent instanceof TableBox
	    				|| (parent!=null
	    					&& parent.getElement()!=null
	    					&& ( parent.getElement().getNodeName().equals("table")
	    						 || parent.getElement().getNodeName().equals("td"))));
	    		// 2017 08 30, could look at block stack instead?
	    		*/
	    		
//		    		log.debug("is nested? " + isNested);
	            
	    		tableHelper.setupTblPr( tableBox,  tbl,  tableProperties);
	    		tableHelper.setupTblGrid( tableBox,  tbl,  tableProperties);
	            
            	
        	} else if (e.getNodeName().equals("table") ) {
        		// but not instanceof com.openhtmltopdf.newtable.TableBox
        		// .. this does happen.  See test/resources/block-level-lots.xhtml
        		
        		// TODO: look at whether we can style the table in this case

        		log.warn("Encountered non-TableBox table: " + box.getClass().getName() );

//            		if (this.contentContextStack.peek() instanceof Tr) {
//            			popStack();
//            		}
//            		if (this.contentContextStack.peek() instanceof Tbl) {
//            			popStack();
//            		}
        		
        		ContentAccessor contentContext = this.contentContextStack.peek();
        		tableHelper.nestedTableHierarchyFix(contentContext,parent);
        		
        		// If we added a p for a div, but its empty, then remove it 
        		P currentP = getCurrentParagraph(false);
        		if (currentP!=null
        				&& currentP.getContent().size()==0) {
        			// remove it
        			contentContext.getContent().remove(currentP);
        		}            		
        		separateFromPreviousTable(contentContext);
        		
        		Tbl tbl = Context.getWmlObjectFactory().createTbl();
        		contentContext.getContent().add(tbl);
        		displayNoneHelper.created(tbl);
	            pushBlockStack(tbl);
	            mustPop = true;
	            
        		
        	} else if (box instanceof com.openhtmltopdf.newtable.TableRowBox) {
        		
        		// eg <tr color: #000000; background-color: transparent; background-image: none; background-repeat: repeat; background-attachment: scroll; background-position: [0%, 0%]; background-size: [auto, auto]; border-collapse: collapse; -fs-border-spacing-horizontal: 0; -fs-border-spacing-vertical: 0; -fs-font-metric-src: none; -fs-keep-with-inline: auto; -fs-page-width: auto; -fs-page-height: auto; -fs-page-sequence: auto; -fs-pdf-font-embed: auto; -fs-pdf-font-encoding: Cp1252; -fs-page-orientation: auto; -fs-table-paginate: auto; -fs-text-decoration-extent: line; bottom: auto; caption-side: top; clear: none; ; content: normal; counter-increment: none; counter-reset: none; cursor: auto; ; display: table-row; empty-cells: show; float: none; font-style: normal; font-variant: normal; font-weight: normal; font-size: medium; line-height: normal; font-family: serif; -fs-table-cell-colspan: 1; -fs-table-cell-rowspan: 1; height: auto; left: auto; letter-spacing: normal; list-style-type: disc; list-style-position: outside; list-style-image: none; max-height: none; max-width: none; min-height: 0; min-width: 0; orphans: 2; ; ; ; overflow: visible; page: auto; page-break-after: auto; page-break-before: auto; page-break-inside: auto; position: static; ; right: auto; src: none; table-layout: auto; text-align: left; text-decoration: none; text-indent: 0; text-transform: none; top: auto; ; vertical-align: top; visibility: visible; white-space: normal; word-wrap: normal; widows: 2; width: auto; word-spacing: normal; z-index: auto; border-top-color: #000000; border-right-color: #000000; border-bottom-color: #000000; border-left-color: #000000; border-top-style: none; border-right-style: none; border-bottom-style: none; border-left-style: none; border-top-width: 2px; border-right-width: 2px; border-bottom-width: 2px; border-left-width: 2px; margin-top: 0; margin-right: 0; margin-bottom: 0; margin-left: 0; padding-top: 0; padding-right: 0; padding-bottom: 0; padding-left: 0;
        		
        		// TODO support vertical-align
        		
        		log.debug(".. processing <tr");            		

//            		if (this.contentContextStack.peek() instanceof Tr) {
//            			this.contentContextStack.pop();
//            		} 
        		
        		Tr tr = Context.getWmlObjectFactory().createTr();
        		this.contentContextStack.peek().getContent().add(tr);
        		displayNoneHelper.row(tr, e);
	            pushBlockStack(tr);
	            mustPop = true;
	            	            
	            boolean isTblHeader = false;
	            if (ImportXHTMLProperties.getProperty("docx4j-ImportXHTML.Tables.th.to.tblHeader", false)) { // default is false to preserve existing behaviour
		            // do we need to specify tblHeader?
		            // Word sets this property at the row level, whereas in XHTML, it is at the cell level
		            // So here we do that if *any* child is a th
		            if (blockBox.getChildrenContentType().equals(ContentType.BLOCK)) {
		            	boolean isFirst = true;
		                for (Object o : ((BlockBox)box).getChildren() ) {
		                	// System.out.println(((Box)o).getElement().getNodeName());
		                	
		                	// ignore the first cell, since this could be the left most column being a heading
		                	// (which the docx format doesn't accommodate via tblHeader 
		                	if (isFirst) {
		                		isFirst = false;
		                		continue;
		                	}
		                	
		                    if (((Box)o).getElement().getNodeName().equals("th")) {
		                    	isTblHeader = true;
		                    	break;
		                    }
		                }
		            } else {
		            	log.warn("Unexpected ChildrenContentType " + blockBox.getChildrenContentType()) ;
		            }
	            }
	            
	            tableHelper.setupTrPr((com.openhtmltopdf.newtable.TableRowBox)box, tr, isTblHeader); 
        		
        	} else if (box instanceof com.openhtmltopdf.newtable.TableCellBox) {
        		            		
        		log.debug(".. processing <td");            		
        		// eg <td color: #000000; background-color: transparent; background-image: none; background-repeat: repeat; background-attachment: scroll; background-position: [0%, 0%]; background-size: [auto, auto]; border-collapse: collapse; -fs-border-spacing-horizontal: 0; -fs-border-spacing-vertical: 0; -fs-font-metric-src: none; -fs-keep-with-inline: auto; -fs-page-width: auto; -fs-page-height: auto; -fs-page-sequence: auto; -fs-pdf-font-embed: auto; -fs-pdf-font-encoding: Cp1252; -fs-page-orientation: auto; -fs-table-paginate: auto; -fs-text-decoration-extent: line; bottom: auto; caption-side: top; clear: none; ; content: normal; counter-increment: none; counter-reset: none; cursor: auto; ; display: table-row; empty-cells: show; float: none; font-style: normal; font-variant: normal; font-weight: normal; font-size: medium; line-height: normal; font-family: serif; -fs-table-cell-colspan: 1; -fs-table-cell-rowspan: 1; height: auto; left: auto; letter-spacing: normal; list-style-type: disc; list-style-position: outside; list-style-image: none; max-height: none; max-width: none; min-height: 0; min-width: 0; orphans: 2; ; ; ; overflow: visible; page: auto; page-break-after: auto; page-break-before: auto; page-break-inside: auto; position: static; ; right: auto; src: none; table-layout: auto; text-align: left; text-decoration: none; text-indent: 0; text-transform: none; top: auto; ; vertical-align: top; visibility: visible; white-space: normal; word-wrap: normal; widows: 2; width: auto; word-spacing: normal; z-index: auto; border-top-color: #000000; border-right-color: #000000; border-bottom-color: #000000; border-left-color: #000000; border-top-style: none; border-right-style: none; border-bottom-style: none; border-left-style: none; border-top-width: 2px; border-right-width: 2px; border-bottom-width: 2px; border-left-width: 2px; margin-top: 0; margin-right: 0; margin-bottom: 0; margin-left: 0; padding-top: 0; padding-right: 0; padding-bottom: 0; padding-left: 0;

        		ContentAccessor trContext = contentContextStack.peek();

        		com.openhtmltopdf.newtable.TableCellBox tcb = (com.openhtmltopdf.newtable.TableCellBox)box;
	            
        		// rowspan support: vertically merged cells are
        		// represented as a top cell containing the actual content with a vMerge tag with "restart" attribute 
        		// and a series of dummy cells having a vMerge tag with no (or "continue") attribute.            		
        		            		
        		// if current cell is the first real cell in the row, but is not in the leftmost position, then
        		// search for vertically spanned cells to the left and insert dummy cells before current
        		if (tcb.getParent().getChild(0) == tcb && tcb.getCol() > 0) {
        			tableHelper.insertDummyVMergedCells(contentContextStack.peek(), tcb, true);
        		}
        		
				Tc tc = Context.getWmlObjectFactory().createTc();
        		contentContextStack.peek().getContent().add(tc);
        		pushBlockStack(tc);//.getContent();
	            mustPop = true;

        		
	            tableHelper.setupTcPr(tcb, tc, tableProperties);
        		
				// search for vertically spanned cells to the right from current, and insert dummy cells after it
	            tableHelper.insertDummyVMergedCells(trContext, tcb, false);

        	} else if (isListItem(blockBox.getElement())
        			/*  <li class="ListParagraph Normal DocDefaults " style="display: list-item;text-align: justify;"><span style="">Level 1</span></li>

        			 *   <li>
				            <p>Item 2</p>
				            DON"T TRIGGER THIS LINE
				        </li>
        			 */
        			&& listHelper.getDepth()>0
        			&& !(blockBox instanceof com.openhtmltopdf.render.AnonymousBlockBox)) {

	            // Paragraph level styling
            	//P currentP = this.getCurrentParagraph(true);
            	
        		listHelper.peekListItemStateStack().init();
            	
                PPr pPr =  Context.getWmlObjectFactory().createPPr();
                this.getCurrentParagraph(true).setPPr(pPr);
            	
                if (paragraphFormatting.equals(FormattingOption.IGNORE_CLASS)) {
                	
            		listHelper.addNumbering(this.getCurrentParagraph(true), blockBox.getElement(), cssMap);	                	
            		addParagraphProperties(pPr, blockBox, cssMap );
	                        		
                } else {
                	// CLASS_TO_STYLE_ONLY or CLASS_PLUS_OTHER
	            	if (listHelper.peekListStack().getElement()!=null
	            			&& listHelper.peekListStack().getElement().getAttribute("class")!=null) {
	            		// NB Currently, you need to put this @class on the ol|ul at each level of nesting,
	            		// if you want to use the list style.
	            		// If you only put it on some levels, well, new list(s) will be created for the others,
	            		// with imperfect results...
	            		
	            		String cssClass = listHelper.peekListStack().getElement().getAttribute("class").trim();
	            		log.debug(cssClass);
	            		if (cssClass.equals("")) {
	            			// What to do? same thing as if no @class specified
	            			if (paragraphFormatting.equals(FormattingOption.CLASS_PLUS_OTHER)) {
	    	            		listHelper.addNumbering(this.getCurrentParagraph(true), blockBox.getElement(), cssMap);
	            				addParagraphProperties(pPr, blockBox, cssMap );
	            			}
	            			// else its CLASS_TO_STYLE_ONLY,
	            			// but since we have no @class, do nothing
	            			
	            		} else {
	            			// Usual case...
	            			
		            		// Our XHTML export gives a space separated list of class names,
		            		// reflecting the style hierarchy.  Here, we just want the first one.
		            		// TODO, replace this with a configurable stylenamehandler.
		            		int pos = cssClass.indexOf(" ");
		            		if (pos>-1) {
		            			cssClass = cssClass.substring(0,  pos);
		            		}
		            		
		            		// if the docx contains this stylename, set it
		            		Style s = this.stylesByID.get(cssClass);
		            		if (s==null) {
		            			log.debug("No docx style for @class='" + cssClass + "'");
		            			
		            			if (paragraphFormatting.equals(FormattingOption.CLASS_PLUS_OTHER)) {
		    	            		listHelper.addNumbering(this.getCurrentParagraph(true), blockBox.getElement(), cssMap);
		            				addParagraphProperties(pPr, blockBox, cssMap );
		            			}
		            			// else, can't number
		            			
		            		} else if (s.getType()!=null && s.getType().equals("numbering")) {
		            			log.debug("Using list style from @class='" + cssClass + "'");
		            			
		            			/* it should contain something like:
		            			 * 
		            			 *     <w:pPr>
									      <w:numPr>
									        <w:numId w:val="1"/>
									      </w:numPr>
									    </w:pPr>
		            			 *
		            			 * Use this... 
		            			 * 
		            			 * We don't actually set the numbering style on the 
		            			 * paragraph, because numbering styles aren't used that way
		            			 * in Word.
		            			 */
		            			BigInteger numId = s.getPPr().getNumPr().getNumId().getVal();
		            			listHelper.setNumbering(pPr, numId);  
		            				// TODO: @start is ignored in this case (it is handled in addNumbering) 
		            			
		            			// Note that we just use the numbering it points to;
		            			// we don't follow it to its abstract num (which is in fact
		            			// where the w:styleLink matching our @class should be found).
		            			
		            			// TODO: if this list is being used a second time, we should
		            			// restart numbering??  Is it restarted in the HTML?

			            		// OK, we've applied @class
		            			if (paragraphFormatting.equals(FormattingOption.CLASS_PLUS_OTHER)) {
		            				// now apply ad hoc formatting
		            				addParagraphProperties(pPr, blockBox, cssMap );
		            			}			            		
		            			
		            		} else {
		            			log.debug("For docx style for @class='" + cssClass + "', but its not a numbering style ");
		            			
		            			// For paragraph styles containing numbering,
		            			// use the same approach as above
		            			if (s.getPPr()!=null
		            					&& s.getPPr().getNumPr() !=null
		            					&& s.getPPr().getNumPr().getNumId() !=null
		            					&& s.getPPr().getNumPr().getNumId().getVal() !=null) {
		            						            				
			            			BigInteger numId = s.getPPr().getNumPr().getNumId().getVal();
			            			listHelper.setNumbering(pPr, numId);  
		            				
		            			} else {

			            			log.debug(".. and doesn't contain numPr  ");
		    	            		listHelper.addNumbering(this.getCurrentParagraph(true), blockBox.getElement(), cssMap);		            				
		            			}
		            			
		            			if (paragraphFormatting.equals(FormattingOption.CLASS_PLUS_OTHER)) {
		    	            		
		    	            		// SPECIAL CASE
		    	            		if (Docx4jProperties.getProperty("docx4j.model.datastorage.BindingTraverser.XHTML.Block.rStyle.Adopt", false)
				            				&& s.getType()!=null && s.getType().equals("paragraph")) { 	
		    	            			
		    	            			log.debug(".. using " + s.getStyleId() );
		    	            			
		    	            			PStyle pStyle = Context.getWmlObjectFactory().createPPrBasePStyle();
		    	            			pStyle.setVal(s.getStyleId());
		    	            			this.getCurrentParagraph(false).getPPr().setPStyle(pStyle);			    	            			
		    	            		}
		    	            		
		            				addParagraphProperties(pPr, blockBox, cssMap );
		            			}		            			
		            		}
		            		
	            		}
	            	} else {
	            		// No @class
            			if (paragraphFormatting.equals(FormattingOption.CLASS_PLUS_OTHER)) {
            				addParagraphProperties(pPr, blockBox, cssMap );
            			}
            			// else its CLASS_TO_STYLE_ONLY,
            			// but since we have no @class, do nothing
	            	}
	            	
            	} 
        		
        	} else if  (e.getNodeName().equals("img")) {
	            	addImage(blockBox);

        	} else if  (e.getNodeName().equals("hr")) {
            	
        		P hrP = getPforHR();
        		this.contentContextStack.peek().getContent().add(hrP);
        		displayNoneHelper.created(hrP);

        	} else if  (e.getNodeName().equals("math")) {
        		
        		// handle me
        		if (log.isDebugEnabled()) {
        			log.debug("Handling mathml \n\r" + XmlUtils.w3CDomNodeToString(e) );
        		}
				try {
	        		org.docx4j.math.CTOMath math;
	        		if (Docx4jProperties.getProperty("docx4j-ImportXHTML.mml2omml") != null) {
	        			// Back-compat: the user configured their own mml2omml XSLT.
	        			// Use constructor which takes Unmarshaller, rather than JAXBContext,
	        			// so we can set JaxbValidationEventHandler
	        			JAXBContext jc = Context.jc;
	        			Unmarshaller u = jc.createUnmarshaller();
	        			u.setEventHandler(new org.docx4j.jaxb.JaxbValidationEventHandler());
	        			jakarta.xml.bind.util.JAXBResult result = new jakarta.xml.bind.util.JAXBResult(u );
	        			XmlUtils.transform(new DOMSource(e), getMathXSLT(), null, result);
	        			math = (org.docx4j.math.CTOMath)XmlUtils.unwrap(result.getResult());
	        		} else {
	        			// Native MathML -> OMML: no XSLT, no Microsoft MML2OMML.XSL needed
	        			math = new org.docx4j.convert.in.xhtml.math.MathMLToOmml().convert(e);
	        		}

	        		org.docx4j.math.ObjectFactory mathObjectFactory = new org.docx4j.math.ObjectFactory();
	                // Create object for oMathPara (wrapped in JAXBElement) 
	                CTOMathPara omathpara = mathObjectFactory.createCTOMathPara(); 
	                JAXBElement<org.docx4j.math.CTOMathPara> omathparaWrapped = mathObjectFactory.createOMathPara(omathpara); 
	                
	                omathpara.getOMath().add(math);
	                
	                P wP = new P();
	                wP.getContent().add(omathparaWrapped);
	                
	        		// Attach it to the document
	        		this.contentContextStack.peek().getContent().add(wP); 
	        		displayNoneHelper.created(wP);
	        		
				} catch (Exception e1) {
					throw new Docx4JException("Error processing MathML", e1);
				}
        		
        		return;
        		
            } else {

            	log.debug("default handling for " + e.getNodeName());

            	// An li outside ol|ul is invalid XHTML, but well formed, so we
            	// accept it, as a browser would.  Warn, since we can't number it
            	// (Word numbering comes from the ol|ul), so the result won't look
            	// like the author intended.
            	if (isListItem(e)
            			&& !(blockBox instanceof com.openhtmltopdf.render.AnonymousBlockBox)) {
            		log.warn("Found <li> which isn't in an <ol> or <ul>; treating it as an ordinary block, "
            				+ "so it won't be bulleted or numbered.");
            	}

            	// Paragraph processing.  Generally, we'll create a new P.
            	// An exception to that is li/p[1], where we want to use 
            	// the p created for the li.
            	if (listHelper.getDepth()>0
            			&& !listHelper.peekListItemStateStack().haveMergedFirstP) {
            		// use existing attachmentPoint
            		log.debug("use existing attachmentPoint");
            		listHelper.peekListItemStateStack().haveMergedFirstP = true;
            	} else {
            		
            		log.debug("create new attachmentPoint");
	            	P currentP = this.getCurrentParagraph(true);
	                currentP.setPPr(this.getPPr(blockBox, cssMap));

	                if (log.isDebugEnabled()) {
	                	log.debug(XmlUtils.marshaltoString(currentP));
	                }
	                

	            	if (e.getNodeName().equals("figcaption")) {
	            		prepareCaption(e, currentP);
	            	}
            	}
                
            }
    	}
        
        // the recursive bit:
        
    	
        	log.debug("Processing children of " + box.getElement().getNodeName() );
            switch (blockBox.getChildrenContentType()) {
                case BLOCK:
                	log.debug(".. which are BlockBox.CONTENT_BLOCK");
                	addPageBreakBefore(blockBox);
                	List<Box> children = ((BlockBox)box).getChildren();
                	if (tableRowGroupsInSourceOrder
                			&& box instanceof com.openhtmltopdf.newtable.TableBox) {
                		children = TableHelper.rowGroupsInSourceOrder((com.openhtmltopdf.newtable.TableBox)box);
                	}
                    for (Object o : children ) {
                        log.debug("   processing child " + o.getClass().getName() );
                    	
                        traverse((Box)o,  box, tableProperties);                    
                        log.debug(".. processed child " + o.getClass().getName() );
                    }
                    addPageBreakAfter(blockBox);
                    break;
                case INLINE:
                	
                	log.debug(".. which are BlockBox.CONTENT_INLINE");	                	
                	
                    if ( ((BlockBox)box).getInlineContent()!=null) {
                    	
                        for (Object o : ((BlockBox)box).getInlineContent() ) {
//                            log.debug("        " + o.getClass().getName() ); 
                            if (o instanceof InlineBox ) {
//                                    && ((InlineBox)o).getElement()!=null // skip these (pseudo-elements?)
//                                    && ((InlineBox)o).isStartsHere()) {
                                
                            	displayNoneHelper.enter((InlineBox)o);
                            	Element previousInlineOwner = inlineOwner;
                            	inlineOwner = box.getElement();
                            	try {
                            		processInlineBox( (InlineBox)o);
                            	} finally {
                            		inlineOwner = previousInlineOwner;
                            		displayNoneHelper.leave();
                            	}
                            		                            	
                            } else if (o instanceof BlockBox ) {
                            	
                                traverse((Box)o, box, tableProperties); // commenting out gets rid of unwanted extra parent elements
                                //contentContext = tmpContext;
                            } else {
                                log.debug("What to do with " + box.getClass().getName() );                        
                            }
	                        log.debug(".. processed child " + o.getClass().getName() );
                        }
                        
                        
                    	if (markuprange!=null) {        		
                    		getCurrentParagraph(true).getContent().add( markuprange);
                    		markuprange = null;
                    	}
//                    		inAlreadyProcessed = false;        		

                    	// Handle case:  <li>plain text
                    	if (listHelper.getDepth()>0) {
    	            		listHelper.peekListItemStateStack().haveMergedFirstP = true;
                    	}
                    }
                    break;

                case EMPTY:
                    break;
                    
                case UNKNOWN:
                	log.warn(".. which are UNKNOWN " );
                    break;
                    
               default:
                	log.warn(".. which are ??? " + blockBox.getChildrenContentType() );
                	break;
            } 
        
	    
        log.debug("Done processing children of " + box.getClass().getName() );
        // contentContext gets its old value back each time recursion finishes,
        // ensuring elements are added at the appropriate level (eg inside tr) 
    	if (e.getNodeName().equals("ol")
    			|| e.getNodeName().equals("ul") ) {
    		
    		log.info(".. exiting list");
    		
    		listHelper.popListStack();
    	}    
        
        if (this.contentContextStack.peek() instanceof Tc) {
            // nested tables must end with a <p/> or Word 2010 can't open the docx!
            // ie:
            // <w:tc>
            //   <w:tbl>..</w:tbl>
            //   <w:p/>                <---------- 
            // </w:tc>
        	// This fixes the dodgy table/table case
        	Tc tc = (Tc)this.contentContextStack.peek();
        	
        	if (tc.getContent().size()==0
        			|| tc.getContent().get(tc.getContent().size()-1) instanceof Tbl) {
        		P p = Context.getWmlObjectFactory().createP();
        		tc.getContent().add(p);
        		displayNoneHelper.paragraph(p);
        	}
        }

        // new P, except following an image
    	if  (!e.getNodeName().equals("img")) {
    		attachmentPointP = null; 
            if (mustPop) popBlockStack();
    	}
    	
        if (e.getNodeName().equals("div")) {
        	if (divHandler!=null) {
        		divHandler.leave();
        	}
        }
    	
        	
//            // An empty tc shouldn't make the table disappear!
//            // TODO - make more elegant
//            if (e.getNodeName().equals("table")) {            	
//            	paraStillEmpty = false;
//            }
//
//            
    	
    	// bookmark end
    	if (markupRangeForID!=null) {
    		bookmarkHelper.attachBookmarkEnd(markupRangeForID, getCurrentParagraph(false), this.contentContextStack.peek());
    		markupRangeForID = null;
    	}
    
    }
	
    private void addPageBreakBefore(BlockBox box) {
    	
        Map<String, PropertyValue> cssMap = getCascadedProperties(box.getStyle());
        PropertyValue pageBreakBefore = cssMap.get("page-break-before"); // none if white-listed out
        if (pageBreakBefore!=null && "always".equals(pageBreakBefore.getCssText())) {

            Br br = Context.getWmlObjectFactory().createBr();
            br.setType(PAGE);

            R r = Context.getWmlObjectFactory().createR();
            r.getContent().add(br);

            getListForRun().getContent().add(r);
            displayNoneHelper.created(r);
        }
    }

    private void addPageBreakAfter(BlockBox box) {
    	
        Map<String, PropertyValue> cssMap = getCascadedProperties(box.getStyle());
        PropertyValue pageBreakAfter = cssMap.get("page-break-after"); // none if white-listed out
        if (pageBreakAfter!=null && "always".equals(pageBreakAfter.getCssText())) {
        	
            Br br = Context.getWmlObjectFactory().createBr();
            br.setType(PAGE);

            R r = Context.getWmlObjectFactory().createR();
            r.getContent().add(br);

            getListForRun().getContent().add(r);
            displayNoneHelper.created(r);
        }
    }
    
    private static final String FIGCAPTION_SEQUENCE_ATTRIBUTE_NAME="sequence";
    private static final String FIGCAPTION_SEQUENCE_ATTRIBUTE_VALUE_DEFAULT="Figure"; 
    
    
    
    private Map<String, Integer> sequenceCounters = null;
    
	/**
	 * Get the current numbers of SEQ fields, used in image captions.
	 * Typically you'd use this if you are importing multiple
	 * times into a single docx (as for example, OpenDoPE does).
	 * 
	 * @param sequenceCounters
	 */
    public Map<String, Integer> getSequenceCounters() {
    	if (sequenceCounters==null) {
    		sequenceCounters = new HashMap<String, Integer>();
    	}
		return sequenceCounters;
	}

	/**
	 * Set the last used numbers of SEQ fields, used in image captions.
	 * Key is sequence name.  The default is "Figure", but you can also use
	 * others (matching value of @sequence).
	 * @param sequenceCounters
	 */
	public void setSequenceCounters(Map<String, Integer> sequenceCounters) {
		this.sequenceCounters = sequenceCounters;
	}

	private void prepareCaption(Element figcaption, P currentP) {
    	
    	// set <w:pStyle w:val="Caption"/>
    	PPr pPr = currentP.getPPr();
    	if (pPr == null) {
    		pPr = Context.getWmlObjectFactory().createPPr();
    		currentP.setPPr(pPr);    	
    	}
    	PStyle pStyle = pPr.getPStyle();
    	if (pStyle == null) {
    		pStyle = Context.getWmlObjectFactory().createPPrBasePStyle();
    		pPr.setPStyle(pStyle); 	
    	}
    	pStyle.setVal("Caption");
    	
    	String sequenceName = FIGCAPTION_SEQUENCE_ATTRIBUTE_VALUE_DEFAULT;
    	if (figcaption.getAttribute(FIGCAPTION_SEQUENCE_ATTRIBUTE_NAME)!=null 
    			&& figcaption.getAttribute(FIGCAPTION_SEQUENCE_ATTRIBUTE_NAME).trim().length()>0) {
    		sequenceName = figcaption.getAttribute(FIGCAPTION_SEQUENCE_ATTRIBUTE_NAME);
    	}
    	
    	Integer i = this.getSequenceCounters().get(sequenceName);
    	int count = (i == null ? 0 : i);
    	this.getSequenceCounters().put(sequenceName, ++count);    	
    	
    	
    	if (!sequenceName.endsWith(" ")) sequenceName +=" "; // adds trailing space
    	
    	// The run, "Figure"
    	R figureRun = new R();
    	Text text = Context.getWmlObjectFactory().createText();
    	figureRun.getContent().add(text);
    	text.setValue(sequenceName);
    	text.setSpace("preserve");
    	currentP.getContent().add(figureRun);
    	displayNoneHelper.created(figureRun);
    	
    	CTSimpleField simpleField = new CTSimpleField();
    	simpleField.setInstr(" SEQ " + sequenceName + " \\* ARABIC ");
    	JAXBElement<CTSimpleField> wrapper = Context.getWmlObjectFactory().createPFldSimple(simpleField); 
    	currentP.getContent().add(wrapper);
    	
    	// add w:t containing value
    	R resultRun = new R();
    	Text result = Context.getWmlObjectFactory().createText();
    	result.setValue("" + count);
    	resultRun.getContent().add(result);
    	
    	simpleField.getContent().add(resultRun);
    	displayNoneHelper.created(resultRun);
    }

    protected PPr getPPr(BlockBox blockBox, Map<String, PropertyValue> cssMap) throws Docx4JException {
    	
        PPr pPr =  Context.getWmlObjectFactory().createPPr();
        populatePPr(pPr, blockBox, cssMap);
    	return pPr;
    }
    
    public boolean isBidi(String pText) {
    	
    	if (pText==null
    			|| pText.trim().length()==0) {
    		return false;
    	}
    	
		if ( !ImportXHTMLProperties.getProperty("docx4j-ImportXHTML.Bidi.Heuristic", false)) {
			return false;
		}
		
		int ltr=0;
		int rtl=0;

	    Bidi bidi = new Bidi(pText, Bidi.DIRECTION_DEFAULT_LEFT_TO_RIGHT);
//    	System.out.println("count " + bidi.getRunCount());
	    for (int i=0; i<bidi.getRunCount(); i++) {
	    	
	    	int start = bidi.getRunStart(i);
	    	int end = bidi.getRunLimit(i);
	    	
//	    	System.out.println("adding " + i);
	    	
	    	if (isEven(bidi.getRunLevel(i) )) {
	    		ltr += (end-start);
	    	} else {
	    		rtl += (end-start);	    		
	    	}
	    }
	    
	    if (ltr==0) {
	    	if (rtl>0) {
	    		return true;
	    	} else {
	    		return false; // default to LTR	    		
	    	}
	    }
	    return ((rtl/ltr)>0.5);    	
    }
    
    protected void populatePPr(PPr pPr, Styleable blockBox, Map<String, PropertyValue> cssMap) throws Docx4JException {
    	
        if (paragraphFormatting.equals(FormattingOption.IGNORE_CLASS)) {
    		addParagraphProperties(pPr, blockBox, cssMap );
    		handleHeadingElement( pPr,  blockBox); // (if its h1, h2 etc)
        } else {
        	// CLASS_TO_STYLE_ONLY or CLASS_PLUS_OTHER
        	if (blockBox.getElement()==null) {
        		log.debug("null blockBox element");        		
        	} else if (blockBox.getElement().getAttribute("class")==null) {
        		log.debug("no @class");        		        		
        	} else  {
        		
        		String cssClass = blockBox.getElement().getAttribute("class").trim();
        		if (cssClass.equals("")) {
        			// Since there is no @class value, we might use a heading style 
            		handleHeadingElement( pPr,  blockBox); // (if its h1, h2 etc)
        		} else {
        			
            		// Our XHTML export gives a space separated list of class names,
            		// reflecting the style hierarchy.  Here, we just want the first one.
            		// TODO, replace this with a configurable stylenamehandler.
            		int pos = cssClass.indexOf(" ");
            		if (pos>-1) {
            			cssClass = cssClass.substring(0,  pos);
            		}
            		
            		// if the docx contains this stylename, set it
            		Style s = this.stylesByID.get(cssClass);
            		if (s==null) {
            			log.debug("No docx style for @class='" + cssClass + "'");
            			// Since there is no style, we might use a heading style 
                		handleHeadingElement( pPr,  blockBox); // (if its h1, h2 etc)
            		} else if (s.getType()!=null && s.getType().equals("paragraph")) {
            			PStyle pStyle = Context.getWmlObjectFactory().createPPrBasePStyle();
            			pPr.setPStyle(pStyle);
            			pStyle.setVal(cssClass);
            		} else {
            			log.debug("For docx style for @class='" + cssClass + "', but its not a paragraph style ");
            			// Since that's not a p style, we might use a heading style 
                		handleHeadingElement( pPr,  blockBox); // (if its h1, h2 etc)
            		}
        		}
        	}
			if (paragraphFormatting.equals(FormattingOption.CLASS_PLUS_OTHER)) {
				addParagraphProperties(pPr, blockBox, cssMap );
			}        	
    	}

        if (blockBox.getElement()==null) {
        	log.debug("BB getElement is null");        
        } else if (isBidi(blockBox.getElement().getTextContent())) {
        	log.debug(".. setting bidi property");
        	pPr.setBidi(new BooleanDefaultTrue() );
        }
    	
        
    }
    
    /**
     * If one parameter is passed then search style by id (1st parameter), 
     * if style by id is not found then search style by name (also 1st parameter).
     * <br>If two - then search by id (1st parameter) and if style by id is not found then search style by name (2nd parameter).
     * <br>Other parameters are ignored.
     */
    protected Style getStyleByIdOrName(String... parameters) {
        String id = parameters[0];
        String name = parameters.length > 1 ? parameters[1] : id;
        Style s = null;
        // Our XHTML export gives a space separated list of class names,
        // reflecting the style hierarchy. Here, we just want the first one.
        int pos = id.indexOf(" ");
        if (pos > -1) {
            id = id.substring(0,  pos);
        }
        // try Id
        s = this.stylesByID.get(id);
        if(s == null) {
            // try name, which can have spaces
            for(Style style: this.stylesByID.values()) {
                if(style.getName() != null && style.getName().getVal().equals(name)) {
                    s = style;
                    break;
                }
            }
        }
        return s;
    }
    
    private void handleHeadingElement(PPr pPr, Styleable blockBox) {
    	
    	if (!mapHeadingsToStyles
    			|| !isHeading(blockBox)) return;
    	
    	if (headingHandler==null) {
    		StyleDefinitionsPart sdp = wordMLPackage.getMainDocumentPart().getStyleDefinitionsPart();
    		headingHandler = new HeadingHandler(sdp==null ? 
    				Context.getWmlObjectFactory().createStyles() : sdp.getJaxbElement());
    	}
    	
    	// Its a heading; set the style
    	String styleId = headingHandler.getStyle(blockBox.getElement().getLocalName());
    	
    	if (styleId!=null) {
			PStyle pStyle = Context.getWmlObjectFactory().createPPrBasePStyle();
			pPr.setPStyle(pStyle);
			pStyle.setVal(styleId);
    	} else {
    		// No heading style; at least make it a heading for navigation
    		int level = Integer.parseInt(blockBox.getElement().getLocalName().substring(1));
    		PPrBase.OutlineLvl outlineLvl = Context.getWmlObjectFactory().createPPrBaseOutlineLvl();
    		outlineLvl.setVal(BigInteger.valueOf(level-1));
    		pPr.setOutlineLvl(outlineLvl);
    	}
    }
    
    private boolean isHeading(Styleable blockBox) {
    	
    	if (blockBox.getElement()==null) return false;
    	
    	String elName = blockBox.getElement().getLocalName();
    	
    	return (("h1").equals(elName)
    			|| ("h2").equals(elName)
    			|| ("h3").equals(elName)
    			|| ("h4").equals(elName)
    			|| ("h5").equals(elName)
    			|| ("h6").equals(elName) );    	
    }
    

 /**
		Currently flying saucer is initialized with DEFAULT_DOTS_PER_PIXEL = 20.
		Keep in mind that the values returned from FS are in dots (as opposed to px)
 * @throws CyclicStylesException 
	*/
	private void addImage(BlockBox box) throws CyclicStylesException {
		
		if (!externalResourcesAllowed
				&& !box.getElement().getAttribute("src").regionMatches(true, 0, "data:", 0, 5)) {
			log.debug("External resources not allowed; leaving out img " + box.getElement().getAttribute("src"));
			return;
		}

		/*
			com.openhtmltopdf.layout.SharedContext
		     * 
				 * @deprecated Belongs in Java2D renderer.
			    private final static float DEFAULT_DPI = 72;
				
			     * @deprecated Belongs in Java2D renderer.
			    private final static int DEFAULT_DOTS_PER_PIXEL = 1;
							    
			     * Used to adjust fonts, ems, points, into screen resolution.
			     * Internal program dots per inch.
			    private float dpi;
			
			     * Internal program dots per pixel.
			    private int dotsPerPixel = DEFAULT_DOTS_PER_PIXEL;
			    
			     * dpi in a more usable way
			     * Internal program dots per mm (probably a fraction).
			    private float mmPerDot;			     * 
		
   	*/
		
		// System.out.println(box.getStyle().toStringMine() );
		// max-height: none; max-width: none; min-height: 0; min-width: 0;
		
		
		// 20x as expected
		Rectangle contentBounds = box.getContentAreaEdge(box.getAbsX(), box.getAbsY(), 
				getRenderer().getLayoutContext()); // LayoutContext implements CssContext
//		log.debug("contentBounds H: " + contentBounds.height);
//		log.debug("contentBounds W: " + contentBounds.width);

		// contentBounds.width = box.getContentWidth()
		// System.out.println("content width: " + box.getContentWidth());
		// box.getHeight() and  box.getWidth() impacted by style='padding-top:10px;' etc, so don't use here
		
		// support max-width eg 10px
		int oldMaxWidth = -1;
		if (xHTMLImageHandler instanceof XHTMLImageHandlerDefault) {
			oldMaxWidth = ((XHTMLImageHandlerDefault)xHTMLImageHandler).getMaxWidth();
			if (!box.getStyle().isMaxWidthNone()) {
				// max-width is set; to what?
				int maxWidth = box.getStyle().getMaxWidth(getRenderer().getLayoutContext(), 0); // revisit base value?
					// eg 10px x 20 dots per pixel = 200
				if (maxWidth>0) {
					((XHTMLImageHandlerDefault)xHTMLImageHandler)
						.setMaxWidth( (int) layoutDotsToTwip(maxWidth));
				}
			}
		}
		
		Long cy = contentBounds.height==0 ? null : 
			UnitsOfMeasurement.twipToEMU( layoutDotsToTwip(contentBounds.height) );
		Long cx = contentBounds.width==0 ? null : 
			UnitsOfMeasurement.twipToEMU( layoutDotsToTwip(contentBounds.width) );
		if (cx!=null || cy!=null) warnIfDpiIsSet();
		
		P p = this.getCurrentParagraph(true);
		int runsBefore = p.getContent().size();
		xHTMLImageHandler.addImage( renderer.getDocx4jUserAgent(), wordMLPackage, 
				p, box.getElement(), cx, cy);
		displayNoneHelper.createdRuns(p, runsBefore);
		
		// reset maxWidth
		if ( (xHTMLImageHandler instanceof XHTMLImageHandlerDefault) 
			&& !box.getStyle().isMaxWidthNone()) {
			((XHTMLImageHandlerDefault)xHTMLImageHandler).setMaxWidth(oldMaxWidth);
		}
	}
	
	/**
	 * Twips from openhtmltopdf's dots, by the renderer's own dots per point: it lays out at
	 * 72 x dots per point to the inch, so at DocxRenderer's default a dot is 3/4 of a twip
	 * (CR-008).  For any length taken from the layout: tables, borders and images.  A CSS px is 
	 * 1/96in, whatever docx4j.DPI is, which sizes only an image that has no size in the HTML; 
	 * docx4j does that (CR-011 D5).
	 */
	float layoutDotsToTwip(float dots) throws CyclicStylesException {
		return dots * 1440f / getRenderer().getLayoutContext().getSharedContext().getDPI();
	}
	
	private static final AtomicBoolean warnedOfDpi = new AtomicBoolean();
	
	/**
	 * Say, once, that docx4j.DPI doesn't change the size of an image or row which has one in the
	 * HTML, as it did before 17.3.10
	 */
	static void warnIfDpiIsSet() {
		if (UnitsOfMeasurement.DPI!=96 && warnedOfDpi.compareAndSet(false, true)) {
			log.warn("docx4j.DPI is {}, but since 17.3.10 it sizes only images with no size in the HTML; "
					+ "a CSS px is 1/96in", UnitsOfMeasurement.DPI);
		}
	}
	
	
//	private void addHyperlinkIfNec(String href, Map<String, CSSValue> cssMap) {
//		
//		if (href!=null
//				&& !href.trim().equals("")) {
//			
//        	Hyperlink h = createHyperlink(
//            			href, 
//            			addRunProperties( cssMap ),
//            			href, rp);                                    	            		
//                currentP.getContent().add(h);	
//		}
//	}
	
	
	
    private void  processInlineBox( InlineBox inlineBox) throws Docx4JException {
    	
    	if (inlineBox.getPseudoElementOrClass()!=null) {
    		log.debug("Ignoring Pseudo");
    		return;
    	}
    	
        // Doesn't extend box
        Styleable s = inlineBox;
        
    	if (log.isDebugEnabled() ) {
        	log.debug(inlineBox.toString());

        	if (s.getElement() == null) {
        		log.debug("Null element name" ); 
        		// log.debug(inlineBox.getPseudoElementOrClass()); // empty
    		} else {
        		log.debug(s.getElement().getNodeName());
//                log.debug(s.getElement().getAttribute("class"));
        	}
    	}
    			
    			
        if (s.getStyle()==null) { // Assume this won't happen
        	log.error("getStyle returned null!");
        }
        

        // Short circuit for <a /> ie no child elements
    	if (s.getElement() !=null
    			&& s.getElement().getNodeName().equals("a")
    			&& inlineBox.isStartsHere()
    			//&& inlineBox.isEndsHere() 
    			&& !inlineBox.getElement().hasChildNodes()
    			) {
    		// self closing tag
    		log.debug("anchor which starts and ends here");
    		
    		/* Don't use inlineBox.isEndsHere(), since it incorrectly
    		 * returns true for opening anchor of:
    		 * 
    		 *    <a href="#_summary" class="report_table_of_content">Summary</a>
    		 * 
    		 */
    		
    		CTMarkupRange inlineMarkupRange = bookmarkHelper.anchorToBookmark(s.getElement(), bookmarkNamePrefix, getCurrentParagraph(false), this.contentContextStack.peek());
    		if (inlineMarkupRange!=null) {
    			bookmarkHelper.attachBookmarkEnd( inlineMarkupRange, getCurrentParagraph(false), this.contentContextStack.peek() );
        		markuprange = null;        		
    		}
        
    		String href = s.getElement().getAttribute("href"); 
    		if (href!=null && !href.trim().equals("")) {
    			log.warn("Ignoring @href on <a> without content.");
    		}
    		return;
    		
    	} 
        
        Map<String, PropertyValue> cssMap = getCascadedProperties(s.getStyle());
//        Map cssMap = styleReference.getCascadedPropertiesMap(s.getElement());
        
        
        // Make sure the current paragraph is formatted
        P p = this.getCurrentParagraph(true);
        if (p.getPPr()==null) {
        	PPr pPr = Context.getWmlObjectFactory().createPPr();
        	
        	populatePPr(pPr, s,  cssMap);  // nb, since the element is likely to be null, this is unlikely to give us a @class; that's why we need to make the p in the enclosing div (or p).       	
        	//addParagraphProperties( pPr,  s,  cssMap);
        	p.setPPr(pPr);
        }
        
                        
        String debug = "<UNKNOWN Styleable";
        if (s.getElement()==null) {
        	// Do nothing
        } else {
            debug = "<" + s.getElement().getNodeName();
            
            String cssClass = getClassAttribute(s.getElement());
        	if (cssClass!=null) {
        	 	cssClass=cssClass.trim();
        	}
        	
            
            if (s.getElement().getNodeName().equals("a")) {
            	
            	if (inlineBox.isStartsHere()) {
                	log.debug("Processing <a>... with class " + cssClass);
            		
            		String name = s.getElement().getAttribute("name");
            		String href = checkedHref(s.getElement().getAttribute("href")); 
            		
            		if (name!=null
            				&& !name.trim().equals("")) {
            			
                		markuprange = bookmarkHelper.anchorToBookmark(s.getElement(), bookmarkNamePrefix, getCurrentParagraph(false), this.contentContextStack.peek());
                		if (markuprange!=null) {
//                    		markuprange = null;         		
                		}
        		        
        		        if (href==null
                				|| href.trim().equals("")) {
        		        	
		                	String theText = inlineBox.getElement().getTextContent();
		                    addRuns(cssClass, cssMap, theText);
		                    
		                	// bookmark end
		                	if (markuprange!=null) {
		                		bookmarkHelper.attachBookmarkEnd(markuprange, getCurrentParagraph(false), this.contentContextStack.peek());
	                    		markuprange = null;        		
		                	}            				
		                    
	
		                	return;
        		        }
            		}
            		
            		if (href!=null
            				&& !href.trim().equals("")) {
            			
	                	Hyperlink h = null;
	                	String linkText = inlineBox.getElement().getTextContent();
	                	//log.debug("getTextContent:" + linkText);  
	                	
	                    RPr rPr =  Context.getWmlObjectFactory().createRPr();
	                    formatRPr(rPr, cssClass, cssMap);

	                	if (log.isDebugEnabled()) {
	                		log.debug(XmlUtils.marshaltoString(rPr));
	                	}
	                	
	                	// ensure we've got our current p set correctly; this is done above already 
                		// this.getCurrentParagraph(true);
	                	
	                	if (linkText!=null
	                			&& !linkText.trim().equals("")) {
	                		
	                    	// For example, consider <a href=\"#requirement897\">[R_897] <b>Requirement</b> 3</a>
	                    	// Here we are processing the text "[R_897] " (ie the leading text)	                		
		                	log.debug("getText:" + inlineBox.getText());
	                		
	                    	h = createHyperlink(
	                    			href, 
	                    			rPr,
	                    			inlineBox.getText(), rp);                                    	            		
	                    	this.getCurrentParagraph(false).getContent().add(h);
	                    	
	                    	// bookmark end
	                    	if (markuprange!=null) {
	                    		bookmarkHelper.attachBookmarkEnd(markuprange, getCurrentParagraph(false), this.contentContextStack.peek());
	                    		markuprange = null;        			                    		
	                    	}            				
	                    	
	                        		                	
		                	if (inlineBox.isEndsHere()) {
		                    	log.debug("Processing ..</a> (ends here as well) ");
		                    	return; // don't change contentContext
		                		
		                	} else {
		                    	log.debug("now attaching inside hyperlink ");
		                		attachmentPointH = h;
		                		return; 
		                	}
		                	
	                	} 
	                	else {
	                    	// No text content.  An image or something?  TODO handle hyperlink around inline image
	                		log.warn("Expected hyperlink content, since tag not self-closing");
	                    	h = createHyperlink(
	                    			href, 
	                    			rPr,
	                    			href, rp);                                    	            		
	                    	this.getCurrentParagraph(false).getContent().add(h);
		                	
		                	// bookmark end
		                	if (markuprange!=null) {
		                		bookmarkHelper.attachBookmarkEnd(markuprange, getCurrentParagraph(false), this.contentContextStack.peek());
	                    		markuprange = null;        				                		
		                	}            				
		                	
		                	return;
	                	}
            		}
            		
            	} else if (inlineBox.isEndsHere()) {
                	log.debug("Processing ..</a> ");
                	
                	// For example, consider <a href=\"#requirement897\">[R_897] <b>Requirement</b> 3</a>
                	// Here we are processing the text " 3" (ie the trailing content)
                	log.debug("getText:" + inlineBox.getText()); // [R_897]
                	
                	String endingText = inlineBox.getText();
                	
                	if (endingText!=null
                			&& endingText.length()>0) {
                		addRuns(cssClass, cssMap, inlineBox.getText());
                	}
                	
                	attachmentPointH = null;
                	return; 
            		// Can't do bookmark end processing here,
                	// since this isn't always triggered
            	} else {
                	log.debug("Processing <a> content!");
                	// Add it ...
            		
            	}
            	
            	
            } 
            
//            else if (s.getElement().getNodeName().equals("p")) {
//            	// This seems to be the usual case. Odd?
//            	log.debug("p in inline");
//        		currentP = Context.getWmlObjectFactory().createP();                                        	
//            	if (paraStillEmpty) {
//            		// Replace it
//		            contentContext.getContent().remove( contentContext.getContent().size()-1);                                        		
//            	} 
//	            contentContext.getContent().add(currentP);
//	            paraStillEmpty = true;
//	            currentP.setPPr(
//	            		addParagraphProperties( cssMap ));
//            }	            
        }
        if (s.getStyle()!=null) {
//            debug +=  " " + s.getStyle().toStringMine();
        }
        
        
        log.debug(debug );
        //log.debug("'" + ((InlineBox)o).getTextNode().getTextContent() );  // don't use .getText()
        
        processInlineBoxContent(inlineBox, s, cssMap);
        
    }

	private void processInlineBoxContent(InlineBox inlineBox, Styleable s,
			Map<String, PropertyValue> cssMap) throws Docx4JException {
				
        
        // bookmark start?
        CTMarkupRange markupRangeForID = bookmarkHelper.anchorToBookmark(inlineBox.getElement(), bookmarkNamePrefix, 
        		getCurrentParagraph(false), this.contentContextStack.peek());
		
        if (s!=null && s.getElement()!=null && s.getElement().getNodeName().equals("br") ) {
            
        	// One w:br for each br.  From openhtmltopdf 1.1.97, br:before's "\A" (its default
        	// stylesheet) is laid out inside the br's own box, which that line break splits in
        	// two; only the first part starts here.
        	if (inlineBox.isStartsHere()) {
	            R run = Context.getWmlObjectFactory().createR();
	            getListForRun().getContent().add(run);                
	       		run.getContent().add(Context.getWmlObjectFactory().createBr());
	       		displayNoneHelper.created(run);
        	}
        	
        } else if (inlineBox.getText()==null 
        		|| inlineBox.getText().length()==0
        		) {
        	// Doesn't happen anymore, now we're using openhtmltopdf?
			
			if (s == null) {
        		log.debug("Null Styleable" ); 
			} else if (s.getElement() == null) {
        		log.debug("Null element " ); 
			} else if (s.getElement().getNodeName() == null) {
        		log.debug("Null element nodename " ); 
			} else {
            	log.debug("InlineBox has no TextNode, so skipping" );
            	
            	// TODO .. a span in a span or a?
            	// need to traverse, how?
            	
            }
            
        } else  {
            String theText = inlineBox.getText(); 
            log.debug("Processing " + theText);
            
            String cssClass = getClassAttribute(s.getElement());
        	if (cssClass!=null) {
        	 	cssClass=cssClass.trim();
        	}
            addRuns(cssClass, cssMap, theText);
    	            
//                                    else {
//                                    	// Get it from the parent element eg p
//                        	            //Map cssMap = styleReference.getCascadedPropertiesMap(e);
//                        	            run.setRPr(
//                        	            		addRunProperties( cssMap ));                                    	                                    	
//                                    }
        }
		
    	// bookmark end
    	if (markupRangeForID!=null) {
    		bookmarkHelper.attachBookmarkEnd(markupRangeForID, getCurrentParagraph(false), this.contentContextStack.peek());
    	}            				
	}
	
	private String getClassAttribute(Element e) {
		
		if (e==null) {
			return null;
		} else if (e.getAttribute("class")!=null
				&& !e.getAttribute("class").trim().equals("")) {
			return e.getAttribute("class");
		} else if (e.getParentNode() instanceof Element ){
			return getClassAttribute((Element)e.getParentNode());
		} else {
			return null;
		}
		
	}

	/**
	 * @param cssMap
	 * @param theText
	 * @throws Docx4JException 
	 */
	private void addRuns( String cssClass, Map<String, PropertyValue> cssMap, String theText) throws Docx4JException {
		
//    	System.out.println(theText);
		
		if ( ImportXHTMLProperties.getProperty("docx4j-ImportXHTML.Bidi.Heuristic", false)) {

			// Is this p bidi?
		    Bidi bidi = null;	
		    Object o = getListForRun();
		    if (o instanceof P) {
			    P p = (P)o;
			    if (p.getPPr()!=null
			    		&& p.getPPr().getBidi()!=null
			    		&& p.getPPr().getBidi().isVal()
			    		) {	
			    	log.debug("using Bidi.DIRECTION_RIGHT_TO_LEFT");
			    	bidi = new Bidi(theText, Bidi.DIRECTION_RIGHT_TO_LEFT);
				} else {
			    	bidi = new Bidi(theText, Bidi.DIRECTION_LEFT_TO_RIGHT);
				}
		    } else {
		    	// eg P.Hyperlink, eg testRichContentTail
		    	log.warn("TODO: bidi handling for " + o.getClass().getName());
		    	bidi = new Bidi(theText, Bidi.DIRECTION_LEFT_TO_RIGHT);		    	
		    }
		    
//	    	System.out.println("count " + bidi.getRunCount());
		    for (int i=0; i<bidi.getRunCount(); i++) {
		    	
		    	int start = bidi.getRunStart(i);
		    	int end = bidi.getRunLimit(i);
		    	
//		    	System.out.println("adding " + i);

				this.addRun(cssClass, cssMap, theText.substring(start, end), 
						!isEven(bidi.getRunLevel(i) )); // even means left to right
		    }
			
		} else { 
		// usual case
			this.addRun(cssClass, cssMap, theText, false);
		}
		
	}


	private boolean isEven(int x) {
		return ((x & 1) == 0 ) ;
	}
	
	private void addRun( String cssClass, Map<String, PropertyValue> cssMap, String theText, boolean isRTL) throws Docx4JException {
		
		R run = Context.getWmlObjectFactory().createR();
		Text text = Context.getWmlObjectFactory().createText();
		text.setValue( theText );
		if (theText.startsWith(" ")
				|| theText.endsWith(" ") ) {
			text.setSpace("preserve");
		}
		run.getContent().add(text);
		
		getListForRun().getContent().add(run);
		displayNoneHelper.created(run);
		
		// Run level styling
        RPr rPr =  Context.getWmlObjectFactory().createRPr();
        run.setRPr(rPr);
        formatRPr(rPr, cssClass, cssMap);
        
        if (isRTL) {
        	rPr.setRtl(new BooleanDefaultTrue());
        }
	}
	
	private void formatRPr(RPr rPr, String cssClass, Map<String, PropertyValue> cssMap) throws Docx4JException {

		//addRunProperties(rPr, cssMap );  // ?????
		
        if (runFormatting.equals(FormattingOption.IGNORE_CLASS)) {
    		addRunProperties(rPr, cssMap );
        } else {
        	// CLASS_TO_STYLE_ONLY or CLASS_PLUS_OTHER
        	if (cssClass!=null) {
//        	if (box.getElement()!=null
//        			&& box.getElement().getAttribute("class")!=null) {
//        		String cssClass = box.getElement().getAttribute("class").trim();
        		
        		if (!cssClass.equals("")) {
            		// Our XHTML export gives a space separated list of class names,
            		// reflecting the style hierarchy.  Here, we just want the first one.
            		// TODO, replace this with a configurable stylenamehandler.
            		int pos = cssClass.indexOf(" ");
            		if (pos>-1) {
            			cssClass = cssClass.substring(0,  pos);
            		}
            		
            		// if the docx contains this stylename, set it
            		Style s = this.stylesByID.get(cssClass);
            		if (s==null) {
            			log.debug("No docx style for @class='" + cssClass + "'");
            		} else if (s.getType()!=null && s.getType().equals("character")) {
            			RStyle rStyle = Context.getWmlObjectFactory().createRStyle();
            			rPr.setRStyle(rStyle);
            			rStyle.setVal(cssClass);
            		} else {
            			log.debug("For docx style for @class='" + cssClass + "', but its not a character style ");
            		}
        		}
        	}
			if (runFormatting.equals(FormattingOption.CLASS_PLUS_OTHER)) {
				addRunProperties(rPr, cssMap );
			}
        	
    	} 
				
		// CSS font-family -> w:rFonts is direct formatting like any other run
		// property, so it follows runFormatting: not under CLASS_TO_STYLE_ONLY.
		// Before 17.3.4 it was applied unconditionally (see CR-001); the
		// property restores that.
		if (!runFormatting.equals(FormattingOption.CLASS_TO_STYLE_ONLY)
				|| ImportXHTMLProperties.getProperty("docx4j-ImportXHTML.Fonts.IgnoreRunFormattingOption", false)) {
			FontHandler.setRFont(cssMap.get("font-family"), rPr);
		}

	}
	
    private boolean isListItem(Element e) {
    	
    	return e.getNodeName().equals("li");
    	// TODO better: display: list-item; ?
    }
    
	
    /** The element whose inline content is being processed, for an anonymous InlineBox. */
    private Element inlineOwner;

    /** openhtmltopdf's break-inside, from 1.1.107; null before. */
    private static final CSSName BREAK_INSIDE = CSSName.getByPropertyName("break-inside");

    /**
     * Whether page-break-inside, as it applies to this element, is the author's: set by a style
     * attribute, a style element or a linked stylesheet, on the element or on the nearest ancestor
     * that sets it (the property is inherited).  From 1.1.79, openhtmltopdf's default stylesheet
     * sets it on thead, which would give w:keepLines to each paragraph in a header row (CR-006 D1).
     * From 1.1.107, page-break-inside declares break-inside (#120).
     */
    private boolean isAuthorPageBreakInside(Styleable styleable) {
    	Node n = styleable==null ? null : styleable.getElement();
    	if (n==null) n = inlineOwner; // an anonymous InlineBox, eg the text in a th
    	for (; n instanceof Element; n = n.getParentNode()) {
    		CascadedStyle cascaded = renderer.getSharedContext().getCss().getCascadedStyle((Element)n, false);
    		PropertyDeclaration declared = cascaded.propertyByName(CSSName.PAGE_BREAK_INSIDE);
    		if (declared==null && BREAK_INSIDE!=null) {
    			declared = cascaded.propertyByName(BREAK_INSIDE);
    		}
    		if (declared!=null && !"inherit".equalsIgnoreCase(declared.getValue().getCssText())) {
    			return declared.getOrigin()==StylesheetInfo.AUTHOR;
    		}
    	}
    	return false;
    }
    
    private void addParagraphProperties(PPr pPr, Styleable styleable, Map<String, PropertyValue> cssMap) throws Docx4JException {
    	// NB, not invoked in CLASS_TO_STYLE_ONLY case
    	
//    	log.debug("BEFORE " + XmlUtils.marshaltoString(pPr, true, true));
        
        for (Object o : cssMap.keySet()) {
        	
        	String cssName = (String)o;
        	PropertyValue cssValue = cssMap.get(cssName);
        	
        	if ("page-break-inside".equals(cssName) && !isAuthorPageBreakInside(styleable)) {
        		continue; // eg openhtmltopdf's thead rule, which isn't the author's (CR-006)
        	}
        	
        	Property p = PropertyFactory.createPropertyFromCssName(cssName, new DomCssValueAdaptor(cssValue));
        	
        	if (p!=null) {
	        	if (p instanceof AbstractParagraphProperty) {        		
	        		((AbstractParagraphProperty)p).set(pPr);
	        	} else {
	        	    // try specific method
	        	    p = PropertyFactory.createPropertyFromCssNameForPPr(cssName,  new DomCssValueAdaptor(cssValue));
	        	    if (p!=null) {
	        	        if (p instanceof AbstractParagraphProperty) {               
	        	            ((AbstractParagraphProperty)p).set(pPr);
	        	        }
	        	    }
	        	    //log.debug(p.getClass().getName() );
	        	}
        	}
        	
        }

        // docx4j's converters write what they compute, so hold it to Word's range (CR-007);
        // the indent is set below
        if (pPr.getSpacing()!=null) {
        	PPrBase.Spacing spacing = pPr.getSpacing();
        	spacing.setBefore(WordRange.SPACING_BEFORE.clamp(spacing.getBefore(), "margin-top"));
        	spacing.setAfter(WordRange.SPACING_AFTER.clamp(spacing.getAfter(), "margin-bottom"));
        	spacing.setLine(WordRange.SPACING_LINE.clamp(spacing.getLine(), "line-height"));
        }

//    	log.debug(XmlUtils.marshaltoString(pPr, true, true));

    	ParagraphBorderHelper pbh = new ParagraphBorderHelper(this);
    	pbh.addBorderProperties(pPr, styleable, cssMap);        

//    	log.debug("after pbh:" + XmlUtils.marshaltoString(pPr, true, true));
    	
        log.debug("list depth:" + listHelper.getDepth());

        if (listHelper.getDepth()>0) {
//        if (styleable.getElement()!=null
//        		&& isListItem(styleable.getElement()) ) {

        	/* In Word, indentation is given effect in the following priority:
        	 * 1. ad hoc setting (if present)
        	 * 2. if specified in the numbering, then that
        	 * 3. finally, the paragraph style 
        	 * 
        	 * so for IGNORE_CLASS or CLASS_PLUS_OTHER, the way to
        	 * honour the CSS is to make an ad hoc setting
        	 * (ie pPr.setInd ).
        	 * 
        	 *  But the practical problem is:
        	 *  (i)  distinguishing a genuine CSS value from a default.
        	 *       Since 0 is the default, we'll ignore that. (Which means
        	 *       explicitly setting 0 will not be honoured!)
        	 *  (ii) in the CLASS_PLUS_OTHER case, will removeRedundantProperties work
        	 *       (using ppr from paragraph style, overridden by numbering)
        	 */
        	
        	// Special handling for indent, since we need to sum values for ancestors
    		int totalPadding = getListHelper().getAbsoluteIndent(getListHelper().peekListStack());
    		log.debug("totalPadding: " + totalPadding);
            
/*        	// FS default css is 40px padding per level = 600 twip
            int defaultInd =  600 * listHelper.getDepth();
            if (totalPadding==defaultInd
            		&& listHelper.peekListItemStateStack().isFirstChild) {
            	// we can't tell whether this is just a default, so ignore it; use the numbering setting
            	log.debug("List indent case 1: pPr indent null; defer to numbering");
            	pPr.setInd(null); 
            } else 
*/            	
    		
    		int tableIndentContrib = tableHelper.tableIndentContrib(this.contentContextStack);
    		if (tableIndentContrib>0) {
    			// we are in a table, so override the numPr indent
    			if (listHelper.peekListItemStateStack().isFirstChild) {

                	// totalPadding gives indent to the bullet;
                	log.debug("List indent table case : pPr indent set for item itself");
                	pPr.setInd(listHelper.createIndent(totalPadding-tableIndentContrib, true)); 
                    listHelper.peekListItemStateStack().isFirstChild=false;
    			} else {
                	pPr.setInd(listHelper.createIndent(totalPadding 
                			+ ListHelper.INDENT_AFTER
                			+ getLocalIndentation(styleable) 
                			-tableIndentContrib, false));
    				
    			}
    			
    		} else if (listHelper.peekListItemStateStack().isFirstChild) {

            	// totalPadding gives indent to the bullet;
            	log.debug("List indent case 2: pPr indent set for item itself");
            	//pPr.setInd(listHelper.createIndent(totalPadding-tableIndentContrib, true)); 
            	pPr.setInd(null); // use the indent in numPr

                listHelper.peekListItemStateStack().isFirstChild=false;
                log.debug("first child in this list item now set to false");
            	
            } else {
            	
            	// totalPadding gives indent to the bullet;
            	// we want to align this subsequent p with the preceding text;
            	// assume 360 twips
            	
            	log.debug("List indent case 3: pPr indent set for follwing child");
            	pPr.setInd(listHelper.createIndent(totalPadding 
            			+ ListHelper.INDENT_AFTER
            			+ getLocalIndentation(styleable) 
            			-tableIndentContrib, false));
            } 
        	
            
        } else {
        	// not in list; handle indent
        	log.debug("not in list; handle indent");
    		Ind ind = Context.getWmlObjectFactory().createPPrBaseInd();
    		ind.setLeft(WordRange.IND_LEFT.clamp(getAncestorIndentation(styleable), "margin-left and padding-left") );			
    		pPr.setInd(ind);
        }
        
                
//        for (int i = 0; i < cStyle.getDerivedValues().length; i++) {
//            CSSName name = CSSName.getByID(i);
//            FSDerivedValue val = cStyle.getDerivedValues()[i];
//            Property p = PropertyFactory.createPropertyFromCssName(name, value)
//        }
        
    	// Avoid adding a property which
    	// simply duplicates something which is already in the paragraph style,
    	// since such direct formatting is probably not the author's intent,
    	// and makes the document less maintainable
    	PPr stylePPr = null;
    		// TODO: take numbering pPr into account here (see above)
    	PropertyResolver propertyResolver = this.wordMLPackage.getMainDocumentPart().getPropertyResolver();
    	if (this.getCurrentParagraph(false).getPPr()!=null
    			&& this.getCurrentParagraph(false).getPPr().getPStyle()!=null) {
    			// that's only be true for paragraphFormatting = FormattingOption.CLASS_PLUS_OTHER;
    			// (we never get here for the other options)
    		
    		String styleId = this.getCurrentParagraph(false).getPPr().getPStyle().getVal();
    		stylePPr = propertyResolver.getEffectivePPr(styleId);
    		PPrCleanser.removeRedundantProperties(stylePPr, pPr);
    	}
    	
    	// TODO: cleansing in table context

    	if (log.isDebugEnabled()) {
    		log.debug(XmlUtils.marshaltoString(pPr, true, true));
    	}
    	
    }

	/**
	 * Inside a list item, get the contribution of any div.
	 */
	protected int getLocalIndentation(Styleable styleable) {

		int localPadding = 0;
		
		Object o = styleable;
		
		while (o !=null
				&& o instanceof BlockBox 
				&& !(o instanceof com.openhtmltopdf.newtable.TableCellBox) 
				&& !( ((BlockBox)o).getElement()!=null && ((BlockBox)o).getElement().getLocalName().equals("li"))
				) {
			
			BlockBox bb = (BlockBox)o;
			localPadding += getBBIndentContrib(bb);
			
			o = bb.getContainingBlock();
		}

		return localPadding;
	}
    
	protected int getAncestorIndentation(Styleable styleable) {

		// Indentation.  Sum of padding-left and margin-left on ancestor divs
		// Expectation is that one or other would generally be used.
		// It stops at a table cell, whose padding is its w:tcMar, and at the body, whose
		// margin, border and padding lie outside the docx's text, as the page's margins do (#118)
		int totalPadding = 0;

		Object o = styleable;

		while (o !=null
				&& o instanceof BlockBox
				&& !(o instanceof com.openhtmltopdf.newtable.TableCellBox)
				&& !isBodyOrHtml((BlockBox)o)
				) {
			
			BlockBox bb = (BlockBox)o;
			totalPadding += getBBIndentContrib(bb);
			
			o = bb.getContainingBlock();
		}
		return totalPadding;
	}

	private static boolean isBodyOrHtml(BlockBox bb) {
		Element e = bb.getElement();
		if (e==null) return false;
		String name = e.getLocalName()==null ? e.getNodeName() : e.getLocalName(); // a DOM built without namespaces has no local names
		return "body".equalsIgnoreCase(name) || "html".equalsIgnoreCase(name);
	}

	private int getBBIndentContrib(BlockBox bb) {

		int paddingI = 0;

		if (bb.getElement()==null) {
			log.debug("null ... " + bb.getClass().getName()) ;
		} else {
			log.debug(bb.getElement().getLocalName() + bb.getClass().getName()) ;				
		}

		if (bb.getStyle()!=null
				&& bb.getStyle().valueByName(CSSName.PADDING_LEFT) instanceof LengthValue) {
				
			LengthValue padding = (LengthValue)bb.getStyle().valueByName(CSSName.PADDING_LEFT);
			PropertyValue val = lengthForDocx4j(CSSName.PADDING_LEFT, padding, bb.getStyle(), bb); 
			if (val!=null) paddingI +=Indent.getTwip(new DomCssValueAdaptor( val));
			
			
		}
//		log.debug("+padding-left: " + totalPadding);

		if (bb.getStyle()!=null
				&& bb.getStyle().valueByName(CSSName.MARGIN_LEFT) instanceof LengthValue) {
			
			// margin-left: auto is an IdentValue
			
			LengthValue margin = (LengthValue)bb.getStyle().valueByName(CSSName.MARGIN_LEFT);
			PropertyValue val = lengthForDocx4j(CSSName.MARGIN_LEFT, margin, bb.getStyle(), bb); 
			if (val!=null) paddingI +=Indent.getTwip(new DomCssValueAdaptor(val));
		}
//		log.debug("+margin-left: " + totalPadding);
		
		// TODO: CSSName.BORDER_LEFT_WIDTH if CSSName.BORDER_LEFT_STYLE is not none
		log.debug("adding: " + paddingI);
		
		return paddingI;
	}
	
	
    private void addRunProperties(RPr rPr, Map cssMap) throws Docx4JException {
    	
    	log.debug("addRunProperties");
    	
    	String pStyleId = null;
    	if (this.getCurrentParagraph(false).getPPr()!=null
    			&& this.getCurrentParagraph(false).getPPr().getPStyle()!=null) {
    		
    		pStyleId = this.getCurrentParagraph(false).getPPr().getPStyle().getVal();

    		// Special case: suppress run styling in image caption
    		if ("Caption".equals(pStyleId)) return;
    	}
    	
        for (Object o : cssMap.keySet()) {
        	
        	String cssName = (String)o;
        	PropertyValue cssValue = (PropertyValue)cssMap.get(cssName);
        	
        	Property runProp = PropertyFactory.createPropertyFromCssName(cssName, new DomCssValueAdaptor(cssValue));
        	
        	if (runProp!=null) {
	        	if (runProp instanceof AbstractRunProperty) {  
	        		((AbstractRunProperty)runProp).set(rPr);
	            	log.debug("added " + runProp.getClass().getName() );
	        	} else {
	            	//log.debug(p.getClass().getName() );
	        	}
        	}
        }
        
        // docx4j's converters write what they compute, so hold it to Word's range (CR-007)
        if (rPr.getSz()!=null) {
        	rPr.getSz().setVal(WordRange.SZ.clamp(rPr.getSz().getVal(), "font-size"));
        }
        if (rPr.getSpacing()!=null) {
        	rPr.getSpacing().setVal(WordRange.RUN_SPACING.clamp(rPr.getSpacing().getVal(), "letter-spacing"));
        }

    	// An objective here is to avoid adding a run-level property which
    	// simply duplicates something which is already in the paragraph style,
    	// since such direct formatting is probably not the author's intent,
    	// and makes the document less maintainable
    	RPr styleRPr = null;
    	PropertyResolver propertyResolver = this.wordMLPackage.getMainDocumentPart().getPropertyResolver();
    	if (pStyleId!=null) {
    		
    		styleRPr = propertyResolver.getEffectiveRPr(pStyleId);
    		if (styleRPr!=null) {
    			RPrCleanser.removeRedundantProperties(styleRPr, rPr);
    		}
    		// Works nicely, except for color.  TODO: look into that
    	}
    	// Repeat the process for overlap with run level styles,
    	propertyResolver = this.wordMLPackage.getMainDocumentPart().getPropertyResolver();
    	if (rPr.getRStyle()!=null) {
    		
    		String styleId = rPr.getRStyle().getVal();
    		styleRPr = propertyResolver.getEffectiveRPr(styleId);
    		RPrCleanser.removeRedundantProperties(styleRPr, rPr);
    	}
    	
    	// TODO: cleansing in table context
    	
    }
    
    private String bookmarkNamePrefix = "";
    
    
    /**
     * The prefix (if any) to be added to bookmark names generated during this run.
     * Useful for preventing name collisions, when importing multiple fragments into
     * a single docx.
     * 
     * @param bookmarkNamePrefix
     */
    public void setBookmarkNamePrefix(String bookmarkNamePrefix) {
		this.bookmarkNamePrefix = bookmarkNamePrefix;
	}

	
	private Hyperlink createHyperlink(String url, RPr rPr, String linkText, RelationshipsPart rp) {
		
		// Built as objects, not parsed from a string, so that a quote, & or < in the
		// fragment or the link text stays text: it neither adds attributes nor loses
		// the link (CR-005)
		Hyperlink hyperlink = Context.getWmlObjectFactory().createPHyperlink();
		
		if (url.startsWith("#")) { // Internal link --> w:anchor
			
			hyperlink.setAnchor(bookmarkHelper.anchorToBookmarkName(bookmarkNamePrefix, url));
			
		} else {                   // External link --> r:id

			// We need to add a relationship to word/_rels/document.xml.rels
			// but since its external, we don't use the 
			// usual wordMLPackage.getMainDocumentPart().addTargetPart
			// mechanism
			org.docx4j.relationships.ObjectFactory factory =
				new org.docx4j.relationships.ObjectFactory();
			
			org.docx4j.relationships.Relationship rel = factory.createRelationship();
			rel.setType( Namespaces.HYPERLINK  );
			rel.setTarget(url);
			if (log.isDebugEnabled()) {
				log.debug("target " + url);
			}
			rel.setTargetMode("External");  
									
			rp.addRelationship(rel);
			
			// addRelationship sets the rel's @Id
			hyperlink.setId(rel.getId());
		}

		R r = Context.getWmlObjectFactory().createR();
		Text t = Context.getWmlObjectFactory().createText();
		t.setValue(linkText);
		r.getContent().add(Context.getWmlObjectFactory().createRT(t));
		t.setParent(r);
		hyperlink.getContent().add(r);
		r.setParent(hyperlink);
		r.setRPr(rPr);
		displayNoneHelper.created(r);
		
		// Style the hyperlink with hyperlinkStyleId,
		// unless another style is already in use
		P currentP = getCurrentParagraph(false);
		
//		System.out.println("p/h:" + XmlUtils.marshaltoString(currentP));
		
		
//		if (currentP.getPPr()!=null
//				&& currentP.getPPr().getRPr()!=null
//				&& currentP.getPPr().getRPr().getRStyle()!=null) {
//			
//			// Respect p/ppr/rpr
//			
//		} else 
			
		if (rPr.getRStyle()==null // don't set it if its set already
				&& hyperlinkStyleId!=null) {
			RStyle rStyle = Context.getWmlObjectFactory().createRStyle();
			rStyle.setVal(hyperlinkStyleId);
			rPr.setRStyle(rStyle );
		}
		return hyperlink;
		
		
	}

	
    private static String HR_XML =  "<w:p xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\">"
    		+"<w:r>"
		    +"<w:pict>"
		    +"<v:rect xmlns:v=\"urn:schemas-microsoft-com:vml\" xmlns:o=\"urn:schemas-microsoft-com:office:office\" id=\"_x0000_i1025\" style=\"width:0;height:1.5pt\" o:hralign=\"center\" o:hrstd=\"t\" o:hr=\"t\" fillcolor=\"#a0a0a0\" stroked=\"f\"/>"
		    +"</w:pict>"
		+"</w:r>"
		+"</w:p>";
    private static P HR_P = null;
    
    private P getPforHR() {
    	
    	if (HR_P==null) {
    		try {
				HR_P = (P)XmlUtils.unmarshalString(HR_XML);
			} catch (JAXBException e) {}
    	}
    	return XmlUtils.deepCopy(HR_P); // a copy, since it goes into the document, and may be changed there
    }

	

	public final static class TableProperties {
		
		private TableBox tableBox;
		
		public TableBox getTableBox() {
			return tableBox;
		}

		public void setTableBox(TableBox tableBox) {
			this.tableBox = tableBox;
			colPos = tableBox.getColumnPos();
		}
		
    	private int[] colPos; 
    	public int[] getColumnPos() {
    		return colPos;
    	}
    	void setColumnPos(int[] colPos) {
    		this.colPos = colPos;
    	}
		
    	public int getColumnWidth(int col) {
    		return colPos[col] - colPos[col-1];
    	}

		boolean isFixedWidth;

		public boolean isFixedWidth() {
			return isFixedWidth;
		}

		public void setFixedWidth(boolean isFixedWidth) {
			this.isFixedWidth = isFixedWidth;
		}
	}
    
    
}
