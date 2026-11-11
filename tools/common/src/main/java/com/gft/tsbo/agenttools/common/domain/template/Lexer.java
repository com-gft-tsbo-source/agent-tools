package com.gft.tsbo.agenttools.common.domain.template;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Splits template text into items, following Go's {@code text/template/parse/lex.go}. */
final class Lexer {

    enum Type {
        ERROR, EOF, TEXT, LEFT_DELIM, RIGHT_DELIM, SPACE, ASSIGN, DECLARE, PIPE, CHAR, LEFT_PAREN, RIGHT_PAREN,
        BOOL, CHAR_CONSTANT, NUMBER, STRING, RAW_STRING, FIELD, VARIABLE, IDENTIFIER,
        // keywords
        DOT, NIL, BLOCK, BREAK, CONTINUE, DEFINE, ELSE, END, IF, RANGE, TEMPLATE, WITH
    }

    record Item(Type type, int pos, String val) {
        @Override
        public String toString() {
            return switch (type) {
                case EOF -> "EOF";
                case ERROR -> val;
                default -> type.ordinal() >= Type.DOT.ordinal() ? "<" + val + ">" : quote(val);
            };
        }

        private static String quote(String s) {
            return '"' + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n") + '"';
        }
    }

    private static final Map<String, Type> KEYWORDS = Map.ofEntries(
            Map.entry(".", Type.DOT), Map.entry("nil", Type.NIL), Map.entry("block", Type.BLOCK),
            Map.entry("break", Type.BREAK), Map.entry("continue", Type.CONTINUE), Map.entry("define", Type.DEFINE),
            Map.entry("else", Type.ELSE), Map.entry("end", Type.END), Map.entry("if", Type.IF),
            Map.entry("range", Type.RANGE), Map.entry("template", Type.TEMPLATE), Map.entry("with", Type.WITH));

    private static final String LEFT_COMMENT = "/*";
    private static final String RIGHT_COMMENT = "*/";
    private static final int TRIM_MARKER_LEN = 2;

    private final String input;
    private final String leftDelim;
    private final String rightDelim;
    private final List<Item> items = new ArrayList<>();
    private int start;
    private int pos;
    private int parenDepth;

    private Lexer(String input, String leftDelim, String rightDelim) {
        this.input = input;
        this.leftDelim = leftDelim;
        this.rightDelim = rightDelim;
    }

    /** All items up to and including EOF, or up to and including the first ERROR. */
    static List<Item> lex(String input, String leftDelim, String rightDelim) {
        var lexer = new Lexer(input, leftDelim, rightDelim);
        lexer.run();
        return lexer.items;
    }

    private void run() {
        State state = this::lexText;
        while (state != null) {
            state = state.next();
        }
    }

    @FunctionalInterface
    private interface State {
        State next();
    }

    // --- helpers

    private int peek() {
        return pos < input.length() ? input.charAt(pos) : -1;
    }

    private int nextChar() {
        if (pos >= input.length()) {
            pos++;
            return -1;
        }
        return input.charAt(pos++);
    }

    private void backup() {
        pos--;
    }

    private void emit(Type type) {
        items.add(new Item(type, start, input.substring(start, pos)));
        start = pos;
    }

    private void ignore() {
        start = pos;
    }

    private boolean accept(String valid) {
        int c = nextChar();
        if (c >= 0 && valid.indexOf(c) >= 0) {
            return true;
        }
        backup();
        return false;
    }

    private void acceptRun(String valid) {
        int c;
        do {
            c = nextChar();
        } while (c >= 0 && valid.indexOf(c) >= 0);
        backup();
    }

    private State error(String message) {
        items.add(new Item(Type.ERROR, start, message));
        return null;
    }

    private static boolean isSpace(int c) {
        return c == ' ' || c == '\t' || c == '\r' || c == '\n';
    }

    private static boolean isAlphaNumeric(int c) {
        return c == '_' || (c >= 0 && Character.isLetterOrDigit(c));
    }

    private boolean hasLeftTrimMarker(int at) {
        return at + 1 < input.length() && input.charAt(at) == '-' && isSpace(input.charAt(at + 1));
    }

    private boolean hasRightTrimMarker(int at) {
        return at + 1 < input.length() && isSpace(input.charAt(at)) && input.charAt(at + 1) == '-';
    }

