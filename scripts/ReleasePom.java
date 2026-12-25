/* A pom as scripts/Release.java reads it: its version, and whether another one differs in more than that. */
import java.io.StringReader;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.xpath.XPathConstants;
import javax.xml.xpath.XPathExpressionException;
import javax.xml.xpath.XPathFactory;

import org.w3c.dom.Document;
import org.w3c.dom.Node;
import org.xml.sax.InputSource;

final class ReleasePom {

    private final Document document;

    ReleasePom(final String xml)
            throws Exception {
        final DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        // A pom has no DTD: refusing one leaves no entity to expand (XXE).
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        this.document = factory.newDocumentBuilder().parse(new InputSource(new StringReader(xml)));
    }

    String version()
            throws XPathExpressionException {
        return this.versionElement().getTextContent();
    }

    // Compared as XML: the release plugin lays the pom out its own way. It leaves this one at the other's version.
    boolean differsOnlyInVersionFrom(final ReleasePom other)
            throws XPathExpressionException {
        this.versionElement().setTextContent(other.version());
        return this.document.isEqualNode(other.document);
    }

    private Node versionElement()
            throws XPathExpressionException {
        return (Node) XPathFactory.newInstance().newXPath()
                                  .evaluate("/project/version", this.document, XPathConstants.NODE);
    }

}
