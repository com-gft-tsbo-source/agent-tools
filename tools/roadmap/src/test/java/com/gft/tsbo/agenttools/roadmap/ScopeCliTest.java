package com.gft.tsbo.agenttools.roadmap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Scoping a Roadmap with {@code at-roadmap} (The roadmap contract items 6, 8, 12 and 14; Detailing the roadmap scope
 * commands): {@code rule-out}, {@code ticket withdraw}, {@code reach} and {@code graph}.
 */
class ScopeCliTest extends RoadmapFixture {

    Map<String, Object> claim(String ticket, String... more) {
        var args = new java.util.ArrayList<>(List.of("claim", ticket, "--revision", String.valueOf(revision(ticket))));
        args.addAll(List.of(more));
        return ok(args.toArray(String[]::new));
    }

    Map<String, Object> ruleOut(String ticket, String reason) {
        return ok("rule-out", ticket, "--revision", String.valueOf(revision(ticket)), "--reason", reason);
    }

    Map<String, Object> withdraw(String ticket, String reason) {
        return ok("ticket", "withdraw", ticket, "--revision", String.valueOf(revision(ticket)), "--reason", reason);
    }

    Map<String, Object> reach(String map) {
        asHuman();
        return ok("reach", map, "--revision", String.valueOf(revision(map)));
    }

    void asHuman() {
        cli.environment().set("AGENT_TOOLS_COMMON_AUTHOR", "human:tsbo");
    }

    String text(String handle) throws IOException {
        return Files.readString(file(handle));
    }

    String body(String handle) {
        return (String) (handle.startsWith("MAP") ? ok("show", handle) : ok("ticket", "show", handle)).get("body");
    }

    @SuppressWarnings("unchecked")
    List<Object> frontierHandles() {
        var maps = (List<Map<String, Object>>) ok("frontier").get("maps");
        return maps.stream().flatMap(m -> ((List<Map<String, Object>>) m.get("tickets")).stream())
                .map(t -> t.get("handle")).toList();
    }

    @Nested
    class RuleOut {

        @Test
        void movesAnOpenTicketOutOfScopeWithItsReason() throws IOException {
            var m = map("Analysis");
            var t = ticket(m, "grilling", "Caching");

            var written = ruleOut(t, "Caching waits for the next Roadmap.");

            assertEquals("out-of-scope", written.get("status"));
            assertEquals(2L, written.get("revision"));
            assertEquals("Caching waits for the next Roadmap.", frontmatter(t).get("reason"));
            assertTrue(text(t).contains("r2 agent:meta [open → out-of-scope] rule-out content — ruled out: Caching "
                    + "waits for the next Roadmap."), text(t));
            assertTrue(body(m).contains("Caching waits for the next Roadmap."), body(m));
            assertEquals(5, fails("out-of-scope", "rule-out", t, "--revision", "2", "--reason", "Again."));
        }

        @Test
        void endsTheLeaseOfAClaimedTicketOfItsRun() throws IOException {
            var m = map("Analysis");
            var t = ticket(m, "grilling", "Caching");
            claim(t, "--run", "RUN-0001");

            assertEquals(4, fails("RUN-0001", "rule-out", t, "--revision", "2", "--reason", "Later.", "--run",
                    "RUN-0002"));
            var written = ok("rule-out", t, "--revision", "2", "--reason", "Later.", "--run", "RUN-0001");

            assertEquals("out-of-scope", written.get("status"));
            var fm = frontmatter(t);
            assertFalse(fm.containsKey("run"), fm.toString());
            assertFalse(fm.containsKey("lease-until"), fm.toString());
            assertFalse(fm.containsKey("claimed"), fm.toString());
            assertTrue(text(t).contains("r3 agent:meta run RUN-0001 [claimed → out-of-scope] rule-out content — "
                    + "ruled out: Later."), text(t));
        }

        @Test
        void refusesABlankReasonAStaleRevisionAndAMap() {
            var m = map("Analysis");
            var t = ticket(m, "grilling", "Caching");

            assertEquals(2, fails("--reason", "rule-out", t, "--revision", "1", "--reason", " "));
            assertEquals(4, fails(null, "rule-out", t, "--revision", "7", "--reason", "Later."));
            assertEquals(2, fails("reach", "rule-out", m, "--revision", "1", "--reason", "Later."));
            assertEquals("open", frontmatter(t).get("status"));
        }

        @Test
        void closesTheBlockerWithoutListingIt() {
            var m = map("Analysis");
            var a = ticket(m, "grilling", "Caching");
            var b = ticket(m, "grilling", "Eviction", "--blocked-by", a);

            ruleOut(a, "Later.");

            assertEquals(List.of(b), frontierHandles());
            @SuppressWarnings("unchecked")
            var maps = (List<Map<String, Object>>) ok("frontier").get("maps");
            @SuppressWarnings("unchecked")
            var item = ((List<Map<String, Object>>) maps.get(0).get("tickets")).get(0);
            assertEquals(List.of(), item.get("blocked-by"));
        }
    }

