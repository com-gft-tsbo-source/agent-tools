package com.gft.tsbo.agenttools.promptrunner.adapter.ai;

import com.gft.tsbo.agenttools.common.adapter.json.GsonJsonCodec;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/**
 * The process of the {@code stub} adapter. It reads the Prompt from stdin, waits, runs the Agent Commands of its
 * script one after the other and prints an answer shaped like claude's. The script is a JSON object, every key
 * optional:
 *
 * <pre>{@code
 * {"delay-ms": 0, "commands": [["at-task", "log", "T-0001", "--message", "half way"]],
 *  "answer": "done", "exit": 0, "is-error": false, "api-error-status": 429, "session-id": "s-1", "model": "stub-1",
 *  "tokens": {"input": 1, "output": 2, "cache-read": 3, "cache-write": 4}, "cost-usd": 0.5}
 * }</pre>
 *
 * A command goes to its launcher in the installation's {@code bin/}, or to the {@code PATH} when there is none; one
 * given as a path, such as {@code C:\Git\bin\bash.exe}, is started as it is. What it prints goes to stderr with its
 * exit code; the script goes on after a command that failed, as an Agent may.
 *
 * <p>The script may also be a directory, for a prompt-runner that holds several Runs: it replays the
 * {@code <Run>.json} in it, such as {@code RUN-0002.json}, else {@code default.json}.
 *
 * <p>With a second argument, the first message of an interactive session, it leaves stdin alone and prints the message
 * and the bare {@code answer}.
 */
public final class StubAgent {

    /** The system property naming the installation, as the launchers pass it. */
    static final String HOME = "agent-tools.home";

    /** With a separator or a drive letter, as Windows or any other system writes a path. */
    private static final Pattern PATH = Pattern.compile("[/\\\\]|^[A-Za-z]:");

    private StubAgent() {
    }

    public static void main(String[] args) throws IOException, InterruptedException {
        if (args.length != 1 && args.length != 2) {
            System.err.println("The stub adapter takes one argument, the path of its script (adapters.stub.args).");
            System.exit(2);
        }
        boolean interactive = args.length == 2;
        if (interactive) {
            System.out.println("> " + args[1]);
        } else {
            System.in.readAllBytes();
        }
        Map<?, ?> script;
        try {
            script = (Map<?, ?>) new GsonJsonCodec().parse(Files.readString(script(Path.of(args[0]))));
        } catch (IOException | IllegalArgumentException | ClassCastException e) {
            System.err.println("Cannot read the script " + args[0] + ": " + e);
            System.exit(2);
            return;
        }
        Thread.sleep(number(script.get("delay-ms")));
        if (script.get("commands") instanceof List<?> commands) {
            for (var command : commands) {
                call(((List<?>) command).stream().map(String::valueOf).toList());
            }
        }
        System.out.println(interactive ? String.valueOf(answer(script).get("result"))
                : new GsonJsonCodec().write(answer(script)));
        System.out.flush();
        System.exit((int) number(script.get("exit")));
    }

    private static Path script(Path given) {
        if (!Files.isDirectory(given)) {
            return given;
        }
        var own = given.resolve(System.getenv("AGENT_TOOLS_COMMON_RUN") + ".json");
        return Files.exists(own) ? own : given.resolve("default.json");
    }

    private static void call(List<String> command) throws IOException, InterruptedException {
        var argv = new ArrayList<>(command);
        argv.set(0, launcher(command.get(0)));
        var process = new ProcessBuilder(argv).redirectErrorStream(true).start();
        process.getOutputStream().close();
        process.getInputStream().transferTo(System.err);
        System.err.println("[" + String.join(" ", command) + "] exit " + process.waitFor());
    }

    private static String launcher(String command) {
        return launcher(command, System.getProperty("os.name").toLowerCase(Locale.ROOT).startsWith("windows"),
                System.getProperty(HOME), Files::isRegularFile);
    }

    /**
     * What to start for the first word of a command. A path is not looked up, and is told from a name by its text:
     * {@code Path} refuses the drive letter of a path resolved against another one.
     *
     * @param home the installation, or null
     */
    static String launcher(String command, boolean windows, String home, Predicate<Path> isFile) {
        if (home == null || PATH.matcher(command).find()) {
            return command;
        }
        var file = Path.of(home, "bin", windows ? command + ".cmd" : command);
        return isFile.test(file) ? file.toString() : command;
    }

    private static Map<String, Object> answer(Map<?, ?> script) {
        var out = new LinkedHashMap<String, Object>();
        out.put("type", "result");
        out.put("subtype", "success");
        out.put("is_error", Boolean.TRUE.equals(script.get("is-error")));
        out.put("result", script.get("answer") instanceof String s ? s : "");
        if (script.get("api-error-status") != null) {
            out.put("api_error_status", number(script.get("api-error-status")));
        }
        if (script.get("session-id") != null) {
            out.put("session_id", script.get("session-id"));
        }
        if (script.get("cost-usd") != null) {
            out.put("total_cost_usd", script.get("cost-usd"));
        }
        if (script.get("tokens") instanceof Map<?, ?> tokens) {
            out.put("usage", Map.of("input_tokens", number(tokens.get("input")),
                    "output_tokens", number(tokens.get("output")),
                    "cache_read_input_tokens", number(tokens.get("cache-read")),
                    "cache_creation_input_tokens", number(tokens.get("cache-write"))));
        }
        if (script.get("model") != null) {
            out.put("modelUsage", Map.of(String.valueOf(script.get("model")), Map.of()));
        }
        return out;
    }

    private static long number(Object value) {
        return value instanceof Number n ? n.longValue() : 0;
    }
}
