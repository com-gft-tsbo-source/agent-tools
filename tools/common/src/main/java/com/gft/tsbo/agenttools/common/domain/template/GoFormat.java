package com.gft.tsbo.agenttools.common.domain.template;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.MathContext;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Go's {@code fmt} for the template value model: {@code Sprint}, {@code Sprintln}, {@code Sprintf}. Supports the
 * flags {@code + - # space 0}, width and precision (also {@code *}), and the verbs {@code v s q d b o O x X c U
 * t e E f F g G %}. Floats are rounded half-even on their exact binary value, as Go does.
 */
final class GoFormat {

    private GoFormat() {
    }

    private static final class Spec {
        boolean plus;
        boolean minus;
        boolean sharp;
        boolean space;
        boolean zero;
        Integer width;
        Integer precision;
        char verb = 'v';
    }

    static String sprint(List<Object> args) {
        var sb = new StringBuilder();
        boolean previousString = false;
        for (int i = 0; i < args.size(); i++) {
            Object arg = args.get(i);
            boolean isString = arg instanceof String;
            if (i > 0 && !isString && !previousString) {
                sb.append(' ');
            }
            sb.append(value(arg));
            previousString = isString;
        }
        return sb.toString();
    }

    static String sprintln(List<Object> args) {
        var parts = new ArrayList<String>();
        for (Object arg : args) {
            parts.add(value(arg));
        }
        return String.join(" ", parts) + "\n";
    }

    /** {@code %v}. */
    static String value(Object value) {
        return format(value, new Spec());
    }

    static String sprintf(String format, List<Object> args) {
        var sb = new StringBuilder();
        int argNum = 0;
        int i = 0;
        int end = format.length();
        while (i < end) {
            int percent = format.indexOf('%', i);
            if (percent < 0) {
                sb.append(format, i, end);
                break;
            }
            sb.append(format, i, percent);
            i = percent + 1;
            var spec = new Spec();
            flags:
            while (i < end) {
                switch (format.charAt(i)) {
                    case '#' -> spec.sharp = true;
                    case '0' -> spec.zero = !spec.minus;
                    case '+' -> spec.plus = true;
                    case '-' -> {
                        spec.minus = true;
                        spec.zero = false;
                    }
                    case ' ' -> spec.space = true;
                    default -> {
                        break flags;
                    }
                }
                i++;
            }
            if (i < end && format.charAt(i) == '*') {
                i++;
                if (argNum < args.size() && args.get(argNum) instanceof Long w) {
                    argNum++;
                    spec.width = (int) Math.abs(w);
                    if (w < 0) {
                        spec.minus = true;
                        spec.zero = false;
                    }
                } else {
                    argNum++;
                    sb.append("%!(BADWIDTH)");
                }
            } else {
                int start = i;
                while (i < end && Character.isDigit(format.charAt(i))) {
                    i++;
                }
                if (i > start) {
                    spec.width = Integer.parseInt(format.substring(start, i));
                }
            }
            if (i < end && format.charAt(i) == '.') {
                i++;
                if (i < end && format.charAt(i) == '*') {
                    i++;
                    if (argNum < args.size() && args.get(argNum) instanceof Long p && p >= 0) {
                        spec.precision = p.intValue();
                    } else {
                        sb.append("%!(BADPREC)");
                    }
                    argNum++;
                } else {
                    int start = i;
                    while (i < end && Character.isDigit(format.charAt(i))) {
                        i++;
                    }
                    spec.precision = i > start ? Integer.parseInt(format.substring(start, i)) : 0;
                }
            }
            if (i >= end) {
                sb.append("%!(NOVERB)");
                break;
            }
            int verb = format.codePointAt(i);
            i += Character.charCount(verb);
            if (verb == '%') {
                sb.append('%');
                continue;
            }
            spec.verb = (char) verb;
            if (argNum >= args.size()) {
                sb.append("%!").appendCodePoint(verb).append("(MISSING)");
                continue;
            }
            sb.append(format(args.get(argNum++), spec));
        }
        if (argNum < args.size()) {
            sb.append("%!(EXTRA ");
            for (int a = argNum; a < args.size(); a++) {
                if (a > argNum) {
                    sb.append(", ");
                }
                Object arg = args.get(a);
                sb.append(arg == null ? "<nil>" : Values.typeName(arg) + "=" + value(arg));
            }
            sb.append(')');
        }
        return sb.toString();
    }

    private static String format(Object value, Spec spec) {
        if (spec.verb == 'v' && spec.sharp) {
            return pad(goSyntax(value), spec);
        }
        return switch (value) {
            case null -> spec.verb == 'v' ? pad("<nil>", spec) : "%!" + spec.verb + "(<nil>)";
            case Boolean b -> spec.verb == 't' || spec.verb == 'v' ? pad(b.toString(), spec) : bad(value, spec);
            case Long l -> formatInteger(l, spec);
            case Double d -> formatFloat(d, spec);
            case String s -> formatString(s, spec);
            case List<?> list -> {
                var sb = new StringBuilder("[");
                for (int i = 0; i < list.size(); i++) {
                    if (i > 0) {
                        sb.append(' ');
                    }
                    sb.append(format(Values.normalize(list.get(i)), spec));
                }
                yield sb.append(']').toString();
            }
            case Map<?, ?> map -> {
                var sb = new StringBuilder("map[");
                boolean first = true;
                for (var entry : sorted(map).entrySet()) {
                    if (!first) {
                        sb.append(' ');
                    }
                    first = false;
                    sb.append(format(entry.getKey(), spec)).append(':')
                            .append(format(Values.normalize(entry.getValue()), spec));
                }
                yield sb.append(']').toString();
            }
            default -> pad(value.toString(), spec);
        };
    }

