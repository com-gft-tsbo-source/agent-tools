package com.gft.tsbo.agenttools.common.domain.document;

import com.gft.tsbo.agenttools.common.domain.contract.SchemaTrees;
import com.gft.tsbo.agenttools.common.domain.contract.SchemaValidation;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * The Document Types of a Workspace, built from schema files (Extensible frontmatter and references):
 * <ul>
 *   <li>{@code document.schema.json}: the fields every Document has (built-in only);</li>
 *   <li>{@code defs.schema.json}: shared {@code $defs}, e.g. {@code confidence} (built-in only);</li>
 *   <li>{@code <type>.schema.json}: a type, with its Handle prefix in {@code x-prefix};</li>
 *   <li>{@code <type>.ext-<name>.schema.json}: a Type Extension adding optional fields and {@code x-rels};</li>
 *   <li>{@code finding.kind-<name>.schema.json}: a Finding Kind ({@link FindingKinds}).</li>
 * </ul>
 * Workspaces may add types and extensions, never alter built-ins. Any conflict is a load error.
 */
public final class TypeRegistry {

    /** One parsed schema file. {@code builtIn} files come from {@code dist/types/}. */
    public record SchemaFile(String fileName, boolean builtIn, Map<String, Object> tree) {
    }

    public static final String COMMON_FILE = "document.schema.json";
    /** The owner of a Workspace type: the only Executable that stores Workspace types. */
    public static final String WORKSPACE_OWNER = "at-doc";
    public static final String DEFS_FILE = "defs.schema.json";
    /** The type key saying that a Document has at most one ref per {@code (rel, id)}. */
    public static final String UNIQUE_REFS = "x-unique-refs";
    private static final Pattern TYPE_FILE = Pattern.compile("([a-z][a-z0-9-]*)\\.schema\\.json");
    private static final Pattern EXT_FILE = Pattern.compile("([a-z][a-z0-9-]*)\\.ext-([a-z0-9-]+)\\.schema\\.json");
    private static final Pattern KIND_FILE = Pattern.compile("([a-z][a-z0-9-]*)\\.kind-([a-z0-9-]+)\\.schema\\.json");

    private final Map<String, DocumentType> types;
    private final Map<String, DocumentType> byPrefix = new HashMap<>();
    private final FindingKinds findingKinds;
    private final Set<String> commonFields;

    private TypeRegistry(Map<String, DocumentType> types, FindingKinds findingKinds, Set<String> commonFields) {
        this.types = types;
        this.findingKinds = findingKinds;
        this.commonFields = Set.copyOf(commonFields);
        types.values().forEach(t -> byPrefix.put(t.prefix(), t));
    }

    public Optional<DocumentType> type(String name) {
        return Optional.ofNullable(types.get(name));
    }

    public Optional<DocumentType> byPrefix(String prefix) {
        return Optional.ofNullable(byPrefix.get(prefix));
    }

    /** The type prefix of a Document ID or Handle; empty for text that is neither. */
    public static Optional<String> prefixOf(String idOrHandle) {
        return DocumentId.parse(idOrHandle).map(DocumentId::prefix)
                .or(() -> Handle.parse(idOrHandle).map(Handle::prefix));
    }

    /** The type a Document ID or Handle names by its prefix. */
    public Optional<DocumentType> typeOf(String idOrHandle) {
        return prefixOf(idOrHandle).flatMap(this::byPrefix);
    }

    public Collection<DocumentType> types() {
        return types.values();
    }

    /** The Executable owning the type ({@code x-owner}): the one whose store keeps it and answers for its refs. */
    public Optional<String> owner(String type) {
        return type(type).map(DocumentType::owner);
    }

    /** The types the executable owns, in load order. */
    public List<DocumentType> ownedBy(String executable) {
        return types.values().stream().filter(t -> t.owner().equals(executable)).toList();
    }

