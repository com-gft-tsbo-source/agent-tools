package com.gft.tsbo.agenttools.common.adapter.local;

import com.gft.tsbo.agenttools.common.adapter.cli.SampleModule;
import com.gft.tsbo.agenttools.common.adapter.json.GsonJsonCodec;
import com.gft.tsbo.agenttools.common.adapter.system.NioTextFiles;
import com.gft.tsbo.agenttools.common.adapter.yaml.SnakeYamlCodec;
import com.gft.tsbo.agenttools.common.domain.StopReason;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.Workspace;
import com.gft.tsbo.agenttools.common.domain.contract.Contract;
import com.gft.tsbo.agenttools.common.domain.contract.InvalidContractException;
import com.gft.tsbo.agenttools.common.port.operation.Result;
import com.gft.tsbo.agenttools.common.port.operation.ToolModule;
import com.gft.tsbo.agenttools.common.testing.CliHarness;
import com.gft.tsbo.agenttools.common.testing.FakeEnvironment;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LocalCallsTest {

    @TempDir
    Path dir;

    private Path ws;

    @BeforeEach
    void setUp() throws IOException {
        ws = Files.createDirectories(dir.resolve("ws/.agent-tools")).getParent();
        Files.writeString(ws.resolve(".agent-tools/config.yaml"), "calls:\n  colour: green\n");
    }

    private LocalCalls calls(Optional<Path> configFile, String... chain) {
        var scope = new LocalCalls.Scope(new FakeEnvironment(ws, dir.resolve("home")), new NioTextFiles(),
                new SnakeYamlCodec(), new GsonJsonCodec(), Clock.fixed(Instant.EPOCH, ZoneOffset.UTC),
                Optional.of(new Workspace(ws)), configFile, tool -> Logger.getLogger("com.gft.tsbo.agenttools." + tool),
                CliHarness.CONTRACTS);
        return new LocalCalls(() -> List.of(new SampleModule(), new CallsModule()), scope, List.of(chain));
    }

    private LocalCalls calls() {
        return calls(Optional.empty());
    }

    /** A Tool drawing a graph with the given style classes. */
    private static ToolModule drawing(Map<String, String> classes) {
        return new SampleModule() {
            @Override
            public Map<String, String> graphClasses() {
                return classes;
            }
        };
    }

    @Test
    void graphClassesAreTheUnionOverAllToolsTheFirstDeclarationWinning() {
        var calls = new LocalCalls(() -> List.of(drawing(Map.of("open", "fill:#fff")), new CallsModule(),
                drawing(Map.of("open", "fill:#000", "closed", "fill:#111"))), null, List.of());

        assertEquals(Map.of("open", "fill:#fff", "closed", "fill:#111"), calls.graphClasses());
    }

    @Test
    void contractsAreThoseOfAllToolsLoadedOnce() {
        var contracts = calls().contracts();

        assertEquals(List.of("sample", "calls"), contracts.stream().map(Contract::tool).toList());
        assertSame(contracts.get(0), calls().contracts().get(0));
        assertThrows(UnsupportedOperationException.class, contracts::clear);
    }

    @Test
    void anInvalidContractIsReportedByContractsAsItIs() {
        var scope = new LocalCalls.Scope(null, null, null, null, null, Optional.empty(), Optional.empty(), null,
                CliHarness.CONTRACTS);
        var calls = new LocalCalls(() -> List.of(new SampleModule("contracts/broken.yaml")), scope, List.of());

        assertThrows(InvalidContractException.class, calls::contracts);
        assertThrows(InvalidContractException.class, calls::contracts);
    }

    private ToolException failure(LocalCalls calls, String executable, String operation, Map<String, Object> parameters,
            Object body) {
        return assertThrows(ToolException.class, () -> calls.call(executable, operation, parameters, body));
    }

    @Test
    void returnsTheBodyAsAPlainTreeWithTheDefaultsFilledIn() {
        var result = calls().call("at-sample", "item.list", Map.of("status", List.of("open")), null);

        var parameters = (Map<?, ?>) ((Map<?, ?>) result).get("parameters");
        assertEquals(Map.of("limit", 10L, "status", List.of("open")), parameters);
    }

    @Test
    void aReportWithErrorsIsReturnedAsItsBody() {
        var result = calls().call("at-sample", "verify", Map.of("files", List.of("bad.txt")), null);

        assertEquals(Map.of("errors", 1L, "issues", List.of(Map.of("file", "bad.txt"))), result);
    }

    @Test
    void aStopIsReturnedOnlyWhereTheCallerAsksForIt() {
        var stopped = calls().callOrStop("at-sample", "note", Map.of("busy", true), null);

        assertEquals(Result.stopped(StopReason.BUSY, Map.of("running", "T-0001")), stopped);
        assertEquals(Result.ok(Map.of("text", "Line one.\nLine two.", "words", 4L)),
                calls().callOrStop("at-sample", "note", Map.of(), null));
        var refused = failure(calls(), "at-sample", "note", Map.of("busy", true), null);
        assertEquals(1, refused.problem().exit().code());
        assertTrue(refused.problem().detail().contains("stopped instead of returning"), refused.problem().detail());
        assertEquals(2, assertThrows(ToolException.class, () -> calls().callOrStop("at-sample", "item.list",
                Map.of("limit", "ten"), null)).problem().exit().code(), "a failure stays one");
    }

    @Test
    void anOperationTheExecutableDoesNotExposeIsInternal() {
        var e = failure(calls(), "at-sample", "purge", Map.of(), null);

        assertEquals(1, e.problem().exit().code());
        assertTrue(e.problem().detail().contains("at-sample has no operation 'purge'"), e.problem().detail());
        assertEquals(1, failure(calls(), "at-nothing", "find", Map.of(), null).problem().exit().code());
    }

    @Test
    void aRequestBreakingTheContractIsAUsageError() {
        var e = failure(calls(), "at-sample", "item.list", Map.of("limit", "ten"), null);

        assertEquals(2, e.problem().exit().code());
        assertTrue(e.problem().detail().startsWith("at-sample item list: limit must be an integer"),
                e.problem().detail());
    }

    @ParameterizedTest
    @ValueSource(longs = {2, 3, 4, 5, 14})
    void aFailureKeepsItsExitCodeAndNamesTheCall(long exit) {
        var e = failure(calls(), "at-calls", "fail", Map.of("exit", exit), null);

        assertEquals(exit, e.problem().exit().code());
        assertEquals("at-calls fail: Failed as asked.", e.problem().detail());
        var problem = (Map<?, ?>) e.problem().extensions().get("problem");
        assertEquals(3L, problem.get("revision"));
    }

    @Test
    void anyOtherExceptionIsInternal() {
        var e = failure(calls(), "at-calls", "fail", Map.of("exit", 99L), null);

        assertEquals(1, e.problem().exit().code());
        assertTrue(e.problem().detail().contains("no exit code 99"), e.problem().detail());
    }

    @Test
    void aCallIntoAnExecutableAlreadyInTheChainIsRefused() {
        var e = failure(calls(), "at-calls", "back", Map.of(), null);

        assertEquals(1, e.problem().exit().code());
        assertTrue(e.problem().detail().contains("at-calls → at-calls"), e.problem().detail());
        assertEquals(1, failure(calls(Optional.empty(), "at-calls"), "at-calls", "context", Map.of(), null)
                .problem().exit().code());
    }

    @Test
    void aLeafMayBeCalledWhileItsExecutableIsInTheChain() {
        assertEquals(Map.of("leaf", true), calls(Optional.empty(), "at-sample", "at-calls")
                .call("at-calls", "leaf", Map.of(), null));
    }

    @Test
    void aLeafCallsNoTool() {
        var e = failure(calls(), "at-calls", "leaf-calling", Map.of(), null);

        assertEquals(1, e.problem().exit().code());
        assertTrue(e.problem().detail().contains("at-calls leaf-calling is a leaf operation and calls no Tool"),
                e.problem().detail());
    }

    @Test
    void executablesAreThoseOfEveryToolOnTheClassPath() {
        assertEquals(java.util.Set.of("at-calls", "at-sample", "at-sample-admin"), calls().executables());
    }

    @Test
    void streamingAndStoppingOperationsCannotBeCalled() {
        assertEquals(1, failure(calls(), "at-sample", "run", Map.of("until", "done"), null).problem().exit().code());
        assertEquals(1, failure(calls(), "at-sample", "note", Map.of("busy", true), null).problem().exit().code());
    }

    @Test
    void aCalledOperationHasNoStdin() {
        var e = failure(calls(), "at-calls", "stdin", Map.of(), null);

        assertEquals(2, e.problem().exit().code());
        assertTrue(e.problem().detail().contains("no stdin"), e.problem().detail());
    }

    @Test
    void theCalleeHasItsOwnConfigFromTheCallersConfigFileAndItsOwnLogger() throws IOException {
        var extra = Files.writeString(ws.resolve("extra.yaml"), "calls:\n  colour: red\n");

        assertEquals(Map.of("logger", "com.gft.tsbo.agenttools.calls", "colour", "green", "workspace",
                ws.toString()), calls().call("at-calls", "context", Map.of(), null));
        assertEquals("red", ((Map<?, ?>) calls(Optional.of(extra)).call("at-calls", "context", Map.of(), null))
                .get("colour"));
    }

    @Test
    void movedToAnotherWorkspaceTheCallsRunThereWithItsConfiguration() throws IOException {
        var other = Files.createDirectories(dir.resolve("other/.agent-tools")).getParent();
        Files.writeString(other.resolve(".agent-tools/config.yaml"), "calls:\n  colour: blue\n");
        var calls = calls(Optional.empty(), "at-sample");

        var moved = calls.in(new Workspace(other), new CallsModule());

        var called = (Map<?, ?>) moved.call("at-calls", "context", Map.of(), null);
        assertEquals("blue", called.get("colour"));
        assertEquals(other.toString(), called.get("workspace"));
        assertEquals(other, moved.requireWorkspace().root());
        assertEquals("blue", moved.config().getString("calls", "colour").orElseThrow());
        assertEquals(ws.toString(), ((Map<?, ?>) calls.call("at-calls", "context", Map.of(), null))
                .get("workspace"), "the calls it came from stay where they were");
        assertEquals(ws, moved.in(new Workspace(ws)).requireWorkspace().root());
        var refused = assertThrows(ToolException.class,
                () -> moved.call("at-sample", "item.list", Map.of(), null));
        assertTrue(refused.problem().detail().contains("at-sample → at-sample"), refused.problem().detail());
    }

    @Test
    void aLeafMovedToAnotherWorkspaceStillCallsNoTool() {
        var moved = calls().forLeaf("at-calls leaf").in(new Workspace(ws), new CallsModule());

        assertThrows(ToolException.class, () -> moved.call("at-sample", "item.list", Map.of(), null));
    }
}
