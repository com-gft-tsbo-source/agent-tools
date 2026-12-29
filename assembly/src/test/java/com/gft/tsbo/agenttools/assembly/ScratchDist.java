package com.gft.tsbo.agenttools.assembly;

import com.gft.tsbo.agenttools.common.testing.Bash;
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
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.stream.Stream;

/**
 * A scratch {@code dist/} for tests that start the real launchers: made from {@code bin/launcher.*}, {@code types/},
 * {@code prompts/} and the jars of this module's test class path, since the real one is assembled only after the tests.
 */
final class ScratchDist {

    private ScratchDist() {
    }

    /** Builds it in {@code dist} with the launchers of {@code executables}. */
    static void create(Path dist, String... executables) throws IOException, URISyntaxException {
        var root = FakeEnvironment.repositoryRoot();
        var bin = Files.createDirectories(dist.resolve("bin"));
        for (var executable : executables) {
            var sh = Files.readString(root.resolve("bin/launcher.sh"), StandardCharsets.UTF_8).replace("\r\n", "\n");
            var file = Files.writeString(bin.resolve(executable), sh.replace("@EXECUTABLE@", executable),
                    StandardCharsets.UTF_8);
            file.toFile().setExecutable(true);
            var cmd = Files.readString(root.resolve("bin/launcher.cmd"), StandardCharsets.UTF_8);
            Files.writeString(bin.resolve(executable + ".cmd"), cmd.replace("@EXECUTABLE@", executable),
                    StandardCharsets.UTF_8);
        }
        copyTree(root.resolve("types"), dist.resolve("types"));
        copyTree(root.resolve("prompts"), dist.resolve("prompts"));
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
    }

    /** A path as both a Windows JVM and Git Bash read it: {@code C:/…}. */
    static String slashes(Path path) {
        return path.toAbsolutePath().toString().replace('\\', '/');
    }

    /** How a command line for the {@code sh} launcher of {@code executable} starts; without bash the test is skipped */
    static List<String> launcher(Path dist, String executable) {
        return List.of(Bash.required(), slashes(dist.resolve("bin").resolve(executable)));
    }

    /** The jars and class directories on the class path, found through the class loader (Surefire may hide them behind a manifest jar). */
    private static List<Path> classPath() throws IOException, URISyntaxException {
        var loader = ScratchDist.class.getClassLoader();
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
