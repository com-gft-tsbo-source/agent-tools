package com.gft.tsbo.agenttools.common.adapter.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class WindowsArgumentsTest {

    private static void splits(String line, String... arguments) {
        assertEquals(List.of(arguments), WindowsArguments.split(line), line);
    }

    @Test
    void blanksAndTabsOutsideQuotesSeparate() {
        splits("");
        splits("  \t ");
        splits(" show  T-0001\t--format md ", "show", "T-0001", "--format", "md");
        splits("--title \"two  words\" x", "--title", "two  words", "x");
        splits("--title=\"two words\"s", "--title=two wordss");
    }

    @Test
    void emptyArgumentsStay() {
        splits("\"\" a \"\"", "", "a", "");
        splits("--reason \"\"", "--reason", "");
    }

    @Test
    void aBackslashIsSpecialOnlyBeforeAQuote() {
        splits("C:\\a\\b \\\\server\\x\\", "C:\\a\\b", "\\\\server\\x\\");
        splits("\"C:\\a b\\\\\" c", "C:\\a b\\", "c");
        splits("\"say \\\"hi\\\"\" x", "say \"hi\"", "x");
        splits("a\\\"b c", "a\"b", "c");
        splits("\"a\\\\\\\"b c\"", "a\\\"b c");
        splits("{\\\"a\\\":\\\"b\\\"}", "{\"a\":\"b\"}");
    }

    @Test
    void aQuoteAfterAClosingQuoteIsACharacter() {
        splits("\"a\"\"b c\" d", "a\"b c", "d");
    }

    @Test
    void anOpenQuoteReachesToTheEnd() {
        splits("a \"b c ", "a", "b c ");
    }

    @Test
    void filesWildcardsAndApostrophesAreText() {
        splits("--body @C:\\x\\f.json * a? {b,c} [d] it's", "--body", "@C:\\x\\f.json", "*", "a?", "{b,c}", "[d]", "it's");
    }

    @Test
    void textOutsideTheAnsiCodePageStays() {
        splits("--message \"arrow → 漢字 \uD83D\uDE00\"", "--message", "arrow → 漢字 \uD83D\uDE00");
    }
}
