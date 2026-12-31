package com.gft.tsbo.agenttools.promptrunner.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.adapter.json.GsonJsonCodec;
import com.gft.tsbo.agenttools.common.adapter.markdown.CommonmarkMarkdownParser;
import com.gft.tsbo.agenttools.common.adapter.system.NioTextFiles;
import com.gft.tsbo.agenttools.common.adapter.system.ShellFinder;
import com.gft.tsbo.agenttools.common.adapter.yaml.SnakeYamlCodec;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.Workspace;
import com.gft.tsbo.agenttools.common.domain.document.Handle;
import com.gft.tsbo.agenttools.common.domain.document.TypeRegistry;
import com.gft.tsbo.agenttools.common.testing.FakeEnvironment;
import com.gft.tsbo.agenttools.common.usecase.DocumentCodec;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore.NewDocument;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore.Stored;
import com.gft.tsbo.agenttools.common.usecase.LoadTypes;
import com.gft.tsbo.agenttools.promptrunner.adapter.ai.StubAdapter;
import com.gft.tsbo.agenttools.promptrunner.adapter.exec.ExecAdapter;
import com.gft.tsbo.agenttools.promptrunner.adapter.system.JdkProcessLauncher;
import com.gft.tsbo.agenttools.promptrunner.adapter.system.NioRunDirectories;
import com.gft.tsbo.agenttools.promptrunner.domain.AccessLevel;
import com.gft.tsbo.agenttools.promptrunner.domain.RunEnding;
import com.gft.tsbo.agenttools.promptrunner.domain.RunOutcome;
import com.gft.tsbo.agenttools.promptrunner.domain.RunRequest;
import com.gft.tsbo.agenttools.promptrunner.domain.RunSubject;
import com.gft.tsbo.agenttools.promptrunner.domain.RunnerConfig.AdapterConfig;
import com.gft.tsbo.agenttools.promptrunner.port.Interruption;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

/** The core end to end with the process of the {@code stub} adapter in a scratch Workspace. */
class ExecuteRunTest {

    private static final RunSubject TASK = RunSubject.task("T-01M9TAMDF97WVEVWWW9ZBHNQX5", "T-0001", "execute");
    private static final RunSubject TICKET = RunSubject.ticket("TICKET-01M9TAEJ4Y18639PGVR2MB9BGK", "TICKET-0001");
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-25T10:00:00Z"), ZoneOffset.UTC);

    @TempDir
    Path dir;

    Path ws;
    Path home;

    @BeforeEach
    void setUp() throws IOException {
        ws = Files.createDirectories(dir.resolve("ws"));
        home = Files.createDirectories(dir.resolve("home/bin")).getParent();
        Files.createDirectories(ws.resolve(".agent-tools"));
    }

    private static TypeRegistry types() {
        return new LoadTypes(new NioTextFiles(), new GsonJsonCodec()).require(
                Optional.of(FakeEnvironment.repositoryRoot()), Optional.empty(),
                Set.of("at-doc", "at-task", "at-prompt-runner", "at-roadmap"));
    }

    private DocumentStore store() {
        var workspace = new Workspace(ws);
        var json = new GsonJsonCodec();
        return new DocumentStore(workspace, RunRecords.INDEX, List.of(RunRecords.directory(workspace)),
                RunRecords.POLICY, new NioTextFiles(),
                new DocumentCodec(new SnakeYamlCodec(), new CommonmarkMarkdownParser()), json, types(), CLOCK,
                new SecureRandom(), own -> own);
    }

    /** Records of a process of its own: nothing is shared but the files. */
    private RunRecords records() {
        return new RunRecords(new Workspace(ws), store(), new NioRunDirectories(), new NioTextFiles());
    }

    private Stored run(RunSubject subject, String script, Optional<String> resume, String prompt,
            RunOutcome.Status status) throws IOException {
        var file = dir.resolve("script.json");
        Files.writeString(file, script);
        var adapter = new StubAdapter(new AdapterConfig(Optional.empty(), List.of(file.toString()), Optional.empty(),
                Map.of()), Optional.of(home), new GsonJsonCodec());
        var request = RunRequest.of(prompt, ws, AccessLevel.EDIT_FILES, Duration.ofMinutes(1))
                .withModel(Optional.of("asked"))
                // As the launcher sets it, so that the stub's JVM passes text on whatever the locale of the build.
                .withEnvironment(Map.of("LC_ALL", "C.UTF-8"));
        var records = records();
        return new ExecuteRun(records, new JdkProcessLauncher(Interruption.none()), CLOCK, "human:tester").run(records.reserve(),
                subject, adapter, resume.map(request::resuming).orElse(request),
                Optional.of("prompts/work-on-task.md"), Optional.empty(),
                result -> new ExecuteRun.Verdict(RunOutcome.of(status), List.of())).record();
    }

