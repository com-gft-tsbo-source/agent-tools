package com.gft.tsbo.agenttools.doc;

import com.gft.tsbo.agenttools.common.port.References.Resolution;
import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.port.operation.OperationHandler;
import com.gft.tsbo.agenttools.common.port.operation.Result;
import com.gft.tsbo.agenttools.common.port.operation.ToolModule;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * A stand-in for {@code at-task} in the doc Tool's tests, found by the {@code ServiceLoader} like a real Tool: the
 * Tasks it knows and their states, the reports its {@code review submit} linked, the calls it got ({@code resolve} not counted), and a refusal
 * {@code review submit} throws once. The doc Tool
 * cannot depend on the task Tool, not even in its tests; the real crossing is tested in the task Tool.
 */
public final class FakeTaskModule implements ToolModule {

    private static final Map<String, Map<String, Object>> TASKS = new LinkedHashMap<>();
    private static final Map<String, List<String>> LINKED = new LinkedHashMap<>();
    private static final List<String> CALLS = new ArrayList<>();
    private static ToolException refusal;

    /** Forgets every Task, call and refusal. */
    public static void reset() {
        TASKS.clear();
        LINKED.clear();
        CALLS.clear();
        refusal = null;
    }

    /** Knows the Task by its Handle and Document ID, in this state, at revision 1. */
    public static void task(String handle, String id, String state) {
        var task = new LinkedHashMap<String, Object>();
        task.put("handle", handle);
        task.put("id", id);
        task.put("state", state);
        task.put("revision", 1L);
        TASKS.put(handle, task);
        TASKS.put(id, task);
    }

    /** The known Task is now at this revision, as {@code show} and {@code resolve} answer it. */
    public static void revision(String handle, long revision) {
        known(handle).put("revision", revision);
    }

    /** The next {@code review submit} fails with this. */
    public static void refuseNextReview(ToolException e) {
        refusal = e;
    }

    /** The calls so far, e.g. {@code show T-0013} and {@code review.submit T-0013 REVIEW-0001 2}. */
    public static List<String> calls() {
        return List.copyOf(CALLS);
    }

    @Override
    public String name() {
        return "fake-task";
    }

    /** A Task graph class, as at-task brings it, so a class only another Tool draws can be configured. */
    @Override
    public Map<String, String> graphClasses() {
        return Map.of("ready", "fill:#dbeafe,stroke:#2563eb,color:#1e3a8a");
    }

    @Override
    public Map<String, OperationHandler> handlers() {
        return Map.of(
                "show", (request, context) -> {
                    var task = request.string("task").orElseThrow();
                    CALLS.add("show " + task);
                    return Result.ok(known(task));
                },
                "review.list", (request, context) -> {
                    var task = request.string("task").orElseThrow();
                    CALLS.add("review.list " + task);
                    return Result.ok(Map.of("task", task, "reviews", LINKED.getOrDefault(String.valueOf(known(task)
                            .get("handle")), List.of()).stream().map(r -> Map.of("report", r)).toList()));
                },
                "review.submit", (request, context) -> {
                    var task = request.string("task").orElseThrow();
                    var report = request.string("report").orElseThrow();
                    CALLS.add("review.submit " + task + " " + report + " " + request.revision());
                    if (refusal != null) {
                        var e = refusal;
                        refusal = null;
                        throw e;
                    }
                    LINKED.computeIfAbsent(String.valueOf(known(task).get("handle")), t -> new ArrayList<>())
                            .add(report);
                    var done = new LinkedHashMap<>(known(task));
                    done.put("state", "done");
                    return Result.ok(done);
                },
                "resolve", (request, context) -> Result.ok(Map.of("results", request.strings("refs").stream()
                        .map(ref -> TASKS.containsKey(ref) ? new Resolution(ref, (String) TASKS.get(ref).get("id"),
                                (String) TASKS.get(ref).get("handle"), "task", null,
                                (String) TASKS.get(ref).get("state"),
                                ((Number) TASKS.get(ref).get("revision")).longValue())
                                : Resolution.missing(ref))
                        .map(Resolution::toTree).toList())));
    }

    private static Map<String, Object> known(String task) {
        var found = TASKS.get(task);
        if (found == null) {
            throw new ToolException(Problem.notFound("No Task " + task + "."));
        }
        return found;
    }

    @Override
    public String contract() {
        try (var in = Objects.requireNonNull(contractLocation()).openStream()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public URL contractLocation() {
        return FakeTaskModule.class.getResource("/fake-at-task.yaml");
    }
}
