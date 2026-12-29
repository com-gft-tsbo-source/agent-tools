package com.gft.tsbo.agenttools.workspace;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** {@code at-workspace status} end to end over the real stores of a scratch Workspace (Detailing P6 item 5). */
class StatusCliTest {

    @TempDir
    Path dir;

    private ScratchWorkspace ws;

    @BeforeEach
    void setUp() throws IOException {
        ws = new ScratchWorkspace(dir);
    }

    private void bare() throws IOException {
        Files.createDirectories(ws.root.resolve(".agent-tools"));
    }

    private static Map<?, ?> next(Map<String, Object> status) {
        return (Map<?, ?>) status.get("next");
    }

    @Test
    void aNewMigrationWaitsForItsBrief() {
        ws.init("--kind", "migration");

        var status = ws.status();

        assertEquals(List.of("workspace", "kind", "tasks", "next", "maps", "briefs", "facts"), List.copyOf(status.keySet()));
        assertNull(status.get("facts"));
        assertEquals(ws.root.toString(), status.get("workspace"));
        assertEquals("migration", status.get("kind"));
        assertEquals(Map.of("total", 1L, "draft", 1L), status.get("tasks"));
        assertEquals("waiting-for-human", next(status).get("stopped"));
        assertEquals(List.of(Map.of("handle", "MAP-0001", "title", "Architecture", "open", 2L, "claimed", 0L,
                "frontier", 1L)), status.get("maps"));
        assertEquals(List.of(Map.of("handle", "BRIEF-0001", "title", "Transformation Brief", "status", "draft")),
                status.get("briefs"));
    }

    @Test
    void itShowsTheTaskHandedOutOnceTheBriefIsApproved() {
        ws.init("--kind", "migration");
        ws.approveBrief();

        var status = ws.status();

        assertEquals("task", next(status).get("kind"));
        assertEquals("T-0001", next(status).get("handle"));
        assertEquals(List.of(), status.get("briefs"));
    }

    @Test
    void aClaimedTicketIsCountedApartAndMakesItBusy() {
        ws.init("--kind", "creation", "--target-architecture", "given");
        assertEquals("TICKET-0001", next(ws.status()).get("handle"));
        ws.atRoadmap("claim", "TICKET-0001", "--revision", "1");

        var status = ws.status();

        assertEquals("busy", next(status).get("stopped"));
        assertEquals(List.of("TICKET-0001"), next(status).get("claimed"));
        assertEquals(List.of(Map.of("handle", "MAP-0001", "title", "Architecture", "open", 1L, "claimed", 1L,
                "frontier", 0L)), status.get("maps"));
    }

    @Test
    void severalMapsHaveARowEachAndAReachedOneNone() {
        ws.init("--kind", "creation");
        ws.atRoadmap("create", "--title", "Reached", "--destination", "There.");
        ws.atRoadmap("reach", "MAP-0002", "--revision", "1");
        ws.atRoadmap("create", "--title", "Second", "--destination", "Elsewhere.");
        ws.atRoadmap("ticket", "create", "--map", "MAP-0003", "--kind", "research", "--title", "R", "--question", "?");

        assertEquals(List.of("MAP-0001", "MAP-0003"), ((List<?>) ws.status().get("maps")).stream()
                .map(m -> ((Map<?, ?>) m).get("handle")).toList());
        assertEquals(List.of(1L, 1L), ((List<?>) ws.status().get("maps")).stream()
                .map(m -> ((Map<?, ?>) m).get("frontier")).toList());
    }

    @Test
    void anEmptyWorkspaceWithoutAKindIsDone() throws IOException {
        bare();

        var status = ws.status();

        assertTrue(status.containsKey("kind"));
        assertNull(status.get("kind"));
        assertEquals(Map.of("total", 0L), status.get("tasks"));
        assertEquals(Map.of("stopped", "done"), status.get("next"));
        assertEquals(List.of(), status.get("maps"));
    }

