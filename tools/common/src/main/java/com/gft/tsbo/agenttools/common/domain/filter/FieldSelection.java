package com.gft.tsbo.agenttools.common.domain.filter;

import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.filter.FieldKind.Shape;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * The fields {@code --format fields:} shows (Output fields and Print Templates): named as in Filter Expressions,
 * stored fields, dot paths and Virtual Fields, each checked against the types in scope.
 */
public final class FieldSelection {

    private final List<String> names;

    private FieldSelection(List<String> names) {
        this.names = List.copyOf(names);
    }

    /**
     * @throws ToolException usage (exit 2) when the list is empty, or a name is declared by no type in scope or
     *                       holds objects, which are named by dot path
     */
    public static FieldSelection of(List<String> names, List<FilterType> scope) {
        if (names.isEmpty()) {
            throw ToolException.usage("--format fields: needs at least one field, e.g. fields:handle,title.");
        }
        for (var name : names) {
            var kinds = scope.stream().flatMap(t -> t.kind(name).stream()).toList();
            if (kinds.isEmpty()) {
                throw ToolException.usage("--format fields: no type among " + scope.stream().map(FilterType::name)
                        .collect(Collectors.joining(", ")) + " has the field '" + name + "'.");
            }
            if (scope.stream().allMatch(t -> t.kind(name).isEmpty() || holdsObjects(t, name))) {
                throw ToolException.usage("--format fields: '" + name + "' holds objects; name a field in it by dot "
                        + "path, e.g. " + name + ".<field>.");
            }
        }
        return new FieldSelection(names);
    }

    /** An object, a list of objects, or a free-form object such as {@code vars}. */
    private static boolean holdsObjects(FilterType type, String name) {
        if (type.virtuals().containsKey(name)) {
            return false;
        }
        if (type.kind(name).orElseThrow().shape() == Shape.STRUCTURE) {
            return true;
        }
        var schema = FieldPath.schema(type.schema(), name);
        while (schema.isPresent() && schema.get().isArray() && schema.get().items() != null) {
            schema = schema.map(s -> s.items());
        }
        return schema.isPresent() && schema.get().isObject();
    }

    public List<String> names() {
        return names;
    }

    /** Per name, the object's values (a list, lists flattened), or {@code null} when it has none. */
    public List<Object> row(FieldData item) {
        var row = new ArrayList<Object>();
        for (var name : names) {
            var values = item.values(name);
            row.add(values.isEmpty() ? null : values);
        }
        return row;
    }
}
