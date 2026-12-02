package com.gft.tsbo.agenttools.roadmap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * The Markdown of {@code at-roadmap list} (Prettify the md lists): a ticket's state while open, what it waits for
 * with marked refs, also into another store, and the Map without a state.
 */
class MarkdownListCliTest extends RoadmapFixture {

    private void claim(String ticket) {
        ok("claim", ticket, "--revision", String.valueOf(revision(ticket)));
    }

    private void resolve(String ticket) {
        ok("ticket", "resolve", ticket, "--revision", String.valueOf(revision(ticket)), "--resolution",
                "We decided.", "--gist", "Decided.");
    }

    @Test
    void showsTheTicketStatesAndWhatTheyWaitFor() {
        var m = map("Parser");
        var scope = ticket(m, "errand", "Scope");
        var lexer = ticket(m, "research", "Lexer", "--blocked-by", scope);
        var syntax = ticket(m, "grilling", "Syntax");
        ticket(m, "errand", "Grammar", "--blocked-by", syntax);
        var old = ticket(m, "errand", "Old");
        ticket(m, "errand", "Tokens", "--blocked-by", old, "--ref", "amends=" + lexer);
        claim(scope);
        resolve(scope);
        claim(syntax);
        ok("ticket", "withdraw", old, "--revision", String.valueOf(revision(old)), "--reason", "Obsolete.");

        var md = run("list", "--all", "--format", "md");

        assertEquals(0, md.exit(), md.stderr());
        assertEquals("""
                | field | value |
                | ----- | ----- |
                | total | 7     |

                ## documents

                | handle      | revision | type/kind       | status/state       | title   | refs          | labels |
                | ----------- | -------- | --------------- | ------------------ | ------- | ------------- | ------ |
                | MAP-0001    | 1        |    map/         |    active/         | Parser  |               |        |
                | TICKET-0001 | 3        | ticket/errand   |  resolved/         | Scope   |               |        |
                | TICKET-0002 | 1        | ticket/research |      open/frontier | Lexer   | (TICKET-0001) |        |
                | TICKET-0003 | 2        | ticket/grilling |   claimed/         | Syntax  |               |        |
                | TICKET-0004 | 1        | ticket/errand   |      open/blocked  | Grammar | TICKET-0003   |        |
                | TICKET-0005 | 2        | ticket/errand   | withdrawn/         | Old     |               |        |
                | TICKET-0006 | 1        | ticket/errand   |      open/frontier | Tokens  | [TICKET-0005] |        |

                """, md.stdout());
    }

    @Test
    void aTargetWhoseFileIsGoneIsUnresolved() throws IOException {
        var m = map("Parser");
        var gone = ticket(m, "errand", "Scope");
        ticket(m, "errand", "Grammar", "--blocked-by", gone);
        Files.delete(file(gone));

        var out = run("list", "--format", "md").stdout();

        assertTrue(out.contains("| Grammar | /TICKET-0001/ |"), out);
        assertTrue(out.contains("|   open/blocked |"), out);
    }

    @Test
    @SuppressWarnings("unchecked")
    void theJsonStaysAsItWas() {
        ticket(map("Parser"), "errand", "Grammar");

        var first = ((List<Map<String, Object>>) ok("list").get("documents")).get(0);

        assertEquals(List.of("id", "handle", "type", "title", "status", "path"), List.copyOf(first.keySet()));
    }
}
