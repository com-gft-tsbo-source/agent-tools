package com.gft.tsbo.agenttools.common.domain.template;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The standard function library: Go's builtins (without {@code call}, as templates hold no function values) plus
 * string and collection helpers. Helpers take the subject last, so they read well in pipelines:
 * {@code {{ .name | hasPrefix "at-" }}}, {@code {{ .files | join ", " }}}.
 */
public final class Functions {

    /** {@code and} and {@code or} short-circuit; the executor recognises them by identity. */
    static final TemplateFunction AND = TemplateFunction.variadic(1, args -> {
        throw new IllegalStateException("evaluated by the executor");
    });
    static final TemplateFunction OR = TemplateFunction.variadic(1, args -> {
        throw new IllegalStateException("evaluated by the executor");
    });

    private Functions() {
    }

    public static Map<String, TemplateFunction> standard() {
        var f = new LinkedHashMap<String, TemplateFunction>();
        // Go builtins
        f.put("and", AND);
        f.put("or", OR);
        f.put("not", TemplateFunction.fixed(1, a -> !Values.truth(a.get(0))));
        f.put("len", TemplateFunction.fixed(1, a -> length(a.get(0))));
        f.put("index", TemplateFunction.variadic(1, a -> index(a.get(0), a.subList(1, a.size()))));
        f.put("slice", TemplateFunction.variadic(1, a -> slice(a.get(0), a.subList(1, a.size()))));
        f.put("print", TemplateFunction.variadic(0, GoFormat::sprint));
        f.put("println", TemplateFunction.variadic(0, GoFormat::sprintln));
        f.put("printf", TemplateFunction.variadic(1,
                a -> GoFormat.sprintf(string(a.get(0)), a.subList(1, a.size()))));
        f.put("html", TemplateFunction.variadic(0, a -> html(evalArgs(a))));
        f.put("js", TemplateFunction.variadic(0, a -> js(evalArgs(a))));
        f.put("urlquery", TemplateFunction.variadic(0, a -> urlquery(evalArgs(a))));
        f.put("eq", TemplateFunction.variadic(1, a -> eq(a.get(0), a.subList(1, a.size()))));
        f.put("ne", TemplateFunction.fixed(2, a -> !eq(a.get(0), List.of(a.get(1)))));
        f.put("lt", TemplateFunction.fixed(2, a -> lt(a.get(0), a.get(1))));
        f.put("le", TemplateFunction.fixed(2, a -> lt(a.get(0), a.get(1)) || eq(a.get(0), List.of(a.get(1)))));
        f.put("gt", TemplateFunction.fixed(2,
                a -> !(lt(a.get(0), a.get(1)) || eq(a.get(0), List.of(a.get(1))))));
        f.put("ge", TemplateFunction.fixed(2, a -> !lt(a.get(0), a.get(1))));
        // helpers
        f.put("hasPrefix", TemplateFunction.fixed(2, a -> string(a.get(1)).startsWith(string(a.get(0)))));
        f.put("hasSuffix", TemplateFunction.fixed(2, a -> string(a.get(1)).endsWith(string(a.get(0)))));
        f.put("contains", TemplateFunction.fixed(2, a -> string(a.get(1)).contains(string(a.get(0)))));
        f.put("has", TemplateFunction.fixed(2, a -> has(a.get(0), a.get(1))));
        f.put("lower", TemplateFunction.fixed(1, a -> string(a.get(0)).toLowerCase(Locale.ROOT)));
        f.put("upper", TemplateFunction.fixed(1, a -> string(a.get(0)).toUpperCase(Locale.ROOT)));
        f.put("trim", TemplateFunction.fixed(1, a -> string(a.get(0)).strip()));
        f.put("trimPrefix", TemplateFunction.fixed(2, a -> {
            String prefix = string(a.get(0));
            String s = string(a.get(1));
            return s.startsWith(prefix) ? s.substring(prefix.length()) : s;
        }));
        f.put("trimSuffix", TemplateFunction.fixed(2, a -> {
            String suffix = string(a.get(0));
            String s = string(a.get(1));
            return s.endsWith(suffix) ? s.substring(0, s.length() - suffix.length()) : s;
        }));
        f.put("replace", TemplateFunction.fixed(3,
                a -> string(a.get(2)).replace(string(a.get(0)), string(a.get(1)))));
        f.put("join", TemplateFunction.fixed(2, a -> join(string(a.get(0)), a.get(1))));
        f.put("split", TemplateFunction.fixed(2, a -> split(string(a.get(0)), string(a.get(1)))));
        f.put("default", new TemplateFunction(1, 2,
                a -> a.size() == 2 && Values.truth(a.get(1)) ? a.get(1) : a.get(0)));
        f.put("list", TemplateFunction.variadic(0, ArrayList::new));
        f.put("dict", TemplateFunction.variadic(0, Functions::dict));
        return f;
    }

