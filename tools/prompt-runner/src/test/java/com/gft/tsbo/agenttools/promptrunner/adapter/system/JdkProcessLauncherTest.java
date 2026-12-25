package com.gft.tsbo.agenttools.promptrunner.adapter.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class JdkProcessLauncherTest {

    /** The process under test: echoes stdin, names its directory and variable on stderr, exits with 3. */
    public static final class Echo {
        public static void main(String[] args) throws IOException {
            System.out.write(System.in.readAllBytes());
            System.out.flush();
            System.err.println(Path.of("").toAbsolutePath().getFileName() + " " + System.getenv("AT_TEST"));
            System.exit(3);
        }
    }

    /** Ends without reading its stdin. */
    public static final class Deaf {
        public static void main(String[] args) {
            System.exit(4);
        }
    }

    @TempDir
    Path dir;

    private static List<String> java(Class<?> main) {
        return List.of(Path.of(System.getProperty("java.home"), "bin", "java").toString(), "-cp",
                System.getProperty("java.class.path"), main.getName());
    }

    @Test
    void passesStdinDirectoryAndEnvironmentAndKeepsTheStreamsApart() {
        // Larger than the pipes, so that writing and reading must go on side by side.
        String prompt = "漢字 → ✓\n".repeat(20_000);

        var result = new JdkProcessLauncher().run(java(Echo.class), dir, Map.of("AT_TEST", "set"), prompt);

        assertEquals(3, result.exitCode());
        assertEquals(prompt, result.stdout());
        assertEquals(dir.getFileName() + " set", result.stderr().strip());
        assertTrue(result.duration().toNanos() > 0);
    }

    @Test
    void aProcessThatNeverReadsItsStdinEndsWithItsOwnExitCode() {
        var result = new JdkProcessLauncher().run(java(Deaf.class), dir, Map.of(), "x".repeat(1_000_000));

        assertEquals(4, result.exitCode());
    }

    @Test
    void aCommandThatCannotStartIsExit127() {
        var result = new JdkProcessLauncher().run(List.of("no-such-ai-cli"), dir, Map.of(), "");

        assertEquals(127, result.exitCode());
        assertTrue(result.stderr().startsWith("Cannot start 'no-such-ai-cli'"), result.stderr());
    }
}
