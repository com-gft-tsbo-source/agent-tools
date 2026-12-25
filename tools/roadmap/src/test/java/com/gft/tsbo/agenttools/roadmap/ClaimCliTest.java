package com.gft.tsbo.agenttools.roadmap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.domain.Timestamps;
import com.gft.tsbo.agenttools.common.testing.CliHarness;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Working through a Map with {@code at-roadmap} (The roadmap contract items 7, 10, 11, 13 and 14; Detailing the
 * roadmap claiming commands): {@code frontier}, {@code next}, {@code claim}, {@code ticket resolve}, {@code log},
 * {@code release} and {@code recover}.
 */
class ClaimCliTest extends RoadmapFixture {

    static final Instant NOW = CliHarness.NOW;

    Map<String, Object> claim(String ticket, String... more) {
        var args = new java.util.ArrayList<>(List.of("claim", ticket, "--revision", String.valueOf(revision(ticket))));
        args.addAll(List.of(more));
        return ok(args.toArray(String[]::new));
    }

    Map<String, Object> resolve(String ticket, String gist) {
        return ok("ticket", "resolve", ticket, "--revision", String.valueOf(revision(ticket)), "--resolution",
                "We decided: " + gist, "--gist", gist);
    }

    /** The data of the single {@code stopped} line, checked to exit with {@code exit}. */
    @SuppressWarnings("unchecked")
    Map<String, Object> stopped(int exit, String... args) {
        var run = run(args);
        assertEquals(exit, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        var data = run.events().get(0).get("data");
        return data == null ? Map.of() : (Map<String, Object>) data;
    }

    @SuppressWarnings("unchecked")
    static List<Map<String, Object>> maps(Map<String, Object> frontier) {
        return (List<Map<String, Object>>) frontier.get("maps");
    }

    @SuppressWarnings("unchecked")
    static List<Map<String, Object>> tickets(Map<String, Object> group) {
        return (List<Map<String, Object>>) group.get("tickets");
    }

    static List<Object> handles(List<Map<String, Object>> items) {
        return items.stream().map(i -> i.get("handle")).toList();
    }

    static String at(Duration after) {
        return Timestamps.format(NOW.plus(after));
    }

    String text(String handle) throws IOException {
        return Files.readString(file(handle));
    }

    @Nested
    class Frontier {

        @Test
        void listsTheTakeableTicketsPerMapInCreationOrder() {
            var first = map("Analysis");
            var second = map("Target");
            var a = ticket(second, "grilling", "Scope");
            var b = ticket(first, "research", "Parsers");
            var c = ticket(first, "errand", "Inventory", "--driver", "human");

            var frontier = ok("frontier");

            assertEquals(List.of(first, second), handles(maps(frontier)));
            assertEquals("Analysis", maps(frontier).get(0).get("title"));
            assertEquals(List.of(b, c), handles(tickets(maps(frontier).get(0))));
            assertEquals(List.of(a), handles(tickets(maps(frontier).get(1))));
            var parsers = tickets(maps(frontier).get(0)).get(0);
            assertEquals("Parsers", parsers.get("title"));
            assertEquals("research", parsers.get("kind"));
            assertEquals("agent", parsers.get("driver"));
            assertEquals(first, parsers.get("map"));
            assertEquals("human", tickets(maps(frontier).get(0)).get(1).get("driver"));
            assertEquals(List.of(a), handles(tickets(maps(ok("frontier", second)).get(0))));
        }

        @Test
        void namesTheResolvedTicketsThatBlockedATicketWithTheirGist() {
            var m = map("Parser");
            var a = ticket(m, "grilling", "Grammar");
            var b = ticket(m, "research", "Libraries", "--blocked-by", a);

            assertEquals(List.of(a), handles(tickets(maps(ok("frontier")).get(0))));
            claim(a);
            resolve(a, "PEG");

            var entry = tickets(maps(ok("frontier")).get(0)).get(0);
            assertEquals(b, entry.get("handle"));
            assertEquals(List.of(Map.of("handle", a, "gist", "PEG")), entry.get("blocked-by"));
        }

        @Test
        void countsARuledOutOrWithdrawnBlockerAsClosedWithoutListingIt() throws IOException {
            var m = map("Parser");
            var a = ticket(m, "grilling", "Macros");
            var b = ticket(m, "grilling", "Plugins");
            var c = ticket(m, "grilling", "Syntax", "--blocked-by", a, "--blocked-by", b);
            handSet(a, "status", "out-of-scope", "reason", "Later.");
            handSet(b, "status", "withdrawn", "reason", "Obsolete.");

            var entry = tickets(maps(ok("frontier")).get(0)).get(0);

            assertEquals(c, entry.get("handle"));
            assertEquals(List.of(), entry.get("blocked-by"));
        }

        @Test
        void takesAMissingTargetAsOpen() throws IOException {
            var m = map("Parser");
            var a = ticket(m, "grilling", "Grammar");
            var b = ticket(m, "grilling", "Lexer", "--blocked-by", a);
            Files.delete(file(a));
            ok("reindex");

            @SuppressWarnings("unchecked")
            var blocked = (List<Map<String, Object>>) stopped(10, "frontier").get("blocked");

            assertEquals(List.of(b), handles(blocked));
            assertEquals(List.of(a), blocked.get(0).get("open-blockers"));
        }
    }

    @Nested
    class Stops {

        @Test
        void isDoneWhenTheMapIsReachedOrNoMapIsActive() throws IOException {
            stopped(11, "frontier");
            var m = map("Parser");
            ticket(m, "grilling", "Grammar");
            handSet(m, "status", "reached");

            stopped(11, "frontier", m);
            stopped(11, "frontier");
            stopped(11, "next", m);
        }

        @Test
        void isBusyWhileATicketIsClaimed() {
            var m = map("Parser");
            var a = ticket(m, "grilling", "Grammar");
            ticket(m, "grilling", "Lexer", "--blocked-by", a);
            claim(a);

            assertEquals(List.of(a), stopped(14, "frontier").get("claimed"));
            assertEquals(List.of(a), stopped(14, "frontier", m).get("claimed"));
            assertEquals(List.of(a), stopped(14, "next", "--claim").get("claimed"));
        }

        @Test
        void isBusyWhenATicketWaitsThroughAChainForAClaimedOneElsewhere() {
            var first = map("Analysis");
            var second = map("Target");
            var third = map("Later");
            var a = ticket(first, "grilling", "Inventory");
            var b = ticket(third, "grilling", "Survey", "--blocked-by", a);
            ticket(second, "grilling", "Scope", "--blocked-by", b);
            claim(a);

            assertEquals(List.of(a), stopped(14, "frontier", second).get("claimed"));
        }

        @Test
        void waitsForTheHumanWhenNothingIsOpen() {
            var m = map("Parser");
            var a = ticket(m, "grilling", "Grammar");
            claim(a);
            resolve(a, "PEG");

            assertEquals(List.of(), stopped(10, "frontier", m).get("blocked"));
            assertEquals(List.of(), stopped(10, "frontier").get("blocked"));
            stopped(10, "next");
        }

        @Test
        void waitsForTheHumanWhenTicketsAreBlockedOnlyFromOutsideTheMap() {
            var first = map("Analysis");
            var second = map("Target");
            var a = ticket(first, "grilling", "Inventory");
            var b = ticket(second, "grilling", "Scope", "--blocked-by", a);

            @SuppressWarnings("unchecked")
            var blocked = (List<Map<String, Object>>) stopped(10, "frontier", second).get("blocked");

            assertEquals(List.of(Map.of("handle", b, "open-blockers", List.of(a))), blocked);
            assertEquals(List.of(first), handles(maps(ok("frontier"))));
        }
    }

    @Nested
    class Next {

        @Test
        void showsTheFirstFrontierTicketWithoutClaimingIt() {
            var m = map("Parser");
            var a = ticket(m, "grilling", "Grammar");
            ticket(m, "grilling", "Lexer");

            var next = ok("next");

            assertEquals(a, next.get("handle"));
            assertEquals("human", next.get("driver"));
            assertEquals("open", frontmatter(a).get("status"));
        }

        @Test
        void claimsItWithClaim() {
            var m = map("Parser");
            var a = ticket(m, "grilling", "Grammar");

            @SuppressWarnings("unchecked")
            var fm = (Map<String, Object>) ok("next", "--claim", "--run", "RUN-0001").get("frontmatter");

            assertEquals(a, fm.get("handle"));
            assertEquals("claimed", fm.get("status"));
            assertEquals("RUN-0001", fm.get("run"));
            assertEquals(at(Duration.ZERO), fm.get("claimed"));
            assertEquals(at(Duration.ofMinutes(240)), fm.get("lease-until"));
        }

        @Test
        void takesATicketOfALaterMapWhileTheFirstMapWaitsForIt() {
            var first = map("Target");
            var second = map("Analysis");
            var b = ticket(second, "research", "Inventory");
            ticket(first, "grilling", "Scope", "--blocked-by", b);

            assertEquals(b, ok("next").get("handle"));
            assertEquals(b, ok("next", "--claim").get("handle"));
            stopped(14, "next", first);
        }
    }

    @Nested
    class Claim {

        @Test
        void claimsATakeableTicketForTheLeaseOfItsKind() throws IOException {
            var m = map("Parser");
            var a = ticket(m, "errand", "Inventory");

            var claimed = claim(a, "--run", "RUN-0001");

            assertEquals("claimed", claimed.get("status"));
            assertEquals(2L, claimed.get("revision"));
            assertEquals(at(Duration.ofMinutes(120)), frontmatter(a).get("lease-until"));
            assertTrue(text(a).contains("run RUN-0001 [open → claimed] claim lifecycle — claimed"), text(a));
        }

        @Test
        void refusesATicketOffTheFrontierWithTheReasons() {
            var m = map("Parser");
            var a = ticket(m, "grilling", "Grammar");
            var b = ticket(m, "grilling", "Lexer", "--blocked-by", a);

            var run = run("claim", b, "--revision", "1");
            assertEquals(5, run.exit(), run.stderr());
            assertEquals(List.of("blocked by " + a), run.problem().get("reasons"));
            claim(a);
            assertEquals(5, fails("is claimed", "claim", a, "--revision", String.valueOf(revision(a))));
        }

        @Test
        void refusesASecondClaimInOneRun() {
            var m = map("Parser");
            var a = ticket(m, "grilling", "Grammar");
            var b = ticket(m, "grilling", "Lexer");
            claim(a, "--run", "RUN-0001");

            assertEquals(4, fails(a, "claim", b, "--revision", "1", "--run", "RUN-0001"));
            assertEquals("open", frontmatter(b).get("status"));
            claim(b, "--run", "RUN-0002");
        }

        @Test
        void letsARunHoldResearchTicketsBesideAnotherClaim() {
            var m = map("Parser");
            var a = ticket(m, "grilling", "Grammar");
            var r1 = ticket(m, "research", "Libraries");
            var r2 = ticket(m, "research", "Benchmarks");
            claim(r1, "--run", "RUN-0001");
            claim(a, "--run", "RUN-0001");

            assertEquals("claimed", claim(r2, "--run", "RUN-0001").get("status"));
        }

        @Test
        void checksNothingWithoutARun() {
            var m = map("Parser");
            var a = ticket(m, "grilling", "Grammar");
            var b = ticket(m, "grilling", "Lexer");
            claim(a);

            assertEquals("claimed", claim(b).get("status"));
        }

        @Test
        void releasesExpiredLeasesFirst() throws IOException {
            var m = map("Parser");
            var a = ticket(m, "errand", "Inventory");
            var b = ticket(m, "errand", "Survey");
            claim(a, "--run", "RUN-0001");
            cli.at(NOW.plus(Duration.ofHours(3)));

            claim(b, "--run", "RUN-0001");

            assertEquals("open", frontmatter(a).get("status"));
            assertTrue(text(a).contains("[claimed → open] expire lifecycle — released (aborted): lease expired"),
                    text(a));
        }
    }

    @Nested
    class Resolve {

        @Test
        void writesTheResolutionBeforeTheHistoryAndFreezesTheTicket() throws IOException {
            var m = map("Parser");
            var a = ticket(m, "grilling", "Grammar");
            claim(a, "--run", "RUN-0001");

            var resolved = ok("ticket", "resolve", a, "--revision", "2", "--resolution", "A PEG grammar.\n\nNo GLR.",
                    "--gist", "PEG", "--run", "RUN-0001");

            assertEquals("resolved", resolved.get("status"));
            var fm = frontmatter(a);
            assertEquals("PEG", fm.get("gist"));
            assertEquals(at(Duration.ZERO), fm.get("resolved"));
            assertFalse(fm.containsKey("run"));
            assertFalse(fm.containsKey("lease-until"));
            assertFalse(fm.containsKey("claimed"));
            assertTrue(text(a).contains("## Resolution\n\nA PEG grammar.\n\nNo GLR.\n\n## History"), text(a));
            assertTrue(text(a).contains("run RUN-0001 [claimed → resolved] ticket resolve content — resolved"),
                    text(a));
            assertEquals(5, fails("resolved", "ticket", "update", a, "--revision", "3", "--title", "X"));
            assertEquals(5, fails("resolved", "log", a, "--message", "More."));
            assertEquals(0L, ok("lint").get("errors"));
        }

        @Test
        void addsTheGivenRefs() {
            var m = map("Parser");
            var old = ticket(m, "grilling", "Old grammar");
            var a = ticket(m, "grilling", "Grammar");
            claim(a);

            ok("ticket", "resolve", a, "--revision", "2", "--resolution", "PEG.", "--gist", "PEG", "--ref",
                    "amends=" + old);

            assertEquals(List.of("part-of", "amends"), refs(a).stream().map(r -> r.get("rel")).toList());
            assertEquals(List.of(a), ok("ticket", "show", old).get("amended-by"));
        }

        @Test
        void refusesWhatItDoesNotTake() {
            var m = map("Parser");
            var a = ticket(m, "grilling", "Grammar");
            var b = ticket(m, "grilling", "Lexer");

            assertEquals(5, fails("not claimed", "ticket", "resolve", a, "--revision", "1", "--resolution", "R.",
                    "--gist", "G"));
            claim(a, "--run", "RUN-0001");
            assertEquals(4, fails("RUN-0001", "ticket", "resolve", a, "--revision", "2", "--resolution", "R.",
                    "--gist", "G", "--run", "RUN-0002"));
            assertEquals(2, fails("--gist", "ticket", "resolve", a, "--revision", "2", "--resolution", "R.",
                    "--gist", " "));
            assertEquals(2, fails("--map", "ticket", "resolve", a, "--revision", "2", "--resolution", "R.",
                    "--gist", "G", "--ref", "part-of=" + m));
            assertEquals(2, fails("--blocked-by", "ticket", "resolve", a, "--revision", "2", "--resolution", "R.",
                    "--gist", "G", "--ref", "depends-on=" + b));
            assertEquals("claimed", frontmatter(a).get("status"));
        }
    }

    @Nested
    class Log {

        @Test
        void renewsTheLeaseOfAClaimedTicketWithoutARevisionBump() throws IOException {
            var m = map("Parser");
            var a = ticket(m, "grilling", "Grammar");
            claim(a, "--run", "RUN-0001");
            cli.at(NOW.plus(Duration.ofHours(1)));

            var logged = ok("log", a, "--message", "Round 1: the human wants PEG.");

            assertEquals(2L, logged.get("revision"));
            assertEquals(at(Duration.ofMinutes(60 + 240)), frontmatter(a).get("lease-until"));
            assertTrue(text(a).contains("run RUN-0001 log lifecycle — Round 1: the human wants PEG."), text(a));
        }

        @Test
        void renewsAnExpiredLease() {
            var m = map("Parser");
            var a = ticket(m, "research", "Libraries");
            claim(a);
            cli.at(NOW.plus(Duration.ofHours(5)));

            ok("log", a, "--message", "Still reading.");

            assertEquals("claimed", frontmatter(a).get("status"));
            assertEquals(at(Duration.ofMinutes(300 + 120)), frontmatter(a).get("lease-until"));
        }

        @Test
        void logsOnAMapAndAnOpenTicket() throws IOException {
            var m = map("Parser");
            var a = ticket(m, "grilling", "Grammar");

            assertEquals(1L, ok("log", m, "--message", "Fog: macros.").get("revision"));
            ok("log", a, "--message", "Noted.");

            assertTrue(text(m).contains("— Fog: macros."), text(m));
            assertNull(frontmatter(a).get("lease-until"));
        }

        @Test
        void refusesAReachedMap() throws IOException {
            var m = map("Parser");
            handSet(m, "status", "reached");

            assertEquals(5, fails("reached", "log", m, "--message", "Late."));
        }

        @Test
        void refusesHandEditsOfToolFieldsAndKeepsThemVisible() throws IOException {
            var m = map("Parser");
            var a = ticket(m, "grilling", "Grammar");
            var path = file(a);
            Files.writeString(path, Files.readString(path).replace("revision: 1", "revision: 2"));
            var edited = Files.readString(path);

            assertEquals(5, fails("hand edits of Tool fields: revision (recorded '1')", "log", a, "--message",
                    "Round 1."));

            assertEquals(edited, Files.readString(path));
            assertEquals(5, fails("hand edits of Tool fields", "log", a, "--message", "Round 1."));
        }
    }

    @Nested
    class Release {

        @Test
        void returnsTheTicketToOpenCountingOnlyAFailedRun() throws IOException {
            var m = map("Parser");
            var a = ticket(m, "grilling", "Grammar");
            claim(a, "--run", "RUN-0001");

            var released = ok("release", a, "--outcome", "aborted", "--reason", "Session ended.", "--run",
                    "RUN-0001");

            assertEquals("open", released.get("status"));
            assertEquals(0L, frontmatter(a).get("attempts"));
            assertTrue(text(a).contains("run RUN-0001 [claimed → open] release lifecycle — released (aborted): "
                    + "Session ended."), text(a));
            for (int i = 1; i <= 3; i++) {
                claim(a);
                ok("release", a, "--outcome", "failed");
                assertEquals((long) i, frontmatter(a).get("attempts"));
            }
            assertEquals("open", frontmatter(a).get("status"));
        }

        @Test
        void refusesAnOpenTicketAndAnotherRun() {
            var m = map("Parser");
            var a = ticket(m, "grilling", "Grammar");

            assertEquals(5, fails("not claimed", "release", a, "--outcome", "aborted"));
            claim(a, "--run", "RUN-0001");
            assertEquals(4, fails("RUN-0001", "release", a, "--outcome", "aborted", "--run", "RUN-0002"));
        }

        @Test
        void refusesHandEditsOfToolFields() throws IOException {
            var m = map("Parser");
            var a = ticket(m, "grilling", "Grammar");
            claim(a, "--run", "RUN-0001");
            var path = file(a);
            Files.writeString(path, Files.readString(path).replace("revision: 2", "revision: 3"));
            var edited = Files.readString(path);

            assertEquals(5, fails("hand edits of Tool fields: revision (recorded '2')", "release", a, "--outcome",
                    "aborted", "--run", "RUN-0001"));

            assertEquals(edited, Files.readString(path));
        }

        @Test
        void recoverReleasesEveryExpiredLease() {
            var m = map("Parser");
            var a = ticket(m, "errand", "Inventory");
            var b = ticket(m, "grilling", "Grammar");
            claim(a);
            claim(b);
            cli.at(NOW.plus(Duration.ofHours(3)));

            assertEquals(List.of(a), ok("recover").get("released"));
            assertEquals("claimed", frontmatter(b).get("status"));
        }

        @Test
        void recoverReleasesAnExpiredLeaseOverAHandEditOfContentAlone() throws IOException {
            var m = map("Parser");
            var a = ticket(m, "errand", "Inventory");
            claim(a);
            var path = file(a);
            Files.writeString(path, Files.readString(path).replace("What about Inventory?", "What is in stock?"));
            cli.at(NOW.plus(Duration.ofHours(3)));

            var recovered = ok("recover");

            assertEquals(List.of(a), recovered.get("released"));
            assertEquals(List.of(), recovered.get("skipped"));
            assertEquals("open", frontmatter(a).get("status"));
            assertTrue(text(a).contains("What is in stock?"), text(a));
        }
    }

    /**
     * An expired Lease over a hand edit of Tool fields: skipped by every automatic release (Releasing an expired Lease
     * over a hand edit).
     */
    @Nested
    class ExpiredLeaseOverAHandEdit {

        String m;
        String a;
        String b;
        Path path;
        String written;
        String edited;

        @BeforeEach
        void claimEditByHandAndExpire() throws IOException {
            m = map("Parser");
            a = ticket(m, "errand", "Inventory");
            b = ticket(m, "errand", "Survey");
            claim(a, "--run", "RUN-0001");
            path = file(a);
            written = Files.readString(path);
            edited = written.replace("revision: 2", "revision: 3");
            Files.writeString(path, edited);
            cli.at(NOW.plus(Duration.ofHours(3)));
        }

        @SuppressWarnings("unchecked")
        void assertSkipped(Map<String, Object> response) throws IOException {
            var skipped = (List<Map<String, Object>>) response.get("skipped");
            assertEquals(List.of(a), handles(skipped), String.valueOf(response));
            assertTrue(String.valueOf(skipped.get(0).get("reason"))
                    .startsWith("hand edits of Tool fields: revision (recorded '2')"), String.valueOf(skipped));
            assertEquals(edited, Files.readString(path));
        }

        @Test
        void frontierSkipsItInItsBodyAndInAStop() throws IOException {
            var frontier = ok("frontier");

            assertEquals(List.of(b), handles(tickets(maps(frontier).get(0))));
            assertSkipped(frontier);
            claim(b);
            assertSkipped(stopped(14, "frontier"));
        }

        @Test
        void nextSkipsItOnceAlsoWhenItClaims() throws IOException {
            var next = ok("next");

            assertEquals(b, next.get("handle"));
            assertSkipped(next);
            var claimed = ok("next", "--claim");
            assertEquals("claimed", frontmatter(b).get("status"));
            assertSkipped(claimed);
            assertSkipped(stopped(14, "next"));
        }

        @Test
        void claimSkipsItAndClaimsTheGivenTicket() throws IOException {
            var claimed = claim(b);

            assertEquals("claimed", claimed.get("status"));
            assertSkipped(claimed);
        }

        @Test
        void recoverSkipsIt() throws IOException {
            var recovered = ok("recover");

            assertEquals(List.of(), recovered.get("released"));
            assertSkipped(recovered);
        }

        @Test
        void onlyAnExplicitReleaseFreesItAfterTheRestore() throws IOException {
            assertEquals(5, fails("hand edits of Tool fields", "release", a, "--outcome", "aborted", "--run",
                    "RUN-0001"));
            Files.writeString(path, written);

            assertEquals("open", ok("release", a, "--outcome", "aborted", "--run", "RUN-0001").get("status"));
            assertEquals(List.of(), ok("recover").get("skipped"));
        }

        @Test
        void printsTheSkippedTicketsReadably() {
            var frontier = run("frontier", "--format", "md");
            var recover = run("recover", "--format", "md");

            assertEquals(0, frontier.exit(), frontier.stderr());
            assertEquals(0, recover.exit(), recover.stderr());
            for (var md : List.of(frontier.stdout(), recover.stdout())) {
                assertTrue(md.contains("skipped") && md.contains(a) && md.contains("recorded '2'"), md);
            }
        }
    }

    @Nested
    class LeaseLengths {

        @Test
        void claimTakesALongerOneWhichLogKeeps() {
            var m = map("Parser");
            var a = ticket(m, "research", "Libraries");
            claim(a, "--lease-minutes", "200");
            assertEquals(at(Duration.ofMinutes(200)), frontmatter(a).get("lease-until"));

            cli.at(NOW.plus(Duration.ofMinutes(60)));
            ok("log", a, "--message", "Half way.");
            assertEquals(at(Duration.ofMinutes(200)), frontmatter(a).get("lease-until"));

            cli.at(NOW.plus(Duration.ofMinutes(100)));
            ok("log", a, "--message", "Nearly.");
            assertEquals(at(Duration.ofMinutes(220)), frontmatter(a).get("lease-until"));
        }

        @Test
        void claimNeverTakesAShorterOneThanTheKinds() {
            var a = ticket(map("Parser"), "grilling", "Grammar");
            assertEquals(2, fails("lease-minutes", "claim", a, "--revision", "1", "--lease-minutes", "0"));

            claim(a, "--lease-minutes", "40");

            assertEquals(at(Duration.ofMinutes(240)), frontmatter(a).get("lease-until"));
        }

        @Test
        void takesAnOverrideOfOneKind() {
            cli.environment().set("AGENT_TOOLS_ROADMAP_LEASE_MINUTES__GRILLING", "30");
            var m = map("Parser");
            var a = ticket(m, "grilling", "Grammar");
            var b = ticket(m, "errand", "Inventory");
            claim(a);
            claim(b);

            assertEquals(at(Duration.ofMinutes(30)), frontmatter(a).get("lease-until"));
            assertEquals(at(Duration.ofMinutes(120)), frontmatter(b).get("lease-until"));
        }

        @Test
        void refusesALengthThatIsNoPositiveNumber() {
            var m = map("Parser");
            var a = ticket(m, "grilling", "Grammar");
            cli.environment().set("AGENT_TOOLS_ROADMAP_LEASE_MINUTES__GRILLING", "soon");

            assertEquals(2, fails("roadmap.lease-minutes.grilling", "claim", a, "--revision", "1"));
            cli.environment().set("AGENT_TOOLS_ROADMAP_LEASE_MINUTES__GRILLING", "0");
            assertEquals(2, fails("roadmap.lease-minutes.grilling", "claim", a, "--revision", "1"));
        }
    }

    @Nested
    class Markdown {

        @Test
        void printsEveryNewCommandReadably() {
            var m = map("Parser");
            var a = ticket(m, "grilling", "Grammar");
            var b = ticket(m, "grilling", "Lexer");

            var frontier = run("frontier", "--format", "md");
            var next = run("next", "--format", "md");
            var claim = run("claim", a, "--revision", "1", "--run", "RUN-0001", "--format", "md");
            var log = run("log", a, "--message", "Round 1.", "--format", "md");
            var resolve = run("ticket", "resolve", a, "--revision", "2", "--resolution", "PEG.", "--gist", "PEG",
                    "--format", "md");
            var claimB = run("claim", b, "--revision", "1", "--format", "md");
            var stop = run("frontier", m, "--format", "md");
            var release = run("release", b, "--outcome", "aborted", "--format", "md");
            var recover = run("recover", "--format", "md");

            for (var md : List.of(frontier, next, claim, log, resolve, claimB, release)) {
                assertEquals(0, md.exit(), md.stderr());
                assertTrue(md.stdout().contains(a) || md.stdout().contains(b), md.stdout());
            }
            assertEquals(0, recover.exit(), recover.stderr());
            assertTrue(frontier.stdout().contains("# " + m) || frontier.stdout().contains(m + " "),
                    frontier.stdout());
            assertEquals(14, stop.exit(), stop.stderr());
            assertTrue(stop.stdout().contains(b), stop.stdout());
        }
    }
}