    /**
     * @param installed the executables of the installed Tools; a type owned by any other is refused
     * @throws TypeLoadException listing every conflict found
     */
    public static TypeRegistry build(List<SchemaFile> files, Set<String> installed) {
        var violations = new ArrayList<String>();
        Map<String, Object> defs = Map.of();
        Map<String, Object> common = null;
        var typeFiles = new LinkedHashMap<String, SchemaFile>();
        var extFiles = new ArrayList<SchemaFile>();
        var kindFiles = new ArrayList<SchemaFile>();
        for (var file : files) {
            String name = file.fileName();
            if (name.equals(DEFS_FILE) || name.equals(COMMON_FILE)) {
                if (!file.builtIn()) {
                    violations.add(name + ": a Workspace may not replace " + name + ".");
                } else if (name.equals(DEFS_FILE)) {
                    defs = map(file.tree().get("$defs"));
                } else {
                    common = file.tree();
                }
            } else if (KIND_FILE.matcher(name).matches()) {
                if (FindingKinds.FILE.matcher(name).matches()) {
                    kindFiles.add(file);
                } else {
                    violations.add(name + ": only the type 'finding' has kinds.");
                }
            } else if (EXT_FILE.matcher(name).matches()) {
                extFiles.add(file);
            } else if (TYPE_FILE.matcher(name).matches()) {
                var existing = typeFiles.get(name);
                if (existing != null) {
                    violations.add(name + ": " + (existing.builtIn() && !file.builtIn()
                            ? "a Workspace may not alter a built-in type; extend it with a Type Extension instead."
                            : "defined twice."));
                    continue;
                }
                typeFiles.put(name, file);
            } else {
                violations.add(name + ": not a schema file name (<type>.schema.json or "
                        + "<type>.ext-<name>.schema.json).");
            }
        }
        if (common == null) {
            violations.add(COMMON_FILE + ": missing from the built-in types.");
            throw new TypeLoadException(violations);
        }
        var commonTree = resolve(common, defs, COMMON_FILE, violations);
        var builders = new LinkedHashMap<String, Builder>();
        var prefixes = new HashMap<String, String>();
        for (var file : typeFiles.values()) {
            var matcher = TYPE_FILE.matcher(file.fileName());
            matcher.matches();
            var tree = resolve(file.tree(), defs, file.fileName(), violations);
            var builder = new Builder(matcher.group(1), commonTree, tree, file.fileName(), file.builtIn(),
                    violations);
            if (builder.owner != null && !installed.contains(builder.owner)) {
                violations.add(file.fileName() + ": x-owner '" + builder.owner + "' is not installed; no Tool "
                        + "declares that executable.");
            }
            if (builder.prefix != null) {
                var other = prefixes.putIfAbsent(builder.prefix, builder.name);
                if (other != null) {
                    violations.add(file.fileName() + ": x-prefix '" + builder.prefix + "' is already used by type '"
                            + other + "'.");
                }
            }
            builders.put(builder.name, builder);
        }
        var extensionFields = new HashMap<String, String>();
        for (var file : extFiles) {
            var matcher = EXT_FILE.matcher(file.fileName());
            matcher.matches();
            var builder = builders.get(matcher.group(1));
            if (builder == null) {
                violations.add(file.fileName() + ": extends the unknown type '" + matcher.group(1) + "'.");
                continue;
            }
            builder.extend(resolve(file.tree(), defs, file.fileName(), violations), file.fileName(),
                    extensionFields);
        }
        builders.values().forEach(b -> b.checkTargets(builders.keySet(), installed));
        builders.values().forEach(Builder::checkRequiredFrom);
        var finding = builders.get("finding");
        var commonItem = finding == null ? Map.<String, Object>of()
                : map(map(finding.properties.get("items")).get("items"));
        var resolvedKinds = new ArrayList<SchemaFile>();
        for (var file : kindFiles) {
            if (finding == null) {
                violations.add(file.fileName() + ": declares a Finding Kind, but there is no type 'finding'.");
                continue;
            }
            resolvedKinds.add(new SchemaFile(file.fileName(), file.builtIn(),
                    resolve(file.tree(), defs, file.fileName(), violations)));
        }
        var findingKinds = FindingKinds.build(resolvedKinds, commonItem, violations);
        if (!violations.isEmpty()) {
            throw new TypeLoadException(violations);
        }
        var types = new LinkedHashMap<String, DocumentType>();
        builders.forEach((name, b) -> types.put(name, b.build()));
        return new TypeRegistry(types, findingKinds, map(commonTree.get("properties")).keySet());
    }

