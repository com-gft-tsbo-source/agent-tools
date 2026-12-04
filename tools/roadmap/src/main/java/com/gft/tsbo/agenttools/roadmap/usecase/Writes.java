package com.gft.tsbo.agenttools.roadmap.usecase;

import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.Timestamps;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.document.DocumentIndex.Entry;
import com.gft.tsbo.agenttools.common.domain.document.DocumentType;
import com.gft.tsbo.agenttools.common.domain.document.Pins;
import com.gft.tsbo.agenttools.common.domain.document.RefArgument;
import com.gft.tsbo.agenttools.common.domain.document.TypeRegistry;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore.Stored;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

/**
 * What the writes of at-roadmap share (Detailing the roadmap store items 9, 10 and 19): reading a Map or ticket,
 * refusing hand edits of Tool fields and fields at-roadmap keeps, the refs given through {@code --map},
 * {@code --blocked-by} and {@code --ref}, and the response of a write.
 */
public final class Writes {

    private final DocumentStore store;
    private final Clock clock;
    private final String author;

    public Writes(DocumentStore store, Clock clock, String author) {
        this.store = store;
        this.clock = clock;
        this.author = author;
    }

    DocumentStore store() {
        return store;
    }

    String author() {
        return author;
    }

    String now() {
        return Timestamps.format(clock.instant());
    }

    Instant instant() {
        return clock.instant();
    }

    /**
     * The Map or ticket, by Handle or Document ID.
     *
     * @param command the command for the other type, named in the refusal, e.g. {@code ticket show}
     * @throws ToolException not found (exit 3), usage (exit 2) for the other type
     */
    Stored read(String idOrHandle, String type, String verb, String command) {
        var stored = store.read(idOrHandle);
        if (!type.equals(stored.entry().type())) {
            throw ToolException.usage(stored.entry().handle() + " is " + article(stored.entry().type()) + "; "
                    + verb + " takes " + article(type) + ". Use at-roadmap " + command + " "
                    + stored.entry().handle() + ".");
        }
        return stored;
    }

    private static String article(String type) {
        return RoadmapPolicy.MAP.equals(type) ? "a Map" : "a ticket";
    }

    /** @throws ToolException usage (exit 2) for status, a field at-roadmap keeps, or one the command does not change */
    static void requireChangeable(Map<String, Object> changes, Set<String> changeable, String command) {
        var kept = new TreeSet<String>();
        var unknown = new TreeSet<String>();
        for (var field : changes.keySet()) {
            if (RoadmapPolicy.TOOL_FIELDS.contains(field) || "updated".equals(field) || "refs".equals(field)) {
                kept.add(field);
            } else if (!changeable.contains(field)) {
                unknown.add(field);
            }
        }
        if (!kept.isEmpty()) {
            throw ToolException.usage(kept + " are kept by at-roadmap itself; " + command + " changes only "
                    + new TreeSet<>(changeable) + ".");
        }
        if (!unknown.isEmpty()) {
            throw ToolException.usage(command + " changes only " + new TreeSet<>(changeable) + ", not " + unknown
                    + ".");
        }
        if (changes.isEmpty()) {
            throw ToolException.usage(command + " needs one of " + new TreeSet<>(changeable) + ".");
        }
    }

    /** @throws ToolException rejected (exit 5) naming each Tool field whose value differs from the recorded one */
    void refuseToolFieldEdits(Stored stored) {
        toolFieldEdits(stored).ifPresent(edits -> {
            throw new ToolException(Problem.rejected(stored.entry().handle() + " has " + edits + ". Only at-roadmap "
                    + "changes them; restore them in the file. Nothing was written."));
        });
    }