    static String string(Object value) {
        if (value instanceof String s) {
            return s;
        }
        throw new IllegalArgumentException("wrong type for value; expected string; got " + Values.typeName(value));
    }

    private static long integer(Object value) {
        if (value instanceof Long l) {
            return l;
        }
        if (value == null) {
            throw new IllegalArgumentException("cannot index slice/array with nil");
        }
        throw new IllegalArgumentException("cannot index slice/array with type " + Values.typeName(value));
    }

    // --- Go builtins

    private static long length(Object item) {
        return switch (item) {
            case null -> throw new IllegalArgumentException("len of nil pointer");
            case String s -> s.getBytes(StandardCharsets.UTF_8).length;
            case List<?> l -> l.size();
            case Map<?, ?> m -> m.size();
            default -> throw new IllegalArgumentException("len of type " + Values.typeName(item));
        };
    }

    private static Object index(Object item, List<Object> indexes) {
        if (item == null) {
            throw new IllegalArgumentException("index of untyped nil");
        }
        Object current = item;
        for (Object index : indexes) {
            current = Values.normalize(current);
            switch (current) {
                case null -> throw new IllegalArgumentException("index of nil pointer");
                case List<?> list -> current = list.get(checkedIndex(index, list.size()));
                case String s -> {
                    byte[] bytes = s.getBytes(StandardCharsets.UTF_8);
                    current = (long) (bytes[checkedIndex(index, bytes.length)] & 0xff);
                }
                case Map<?, ?> map -> {
                    if (!(index instanceof String key)) {
                        throw new IllegalArgumentException(
                                "value has type " + Values.typeName(index) + "; should be string");
                    }
                    current = map.get(key);
                }
                default -> throw new IllegalArgumentException(
                        "can't index item of type " + Values.typeName(current));
            }
        }
        return current;
    }

    private static int checkedIndex(Object index, int length) {
        long x = integer(index);
        if (x < 0 || x >= length) {
            throw new IllegalArgumentException("index out of range: " + x);
        }
        return (int) x;
    }

    private static Object slice(Object item, List<Object> indexes) {
        if (item == null) {
            throw new IllegalArgumentException("slice of untyped nil");
        }
        if (indexes.size() > 3) {
            throw new IllegalArgumentException("too many slice indexes: " + indexes.size());
        }
        int length;
        byte[] bytes = null;
        switch (item) {
            case String s -> {
                if (indexes.size() == 3) {
                    throw new IllegalArgumentException("cannot 3-index slice a string");
                }
                bytes = s.getBytes(StandardCharsets.UTF_8);
                length = bytes.length;
            }
            case List<?> l -> length = l.size();
            default -> throw new IllegalArgumentException("can't slice item of type " + Values.typeName(item));
        }
        int[] idx = {0, length, length};
        for (int i = 0; i < indexes.size(); i++) {
            long x = integer(indexes.get(i));
            if (x < 0 || x > length) {
                throw new IllegalArgumentException("index out of range: " + x);
            }
            idx[i] = (int) x;
        }
        if (idx[0] > idx[1]) {
            throw new IllegalArgumentException("invalid slice index: " + idx[0] + " > " + idx[1]);
        }
        if (indexes.size() == 3 && idx[1] > idx[2]) {
            throw new IllegalArgumentException("invalid slice index: " + idx[1] + " > " + idx[2]);
        }
        if (bytes != null) {
            return new String(Arrays.copyOfRange(bytes, idx[0], idx[1]), StandardCharsets.UTF_8);
        }
        return new ArrayList<>(((List<?>) item).subList(idx[0], idx[1]));
    }

    private static String evalArgs(List<Object> args) {
        if (args.size() == 1 && args.get(0) instanceof String s) {
            return s;
        }
        return GoFormat.sprint(args);
    }

    private static String html(String s) {
        var sb = new StringBuilder();
        s.codePoints().forEach(c -> {
            switch (c) {
                case '"' -> sb.append("&#34;");
                case '\'' -> sb.append("&#39;");
                case '&' -> sb.append("&amp;");
                case '<' -> sb.append("&lt;");
                case '>' -> sb.append("&gt;");
                case 0 -> sb.append('\uFFFD');
                default -> sb.appendCodePoint(c);
            }
        });
        return sb.toString();
    }

    private static String js(String s) {
        var sb = new StringBuilder();
        s.codePoints().forEach(c -> {
            switch (c) {
                case '\\' -> sb.append("\\\\");
                case '\'' -> sb.append("\\'");
                case '"' -> sb.append("\\\"");
                case '<' -> sb.append("\\u003C");
                case '>' -> sb.append("\\u003E");
                case '&' -> sb.append("\\u0026");
                case '=' -> sb.append("\\u003D");
                default -> {
                    if (c < ' ' || (c >= 0x80 && !Quoting.isPrint(c))) {
                        sb.append(String.format("\\u%04X", c));
                    } else {
                        sb.appendCodePoint(c);
                    }
                }
            }
        });
        return sb.toString();
    }

