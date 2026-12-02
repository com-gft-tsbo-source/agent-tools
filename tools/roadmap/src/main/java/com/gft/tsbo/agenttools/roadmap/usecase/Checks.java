package com.gft.tsbo.agenttools.roadmap.usecase;

import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.document.DocumentIndex.Entry;
import com.gft.tsbo.agenttools.common.domain.document.DocumentIssue;
import com.gft.tsbo.agenttools.common.domain.document.LintReport;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore.HandEdit;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * {@code lint} of the roadmap store (Detailing the roadmap store item 18): the store's rules with the
 * {@link RoadmapPolicy}, refs and a Detail ticket's Tasks across stores through their owners, and hand edits the Tool
 * did not record.
 */
public final class Checks {

    private final DocumentStore store;

    public Checks(DocumentStore store) {
        this.store = store;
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
        var edit = store.handEdit(stored).filter(HandEdit::edited);
        if (edit.isPresent() && !edit.get().toolFields().isEmpty()) {
            var fields = new ArrayList<String>();
            edit.get().toolFields().forEach((field, recorded) -> fields.add(field + " (recorded '" + recorded
                    + "')"));
            issues.add(DocumentIssue.error(handle, "hand edit of Tool fields: " + String.join(", ", fields)
                    + "; every write is refused until they are restored."));
        } else if (edit.isPresent() && RoadmapPolicy.frozen(stored.document().frontmatter())) {
            issues.add(DocumentIssue.error(handle, "hand edit of a frozen " + stored.entry().type() + " ("
                    + stored.document().frontmatter().get("status") + "); it stays as it was written."));
        }
        return issues;
    }
}
