package com.gft.tsbo.agenttools.promptrunner.adapter.system;

import com.gft.tsbo.agenttools.promptrunner.domain.ProcessResult;
import com.gft.tsbo.agenttools.promptrunner.port.ProcessLauncher;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/** A {@link ProcessLauncher} on {@link ProcessBuilder}; stdout and stderr are read as UTF-8. */
public final class JdkProcessLauncher implements ProcessLauncher {

    @Override
    public ProcessResult run(List<String> command, Path workingDirectory, Map<String, String> environment,
            String stdin) {
        var builder = new ProcessBuilder(command).directory(workingDirectory.toFile());
        builder.environment().putAll(environment);
        long start = System.nanoTime();
        Process process;
        try {
            process = builder.start();
        } catch (IOException e) {
            return new ProcessResult(ProcessResult.NOT_STARTED, "", "Cannot start '" + command.get(0) + "': "
                    + e.getMessage(), since(start));
        }
        // The process may print before it has read all of stdin, so the streams are read beside the writing.
        var stdout = CompletableFuture.supplyAsync(() -> read(process.getInputStream()));
        var stderr = CompletableFuture.supplyAsync(() -> read(process.getErrorStream()));
        write(process, stdin);
        try {
            int exit = process.waitFor();
            return new ProcessResult(exit, stdout.join(), stderr.join(), since(start));
        } catch (InterruptedException e) {
            process.destroyForcibly();
            Thread.currentThread().interrupt();
            return new ProcessResult(130, "", "interrupted", since(start));
        }
    }

    /** A process may end without reading its stdin; how it ended says more than the broken pipe. */
    private static void write(Process process, String text) {
        try (var out = process.getOutputStream()) {
            out.write(text.getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            // see above
        }
    }

    private static Duration since(long start) {
        return Duration.ofNanos(System.nanoTime() - start);
    }

    private static String read(InputStream in) {
        try (in) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
