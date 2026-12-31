package com.gft.tsbo.agenttools.promptrunner.usecase;

import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.Workspace;
import com.gft.tsbo.agenttools.common.domain.template.PromptTemplate;
import com.gft.tsbo.agenttools.common.domain.template.Templates;
import com.gft.tsbo.agenttools.common.port.TextFiles;
import com.gft.tsbo.agenttools.common.usecase.DocumentCodec;
import com.gft.tsbo.agenttools.common.usecase.TemplateSearchPath;
import com.gft.tsbo.agenttools.promptrunner.domain.HumanSteps;
import com.gft.tsbo.agenttools.promptrunner.domain.LoopLimits;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * The Stop Summary (The loop of at-prompt-runner item 7): what is done, what is blocked and why, and what the human has
 * to do, from the template {@code stop-summary} and the data of the stop, in {@code runs/stop-summary.md}. No Document;
 * each stop replaces it. One that cannot be written never changes how the loop ends.
 */
public final class StopSummary {

    public static final String FILE = "stop-summary.md";
    public static final String TEMPLATE = "stop-summary";

    private final Path runs;
    private final TextFiles files;
    private final DocumentCodec codec;
    private final TemplateSearchPath searchPath;
    private final Call call;
    private final Clock clock;
    private final Logger logger;

    /**
     * The call of the loop, as the command that goes on repeats it.
     *
     * @param group  the key of the one Group the loop is limited to, the search path's {@code {group}}
     * @param limits the limits given by flag, without those of the configuration
     */
    public record Call(Optional<String> group, LoopLimits limits) {
    }

    public StopSummary(Workspace workspace, TextFiles files, DocumentCodec codec, TemplateSearchPath searchPath,
            Call call, Clock clock, Logger logger) {
        this.runs = RunRecords.directory(workspace);
        this.files = files;
        this.codec = codec;
        this.searchPath = searchPath;
        this.call = call;
        this.clock = clock;
        this.logger = logger;
    }

    /** Writes it for a stop; the stop with {@code summary}, its path, or else {@code warnings} in its data. */
    public NextUp.Stop write(NextUp.Stop stop) {
        var warning = write(stop.reason().slug(), stop.data());
        var data = new LinkedHashMap<String, Object>();
        stop.data().forEach((key, value) -> {
            if (key.equals("runs")) {
                warning.ifPresentOrElse(w -> data.put("warnings", List.of(w)),
                        () -> data.put("summary", runs.getFileName() + "/" + FILE));
            }
            data.put(key, value);
        });
        return new NextUp.Stop(stop.reason(), data);
    }

    /** Writes it for an error that ended the loop, its problem having {@code runs} and {@code totals}. */
    public void write(Problem problem) {
        var data = new LinkedHashMap<String, Object>();
        data.put("cause", "error");
        data.put("detail", problem.detail());
        call.group().ifPresent(g -> data.put("group", g));
        data.putAll(problem.extensions());
        write(problem.exit().slug(), data);
    }

    /** What went wrong; empty when the file is written. */
    private Optional<String> write(String reason, Map<String, Object> data) {
        try {
            files.write(runs.resolve(FILE), render(reason, data));
            return Optional.empty();
        } catch (RuntimeException e) {
            logger.log(Level.WARNING, "The Stop Summary could not be written", e);
            return Optional.of("The Stop Summary could not be written, " + runs.getFileName() + "/" + FILE
                    + " is missing or of an earlier stop: " + e.getMessage());
        }
    }

    private String render(String reason, Map<String, Object> data) {
        var fields = call.group().map(g -> Map.of("group", g)).orElse(Map.of());
        var file = searchPath.find(TEMPLATE, fields).found().orElseThrow(() -> new IllegalStateException(
                "no template " + TEMPLATE + " along the search path " + searchPath.entries()));
        var templates = Templates.builder()
                .loader(partial -> searchPath.find(partial, fields).found().map(this::text)).build();
        return templates.parse(TEMPLATE, text(file)).execute(TEMPLATE, tree(reason, data)).strip() + "\n";
    }

    private String text(Path file) {
        return PromptTemplate.of(codec.parse(files.read(file).orElse(""))).text();
    }

    /** What the template reads: {@code stop}, the data of the stop and more, and {@code todo}, the human's steps. */
    private Map<String, Object> tree(String reason, Map<String, Object> data) {
        var stop = new LinkedHashMap<String, Object>();
        data.forEach((key, value) -> stop.put(key, oneLine(value)));
        stop.put("reason", reason);
        stop.put("at", clock.instant().truncatedTo(ChronoUnit.SECONDS).toString());
        stop.put("again", HumanSteps.again(call.group(), call.limits()));
        if (stop.get("totals") instanceof Map<?, ?> totals && totals.get("duration-ms") instanceof Number ms) {
            stop.put("took", took(Duration.ofMillis(ms.longValue())));
        }
        return Map.of("stop", stop, "todo", HumanSteps.of(reason, stop));
    }

    /** Every text on one line: a Blocker's question or an error of several lines would break the Markdown around it. */
    private static Object oneLine(Object value) {
        return switch (value) {
            case String s -> s.strip().replaceAll("\\s*\\R\\s*", " ");
            case List<?> list -> list.stream().map(StopSummary::oneLine).toList();
            case Map<?, ?> map -> {
                var tree = new LinkedHashMap<String, Object>();
                map.forEach((k, v) -> tree.put(String.valueOf(k), oneLine(v)));
                yield tree;
            }
            case null, default -> value;
        };
    }

    /** {@code 1h 2m 3s}, whole seconds, without leading zero parts. */
    private static String took(Duration time) {
        String seconds = time.toSecondsPart() + "s";
        return time.toHours() > 0 ? time.toHours() + "h " + time.toMinutesPart() + "m " + seconds
                : time.toMinutes() > 0 ? time.toMinutes() + "m " + seconds : seconds;
    }
}
