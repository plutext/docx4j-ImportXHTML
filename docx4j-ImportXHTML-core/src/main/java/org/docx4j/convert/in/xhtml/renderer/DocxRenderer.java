/*
 * {{{ header & license
 * Copyright (c) 2006 Wisconsin Court System
 * 
 * Modifications copyright 2011-2026, Plutext Pty Ltd, and contributors.
 * Portions contributed before 15 July 2013 formed part of docx4j and were contributed under ASL v2.
 * 
 * This program is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public License
 * as published by the Free Software Foundation; either version 2.1
 * of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.	See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with this program; if not, write to the Free Software
 * Foundation, Inc., 59 Temple Place - Suite 330, Boston, MA 02111-1307, USA.
 * }}}
 */
package org.docx4j.convert.in.xhtml.renderer;

import java.awt.Rectangle;
import java.io.IOException;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.openhtmltopdf.bidi.SimpleBidiReorderer;
import com.openhtmltopdf.context.StyleReference;
import com.openhtmltopdf.css.sheet.StylesheetInfo;
import com.openhtmltopdf.css.style.CalculatedStyle;
import com.openhtmltopdf.extend.FSCacheEx;
import com.openhtmltopdf.extend.FSCacheValue;
import com.openhtmltopdf.extend.FSDOMMutator;
import com.openhtmltopdf.extend.NamespaceHandler;
import com.openhtmltopdf.extend.UserInterface;
import com.openhtmltopdf.layout.BoxBuilder;
import com.openhtmltopdf.layout.Layer;
import com.openhtmltopdf.layout.LayoutContext;
import com.openhtmltopdf.layout.SharedContext;
import com.openhtmltopdf.pdfboxout.PdfBoxFontContext;
import com.openhtmltopdf.pdfboxout.PdfBoxFontResolver;
import com.openhtmltopdf.pdfboxout.PdfBoxTextRenderer;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder.CacheStore;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder.PdfAConformance;
import com.openhtmltopdf.render.BlockBox;
import com.openhtmltopdf.render.PageBox;
import com.openhtmltopdf.render.ViewportBox;
import org.w3c.dom.CharacterData;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;


public class DocxRenderer {

	private static final Logger log = LoggerFactory.getLogger(DocxRenderer.class);

    // These two defaults combine to produce an effective resolution of 96 px to the inch
    private static final float DEFAULT_DOTS_PER_POINT = 20f * 4f / 3f;
    private static final int DEFAULT_DOTS_PER_PIXEL = 20;
    // DPI is then set = 72 * dotsPerPoint

	private final SharedContext _sharedContext;
	private final Docx4jDocxOutputDevice _outputDevice;
//    private final List<FSDOMMutator> _domMutators;

	private Document _doc;
	private BlockBox _root;
	public BlockBox getRootBox() {
		return _root;
	}
//	    private final float _dotsPerPoint;
	
	/* FontResolver needs a PDDocument */
	private PDDocument _pdfDoc = new PDDocument();

	/**
	 * Release the PDDocument which the font resolver required.  A renderer is
	 * good for a single run, so call this once you've finished with the box
	 * tree; the renderer can't be used afterwards.
	 *
	 * <br>Note that we never write a PDF, so there is nothing to save.
	 *
	 * @since 17.0.2
	 */
	public void close() {
		try {
			_pdfDoc.close();
		} catch (IOException e) {
			log.warn("Couldn't close PDDocument: " + e.getMessage(), e);
		}
	}

    private PdfAConformance _pdfAConformance;
    private boolean _pdfUaConformance;

	
	private Docx4jUserAgent userAgent;
	public Docx4jUserAgent getDocx4jUserAgent() {
		return userAgent;
	}

	private LayoutContext _layoutContext;

	public LayoutContext getLayoutContext() {
		return _layoutContext;
	}

	private final float _dotsPerPoint;

	public DocxRenderer() {
		this(new Docx4jUserAgent(), null, DEFAULT_DOTS_PER_POINT, DEFAULT_DOTS_PER_PIXEL);
	}

    public DocxRenderer(String extraCSS) {
        
        this(new Docx4jUserAgent(), readCSS(extraCSS), DEFAULT_DOTS_PER_POINT, DEFAULT_DOTS_PER_PIXEL);
    }
    
	
    public DocxRenderer(Docx4jUserAgent userAgent) {
        this(userAgent, null, DEFAULT_DOTS_PER_POINT, DEFAULT_DOTS_PER_PIXEL);
    }