    @Test
    void doneTasksAreCountedToo() throws IOException {
        bare();
        ws.atTask("create", "--title", "Done", "--role", "coder", "--no-preflight", "--review", "none");
        ws.atTask("start", "T-0001", "--revision", "1");
        ws.atTask("finish", "T-0001", "--summary", "Done.");
        ws.atTask("create", "--title", "Running", "--role", "coder", "--no-preflight");
        ws.atTask("start", "T-0002", "--revision", "1");

        var status = ws.status();

        assertEquals(Map.of("total", 2L, "done", 1L, "in-progress", 1L), status.get("tasks"));
        assertEquals(Map.of("stopped", "busy", "running", List.of("T-0002")), status.get("next"));
    }

    @Test
    void aReviewAnAgentDoesIsShownWithItsAction() throws IOException {
        bare();
        ws.atTask("create", "--title", "Built", "--role", "coder", "--no-preflight", "--review", "human");
        ws.atTask("start", "T-0001", "--revision", "1");
        ws.atTask("finish", "T-0001");
        assertEquals("waiting-for-human", next(ws.status()).get("stopped"));
        ws.atTask("workmode", "T-0001", "automatic", "--revision", "3");

        assertEquals("T-0001", next(ws.status()).get("handle"));
        assertEquals("review", next(ws.status()).get("action"));
    }

    @Test
    void aFailingNextIsShownWithTheRest() throws IOException {
        bare();
        ws.atTask("create", "--title", "Old", "--role", "coder");
        var task = ws.root.resolve("tasks/T-0001-old.md");
        // A Task not yet migrated, which at-task next refuses.
        Files.writeString(task, Files.readString(task).replace("\nrework: 0\n",
                "\npreflight-pin:\n  revision: 1\nrework: 0\n"));

        var status = ws.status();

        var problem = (Map<?, ?>) next(status).get("problem");
        assertEquals(5L, problem.get("exit"), status.toString());
        assertTrue(problem.get("detail").toString().contains("at-migrate preflight-pins"), problem.toString());
        assertEquals(Map.of("total", 1L, "draft", 1L), status.get("tasks"));
    }

    @Test
    void theDriftOfTheCurrentScanIsCounted() throws IOException {
        bare();
        Files.createDirectories(ws.root.resolve("legacy"));
        for (var name : List.of("a", "b", "c")) {
            Files.writeString(ws.root.resolve("legacy/" + name), name);
        }
        var scan = ws.atSourceInventory("scan").get("scan");
        assertEquals(false, ((Map<?, ?>) ws.status().get("facts")).get("drift"));
        Files.writeString(ws.root.resolve("legacy/a"), "changed");
        Files.delete(ws.root.resolve("legacy/b"));
        Files.writeString(ws.root.resolve("legacy/d"), "d");
        Files.writeString(ws.root.resolve("legacy/e"), "e");

        var facts = (Map<?, ?>) ws.status().get("facts");

        assertEquals(List.of("scan", "created", "drift", "changed", "added", "removed"), List.copyOf(facts.keySet()));
        assertEquals(List.of(scan, true, 1L, 2L, 1L), List.of(facts.get("scan"), facts.get("drift"),
                facts.get("changed"), facts.get("added"), facts.get("removed")));
        var md = ws.atWorkspace("status", "--format", "md").stdout();
        assertTrue(md.contains("## facts") && md.contains("- **changed**: 1"), md);
    }

    @Test
    void aFailingDriftIsShownWithTheRest() throws IOException {
        bare();
        Files.createDirectories(ws.root.resolve(".agent-tools/extractors"));
        Files.writeString(ws.root.resolve(".agent-tools/extractors/bad.json"), "{");

        var status = ws.status();

        assertEquals(2L, ((Map<?, ?>) ((Map<?, ?>) status.get("facts")).get("problem")).get("exit"));
        assertEquals(Map.of("total", 0L), status.get("tasks"));
    }

    @Test
    void theReadableOutputHasASectionPerPart() {
        ws.init("--kind", "migration");

        var run = ws.atWorkspace("status", "--format", "md");

        assertEquals(0, run.exit(), run.stderr());
        for (var part : List.of("migration", "waiting-for-human", "| MAP-0001", "| BRIEF-0001")) {
            assertTrue(run.stdout().contains(part), run.stdout());
        }
    }

    @Test
    void outsideAWorkspaceIsAUsageError() {
        assertEquals(2, ws.atWorkspace("status").exit());
    }
}