    /** {@code hand edits of Tool fields: <field> (recorded '<value>'), …}; empty without such edits. */
    Optional<String> toolFieldEdits(Stored stored) {
        var edit = store.handEdit(stored);
        if (edit.isEmpty() || edit.get().toolFields().isEmpty()) {
            return Optional.empty();
        }
        var fields = new ArrayList<String>();
        edit.get().toolFields().forEach((field, recorded) -> fields.add(field + " (recorded '" + recorded + "')"));
        return Optional.of("hand edits of Tool fields: " + String.join(", ", fields));
    }

    /**
     * The Map a ticket goes into, by Handle: it must be an active Map.
     *
     * @throws ToolException rejected (exit 5) for no Map or a reached one
     */
    Entry activeMap(String handle) {
        var entry = store.index().find(handle).orElseThrow(() -> new ToolException(Problem.rejected(handle
                + " is no Map in the store. Nothing was written.")));
        if (!RoadmapPolicy.MAP.equals(entry.type())) {
            throw new ToolException(Problem.rejected(entry.handle() + " is a " + entry.type()
                    + ", not a Map. Nothing was written."));
        }
        if ("reached".equals(entry.frontmatter().get("status"))) {
            throw new ToolException(Problem.rejected(entry.handle() + " is reached; open fog in a new Map. "
                    + "Nothing was written."));
        }
        return entry;
    }

    /**
     * The {@code depends-on} targets of {@code --blocked-by}, bare Handles of tickets or Maps in the store;
     * {@code [""]} is none.
     *
     * @throws ToolException usage (exit 2) for {@code ""} beside a Handle or a ref with a rel, pin or name;
     *                       rejected (exit 5) for another type or a missing target
     */
    List<Entry> blockedBy(List<String> given) {
        if (given.size() == 1 && given.get(0).isBlank()) {
            return List.of();
        }
        if (given.stream().anyMatch(String::isBlank)) {
            throw ToolException.usage("--blocked-by \"\" clears the blocking edges and stands alone; give it "
                    + "without Handles, or the Handles without it.");
        }
        var types = store.types();
        var out = new ArrayList<Entry>();
        for (var handle : given) {
            if (handle.contains("=") || handle.contains("@") || handle.contains(":")) {
                throw ToolException.usage("--blocked-by takes a bare Handle, not '" + handle + "'; tickets and "
                        + "Maps carry no pin.");
            }
            var type = types.typeOf(handle).map(DocumentType::name);
            if (type.isPresent() && !Set.of(RoadmapPolicy.MAP, RoadmapPolicy.TICKET).contains(type.get())) {
                throw new ToolException(Problem.rejected(handle + " is " + (type.get().matches("[aeiou].*") ? "an "
                        : "a ") + type.get() + "; a ticket is blocked only by tickets and Maps. Reference it with "
                        + "--ref derives-from=" + handle + " or --ref implements=" + handle
                        + ", or wait for it with an errand. Nothing was written."));
            }
            out.add(store.index().find(handle).orElseThrow(() -> new ToolException(Problem.rejected(handle
                    + " is no ticket or Map in the store. Nothing was written."))));
        }
        return out;
    }

