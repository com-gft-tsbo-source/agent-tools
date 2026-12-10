package com.gft.tsbo.agenttools.common.adapter.cli;

import com.gft.tsbo.agenttools.common.port.operation.OperationHandler;
import com.gft.tsbo.agenttools.common.port.operation.Result;

import com.gft.tsbo.agenttools.common.testing.CliHarness;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LauncherTest {

    @TempDir
    Path dir;

    @Test
    void aBrokenContractIsAnInternalErrorListingItsViolations() {
        var run = new CliHarness(new SampleModule("contracts/broken.yaml"), dir, dir).run("at-broken", "--help");

        assertEquals(1, run.exit());
        assertEquals("", run.stdout());
        var problem = run.problem();
        assertTrue(problem.get("detail").toString().contains("broken.yaml is invalid"), problem.toString());
        assertEquals(12, ((List<?>) problem.get("violations")).size());
    }

    @Test
    void anArgumentWithAReplacementCharacterIsRefusedBeforeAnyCommandRuns() {
        var run = new CliHarness(new SampleModule(), dir, dir).run("at-sample", "item", "add", "open \uFFFD\uFFFD done");

        assertEquals(2, run.exit());
        assertEquals("", run.stdout());
        var detail = run.problem().get("detail").toString();
        assertTrue(detail.contains("[3]") && detail.contains("U+FFFD") && detail.contains("UTF-8 locale"), detail);
    }

    @Test
    void argumentsWithOtherNonAsciiCharactersPass() {
        assertEquals(List.of(), Launcher.damagedArguments(List.of("open · quality-check", "a — b", "→")));
        assertEquals(List.of(2), Launcher.damagedArguments(List.of("ok", "x\uFFFDy")));
    }

    @Test
    void handlersMustMatchTheContract() {
        var incomplete = new SampleModule() {
            @Override
            public Map<String, OperationHandler> handlers() {
                return Map.of("item.add", (request, context) -> Result.ok(null), "extra", (request, context) -> Result.ok(null));
            }
        };

        var run = new CliHarness(incomplete, dir, dir).run("at-sample", "item", "list");

        assertEquals(1, run.exit());
        var detail = run.problem().get("detail").toString();
        assertTrue(detail.contains("operations without a handler") && detail.contains("item.list"), detail);
        assertTrue(detail.contains("handlers without an operation: [extra]"), detail);
    }
}
