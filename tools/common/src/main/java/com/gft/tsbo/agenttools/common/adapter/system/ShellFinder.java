package com.gft.tsbo.agenttools.common.adapter.system;

import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/**
 * Which program a configured shell is (Which bash the Tools run on Windows, TICKET-0182). A process started as
 * {@code bash} on Windows is WSL's where WSL is installed, since Windows looks into its own directory before the
 * {@code PATH}; that one knows no {@code C:/} paths and gets neither the environment nor the launchers. So a bare
 * {@code bash} there becomes the full path of another one. Paths are handled as text: they are Windows' on every
 * system the tests run on.
 */
public final class ShellFinder {

    /** Why the shell cannot be started when {@link #find} has none. */
    public static final String NO_BASH = "No bash other than WSL's was found on the PATH; install Git for Windows or "
            + "set task.shell to a bash.exe.";

    private static final Pattern ABSOLUTE = Pattern.compile("(?:[A-Za-z]:\\\\|\\\\\\\\).*");

    /** Where {@code git.exe} lies in its installation. */
    private static final Pattern GIT_PROGRAMS = Pattern.compile("(?i)(?:\\\\(?:mingw\\d+|clangarm64))?\\\\(?:cmd|bin)$");

    private final boolean windows;
    private final Map<String, String> environment;
    private final Predicate<String> isFile;

    /** @param isFile whether there is a file at this path */
    public ShellFinder(boolean windows, Map<String, String> environment, Predicate<String> isFile) {
        this.windows = windows;
        this.environment = environment;
        this.isFile = isFile;
    }

    /** On this machine, with the environment of this process, which every shell started from it inherits. */
    public static ShellFinder system() {
        return new ShellFinder(System.getProperty("os.name").toLowerCase(Locale.ROOT).startsWith("windows"),
                System.getenv(), ShellFinder::isFile);
    }

    /**
     * What to start for a {@code task.shell}: a bare {@code bash} on Windows is the first on the {@code PATH} that is
     * not WSL's, else the one of the Git installation whose {@code git.exe} is there; anything else is as given.
     *
     * @return empty when there is no such bash
     */
    public Optional<String> find(String configured) {
        String name = configured.toLowerCase(Locale.ROOT);
        if (!windows || !name.equals("bash") && !name.equals("bash.exe")) {
            return Optional.of(configured);
        }
        var directories = searchPath();
        var candidates = new ArrayList<String>();
        directories.forEach(d -> candidates.add(d + "\\bash.exe"));
        for (var directory : directories) {
            if (isFile.test(directory + "\\git.exe")) {
                candidates.add(GIT_PROGRAMS.matcher(directory).replaceFirst("") + "\\bin\\bash.exe");
            }
        }
        return candidates.stream().filter(isFile).findFirst();
    }

    /** The absolute directories of the {@code PATH} that hold no bash of WSL. */
    private List<String> searchPath() {
        var system = variable("SystemRoot").or(() -> variable("windir")).map(ShellFinder::directory)
                .orElse("C:\\Windows").toLowerCase(Locale.ROOT);
        var found = new ArrayList<String>();
        for (var entry : variable("PATH").orElse("").split(";")) {
            var directory = directory(entry);
            var lower = directory.toLowerCase(Locale.ROOT);
            if (ABSOLUTE.matcher(directory + "\\").matches() && !(lower + "\\").startsWith(system + "\\")
                    && !lower.endsWith("\\microsoft\\windowsapps")) {
                found.add(directory);
            }
        }
        return found;
    }

    /** The names of variables have no case on Windows: {@code Path}, {@code PATH}. */
    private Optional<String> variable(String name) {
        return environment.entrySet().stream().filter(v -> v.getKey().equalsIgnoreCase(name)).map(Map.Entry::getValue)
                .findFirst();
    }

    /** With backslashes, without quotes and a trailing separator. */
    private static String directory(String entry) {
        return entry.replace("\"", "").strip().replace('/', '\\').replaceFirst("\\\\+$", "");
    }

    private static boolean isFile(String path) {
        try {
            return Files.isRegularFile(Path.of(path));
        } catch (InvalidPathException e) {
            return false;
        }
    }
}