    /** {@code [isDelim, trimSpace]} at the current position. */
    private boolean[] atRightDelim() {
        if (hasRightTrimMarker(pos) && input.startsWith(rightDelim, pos + TRIM_MARKER_LEN)) {
            return new boolean[] {true, true};
        }
        return new boolean[] {input.startsWith(rightDelim, pos), false};
    }

    private int leftTrimLength(int at) {
        int i = at;
        while (i < input.length() && isSpace(input.charAt(i))) {
            i++;
        }
        return i - at;
    }

    // --- states

    private State lexText() {
        int x = input.indexOf(leftDelim, pos);
        if (x < 0) {
            pos = input.length();
            if (pos > start) {
                emit(Type.TEXT);
            }
            emit(Type.EOF);
            return null;
        }
        pos = x;
        int textEnd = pos;
        int afterDelim = pos + leftDelim.length();
        if (hasLeftTrimMarker(afterDelim)) {
            while (textEnd > start && isSpace(input.charAt(textEnd - 1))) {
                textEnd--;
            }
        }
        if (textEnd > start) {
            items.add(new Item(Type.TEXT, start, input.substring(start, textEnd)));
        }
        start = pos;
        return this::lexLeftDelim;
    }

    private State lexLeftDelim() {
        pos += leftDelim.length();
        boolean trim = hasLeftTrimMarker(pos);
        int afterMarker = trim ? TRIM_MARKER_LEN : 0;
        if (input.startsWith(LEFT_COMMENT, pos + afterMarker)) {
            pos += afterMarker;
            ignore();
            return this::lexComment;
        }
        emit(Type.LEFT_DELIM);
        pos += afterMarker;
        ignore();
        parenDepth = 0;
        return this::lexInsideAction;
    }

    private State lexComment() {
        pos += LEFT_COMMENT.length();
        int x = input.indexOf(RIGHT_COMMENT, pos);
        if (x < 0) {
            return error("unclosed comment");
        }
        pos = x + RIGHT_COMMENT.length();
        boolean[] delim = atRightDelim();
        if (!delim[0]) {
            return error("comment ends before closing delimiter");
        }
        if (delim[1]) {
            pos += TRIM_MARKER_LEN;
        }
        pos += rightDelim.length();
        if (delim[1]) {
            pos += leftTrimLength(pos);
        }
        ignore();
        return this::lexText;
    }

    private State lexRightDelim() {
        boolean trim = hasRightTrimMarker(pos);
        if (trim) {
            pos += TRIM_MARKER_LEN;
            ignore();
        }
        pos += rightDelim.length();
        emit(Type.RIGHT_DELIM);
        if (trim) {
            pos += leftTrimLength(pos);
            ignore();
        }
        return this::lexText;
    }

    private State lexInsideAction() {
        if (atRightDelim()[0]) {
            if (parenDepth == 0) {
                return this::lexRightDelim;
            }
            return error("unclosed left paren");
        }
        int c = nextChar();
        if (c < 0) {
            return error("unclosed action");
        }
        if (isSpace(c)) {
            backup();
            return this::lexSpace;
        }
        switch (c) {
            case '=' -> emit(Type.ASSIGN);
            case ':' -> {
                if (nextChar() != '=') {
                    return error("expected :=");
                }
                emit(Type.DECLARE);
            }
            case '|' -> emit(Type.PIPE);
            case '"' -> {
                return lexQuote();
            }
            case '`' -> {
                return lexRawQuote();
            }
            case '$' -> {
                return lexFieldOrVariable(Type.VARIABLE);
            }
            case '\'' -> {
                return lexChar();
            }
            case '.' -> {
                if (pos < input.length() && Character.isDigit(input.charAt(pos))) {
                    backup();
                    return lexNumber();
                }
                return lexFieldOrVariable(Type.FIELD);
            }
            case '(' -> {
                emit(Type.LEFT_PAREN);
                parenDepth++;
            }
            case ')' -> {
                emit(Type.RIGHT_PAREN);
                parenDepth--;
                if (parenDepth < 0) {
                    return error("unexpected right paren");
                }
            }
            default -> {
                if (c == '+' || c == '-' || (c >= '0' && c <= '9')) {
                    backup();
                    return lexNumber();
                }
                if (isAlphaNumeric(c)) {
                    backup();
                    return lexIdentifier();
                }
                if (c < 0x80 && c >= 0x20 && c != 0x7f) {
                    emit(Type.CHAR);
                } else {
                    return error(String.format("unrecognized character in action: U+%04X", c));
                }
            }
        }
        return this::lexInsideAction;
    }

