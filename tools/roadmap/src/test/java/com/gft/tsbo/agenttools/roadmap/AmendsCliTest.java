package com.gft.tsbo.agenttools.roadmap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.testing.CliHarness;
import java.io.IOException;
import java.nio.file.Files;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * What a ticket declares to amend, and the tickets that amend the same one (Open tickets that amend a Task's inputs
 * items 12 and 13).
 */
class AmendsCliTest extends RoadmapFixture {

    private static final String NONE = "--amends-none";

    private String map;
    private String old;

    @BeforeEach
    void setUp() {
        map = map("Parser");
        old = ticket(map, "research", "Old");
    }

    private String[] creating(String kind, String... more) {
        var args = new ArrayList<>(List.of("ticket", "create", "--map", map, "--kind", kind, "--title", "New",
                "--question", "What?"));
        args.addAll(List.of(more));
        return args.toArray(String[]::new);
    }

    private String[] updating(String ticket, String... more) {
        var args = new ArrayList<>(List.of("ticket", "update", ticket, "--revision",
                String.valueOf(revision(ticket))));
        args.addAll(List.of(more));
        return args.toArray(String[]::new);
    }

    private String amending(String title, String... more) {
        var args = new ArrayList<>(List.of("--ref", "amends=" + old));
        args.addAll(List.of(more));
        return ticket(map, "grilling", title, args.toArray(String[]::new));
    }

    private List<String> rels(String ticket) {
        return refs(ticket).stream().map(r -> r.get("rel") + "=" + r.get("handle")).toList();
    }

    private boolean none(String ticket) {
        return Boolean.TRUE.equals(frontmatter(ticket).get("amends-none"));
    }

    private void claim(String ticket) {
        ok("claim", ticket, "--revision", String.valueOf(revision(ticket)));
    }

    private void resolve(String ticket, String... more) {
        claim(ticket);
        var args = new ArrayList<>(List.of("ticket", "resolve", ticket, "--revision",
                String.valueOf(revision(ticket)), "--resolution", "So.", "--gist", "So."));
        args.addAll(List.of(more));
        ok(args.toArray(String[]::new));
    }

    /** An open ticket without a declaration, as one written before the rule. */
    private String undeclared(String kind) throws IOException {
        var ticket = ticket(map, kind, "Undeclared");
        var path = file(ticket);
        Files.writeString(path, Files.readString(path).replace("amends-none: true\n", ""));
        ok("reindex");
        assertFalse(none(ticket));
        return ticket;
    }

    @SuppressWarnings("unchecked")
    private List<String> lint() {
        return ((List<Map<String, Object>>) run("lint").jsonObject().get("issues")).stream()
                .map(i -> i.get("severity") + " " + i.get("document") + ": " + i.get("message")).toList();
    }

    @Nested
    class Create {

        @ParameterizedTest
        @ValueSource(strings = {"grilling", "prototype"})
        void aDecidingTicketSaysWhatItAmends(String kind) {
            assertEquals(5, fails("--amends-none", creating(kind)));
            assertEquals(5, fails("--ref amends=<ticket>", creating(kind, "--ref", "derives-from=" + old)));
            assertEquals(2, ((Number) ok("list").get("total")).intValue(), "nothing written");

            var none = (String) ok(creating(kind, NONE)).get("handle");
            var amending = (String) ok(creating(kind, "--ref", "amends=" + old)).get("handle");

            assertTrue(none(none));
            assertFalse(frontmatter(amending).containsKey("amends-none"));
            assertEquals(2, fails("--amends-none", creating(kind, NONE, "--ref", "amends=" + old)));
        }

        @Test
        void theOtherKindsNeedNoDeclarationAndTakeNoNone() {
            OtherOwnersModule.document("T-0001", "T-01M7MWR2BA5AAF4ZFV9R4MQZ5K", "task", "open", 1);
            ok(creating("research"));
            ok(creating("research", "--ref", "amends=" + old));
            ok(creating("errand", "--driver", "agent"));
            ok(creating("detail", "--tasks", "T-0001"));

            assertEquals(5, fails("only a grilling or prototype", creating("research", NONE)));
            assertEquals(5, fails("only a grilling or prototype", creating("errand", "--driver", "agent", NONE)));
            assertEquals(5, fails("only a grilling or prototype", creating("detail", "--tasks", "T-0001", NONE)));
        }