    /**
     * The refs of {@code --ref}, resolved through their owners; a ref given again as {@code previous} holds it
     * keeps its entry, Pin included, unless a Pin is given.
     *
     * @throws ToolException usage (exit 2) for a malformed ref or the rels {@code part-of} and {@code depends-on};
     *                       rejected (exit 5) for a ref that does not resolve
     */
    List<Map<String, Object>> otherRefs(List<String> given, List<Map<String, Object>> previous) {
        var refs = new ArrayList<Map<String, Object>>();
        for (var text : given) {
            RefArgument ref;
            try {
                ref = RefArgument.parse(text);
            } catch (IllegalArgumentException e) {
                throw ToolException.usage("--ref " + e.getMessage());
            }
            if (RoadmapPolicy.PART_OF.equals(ref.rel())) {
                throw ToolException.usage("--ref " + text + ": a ticket names its Map with --map.");
            }
            if (RoadmapPolicy.DEPENDS_ON.equals(ref.rel())) {
                throw ToolException.usage("--ref " + text + ": a ticket names what blocks it with --blocked-by.");
            }
            refs.add(ref.toRef());
        }
        var ids = refs.stream().map(r -> String.valueOf(r.get("id"))).toList();
        var answers = store.references().resolve(ids);
        var types = store.types();
        var missing = new ArrayList<String>();
        var out = new ArrayList<Map<String, Object>>();
        for (var ref : refs) {
            var id = String.valueOf(ref.get("id"));
            var target = types.typeOf(id);
            var answer = answers.get(id);
            if (target.isEmpty()) {
                missing.add(id + " is no Handle or Document ID of a known type");
                continue;
            }
            if (answer.isMissing()) {
                missing.add(id + " is no Document in " + (store.owns(target.get().name()) ? "the store"
                        : target.get().owner() + "'s store"));
                continue;
            }
            var kept = previous.stream().filter(p -> ref.get("rel").equals(p.get("rel"))
                    && answer.id().equals(p.get("id"))).findFirst();
            out.add(kept.isPresent() && !ref.containsKey(Pins.FIELD) ? kept.get() : ref);
        }
        if (!missing.isEmpty()) {
            throw new ToolException(Problem.rejected("The refs do not resolve: " + String.join("; ", missing)
                    + ". Nothing was written.").with("violations", missing));
        }
        return out;
    }

    /**
     * The Tasks of {@code --tasks} by their Handles, resolved through their owner as refs are (An uninterrupted Task
     * List item 4); a Document ID becomes the Task's Handle.
     *
     * @throws ToolException rejected (exit 5) for one that is no Task or does not resolve
     */
    List<String> tasks(List<String> given) {
        var answers = store.references().resolve(given);
        var problems = new ArrayList<String>();
        var out = new ArrayList<String>();
        for (var ref : given) {
            var answer = answers.get(ref);
            if (answer == null || answer.isMissing()) {
                problems.add(ref + " is no Task in at-task's store");
            } else if (!"task".equals(answer.type())) {
                problems.add(ref + " is no Task but " + (answer.type().matches("[aeiou].*") ? "an " : "a ")
                        + answer.type());
            } else if (!out.contains(answer.handle())) {
                out.add(answer.handle());
            }
        }
        if (!problems.isEmpty()) {
            throw new ToolException(Problem.rejected("The tasks do not resolve: " + String.join("; ", problems)
                    + ". Nothing was written.").with("violations", problems));
        }
        return out;
    }

    /**
     * @param what the ticket, named in the refusal
     * @throws ToolException rejected (exit 5) naming the Detail rules the ticket's frontmatter would break
     */
    void refuseDetailProblems(String what, Map<String, Object> fm) {
        var index = store.index();
        var problems = RoadmapPolicy.detailProblems(fm, ref -> index.find(ref).map(Entry::frontmatter));
        if (!problems.isEmpty()) {
            throw new ToolException(Problem.rejected(what + " would break the rules of its type: "
                    + String.join("; ", problems) + ". Nothing was written.").with("violations", problems));
        }
    }

    /** A ref as a write gives it to the store, {@code {id, rel}}. */
    static Map<String, Object> ref(Entry target, String rel) {
        var ref = new LinkedHashMap<String, Object>();
        ref.put("id", target.id().toString());
        ref.put("rel", rel);
        return ref;
    }

    /** {@code {handle, id, type, title, status, revision, path, stale-pins}}. */
    Map<String, Object> written(Stored written) {
        var fm = written.document().frontmatter();
        var result = new LinkedHashMap<String, Object>();
        result.put("handle", written.entry().handle().toString());
        result.put("id", written.entry().id().toString());
        result.put("type", written.entry().type());
        result.put("title", fm.get("title"));
        result.put("status", fm.get("status"));
        result.put("revision", written.revision());
        result.put("path", written.entry().path());
        store.putStalePins(written, result);
        return result;
    }

    /** The registry the store checks against. */
    TypeRegistry types() {
        return store.types();
    }
}
