package com.gft.tsbo.agenttools.roadmap.usecase;

import com.gft.tsbo.agenttools.common.port.MarkdownParser;
import com.gft.tsbo.agenttools.common.port.MarkdownParser.NumberedItem;
import com.gft.tsbo.agenttools.roadmap.domain.Sections;
import com.gft.tsbo.agenttools.roadmap.domain.TicketKind;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Who decided each item of a Detail ticket (Interaction Modes in the Tools item 9; Marks checked when a Detail ticket
 * is resolved): with a {@code session}, each numbered item of the Resolution ends in {@code [user]} or
 * {@code [agent]}. {@code ticket resolve} refuses what {@code lint} warns about.
 */
public final class DecisionMarks {

    private static final String USER = "[user]";
    private static final String AGENT = "[agent]";
    /** The session without the human, in which only the Agent decides. */
    private static final String DETAILING = "detailing";

    private final MarkdownParser markdown;

    public DecisionMarks(MarkdownParser markdown) {
        this.markdown = markdown;
    }

    /** What breaks the mark rules in a ticket's body; nothing for another kind or without a {@code session}. */
    List<String> problems(Map<String, Object> fm, String body) {
        if (!TicketKind.DETAIL.equals(fm.get("kind")) || fm.get(RoadmapPolicy.SESSION) == null) {
            return List.of();
        }
        var items = markdown.numberedItems(Sections.text(body, RoadmapPolicy.RESOLUTION));
        if (items.isEmpty()) {
            return List.of("the Resolution has no numbered item, so none of its decisions carries a mark; number them "
                    + "and end each in " + USER + " or " + AGENT);
        }
        var problems = new ArrayList<String>();
        var unmarked = numbers(items, i -> !i.source().endsWith(USER) && !i.source().endsWith(AGENT));
        if (!unmarked.isEmpty()) {
            problems.add(named(unmarked) + (unmarked.size() == 1 ? " does" : " do") + " not end in " + USER + " or "
                    + AGENT);
        }
        var users = DETAILING.equals(fm.get(RoadmapPolicy.SESSION))
                ? numbers(items, i -> i.source().endsWith(USER)) : List.<String>of();
        if (!users.isEmpty()) {
            problems.add(named(users) + (users.size() == 1 ? " is" : " are") + " marked " + USER + ", but the session "
                    + DETAILING + " is without the human");
        }
        return problems;
    }

    private static List<String> numbers(List<NumberedItem> items, Predicate<NumberedItem> which) {
        return items.stream().filter(which).map(i -> String.valueOf(i.number())).toList();
    }

    private static String named(List<String> numbers) {
        return (numbers.size() == 1 ? "item " : "items ") + String.join(", ", numbers) + " of the Resolution";
    }
}
