package com.gft.tsbo.agenttools.facts.domain;

/**
 * A text that lets a regex read only so many characters: one that backtracks without end stops at the same place on
 * every machine, which a time limit would not.
 */
public final class MeteredText implements CharSequence {

    /** The regex read more than its budget. */
    public static final class Exhausted extends RuntimeException {

        private static final long serialVersionUID = 1L;

        private Exhausted() {
            super("a regex read more characters than its budget", null, false, false);
        }
    }

    private static final long BASE = 1_000_000;
    private static final long PER_CHARACTER = 500;

    private final String text;
    private long left;

    public MeteredText(String text) {
        this.text = text;
        this.left = BASE + PER_CHARACTER * text.length();
    }

    @Override
    public char charAt(int index) {
        if (--left < 0) {
            throw new Exhausted();
        }
        return text.charAt(index);
    }

    @Override
    public int length() {
        return text.length();
    }

    @Override
    public CharSequence subSequence(int start, int end) {
        return text.subSequence(start, end);
    }

    @Override
    public String toString() {
        return text;
    }
}
