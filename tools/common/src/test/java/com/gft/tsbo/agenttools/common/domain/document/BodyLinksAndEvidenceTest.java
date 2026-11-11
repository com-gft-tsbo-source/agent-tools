package com.gft.tsbo.agenttools.common.domain.document;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.domain.document.LinkDefinitions.Link;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class BodyLinksAndEvidenceTest {

    @Test
    void linkDefinitionsAreRegeneratedAtTheEnd() {
        String body = "See [the spec][spec].\n";
        String once = LinkDefinitions.apply(body, List.of(new Link("spec", "../spec/SPEC-0001-x.md", "SPEC-0001")));
        assertEquals("See [the spec][spec].\n\n" + LinkDefinitions.MARKER
                + "\n[spec]: <../spec/SPEC-0001-x.md> \"SPEC-0001\"\n", once);
        String twice = LinkDefinitions.apply(once, List.of(new Link("spec", "SPEC-0001-x.md", null)));
        assertEquals("See [the spec][spec].\n\n" + LinkDefinitions.MARKER + "\n[spec]: <SPEC-0001-x.md>\n", twice);
        assertEquals("See [the spec][spec].\n", LinkDefinitions.apply(twice, List.of()));
    }

    @Test
    void usedNamesIgnoreCodeAndTheGeneratedBlock() {
        String body = "A [x][one] and [two][] and `[c][code]`.\n```\n[d][fenced]\n```\n[e](inline)\n\n"
                + LinkDefinitions.MARKER + "\n[one]: <a>\n";
        assertEquals(Set.of("one", "two"), LinkDefinitions.usedNames(body));
    }

    @Test
    void evidenceHashesAreLineEndingIndependent() {
        String lf = "a\nb\nc\n";
        String crlf = "a\r\nb\r\nc\r\n";
        assertEquals(EvidenceAnchor.hash(lf, "2-3"), EvidenceAnchor.hash(crlf, "2-3"));
        assertEquals(EvidenceAnchor.hash("b\nc\n", null), EvidenceAnchor.hash(lf, "2-3"));
        assertTrue(EvidenceAnchor.hash(lf, null).orElseThrow().startsWith("sha256:"));
    }

    @Test
    void rangesOutsideTheFileOrMalformedHaveNoHash() {
        assertEquals(Optional.empty(), EvidenceAnchor.hash("a\nb\n", "2-3"));
        assertEquals(Optional.empty(), EvidenceAnchor.hash("a\nb\n", "3-2"));
        assertEquals(Optional.empty(), EvidenceAnchor.hash("a\nb\n", "x"));
        assertTrue(EvidenceAnchor.hash("a\nb", "2").isPresent());
    }
}
