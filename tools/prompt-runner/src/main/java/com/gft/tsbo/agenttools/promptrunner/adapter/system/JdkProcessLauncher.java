package com.gft.tsbo.agenttools.promptrunner.adapter.system;

import com.gft.tsbo.agenttools.promptrunner.domain.ProcessResult;
import com.gft.tsbo.agenttools.promptrunner.domain.ProcessResult.End;
import com.gft.tsbo.agenttools.promptrunner.port.Interruption;
import com.gft.tsbo.agenttools.promptrunner.port.ProcessLauncher;
import com.gft.tsbo.agenttools.promptrunner.port.Terminal;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

/** A {@link ProcessLauncher} on {@link ProcessBuilder}; stdout and stderr are read as UTF-8. */
public final class JdkProcessLauncher implements ProcessLauncher, Terminal {

    /** How long a killed process may take to end by itself before it is killed forcibly. */
    private static final Duration GRACE = Duration.ofSeconds(5);
    /** How long the streams are read on after the end, in case a process left behind still holds them. */
    private static final Duration DRAIN = Duration.ofSeconds(5);

    private final Interruption interruption;

    public JdkProcessLauncher(Interruption interruption) {
        this.interruption = interruption;
    }

    @Override
    public ProcessResult run(List<String> command, Path workingDirectory, Map<String, String> environment,
            String stdin, Duration timeout) {
        long start = System.nanoTime();
        if (interruption.requested()) {
            return new ProcessResult(130, "", "", since(start), End.INTERRUPTED);
        }
        var builder = new ProcessBuilder(command).directory(workingDirectory.toFile());
        builder.environment().putAll(environment);
        Process process;
        try {
            process = builder.start();
        } catch (IOException e) {
            return notStarted(command, e, start);
        }
        try {
            return serve(process, stdin, timeout, start);
        } catch (RuntimeException | Error e) {
            kill(process);
            throw e;
        }
    }

    /** Whatever fails here, the caller kills the process: no Agent works on without its runner. */
    private ProcessResult serve(Process process, String stdin, Duration timeout, long start) {
        // The process may print before it has read all of stdin, or never read it, so all three streams are served
        // beside the waiting.
        var stdout = new Collector(process.getInputStream());
        var stderr = new Collector(process.getErrorStream());
        daemon("stdin", () -> write(process, stdin));
        var withdraw = interruption.onRequest(() -> kill(process));
        boolean exited;
        try {
            exited = process.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS);
            if (!exited) {
                kill(process);
                process.waitFor();
            }
        } catch (InterruptedException e) {
            kill(process);
            Thread.currentThread().interrupt();
            return new ProcessResult(130, stdout.text(), stderr.text(), since(start), End.INTERRUPTED);
        } finally {
            withdraw.run();
        }
        var end = interruption.requested() ? End.INTERRUPTED : exited ? End.EXITED : End.TIMED_OUT;
        return new ProcessResult(process.exitValue(), stdout.text(), stderr.text(), since(start), end);
    }

    @Override
    public ProcessResult attach(List<String> command, Path workingDirectory, Map<String, String> environment) {
        long start = System.nanoTime();
        if (interruption.requested()) {
            return new ProcessResult(130, "", "", since(start), End.INTERRUPTED);
        }
        var builder = new ProcessBuilder(command).directory(workingDirectory.toFile()).inheritIO();
        builder.environment().putAll(environment);
        Process process;
        try {
            process = builder.start();
        } catch (IOException e) {
            return notStarted(command, e, start);
        }
        try {
            return waitFor(process, start);
        } catch (RuntimeException | Error e) {
            kill(process);
            throw e;
        }
    }

    private ProcessResult waitFor(Process process, long start) {
        var withdraw = interruption.onRequest(() -> kill(process));
        try {
            process.waitFor();
        } catch (InterruptedException e) {
            kill(process);
            Thread.currentThread().interrupt();
            return new ProcessResult(130, "", "", since(start), End.INTERRUPTED);
        } finally {
            withdraw.run();
        }
        return new ProcessResult(process.exitValue(), "", "", since(start),
                interruption.requested() ? End.INTERRUPTED : End.EXITED);
    }

    private static ProcessResult notStarted(List<String> command, IOException cause, long start) {
        return new ProcessResult(ProcessResult.NOT_STARTED, "", "Cannot start '" + command.get(0) + "': "
                + cause.getMessage(), since(start), End.NOT_STARTED);
    }

    /** Ends the process and all it started: asks them first, then kills what is left. */
    private static void kill(Process process) {
        // Taken before the first one ends: the children of an ended process are no longer its descendants.
        var tree = Stream.concat(Stream.of(process.toHandle()), process.descendants()).toList();
        tree.forEach(ProcessHandle::destroy);
        long end = System.nanoTime() + GRACE.toNanos();
        try {
            while (tree.stream().anyMatch(ProcessHandle::isAlive) && System.nanoTime() < end) {
                Thread.sleep(20);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        tree.stream().flatMap(p -> Stream.concat(Stream.of(p), p.descendants())).filter(ProcessHandle::isAlive)
                .forEach(ProcessHandle::destroyForcibly);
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

    private static Thread daemon(String name, Runnable work) {
        var thread = new Thread(work, name);
        thread.setDaemon(true);
        thread.start();
        return thread;
    }

    /** Reads a stream as it comes, so that what a killed process printed is kept. */
    private static final class Collector {

        private final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        private final Thread reader;

        Collector(InputStream in) {
            reader = daemon("output", () -> {
                try (in) {
                    in.transferTo(bytes);
                } catch (IOException e) {
                    // the process was killed; what came before is kept
                }
            });
        }

        String text() {
            try {
                reader.join(DRAIN.toMillis());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return bytes.toString(StandardCharsets.UTF_8);
        }
    }
}