    private State lexSpace() {
        int numSpaces = 0;
        while (isSpace(peek())) {
            nextChar();
            numSpaces++;
        }
        if (hasRightTrimMarker(pos - 1) && input.startsWith(rightDelim, pos - 1 + TRIM_MARKER_LEN)) {
            backup();
            if (numSpaces == 1) {
                return this::lexInsideAction;
            }
        }
        emit(Type.SPACE);
        return this::lexInsideAction;
    }

    private State lexIdentifier() {
        int c;
        do {
            c = nextChar();
        } while (isAlphaNumeric(c));
        backup();
        if (!atTerminator()) {
            return error(String.format("bad character U+%04X", peek()));
        }
        String word = input.substring(start, pos);
        Type keyword = KEYWORDS.get(word);
        if (keyword != null) {
            emit(keyword);
        } else if (word.equals("true") || word.equals("false")) {
            emit(Type.BOOL);
        } else {
            emit(Type.IDENTIFIER);
        }
        return this::lexInsideAction;
    }

    private State lexFieldOrVariable(Type type) {
        if (atTerminator()) {
            emit(type == Type.VARIABLE ? Type.VARIABLE : Type.DOT);
            return this::lexInsideAction;
        }
        int c;
        do {
            c = nextChar();
        } while (isAlphaNumeric(c));
        backup();
        if (!atTerminator()) {
            return error(String.format("bad character U+%04X", peek()));
        }
        emit(type);
        return this::lexInsideAction;
    }

    private boolean atTerminator() {
        int c = peek();
        if (isSpace(c) || c < 0) {
            return true;
        }
        switch (c) {
            case '.', ',', '|', ':', ')', '(' -> {
                return true;
            }
            default -> {
                return input.startsWith(rightDelim, pos);
            }
        }
    }

    private State lexChar() {
        while (true) {
            int c = nextChar();
            if (c == '\\') {
                c = nextChar();
                if (c >= 0 && c != '\n') {
                    continue;
                }
            }
            if (c < 0 || c == '\n') {
                return error("unterminated character constant");
            }
            if (c == '\'') {
                break;
            }
        }
        emit(Type.CHAR_CONSTANT);
        return this::lexInsideAction;
    }

    private State lexNumber() {
        if (!scanNumber()) {
            return error("bad number syntax: \"" + input.substring(start, Math.min(pos, input.length())) + '"');
        }
        emit(Type.NUMBER);
        return this::lexInsideAction;
    }

    private boolean scanNumber() {
        accept("+-");
        String digits = "0123456789_";
        if (accept("0")) {
            if (accept("xX")) {
                digits = "0123456789abcdefABCDEF_";
            } else if (accept("oO")) {
                digits = "01234567_";
            } else if (accept("bB")) {
                digits = "01_";
            }
        }
        acceptRun(digits);
        if (accept(".")) {
            acceptRun(digits);
        }
        if (digits.length() == 11 && accept("eE")) {
            accept("+-");
            acceptRun("0123456789_");
        }
        if (digits.length() == 23 && accept("pP")) {
            accept("+-");
            acceptRun("0123456789_");
        }
        accept("i");
        return !isAlphaNumeric(peek());
    }

    private State lexQuote() {
        while (true) {
            int c = nextChar();
            if (c == '\\') {
                c = nextChar();
                if (c >= 0 && c != '\n') {
                    continue;
                }
            }
            if (c < 0 || c == '\n') {
                return error("unterminated quoted string");
            }
            if (c == '"') {
                break;
            }
        }
        emit(Type.STRING);
        return this::lexInsideAction;
    }

    private State lexRawQuote() {
        int end = input.indexOf('`', pos);
        if (end < 0) {
            return error("unterminated raw quoted string");
        }
        pos = end + 1;
        emit(Type.RAW_STRING);
        return this::lexInsideAction;
    }
}
