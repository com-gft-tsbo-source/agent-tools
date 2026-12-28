package com.gft.tsbo.agenttools.facts.adapter.manifest;

import java.util.HashMap;
import java.util.Map;

/** The line each value of a JSON text starts on, by JSON pointer-like path ({@code /workspaces/0}, unescaped). */
final class JsonLines {

    private final String json;
    private final Map<String, Integer> lines = new HashMap<>();
    private int at;
    private int line = 1;

    private JsonLines(String json) {
        this.json = json;
    }

    /** @param json a text a strict parser has accepted */
    static Map<String, Integer> of(String json) {
        var reader = new JsonLines(json);
        reader.value("");
        return reader.lines;
    }

    private void value(String path) {
        space();
        lines.putIfAbsent(path, line);
        switch (json.charAt(at)) {
            case '{' -> members(path, '}');
            case '[' -> members(path, ']');
            case '"' -> string();
            default -> {
                while (at < json.length() && ",]} \t\r\n".indexOf(json.charAt(at)) < 0) {
                    at++;
                }
            }
        }
    }

    private void members(String path, char end) {
        at++;
        space();
        for (int i = 0; json.charAt(at) != end; i++) {
            if (end == '}') {
                var key = string();
                space();
                at++; // the colon
                value(path + "/" + key);
            } else {
                value(path + "/" + i);
            }
            space();
            if (json.charAt(at) == ',') {
                at++;
                space();
            }
        }
        at++;
    }

    /** The raw text between the quotes; names of packages need no unescaping. */
    private String string() {
        int start = ++at;
        while (json.charAt(at) != '"') {
            at += json.charAt(at) == '\\' ? 2 : 1;
        }
        return json.substring(start, at++);
    }

    private void space() {
        while (at < json.length() && Character.isWhitespace(json.charAt(at))) {
            if (json.charAt(at++) == '\n') {
                line++;
            }
        }
    }
}
