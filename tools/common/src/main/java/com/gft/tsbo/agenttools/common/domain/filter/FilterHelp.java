package com.gft.tsbo.agenttools.common.domain.filter;

import com.gft.tsbo.agenttools.common.domain.contract.Schema;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** The {@code --help} lines of a {@code --filter}: syntax, operators, Virtual Fields and each type's fields. */
public final class FilterHelp {

    private FilterHelp() {
    }

    public static List<String> lines(List<FilterType> scope) {
        var lines = new ArrayList<String>();
        lines.add("Tests: field op value, or exists(field); combined with not, and, or and ( ); side by side means and.");
        lines.add("Operators: = != ~ (glob: * ** ? {a,b}) < <= > >= (numbers, timestamps, enums in schema order).");
        lines.add("Values: bare [A-Za-z0-9._:/*?-]+ or quoted; timestamps 2026-11-01 or ISO-8601; ages 30m, 2h, 1d, 2w"
                + " (mtime < 1d: changed less than a day ago).");
        lines.add("Dot paths reach into objects and lists (refs.rel); on a list any element matches; an absent field"
                + " matches only !=.");
        var virtuals = new LinkedHashMap<String, List<String>>();
        var virtualKinds = new LinkedHashMap<String, FieldKind>();
        for (var type : scope) {
            type.virtuals().forEach((name, kind) -> {
                virtuals.computeIfAbsent(name, n -> new ArrayList<>()).add(type.name());
                virtualKinds.putIfAbsent(name, kind);
            });
        }
        if (!virtuals.isEmpty()) {
            lines.add("Virtual Fields: " + virtuals.entrySet().stream().map(e -> e.getKey() + " ("
                    + virtualKinds.get(e.getKey()).describe() + alias(e.getKey())
                    + (e.getValue().size() == scope.size() ? "" : "; " + String.join(", ", e.getValue())) + ")")
                    .collect(Collectors.joining(", ")) + ".");
        }
        var fields = new LinkedHashMap<String, Map<String, String>>();
        for (var type : scope) {
            var own = new LinkedHashMap<String, String>();
            walk(type.schema(), "", own);
            fields.put(type.name(), own);
        }
        var shared = new LinkedHashMap<String, String>();
        if (scope.size() > 1) {
            fields.values().iterator().next().forEach((name, kind) -> {
                if (fields.values().stream().allMatch(f -> kind.equals(f.get(name)))) {
                    shared.put(name, kind);
                }
            });
            if (!shared.isEmpty()) {
                lines.add("Fields of every type: " + join(shared) + ".");
            }
        }
        fields.forEach((type, own) -> {
            var rest = new LinkedHashMap<>(own);
            shared.keySet().forEach(rest::remove);
            if (!rest.isEmpty()) {
                lines.add(type + ": " + join(rest) + ".");
            }
        });
        return lines;
    }

    private static String alias(String virtual) {
        return switch (virtual) {
            case FieldData.MTIME -> ", = updated";
            case FieldData.CTIME -> ", = created";
            case FieldData.FTIME -> ", file";
            default -> "";
        };
    }

    /** Every scalar path below {@code schema} with its kind; a free-form object as {@code name.*}. */
    private static void walk(Schema schema, String prefix, Map<String, String> out) {
        for (var e : schema.properties().entrySet()) {
            var name = prefix + e.getKey();
            var s = e.getValue();
            while (s.isArray() && s.items() != null && !s.items().properties().isEmpty()) {
                s = s.items();
            }
            var kind = FieldKind.of(s);
            if (kind.shape() == FieldKind.Shape.STRUCTURE) {
                walk(s, name + ".", out);
            } else if ("object".equals(s.type()) && s.properties().isEmpty()) {
                out.put(name + ".*", "text");
            } else {
                out.put(name, kind.describe() + (e.getValue().isArray() ? " list" : ""));
            }
        }
    }

    private static String join(Map<String, String> fields) {
        return fields.entrySet().stream().map(e -> e.getKey() + " (" + e.getValue() + ")")
                .collect(Collectors.joining(", "));
    }
}
