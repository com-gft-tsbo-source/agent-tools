package com.gft.tsbo.agenttools.common.domain.template;

import java.util.List;

/**
 * A function a template may call. Only registered functions exist, so templates cannot reach anything else.
 * Arguments arrive in the template value model (see {@link Templates}); a {@link RuntimeException} thrown by the
 * body becomes the execution error {@code error calling <name>: <message>}.
 *
 * @param minArgs fewest arguments, the pipeline value included
 * @param maxArgs most arguments, or {@code -1} for no limit
 */
public record TemplateFunction(int minArgs, int maxArgs, Body body) {

    @FunctionalInterface
    public interface Body {
        Object apply(List<Object> args);
    }

    public static TemplateFunction fixed(int args, Body body) {
        return new TemplateFunction(args, args, body);
    }

    public static TemplateFunction variadic(int minArgs, Body body) {
        return new TemplateFunction(minArgs, -1, body);
    }

    /** The arity error, or {@code null} if {@code count} arguments are fine. */
    String arityError(String name, int count) {
        if (count >= minArgs && (maxArgs < 0 || count <= maxArgs)) {
            return null;
        }
        String want = maxArgs < 0 ? "at least " + minArgs : minArgs == maxArgs ? String.valueOf(minArgs)
                : minArgs + " to " + maxArgs;
        return "wrong number of args for " + name + ": want " + want + " got " + count;
    }
}
