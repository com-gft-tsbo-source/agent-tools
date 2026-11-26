package com.gft.tsbo.agenttools.common.domain.document;

import com.gft.tsbo.agenttools.common.domain.document.DocumentIssue.Severity;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** The report of a store's {@code lint} (Shared pieces for the roadmap store). */
public final class LintReport {

    private LintReport() {
    }

    /**
     * {@code {documents, errors, warnings, infos, issues: [{severity, document, message}]}}, the issues in the order
     * given.
     */
    public static Map<String, Object> of(int documents, List<DocumentIssue> issues) {
        var views = new ArrayList<Object>();
        for (var issue : issues) {
            var view = new LinkedHashMap<String, Object>();
            view.put("severity", issue.severity().name().toLowerCase(Locale.ROOT));
            view.put("document", issue.handle());
            view.put("message", issue.message());
            views.add(view);
        }
        var result = new LinkedHashMap<String, Object>();
        result.put("documents", (long) documents);
        result.put("errors", count(issues, Severity.ERROR));
        result.put("warnings", count(issues, Severity.WARNING));
        result.put("infos", count(issues, Severity.INFO));
        result.put("issues", views);
        return result;
    }

    private static long count(List<DocumentIssue> issues, Severity severity) {
        return issues.stream().filter(i -> i.severity() == severity).count();
    }
}