        @Test
        void falseIsNoAnswer() {
            assertEquals(2, fails(null, creating("grilling", "--no-amends-none")));
        }
    }

    @Nested
    class Update {

        @Test
        void declaresAnOldTicketEitherWayAlsoWhileClaimed() throws IOException {
            var a = undeclared("grilling");
            ok(updating(a, NONE));
            assertTrue(none(a));
            assertTrue(Files.readString(file(a)).contains("ticket update content {amends-none} — updated"));

            var b = undeclared("prototype");
            claim(b);
            ok(updating(b, NONE));
            assertTrue(none(b));
        }

        @Test
        void aNewAnswerReplacesTheOldOne() {
            var a = ticket(map, "grilling", "A", NONE, "--ref", "derives-from=" + old);

            ok(updating(a, "--ref", "amends=" + old, "--ref", "derives-from=" + old));
            assertFalse(frontmatter(a).containsKey("amends-none"));

            ok(updating(a, NONE));
            assertTrue(none(a));
            assertEquals(List.of("part-of=" + map, "derives-from=" + old), rels(a));

            assertEquals(2, fails(NONE, updating(a, NONE, "--ref", "amends=" + old)));
        }

        @Test
        void aDeclarationIsNotLost() {
            var a = amending("A");

            assertEquals(5, fails("does not say what it amends", updating(a, "--ref", "derives-from=" + old)));
            ok(updating(a, "--ref", "derives-from=" + old, NONE));
            assertEquals(List.of("part-of=" + map, "derives-from=" + old), rels(a));
            ok(updating(a, "--title", "B"));
            assertTrue(none(a), "other changes keep it");
        }

        @Test
        void theKindDecidesWhetherOneIsNeeded() {
            var a = ticket(map, "grilling", "A");
            ok(updating(a, "--kind", "prototype"));
            assertTrue(none(a));

            ok(updating(a, "--kind", "research"));
            assertFalse(frontmatter(a).containsKey("amends-none"));
            assertEquals(5, fails("only a grilling or prototype", updating(a, NONE)));

            assertEquals(5, fails("does not say what it amends", updating(a, "--kind", "grilling")));
            ok(updating(a, "--kind", "grilling", NONE));
            assertTrue(none(a));
        }

        @Test
        void aTicketThatNeverHadOneIsStillChanged() throws IOException {
            var a = undeclared("grilling");

            ok(updating(a, "--title", "Renamed", "--ref", "derives-from=" + old));

            assertFalse(none(a));
            assertEquals(5, fails("does not say what it amends", updating(a, "--kind", "prototype")));
        }

        @Test
        void becomingADetailTicketDropsIt() {
            OtherOwnersModule.document("T-0001", "T-01M7MWR2BA5AAF4ZFV9R4MQZ5K", "task", "open", 1);
            var a = ticket(map, "grilling", "A");
            resolve(a);

            ok(updating(a, "--kind", "detail", "--tasks", "T-0001"));

            assertFalse(frontmatter(a).containsKey("amends-none"));
        }
    }

    @Test
    void resolvingWithAnAmendsRefReplacesNone() {
        var a = ticket(map, "grilling", "A");
        var b = ticket(map, "grilling", "B");

        resolve(a, "--ref", "amends=" + old);
        resolve(b, "--ref", "derives-from=" + old);

        assertFalse(frontmatter(a).containsKey("amends-none"));
        assertTrue(none(b));
        assertEquals(List.of(), lint());
    }

    @Nested
    class Lint {

        private static final String WARNING = ": The ticket does not say what it amends";

        @Test
        void warnsAboutAnUndecidedTicketWithoutADeclaration() throws IOException {
            var a = undeclared("grilling");
            amending("Declared");

            assertTrue(lint().stream().anyMatch(i -> i.startsWith("warning " + a + WARNING)), lint().toString());
            assertEquals(1, lint().size());

            claim(a);
            assertEquals(1, lint().size(), "claimed too");
            ok("ticket", "resolve", a, "--revision", String.valueOf(revision(a)), "--resolution", "So.", "--gist",
                    "So.");
            assertEquals(List.of(), lint());
        }