    private Stored run(String script) throws IOException {
        return run(TASK, script, Optional.empty(), "Do it\n", RunOutcome.Status.FINISHED);
    }

    private static Map<String, Object> fields(Stored record) {
        return record.document().frontmatter();
    }

    @Nested
    class TheRecord {

        @Test
        void holdsWhatTheRunWasAndThePromptAndTheStreamsLieBesideIt() throws IOException {
            var record = run("""
                    {"answer": "漢字 ✓", "session-id": "s-1", "model": "stub-1", "cost-usd": 0.5,
                     "tokens": {"input": 1, "output": 2, "cache-read": 3, "cache-write": 4}}
                    """);

            assertEquals("runs/RUN-0001-t-0001-execute.md", record.entry().path());
            var expected = new LinkedHashMap<String, Object>();
            expected.put("handle", "RUN-0001");
            expected.put("status", "finished");
            expected.put("task", TASK.id());
            expected.put("stage", "execute");
            expected.put("template", "prompts/work-on-task.md");
            expected.put("adapter", "stub");
            expected.put("model", "stub-1");
            expected.put("session-id", "s-1");
            expected.put("started", "2026-12-25T10:00:00.000000000Z");
            expected.put("ended", "2026-12-25T10:00:00.000000000Z");
            expected.put("exit-code", 0L);
            expected.put("cost-usd", 0.5);
            expected.put("tokens", Map.of("input", 1L, "output", 2L, "cache-read", 3L, "cache-write", 4L));
            var read = store().read("RUN-0001").document();
            var actual = new LinkedHashMap<>(read.frontmatter());
            assertTrue((Long) actual.get("duration-ms") > 0);
            actual.keySet().retainAll(expected.keySet());
            assertEquals(expected, actual);
            assertEquals("Do it\n", read.body());
            assertEquals(List.of(), store().lint(store().read("RUN-0001")));
            assertTrue(Files.readString(ws.resolve("runs/RUN-0001/stdout.txt")).contains("漢字 ✓"));
            assertEquals("", Files.readString(ws.resolve("runs/RUN-0001/stderr.txt")));
        }

        @Test
        void keepsAPromptThatCitesNamesAndTheMarkerOfGeneratedLinksAsItIs() throws IOException {
            String prompt = "See [text][name].\n\n<!-- Link definitions generated from refs and evidence; do not "
                    + "edit. -->\n[name]: <x>\n\nGo on.";

            run(TASK, "{}", Optional.empty(), prompt, RunOutcome.Status.FINISHED);

            assertEquals(prompt, store().read("RUN-0001").document().body());
        }

        @Test
        void hasNoFieldForTheCommandsOfSetsAndLoopsWhichTheHistoryRecords() {
            var type = types().type("run").orElseThrow();

            assertTrue(type.declares("command"));
            for (var field : List.of("generator", "output-hash", "changed-files")) {
                assertFalse(type.declares(field), field);
            }
        }

        @Test
        void ofATicketHasNoStage() throws IOException {
            var record = run(TICKET, "{}", Optional.empty(), "Decide", RunOutcome.Status.CONSULT);

            assertEquals(TICKET.id(), fields(record).get("ticket"));
            assertEquals("consult", fields(record).get("status"));
            assertFalse(fields(record).containsKey("task"));
            assertFalse(fields(record).containsKey("stage"));
        }

        @Test
        void ofACommandWithoutAShellSaysWhyAndNothingWasLaunched() throws IOException {
            var records = records();
            var adapter = new ExecAdapter("bash", new ShellFinder(true, Map.of(), f -> true), "exit 0");

            var executed = new ExecuteRun(records, (command, directory, environment, stdin, timeout) -> {
                throw new AssertionError("launched " + command);
            }, CLOCK, "human:tester").run(records.reserve(), TASK, adapter,
                    RunRequest.of("", ws, AccessLevel.FULL_AUTO, Duration.ofMinutes(1)), Optional.empty(),
                    Optional.of("exit 0"), result -> new ExecuteRun.Verdict(
                            RunEnding.problemOfCommand(result.process()).orElseThrow(), List.of()));

            assertEquals("aborted", fields(executed.record()).get("status"));
            assertEquals(127L, fields(executed.record()).get("exit-code"));
            assertTrue(Files.readString(ws.resolve("runs/RUN-0001/stderr.txt")).contains(ShellFinder.NO_BASH));
        }

        @Test
        void ofACallThatFailedSaysSoAndNamesTheModelAskedFor() throws IOException {
            var record = run(TASK, "{\"exit\": 1, \"is-error\": true, \"answer\": \"no credits\"}", Optional.empty(),
                    "Do it", RunOutcome.Status.FAILED);

            assertEquals(1L, fields(record).get("exit-code"));
            assertEquals("asked", fields(record).get("model"));
            assertFalse(fields(record).containsKey("cost-usd"));
            assertFalse(fields(record).containsKey("tokens"));
        }

