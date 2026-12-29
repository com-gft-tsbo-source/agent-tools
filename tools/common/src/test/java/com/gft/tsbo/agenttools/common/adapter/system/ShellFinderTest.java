package com.gft.tsbo.agenttools.common.adapter.system;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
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
