package com.gft.tsbo.agenttools.assembly;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.testing.Bash;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The {@code sh} launcher starts the JVM with the class archive, and a missing or damaged one changes nothing but the
 * time: above all, the JVM writes no warning about it to stdout, where the Tool's JSON goes.
 */
class ClassArchiveTest {

    private static final String SHARED = "shared objects file (top)";

    @TempDir
    Path dir;

    private Path dist;

    @Test
    void theLauncherUsesTheArchiveAndIgnoresADamagedOne() throws Exception {
        Bash.required();
        dist = dir.resolve("the dist");
        ScratchDist.create(dist, "at-hello");
        var archive = dist.resolve("lib").resolve(WriteClassArchive.FILE);
        var without = hello("");
        assertTrue(without.startsWith("{"), without);

        WriteClassArchive.main(new String[] {dist.toString()});

        assertTrue(Files.isRegularFile(archive));
        assertEquals(without, hello(""));
        assertTrue(hello("-Xlog:class+load").contains(SHARED));

        var whole = Files.readAllBytes(archive);
        for (var damaged : new byte[][] {{}, "no archive".repeat(1000).getBytes(StandardCharsets.UTF_8),
                Arrays.copyOf(whole, whole.length / 2)}) {
            Files.write(archive, damaged);
            assertEquals(without, hello(""), damaged.length + " bytes");
        }
        assertFalse(hello("-Xlog:class+load").contains(SHARED));
    }

    /** What {@code at-hello --version} writes to stdout and stderr together. */
    private String hello(String options) throws Exception {
        var command = new ArrayList<>(ScratchDist.launcher(dist, "at-hello"));
        command.add("--version");
        var builder = new ProcessBuilder(command).directory(dir.toFile()).redirectErrorStream(true);
        builder.environment().put("AGENT_TOOLS_JAVA_OPTS", options);
        builder.environment().remove("AGENT_TOOLS_ARGS_LINE");
        var process = builder.start();
        var output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertTrue(process.waitFor(60, TimeUnit.SECONDS), "the launcher did not end");
        assertEquals(0, process.exitValue(), output);
        return output;
    }
}
