package com.gft.tsbo.agenttools.common.usecase;

import com.gft.tsbo.agenttools.common.domain.document.DocumentIssue;
import com.gft.tsbo.agenttools.common.domain.document.Pins;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore.Stored;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Predicate;

/**
 * What a Tool tells its {@link DocumentStore} about its own Documents (Detailing the neutral store), so the store
 * names no Tool's fields, statuses or types.
 *
 * @param toolFields the fields only the Tool changes, {@link #STORE_FIELDS} among them; a hand edit of one is
 *                   reported by {@link DocumentStore#handEdit}
 * @param frozen     whether a Document, given its frontmatter, is frozen: {@link DocumentStore#lint} then reports
 *                   a stale anchor as a warning instead of an error
 * @param lint       the Tool's own {@code lint} rules, given the Document and whether it is frozen
 * @param owners     the Tool's executables: the store scans, creates and numbers only the types they own
 *                   ({@code x-owner})
 * @param openStatuses the statuses of a writer whose stale pins {@link DocumentStore#lint} warns about, so a store
 *                     whose Documents stay open in statuses of their own learns that a source changed (Shared
 *                     pieces for the roadmap store)
 * @param body       the body as every write stores it, given the frontmatter being written and the body: a Tool
 *                   generates a section from a field this way (Sources after create); unchanged by default
 * @param keepBodies whether every body is stored exactly as {@code body} gives it: no link definitions are
 *                   generated or stripped and no cited names checked, for a body the Tool only quotes, as a Run
 *                   record does its Prompt
 */
public record StorePolicy(List<String> toolFields, Predicate<Map<String, Object>> frozen,
        BiFunction<Stored, Boolean, List<DocumentIssue>> lint, Set<String> owners, Set<String> openStatuses,
        BiFunction<Map<String, Object>, String, String> body, boolean keepBodies) {

    /** The fields the store itself writes: identity, {@code revision}, {@code created}, {@code author}, {@code status}. */
    public static final List<String> STORE_FIELDS = List.of("id", "handle", "type", "revision", "created", "author",
            "status");

    public StorePolicy {
        toolFields = List.copyOf(toolFields);
        Objects.requireNonNull(frozen);
        Objects.requireNonNull(lint);
        owners = Set.copyOf(owners);
        openStatuses = Set.copyOf(openStatuses);
        Objects.requireNonNull(body);
    }

    /** A policy whose bodies get the generated link definitions. */
    public StorePolicy(List<String> toolFields, Predicate<Map<String, Object>> frozen,
            BiFunction<Stored, Boolean, List<DocumentIssue>> lint, Set<String> owners, Set<String> openStatuses,
            BiFunction<Map<String, Object>, String, String> body) {
        this(toolFields, frozen, lint, owners, openStatuses, body, false);
    }

    /** A policy without a body hook. */
    public StorePolicy(List<String> toolFields, Predicate<Map<String, Object>> frozen,
            BiFunction<Stored, Boolean, List<DocumentIssue>> lint, Set<String> owners, Set<String> openStatuses) {
        this(toolFields, frozen, lint, owners, openStatuses, (fm, body) -> body);
    }

    /** A policy whose open statuses are the Document lifecycle's, {@link Pins#OPEN}. */
    public StorePolicy(List<String> toolFields, Predicate<Map<String, Object>> frozen,
            BiFunction<Stored, Boolean, List<DocumentIssue>> lint, Set<String> owners) {
        this(toolFields, frozen, lint, owners, Pins.OPEN);
    }

    /** This policy with {@link #keepBodies}. */
    public StorePolicy keepingBodies() {
        return new StorePolicy(toolFields, frozen, lint, owners, openStatuses, body, true);
    }
}
