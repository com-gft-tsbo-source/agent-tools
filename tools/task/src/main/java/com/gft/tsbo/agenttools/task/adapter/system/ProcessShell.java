package com.gft.tsbo.agenttools.task.adapter.system;

import com.gft.tsbo.agenttools.common.adapter.system.ShellFinder;
import com.gft.tsbo.agenttools.task.port.Shell;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

/** A {@link Shell} on {@link ProcessBuilder}; stdin is closed, stdout and stderr are read as UTF-8. */
public final class ProcessShell implements Shell {

    private final ShellFinder finder;

    public ProcessShell(ShellFinder finder) {
        this.finder = finder;
    }

    @Override
    public Outcome run(String shell, String script, Path workingDirectory, Duration timeout) {
        var command = finder.command(shell, script);
        if (command.isEmpty()) {
            return new Outcome(127, "", "Cannot start the shell '" + shell + "': " + ShellFinder.NO_BASH, false);
        }
        var builder = new ProcessBuilder(command.get()).directory(workingDirectory.toFile())
                .redirectInput(ProcessBuilder.Redirect.from(nullDevice()));
        Process process;
        try {
            process = builder.start();
        } catch (IOException e) {
            return new Outcome(127, "", "Cannot start the shell '" + shell + "': " + e.getMessage(), false);
        }
        var stdout = CompletableFuture.supplyAsync(() -> read(process.getInputStream()));
        var stderr = CompletableFuture.supplyAsync(() -> read(process.getErrorStream()));
        try {
            boolean finished = timeout == null ? waitFor(process) : process.waitFor(timeout.toMillis(),
                    TimeUnit.MILLISECONDS);
            if (!finished) {
                process.descendants().forEach(ProcessHandle::destroyForcibly);
                process.destroyForcibly();
                return new Outcome(-1, stdout.getNow(""), stderr.getNow(""), true);
            }
            return new Outcome(process.exitValue(), stdout.get(), stderr.get(), false);
        } catch (InterruptedException e) {
            process.destroyForcibly();
            Thread.currentThread().interrupt();
            return new Outcome(130, "", "interrupted", false);
        } catch (ExecutionException e) {
            throw new UncheckedIOException(new IOException("Cannot read the shell's output", e.getCause()));
        }
    }

    private static boolean waitFor(Process process) throws InterruptedException {
        process.waitFor();
        return true;
    }

    private static File nullDevice() {
        return new File(System.getProperty("os.name").toLowerCase(Locale.ROOT).startsWith("windows")
                ? "NUL" : "/dev/null");
    }

    private static String read(InputStream in) {
        try (in) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
