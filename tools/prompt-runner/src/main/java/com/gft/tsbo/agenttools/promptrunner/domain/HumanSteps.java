package com.gft.tsbo.agenttools.promptrunner.domain;

import com.gft.tsbo.agenttools.common.domain.StopReason;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * What the human has to do after a stop of the loop, with the commands to run (The loop of at-prompt-runner item 7).
 * The template of the Stop Summary words each step; the commands come from here, since the text of a template names
 * human commands only as a hand-off in a session (Human hand-offs in Prompt Templates). A value only the human knows
 * is a placeholder such as {@code <n>}, the revision the command before shows.
 */
public final class HumanSteps {

    private static final String MD = " --format md";
    private static final String REVISION = " --revision <n>";
    private static final String HANDLE = "handle";

    private HumanSteps() {
    }

    /**
     * The steps in the order of the stop's data, each with the fields of its item, {@code step} and {@code commands}.
     * None when nothing is left to do.
     *
     * @param reason the reason of the stop, {@link StopReason#slug()}, or the slug of an error
     * @param data   the data of the stop event
     */
    public static List<Map<String, Object>> of(String reason, Map<String, Object> data) {
        var steps = new ArrayList<Map<String, Object>>();
        for (var item : items(data.get("waiting-for-human"))) {
            steps.add(ofItem((Map<?, ?>) item));
        }
        for (var group : items(data.get("disabled-groups"))) {
            steps.add(step("disabled-group", Map.of(HANDLE, group), "at-task group show " + group + MD,
                    "at-task group enable " + group + REVISION));
        }
        for (var task : items(data.get("running"))) {
            steps.add(step("running", Map.of(HANDLE, task), "at-task show " + task + MD));
        }
        for (var ticket : items(data.get("claimed"))) {
            steps.add(step("claimed", Map.of(HANDLE, ticket), "at-roadmap ticket show " + ticket + MD));
        }
        switch (String.valueOf(data.get("cause"))) {
            case "aborted-run" -> steps.addAll(aborted(data));
            case "repeated", "refused" -> steps.add(stuck(String.valueOf(data.get("cause")), data));
            case "error" -> steps.add(step("error", Map.of(), "at-prompt-runner next" + MD));
            case "max-runs", "max-duration", "max-cost-usd" -> steps.add(step("limit", Map.of()));
            case "interrupted" -> steps.add(step("interrupted", Map.of()));
            default -> {
                if (steps.isEmpty() && !StopReason.DONE.slug().equals(reason)) {
                    steps.add(step("unclear", Map.of(), "at-task list" + MD));
                }
            }
        }
        return steps;
    }

    /**
     * The usage limit once, however many Runs it ended, and each Run aborted for another reason: in Parallel Mode
     * others may have ended after the one that stopped the loop, aborted or not.
     */
    private static List<Map<String, Object>> aborted(Map<String, Object> data) {
        var runs = items(data.get("runs")).stream().map(run -> (Map<?, ?>) run)
                .filter(run -> RunOutcome.Status.ABORTED.key().equals(run.get("outcome")))
                .collect(Collectors.partitioningBy(run -> Boolean.TRUE.equals(run.get("usage-limit"))));
        return Stream.concat(runs.get(true).stream().limit(1).map(run -> step("usage-limit", run)),
                runs.get(false).stream().map(run -> step("aborted-run", run))).toList();
    }

    /**
     * The step that does not go on, by its own Task or ticket: {@code next} knows no {@code --group} and may show
     * another one.
     */
    private static Map<String, Object> stuck(String cause, Map<String, Object> data) {
        var ticket = data.get("ticket");
        return ticket == null
                ? step(cause, Map.of(HANDLE, data.get("task")), "at-task show " + data.get("task") + MD)
                : step(cause, Map.of(HANDLE, ticket), "at-roadmap ticket show " + ticket + MD);
    }

    /**
     * The command that goes on with the loop once the steps are done: the call as it was made, since a limit given by
     * flag would otherwise be off without a word. Only Parallel Mode is left out, which the human grants for one call
     * (The loop of at-prompt-runner item 9).
     *
     * @param group  the key of the one Group the call was limited to
     * @param limits the limits given by flag; those of the configuration hold anyway
     */
    public static String again(Optional<String> group, LoopLimits limits) {
        var command = new StringBuilder("at-prompt-runner loop");
        group.ifPresent(g -> command.append(" --group ").append(g));
        limits.values().forEach((key, value) -> command.append(" --").append(key).append(' ').append(value));
        return command.toString();
    }