    static Map<String, Object> sorted(Map<?, ?> map) {
        var sorted = new TreeMap<String, Object>();
        map.forEach((k, v) -> sorted.put(String.valueOf(k), v));
        return sorted;
    }

    private static String bad(Object value, Spec spec) {
        return "%!" + spec.verb + "(" + Values.typeName(value) + "=" + value(value) + ")";
    }

    private static String goSyntax(Object value) {
        return switch (value) {
            case null -> "interface {}(nil)";
            case String s -> Quoting.quote(s);
            case Long l -> l.toString();
            case Double d -> formatFloat(d, new Spec());
            case Boolean b -> b.toString();
            case List<?> list -> {
                var parts = new ArrayList<String>();
                list.forEach(e -> parts.add(goSyntax(Values.normalize(e))));
                yield "[]interface {}{" + String.join(", ", parts) + "}";
            }
            case Map<?, ?> map -> {
                var parts = new ArrayList<String>();
                sorted(map).forEach((k, v) -> parts.add(Quoting.quote(k) + ":" + goSyntax(Values.normalize(v))));
                yield "map[string]interface {}{" + String.join(", ", parts) + "}";
            }
            default -> value.toString();
        };
    }

    private static String pad(String s, Spec spec) {
        if (spec.width == null) {
            return s;
        }
        int length = s.codePointCount(0, s.length());
        if (length >= spec.width) {
            return s;
        }
        String fill = " ".repeat(spec.width - length);
        return spec.minus ? s + fill : fill + s;
    }

    /** Pads a number: zeros go between sign/prefix and digits. */
    private static String padNumber(String sign, String digits, Spec spec, boolean zeroAllowed) {
        if (spec.width != null && spec.zero && zeroAllowed && !spec.minus) {
            int missing = spec.width - sign.length() - digits.length();
            if (missing > 0) {
                return sign + "0".repeat(missing) + digits;
            }
            return sign + digits;
        }
        return pad(sign + digits, spec);
    }

    private static String formatString(String s, Spec spec) {
        switch (spec.verb) {
            case 'v', 's' -> {
                String text = s;
                if (spec.precision != null && s.codePointCount(0, s.length()) > spec.precision) {
                    text = s.substring(0, s.offsetByCodePoints(0, spec.precision));
                }
                return pad(text, spec);
            }
            case 'q' -> {
                if (spec.sharp && s.indexOf('`') < 0 && s.codePoints().allMatch(c -> c == '\t' || Quoting.isPrint(c))) {
                    return pad('`' + s + '`', spec);
                }
                return pad(spec.plus ? Quoting.quoteAscii(s) : Quoting.quote(s), spec);
            }
            case 'x', 'X' -> {
                var sb = new StringBuilder();
                byte[] bytes = s.getBytes(StandardCharsets.UTF_8);
                for (int i = 0; i < bytes.length; i++) {
                    if (spec.space && i > 0) {
                        sb.append(' ');
                    }
                    if (spec.sharp && (spec.space || i == 0)) {
                        sb.append(spec.verb == 'x' ? "0x" : "0X");
                    }
                    String hex = String.format("%02x", bytes[i] & 0xff);
                    sb.append(spec.verb == 'X' ? hex.toUpperCase() : hex);
                }
                return pad(sb.toString(), spec);
            }
            default -> {
                return bad(s, spec);
            }
        }
    }

    private static String formatInteger(long value, Spec spec) {
        switch (spec.verb) {
            case 'c' -> {
                return pad(runeString(value), spec);
            }
            case 'q' -> {
                return pad(Quoting.quoteRune(toRune(value)), spec);
            }
            case 'U' -> {
                String u = "U+" + String.format("%04X", value);
                if (spec.sharp && Quoting.isPrint(toRune(value))) {
                    u += " '" + runeString(value) + "'";
                }
                return pad(u, spec);
            }
            case 'v', 'd', 'b', 'o', 'O', 'x', 'X' -> {
                int radix = switch (spec.verb) {
                    case 'b' -> 2;
                    case 'o', 'O' -> 8;
                    case 'x', 'X' -> 16;
                    default -> 10;
                };
                String digits = BigInteger.valueOf(value).abs().toString(radix);
                if (spec.verb == 'X') {
                    digits = digits.toUpperCase();
                }
                if (spec.precision != null) {
                    if (spec.precision == 0 && value == 0) {
                        digits = "";
                    } else if (digits.length() < spec.precision) {
                        digits = "0".repeat(spec.precision - digits.length()) + digits;
                    }
                }
                String prefix = "";
                if (spec.verb == 'O') {
                    prefix = "0o";
                } else if (spec.sharp) {
                    prefix = switch (spec.verb) {
                        case 'b' -> "0b";
                        case 'o' -> digits.startsWith("0") ? "" : "0";
                        case 'x' -> "0x";
                        case 'X' -> "0X";
                        default -> "";
                    };
                }
                String sign = value < 0 ? "-" : spec.plus ? "+" : spec.space ? " " : "";
                return padNumber(sign + prefix, digits, spec, spec.precision == null);
            }
            default -> {
                return bad(value, spec);
            }
        }
    }

