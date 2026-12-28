package com.gft.tsbo.agenttools.facts.adapter.manifest;

import java.io.ByteArrayInputStream;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;

/** An XML element with the line its start tag ends on, namespaces left out. DTDs and external entities are off. */
final class XmlTree {

    private final String name;
    private final int line;
    private final Map<String, String> attributes = new HashMap<>();
    private final List<XmlTree> children = new ArrayList<>();
    private final StringBuilder text = new StringBuilder();

    private XmlTree(String name, int line) {
        this.name = name;
        this.line = line;
    }

    static XmlTree parse(byte[] xml) throws XMLStreamException {
        var factory = XMLInputFactory.newDefaultFactory();
        factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
        factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
        factory.setXMLResolver((publicId, systemId, base, namespace) -> new ByteArrayInputStream(new byte[0]));
        var reader = factory.createXMLStreamReader(new ByteArrayInputStream(xml));
        var open = new ArrayDeque<XmlTree>();
        XmlTree root = null;
        while (reader.hasNext()) {
            switch (reader.next()) {
                case XMLStreamConstants.START_ELEMENT -> {
                    var element = new XmlTree(reader.getLocalName(), reader.getLocation().getLineNumber());
                    for (int i = 0; i < reader.getAttributeCount(); i++) {
                        element.attributes.put(reader.getAttributeLocalName(i), reader.getAttributeValue(i));
                    }
                    if (open.isEmpty()) {
                        root = element;
                    } else {
                        open.peek().children.add(element);
                    }
                    open.push(element);
                }
                case XMLStreamConstants.END_ELEMENT -> open.pop();
                case XMLStreamConstants.CHARACTERS, XMLStreamConstants.CDATA -> {
                    if (!open.isEmpty()) {
                        open.peek().text.append(reader.getText());
                    }
                }
                default -> {
                }
            }
        }
        return root;
    }

    String name() {
        return name;
    }

    int line() {
        return line;
    }

    String text() {
        return text.toString().strip();
    }

    String attribute(String key) {
        return attributes.get(key);
    }

    /** The first child of that name, or {@code null}. */
    XmlTree child(String key) {
        return all(key).findFirst().orElse(null);
    }

    /** The text of the first child of that name, or {@code null} when it is missing or empty. */
    String text(String key) {
        var child = child(key);
        return child == null || child.text().isEmpty() ? null : child.text();
    }

    Stream<XmlTree> children() {
        return children.stream();
    }

    /** The elements reached over the children of these names, one step each. */
    Stream<XmlTree> all(String... path) {
        var reached = Stream.of(this);
        for (var step : path) {
            reached = reached.flatMap(XmlTree::children).filter(c -> c.name.equals(step));
        }
        return reached;
    }
}
