package com.gft.tsbo.agenttools.migrate.usecase;

import com.gft.tsbo.agenttools.common.port.References.Resolution;
import com.gft.tsbo.agenttools.task.domain.Entry;
import com.gft.tsbo.agenttools.task.domain.Preflight;
import com.gft.tsbo.agenttools.task.usecase.PinMigration;
import com.gft.tsbo.agenttools.task.usecase.PinMigration.StoredTask;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The mapping of a legacy Preflight Pin onto the Task's refs (Reference-native Preflight Pins item 15): each Handle in
 * {@code matches} becomes an {@code input} ref with {@code via: [glob]}, each Handle in {@code refs} is classified by
 * the Task's current declarations ({@code id} input, {@code awaits} ref, Detail ticket naming the Task), each ref
 * pinned at the legacy revision. A Handle that does not resolve or fits no class is a conservative case: the faithful
 * entries are kept and the Task gets no Preflight Validation Record. No Pin is raised to a current revision.
 */
final class PinMapping {

    static final String INPUT = "input";
    static final String DETAILED_BY = "detailed-by";
    static final String AWAITS = Entry.AWAITS;
    private static final String PINS = "pins";
    private static final String CONTEXT = "preflight";
    private static final String POLICY = "v1";

    private final PinMigration tasks;

    PinMapping(PinMigration tasks) {
        this.tasks = tasks;
    }

    /**
     * @param refs         the Task's refs as the migration writes them
     * @param validation   the Preflight Validation Record, {@code null} in a conservative case
     * @param mapped       what each legacy Handle became, one line each ({@code TICKET-0001 r3 → input [glob]})
     * @param conservative the conservative cases, one line each
     */
    record Mapped(List<Object> refs, Map<String, Object> validation, List<String> mapped,
                  List<String> conservative) {
    }

    Mapped map(StoredTask t) {
        var pin = Entry.map(t.frontmatter().get(Preflight.PIN));
        var pinned = Entry.map(pin.get("refs"));
        var matches = pin.get("matches") instanceof List<?> l ? l.stream().map(String::valueOf).toList()
                : List.<String>of();
        var conservative = new ArrayList<String>();
        if (!(pin.get("revision") instanceof Number)) {
            conservative.add("the legacy Pin has no revision");
        }
        var handles = new LinkedHashSet<String>(matches);
        handles.addAll(pinned.keySet());
        var resolved = tasks.resolve(List.copyOf(handles));

        var idInputs = ids(tasks.resolve(tasks.inputs(t.id()).stream()
                .filter(i -> i.get("id") instanceof String).map(i -> (String) i.get("id")).toList()));
        var stored = Entry.maps(t.frontmatter().get("refs"));
        var awaited = new LinkedHashSet<String>();
        stored.stream().filter(r -> AWAITS.equals(r.get("rel"))).forEach(r -> awaited.add(String.valueOf(r.get("id"))));
        var details = ids(tasks.resolve(tasks.details(t.handle())));

        var mapped = new ArrayList<String>();
        var inputs = new ArrayList<Map<String, Object>>();
        var detailed = new ArrayList<Map<String, Object>>();
        var awaitPins = new LinkedHashMap<String, Long>();
        for (var handle : handles) {
            var r = resolved.get(handle);
            if (r == null || !r.isFound() || r.id() == null) {
                conservative.add(handle + " does not resolve");
                continue;
            }
            if (!(pinned.get(handle) instanceof Number n)) {
                conservative.add(handle + " is a match without a pinned revision");
                continue;
            }
            long revision = n.longValue();
            var classes = new ArrayList<String>();
            var via = new ArrayList<String>();
            if (idInputs.contains(r.id())) {
                via.add("id");
            }
            if (matches.contains(handle)) {
                via.add("glob");
            }
            if (!via.isEmpty()) {
                var ref = ref(r, INPUT);
                ref.put("via", via);
                ref.put(PINS, pin(revision));
                inputs.add(ref);
                classes.add(INPUT + " " + via);
            }
            if (awaited.contains(r.id())) {
                awaitPins.put(r.id(), revision);
                classes.add(AWAITS);
            }
            if (details.contains(r.id())) {
                var ref = ref(r, DETAILED_BY);
                ref.put(PINS, pin(revision));
                detailed.add(ref);
                classes.add(DETAILED_BY);
            }
            if (classes.isEmpty()) {
                conservative.add(handle + " fits no class");
            } else {
                mapped.add(handle + " r" + revision + " → " + String.join(", ", classes));
            }
        }

        var refs = new ArrayList<Object>();
        var present = new LinkedHashSet<String>();
        for (var ref : stored) {
            var kept = new LinkedHashMap<String, Object>(ref);
            String id = String.valueOf(ref.get("id"));
            if (AWAITS.equals(ref.get("rel")) && awaitPins.containsKey(id)) {
                var pins = new LinkedHashMap<String, Object>(Entry.map(ref.get(PINS)));
                pins.put(CONTEXT, Map.of("revision", awaitPins.get(id)));
                kept.put(PINS, pins);
            }
            refs.add(kept);
            present.add(ref.get("rel") + " " + id);
        }
        for (var ref : concat(inputs, detailed)) {
            if (present.add(ref.get("rel") + " " + ref.get("id"))) {
                refs.add(ref);
            }
        }
        Map<String, Object> validation = null;
        if (conservative.isEmpty()) {
            validation = Entry.ordered("revision", ((Number) pin.get("revision")).longValue(), "policy", POLICY);
        }
        return new Mapped(refs, validation, mapped, conservative);
    }

    private static Map<String, Object> ref(Resolution r, String rel) {
        return Entry.ordered("id", r.id(), "rel", rel, "handle", r.handle());
    }

    private static Map<String, Object> pin(long revision) {
        return Map.of(CONTEXT, Map.of("revision", revision));
    }

    private static Set<String> ids(Map<String, Resolution> resolved) {
        var ids = new LinkedHashSet<String>();
        resolved.values().stream().filter(r -> r != null && r.isFound() && r.id() != null).forEach(r -> ids.add(r.id()));
        return ids;
    }

    private static List<Map<String, Object>> concat(List<Map<String, Object>> a, List<Map<String, Object>> b) {
        var out = new ArrayList<>(a);
        out.addAll(b);
        return out;
    }
}
