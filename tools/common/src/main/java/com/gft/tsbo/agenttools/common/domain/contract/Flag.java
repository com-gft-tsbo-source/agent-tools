package com.gft.tsbo.agenttools.common.domain.contract;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * A CLI flag derived from an operation (OpenAPI to CLI mapping).
 *
 * @param name      the flag without {@code --}; dotted for nested body fields
 * @param parameter the query or header parameter it sets, or {@code null} for a body field
 * @param bodyPath  the property names from the body root, empty for a parameter
 */
public record Flag(String name, Schema schema, boolean required, String description, Parameter parameter,
                   List<String> bodyPath) {

    /** Global flags every executable understands; no operation flag may map to them. */
    public static final Set<String> RESERVED =
            Set.of("help", "version", "workspace", "config", "format", "verbose", "quiet");

    /** The flag that takes the whole request body. */
    public static final String BODY = "body";

    public Flag {
        bodyPath = List.copyOf(bodyPath);
    }

    public boolean isBoolean() {
        return schema.isBoolean();
    }

    public boolean isRepeatable() {
        return schema.isArray() || isMap();
    }

    /** An {@code x-cli-map} object: each occurrence {@code key=value} adds one entry. */
    public boolean isMap() {
        return schema.cliMap() && schema.isObject();
    }

    /**
     * All flags of an operation, in contract order: query and header parameters first, then body
     * fields. Body fields that are objects become dotted flags at any depth, unless marked {@code x-cli-map};
     * arrays of objects get no flag and are set only through {@code --body}. A body field's {@code x-cli-name}
     * replaces its last name segment. The {@code x-cli-rest} parameter takes positionals, not a flag.
     */
    public static List<Flag> of(Operation operation) {
        var flags = new ArrayList<Flag>();
        for (var p : operation.parameters()) {
            if (p.in() != Parameter.Location.PATH && !p.rest()) {
                var name = p.cliName() != null ? p.cliName() : kebab(p.name());
                flags.add(new Flag(name, p.schema(), p.required(), p.description(), p, List.of()));
            }
        }
        if (operation.body() != null && operation.body().isObject()) {
            addBodyFlags(flags, operation.body(), "", List.of(), operation.bodyRequired());
        }
        return flags;
    }

    private static void addBodyFlags(List<Flag> flags, Schema object, String prefix, List<String> path,
                                     boolean parentRequired) {
        for (var property : object.properties().entrySet()) {
            var schema = property.getValue();
            var name = prefix + (schema.cliName() != null ? schema.cliName() : kebab(property.getKey()));
            var childPath = new ArrayList<>(path);
            childPath.add(property.getKey());
            var required = parentRequired && object.required().contains(property.getKey());
            if (schema.isFlagShaped() || (schema.cliMap() && schema.isObject())) {
                flags.add(new Flag(name, schema, required, schema.description(), null, childPath));
            } else if (schema.isObject()) {
                addBodyFlags(flags, schema, name + ".", childPath, required);
            }
        }
    }

    /** {@code pageSize}, {@code page_size}, {@code Page-Size} → {@code page-size}. */
    public static String kebab(String name) {
        var out = new StringBuilder();
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            if (c == '_' || c == ' ') {
                out.append('-');
            } else if (Character.isUpperCase(c)) {
                if (i > 0 && out.charAt(out.length() - 1) != '-' && !Character.isUpperCase(name.charAt(i - 1))) {
                    out.append('-');
                }
                out.append(Character.toLowerCase(c));
            } else {
                out.append(c);
            }
        }
        return out.toString().toLowerCase(Locale.ROOT);
    }
}