    private static Map<String, Object> ofItem(Map<?, ?> item) {
        var handle = String.valueOf(item.get(HANDLE));
        return switch (String.valueOf(item.get("kind"))) {
            case "task" -> ofTask(handle, item);
            case "ticket" -> item.get("triage") != null ? ofTriage(handle, item) : "agent".equals(item.get("driver"))
                    ? ofTicket("agent-ticket", handle, item, "") : ofTicket("ticket", handle, item, " --interactive");
            case "group" -> step("group", item, "at-task group create --key " + handle + " --title "
                            + quoted(item.get("title")),
                    "at-task create --group " + handle + " --title " + quoted("Detail " + handle)
                            + " --task-type group-detail --role meta --template work-on-task --review human"
                            + " --description \"<what to detail>\"");
            case "plan" -> step("plan", item, "at-doc show " + handle + MD, "at-doc supersede " + handle + REVISION,
                    "at-doc revise <new plan>" + REVISION, "at-doc approve <new plan>" + REVISION);
            default -> step("map", item, "at-roadmap show " + handle + MD, newTicket(handle, "<kind>",
                            "--ref amends=<ticket>"), newTicket(handle, "grilling", "--amends-none"),
                    "at-roadmap reach " + handle + REVISION);
        };
    }

    /** A new ticket of the Map, with what it amends. */
    private static String newTicket(String map, String kind, String amends) {
        return "at-roadmap ticket create --map " + map + " --kind " + kind
                + " --title \"<title>\" --question \"<question>\" " + amends;
    }

    /** The answer for the Tasks, either way, or the decision of the ticket, which makes it unnecessary. */
    private static Map<String, Object> ofTriage(String handle, Map<?, ?> item) {
        var commands = new ArrayList<>(List.of("at-roadmap ticket show " + handle + MD,
                "at-task affected " + handle + MD,
                "at-task triage " + handle + flags("--waits", item.get("triage")),
                "at-task triage " + handle + flags("--not-waiting", item.get("triage")) + " --reason \"<reason>\""));
        if (!"claimed".equals(item.get("ticket-status"))) {
            commands.add("at-prompt-runner run --ticket " + handle + " --interactive");
        }
        return step("triage", item, commands.toArray(String[]::new));
    }

    private static String flags(String name, Object values) {
        return items(values).stream().map(v -> " " + name + " " + v).collect(Collectors.joining());
    }

    /** In a Run, which needs a Prompt Template for the ticket, or without one. */
    private static Map<String, Object> ofTicket(String step, String handle, Map<?, ?> item, String how) {
        return step(step, item, "at-roadmap ticket show " + handle + MD,
                "at-prompt-runner run --ticket " + handle + how, "at-roadmap claim " + handle + REVISION,
                "at-roadmap ticket resolve " + handle + REVISION
                        + " --resolution \"<decision>\" --gist \"<decision in one line>\"");
    }

    private static Map<String, Object> ofTask(String handle, Map<?, ?> item) {
        String show = "at-task show " + handle + MD;
        if (item.get("blocker") != null) {
            String resolve = "at-task blocker resolve " + handle + " " + item.get("blocker")
                    + " --answer \"<answer>\"";
            return item.get("ticket") == null ? step("blocker", item, show, resolve)
                    : step("blocker", item, show,
                            "at-task update " + handle + REVISION + " --awaits " + item.get("ticket"), resolve);
        }
        if (item.get("waits-for") != null) {
            return step("waiting", item, items(item.get("waits-for")).stream()
                    .map(other -> "at-task show " + other + MD).toArray(String[]::new));
        }
        return switch (String.valueOf(item.get("task-status"))) {
            case "in-review" -> step("review", item, show, "at-review create --task " + handle
                    + " --verdict approved", "at-review revise <report>" + REVISION, "at-review submit <report>" + REVISION);
            case "awaiting-approval" -> step("approval", item, show, "at-task approve " + handle + REVISION);
            case "draft" -> step("draft", item, show, "at-task update " + handle + REVISION
                    + " --description \"<description>\"", "at-task approve " + handle + REVISION);
            case "awaiting-human" -> step("dialogue", item, "at-template render --task " + handle + " --format text");
            default -> step("task", item, show);
        };
    }

    private static Map<String, Object> step(String step, Map<?, ?> item, String... commands) {
        var tree = new LinkedHashMap<String, Object>();
        item.forEach((key, value) -> tree.put(String.valueOf(key), value));
        tree.put("step", step);
        tree.put("commands", List.of(commands));
        return tree;
    }

    private static List<?> items(Object value) {
        return value instanceof Collection<?> c ? List.copyOf(c) : List.of();
    }

    /** One argument for a POSIX shell. */
    private static String quoted(Object text) {
        return '"' + String.valueOf(text).replaceAll("[\\\\\"$`]", "\\\\$0") + '"';
    }
}
