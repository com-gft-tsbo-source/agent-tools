package com.gft.tsbo.agenttools.common.adapter.cli;

import com.gft.tsbo.agenttools.common.port.operation.OperationHandler;
import com.gft.tsbo.agenttools.common.port.operation.Result;

import com.gft.tsbo.agenttools.common.testing.CliHarness;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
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
    void theArgumentsHandedOverInAFileAreReadAsUtf8EachEndedByANul() throws IOException {
        var file = Files.write(dir.resolve("args"), "log\0T-0001\0--message\0→ ✓ 漢字\0\0".getBytes(StandardCharsets.UTF_8));

        assertEquals(List.of("log", "T-0001", "--message", "→ ✓ 漢字", ""), Launcher.handedOver(file));
        assertEquals(List.of(), Launcher.handedOver(Files.write(dir.resolve("none"), new byte[0])));
    }

    @Test
    void bytesThatAreNotUtf8BecomeReplacementCharactersTheGuardRefuses() throws IOException {
        var file = Files.write(dir.resolve("args"), new byte[] {'o', 'k', 0, 'c', 'a', 'f', (byte) 0xE9, 0});

        var arguments = Launcher.handedOver(file);

        assertEquals(List.of("ok", "caf�"), arguments);
        assertEquals(List.of(2), Launcher.damagedArguments(arguments));
    }

    @Test
    void theArgumentTextOfLauncherCmdIsReadAsUtf8AndSplit() throws IOException {
        var file = Files.writeString(dir.resolve("args"), " log T-0001 --message \"→ ✓ 漢字\" ");

        assertEquals(List.of("log", "T-0001", "--message", "→ ✓ 漢字"), Launcher.handedOverAsLine(file));
    }

    @Test
    void aMissingArgumentsFileCannotBeRead() {
        assertThrows(IOException.class, () -> Launcher.handedOver(dir.resolve("gone")));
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