    /** A field every Document has ({@code document.schema.json}), as opposed to one of a type's own. */
    public boolean isCommonField(String field) {
        return commonFields.contains(field);
    }

    public FindingKinds findingKinds() {
        return findingKinds;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> resolve(Map<String, Object> tree, Map<String, Object> defs, String file,
            List<String> violations) {
        var withDefs = new LinkedHashMap<>(tree);
        var allDefs = new LinkedHashMap<>(defs);
        allDefs.putAll(map(tree.get("$defs")));
        withDefs.put("$defs", allDefs);
        var refViolations = new ArrayList<String>();
        var resolved = (Map<String, Object>) SchemaTrees.resolveRefs(withDefs, refViolations);
        refViolations.forEach(v -> violations.add(file + ": " + v));
        resolved.remove("$defs");
        return resolved;
    }

    /** Collects one type's effective schema tree. */
    private static final class Builder {
        final String name;
        final String prefix;
        final String owner;
        final String description;
        final Map<String, Object> properties = new LinkedHashMap<>();
        final Set<String> required = new LinkedHashSet<>();
        /** The type file's {@code if} and {@code then}, and its {@code anyOf}: rules across its fields. */
        final Map<String, Object> condition = new LinkedHashMap<>();
        final Map<String, RelDefinition> rels = new LinkedHashMap<>();
        final boolean uniqueRefs;
        final List<String> sources = new ArrayList<>();
        final Set<String> ownFields;
        final List<String> violations;

        Builder(String name, Map<String, Object> common, Map<String, Object> tree, String file, boolean builtIn,
                List<String> violations) {
            this.name = name;
            this.violations = violations;
            this.description = tree.get("description") instanceof String d ? d : null;
            sources.add(COMMON_FILE);
            sources.add(file);
            properties.putAll(map(common.get("properties")));
            list(common.get("required")).forEach(r -> required.add(String.valueOf(r)));
            properties.putAll(map(tree.get("properties")));
            list(tree.get("required")).forEach(r -> required.add(String.valueOf(r)));
            if (tree.get("if") instanceof Map<?, ?> && tree.get("then") instanceof Map<?, ?>) {
                condition.put("if", tree.get("if"));
                condition.put("then", tree.get("then"));
            }
            if (tree.get("anyOf") instanceof List<?>) {
                condition.put("anyOf", tree.get("anyOf"));
            }
            ownFields = Set.copyOf(properties.keySet());
            Object rawUnique = tree.get(UNIQUE_REFS);
            if (rawUnique != null && !(rawUnique instanceof Boolean)) {
                violations.add(file + ": " + UNIQUE_REFS + " must be true or false, not '" + rawUnique + "'.");
            }
            uniqueRefs = Boolean.TRUE.equals(rawUnique);
            Object rawPrefix = tree.get("x-prefix");
            if (rawPrefix instanceof String p && Handle.isPrefix(p)) {
                prefix = p;
            } else {
                prefix = null;
                violations.add(file + ": x-prefix must be an upper-case Handle prefix such as 'SPEC', not '"
                        + rawPrefix + "'.");
            }
            Object rawOwner = tree.get("x-owner");
            if (rawOwner == null && !builtIn) {
                owner = WORKSPACE_OWNER;
            } else if (!(rawOwner instanceof String o) || !o.startsWith("at-")) {
                owner = null;
                violations.add(file + ": x-owner must name the executable that owns the type, such as 'at-doc', "
                        + "not '" + rawOwner + "'.");
            } else if (!builtIn && !o.equals(WORKSPACE_OWNER)) {
                owner = null;
                violations.add(file + ": x-owner '" + o + "': only " + WORKSPACE_OWNER + " stores Workspace types; "
                        + "drop x-owner or name " + WORKSPACE_OWNER + ".");
            } else {
                owner = o;
            }
            addRels(tree, file);
        }

        void extend(Map<String, Object> tree, String file, Map<String, String> extensionFields) {
            sources.add(file);
            if (!list(tree.get("required")).isEmpty()) {
                violations.add(file + ": a Type Extension may only add optional fields; drop 'required'.");
            }
            if (tree.containsKey("x-prefix")) {
                violations.add(file + ": a Type Extension may not set x-prefix.");
            }
            if (tree.containsKey("x-owner")) {
                violations.add(file + ": a Type Extension may not set x-owner; it takes the owner of '" + name
                        + "'.");
            }
            if (tree.containsKey(UNIQUE_REFS)) {
                violations.add(file + ": a Type Extension may not set " + UNIQUE_REFS + ".");
            }
            map(tree.get("properties")).forEach((field, schema) -> {
                if (ownFields.contains(field)) {
                    violations.add(file + ": field '" + field + "' belongs to type '" + name
                            + "'; a Type Extension may not redefine it.");
                    return;
                }
                var other = extensionFields.putIfAbsent(name + "." + field, file);
                if (other != null) {
                    violations.add(file + ": field '" + field + "' is also declared by " + other + ".");
                    return;
                }
                properties.put(field, schema);
            });
            addRels(tree, file);
        }

        private void addRels(Map<String, Object> tree, String file) {
            map(tree.get("x-rels")).forEach((rel, raw) -> {
                var definition = map(raw);
                if (RelDefinition.BUILT_IN.contains(rel) || rels.containsKey(rel)) {
                    violations.add(file + ": rel '" + rel + "' is already declared for type '" + name + "'.");
                    return;
                }
                var targets = list(definition.get("targets")).stream().map(String::valueOf).toList();
                var owners = list(definition.get("owners")).stream().map(String::valueOf).toList();
                rels.put(rel, new RelDefinition(rel, definition.get("description") instanceof String d ? d : null,
                        targets, owners, flag(definition, "tool-owned", rel, file),
                        flag(definition, "via", rel, file)));
            });
        }

        private boolean flag(Map<String, Object> definition, String key, String rel, String file) {
            var value = definition.get(key);
            if (value != null && !(value instanceof Boolean)) {
                violations.add(file + ": rel '" + rel + "': " + key + " must be true or false, not '" + value
                        + "'.");
            }
            return Boolean.TRUE.equals(value);
        }

        void checkTargets(Set<String> typeNames, Set<String> installed) {
            rels.values().forEach(rel -> rel.targets().stream().filter(t -> !typeNames.contains(t))
                    .forEach(t -> violations.add("type '" + name + "': rel '" + rel.name()
                            + "' targets the unknown type '" + t + "'.")));
            rels.values().forEach(rel -> rel.owners().stream().filter(o -> !installed.contains(o))
                    .forEach(o -> violations.add("type '" + name + "': rel '" + rel.name()
                            + "' names the owner '" + o + "', which is not installed.")));
        }

        /** Every {@code x-required-from} names a value of the type's {@code status} enum. */
        void checkRequiredFrom() {
            var statuses = list(map(properties.get("status")).get("enum")).stream().map(String::valueOf).toList();
            properties.forEach((field, raw) -> {
                if (!(map(raw).get("x-required-from") instanceof Object from)) {
                    return;
                }
                if (statuses.isEmpty()) {
                    violations.add(sources.get(1) + ": field '" + field + "' has x-required-from '" + from
                            + "', but the type has no status enum.");
                } else if (!statuses.contains(String.valueOf(from))) {
                    violations.add(sources.get(1) + ": field '" + field + "' has x-required-from '" + from
                            + "', which is not one of the statuses " + statuses + ".");
                }
            });
        }

        DocumentType build() {
            var tree = new LinkedHashMap<String, Object>();
            tree.put("type", "object");
            if (description != null) {
                tree.put("description", description);
            }
            tree.put("properties", properties);
            tree.put("required", List.copyOf(required));
            tree.putAll(condition);
            tree.put("additionalProperties", false);
            if (!rels.isEmpty()) {
                var relTree = new LinkedHashMap<String, Object>();
                rels.forEach((n, r) -> {
                    var definition = new LinkedHashMap<String, Object>();
                    definition.put("description", String.valueOf(r.description()));
                    if (!r.targets().isEmpty()) {
                        definition.put("targets", r.targets());
                    }
                    if (!r.owners().isEmpty()) {
                        definition.put("owners", r.owners());
                    }
                    if (r.toolOwned()) {
                        definition.put("tool-owned", true);
                    }
                    if (r.via()) {
                        definition.put("via", true);
                    }
                    relTree.put(n, definition);
                });
                tree.put("x-rels", relTree);
            }
            if (uniqueRefs) {
                tree.put(UNIQUE_REFS, true);
            }
            // check names undeclared fields with the schemas consulted, so the checked schema stays open
            var open = new LinkedHashMap<>(tree);
            open.remove("additionalProperties");
            return new DocumentType(name, prefix, owner, description, SchemaTrees.toSchema(open), rels, sources, tree);
        }
    }

    // --- checking frontmatter

    /** Every way the frontmatter breaks its type's effective schema, as one message each. */
    public List<String> check(Map<String, Object> frontmatter) {
        var violations = new ArrayList<String>();
        if (!(frontmatter.get("type") instanceof String typeName)) {
            violations.add("frontmatter.type is required.");
            return violations;
        }
        var type = types.get(typeName);
        if (type == null) {
            violations.add("frontmatter.type '" + typeName + "' is not a known Document Type.");
            return violations;
        }
        violations.addAll(SchemaValidation.validate(type.schema(), frontmatter, "frontmatter"));
        for (var field : frontmatter.keySet()) {
            if (!type.declares(field)) {
                violations.add("frontmatter." + field + " is not a field of type '" + typeName
                        + "' (schemas consulted: " + String.join(", ", type.sources()) + ").");
            }
        }
        var names = new HashSet<String>();
        var keys = new HashMap<String, Integer>();
        var refs = list(frontmatter.get("refs"));
        for (int i = 0; i < refs.size(); i++) {
            var ref = map(refs.get(i));
            String at = "frontmatter.refs[" + i + "]";
            checkName(ref.get("name"), at, names, violations);
            if (ref.get("rel") instanceof String rel) {
                checkRel(type, rel, ref.get("id"), at, violations);
                if (ref.containsKey("via") && !(type.rels().get(rel) instanceof RelDefinition d && d.via())) {
                    violations.add(at + ".via is allowed only on a ref whose rel declares via, not on '" + rel
                            + "'.");
                }
                if (type.uniqueRefs() && Pins.split(ref).get("id") instanceof String id) {
                    var first = keys.putIfAbsent(rel + " " + id, i);
                    if (first != null) {
                        violations.add(at + " repeats the ref " + rel + "=" + id + " of refs[" + first
                                + "]; a " + type.name() + " has at most one ref per rel and target.");
                    }
                }
            }
        }
        var evidence = list(frontmatter.get("evidence"));
        for (int i = 0; i < evidence.size(); i++) {
            checkName(map(evidence.get(i)).get("name"), "frontmatter.evidence[" + i + "]", names, violations);
        }
        return violations;
    }

    private static void checkName(Object name, String at, Set<String> names, List<String> violations) {
        if (name instanceof String n && !names.add(n)) {
            violations.add(at + ".name '" + n + "' is already used by another reference or evidence entry.");
        }
    }

    private void checkRel(DocumentType type, String rel, Object id, String at, List<String> violations) {
        if (!type.allowsRel(rel)) {
            violations.add(at + ".rel '" + rel + "' is neither built in nor declared for type '" + type.name()
                    + "'.");
            return;
        }
        var definition = type.rels().get(rel);
        if (definition == null || !(id instanceof String text)) {
            return;
        }
        var target = typeOf(text).orElse(null);
        if (target == null) {
            return;
        }
        if (!definition.targets().isEmpty() && !definition.targets().contains(target.name())) {
            violations.add(at + ": rel '" + rel + "' may only point to " + definition.targets() + ", not to '"
                    + target.name() + "'.");
        }
        if (!definition.owners().isEmpty() && !definition.owners().contains(target.owner())) {
            violations.add(at + ": rel '" + rel + "' may only point to a type of " + definition.owners()
                    + ", not to '" + target.name() + "' (" + target.owner() + ").");
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> map(Object node) {
        return node instanceof Map<?, ?> m ? (Map<String, Object>) m : Map.of();
    }

    private static List<?> list(Object node) {
        return node instanceof List<?> l ? l : List.of();
    }
}