    @Nested
    class Withdraw {

        @Test
        void withdrawsAnOpenTicketOutOfEveryGeneratedSection() throws IOException {
            var m = map("Analysis");
            var a = ticket(m, "grilling", "Caching");
            var b = ticket(m, "grilling", "Eviction", "--blocked-by", a);

            var written = withdraw(a, "The parser decision made it obsolete.");

            assertEquals("withdrawn", written.get("status"));
            assertEquals("The parser decision made it obsolete.", frontmatter(a).get("reason"));
            assertTrue(text(a).contains("r2 agent:meta [open → withdrawn] ticket withdraw content — withdrawn: The "
                    + "parser decision made it obsolete."), text(a));
            assertFalse(body(m).contains("obsolete"), body(m));
            assertFalse(body(m).contains("Caching"), body(m));
            assertEquals(1L, ok("list", "--type", "ticket").get("total"));
            assertEquals(2L, ok("list", "--type", "ticket", "--all").get("total"));
            assertEquals(List.of(b), frontierHandles());
            assertEquals(5, fails("withdrawn", "ticket", "withdraw", a, "--revision", "2", "--reason", "Again."));
        }

        @Test
        void refusesAClaimedTicketAndABlankReason() {
            var m = map("Analysis");
            var t = ticket(m, "grilling", "Caching");

            assertEquals(2, fails("--reason", "ticket", "withdraw", t, "--revision", "1", "--reason", ""));
            claim(t);
            assertEquals(5, fails("claimed", "ticket", "withdraw", t, "--revision", "2", "--reason", "Obsolete."));
            assertEquals("claimed", frontmatter(t).get("status"));
        }
    }

    @Nested
    class Reach {

        @Test
        void refusesAnAgent() {
            var m = map("Analysis");

            assertEquals(5, fails("human decision", "reach", m, "--revision", "1"));
            assertEquals("active", frontmatter(m).get("status"));
        }

        @Test
        void reachesTheMapLeavingItsOpenTicketsFrozen() throws IOException {
            var m = map("Analysis");
            var a = ticket(m, "grilling", "Caching");
            var b = ticket(m, "grilling", "Eviction");
            ruleOut(b, "Later.");

            var written = reach(m);

            assertEquals("reached", written.get("status"));
            assertEquals(2L, written.get("revision"));
            assertEquals(List.of(a), written.get("left-open"));
            assertTrue(text(m).contains("r2 human:tsbo [active → reached] reach lifecycle — reached"), text(m));
            assertEquals(5, fails("reached", "update", m, "--revision", "2", "--notes", "More."));
            assertEquals(5, fails("reached", "log", m, "--message", "More."));
            assertEquals(5, fails("reached", "reach", m, "--revision", "2"));
        }

        @Test
        void refusesAMapWithAClaimedTicket() {
            var m = map("Analysis");
            var t = ticket(m, "grilling", "Caching");
            claim(t);

            asHuman();
            assertEquals(5, fails(t, "reach", m, "--revision", "1"));
            assertEquals("active", frontmatter(m).get("status"));
        }

        @Test
        void unblocksTheTicketsWaitingForTheMap() {
            var first = map("Analysis");
            var second = map("Target");
            var t = ticket(second, "grilling", "Layers", "--blocked-by", first);
            assertEquals(10, run("frontier").exit());

            reach(first);

            assertEquals(List.of(t), frontierHandles());
            assertEquals(List.of(t), reach(second).get("left-open"));
        }
    }

    @Nested
    class GraphOfMaps {

        String graph(String... args) {
            var all = new java.util.ArrayList<>(List.of("graph", "--format", "text"));
            all.addAll(List.of(args));
            var run = run(all.toArray(String[]::new));
            assertEquals(0, run.exit(), run.stderr());
            return run.stdout();
        }

        /** The Mermaid id of the node labelled {@code label}. */
        static String id(String mermaid, String label) {
            var m = Pattern.compile("(n\\d+)[\\[{(]+\"" + Pattern.quote(label) + "\"").matcher(mermaid);
            assertTrue(m.find(), () -> label + " not in\n" + mermaid);
            return m.group(1);
        }

        static boolean classed(String mermaid, String node, String css) {
            return mermaid.lines().anyMatch(l -> l.matches("\\s*class .*\\b" + node + "\\b.* " + css));
        }