    private static int toRune(long value) {
        return value < 0 || value > Character.MAX_CODE_POINT || (value >= 0xD800 && value <= 0xDFFF)
                ? 0xFFFD : (int) value;
    }

    private static String runeString(long value) {
        return new String(Character.toChars(toRune(value)));
    }

    // --- floats

    private static String formatFloat(double value, Spec spec) {
        char verb = spec.verb;
        int precision;
        switch (verb) {
            case 'v', 'g', 'G' -> precision = spec.precision == null ? -1 : spec.precision;
            case 'e', 'E', 'f', 'F' -> precision = spec.precision == null ? 6 : spec.precision;
            default -> {
                return bad(value, spec);
            }
        }
        boolean negative = value < 0 || (value == 0 && 1 / value < 0);
        String sign = negative ? "-" : spec.plus ? "+" : spec.space ? " " : "";
        if (Double.isNaN(value)) {
            return pad((spec.plus ? "+" : spec.space ? " " : "") + "NaN", spec);
        }
        if (Double.isInfinite(value)) {
            return pad((negative ? "-" : spec.space && !spec.plus ? " " : "+") + "Inf", spec);
        }
        double abs = Math.abs(value);
        String digits = switch (verb) {
            case 'e', 'E' -> formatE(abs, precision, verb == 'E');
            case 'f', 'F' -> formatF(abs, precision);
            default -> formatG(abs, precision, verb == 'G');
        };
        return padNumber(sign, digits, spec, true);
    }

    /** Significant digits without trailing zeros, and the decimal point position. */
    private record Digits(String d, int dp) {

        static Digits of(BigDecimal value) {
            if (value.signum() == 0) {
                return new Digits("", 0);
            }
            var stripped = value.stripTrailingZeros();
            String d = stripped.unscaledValue().abs().toString();
            return new Digits(d, d.length() - stripped.scale());
        }

        static Digits shortest(double abs) {
            return of(new BigDecimal(Double.toString(abs)));
        }

        static Digits rounded(double abs, int significant) {
            return of(new BigDecimal(abs).round(new MathContext(significant, RoundingMode.HALF_EVEN)));
        }
    }

    private static String formatE(double abs, int precision, boolean upper) {
        Digits digits = precision < 0 ? Digits.shortest(abs) : Digits.rounded(abs, precision + 1);
        String d = digits.d();
        int fraction = precision < 0 ? Math.max(d.length() - 1, 0) : precision;
        String all = d.isEmpty() ? "0" : d;
        if (all.length() < fraction + 1) {
            all = all + "0".repeat(fraction + 1 - all.length());
        }
        return mantissaE(all, fraction, digits.d().isEmpty() ? 0 : digits.dp() - 1, upper);
    }

    private static String mantissaE(String all, int fraction, int exponent, boolean upper) {
        var sb = new StringBuilder().append(all.charAt(0));
        if (fraction > 0) {
            sb.append('.').append(all, 1, fraction + 1);
        }
        sb.append(upper ? 'E' : 'e').append(exponent < 0 ? '-' : '+');
        int e = Math.abs(exponent);
        sb.append(e < 10 ? "0" + e : String.valueOf(e));
        return sb.toString();
    }

    private static String formatF(double abs, int precision) {
        if (precision < 0) {
            return new BigDecimal(Double.toString(abs)).stripTrailingZeros().toPlainString();
        }
        return new BigDecimal(abs).setScale(precision, RoundingMode.HALF_EVEN).toPlainString();
    }

    private static String formatG(double abs, int precision, boolean upper) {
        boolean shortest = precision < 0;
        Digits digits = shortest ? Digits.shortest(abs) : Digits.rounded(abs, precision == 0 ? 1 : precision);
        int nd = digits.d().length();
        int dp = digits.dp();
        int prec = shortest ? nd : precision == 0 ? 1 : precision;
        int eprec = prec;
        if (eprec > nd && nd >= dp) {
            eprec = nd;
        }
        if (shortest) {
            eprec = 6;
        }
        int exponent = dp - 1;
        if (nd > 0 && (exponent < -4 || exponent >= eprec)) {
            if (prec > nd) {
                prec = nd;
            }
            return mantissaE(digits.d(), prec - 1, exponent, upper);
        }
        if (prec > dp) {
            prec = nd;
        }
        int fraction = Math.max(prec - dp, 0);
        return new BigDecimal(new BigInteger(nd == 0 ? "0" : digits.d()), nd - dp)
                .setScale(fraction, RoundingMode.UNNECESSARY).toPlainString();
    }
}
