package com.gft.tsbo.agenttools.common.adapter.cli;

import com.gft.tsbo.agenttools.common.domain.Workspace;

import java.io.IOException;
import java.io.PrintStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.FileHandler;
import java.util.logging.Formatter;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

/**
 * java.util.logging for one run: {@code <ws>/.agent-tools/logs/<tool>.log} when there is a Workspace;
 * on stderr everything with {@code -v}, warnings by default, nothing with {@code -q}. Without a
 * Workspace, stderr gets the log only with {@code -v}.
 */
final class Logging implements AutoCloseable {

    static final String ROOT_LOGGER = "com.gft.tsbo.agenttools";

    private final Logger root = Logger.getLogger(ROOT_LOGGER);
    private final List<Handler> handlers = new ArrayList<>();

    Logging(String tool, Optional<Workspace> workspace, CommandLine.Verbosity verbosity, PrintStream stderr) {
        root.setUseParentHandlers(false);
        for (var handler : root.getHandlers()) {
            root.removeHandler(handler);
        }
        var verbose = verbosity == CommandLine.Verbosity.VERBOSE;
        root.setLevel(verbose ? Level.FINE : Level.INFO);

        if (workspace.isPresent()) {
            try {
                Files.createDirectories(workspace.get().logs());
                var file = workspace.get().logs().resolve(tool + ".log").toString().replace("%", "%%");
                var fileHandler = new FileHandler(file, true);
                fileHandler.setFormatter(new LineFormatter());
                fileHandler.setLevel(Level.ALL);
                add(fileHandler);
            } catch (IOException e) {
                throw new UncheckedIOException("Cannot open the log in " + workspace.get().logs(), e);
            }
        }
        Level stderrLevel = switch (verbosity) {
            case VERBOSE -> Level.FINE;
            case NORMAL -> workspace.isPresent() ? Level.WARNING : Level.OFF;
            case QUIET -> Level.OFF;
        };
        if (stderrLevel != Level.OFF) {
            var console = new StderrHandler(stderr);
            console.setLevel(stderrLevel);
            add(console);
        }
    }

    Logger logger(String tool) {
        return Logger.getLogger(ROOT_LOGGER + "." + tool);
    }

    private void add(Handler handler) {
        handlers.add(handler);
        root.addHandler(handler);
    }

    @Override
    public void close() {
        for (var handler : handlers) {
            root.removeHandler(handler);
            handler.close();
        }
    }

    private static final class StderrHandler extends Handler {
        private final PrintStream stderr;

        StderrHandler(PrintStream stderr) {
            this.stderr = stderr;
            setFormatter(new LineFormatter());
        }

        @Override
        public void publish(LogRecord record) {
            if (isLoggable(record)) {
                stderr.print(getFormatter().format(record));
                stderr.flush();
            }
        }

        @Override
        public void flush() {
            stderr.flush();
        }

        @Override
        public void close() {
            flush();
        }
    }

    /** {@code 2026-11-10T09:15:02.123Z INFO hello: message}, plus the stack trace if any. */
    private static final class LineFormatter extends Formatter {
        @Override
        public String format(LogRecord record) {
            var line = new StringBuilder()
                    .append(Instant.ofEpochMilli(record.getMillis())).append(' ')
                    .append(record.getLevel().getName()).append(' ')
                    .append(record.getLoggerName().replace(ROOT_LOGGER + ".", "")).append(": ")
                    .append(formatMessage(record)).append(System.lineSeparator());
            if (record.getThrown() != null) {
                var trace = new StringWriter();
                record.getThrown().printStackTrace(new PrintWriter(trace));
                line.append(trace);
            }
            return line.toString();
        }
    }
}
