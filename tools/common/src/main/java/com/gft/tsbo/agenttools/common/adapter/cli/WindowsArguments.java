package com.gft.tsbo.agenttools.common.adapter.cli;

import java.util.ArrayList;
import java.util.List;

/**
 * Splits the text of a Windows command line into arguments by the rules of {@code java.exe}, so that a call means the
 * same whether {@code launcher.cmd} starts java itself or hands the text to the sh launcher (TICKET-0157). Unlike
 * {@code java.exe} it expands no wildcards: the Tools take {@code *} and {@code ?} as text.
 */
final class WindowsArguments {

    private WindowsArguments() {
    }

    /**
     * Blanks and tabs outside quotes separate arguments. A backslash is special only before a quote: two stand for
     * one, and an odd one left makes the quote a character. A quote right after another that closed a quoted part is a
     * character too and opens the part again ({@code "a""b"} is {@code a"b}).
     */
    static List<String> split(String line) {
        var arguments = new ArrayList<String>();
        StringBuilder argument = null;
        boolean quoted = false;
        char previous = 0;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (!quoted && (c == ' ' || c == '\t')) {
                if (argument != null) {
                    arguments.add(argument.toString());
                    argument = null;
                }
                previous = c;
                continue;
            }
            if (argument == null) {
                argument = new StringBuilder();
            }
            if (c == '\\') {
                int end = i;
                while (end < line.length() && line.charAt(end) == '\\') {
                    end++;
                }
                int slashes = end - i;
                boolean beforeQuote = end < line.length() && line.charAt(end) == '"';
                argument.repeat('\\', beforeQuote ? slashes / 2 : slashes);
                i = end - 1;
                if (beforeQuote) {
                    i = end;
                    c = '"';
                    if (slashes % 2 == 1) {
                        argument.append('"');
                    } else {
                        quoted = !quoted;
                    }
                }
            } else if (c == '"') {
                if (previous == '"' && !quoted) {
                    argument.append('"');
                }
                quoted = !quoted;
            } else {
                argument.append(c);
            }
            previous = c;
        }
        if (argument != null) {
            arguments.add(argument.toString());
        }
        return arguments;
    }
}
