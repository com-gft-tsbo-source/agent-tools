package com.gft.tsbo.agenttools.assembly;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.testing.Bash;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Text with characters outside the ANSI code page reaches a Tool intact through the generated {@code sh} launcher,
 * which hands the arguments over in a file (TICKET-0154), found a directory for without a writable {@code TMPDIR}
 * too (TICKET-0158), and so does the raw argument text {@code launcher.cmd} hands to it (TICKET-0157). The launcher
 * runs in a {@link ScratchDist}; on Windows through Git Bash. Every call stands in a script file in UTF-8, so that
 * the locale of the build touches no argument (TICKET-0162).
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
        Bash.required();
        dist = dir.resolve("dist");
        ScratchDist.create(dist, "at-task");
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

    @Test
    void theArgumentTextOfLauncherCmdIsSplitAsWindowsDoes() throws Exception {
        assertEquals(0, atTask("create", "--title", "Probe", "--no-preflight").exit());
        var body = Files.writeString(dir.resolve("body.json"), "{\"description\": \"From the file.\"}");

        var log = script("AGENT_TOOLS_ARGS_LINE=" + quoted(" log T-0001 --message \"" + TEXT + " \\\"q\\\" * @x\"")
                + " " + launcher());
        var update = script("AGENT_TOOLS_ARGS_LINE="
                + quoted(" update T-0001 --revision 1 --body @" + ScratchDist.slashes(body)) + " " + launcher());
        var show = atTask("show", "T-0001");

        assertEquals(0, log.exit(), log.stderr());
        assertEquals(0, update.exit(), update.stderr());
        assertTrue(show.stdout().contains("log lifecycle — " + TEXT + " \\\"q\\\" * @x"), show.stdout());
        assertTrue(show.stdout().contains("From the file."), show.stdout());
    }

    @Test
    void theArgumentTextOfLauncherCmdDoesNotReachTheProcessesOfTheTool() throws Exception {
        var run = script("export AGENT_TOOLS_ARGS_LINE=' a  \"b c\"'; JAVA_HOME=" + fakeJava() + " " + launcher());

        assertEquals(List.of("line=unset", "form=line", "args= a  \"b c\""), run.stdout().lines().skip(1).toList(),
                run.stderr());
    }

    @Test
    void withoutAWritableTmpdirTheFileGoesToTempThenHomeThenTheInstallation() throws Exception {
        var temp = Files.createDirectories(dir.resolve("temp dir"));
        var home = Files.createDirectories(dir.resolve("home"));
        var gone = dir.resolve("gone");

        assertEquals("temp dir", directoryOfTheFile(gone, temp, home));
        assertEquals("home", directoryOfTheFile(gone, gone, home));
        assertEquals("dist", directoryOfTheFile(gone, gone, gone));
        assertEquals("tmp", directoryOfTheFile(tmp, temp, home));
        for (var directory : List.of(tmp, temp, home, dist)) {
            try (var files = Files.list(directory)) {
                assertEquals(List.of(), files.filter(Files::isRegularFile).toList(), "the launcher removes the file");
            }
        }
    }

    @Test
    void withoutAnyWritableDirectoryTheLauncherRefusesAndNamesTheFix() throws Exception {
        var bin = Files.createDirectories(dir.resolve("failing"));
        Files.writeString(bin.resolve("mktemp"), "#!/bin/sh\nexit 1\n").toFile().setExecutable(true);

        var run = script("PATH=$(cd " + quoted(ScratchDist.slashes(bin)) + " && pwd):$PATH; export PATH\nJAVA_HOME="
                + fakeJava() + " " + launcher() + " show T-0001");

        assertEquals(1, run.exit());
        assertEquals("", run.stdout());
        assertTrue(run.stderr().startsWith("at-task: ") && run.stderr().contains("set TMPDIR to a writable directory"),
                run.stderr());
    }

    /** The name of the directory the launcher creates the arguments file in, with these as TMPDIR, TEMP and HOME. */
    private String directoryOfTheFile(Path tmpdir, Path temp, Path home) throws IOException, InterruptedException {
        var run = script("TMPDIR=" + quoted(ScratchDist.slashes(tmpdir)) + " TEMP=" + quoted(ScratchDist.slashes(temp))
                + " HOME=" + quoted(ScratchDist.slashes(home)) + " JAVA_HOME=" + fakeJava() + " " + launcher()
                + " " + quoted(TEXT));
        assertEquals(0, run.exit(), run.stderr());
        assertEquals("", run.stderr());
        var lines = run.stdout().lines().toList();
        assertEquals(List.of("line=unset", "form=nul", "args=" + TEXT), lines.subList(1, lines.size()));
        return Path.of(lines.get(0)).getParent().getFileName().toString();
    }

    /** A JAVA_HOME, quoted, whose java prints where the arguments file is, in which form and what it holds. */
    private String fakeJava() throws IOException {
        var home = dir.resolve("fake java");
        var java = Files.createDirectories(home.resolve("bin")).resolve("java");
        Files.writeString(java, """
                #!/bin/sh
                echo "$AGENT_TOOLS_ARGS_FILE"
                echo "line=${AGENT_TOOLS_ARGS_LINE-unset}"
                form=
                for a in "$@"; do case $a in -Dagent-tools.args=*) form=${a#*=} ;; esac; done
                echo "form=$form"
                printf 'args=%s\\n' "$(tr -d '\\000' <"$AGENT_TOOLS_ARGS_FILE")"
                """);
        java.toFile().setExecutable(true);
        return quoted(ScratchDist.slashes(home));
    }

    private record Run(int exit, String stdout, String stderr) {
    }

    private Run atTask(String... args) throws IOException, InterruptedException {
        return script(launcher() + " " + Stream.of(args).map(LauncherArgumentsTest::quoted)
                .collect(Collectors.joining(" ")));
    }

    /** The launcher of at-task as words of a script. */
    private String launcher() {
        return ScratchDist.launcher(dist, "at-task").stream().map(LauncherArgumentsTest::quoted)
                .collect(Collectors.joining(" "));
    }

    /** As one literal word of a script. */
    private static String quoted(String text) {
        return "'" + text.replace("'", "'\\''") + "'";
    }

    /** Runs {@code commands} from a script file in UTF-8 in the scratch Workspace. */
    private Run script(String commands) throws IOException, InterruptedException {
        var file = Files.writeString(dir.resolve("script.sh"), commands + "\n", StandardCharsets.UTF_8);
        var builder = new ProcessBuilder(Bash.required(), ScratchDist.slashes(file)).directory(workspace.toFile());
        builder.environment().put("AGENT_TOOLS_COMMON_AUTHOR", "human:tester");
        builder.environment().put("TMPDIR", ScratchDist.slashes(tmp));
        builder.environment().remove("AGENT_TOOLS_ARGS_FILE");
        builder.environment().remove("AGENT_TOOLS_ARGS_LINE");
        var stderrFile = dir.resolve("stderr");
        builder.redirectError(stderrFile.toFile());
        var process = builder.start();
        var stdout = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertTrue(process.waitFor(120, TimeUnit.SECONDS), "the launcher did not end");
        return new Run(process.exitValue(), stdout, Files.readString(stderrFile, StandardCharsets.UTF_8));
    }
}
