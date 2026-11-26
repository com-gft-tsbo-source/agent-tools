package com.gft.tsbo.agenttools.roadmap.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class SectionsTest {

    private static final String BODY = """
            # Parser

            ## Destination

            Done.

            ## Notes

            ## History

            - 2026 r1 agent:meta — created
            """;

    @Test
    void readsASectionUpToTheNextHeading() {
        assertTrue(Sections.has(BODY, "## Notes"));
        assertFalse(Sections.has(BODY, "## Out of scope"));
        assertEquals("Done.", Sections.text(BODY, "## Destination"));
        assertEquals("", Sections.text(BODY, "## Notes"));
    }

    @Test
    void replacesTheTextOfASectionAndKeepsTheRest() {
        var body = Sections.replace(BODY, "## Destination", "Approved ADRs.\nAnd a plan.", List.of());

        assertEquals("# Parser\n\n## Destination\n\nApproved ADRs.\nAnd a plan.\n\n## Notes\n\n## History\n\n"
                + "- 2026 r1 agent:meta — created\n", body);
    }

    @Test
    void addsAMissingSectionInFrontOfTheFirstGivenOneElseTheHistory() {
        assertEquals("# Parser\n\n## Destination\n\nDone.\n\n## Not yet specified\n\nfog\n\n## Notes\n\n## History"
                        + "\n\n- 2026 r1 agent:meta — created\n",
                Sections.replace(BODY, "## Not yet specified", "fog", List.of("## Out of scope", "## Notes")));
        assertTrue(Sections.replace(BODY, "## Out of scope", "", List.of())
                .contains("## Notes\n\n## Out of scope\n\n## History"));
        assertEquals("## Question\n\nWhy?\n", Sections.replace("", "## Question", "Why?", List.of()));
    }

    @Test
    void insertsAWholeSection() {
        var body = Sections.insert(BODY, "## Decisions so far", List.of("- [A](a.md): yes"), List.of("## Notes"));

        assertTrue(body.contains("Done.\n\n## Decisions so far\n\n- [A](a.md): yes\n\n## Notes\n"), body);
    }

    @Test
    void appendsLinesToTheEndOfASection() {
        var withText = Sections.append(Sections.replace(BODY, "## Notes", "- one", List.of()), "## Notes",
                List.of("- two"), List.of());
        var empty = Sections.append(BODY, "## Notes", List.of("- two"), List.of());

        assertTrue(withText.contains("## Notes\n\n- one\n- two\n\n## History"), withText);
        assertTrue(empty.contains("## Notes\n\n- two\n\n## History"), empty);
        assertEquals(BODY, Sections.append(BODY, "## Notes", List.of(), List.of()));
    }

    @Test
    void prependsLinesBelowAHeadingElseInFrontOfTheHistory() {
        var resolved = BODY.replace("## History", "## Resolution\n\nPEG.\n\n## History");

        assertTrue(Sections.prepend(resolved, "## Resolution", List.of("> Amended by [B](b.md)"))
                .contains("## Resolution\n\n> Amended by [B](b.md)\n\nPEG.\n"));
        assertTrue(Sections.prepend(BODY, "## Resolution", List.of("> Amended by [B](b.md)"))
                .contains("## Notes\n\n> Amended by [B](b.md)\n\n## History"));
    }
}
