package com.gft.tsbo.agenttools.assembly;

import com.gft.tsbo.agenttools.common.adapter.cli.Launcher;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Writes {@code <dist-dir>/lib/agent-tools.jsa}, a class archive (CDS) with the classes a Tool call loads, so that
 * the launchers start faster. The classes are those of one {@code at-prompt-runner next}, which calls
 * {@code at-task}, {@code at-roadmap} and {@code at-doc}, in a temporary Workspace with one Task.
 *
 * <p>The archive only saves time: the JVM ignores one that does not fit it or the jars. So when none can be written,
 * the build goes on and says so.
 *
 * <p>Usage: {@code WriteClassArchive <dist-dir>}, after the jars, the types and the contract copies are in place
 */
public final class WriteClassArchive {

    /** In {@code lib/}; the launchers name it too. */
    static final String FILE = "agent-tools.jsa";

    private WriteClassArchive() {
    }

    public static void main(String[] args) throws IOException, InterruptedException {
        var dist = Path.of(args[0]).toAbsolutePath().normalize();
        var archive = dist.resolve("lib").resolve(FILE);
        Files.deleteIfExists(archive);
        var workspace = Files.createTempDirectory("agent-tools-archive");
        try {
            Files.createDirectories(workspace.resolve(".agent-tools"));
            run(dist, workspace, List.of(), "at-task", "create", "--title", "Probe", "--no-preflight");
            run(dist, workspace, List.of("-XX:ArchiveClassesAtExit=" + slashes(archive)), "at-prompt-runner", "next");
            if (!Files.isRegularFile(archive)) {
                throw new IOException("the JVM wrote none");
            }
            // The JVM writes it read-only, and Windows deletes no such file with the next clean.
            archive.toFile().setWritable(true);
            System.out.println("[assembly] class archive " + FILE + " (" + Files.size(archive) / 1024 + " KB)");
        } catch (IOException e) {
            Files.deleteIfExists(archive);
            System.out.println("[assembly] no class archive, the Tools start slower: " + e.getMessage());
        } finally {
            delete(workspace);
        }
    }

    /** Runs an executable as its launcher does, with this JVM's Java. */
    private static void run(Path dist, Path workspace, List<String> options, String... call)
            throws IOException, InterruptedException {
        var command = new ArrayList<String>();
        command.add(Path.of(System.getProperty("java.home"), "bin", "java").toString());
        command.addAll(options);
        command.add("-Dagent-tools.home=" + slashes(dist));
        command.add("-cp");
        command.add(slashes(dist) + "/lib/*");
        command.add(Launcher.class.getName());
        command.addAll(List.of(call));
        var output = workspace.resolve("output.txt");
        var builder = new ProcessBuilder(command).directory(workspace.toFile()).redirectErrorStream(true)
                .redirectOutput(output.toFile());
        builder.environment().keySet().removeIf(name -> name.startsWith("AGENT_TOOLS_"));
        builder.environment().put("AGENT_TOOLS_COMMON_AUTHOR", "human:build");
        var process = builder.start();
        if (!process.waitFor(2, TimeUnit.MINUTES)) {
            process.destroyForcibly().waitFor();
            throw new IOException(call[0] + " did not end");
        }
        if (process.exitValue() != 0) {
            throw new IOException(String.join(" ", call) + " ended with exit " + process.exitValue() + ": "
                    + Files.readString(output, StandardCharsets.UTF_8));
        }
    }

    /** A path as the {@code sh} launcher passes it on Windows too: the archive holds the class path it was made with. */
    private static String slashes(Path path) {
        return path.toString().replace('\\', '/');
    }

    private static void delete(Path directory) throws IOException {
        try (var files = Files.walk(directory)) {
            for (var file : files.sorted(Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(file);
            }
        }
    }
}
