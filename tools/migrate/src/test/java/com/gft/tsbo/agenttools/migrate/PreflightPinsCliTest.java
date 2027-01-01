package com.gft.tsbo.agenttools.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.adapter.markdown.CommonmarkMarkdownParser;
import com.gft.tsbo.agenttools.common.adapter.yaml.SnakeYamlCodec;
import com.gft.tsbo.agenttools.common.domain.Document;
import com.gft.tsbo.agenttools.common.testing.CliHarness;
import com.gft.tsbo.agenttools.common.usecase.DocumentCodec;
import com.gft.tsbo.agenttools.doc.adapter.cli.DocModule;
import com.gft.tsbo.agenttools.migrate.adapter.cli.MigrateModule;
import com.gft.tsbo.agenttools.migrate.domain.FileText;
import com.gft.tsbo.agenttools.migrate.domain.Guard;
import com.gft.tsbo.agenttools.roadmap.adapter.cli.RoadmapModule;
import com.gft.tsbo.agenttools.task.adapter.cli.TaskModule;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.UnaryOperator;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * {@code at-migrate preflight-pins} (Reference-native Preflight Pins items 13 to 16, Migrating Tasks with a leftover
 * stage) end to end, with the real Task List, doc store and roadmap store. A legacy Task is made the way the old
 * {@code finish} left it: the Pins of a Preflight Run folded back into {@code preflight-pin}.
 */
class PreflightPinsCliTest {

    private static final DocumentCodec CODEC = new DocumentCodec(new SnakeYamlCodec(),
            new CommonmarkMarkdownParser());
    private static final Pattern SECTION = Pattern.compile("(?m)^## (T-\\d{4}): ");

    @TempDir
    Path dir;

    private Path ws;
    private CliHarness task;
    private CliHarness doc;
    private CliHarness roadmap;
    private CliHarness migrate;
    private String analysis;
    private String ticket;

    @BeforeEach
    void setUp() throws IOException {
        ws = Files.createDirectories(dir.resolve("ws"));
        Files.createDirectories(ws.resolve(".agent-tools"));
        task = new CliHarness(new TaskModule(), ws, dir.resolve("home"));
        doc = new CliHarness(new DocModule(), ws, dir.resolve("home"));
        roadmap = new CliHarness(new RoadmapModule(), ws, dir.resolve("home"));
        migrate = new CliHarness(new MigrateModule(), ws, dir.resolve("home"));
        for (var h : List.of(task, doc, roadmap, migrate)) {
            h.environment().set("AGENT_TOOLS_COMMON_AUTHOR", "human:tester");
        }
        analysis = (String) ok(doc, "at-doc", "create", "--type", "analysis", "--title", "Parser").get("handle");
        ok(roadmap, "at-roadmap", "create", "--title", "Roadmap", "--destination", "Done");
        ticket = decided("Which parser");
    }

    // --- helpers

