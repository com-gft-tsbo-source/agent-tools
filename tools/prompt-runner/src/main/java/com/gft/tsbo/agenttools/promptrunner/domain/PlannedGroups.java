package com.gft.tsbo.agenttools.promptrunner.domain;

import com.gft.tsbo.agenttools.common.domain.MarkdownOutline;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.regex.Pattern;

/**
 * The Groups a Transformation Plan lists as {@code ### <key>: <title>} under its one {@code ## Groups}, in Planned
 * Order (A Transformation Plan next cannot read).
 *
 * @param faults why the Plan cannot be read; empty when it can
 */
public record PlannedGroups(List<Group> groups, List<String> faults) {

    private static final String SECTION = "Groups";
    private static final int SECTION_LEVEL = 2;
    private static final String FORM = "'### <key>: <title>'";
    private static final Pattern HEADING = Pattern.compile("(\\S+):\\s+(\\S.*)");

    public record Group(String key, String title) {
    }

    public PlannedGroups {
        groups = List.copyOf(groups);
        faults = List.copyOf(faults);
    }

    public static PlannedGroups of(MarkdownOutline body) {
        int sections = 0;
        boolean inside = false;
        var headings = new ArrayList<String>();
        for (var heading : body.headings()) {
            if (heading.level() <= SECTION_LEVEL) {
                inside = heading.level() == SECTION_LEVEL && SECTION.equals(heading.text().strip());
                sections += inside ? 1 : 0;
            } else if (inside && heading.level() == SECTION_LEVEL + 1) {
                headings.add(heading.text().strip());
            }
        }
        if (sections != 1) {
            return new PlannedGroups(List.of(), List.of(sections == 0 ? "it has no section '## Groups'"
                    : "it has more than one section '## Groups'"));
        }
        if (headings.isEmpty()) {
            return new PlannedGroups(List.of(), List.of("its section Groups has no heading " + FORM));
        }
        return read(headings);
    }

    private static PlannedGroups read(List<String> headings) {
        var groups = new ArrayList<Group>();
        var keys = new LinkedHashSet<String>();
        var faults = new LinkedHashSet<String>();
        for (var heading : headings) {
            var matcher = HEADING.matcher(heading);
            if (!matcher.matches()) {
                faults.add("the heading '### " + heading + "' under Groups is not " + FORM);
            } else if (!keys.add(matcher.group(1))) {
                faults.add("the key '" + matcher.group(1) + "' occurs more than once under Groups");
            } else {
                groups.add(new Group(matcher.group(1), matcher.group(2)));
            }
        }
        return new PlannedGroups(groups, List.copyOf(faults));
    }
}