        @Test
        void takesExactlyOneOfTaskAndTicket() {
            for (var subject : List.of(Map.<String, Object>of(), Map.<String, Object>of("task", TASK.id(), "ticket",
                    TICKET.id()), Map.<String, Object>of("ticket", TICKET.id(), "stage", "execute"))) {
                var e = assertThrows(ToolException.class, () -> store().create(new NewDocument("run", "Broken",
                        "finished", "human:tester", null, List.of(), subject, "", ws.resolve("runs"))));

                assertTrue(e.problem().toString().contains("anyOf"), e.problem().toString());
            }
        }
    }

    @Nested
    class TheHandle {

        @Test
        void isReservedByItsDirectoryBeforeARecordExists() {
            assertEquals(List.of("RUN-0001", "RUN-0002"),
                    List.of(records().reserve().toString(), records().reserve().toString()));
            assertTrue(Files.isDirectory(ws.resolve("runs/RUN-0002")));
        }

        @Test
        void isAboveADirectoryACrashedRunLeft() throws IOException {
            Files.createDirectories(ws.resolve("runs/RUN-0007/before"));
            Files.createDirectories(ws.resolve("runs/T-0020-20261119T141500.123456789Z/before"));

            assertEquals("RUN-0008", records().reserve().toString());
        }

        @Test
        void isAboveARecordWhoseDirectoryIsGone() throws IOException {
            run("{}");
            for (var file : List.of("stdout.txt", "stderr.txt", "")) {
                Files.delete(ws.resolve("runs/RUN-0001").resolve(file));
            }

            assertEquals("RUN-0002", records().reserve().toString());
        }

        @Test
        void goesToOneOfTwoReservingAtOnce() {
            var taken = new NioRunDirectories();
            var raced = new RunRecords(new Workspace(ws), store(), new com.gft.tsbo.agenttools.promptrunner.port.RunDirectories() {
                private boolean first = true;

                @Override
                public List<String> names(Path runs) {
                    var names = taken.names(runs);
                    if (first) {
                        first = false;
                        taken.create(runs.resolve("RUN-0001"));
                    }
                    return names;
                }

                @Override
                public boolean create(Path directory) {
                    return taken.create(directory);
                }

                @Override
                public void removeEmpty(Path directory) {
                    taken.removeEmpty(directory);
                }
            }, new NioTextFiles());

            assertEquals(new Handle("RUN", 2), raced.reserve());
        }
    }

    @Nested
    class TheCostOfAResumedSession {

        private Map<String, Object> resumed(String cost) throws IOException {
            return fields(run(TASK, "{\"session-id\": \"s-1\"" + cost + "}", Optional.of("s-1"), "Go on",
                    RunOutcome.Status.FINISHED));
        }

        @Test
        void isTheDifferenceEachTimeItIsResumed() throws IOException {
            run("{\"session-id\": \"s-1\", \"cost-usd\": 0.1}");
            run("{\"session-id\": \"other\", \"cost-usd\": 9}");

            assertEquals(0.2, resumed(", \"cost-usd\": 0.3").get("cost-usd"));
            var again = resumed(", \"cost-usd\": 0.7");
            assertEquals(0.4, again.get("cost-usd"), again.toString());
        }

        @Test
        void isLeftOutWithAWarningAfterARunWithoutOne() throws IOException {
            run("{\"session-id\": \"s-1\"}");

            var fields = resumed(", \"cost-usd\": 0.3");

            assertFalse(fields.containsKey("cost-usd"));
            assertTrue(fields.get("warnings").toString().contains("no recorded cost"), fields.toString());
        }
    }

    @Test
    @DisabledOnOs(OS.WINDOWS)
    void theStubCallsTheAgentCommandsOfItsScriptThroughTheLaunchers() throws IOException {
        var launcher = home.resolve("bin/at-task");
        Files.writeString(launcher, "#!/bin/sh\necho \"$1|$2|$PWD\" >> calls.txt\necho said\nexit 5\n");
        assertTrue(launcher.toFile().setExecutable(true));

        run("{\"commands\": [[\"at-task\", \"log\", \"half way →\"], [\"at-task\", \"finish\", \"T-0001\"]]}");

        assertEquals(List.of("log|half way →|" + ws.toRealPath(), "finish|T-0001|" + ws.toRealPath()),
                Files.readAllLines(ws.resolve("calls.txt")));
        assertTrue(Files.readString(ws.resolve("runs/RUN-0001/stderr.txt"))
                .contains("said\n[at-task finish T-0001] exit 5"));
    }
}