    private static String urlquery(String s) {
        var sb = new StringBuilder();
        for (byte b : s.getBytes(StandardCharsets.UTF_8)) {
            int c = b & 0xff;
            if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9')
                    || c == '-' || c == '_' || c == '.' || c == '~') {
                sb.append((char) c);
            } else if (c == ' ') {
                sb.append('+');
            } else {
                sb.append('%').append(String.format("%02X", c));
            }
        }
        return sb.toString();
    }

    private enum Kind { BOOL, INT, FLOAT, STRING, OTHER }

    private static Kind kind(Object value) {
        return switch (value) {
            case Boolean b -> Kind.BOOL;
            case Long l -> Kind.INT;
            case Double d -> Kind.FLOAT;
            case String s -> Kind.STRING;
            case null, default -> Kind.OTHER;
        };
    }

    static boolean eq(Object first, List<Object> others) {
        if (others.isEmpty()) {
            throw new IllegalArgumentException("missing argument for comparison");
        }
        Kind k1 = kind(first);
        for (Object other : others) {
            Kind k2 = kind(other);
            boolean truth;
            if (k1 != k2) {
                if (first != null && other != null) {
                    throw new IllegalArgumentException("incompatible types for comparison");
                }
                truth = false;
            } else if (k1 == Kind.OTHER) {
                if (first != null && other != null) {
                    Object culprit = Values.isComparable(first) ? other : first;
                    throw new IllegalArgumentException("non-comparable type " + GoFormat.value(culprit) + ": "
                            + Values.typeName(culprit));
                }
                truth = first == null && other == null;
            } else {
                truth = first.equals(other);
            }
            if (truth) {
                return true;
            }
        }
        return false;
    }

    static boolean lt(Object a, Object b) {
        Kind k1 = kind(a);
        Kind k2 = kind(b);
        if (k1 == Kind.OTHER || k2 == Kind.OTHER) {
            throw new IllegalArgumentException("invalid type for comparison");
        }
        if (k1 != k2) {
            throw new IllegalArgumentException("incompatible types for comparison");
        }
        return switch (k1) {
            case INT -> (Long) a < (Long) b;
            case FLOAT -> (Double) a < (Double) b;
            case STRING -> ((String) a).compareTo((String) b) < 0;
            default -> throw new IllegalArgumentException("invalid type for comparison");
        };
    }

    // --- helpers

    private static String join(String separator, Object list) {
        if (!(list instanceof List<?> items)) {
            throw new IllegalArgumentException("wrong type for value; expected list; got " + Values.typeName(list));
        }
        var parts = new ArrayList<String>();
        items.forEach(item -> parts.add(GoFormat.value(Values.normalize(item))));
        return String.join(separator, parts);
    }

    /**
     * Sprig's {@code has}: whether the list holds an element equal to the value, as {@code eq} compares basic
     * values; an element of another kind, or one that is not basic, is not equal. A nil list holds nothing.
     */
    private static boolean has(Object value, Object list) {
        if (list == null) {
            return false;
        }
        if (!(list instanceof List<?> items)) {
            throw new IllegalArgumentException("wrong type for value; expected list; got " + Values.typeName(list));
        }
        Object needle = Values.normalize(value);
        for (Object item : items) {
            Object element = Values.normalize(item);
            if (kind(element) != kind(needle)) {
                continue;
            }
            if (kind(needle) == Kind.OTHER ? needle == null && element == null : needle.equals(element)) {
                return true;
            }
        }
        return false;
    }

    /** Go's {@code strings.Split}: an empty separator splits after each character. */
    private static List<Object> split(String separator, String s) {
        var parts = new ArrayList<Object>();
        if (separator.isEmpty()) {
            s.codePoints().forEach(c -> parts.add(new String(Character.toChars(c))));
            return parts;
        }
        int start = 0;
        int at;
        while ((at = s.indexOf(separator, start)) >= 0) {
            parts.add(s.substring(start, at));
            start = at + separator.length();
        }
        parts.add(s.substring(start));
        return parts;
    }

    private static Map<String, Object> dict(List<Object> args) {
        if (args.size() % 2 != 0) {
            throw new IllegalArgumentException("dict expects an even number of arguments");
        }
        var map = new LinkedHashMap<String, Object>();
        for (int i = 0; i < args.size(); i += 2) {
            map.put(string(args.get(i)), args.get(i + 1));
        }
        return map;
    }
}
