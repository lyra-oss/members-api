/* A pom as the release scripts read it: its version and SCM tag, and whether another differs beyond the version. */
import java.io.IOException;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.xpath.XPathExpressionException;
import javax.xml.xpath.XPathFactory;

import org.w3c.dom.Document;
import org.w3c.dom.Node;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;

final class ReleasePom {

    private final Document document;

    private ReleasePom(final String xml) {
        final DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        try {
            // A pom has no DTD: refusing one leaves no entity to expand (XXE).
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            this.document = factory.newDocumentBuilder().parse(new InputSource(new StringReader(xml)));
        } catch(final ParserConfigurationException | SAXException | IOException e) {
            throw new IllegalStateException("The pom cannot be read", e);
        }
    }

    static ReleasePom ofTheWorkingDirectory()
            throws IOException {
        return new ReleasePom(Files.readString(Path.of("pom.xml")));
    }

    static ReleasePom at(final String revision) {
        return new ReleasePom(Commands.git("show", revision + ":pom.xml"));
    }

    String version() {
        return this.element("/project/version").getTextContent();
    }

    String scmTag() {
        final Node tag = this.element("/project/scm/tag");
        return tag == null ? "" : tag.getTextContent();
    }

    // Compared as XML: the release plugin lays the pom out its own way. It leaves this one at the other's version.
    boolean differsOnlyInVersionFrom(final ReleasePom other) {
        this.element("/project/version").setTextContent(other.version());
        return this.document.isEqualNode(other.document);
    }

    private Node element(final String path) {
        try {
            return XPathFactory.newInstance().newXPath().evaluateExpression(path, this.document, Node.class);
        } catch(final XPathExpressionException e) {
            throw new IllegalStateException(path, e);
        }
    }

}
