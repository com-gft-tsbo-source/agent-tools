package com.gft.tsbo.agenttools.common.usecase;

import com.gft.tsbo.agenttools.common.adapter.markdown.CommonmarkMarkdownParser;
import com.gft.tsbo.agenttools.common.adapter.yaml.SnakeYamlCodec;
import com.gft.tsbo.agenttools.common.domain.Document;
import com.gft.tsbo.agenttools.common.domain.DocumentFormatException;
import com.gft.tsbo.agenttools.common.domain.MarkdownOutline;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DocumentCodecTest {

    private final DocumentCodec codec = new DocumentCodec(new SnakeYamlCodec(), new CommonmarkMarkdownParser());

    @Test
    void splitsFrontmatterFromBody() {
        var doc = codec.parse("---\nhandle: ADR-0001\nrefs: []\ncreated: 2026-11-05\n---\n# Title\n\nText.\n");

        assertEquals(List.of("handle", "refs", "created"), List.copyOf(doc.frontmatter().keySet()));
        assertEquals("2026-11-05", doc.frontmatter().get("created"), "YAML 1.2 core schema keeps dates as strings");
        assertEquals("# Title\n\nText.\n", doc.body());
    }

    @Test
    void yaml12KeepsYesAndNoAsStrings() {
        var doc = codec.parse("---\nanswer: yes\ncount: 3\nflag: true\n---\n");

        assertEquals(Map.of("answer", "yes", "count", 3L, "flag", true), doc.frontmatter());
    }

    @Test
    void handlesCrlfBomAndMissingFrontmatter() {
        assertEquals(new Document(Map.of("a", 1L), "body\r\n"), codec.parse("﻿---\r\na: 1\r\n---\r\nbody\r\n"));
        assertEquals(new Document(Map.of(), "# Just Markdown\n"), codec.parse("# Just Markdown\n"));
        assertEquals(new Document(Map.of(), ""), codec.parse("---\n---"));
    }

    @Test
    void rejectsUnclosedOrNonMappingFrontmatter() {
        assertThrows(DocumentFormatException.class, () -> codec.parse("---\na: 1\n"));
        assertThrows(DocumentFormatException.class, () -> codec.parse("---\n- a\n---\n"));
        assertThrows(DocumentFormatException.class, () -> codec.parse("---\na: [\n---\n"));
    }

    @Test
    void formatRoundTrips() {
        var text = "---\nhandle: ADR-0002\ntitle: 'Tool CLIs: derived'\nrefs:\n  - id: ADR-0001\n    rel: depends-on\n---\n# Body\n";

        var doc = codec.parse(text);

        assertEquals(doc, codec.parse(codec.format(doc)));
    }

    @Test
    void formatWritesRefsInputsAndOutputsInTheirFixedKeyOrder() {
        var ref = new LinkedHashMap<String, Object>();
        ref.put("name", "base");
        ref.put("rel", "depends-on");
        ref.put("id", "T-0001");
        var input = new LinkedHashMap<String, Object>();
        input.put("extra", "x");
        input.put("min-status", "draft");
        input.put("glob", "docs/*.md");
        input.put("id", "ADR-0001");
        input.put("name", "review");
        var output = new LinkedHashMap<String, Object>();
        output.put("mode", "enrich");
        output.put("path", "a.md");
        output.put("other", "y");
        output.put("kind", "spec");
        var other = new LinkedHashMap<String, Object>();
        other.put("vars", Map.of());
        other.put("loop", "L-1");
        var fm = new LinkedHashMap<String, Object>();
        fm.put("title", "T");
        fm.put("refs", List.of(ref));
        fm.put("inputs", List.of(input));
        fm.put("outputs", List.of(output));
        fm.put("iteration", other);

        var text = codec.format(new Document(fm, "# Body\n"));

        assertEquals("""
                ---
                title: T
                refs:
                  - id: T-0001
                    rel: depends-on
                    name: base
                inputs:
                  - name: review
                    id: ADR-0001
                    glob: docs/*.md
                    min-status: draft
                    extra: x
                outputs:
                  - path: a.md
                    kind: spec
                    mode: enrich
                    other: y
                iteration:
                  vars: {}
                  loop: L-1
                ---
                # Body
                """, text);
        assertEquals(text, codec.format(codec.parse(text)), "a written file reads and writes back unchanged");
    }

    @Test
    void outlineListsHeadingsAndLinks() {
        var doc = codec.parse("---\na: 1\n---\n# Title `code`\n\nSee [ADR 2](adr/0002.md).\n\n## Next\n");

        assertEquals(new MarkdownOutline(
                List.of(new MarkdownOutline.Heading(1, "Title code"), new MarkdownOutline.Heading(2, "Next")),
                List.of(new MarkdownOutline.Link("adr/0002.md", "ADR 2"))), codec.outline(doc));
    }
}
