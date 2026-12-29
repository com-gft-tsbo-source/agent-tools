package com.gft.tsbo.agenttools.common.adapter.system;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Which shell a configured name is (TICKET-0182), on a made-up machine, so that Windows is tested everywhere. */
class ShellFinderTest {

    private static final String SYSTEM = "C:\\Windows\\System32";
    private static final String APPS = "C:\\Users\\me\\AppData\\Local\\Microsoft\\WindowsApps";
    private static final Set<String> WSL = Set.of(SYSTEM + "\\bash.exe", APPS + "\\bash.exe");

    private static Optional<String> onWindows(String shell, String path, String... files) {
        return new ShellFinder(true, Map.of("Path", path, "SystemRoot", "C:\\WINDOWS"),
                f -> WSL.contains(f) || Set.of(files).contains(f)).find(shell);
    }

    @Nested
    class ABareBashOnWindows {

        @ParameterizedTest
        @ValueSource(strings = {"bash", "bash.exe", "BASH.EXE"})
        void isTheFirstOnThePathThatIsNotWsls(String shell) {
            assertEquals(Optional.of("D:\\Git\\bin\\bash.exe"), onWindows(shell,
                    SYSTEM + ";" + APPS + ";D:\\Git\\cmd;D:\\Git\\bin;E:\\msys64\\usr\\bin",
                    "D:\\Git\\cmd\\git.exe", "D:\\Git\\bin\\bash.exe", "E:\\msys64\\usr\\bin\\bash.exe"));
        }

        @Test
        void skipsWslsHoweverItsDirectoryIsWritten() {
            assertEquals(Optional.empty(), new ShellFinder(true, Map.of("PATH",
                    "c:/windows/system32/;C:\\Windows\\Sysnative;\"" + APPS + "\\\"", "windir", "C:\\Windows\\"),
                    f -> f.endsWith("bash.exe")).find("bash"));
        }

        @Test
        void isGitsWhenOnlyItsCmdIsOnThePath() {
            assertEquals(Optional.of("C:\\Program Files\\Git\\bin\\bash.exe"), onWindows("bash",
                    SYSTEM + ";C:\\Program Files\\Git\\cmd\\", "C:\\Program Files\\Git\\cmd\\git.exe",
                    "C:\\Program Files\\Git\\bin\\bash.exe"));
        }

        @Test
        void isGitsWhenItsMingwBinIsOnThePath() {
            assertEquals(Optional.of("C:\\Git\\bin\\bash.exe"), onWindows("bash", "C:\\Git\\mingw64\\bin",
                    "C:\\Git\\mingw64\\bin\\git.exe", "C:\\Git\\bin\\bash.exe"));
        }

        @Test
        void onThePathWinsOverTheOneBesideGit() {
            assertEquals(Optional.of("E:\\msys64\\usr\\bin\\bash.exe"), onWindows("bash",
                    "C:\\Git\\cmd;E:\\msys64\\usr\\bin", "C:\\Git\\cmd\\git.exe", "C:\\Git\\bin\\bash.exe",
                    "E:\\msys64\\usr\\bin\\bash.exe"));
        }

        @Test
        void isNoneWithoutOne() {
            assertEquals(Optional.empty(), onWindows("bash", SYSTEM + ";" + APPS + ";;tools;C:\\Shims",
                    "C:\\Shims\\git.exe", "tools\\bash.exe", "C:\\bin\\bash.exe"));
            assertEquals(Optional.empty(), new ShellFinder(true, Map.of(), f -> true).find("bash"));
        }
    }

    /** Java puts an argument with a space between quotes on Windows but leaves the quotes inside as they are. */
    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
        "D:\\bash.exe | echo \"a b\"; exit 2  | -c | \"echo \\\"a b\\\"; exit 2\"",
        "sh           | \"a b\" \"c\"          | -c | \"\\\"a b\\\" \\\"c\\\"\"",
        "sh           | tr '\\\\' / \\           | -c | \"tr '\\\\\\\\' / \\\\\"",
        "sh           | true                 | -c | \"true\"",
        "cmd          | \"a b\" \"c\"          | /d /s /c | \"\"a b\" \"c\"\"",
        "C:\\x\\CMD.EXE | dir C:\\             | /d /s /c | \"dir C:\\\"",
        "pwsh         | dir \"C:\\a b\\\" \\     | -NoProfile -NonInteractive -Command "
                + "| \"dir \\\"C:\\a b\\\\\\\" \\\\\""})
    void onWindowsTheScriptIsQuotedSoThatTheShellReadsItAsItIs(String shell, String script, String flags,
            String quoted) {
        var expected = new ArrayList<>(List.of(shell));
        expected.addAll(List.of(flags.split(" ")));
        expected.add(quoted);
        assertEquals(Optional.of(expected), new ShellFinder(true, Map.of(), f -> false).command(shell, script));
    }

    @ParameterizedTest
    @CsvSource({"bash, bash|-c", "/bin/sh, /bin/sh|-c", "cmd.exe, cmd.exe|/d|/s|/c",
        "pwsh, pwsh|-NoProfile|-NonInteractive|-Command"})
    void elsewhereTheScriptIsOneArgumentAsItIs(String shell, String start) {
        var expected = new ArrayList<>(List.of(start.split("\\|")));
        expected.add("echo \"a b\" \\");
        assertEquals(Optional.of(expected),
                new ShellFinder(false, Map.of(), f -> false).command(shell, "echo \"a b\" \\"));
    }

    @Test
    void withoutABashThereIsNoCommand() {
        assertEquals(Optional.empty(), new ShellFinder(true, Map.of(), f -> true).command("bash", "true"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"C:\\Windows\\System32\\bash.exe", "C:/Git/bin/bash.exe", "sh", "cmd", "pwsh"})
    void anyOtherShellStaysAsItIsGiven(String shell) {
        assertEquals(Optional.of(shell), onWindows(shell, SYSTEM));
    }

    @Test
    void elsewhereBashStaysBash() {
        assertEquals(Optional.of("bash"), new ShellFinder(false, Map.of("PATH", "/usr/bin"), f -> false).find("bash"));
    }
}