        @Test
        void drawsEachActiveMapAsASubgraphWithItsTicketsByStatus() {
            var m = map("Analysis");
            var a = ticket(m, "grilling", "Caching");
            var b = ticket(m, "grilling", "Eviction", "--blocked-by", a);
            var c = ticket(m, "research", "Parsers");
            var d = ticket(m, "grilling", "Logging");
            var e = ticket(m, "grilling", "Metrics");
            claim(c);
            ruleOut(d, "Later.");
            withdraw(e, "Obsolete.");

            var mermaid = graph();

            assertTrue(mermaid.contains("subgraph s0[\"MAP-0001: Analysis\"]"), mermaid);
            var mapNode = id(mermaid, "MAP-0001");
            assertTrue(mermaid.contains(mapNode + "{{\"MAP-0001\"}}"), mermaid);
            var na = id(mermaid, a + ": Caching");
            var nb = id(mermaid, b + ": Eviction");
            assertTrue(classed(mermaid, na, "open") && classed(mermaid, na, "frontier"), mermaid);
            assertTrue(classed(mermaid, nb, "open") && !classed(mermaid, nb, "frontier"), mermaid);
            assertTrue(classed(mermaid, id(mermaid, c + ": Parsers"), "claimed"), mermaid);
            assertTrue(classed(mermaid, id(mermaid, d + ": Logging"), "out_of_scope"), mermaid);
            assertFalse(mermaid.contains("Metrics"), mermaid);
            assertTrue(mermaid.contains(nb + " --> " + na), mermaid);
            assertFalse(mermaid.contains("classDef reached"), mermaid);

            var all = graph("--all");
            assertTrue(classed(all, id(all, e + ": Metrics"), "withdrawn"), all);
        }

        @Test
        void drawsReachedMapsWithAllOrWhenNamed() {
            var first = map("Analysis");
            var second = map("Target");
            var a = ticket(first, "grilling", "Caching");
            resolve(a);
            var t = ticket(second, "grilling", "Layers", "--blocked-by", first);
            reach(first);

            var active = graph();
            assertFalse(active.contains("subgraph s0[\"MAP-0001: Analysis\"]"), active);
            var stub = id(active, first);
            assertTrue(classed(active, stub, "stub"), active);
            assertTrue(active.contains(id(active, t + ": Layers") + " --> " + stub), active);
            assertTrue(classed(active, id(active, t + ": Layers"), "frontier"), active);

            var all = graph("--all");
            var mapNode = id(all, "MAP-0001");
            assertTrue(classed(all, mapNode, "reached"), all);
            assertTrue(classed(all, id(all, a + ": Caching"), "resolved"), all);
            assertTrue(all.contains(id(all, t + ": Layers") + " --> " + mapNode), all);

            var one = graph(first);
            assertTrue(classed(one, id(one, "MAP-0001"), "reached"), one);
            assertFalse(one.contains("Layers"), one);
        }

        @Test
        void drawsAmendsAsADottedLabelledEdgeAndMissingTargets() throws IOException {
            var m = map("Analysis");
            var a = ticket(m, "grilling", "Caching");
            var b = ticket(m, "grilling", "Caching again", "--ref", "amends=" + a);
            var c = ticket(m, "grilling", "Eviction", "--blocked-by", a);
            Files.delete(file(a));
            ok("reindex");

            var mermaid = graph(m);

            var nb = id(mermaid, b + ": Caching again");
            var stub = id(mermaid, a);
            assertTrue(mermaid.contains(nb + " -.->|\"amends\"| " + stub), mermaid);
            assertTrue(mermaid.contains(id(mermaid, c + ": Eviction") + " --> " + stub), mermaid);
            assertTrue(classed(mermaid, stub, "stub") && classed(mermaid, stub, "missing"), mermaid);
        }

        @Test
        void takesStyleOverridesFromTheConfig() throws IOException {
            var m = map("Analysis");
            ticket(m, "grilling", "Caching");
            Files.writeString(ws.resolve(".agent-tools/config.yaml"),
                    "common:\n  graph:\n    styles:\n      frontier: \"fill:#000000\"\n");

            assertTrue(graph().contains("classDef frontier fill:#000000"), graph());
        }

        @Test
        void printsFencedMarkdown() {
            map("Analysis");

            var md = run("graph", "--format", "md");

            assertEquals(0, md.exit(), md.stderr());
            assertTrue(md.stdout().startsWith("```mermaid\nflowchart LR\n"), md.stdout());
        }

        void resolve(String ticket) {
            claim(ticket);
            ok("ticket", "resolve", ticket, "--revision", String.valueOf(revision(ticket)), "--resolution",
                    "We decided.", "--gist", "Decided.");
        }
    }

    @Nested
    class Markdown {

        @Test
        void printsEachNewWriteReadably() {
            var m = map("Analysis");
            var a = ticket(m, "grilling", "Caching");
            var b = ticket(m, "grilling", "Eviction");
            var c = ticket(m, "grilling", "Logging");

            var ruled = run("rule-out", a, "--revision", "1", "--reason", "Later.", "--format", "md");
            var withdrawn = run("ticket", "withdraw", b, "--revision", "1", "--reason", "Obsolete.", "--format", "md");
            asHuman();
            var reached = run("reach", m, "--revision", "1", "--format", "md");

            for (var r : List.of(ruled, withdrawn, reached)) {
                assertEquals(0, r.exit(), r.stderr());
            }
            assertTrue(ruled.stdout().contains("out-of-scope"), ruled.stdout());
            assertTrue(withdrawn.stdout().contains("withdrawn"), withdrawn.stdout());
            assertTrue(reached.stdout().contains("reached"), reached.stdout());
            assertTrue(reached.stdout().contains(c), reached.stdout());
        }
    }
}