    private Map<String, Object> ok(CliHarness harness, String executable, String... args) {
        var run = harness.run(executable, args);
        assertEquals(0, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run.jsonObject();
    }

    private Map<String, Object> task(String... args) {
        return ok(task, "at-task", args);
    }

    private CliHarness.Run migrate(int exit, String... args) {
        var run = migrate.run("at-migrate", args);
        assertEquals(exit, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run;
    }

    /** A dry run's or an --apply's response. */
    private Map<String, Object> migrated(int exit, String... args) {
        var all = new ArrayList<>(List.of("preflight-pins"));
        all.addAll(List.of(args));
        return migrate(exit, all.toArray(String[]::new)).jsonObject();
    }

    /** A ticket resolved at r3. */
    private String decided(String title) {
        var handle = (String) ok(roadmap, "at-roadmap", "ticket", "create", "--map", "MAP-0001", "--kind",
                "grilling", "--title", title, "--question", "Which one?", "--amends-none").get("handle");
        ok(roadmap, "at-roadmap", "claim", handle, "--revision", "1");
        ok(roadmap, "at-roadmap", "ticket", "resolve", handle, "--revision", "2", "--resolution", "This one.",
                "--gist", "This one.");
        return handle;
    }

    /** A Detail ticket naming {@code tasks}, resolved at r3. */
    private String detail(String... tasks) {
        var handle = (String) ok(roadmap, "at-roadmap", "ticket", "create", "--map", "MAP-0001", "--kind",
                "detail", "--title", "Detailing", "--question", "How?", "--tasks", String.join(",", tasks))
                .get("handle");
        ok(roadmap, "at-roadmap", "claim", handle, "--revision", "1");
        ok(roadmap, "at-roadmap", "ticket", "resolve", handle, "--revision", "2", "--resolution", "So.",
                "--gist", "So.");
        return handle;
    }

    private static String body(String inputs, String more) {
        return "{\"title\": \"Build\", \"role\": \"coder\", \"preflight\": {}, \"review\": \"none\", \"inputs\": "
                + inputs + more + "}";
    }

    private static String glob(String glob) {
        return "[{\"name\": \"in\", \"glob\": \"" + glob + "\"}]";
    }

    /** A Task created with {@code body} and through its Preflight Run: open with its Pin, then made legacy. */
    private String legacyTask(String body) throws IOException {
        return legacyTask(body, null);
    }

    /** {@link #legacyTask(String)} waiting on {@code awaits}, set before its Preflight. */
    private String legacyTask(String body, String awaits) throws IOException {
        // From a file: the Launcher refuses an argument holding U+FFFD as damaged.
        var bodyFile = Files.writeString(dir.resolve("body.json"), body);
        var created = task("create", "--body", "@" + bodyFile);
        String handle = (String) created.get("handle");
        if (awaits != null) {
            task("update", handle, "--revision", "1", "--body", "{\"awaits\": [\"" + awaits + "\"]}");
        }
        task("start", handle, "--revision", revision(handle));
        task("finish", handle);
        toLegacy(handle);
        return handle;
    }

    /** A legacy Task through its Execute Run as well: done. */
    private String doneLegacyTask(String body) throws IOException {
        var created = task("create", "--body", body);
        String handle = (String) created.get("handle");
        task("start", handle, "--revision", "1");
        var open = task("finish", handle);
        task("start", handle, "--revision", String.valueOf(open.get("revision")));
        task("finish", handle);
        toLegacy(handle);
        return handle;
    }

    private Path fileOf(String handle) {
        return ws.resolve(String.valueOf(task("show", handle).get("path")));
    }

    /**
     * The Task as the old {@code finish} left it: its Preflight Pins folded into {@code preflight-pin {revision,
     * refs, matches}} at the end of the frontmatter, the Materialized References and the Pins on {@code awaits}
     * removed; the index rebuilt, as after a checkout.
     */
    @SuppressWarnings("unchecked")
    private void toLegacy(String handle) throws IOException {
        var file = fileOf(handle);
        var parsed = CODEC.parse(Files.readString(file));
        var fm = new LinkedHashMap<String, Object>(parsed.frontmatter());
        var validation = (Map<String, Object>) fm.remove("preflight-validation");
        var refs = new ArrayList<Object>();
        var pinned = new LinkedHashMap<String, Object>();
        var matches = new ArrayList<Object>();
        for (var raw : (List<Map<String, Object>>) fm.get("refs")) {
            var ref = new LinkedHashMap<String, Object>(raw);
            var pins = ref.get("pins") instanceof Map<?, ?> p ? (Map<String, Object>) p : Map.<String, Object>of();
            if (pins.get("preflight") instanceof Map<?, ?> pin) {
                pinned.putIfAbsent(String.valueOf(ref.get("handle")), pin.get("revision"));
            }
            String rel = String.valueOf(ref.get("rel"));
            if (Guard.MATERIALIZED.contains(rel)) {
                if ("input".equals(rel) && ((List<?>) ref.get("via")).contains("glob")) {
                    matches.add(ref.get("handle"));
                }
                continue;
            }
            ref.remove("pins");
            refs.add(ref);
        }
        fm.put("refs", refs);
        var legacy = new LinkedHashMap<String, Object>();
        legacy.put("revision", validation.get("revision"));
        legacy.put("refs", pinned);
        legacy.put("matches", matches);
        fm.put("preflight-pin", legacy);
        Files.writeString(file, CODEC.format(new Document(fm, parsed.body())));
        task("reindex");
    }

    /** Edits the Task's file by hand, the index rebuilt. */
    private void edit(String handle, UnaryOperator<String> change) throws IOException {
        var file = fileOf(handle);
        Files.writeString(file, change.apply(Files.readString(file)));
        task("reindex");
    }

    private Map<String, String> files() throws IOException {
        var out = new TreeMap<String, String>();
        try (var stream = Files.list(ws.resolve("tasks"))) {
            for (var p : stream.toList()) {
                out.put(p.getFileName().toString(), Files.readString(p));
            }
        }
        return out;
    }

    /** The report's section of a Task. */
    private static String section(String report, String handle) {
        var m = SECTION.matcher(report);
        int start = -1;
        int end = report.length();
        while (m.find()) {
            if (start >= 0) {
                end = m.start();
                break;
            }
            if (m.group(1).equals(handle)) {
                start = m.start();
            }
        }
        assertTrue(start >= 0, () -> handle + " not in\n" + report);
        return report.substring(start, end);
    }

    private static String line(String section, String label) {
        return section.lines().filter(l -> l.startsWith("- " + label + ": ")).findFirst()
                .map(l -> l.substring(label.length() + 4)).orElseThrow(() -> new AssertionError(label + "\n" + section));
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> refs(String handle) {
        return (List<Map<String, Object>>) task("show", handle).getOrDefault("refs", List.of());
    }

    /** The Preflight Pins as {@code <rel> <Handle>} to the revision. */
    private Map<String, Long> pins(String handle) {
        var pins = new TreeMap<String, Long>();
        for (var ref : refs(handle)) {
            if (ref.get("pins") instanceof Map<?, ?> contexts && contexts.get("preflight") instanceof Map<?, ?> pin) {
                pins.put(ref.get("rel") + " " + ref.get("handle"), ((Number) pin.get("revision")).longValue());
            }
        }
        return pins;
    }

    private Object validation(String handle) {
        return task("show", handle).get("preflight-validation");
    }

    private String revision(String handle) {
        return String.valueOf(task("show", handle).get("revision"));
    }

    // --- tests

    @Nested
    class Agreement {

        @Test
        void theOldAndTheNewCheckAgreeOnALegacyFixtureAndSoDoTheTransitions() throws IOException {
            String valid = legacyTask(body(glob("roadmap/ticket/" + ticket + "-*.md"), ""));
            String revised = legacyTask(body("[{\"id\": \"" + analysis + "\", \"min-status\": \"draft\"}]", ""));
            String matching = legacyTask(body(glob("roadmap/ticket/*.md"), ""));
            String detailed = (String) task("create", "--body", body("[]", "")).get("handle");
            String details = detail(detailed);
            task("update", detailed, "--revision", "1", "--body", "{\"awaits\": [\"" + ticket + "\"]}");
            task("start", detailed, "--revision", revision(detailed));
            task("finish", detailed);
            toLegacy(detailed);
            String done = doneLegacyTask(body(glob("docs/analysis/*.md"), ""));
            // After the Preflights: the analysis revised, a new ticket the glob of the third matches.
            var shown = ok(doc, "at-doc", "show", analysis);
            var file = ws.resolve(String.valueOf(shown.get("path")));
            Files.writeString(file, Files.readString(file) + "\nMore findings.\n");
            ok(doc, "at-doc", "revise", analysis, "--revision", "1");
            String lexer = decided("Which lexer");
            // A pinned ticket changed by the Task's own Run, a glob match and a Detail ticket that vanished.
            String owned = decided("Which grammar");
            String ownRun = (String) task("create", "--body", body(glob("roadmap/ticket/" + owned + "-*.md"), ""))
                    .get("handle");
            task("start", ownRun, "--revision", "1");
            task("finish", ownRun);
            task("start", ownRun, "--revision", revision(ownRun), "--run", "RUN-0001");
            ok(roadmap, "at-roadmap", "ticket", "update", owned, "--revision", "3", "--kind", "detail", "--tasks",
                    done, "--run", "RUN-0001");
            task("release", ownRun, "--outcome", "aborted");
            toLegacy(ownRun);
            String scratch = (String) ok(doc, "at-doc", "create", "--type", "analysis", "--title", "Scratch")
                    .get("handle");
            // A second match keeps the glob matching once the first is gone.
            ok(doc, "at-doc", "create", "--type", "analysis", "--title", "Sketch");
            String vanishedMatch = legacyTask(body(glob("docs/analysis/*-s*.md"), ""));
            Files.delete(ws.resolve(String.valueOf(ok(doc, "at-doc", "show", scratch).get("path"))));
            String vanishedTarget = (String) task("create", "--body", body("[]", "")).get("handle");
            String gone = detail(vanishedTarget);
            task("start", vanishedTarget, "--revision", "1");
            task("finish", vanishedTarget);
            toLegacy(vanishedTarget);
            Files.delete(ws.resolve(String.valueOf(ok(roadmap, "at-roadmap", "ticket", "show", gone).get("path"))));
            var legacyPins = new LinkedHashMap<String, String>();
            for (var h : List.of(valid, revised, matching, detailed, done, ownRun)) {
                legacyPins.put(h, FileText.of(Files.readString(fileOf(h))).block("preflight-pin").orElseThrow()
                        .text());
            }

            var dry = migrated(0);

            String report = (String) dry.get("report");
            for (var h : List.of(valid, revised, matching, detailed, done, ownRun)) {
                var s = section(report, h);
                assertEquals(line(s, "Before (legacy)"), line(s, "After (new)"), s);
                assertTrue(s.contains("```yaml\n" + legacyPins.get(h) + "```"), s);
            }
            assertEquals("valid", line(section(report, valid), "Before (legacy)"));
            assertEquals("stale: " + analysis + " r1→r2", line(section(report, revised), "Before (legacy)"));
            assertEquals("stale: new match " + details + "; new match " + lexer + "; new match " + owned,
                    line(section(report, matching), "Before (legacy)"));
            assertEquals("valid", line(section(report, detailed), "Before (legacy)"));
            assertEquals("not checked (done)", line(section(report, done), "Before (legacy)"));
            assertEquals("valid", line(section(report, ownRun), "Before (legacy)"));
            // A vanished target does not resolve: a conservative case, stale before and after.
            var s = section(report, vanishedMatch);
            assertEquals("stale: vanished match " + scratch, line(s, "Before (legacy)"));
            assertEquals("stale: no Pin", line(s, "After (new)"));
            assertTrue(s.contains("  - " + scratch + " does not resolve"), s);
            s = section(report, vanishedTarget);
            assertEquals("stale: vanished " + gone, line(s, "Before (legacy)"));
            assertEquals("stale: no Pin", line(s, "After (new)"));
            assertTrue(s.contains("  - " + gone + " does not resolve"), s);
            assertEquals(8L, dry.get("tasks"));
            assertEquals(8L, dry.get("planned"));
            assertEquals(0L, dry.get("refused"));
            assertEquals(2L, dry.get("conservative"));

            var applied = migrated(0, "--apply", "--report", "report.md");

            assertEquals(8L, applied.get("migrated"));
            assertNull(validation(vanishedMatch));
            assertNull(validation(vanishedTarget));
            assertEquals(Map.of("revision", 3L, "policy", "v1"), validation(valid));
            assertEquals(Map.of("input " + ticket, 3L), pins(valid));
            assertEquals(Map.of("input " + analysis, 1L), pins(revised));
            assertEquals(Map.of("awaits " + ticket, 3L, "detailed-by " + details, 3L), pins(detailed));
            assertFalse(Files.readString(fileOf(done)).contains("preflight-pin"));
            // The transitions as the old check made them: the stale ones go back to draft, the valid ones start.
            assertEquals(0, task.run("at-task", "start", valid, "--revision", revision(valid)).exit());
            assertEquals(4, task.run("at-task", "start", revised, "--revision", revision(revised)).exit());
            assertEquals("draft", task("show", revised).get("status"));
            assertEquals(4, task.run("at-task", "start", matching, "--revision", revision(matching)).exit());
            assertEquals(0, task.run("at-task", "start", detailed, "--revision", revision(detailed)).exit());
            assertEquals(0, task.run("at-task", "start", ownRun, "--revision", revision(ownRun)).exit());
            for (var h : List.of(vanishedMatch, vanishedTarget)) {
                var run = task.run("at-task", "start", h, "--revision", revision(h));
                assertEquals(4, run.exit(), () -> h + run.stderr());
                assertEquals("draft", task("show", h).get("status"), h);
            }
        }

        @Test
        void aTaskStaleByItsOwnChangeStaysStaleThoughTheMigrationRaisesItsRevision() throws IOException {
            var created = task("create", "--body", body(glob("docs/analysis/*.md"), ""));
            String t = (String) created.get("handle");
            task("start", t, "--revision", "1");
            task("finish", t);
            task("start", t, "--revision", "3");
            task("update", t, "--revision", "4", "--description", "Build it again.");
            task("release", t, "--outcome", "aborted");
            toLegacy(t);

            var applied = migrated(0, "--apply", "--report", "report.md");

            var s = section((String) applied.get("report"), t);
            assertEquals("stale: " + t + " r3→r6 {description}", line(s, "Before (legacy)"));
            assertEquals(line(s, "Before (legacy)"), line(s, "After (new)"));
            assertEquals(4, task.run("at-task", "start", t, "--revision", revision(t)).exit());
        }

        @Test
        void aTaskWhoseVerdictsDifferOutsideAConservativeCaseIsRefused() throws IOException {
            String awaiting = legacyTask(body("[]", ""), ticket);
            // A stray Pin on the awaits ref the legacy field does not hold: the new check finds it stale.
            edit(awaiting, text -> text.replace("    rel: awaits\n", "    rel: awaits\n    pins:\n      preflight:\n"
                    + "        revision: 1\n").replace("    " + ticket + ": 3\n", "    {}\n").replace("  refs:\n    {}\n",
                    "  refs: {}\n"));
            var before = files();

            var dry = migrated(5);

            var s = section((String) dry.get("report"), awaiting);
            assertEquals("valid", line(s, "Before (legacy)"));
            assertEquals("stale: " + ticket + " r1→r3", line(s, "After (new)"));
            assertTrue(s.contains("the verdicts differ outside a conservative case"), s);
            migrated(5, "--apply", "--report", "report.md");
            assertEquals(before, files());
        }
    }

    @Nested
    class Conservative {

        @Test
        void aHandleThatFitsNoClassLeavesTheTaskWithoutAValidationRecord() throws IOException {
            String t = legacyTask(body(glob("docs/analysis/*.md"), ""));
            edit(t, text -> text.replace("  refs:\n", "  refs:\n    " + ticket + ": 3\n"));

            var applied = migrated(0, "--apply", "--report", "report.md");

            var s = section((String) applied.get("report"), t);
            assertEquals("valid", line(s, "Before (legacy)"));
            assertEquals("stale: no Pin", line(s, "After (new)"));
            assertTrue(s.contains("  - " + ticket + " fits no class"), s);
            assertEquals(1L, applied.get("conservative"));
            assertNull(validation(t));
            assertEquals(Map.of("input " + analysis, 1L), pins(t));
            assertEquals(4, task.run("at-task", "start", t, "--revision", revision(t)).exit());
            assertEquals("draft", task("show", t).get("status"));
        }

        @Test
        void aHandleThatDoesNotResolveIsConservativeAndNoPinIsRaised() throws IOException {
            String t = legacyTask(body(glob("docs/analysis/*.md"), ""));
            edit(t, text -> text.replace("  refs:\n", "  refs:\n    TICKET-0999: 1\n"));

            var applied = migrated(0, "--apply", "--report", "report.md");

            var s = section((String) applied.get("report"), t);
            assertEquals("stale: vanished TICKET-0999", line(s, "Before (legacy)"));
            assertEquals("stale: no Pin", line(s, "After (new)"));
            assertTrue(s.contains("  - TICKET-0999 does not resolve"), s);
            assertNull(validation(t));
            assertEquals(Map.of("input " + analysis, 1L), pins(t));
        }

        @Test
        void aLegacyPinWithoutARevisionIsConservative() throws IOException {
            String t = legacyTask(body(glob("docs/analysis/*.md"), ""));
            edit(t, text -> text.replace("preflight-pin:\n  revision: 3\n", "preflight-pin:\n"));

            var applied = migrated(0, "--apply", "--report", "report.md");

            var s = section((String) applied.get("report"), t);
            assertEquals("stale: no Pin", line(s, "Before (legacy)"));
            assertTrue(s.contains("the legacy Pin has no revision"), s);
            assertNull(validation(t));
        }
    }

    @Nested
    class Runs {

        @Test
        void aDryRunChangesNothingAndMayOverwriteItsReport() throws IOException {
            legacyTask(body(glob("docs/analysis/*.md"), ""));
            var before = files();

            migrated(0, "--report", "report.md");
            var written = Files.readString(ws.resolve("report.md"));
            migrated(0, "--report", "report.md");

            assertEquals(before, files());
            assertEquals(written, Files.readString(ws.resolve("report.md")));
            assertTrue(written.startsWith("# Migrating the Preflight Pins\n\n- Run: dry run\n"), written);
        }

        @Test
        void applyNeedsANewReportFile() throws IOException {
            legacyTask(body(glob("docs/analysis/*.md"), ""));
            var before = files();
            Files.writeString(ws.resolve("report.md"), "an earlier backup\n");

            migrate(2, "preflight-pins", "--apply");
            migrate(5, "preflight-pins", "--apply", "--report", "report.md");

            assertEquals(before, files());
            assertEquals("an earlier backup\n", Files.readString(ws.resolve("report.md")));
        }

        @Test
        void theReportIsWrittenAndPrintedWithTheWorkspaceLists() throws IOException {
            String t = legacyTask(body(glob("docs/analysis/*.md"), ""));

            var run = migrate(0, "preflight-pins", "--apply", "--report", "out/report.md", "--format", "md");

            var report = Files.readString(ws.resolve("out/report.md"));
            assertEquals(report.strip(), run.stdout().strip());
            assertTrue(report.contains("- Run: --apply\n- Tasks with preflight-pin: 1\n- Migrated: 1\n- Refused: 0\n"),
                    report);
            assertTrue(report.contains("## Tasks with a pending Quality check\n\nExempt from the check.\n\nNone.\n"),
                    report);
            assertTrue(report.contains("## Files with U+FFFD\n\nLeft as they are.\n\nNone.\n"), report);
            var s = section(report, t);
            assertTrue(s.startsWith("## " + t + ": migrated\n\n- File: tasks/"), s);
            assertTrue(s.contains("- Status: open\n"), s);
            assertTrue(s.contains("  - " + analysis + " r1 → input [glob]\n"), s);
        }

        @Test
        void theGuardRefusesATaskAndASecondRunCompletesTheMigration() throws IOException {
            String kept = legacyTask(body(glob("docs/analysis/*.md"), ""));
            String quoted = legacyTask(body(glob("docs/analysis/*.md"), ""));
            edit(quoted, text -> text.replace("title: Build\n", "title: 'Build'\n"));

            var first = migrated(5, "--apply", "--report", "first.md");

            assertEquals(1L, first.get("migrated"));
            assertEquals(1L, first.get("refused"));
            var s = section((String) first.get("report"), quoted);
            assertTrue(s.startsWith("## " + quoted + ": refused"), s);
            assertTrue(s.contains("  - field title would change\n"), s);
            assertTrue(Files.readString(fileOf(quoted)).contains("preflight-pin:"));
            var migratedFile = Files.readString(fileOf(kept));

            edit(quoted, text -> text.replace("title: 'Build'\n", "title: Build\n"));
            var second = migrated(0, "--apply", "--report", "second.md");

            assertEquals(1L, second.get("tasks"));
            assertEquals(1L, second.get("migrated"));
            assertEquals(migratedFile, Files.readString(fileOf(kept)));
            for (var h : List.of(kept, quoted)) {
                var keys = new HashSet<String>();
                refs(h).forEach(r -> assertTrue(keys.add(r.get("rel") + " " + r.get("id")), h + " " + r));
                assertEquals(Map.of("input " + analysis, 1L), pins(h));
            }
        }

        @Test
        void aRepeatedRunChangesNothing() throws IOException {
            legacyTask(body(glob("docs/analysis/*.md"), ""));
            migrated(0, "--apply", "--report", "first.md");
            var after = files();

            var again = migrated(0, "--apply", "--report", "second.md");

            assertEquals(0L, again.get("tasks"));
            assertEquals(after, files());
        }

        @Test
        void anAgentIsRefused() throws IOException {
            legacyTask(body(glob("docs/analysis/*.md"), ""));
            migrate.environment().set("AGENT_TOOLS_COMMON_AUTHOR", "agent:coder");

            var run = migrate(5, "preflight-pins");

            assertTrue(run.stderr().contains("Only a human"), run.stderr());
        }
    }

    @Nested
    class Identity {

        @Test
        void theBodyAndEveryOtherFieldStayByteIdenticalWithAReplacementCharacter() throws IOException {
            String t = legacyTask(body(glob("docs/analysis/*.md"), "").replace("\"Build\"", "\"Build \uFFFD\"")
                    .replace("\"role\"", "\"description\": \"Read the \uFFFD notes.\", \"role\""));
            var before = FileText.of(Files.readString(fileOf(t)));

            var applied = migrated(0, "--apply", "--report", "report.md");

            var after = FileText.of(Files.readString(fileOf(t)));
            assertEquals(others(before), others(after));
            var was = before.body().split("\n", -1);
            var now = after.body().split("\n", -1);
            assertEquals(was.length + 1, now.length);
            assertTrue(after.body().contains(" migrate lifecycle — moved the Preflight Pin into the refs"),
                    after.body());
            assertTrue(after.body().contains("Read the \uFFFD notes."), after.body());
            assertTrue(((String) applied.get("report")).contains("## Files with U+FFFD\n\nLeft as they are.\n\n- "
                    + ws.relativize(fileOf(t)).toString().replace('\\', '/') + "\n"), (String) applied.get("report"));
        }

        @Test
        void aLeftoverStageOnADoneTaskIsNormalisedAndReported() throws IOException {
            String t = doneLegacyTask(body(glob("docs/analysis/*.md"), ""));
            edit(t, text -> text.replace("status: done\n", "status: done\nstage: execute\n"));
            var before = FileText.of(Files.readString(fileOf(t)));

            var applied = migrated(0, "--apply", "--report", "report.md");

            var s = section((String) applied.get("report"), t);
            assertTrue(s.contains("- Normalised:\n  - stage execute removed\n"), s);
            var after = FileText.of(Files.readString(fileOf(t)));
            assertTrue(after.block("stage").isEmpty());
            assertEquals(others(before), others(after));
        }

        @Test
        void aPendingQualityCheckStaysAndIsNotChecked() throws IOException {
            String t = legacyTask(body(glob("docs/analysis/*.md"), ""));
            edit(t, text -> text.replace("status: open\n", "status: open\nstage: quality-check\n")
                    .replace("preflight-pin:\n", "quality-check:\n  template: check\npreflight-pin:\n"));
            var before = FileText.of(Files.readString(fileOf(t)));

            var applied = migrated(0, "--apply", "--report", "report.md");

            String report = (String) applied.get("report");
            assertTrue(report.contains("Exempt from the check.\n\n- " + t + "\n"), report);
            assertEquals("not checked (pending Quality check)", line(section(report, t), "Before (legacy)"));
            assertEquals("not checked (pending Quality check)", line(section(report, t), "After (new)"));
            var after = FileText.of(Files.readString(fileOf(t)));
            assertEquals(before.block("stage"), after.block("stage"));
            assertEquals(before.block("quality-check"), after.block("quality-check"));
            assertEquals(Map.of("revision", 3L, "policy", "v1"), validation(t));
        }

        /** The blocks the migration owns neither as its own nor as the store's. */
        private List<FileText.Block> others(FileText text) {
            return text.blocks().stream().filter(b -> !Guard.OWN.contains(b.key()) && !Guard.STORE.contains(b.key())
                    && !Guard.NORMALISED.contains(b.key())).toList();
        }
    }
}
