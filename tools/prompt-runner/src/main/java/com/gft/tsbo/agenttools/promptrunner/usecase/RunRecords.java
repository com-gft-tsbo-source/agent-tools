package com.gft.tsbo.agenttools.promptrunner.usecase;

import com.gft.tsbo.agenttools.common.domain.Timestamps;
import com.gft.tsbo.agenttools.common.domain.Workspace;
import com.gft.tsbo.agenttools.common.domain.document.Handle;
import com.gft.tsbo.agenttools.common.port.References.Resolution;
import com.gft.tsbo.agenttools.common.port.TextFiles;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore.NewDocument;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore.Stored;
import com.gft.tsbo.agenttools.common.usecase.StorePolicy;
import com.gft.tsbo.agenttools.promptrunner.domain.ProcessResult;
import com.gft.tsbo.agenttools.promptrunner.domain.RunOutcome;
import com.gft.tsbo.agenttools.promptrunner.domain.RunSubject;
import com.gft.tsbo.agenttools.promptrunner.domain.SessionCost;
import com.gft.tsbo.agenttools.promptrunner.domain.RunResult;
import com.gft.tsbo.agenttools.promptrunner.port.RunDirectories;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The Run records of a Workspace (prompt-runner and source-inventory in P6 item 1): {@code runs/RUN-NNNN-<slug>.md},
 * written once when the Run has ended, and beside it the directory {@code runs/RUN-NNNN/} with the raw streams,
 * which {@code at-task} also puts its snapshot into. Creating that directory reserves the Handle, which the Run
 * needs before its record exists.
 */
public final class RunRecords {

    public static final String TYPE = "run";
    public static final String EXECUTABLE = "at-prompt-runner";
    public static final String INDEX = "runs";
    public static final String STDOUT = "stdout.txt";
    public static final String STDERR = "stderr.txt";
    public static final String PROMPT = "prompt.md";
    private static final String PREFIX = "RUN";

    /** Records are frozen from the start and keep the Prompt as the Agent saw it. */
    public static final StorePolicy POLICY = new StorePolicy(StorePolicy.STORE_FIELDS, fm -> true,
            (stored, frozen) -> List.of(), Set.of(EXECUTABLE)).keepingBodies();

    private final Path runs;
    private final DocumentStore store;
    private final RunDirectories directories;
    private final TextFiles files;

    public RunRecords(Workspace workspace, DocumentStore store, RunDirectories directories, TextFiles files) {
        this.runs = directory(workspace);
        this.store = store;
        this.directories = directories;
        this.files = files;
    }

    public static Path directory(Workspace workspace) {
        return workspace.root().resolve("runs");
    }

    /**
     * What a record is written from.
     *
     * @param requestedModel the model asked for, recorded when the CLI names none
     * @param resumed        the session the Run went on with
     * @param template       the Prompt Template file the Prompt comes from
     * @param command        the command of a Command Task, which has no Prompt
     * @param warnings       what the runner has to say about the Run
     * @param author         who runs the prompt-runner
     */
    public record Entry(RunSubject subject, String prompt, String adapter, Optional<String> requestedModel,
                        Optional<String> resumed, Instant started, Instant ended, RunResult result,
                        RunOutcome outcome, Optional<String> template, Optional<String> command,
                        List<String> warnings, String author) {
    }

    /** Takes the next free Handle, above every record and every Run directory, one a crashed Run left included. */
    public Handle reserve() {
        while (true) {
            var taken = directories.names(runs).stream().flatMap(n -> Handle.parse(n).stream()).toList();
            var handle = store.nextHandle(PREFIX, taken);
            if (directories.create(runs.resolve(handle.toString()))) {
                return handle;
            }
        }
    }

    /** Gives back a Handle whose Run never started; its directory goes unless something was put into it. */
    public void giveBack(Handle handle) {
        directories.removeEmpty(runs.resolve(handle.toString()));
    }

    /**
     * Writes the Prompt of an interactive session beside the streams.
     *
     * @return its path from the Workspace root, with {@code /}
     */
    public String writePrompt(Handle handle, String prompt) {
        files.write(runs.resolve(handle.toString()).resolve(PROMPT), prompt);
        return runs.getFileName() + "/" + handle + "/" + PROMPT;
    }

    /** Writes the raw streams and then the record of the Run {@code handle} was reserved for. */
    public Stored write(Handle handle, Entry entry) {
        var result = entry.result();
        var process = result.process();
        streams(handle, process);
        var cost = entry.resumed().map(s -> SessionCost.ofResumed(s, result.costUsd(), costs(s)))
                .orElseGet(() -> SessionCost.ofNew(result.costUsd()));
        var fields = new LinkedHashMap<String, Object>();
        fields.put(entry.subject().kind().field(), entry.subject().id());
        put(fields, "stage", entry.subject().stage());
        put(fields, "reason", entry.outcome().reason());
        fields.put("adapter", entry.adapter());
        put(fields, "model", result.model().or(entry::requestedModel).orElse(null));
        put(fields, "session-id", result.sessionId().or(entry::resumed).orElse(null));
        fields.put("started", Timestamps.format(entry.started()));
        fields.put("ended", Timestamps.format(entry.ended()));
        fields.put("duration-ms", process.duration().toMillis());
        entry.command().ifPresent(command -> fields.put("command", command));
        fields.put("exit-code", (long) process.exitCode());
        result.tokens().ifPresent(t -> {
            var tokens = new LinkedHashMap<String, Object>();
            tokens.put("input", t.input());
            tokens.put("output", t.output());
            tokens.put("cache-read", t.cacheRead());
            tokens.put("cache-write", t.cacheWrite());
            fields.put("tokens", tokens);
        });
        cost.usd().ifPresent(usd -> fields.put("cost-usd", usd.doubleValue()));
        entry.template().ifPresent(template -> fields.put("template", template));
        var warnings = new ArrayList<>(entry.warnings());
        cost.warning().ifPresent(warnings::add);
        if (!warnings.isEmpty()) {
            fields.put("warnings", warnings);
        }
        return store.create(new NewDocument(TYPE, entry.subject().title(), entry.outcome().status().key(),
                entry.author(), null, List.of(), fields, entry.prompt(), runs), handle);
    }

    private void streams(Handle handle, ProcessResult process) {
        var directory = runs.resolve(handle.toString());
        files.write(directory.resolve(STDOUT), process.stdout());
        files.write(directory.resolve(STDERR), process.stderr());
    }

    /** The recorded cost of each Run of the session, empty for one without. */
    private List<Optional<BigDecimal>> costs(String session) {
        var out = new ArrayList<Optional<BigDecimal>>();
        for (var run : store.index().entries()) {
            if (session.equals(run.frontmatter().get("session-id"))) {
                out.add(run.frontmatter().get("cost-usd") instanceof Number n
                        ? Optional.of(new BigDecimal(n.toString())) : Optional.empty());
            }
        }
        return out;
    }

    /** The answer for each ref to a Run: its record, or missing when there is none. */
    public List<Resolution> resolve(List<String> refs) {
        return store.resolve(refs);
    }

    private static void put(Map<String, Object> fields, String key, Object value) {
        if (value != null) {
            fields.put(key, value);
        }
    }
}
