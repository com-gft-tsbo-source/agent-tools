package com.gft.tsbo.agenttools.doc.usecase;

import java.util.Set;
import com.gft.tsbo.agenttools.common.domain.document.DocumentIssue;
import com.gft.tsbo.agenttools.common.domain.document.Pins;
import com.gft.tsbo.agenttools.common.domain.document.Scope;
import com.gft.tsbo.agenttools.common.domain.document.TypeRegistry;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore.Stored;
import com.gft.tsbo.agenttools.common.usecase.StorePolicy;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * The doc store's {@link StorePolicy} (Detailing the neutral store): the lifecycle's transition fields, frozen
 * once no longer a draft, the Finding Kind check, and a Research Note's {@code ## Sources} generated on every write.
 */
public final class DocumentPolicy {

    /**
     * The fields only the doc Tool changes (Document lifecycle details): those the store writes and the transition
     * fields.
     */
    public static final List<String> TOOL_FIELDS = Stream.concat(StorePolicy.STORE_FIELDS.stream(),
            Stream.of("content-revision", "submitted", "reworked", "approved", "superseded")).toList();

    private DocumentPolicy() {
    }

    /**
     * A Document is frozen in {@code lint} once it is no longer a draft; an open successor does not count here
     * ({@link Writes} has the fuller notion for writes and hand edits). A Finding that no longer fits its kind is
     * an error in a draft and a warning in a frozen Document.
     */
    public static StorePolicy of(TypeRegistry types) {
        return new StorePolicy(TOOL_FIELDS, fm -> !"draft".equals(fm.get("status")),
                (stored, frozen) -> kindMismatches(types, stored, frozen), Set.of(Scope.DOC.executable()), Pins.OPEN,
                SourcesSection::apply);
    }

    private static List<DocumentIssue> kindMismatches(TypeRegistry types, Stored stored, boolean frozen) {
        var fm = stored.document().frontmatter();
        var issues = new ArrayList<DocumentIssue>();
        if (!"finding".equals(fm.get("type"))) {
            return issues;
        }
        String handle = stored.entry().handle().toString();
        for (var violation : types.findingKinds().check(fm, null)) {
            String message = "kind-mismatch: " + violation;
            issues.add(frozen ? DocumentIssue.warning(handle, message) : DocumentIssue.error(handle, message));
        }
        return issues;
    }
}