        @Test
        void refusesNoneBesideAnAmendsRefOrOnAnotherKind() throws IOException {
            var a = amending("A");
            handSet(a, "amends-none", "true");
            handSet(old, "amends-none", "true");

            var issues = lint();

            assertTrue(issues.stream().anyMatch(i -> i.startsWith("error " + a + ": amends-none stands beside")),
                    issues.toString());
            assertTrue(issues.stream().anyMatch(i -> i.startsWith("error " + old + ": only a grilling")),
                    issues.toString());
        }
    }

    @Nested
    class TheSameOne {

        @SuppressWarnings("unchecked")
        private List<Map<String, Object>> also(Map<String, Object> response) {
            return (List<Map<String, Object>>) response.getOrDefault("also-amending", List.of());
        }

        private List<Object> handles(Map<String, Object> response) {
            return also(response).stream().map(i -> i.get("handle")).toList();
        }

        @SuppressWarnings("unchecked")
        private Map<String, Object> onFrontier(String ticket) {
            var maps = (List<Map<String, Object>>) ok("frontier", map).get("maps");
            return ((List<Map<String, Object>>) maps.get(0).get("tickets")).stream()
                    .filter(t -> ticket.equals(t.get("handle"))).findFirst().orElseThrow();
        }

        @Test
        void isListedByAllFourCommands() {
            var other = ticket(map, "research", "Other");
            ticket(map, "grilling", "Elsewhere", "--ref", "amends=" + other);
            var a = amending("A", "--ref", "amends=" + other);
            var b = amending("B");
            resolve(old);
            resolve(other);
            ok("ticket", "withdraw", "TICKET-0003", "--revision", "1", "--reason", "Gone.");

            var expected = List.of(Map.of("handle", b, "title", "B", "status", "open", "amends", List.of(old)));
            assertEquals(expected, also(ok("ticket", "show", a)));
            assertEquals(expected, also(onFrontier(a)));
            assertEquals(a, ok("next", map).get("handle"));
            assertEquals(expected, also(ok("next", map)));
            assertEquals(expected, also(ok("claim", a, "--revision", "1")));
            assertEquals("claimed", also(ok("next", map, "--claim")).get(0).get("status"));
            assertFalse(ok("ticket", "show", old).containsKey("also-amending"));
        }

        @Test
        void onlyUndecidedOnesAndThoseDecidedSinceCount() {
            var before = amending("Before");
            var since = amending("Since");
            var withdrawn = amending("Withdrawn");
            var ruledOut = amending("Ruled out");
            resolve(before);
            cli.at(CliHarness.NOW.plus(Duration.ofMinutes(5)));
            var a = amending("A");
            cli.at(CliHarness.NOW.plus(Duration.ofMinutes(10)));
            resolve(since);
            ok("ticket", "withdraw", withdrawn, "--revision", "1", "--reason", "Gone.");
            ok("rule-out", ruledOut, "--revision", "1", "--reason", "Beyond.");

            assertEquals(List.of(since), handles(ok("ticket", "show", a)));
            assertEquals(List.of(since), handles(onFrontier(a)));
            assertEquals(List.of(), handles(ok("ticket", "show", since)), "a decided ticket lists none");
        }

        @Test
        void aBlockerIsListedToo() {
            var a = amending("A");
            var b = amending("B", "--blocked-by", a);

            assertEquals(List.of(a), handles(ok("ticket", "show", b)));
        }

        @Test
        void readsAsMarkdown() {
            resolve(old);
            var a = amending("A");
            amending("Later one");

            for (var args : List.of(new String[] {"ticket", "show", a}, new String[] {"frontier", map},
                    new String[] {"next", map}, new String[] {"claim", a, "--revision", "1"})) {
                var md = new ArrayList<>(List.of(args));
                md.addAll(List.of("--format", "md"));
                var out = run(md.toArray(String[]::new)).stdout();
                assertTrue(out.contains("also-amending") && out.contains("Later one"), out);
            }
        }
    }
}
