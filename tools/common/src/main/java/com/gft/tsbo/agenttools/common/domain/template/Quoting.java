package com.gft.tsbo.agenttools.common.domain.template;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;

/** Go's {@code strconv} quoting: Quote, QuoteToASCII, QuoteRune and Unquote. */
final class Quoting {

    private Quoting() {
    }

    static String quote(String s) {
        return quoteWith(s, '"', false);
    }

    static String quoteAscii(String s) {
        return quoteWith(s, '"', true);
    }

    static String quoteRune(int r) {
        if (!Character.isValidCodePoint(r) || (r >= 0xD800 && r <= 0xDFFF)) {
            r = 0xFFFD;
        }
        return quoteWith(new String(Character.toChars(r)), '\'', false);
    }

    /** Go's {@code unicode.IsPrint}: letters, marks, numbers, punctuation, symbols and the ASCII space. */
    static boolean isPrint(int r) {
        if (r == ' ') {
            return true;
        }
        return switch (Character.getType(r)) {
            case Character.UNASSIGNED, Character.CONTROL, Character.FORMAT, Character.PRIVATE_USE,
                    Character.SURROGATE, Character.SPACE_SEPARATOR, Character.LINE_SEPARATOR,
                    Character.PARAGRAPH_SEPARATOR -> false;
            default -> true;
        };
    }

    private static String quoteWith(String s, char quote, boolean asciiOnly) {
        var sb = new StringBuilder().append(quote);
        s.codePoints().forEach(r -> appendEscaped(sb, r, quote, asciiOnly));
        return sb.append(quote).toString();
    }

    private static void appendEscaped(StringBuilder sb, int r, char quote, boolean asciiOnly) {
        if (r == quote || r == '\\') {
            sb.append('\\').appendCodePoint(r);
            return;
        }
        if (asciiOnly ? r < 0x80 && isPrint(r) : isPrint(r)) {
            sb.appendCodePoint(r);
            return;
        }
        switch (r) {
            case 0x07 -> sb.append("\\a");
            case '\b' -> sb.append("\\b");
            case '\f' -> sb.append("\\f");
            case '\n' -> sb.append("\\n");
            case '\r' -> sb.append("\\r");
            case '\t' -> sb.append("\\t");
            case 0x0B -> sb.append("\\v");
            default -> {
                if (r < ' ' || r == 0x7f) {
                    sb.append(String.format("\\x%02x", r));
                } else if (r >= 0xD800 && r <= 0xDFFF) {
                    sb.append("\\ufffd");
                } else if (r < 0x10000) {
                    sb.append(String.format("\\u%04x", r));
                } else {
                    sb.append(String.format("\\U%08x", r));
                }
            }
        }
    }

    /** Unquotes a Go string literal ({@code "…"} or {@code `…`}). */
    static String unquote(String literal) {
        if (literal.length() >= 2 && literal.startsWith("`") && literal.endsWith("`")) {
            return literal.substring(1, literal.length() - 1).replace("\r", "");
        }
        if (literal.length() < 2 || !literal.startsWith("\"") || !literal.endsWith("\"")) {
            throw new IllegalArgumentException("invalid syntax");
        }
        var bytes = new ByteArrayOutputStream();
        String body = literal.substring(1, literal.length() - 1);
        int i = 0;
        while (i < body.length()) {
            char c = body.charAt(i);
            if (c == '"' || c == '\n') {
                throw new IllegalArgumentException("invalid syntax");
            }
            if (c != '\\') {
                int r = body.codePointAt(i);
                i += Character.charCount(r);
                bytes.writeBytes(new String(Character.toChars(r)).getBytes(StandardCharsets.UTF_8));
                continue;
            }
            var escape = unescape(body, i + 1, '"', false);
            if (escape.isByte()) {
                bytes.write(escape.value());
            } else {
                bytes.writeBytes(new String(Character.toChars(escape.value())).getBytes(StandardCharsets.UTF_8));
            }
            i = escape.next();
        }
        return bytes.toString(StandardCharsets.UTF_8);
    }

    /** Unquotes a Go character literal ({@code 'a'}) to its code point. */
    static int unquoteChar(String literal) {
        if (literal.length() < 3 || !literal.startsWith("'") || !literal.endsWith("'")) {
            throw new IllegalArgumentException("invalid syntax");
        }
        String body = literal.substring(1, literal.length() - 1);
        int value;
        int next;
        if (body.charAt(0) == '\\') {
            var escape = unescape(body, 1, '\'', true);
            next = escape.next();
            value = escape.value();
        } else {
            value = body.codePointAt(0);
            next = Character.charCount(value);
            if (value == '\'' || value == '\n') {
                throw new IllegalArgumentException("invalid syntax");
            }
        }
        if (next != body.length()) {
            throw new IllegalArgumentException("invalid syntax");
        }
        return value;
    }

    /** One escape sequence: its value, whether it is a raw byte, and the index after it. */
    private record Escape(int value, boolean isByte, int next) {
    }

    private static Escape unescape(String s, int i, char quote, boolean isChar) {
        if (i >= s.length()) {
            throw new IllegalArgumentException("invalid syntax");
        }
        char c = s.charAt(i++);
        int value;
        boolean isByte = false;
        switch (c) {
            case 'a' -> value = 0x07;
            case 'b' -> value = '\b';
            case 'f' -> value = '\f';
            case 'n' -> value = '\n';
            case 'r' -> value = '\r';
            case 't' -> value = '\t';
            case 'v' -> value = 0x0B;
            case '\\' -> value = '\\';
            case '\'', '"' -> {
                if (c != quote) {
                    throw new IllegalArgumentException("invalid syntax");
                }
                value = c;
            }
            case 'x', 'u', 'U' -> {
                int n = c == 'x' ? 2 : c == 'u' ? 4 : 8;
                if (i + n > s.length()) {
                    throw new IllegalArgumentException("invalid syntax");
                }
                try {
                    value = Integer.parseUnsignedInt(s.substring(i, i + n), 16);
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("invalid syntax");
                }
                i += n;
                if (c == 'x') {
                    isByte = !isChar;
                } else if (!Character.isValidCodePoint(value) || (value >= 0xD800 && value <= 0xDFFF)) {
                    throw new IllegalArgumentException("invalid syntax");
                }
            }
            case '0', '1', '2', '3', '4', '5', '6', '7' -> {
                if (i + 2 > s.length()) {
                    throw new IllegalArgumentException("invalid syntax");
                }
                try {
                    value = Integer.parseInt(s.substring(i - 1, i + 2), 8);
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("invalid syntax");
                }
                if (value > 255) {
                    throw new IllegalArgumentException("invalid syntax");
                }
                i += 2;
                isByte = !isChar;
            }
            default -> throw new IllegalArgumentException("invalid syntax");
        }
        return new Escape(value, isByte, i);
    }
}
