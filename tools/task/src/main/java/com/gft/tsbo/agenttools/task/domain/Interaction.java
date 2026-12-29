package com.gft.tsbo.agenttools.task.domain;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * The Interaction Mode that applies to a Task or Group and where it comes from (Interaction Modes items 2, 3 and 9).
 *
 * @param mode   the mode as set: {@code supported} on an ordinary Task stays {@code supported}
 * @param source {@code task}, {@code group} or {@code config}
 * @param human  whether the human takes part in the work on the Task; {@code null} for a Group, whose Tasks differ
 */
public record Interaction(InteractionMode mode, String source, Boolean human) {

    public static final String FIELD = "interaction";
    public static final String MODE = "mode";
    public static final String SOURCE = "source";
    public static final String HUMAN = "human";

    public static final String CONFIG = "config";

    /** The mode of a Group: its own before the config's. */
    public static Interaction ofGroup(Entry group, InteractionMode config) {
        return own(group).map(m -> new Interaction(m, Entry.GROUP, null))
                .orElse(new Interaction(config, CONFIG, null));
    }

    /**
     * The mode of a Task: its own before its Group's before the config's. A {@code roadmap} Task is always
     * {@code co-work}, by its own type; the mode of a Group skips a Task that details another Group.
     *
     * @param byId the entries by ID and Handle
     */
    public static Interaction ofTask(Entry task, PlannedOrder order, Map<String, Entry> byId,
            InteractionMode config) {
        var type = TaskType.of(task);
        if (type.filter(TaskType.ROADMAP::equals).isPresent()) {
            return new Interaction(InteractionMode.CO_WORK, Entry.TASK, true);
        }
        var own = own(task);
        var group = TaskType.detailsAnotherGroup(task, byId) ? Optional.<InteractionMode>empty()
                : order.group(task.group()).flatMap(Interaction::own);
        var mode = own.or(() -> group).orElse(config);
        String source = own.isPresent() ? Entry.TASK : group.isPresent() ? Entry.GROUP : CONFIG;
        return new Interaction(mode, source, human(mode, type));
    }

    /**
     * Whether the human takes part in the Run in progress, by the mode its {@code start} recorded, whatever applies by
     * now (Interaction Modes in the Tools item 4); a Run without a recorded one is held with the human.
     */
    public static boolean humanInRun(Entry task) {
        return human(InteractionMode.of(task.fm().get(InteractionMode.RUN_FIELD)).orElse(InteractionMode.CO_WORK),
                TaskType.of(task));
    }

    private static boolean human(InteractionMode mode, Optional<TaskType> type) {
        return switch (mode) {
            case CO_WORK -> true;
            case SUPPORTED -> type.isPresent();
            case AUTOMATIC -> false;
        };
    }

    private static Optional<InteractionMode> own(Entry entry) {
        return InteractionMode.of(entry.fm().get(InteractionMode.FIELD));
    }

    public Map<String, Object> toMap() {
        var out = new LinkedHashMap<String, Object>();
        out.put(MODE, mode.text());
        out.put(SOURCE, source);
        if (human != null) {
            out.put(HUMAN, human);
        }
        return out;
    }
}