    public DocxRenderer(float dotsPerPoint, int dotsPerPixel) {
        this(new Docx4jUserAgent(), null, dotsPerPoint,  dotsPerPixel);
    }
    
	public DocxRenderer(Docx4jUserAgent userAgent, StylesheetInfo[] extraCSS, float dotsPerPoint, int dotsPerPixel) {
		_dotsPerPoint = dotsPerPoint;

		_outputDevice = new Docx4jDocxOutputDevice();

//        userAgent = new Docx4jUserAgent(_outputDevice);        
		this.userAgent = userAgent;
		
		
		/**
		 * The SharedContext stores pseudo global variables.
		 * Use a new instance for every run.
		 * So use a new DocxRenderer for every run.
		 */		
		_sharedContext = new SharedContext();
        _sharedContext.registerWithThread();
        
//        _sharedContext._preferredTransformerFactoryImplementationClass = state._preferredTransformerFactoryImplementationClass;
//        _sharedContext._preferredDocumentBuilderFactoryImplementationClass = state._preferredDocumentBuilderFactoryImplementationClass;
        		
		_sharedContext.setUserAgentCallback(userAgent);

		_sharedContext.setCss(new StyleReference(userAgent));
//		_sharedContext.setCss(new StyleReference(userAgent, extraCSS));

		
		
		//        userAgent.setSharedContext(_sharedContext);
//        _outputDevice.setSharedContext(_sharedContext);

        /* Fonts
         * 
         * We need them in order to calculate size of
         * table cells etc. (which is presumably
         * important for conversion of fixed width tables).
         */
		
        Map<CacheStore, FSCacheEx<String, FSCacheValue>> _caches = new EnumMap<>(CacheStore.class);
		
        PdfBoxFontResolver fontResolver = new PdfBoxFontResolver(_sharedContext, _pdfDoc, 
        		_caches.get(CacheStore.PDF_FONT_METRICS), 
        		_pdfAConformance.NONE, false);
		_sharedContext.setFontResolver(fontResolver);

//        Docx4jFontResolver fontResolver = new Docx4jFontResolver(_sharedContext);
//      _sharedContext.setFontResolver(fontResolver);    

		Docx4jReplacedElementFactory replacedElementFactory =
				new Docx4jReplacedElementFactory(_outputDevice);
		_sharedContext.setReplacedElementFactory(replacedElementFactory);

		_sharedContext.setTextRenderer(new Docx4jTextRenderer());
		_sharedContext.setDPI(72*_dotsPerPoint);
		_sharedContext.setDotsPerPixel(dotsPerPixel);
		_sharedContext.setPrint(true);
		_sharedContext.setInteractive(false);
	}

    private static StylesheetInfo[] readCSS(String css) {
        // adapted from com.openhtmltopdf.simple.extend.XhtmlCssOnlyNamespaceHandler
        
        String media = "all";
        StylesheetInfo info = new StylesheetInfo();
        info.setMedia(media);
        
        info.setType("text/css");
        info.setTitle("Word styles");
        info.setOrigin(StylesheetInfo.AUTHOR);
        
        info.setContent(css);
        
        StylesheetInfo[] array = { info };

        return array;
    }
        
	
	public SharedContext getSharedContext() {
		return _sharedContext;
	}

	/**
	 * The document given to setDocument.
	 *
	 * @since 17.3.4
	 */
	public Document getDocument() {
		return _doc;
	}


	/**
	 * @return the document at uri, or null where the user agent can't open it (it logs, and
	 *         returns no resource)
	 */
	public Document loadDocument(final String uri) {
		com.openhtmltopdf.resource.XMLResource resource = _sharedContext.getUac().getXMLResource(uri);
		return resource == null ? null : resource.getDocument();
	}

	public void setDocument(Document doc, String url) {
		setDocument(doc, url, new Docx4jNamespaceHandler());
	}

	private void setDocument(Document doc, String url, NamespaceHandler nsh) {
		_doc = doc;

//        getFontResolver().flushFontFaceFonts();

//		_sharedContext.reset();
//		if (Configuration.isTrue("xr.cache.stylesheets", true)) {
//			_sharedContext.getCss().flushStyleSheets();
//		} else {
//			_sharedContext.getCss().flushAllStyleSheets();
//		}
		_sharedContext.setBaseURL(url);
		_sharedContext.setNamespaceHandler(nsh);
		_sharedContext.getCss().setDocumentContext(
				_sharedContext, _sharedContext.getNamespaceHandler(),
				doc, new NullUserInterface());
//        getFontResolver().importFontFaces(_sharedContext.getCss().getFontFaceRules());
	}


