package com.gft.tsbo.agenttools.common.domain.document;

import com.gft.tsbo.agenttools.common.domain.contract.Schema;
import com.gft.tsbo.agenttools.common.domain.contract.SchemaTrees;
import com.gft.tsbo.agenttools.common.domain.contract.SchemaValidation;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * Finding Kinds (Structured Findings): each {@code finding.kind-<name>.schema.json} declares the closed schema of
 * one item of a Finding's {@code items}. Every item also has {@code key}, {@code confidence} and optional
 * {@code evidence} names. {@code x-key: {pattern}} constrains keys; {@code x-items: false} forbids items.
 */
public final class FindingKinds {

    public static final Pattern FILE = Pattern.compile("finding\\.kind-([a-z0-9-]+)\\.schema\\.json");
    private static final List<String> MERGE_RULES = List.of("union", "same", "max", "min", "first");
    private static final List<String> COMMON_FIELDS = List.of("key", "confidence", "evidence");

    /**
     * One kind; {@code item} already includes the common item fields.
     *
     * @param description the kind file's {@code description}, or {@code null}
     * @param itemTree    the closed item schema as a JSON tree, with {@code x-key} and {@code x-merge}, for printing
     */
    public record Kind(String name, String description, Schema item, Map<String, Object> itemTree,
                       boolean itemsAllowed, Pattern keyPattern, String source) {
    }

    private final Map<String, Kind> kinds;

    private FindingKinds(Map<String, Kind> kinds) {
        this.kinds = kinds;
    }

    public static FindingKinds empty() {
        return new FindingKinds(Map.of());
    }

    public Optional<Kind> kind(String name) {
        return Optional.ofNullable(kinds.get(name));
    }

    public Set<String> names() {
        return kinds.keySet();
    }

    /**
     * @param commonItem the item schema of {@code finding.schema.json} (key, confidence, evidence)
     * @param violations receives one message per broken kind file
     */
    @SuppressWarnings("unchecked")
    static FindingKinds build(List<TypeRegistry.SchemaFile> files, Map<String, Object> commonItem,
            List<String> violations) {
        var kinds = new LinkedHashMap<String, Kind>();
        for (var file : files) {
            var matcher = FILE.matcher(file.fileName());
            if (!matcher.matches()) {
                continue;
            }
            String name = matcher.group(1);
            if (kinds.containsKey(name)) {
                violations.add(file.fileName() + ": Finding Kind '" + name + "' is declared twice.");
                continue;
            }
            var tree = file.tree();
            var properties = new LinkedHashMap<String, Object>(map(commonItem.get("properties")));
            map(tree.get("properties")).forEach((field, schema) -> {
                if (COMMON_FIELDS.contains(field)) {
                    violations.add(file.fileName() + ": '" + field + "' is common to every item; do not redeclare it.");
                } else {
                    properties.put(field, schema);
                    var merge = map(schema).get("x-merge");
                    if (merge != null && !MERGE_RULES.contains(String.valueOf(merge))) {
                        violations.add(file.fileName() + ": x-merge of '" + field + "' must be one of " + MERGE_RULES
                                + ".");
                    }
                }
            });
            var required = new LinkedHashSet<String>();
            list(commonItem.get("required")).forEach(r -> required.add(String.valueOf(r)));
            list(tree.get("required")).forEach(r -> required.add(String.valueOf(r)));
            var item = new LinkedHashMap<String, Object>();
            item.put("type", "object");
            item.put("properties", properties);
            item.put("required", List.copyOf(required));
            Pattern keyPattern = null;
            if (map(tree.get("x-key")).get("pattern") instanceof String pattern) {
                try {
                    keyPattern = Pattern.compile(pattern);
                } catch (PatternSyntaxException e) {
                    violations.add(file.fileName() + ": x-key pattern is not a regular expression: " + e.getMessage());
                }
            }
            boolean itemsAllowed = !Boolean.FALSE.equals(tree.get("x-items"));
            String description = tree.get("description") instanceof String d ? d : null;
            var itemTree = new LinkedHashMap<String, Object>();
            itemTree.put("type", "object");
            if (description != null) {
                itemTree.put("description", description);
            }
            itemTree.put("properties", properties);
            itemTree.put("required", List.copyOf(required));
            itemTree.put("additionalProperties", false);
            if (tree.get("x-key") != null) {
                itemTree.put("x-key", tree.get("x-key"));
            }
            kinds.put(name, new Kind(name, description, SchemaTrees.toSchema(item), itemTree, itemsAllowed,
                    keyPattern, file.fileName()));
        }
        return new FindingKinds(kinds);
    }

    /**
     * Every way a Finding's frontmatter breaks its kind.
     *
     * @param expectedKind the kind the Task's output names, or {@code null}
     */
    public List<String> check(Map<String, Object> finding, String expectedKind) {
        var violations = new ArrayList<String>();
        if (!(finding.get("kind") instanceof String name)) {
            violations.add("frontmatter.kind is required.");
            return violations;
        }
        if (expectedKind != null && !expectedKind.equals(name)) {
            violations.add("frontmatter.kind is '" + name + "', but the Task expects '" + expectedKind + "'.");
        }
        var kind = kinds.get(name);
        if (kind == null) {
            violations.add("frontmatter.kind '" + name + "' is not a known Finding Kind " + names() + ".");
            return violations;
        }
        var items = finding.get("items") instanceof List<?> l ? l : List.of();
        if (!kind.itemsAllowed() && !items.isEmpty()) {
            violations.add("A '" + name + "' Finding has no items; put the result in the body.");
            return violations;
        }
        var evidenceNames = new HashSet<String>();
        list(finding.get("evidence")).forEach(e -> {
            if (map(e).get("name") instanceof String n) {
                evidenceNames.add(n);
            }
        });
        var keys = new HashSet<String>();
        for (int i = 0; i < items.size(); i++) {
            String at = "frontmatter.items[" + i + "]";
            var item = items.get(i);
            violations.addAll(SchemaValidation.validate(kind.item(), item, at));
            if (!(item instanceof Map<?, ?> fields)) {
                continue;
            }
            fields.keySet().stream().map(String::valueOf)
                    .filter(field -> !kind.item().properties().containsKey(field))
                    .forEach(field -> violations.add(at + "." + field + " is not a field of Finding Kind '" + name
                            + "'."));
            if (fields.get("key") instanceof String key) {
                if (!keys.add(key)) {
                    violations.add(at + ".key '" + key + "' appears twice in this Finding.");
                }
                if (kind.keyPattern() != null && !kind.keyPattern().matcher(key).matches()) {
                    violations.add(at + ".key '" + key + "' does not match " + kind.keyPattern().pattern() + ".");
                }
            }
            list(fields.get("evidence")).forEach(ref -> {
                if (!evidenceNames.contains(String.valueOf(ref))) {
                    violations.add(at + ".evidence names '" + ref + "', which no top-level evidence entry has.");
                }
            });
        }
        return violations;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> map(Object node) {
        return node instanceof Map<?, ?> m ? (Map<String, Object>) m : Map.of();
    }

    private static List<?> list(Object node) {
        return node instanceof List<?> l ? l : List.of();
    }
}
