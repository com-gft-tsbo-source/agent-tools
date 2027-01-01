package com.gft.tsbo.agenttools.roadmap.usecase;

import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.document.DocumentIndex.Entry;
import com.gft.tsbo.agenttools.common.domain.document.DocumentIssue;
import com.gft.tsbo.agenttools.common.domain.document.LintReport;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore.HandEdit;
import java.time.Clock;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * {@code lint} of the roadmap store (Detailing the roadmap store item 18): the store's rules with the
 * {@link RoadmapPolicy}, refs and a Detail ticket's Tasks across stores through their owners, its Decision Marks,
 * and hand edits the Tool did not record.
 */
public final class Checks {

    private final DocumentStore store;
    private final Clock clock;
    private final DecisionMarks marks;

    /** @param clock tells an expired Lease */
    public Checks(DocumentStore store, Clock clock, DecisionMarks marks) {
        this.store = store;
        this.clock = clock;
        this.marks = marks;
    }

    /**
     * {@code {documents, errors, warnings, infos, issues}} for the given Maps and tickets, or the whole store with
     * the files that could not be indexed.
     *
     * @throws ToolException not found (exit 3) for a ref that is no Map or ticket of the store
     */
    public Map<String, Object> lint(List<String> refs) {
        var refreshed = store.refresh();
        var index = refreshed.index();
        var entries = new LinkedHashSet<Entry>();
        var issues = new ArrayList<DocumentIssue>();
        if (refs.isEmpty()) {
            entries.addAll(index.entries());
            refreshed.skippedFiles().forEach(s -> issues.add(DocumentIssue.error(s.path(), "not indexed: "
                    + s.reason())));
        } else {
            for (var ref : refs) {
                entries.add(index.find(ref).orElseThrow(() -> new ToolException(Problem.notFound("No Map or ticket "
                        + ref + "."))));
            }
        }
        var found = new ArrayList<DocumentIssue>();
        for (var entry : entries) {
            try {
                found.addAll(issues(store.read(entry.id().toString())));
            } catch (ToolException e) {
                found.add(DocumentIssue.error(entry.handle().toString(), e.problem().detail()));
            }
        }
        found.addAll(issues);
        return LintReport.of(entries.size(), found);
    }

    private List<DocumentIssue> issues(DocumentStore.Stored stored) {
        var handle = stored.entry().handle().toString();
        var issues = new ArrayList<>(store.lint(stored));
        if (stored.document().frontmatter().get(RoadmapPolicy.TASKS) instanceof List<?> tasks && !tasks.isEmpty()) {
            var refs = tasks.stream().map(String::valueOf).toList();
            var answers = store.references().resolve(refs);
            for (var ref : refs) {
                var answer = answers.get(ref);
                if (answer == null || answer.isMissing() || !"task".equals(answer.type())) {
                    issues.add(DocumentIssue.error(handle, "tasks names " + ref + ", which is no Task in at-task's "
                            + "store."));
                }
            }
        }
        var fm = stored.document().frontmatter();
        if (RoadmapPolicy.TICKET.equals(stored.entry().type()) && !RoadmapPolicy.frozen(fm)
                && Declarations.missing(fm.get("kind"), Declarations.none(fm), RoadmapPolicy.refs(fm))) {
            issues.add(DocumentIssue.warning(handle, "The ticket does not say what it amends; ticket update declares it "
                    + "with --ref amends=<ticket> or --amends-none."));
        }
        marks.problems(fm, stored.document().body()).forEach(p -> issues.add(DocumentIssue.warning(handle, p + ".")));
        var edit = store.handEdit(stored).filter(HandEdit::edited);
        if (edit.isPresent() && !edit.get().toolFields().isEmpty()) {
            var fields = new ArrayList<String>();
            edit.get().toolFields().forEach((field, recorded) -> fields.add(field + " (recorded '" + recorded
                    + "')"));
            var message = new StringBuilder("hand edit of Tool fields: " + String.join(", ", fields)
                    + "; every write is refused until they are restored.");
            if (below(fm.get("revision"), edit.get().toolFields().get("revision"))) {
                message.append(" The file is older than the index's record, as after switching branches: run "
                        + "at-roadmap reindex.");
            }
            if (Claims.LEASE.expired(fm, clock.instant())) {
                message.append(" Its Lease has expired and stays until an explicit release after the restore.");
            }
            issues.add(DocumentIssue.error(handle, message.toString()));
        } else if (edit.isPresent() && RoadmapPolicy.frozen(stored.document().frontmatter())) {
            issues.add(DocumentIssue.error(handle, "hand edit of a frozen " + stored.entry().type() + " ("
                    + stored.document().frontmatter().get("status") + "); it stays as it was written."));
        }
        return issues;
    }

    /** Whether the file's revision is below the recorded one, as a branch switch leaves it. */
    private static boolean below(Object revision, Object recorded) {
        try {
            return recorded != null && Long.parseLong(String.valueOf(revision))
                    < Long.parseLong(String.valueOf(recorded));
        } catch (NumberFormatException e) {
            return false;
        }
    }
}
