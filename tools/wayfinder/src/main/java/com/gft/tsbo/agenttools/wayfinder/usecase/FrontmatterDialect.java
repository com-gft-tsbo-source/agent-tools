package com.gft.tsbo.agenttools.wayfinder.usecase;

import com.gft.tsbo.agenttools.common.domain.Document;
import com.gft.tsbo.agenttools.common.domain.DocumentFormatException;
import com.gft.tsbo.agenttools.common.usecase.DocumentCodec;
import com.gft.tsbo.agenttools.wayfinder.domain.TicketBody;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * {@code --dialect frontmatter} (Detailing the roadmap import items 5, 6 and 8, Detailing at-wayfinder import items 3,
 * 7 and 8): the map and each ticket in {@code tickets/} carry YAML frontmatter; a ticket has {@code id},
 * {@code title}, one {@code wayfinder:<kind>} label, {@code status} {@code open} or {@code closed}, {@code assignee}
 * and {@code blocked_by}, its Resolution under {@code ## Resolution}.
 */
final class FrontmatterDialect implements Dialect {

    private static final Pattern FILE = Pattern.compile("^(\\d+)-.*\\.md$");
    private static final Pattern LABEL = Pattern.compile("^wayfinder:(research|prototype|grilling|task)$");

    private final DocumentCodec codec;

    FrontmatterDialect(DocumentCodec codec) {
        this.codec = codec;
    }

    @Override
    public String tickets() {
        return "tickets";
    }

    @Override
    public String number() {
        return "id";
    }

    @Override
    public String blockedBy() {
        return "blocked_by";
    }

    @Override
    public boolean rulesOut() {
        return false;
    }

    @Override
    public List<String> map(Map<String, Object> frontmatter) {
        var violations = new ArrayList<String>();
        if (!List.of("wayfinder:map").equals(frontmatter.get("labels"))) {
            violations.add("its labels are " + frontmatter.get("labels") + ", not [wayfinder:map]");
        }
        if ("closed".equals(frontmatter.get("status"))) {
            violations.add("is closed; a Map is imported active");
        } else if (!"open".equals(frontmatter.get("status"))) {
            violations.add("status " + frontmatter.get("status") + " is not open");
        }
        return violations;
    }

    @Override
    public Read ticket(String fileName, String text) {
        var violations = new ArrayList<String>();
        Document document;
        try {
            document = codec.parse(text);
        } catch (DocumentFormatException e) {
            return new Read(null, null, null, null, null, List.of(), null, List.of(e.getMessage()));
        }
        var fm = document.frontmatter();
        var id = number(violations, "id", fm.get("id"));
        if (fm.get("id") == null) {
            violations.add("has no id");
        }
        var name = FILE.matcher(fileName);
        if (!name.matches()) {
            violations.add("the file name is not NNN-slug.md");
        } else if (id != null && Long.parseLong(name.group(1)) != id) {
            violations.add("the file name says " + Long.parseLong(name.group(1)) + ", its id " + id);
        }
        String title = null;
        if (fm.get("title") instanceof String t && !t.isBlank()) {
            title = t.strip();
        } else {
            violations.add("has no title");
        }
        boolean resolution = TicketBody.hasResolution(document.body());
        String status = null;
        var given = fm.get("status");
        if (given == null) {
            violations.add("has no status");
        } else if ("closed".equals(given)) {
            status = "resolved";
            if (!resolution) {
                violations.add("is closed without a ## Resolution");
            }
        } else if ("open".equals(given)) {
            status = "open";
            if (resolution) {
                violations.add("is open but has a ## Resolution");
            }
        } else {
            violations.add("status " + given + " is neither open nor closed");
        }
        var kind = kind(violations, fm.get("labels"));
        String assignee = null;
        if (fm.get("assignee") instanceof String a && !a.isBlank()) {
            assignee = a.strip();
        } else if (fm.get("assignee") != null) {
            assignee = String.valueOf(fm.get("assignee"));
        }
        var blockedBy = new ArrayList<Long>();
        if (fm.get("blocked_by") instanceof List<?> list) {
            list.forEach(v -> Optional.ofNullable(number(violations, "blocked_by", v)).ifPresent(blockedBy::add));
        } else if (fm.get("blocked_by") != null) {
            violations.add("blocked_by is no list of ids");
        }
        return new Read(id, title, status, kind, assignee == null ? null : "assignee: " + assignee, blockedBy,
                document.body(), violations);
    }

    private static String kind(List<String> violations, Object labels) {
        var list = labels instanceof List<?> l ? l : labels == null ? List.of() : List.of(labels);
        String kind = null;
        for (var label : list) {
            var m = LABEL.matcher(String.valueOf(label));
            if (m.matches() && kind == null) {
                kind = "task".equals(m.group(1)) ? "errand" : m.group(1);
            } else {
                violations.add("label " + label + " is unknown; a ticket has one wayfinder:<research|"
                        + "prototype|grilling|task>");
            }
        }
        if (kind == null && list.isEmpty()) {
            violations.add("has no wayfinder:<research|prototype|grilling|task> label");
        }
        return kind;
    }

    private static Long number(List<String> violations, String field, Object value) {
        if (value instanceof Number n) {
            return n.longValue();
        }
        if (value instanceof String s && s.strip().matches("\\d+")) {
            return Long.parseLong(s.strip());
        }
        if (value != null) {
            violations.add(field + " " + value + " is no number");
        }
        return null;
    }
}
