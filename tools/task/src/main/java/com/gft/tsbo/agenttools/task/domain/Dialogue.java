package com.gft.tsbo.agenttools.task.domain;

import com.gft.tsbo.agenttools.common.domain.document.History;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * The {@code ## Dialogue} section of a Task body (Planned dialogues with the human item 5, Drafts and Consult Levels
 * item 9): append-only like the History, just above it, one entry per Dialogue. An entry is a heading
 * {@code ### D<n> — <instant> <stage> <opened>}, {@code <opened>} being {@code consult …} or {@code dialogue}; under
 * it {@code #### Questions} and {@code #### Progress} when {@code consult} opened it, one
 * {@code #### Round <k> — <instant> <author>} per round and {@code #### Decisions} last. An entry is open until it has
 * Decisions, or until {@code cancel} or {@code redo} abandons it ({@code #### Abandoned}, Drafts and Consult Levels
 * item 15) or a human resumes the Task without Decisions ({@code #### Resumed}, item 11), each with its reason. The
 * description of a Task is the body above the section.
 */
public final class Dialogue {

    public static final String HEADING = "## Dialogue";
    public static final String FIELD = "dialogue";

    private static final Pattern ENTRY = Pattern.compile("### D(\\d+) — (\\S+) (\\S+) (.+)");
    private static final Pattern ROUND = Pattern.compile("#### Round (\\d+) — (\\S+) (\\S+)");
    private static final Pattern PART = Pattern.compile("#### (Questions|Progress|Decisions|Abandoned|Resumed)");
    private static final String DASH = " — ";

    private Dialogue() {
    }

    /** One round of an entry. */
    public record Round(int number, String instant, String author, String text) {

        Map<String, Object> toMap() {
            return Entry.ordered("round", number, "instant", instant, "author", author, "text", text);
        }
    }

    /**
     * One entry of the section.
     *
     * @param questions {@code null} unless {@code consult} opened it, like {@code progress}
     * @param decisions {@code null} unless the entry was decided
     * @param abandoned {@code null} unless {@code cancel} or {@code redo} left the entry open; the reason
     * @param resumed   {@code null} unless a human resumed the Task without Decisions; the reason
     */
    public record Item(int number, String instant, String stage, String opened, String questions, String progress,
                       List<Round> rounds, String decisions, String abandoned, String resumed) {

        public Item {
            rounds = List.copyOf(rounds);
        }

        public boolean open() {
            return decisions == null && abandoned == null && resumed == null;
        }

        public String name() {
            return "D" + number;
        }

        /**
         * As {@code show} and the Prompt data carry it: every key present, so that a template may read each, a part
         * the entry lacks as {@code ""}.
         */
        public Map<String, Object> toMap() {
            return Entry.ordered("entry", name(), "instant", instant, "stage", stage, "opened", opened,
                    "open", open(), "questions", questions == null ? "" : questions,
                    "progress", progress == null ? "" : progress,
                    "rounds", rounds.stream().map(Round::toMap).toList(),
                    "decisions", decisions == null ? "" : decisions,
                    "abandoned", abandoned == null ? "" : abandoned, "resumed", resumed == null ? "" : resumed);
        }
    }

    /** The body above the section and the History: what renders as the Task's description. */
    public static String description(String body) {
        return split(body)[0];
    }

    /** A new description above the section and the History, both kept verbatim. */
    public static String withDescription(String body, String description) {
        return History.withDescription(body, joined(description, split(body)[1]));
    }

    /** The entries, oldest first. */
    public static List<Item> entries(String body) {
        var items = new ArrayList<Item>();
        String section = split(body)[1];
        if (section.isEmpty()) {
            return items;
        }
        Builder current = null;
        for (var line : section.substring(HEADING.length()).split("\n", -1)) {
            var entry = ENTRY.matcher(line);
            var round = ROUND.matcher(line);
            var part = PART.matcher(line);
            if (entry.matches()) {
                if (current != null) {
                    items.add(current.build());
                }
                current = new Builder(Integer.parseInt(entry.group(1)), entry.group(2), entry.group(3),
                        entry.group(4));
            } else if (current == null) {
                continue;
            } else if (round.matches()) {
                current.start(new Round(Integer.parseInt(round.group(1)), round.group(2), round.group(3), ""));
            } else if (part.matches()) {
                current.start(part.group(1));
            } else {
                current.text.append(line).append('\n');
            }
        }
        if (current != null) {
            items.add(current.build());
        }
        return items;
    }

    /** The open entry: the last one, while it is neither decided, abandoned nor resumed. */
    public static Optional<Item> open(String body) {
        var entries = entries(body);
        return entries.isEmpty() || !entries.get(entries.size() - 1).open() ? Optional.empty()
                : Optional.of(entries.get(entries.size() - 1));
    }

    /** {@code consult}: a new entry with the questions and the progress. */
    public static String consulted(String body, String instant, String stage, String opened, String questions,
            String progress) {
        String entry = heading(entries(body).size() + 1, instant, stage, opened)
                + "\n\n#### Questions\n\n" + questions.strip() + "\n\n#### Progress\n\n" + progress.strip();
        return appended(body, entry);
    }

    /**
     * {@code dialogue}: a round, or with {@code decisions} the Decisions, of the open entry; without one a new entry
     * opened by {@code dialogue} in {@code stage} starts with it.
     */
    public static String added(String body, String instant, String stage, String author, String text,
            boolean decisions) {
        var open = open(body);
        var block = new StringBuilder();
        if (open.isEmpty()) {
            block.append(heading(entries(body).size() + 1, instant, stage, "dialogue")).append("\n\n");
        }
        if (decisions) {
            block.append("#### Decisions\n\n");
        } else {
            int round = open.map(o -> o.rounds().size()).orElse(0) + 1;
            block.append("#### Round ").append(round).append(DASH).append(instant).append(' ').append(author)
                    .append("\n\n");
        }
        block.append(text.strip());
        return appended(body, block.toString());
    }

    /** {@code cancel} or {@code redo}: the open entry gets the reason as {@code #### Abandoned}; else unchanged. */
    public static String abandoned(String body, String reason) {
        return closed(body, "Abandoned", reason);
    }

    /** A human resumes the Task without Decisions: the open entry gets the reason as {@code #### Resumed}. */
    public static String resumed(String body, String reason) {
        return closed(body, "Resumed", reason);
    }

    private static String closed(String body, String part, String reason) {
        return open(body).isEmpty() ? body : appended(body, "#### " + part + "\n\n" + reason.strip());
    }

    /**
     * What is wrong with text that goes into the section: a line the section or the History would read as its own
     * structure.
     */
    public static Optional<String> problem(String text) {
        for (var line : text.split("\n", -1)) {
            String l = line.stripTrailing();
            if (l.equals(HEADING) || l.equals(History.HEADING) || ENTRY.matcher(l).matches()
                    || ROUND.matcher(l).matches() || PART.matcher(l).matches()) {
                return Optional.of("The line '" + l + "' is part of the Dialogue's structure; use another heading.");
            }
        }
        return Optional.empty();
    }

    private static String heading(int number, String instant, String stage, String opened) {
        return "### D" + number + DASH + instant + " " + stage + " " + opened;
    }

    private static String appended(String body, String block) {
        var parts = split(body);
        String section = parts[1].isEmpty() ? HEADING : parts[1].stripTrailing();
        return History.withDescription(body, joined(parts[0], section + "\n\n" + block));
    }

    private static String joined(String description, String section) {
        if (section.isEmpty()) {
            return description;
        }
        return description.isBlank() ? section : description.stripTrailing() + "\n\n" + section;
    }

    /** The description (ending in a newline unless empty) and the section (from its heading, or empty). */
    private static String[] split(String body) {
        String top = History.description(body);
        int at;
        if (top.startsWith(HEADING + "\n") || top.strip().equals(HEADING)) {
            at = 0;
        } else {
            at = top.lastIndexOf("\n" + HEADING + "\n");
            if (at < 0 && top.stripTrailing().endsWith("\n" + HEADING)) {
                at = top.stripTrailing().length() - HEADING.length() - 1;
            }
            at = at < 0 ? -1 : at + 1;
        }
        if (at < 0) {
            return new String[] {top, ""};
        }
        String description = top.substring(0, at).stripTrailing();
        return new String[] {description.isEmpty() ? "" : description + "\n", top.substring(at).stripTrailing()};
    }

    /** Collects one entry while it is parsed. */
    private static final class Builder {

        private final int number;
        private final String instant;
        private final String stage;
        private final String opened;
        private final Map<String, String> parts = new LinkedHashMap<>();
        private final List<Round> rounds = new ArrayList<>();
        private Object part;
        private StringBuilder text = new StringBuilder();

        Builder(int number, String instant, String stage, String opened) {
            this.number = number;
            this.instant = instant;
            this.stage = stage;
            this.opened = opened;
        }

        void start(Object next) {
            close();
            part = next;
        }

        private void close() {
            String value = text.toString().strip();
            if (part instanceof Round r) {
                rounds.add(new Round(r.number(), r.instant(), r.author(), value));
            } else if (part instanceof String name) {
                parts.put(name, value);
            }
            text = new StringBuilder();
        }

        Item build() {
            close();
            return new Item(number, instant, stage, opened, parts.get("Questions"), parts.get("Progress"), rounds,
                    parts.get("Decisions"), parts.get("Abandoned"), parts.get("Resumed"));
        }
    }
}
