package com.gft.tsbo.agenttools.task;

import java.util.ArrayList;
import java.util.List;

/**
 * The CLI tests whose subject is not the Preflight create their Tasks without one (Detailing T-0072 item 4): every
 * Task with a prompt has a Preflight by default, so their helpers pass {@code create} through {@link #args}.
 */
final class WithoutPreflight {

    private WithoutPreflight() {
    }

    /**
     * {@code args} with {@code --no-preflight} added to a {@code create} that sets no Preflight of its own and is no
     * Command or Update Task; any other command unchanged.
     */
    static String[] args(String... args) {
        if (args.length == 0 || !args[0].equals("create")) {
            return args;
        }
        for (var arg : args) {
            if (arg.equals("--no-preflight") || arg.contains("\"preflight\"") || arg.startsWith("--preflight")
                    || arg.contains("\"command\"") || arg.contains("\"update\"") || arg.equals("--command")
                    || arg.equals("--update")) {
                return args;
            }
        }
        var out = new ArrayList<>(List.of(args));
        out.add("--no-preflight");
        return out.toArray(String[]::new);
    }
}
