package com.gft.tsbo.agenttools.common.adapter.markdown;

import com.gft.tsbo.agenttools.common.domain.MarkdownOutline;
import com.gft.tsbo.agenttools.common.port.MarkdownParser;
import org.commonmark.node.AbstractVisitor;
import org.commonmark.node.Code;
import org.commonmark.node.Heading;
import org.commonmark.node.Link;
import org.commonmark.node.Node;
import org.commonmark.node.OrderedList;
import org.commonmark.node.Text;
import org.commonmark.parser.IncludeSourceSpans;
import org.commonmark.parser.Parser;

import java.util.ArrayList;
import java.util.List;

/** CommonMark via commonmark-java. */
public final class CommonmarkMarkdownParser implements MarkdownParser {

    private final Parser parser = Parser.builder().build();

    @Override
    public MarkdownOutline outline(String markdown) {
        var headings = new ArrayList<MarkdownOutline.Heading>();
        var links = new ArrayList<MarkdownOutline.Link>();
        parser.parse(markdown).accept(new AbstractVisitor() {
            @Override
            public void visit(Heading heading) {
                headings.add(new MarkdownOutline.Heading(heading.getLevel(), text(heading)));
                visitChildren(heading);
            }

            @Override
            public void visit(Link link) {
                links.add(new MarkdownOutline.Link(link.getDestination(), text(link)));
                visitChildren(link);
            }
        });
        return new MarkdownOutline(headings, links);
    }

    @Override
    public List<NumberedItem> numberedItems(String markdown) {
        var lines = markdown.lines().toList();
        var items = new ArrayList<NumberedItem>();
        var document = Parser.builder().includeSourceSpans(IncludeSourceSpans.BLOCKS).build()
                .parse(String.join("\n", lines));
        for (var block = document.getFirstChild(); block != null; block = block.getNext()) {
            if (block instanceof OrderedList list) {
                int number = list.getMarkerStartNumber();
                for (var item = list.getFirstChild(); item != null; item = item.getNext()) {
                    var spans = item.getSourceSpans();
                    int from = spans.get(0).getLineIndex();
                    int to = spans.get(spans.size() - 1).getLineIndex();
                    items.add(new NumberedItem(number++, String.join("\n", lines.subList(from, to + 1)).strip()));
                }
            }
        }
        return items;
    }

    private static String text(Node node) {
        var out = new StringBuilder();
        node.accept(new AbstractVisitor() {
            @Override
            public void visit(Text text) {
                out.append(text.getLiteral());
            }

            @Override
            public void visit(Code code) {
                out.append(code.getLiteral());
            }
        });
        return out.toString();
    }
}
