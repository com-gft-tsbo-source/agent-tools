package com.gft.tsbo.agenttools.assembly;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.gft.tsbo.agenttools.common.testing.FakeEnvironment;
import java.io.IOException;
import java.io.OutputStream;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Text with characters outside the ANSI code page reaches a Tool intact through the generated {@code sh} launcher,
 * which hands the arguments over in a file (TICKET-0154). The launcher runs in a scratch dist built from
 * {@code bin/launcher.sh} and the jars of this module's test class path; on Windows through Git Bash.
 */
class LauncherArgumentsTest {

    private static final String TEXT = "arrow → check ✓ CJK 漢字テキスト";

    @TempDir
    Path dir;

    private Path dist;
    private Path workspace;
    private Path tmp;

    @BeforeEach
    void setUp() throws IOException, URISyntaxException {
        assumeTrue(bash(), "bash is needed for the sh launcher");
        var root = FakeEnvironment.repositoryRoot();
        dist = Files.createDirectories(dir.resolve("dist"));
        var launcher = Files.readString(root.resolve("bin/launcher.sh"), StandardCharsets.UTF_8).replace("\r\n", "\n");
        Files.writeString(Files.createDirectories(dist.resolve("bin")).resolve("at-task"),
                launcher.replace("@EXECUTABLE@", "at-task"), StandardCharsets.UTF_8);
        copyTree(root.resolve("types"), dist.resolve("types"));
        var lib = Files.createDirectories(dist.resolve("lib"));
        int n = 0;
        for (var entry : classPath()) {
            var target = lib.resolve("cp" + n++ + ".jar");
            if (Files.isDirectory(entry)) {
                jar(entry, target);
            } else {
                Files.copy(entry, target);
            }
        }
        workspace = Files.createDirectories(dir.resolve("ws"));
        Files.createDirectories(workspace.resolve(".agent-tools"));
        tmp = Files.createDirectories(dir.resolve("tmp"));
    }

    @Test
    void anArrowACheckMarkAndCjkTextComeBackIntactThroughAtTaskLog() throws Exception {
        assertEquals(0, atTask("create", "--title", "Probe", "--no-preflight").exit());

        var log = atTask("log", "T-0001", "--message", TEXT);
        var show = atTask("show", "T-0001");

        assertEquals(0, log.exit(), log.stderr());
        assertEquals(0, show.exit(), show.stderr());
        assertTrue(show.stdout().contains("log lifecycle — " + TEXT), show.stdout());
        try (var left = Files.list(tmp)) {
            assertEquals(List.of(), left.toList(), "the launcher removes the arguments file");
        }
    }

    @Test
    void theExitCodeOfTheToolComesBackThroughTheLauncher() throws Exception {
        var run = atTask("show", "T-0404");

        assertEquals(3, run.exit(), run.stderr());
        assertTrue(run.stderr().contains("T-0404"), run.stderr());
    }

    private record Run(int exit, String stdout, String stderr) {
    }

    private Run atTask(String... args) throws IOException, InterruptedException {
        var command = new ArrayList<>(List.of("bash", slashes(dist.resolve("bin/at-task"))));
        command.addAll(List.of(args));
        var builder = new ProcessBuilder(command).directory(workspace.toFile());
        builder.environment().put("AGENT_TOOLS_COMMON_AUTHOR", "human:tester");
        builder.environment().put("TMPDIR", slashes(tmp));
        builder.environment().remove("AGENT_TOOLS_ARGS_FILE");
        var stderrFile = dir.resolve("stderr");
        builder.redirectError(stderrFile.toFile());
        var process = builder.start();
        var stdout = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertTrue(process.waitFor(120, TimeUnit.SECONDS), "the launcher did not end");
        return new Run(process.exitValue(), stdout, Files.readString(stderrFile, StandardCharsets.UTF_8));
    }

    /** A path as both a Windows JVM and Git Bash read it: {@code C:/…}. */
    private static String slashes(Path path) {
        return path.toAbsolutePath().toString().replace('\\', '/');
    }

    private static boolean bash() {
        try {
            return new ProcessBuilder("bash", "-c", "true").start().waitFor() == 0;
        } catch (IOException | InterruptedException e) {
            return false;
        }
    }

    /** The jars and class directories on the class path, found through the class loader (Surefire may hide them behind a manifest jar). */
    private static List<Path> classPath() throws IOException, URISyntaxException {
        var loader = LauncherArgumentsTest.class.getClassLoader();
        var entries = new ArrayList<Path>();
        for (URL url : Collections.list(loader.getResources("META-INF/MANIFEST.MF"))) {
            if (url.getProtocol().equals("jar")) {
                var file = url.getPath().substring(0, url.getPath().indexOf("!/"));
                entries.add(Path.of(URI.create(file)));
            }
        }
        for (URL url : Collections.list(loader.getResources(""))) {
            if (url.getProtocol().equals("file")) {
                entries.add(Path.of(url.toURI()));
            }
        }
        return entries.stream().distinct().toList();
    }

    private static void jar(Path directory, Path target) throws IOException {
        try (var out = new JarOutputStream(Files.newOutputStream(target)); Stream<Path> files = Files.walk(directory)) {
            for (var file : files.filter(Files::isRegularFile).toList()) {
                out.putNextEntry(new JarEntry(directory.relativize(file).toString().replace('\\', '/')));
                Files.copy(file, (OutputStream) out);
                out.closeEntry();
            }
        }
    }

    private static void copyTree(Path from, Path to) throws IOException {
        try (Stream<Path> files = Files.walk(from)) {
            for (var file : files.toList()) {
                var target = to.resolve(from.relativize(file).toString());
                if (Files.isDirectory(file)) {
                    Files.createDirectories(target);
                } else {
                    Files.copy(file, target);
                }
            }
        }
    }
}