	public void layout() {
		LayoutContext c = newLayoutContext();
		BlockBox root = BoxBuilder.createRootBox(c, _doc);
		Rectangle extents = getInitialExtents(c);
		try {
			// what vw, vh, vmin and vmax are of, as openhtmltopdf's PDF renderer sets it (CR-010)
			_sharedContext.getCss().setViewport(extents);
		} catch (NoSuchMethodError e) {
			// openhtmltopdf before 1.2, which has no viewport units
		}
		root.setContainingBlock(new ViewportBox(extents));
		root.layout(c);

//        Dimension dim = root.getLayer().getPaintingDimension(c);
//        root.getLayer().trimEmptyPages(c, dim.height);
//        root.getLayer().layoutPages(c);

		_root = root;
		_layoutContext = c;
	}

	private int _textWidth = -1;

	/**
	 * The width of the text the document is laid out into, in dots, or -1 (the default) for
	 * openhtmltopdf's own first page: A4 less its 0.5in margins, or the document's @page.  The
	 * body's horizontal margin, border and padding are laid out outside it, so the body's content
	 * is this wide, and width: 100% is all of it.  XHTMLImporterImpl sets the docx's text width
	 * before each layout (CR-009).
	 *
	 * @since 17.3.5
	 */
	public void setTextWidth(int dots) {
		_textWidth = dots;
	}

	/**
	 * @return the width set by setTextWidth, in dots, or -1
	 * @since 17.3.5
	 */
	public int getTextWidth() {
		return _textWidth;
	}

	private Rectangle getInitialExtents(LayoutContext c) {
		PageBox first = Layer.createPageBox(c, "first");

		int width = _textWidth > 0 ? _textWidth + outsideTheText(c, _textWidth) : first.getContentWidth(c);
		return new Rectangle(0, 0, width, first.getContentHeight(c));
	}

	/**
	 * The horizontal margin, border and padding of the html element and its body, which lie
	 * outside the docx's text, as the page's margins do (CR-009 D1, as #118 for indents).
	 */
	private int outsideTheText(LayoutContext c, int textWidth) {
		int outside = 0;
		Element root = _doc.getDocumentElement();
		if (isNamed(root, "html")) {
			outside += horizontalMarginBorderPadding(c, root, textWidth);
			for (Node n = root.getFirstChild(); n != null; n = n.getNextSibling()) {
				if (n instanceof Element && isNamed((Element)n, "body")) {
					outside += horizontalMarginBorderPadding(c, (Element)n, textWidth);
					break;
				}
			}
		}
		return outside;
	}

	private int horizontalMarginBorderPadding(LayoutContext c, Element e, int width) {
		CalculatedStyle style = c.getSharedContext().getStyle(e);
		return Math.round(style.getMarginRect(width, c).left() + style.getMarginRect(width, c).right()
				+ style.getBorder(c).left() + style.getBorder(c).right()
				+ style.getPaddingRect(width, c).left() + style.getPaddingRect(width, c).right());
	}

	private static boolean isNamed(Element e, String name) {
		String n = e.getLocalName()==null ? e.getNodeName() : e.getLocalName();
		return name.equalsIgnoreCase(n);
	}


	private LayoutContext newLayoutContext() {
//		_sharedContext.getTextRenderer().setup(result.getFontContext());
//
		
        LayoutContext result = _sharedContext.newLayoutContextInstance();
        result.setFontContext(new PdfBoxFontContext());
        
//        if (_splitterFactory != null)
//            result.setBidiSplitterFactory(_splitterFactory);
//        
//        if (_reorderer != null)
//        	result.setBidiReorderer(_reorderer);
//
//        result.setDefaultTextDirection(_defaultTextDirection);

        ((PdfBoxTextRenderer) _sharedContext.getTextRenderer()).setup(
//        		result.getFontContext(), _reorderer != null ? _reorderer : new SimpleBidiReorderer());
        		result.getFontContext(), new SimpleBidiReorderer());

        return result;
		
	}


	private static final class NullUserInterface implements UserInterface {
		public boolean isHover(Element e) {
			return false;
		}

		public boolean isActive(Element e) {
			return false;
		}

		public boolean isFocus(Element e) {
			return false;
		}

		@Override
		public boolean isMarker(Element e) {
			// TODO Auto-generated method stub
			return false;
		}
	}
}
