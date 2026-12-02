package com.gft.tsbo.agenttools.common.domain.document;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * The append-only {@code ## History} section at the end of a Document body: one line per write or log entry,
 * {@code - <instant> [r<revision>] <author> [run <Run>] [[<from> → <to>]] <operation> <content|lifecycle>
 * [{<field>, …}] — <message>} (Detailing P3, item 3). Every write that raises the Document's revision records the
 * revision it wrote; a log entry raises none and records none. Only a transition that changes the status writes the
 * bracketed state change. The head before the first {@code  — } holds no message text, so a message can neither
 * forge a transition nor a class (Outputs as a contract).
 *
 * <p>The class word anchors a structured line: the words between the transition and {@code content} or
 * {@code lifecycle} are the operation. {@code History} knows no Tool's operations; each Tool declares its own as
 * {@link Operation} constants (Detailing the History line). Older lines carry no class, are not migrated and count
 * as {@code content}.
 */
public final class History {

    public static final String HEADING = "## History";

    private static final String DASH = " — ";
    private static final Pattern REVISION = Pattern.compile("r(\\d+)");
    private static final Pattern WORD = Pattern.compile("[a-z0-9-]+");

    private History() {
    }

    /** What an operation changes: {@code content} counts as a change of a precondition, {@code lifecycle} not. */
    public enum Kind {
        CONTENT, LIFECYCLE;

        public String text() {
            return name().toLowerCase();
        }

        static Optional<Kind> of(String word) {
            return Arrays.stream(values()).filter(k -> k.text().equals(word)).findFirst();
        }
    }

    /** An operation a Tool writes History for: its name (one or more words, e.g. {@code blocker add}) and class. */
    public record Operation(String name, Kind kind) {

        public Operation {
            var words = name.split(" ", -1);
            for (var word : words) {
                if (!WORD.matcher(word).matches() || Kind.of(word).isPresent()) {
                    throw new IllegalArgumentException("Not an operation name: '" + name + "'.");
                }
            }
        }

        public static Operation content(String name) {
            return new Operation(name, Kind.CONTENT);
        }

        public static Operation lifecycle(String name) {
            return new Operation(name, Kind.LIFECYCLE);
        }
    }

    /**
     * A parsed History line. {@code revision}, {@code run}, {@code from} and {@code to} are {@code null} when the
     * line has none; {@code operation} and {@code kind} are {@code null} for an unmarked line, {@code fields} empty.
     */
    public record Entry(String instant, Long revision, String author, String run, String from, String to,
            String operation, Kind kind, List<String> fields, String text) {

        public Entry {
            fields = List.copyOf(fields);
        }

        /** Whether the line changes content: a {@code content} line, or an unmarked one. */
        public boolean isContent() {
            return kind != Kind.LIFECYCLE;
        }

        /** Whether the line carries a class marker. */
        public boolean isStructured() {
            return kind != null;
        }
    }

    /** A transition from one status to another, as its History line records it. */
    public record Change(String instant, String from, String to, String text) {
    }

    /** A line without a transition and without fields. */
    public static String append(String body, String instant, Long revision, String author, String run,
            Operation operation, String text) {
        return append(body, instant, revision, author, run, null, null, operation, List.of(), text);
    }

    /**
     * @param revision  the revision the write raises the Document to, {@code null} for a log entry
     * @param from      the status before a transition, or {@code null} when the status does not change
     * @param to        the status after it
     * @param operation what the Tool did
     * @param fields    the changed keys, {@code [a-z0-9-]+} each; empty for none
     */
    public static String append(String body, String instant, Long revision, String author, String run, String from,
            String to, Operation operation, List<String> fields, String text) {
        for (var field : fields) {
            if (!WORD.matcher(field).matches()) {
                throw new IllegalArgumentException("Not a field name: '" + field + "'.");
            }
        }
        String base = LinkDefinitions.strip(body).stripTrailing();
        boolean hasHeading = headingAt(base) >= 0;
        var sb = new StringBuilder(base);
        if (!hasHeading) {
            sb.append(base.isEmpty() ? "" : "\n\n").append(HEADING).append("\n\n");
        } else if (base.endsWith(HEADING)) {
            sb.append("\n\n");
        } else {
            sb.append('\n');
        }
        sb.append("- ").append(instant).append(' ');
        if (revision != null) {
            sb.append('r').append(revision).append(' ');
        }
        sb.append(author);
        if (run != null) {
            sb.append(" run ").append(run);
        }
        if (from != null && to != null && !from.equals(to)) {
            sb.append(" [").append(from).append(" → ").append(to).append(']');
        }
        sb.append(' ').append(operation.name()).append(' ').append(operation.kind().text());
        if (!fields.isEmpty()) {
            sb.append(" {").append(String.join(", ", fields)).append('}');
        }
        sb.append(DASH).append(text.replace("\n", " ")).append('\n');
        return sb.toString();
    }

    /** The History lines, oldest first. */
    public static List<String> entries(String body) {
        var lines = new ArrayList<String>();
        String text = LinkDefinitions.strip(body);
        int at = headingAt(text);
        if (at < 0) {
            return lines;
        }
        for (var line : text.substring(at + HEADING.length()).split("\n")) {
            if (line.startsWith("- ")) {
                lines.add(line.substring(2));
            }
        }
        return lines;
    }

    /** The History lines parsed, oldest first. */
    public static List<Entry> parsed(String body) {
        return entries(body).stream().map(History::parse).toList();
    }

    /**
     * One History line, without its {@code - }. The head before the first {@code  — } is read word by word; a head
     * that does not follow the grammar after the transition is an unmarked line.
     */
    public static Entry parse(String line) {
        int dash = line.indexOf(DASH);
        String head = dash < 0 ? line : line.substring(0, dash);
        String text = dash < 0 ? "" : line.substring(dash + DASH.length());
        var words = List.of(head.split(" "));
        int i = 0;
        String instant = words.get(i++);
        Long revision = null;
        if (i < words.size() && REVISION.matcher(words.get(i)).matches() && i + 1 < words.size()) {
            revision = Long.parseLong(words.get(i++).substring(1));
        }
        String author = i < words.size() ? words.get(i++) : null;
        String run = null;
        if (i + 1 < words.size() && words.get(i).equals("run")) {
            run = words.get(i + 1);
            i += 2;
        }
        String from = null;
        String to = null;
        if (i + 2 < words.size() && words.get(i).startsWith("[") && words.get(i + 1).equals("→")
                && words.get(i + 2).endsWith("]")) {
            from = words.get(i).substring(1);
            to = words.get(i + 2).substring(0, words.get(i + 2).length() - 1);
            i += 3;
        }
        var rest = words.subList(i, words.size());
        String operation = null;
        Kind kind = null;
        List<String> fields = List.of();
        for (int k = 1; k < rest.size(); k++) {
            var marker = Kind.of(rest.get(k));
            if (marker.isEmpty()) {
                continue;
            }
            var tail = String.join(" ", rest.subList(k + 1, rest.size()));
            var parsedFields = fields(tail);
            if (parsedFields.isPresent()) {
                operation = String.join(" ", rest.subList(0, k));
                kind = marker.get();
                fields = parsedFields.get();
            }
            break;
        }
        return new Entry(instant, revision, author, run, from, to, operation, kind, fields, text);
    }

    /** The fields after the class word: none for an empty tail, else {@code {a, b}}; empty when malformed. */
    private static Optional<List<String>> fields(String tail) {
        if (tail.isEmpty()) {
            return Optional.of(List.of());
        }
        if (!tail.startsWith("{") || !tail.endsWith("}")) {
            return Optional.empty();
        }
        var names = List.of(tail.substring(1, tail.length() - 1).split(", "));
        return names.stream().allMatch(n -> WORD.matcher(n).matches()) ? Optional.of(names) : Optional.empty();
    }

    /** The revision a History line records, empty for a log entry or a line older than the marker. */
    public static Optional<Long> revisionOf(String entry) {
        String[] words = entry.split(" ", 3);
        if (words.length < 3) {
            return Optional.empty();
        }
        var matcher = REVISION.matcher(words[1]);
        return matcher.matches() ? Optional.of(Long.parseLong(matcher.group(1))) : Optional.empty();
    }

    /**
     * The History lines after the last line that records a revision at or below {@code revision}, oldest first, log
     * entries included: what changed since a reader saw the Document at that revision. Every line when none records
     * one.
     */
    public static List<String> since(String body, long revision) {
        var lines = entries(body);
        int from = 0;
        for (int i = 0; i < lines.size(); i++) {
            var recorded = revisionOf(lines.get(i));
            if (recorded.isPresent() && recorded.get() <= revision) {
                from = i + 1;
            }
        }
        return List.copyOf(lines.subList(from, lines.size()));
    }

    /** The state changes the History records, oldest first: the lines with a transition. */
    public static List<Change> changes(String body) {
        return parsed(body).stream().filter(e -> e.from() != null)
                .map(e -> new Change(e.instant(), e.from(), e.to(), e.text())).toList();
    }

    /** The body without its History, for rendering. */
    public static String description(String body) {
        String text = LinkDefinitions.strip(body);
        int at = headingAt(text);
        return at < 0 ? text : text.substring(0, at).stripTrailing() + (at == 0 ? "" : "\n");
    }

    /** A new description above the History, which is kept verbatim. */
    public static String withDescription(String body, String description) {
        String text = LinkDefinitions.strip(body);
        int at = headingAt(text);
        String history = at < 0 ? "" : text.substring(at);
        String top = description.stripTrailing();
        return history.isEmpty() ? top + "\n" : (top.isEmpty() ? "" : top + "\n\n") + history;
    }

    /** Where the {@code ## History} heading line starts, or -1. */
    private static int headingAt(String text) {
        if (text.startsWith(HEADING + "\n") || text.equals(HEADING)) {
            return 0;
        }
        int at = text.indexOf("\n" + HEADING + "\n");
        if (at < 0 && text.endsWith("\n" + HEADING)) {
            at = text.length() - HEADING.length() - 1;
        }
        return at < 0 ? -1 : at + 1;
    }
}
