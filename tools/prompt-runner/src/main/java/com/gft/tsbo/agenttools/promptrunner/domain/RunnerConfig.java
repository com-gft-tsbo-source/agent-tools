package com.gft.tsbo.agenttools.promptrunner.domain;

import com.gft.tsbo.agenttools.common.domain.Config;
import com.gft.tsbo.agenttools.common.domain.Durations;
import com.gft.tsbo.agenttools.common.domain.ToolException;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The section {@code prompt-runner} of the configuration (prompt-runner and source-inventory in P6 item 5), checked
 * as a whole: a wrong value of an adapter not chosen is an error too.
 *
 * @param adapter  the chosen adapter
 * @param adapters the settings of every built-in adapter, by name
 * @param timeout  the wall-clock limit of a Run
 * @param limits   what one call of the loop may take
 */
public record RunnerConfig(String adapter, Map<String, AdapterConfig> adapters, Duration timeout,
                           LoopLimits limits) {

    public static final String SECTION = "prompt-runner";
    public static final String DEFAULT_ADAPTER = "claude";
    public static final String DEFAULT_TIMEOUT = "30m";
    /** The key of {@code access} covering every role not named. */
    public static final String DEFAULT_ROLE = "default";
    private static final List<String> ADAPTER_KEYS = List.of("command", "args", "model", "access");

    /**
     * One adapter's settings.
     *
     * @param command empty for the adapter's own
     * @param args    added to the adapter's command line
     * @param model   empty for the CLI's default
     * @param access  the access level per role, {@link #DEFAULT_ROLE} always among them
     */
    public record AdapterConfig(Optional<String> command, List<String> args, Optional<String> model,
                                Map<String, AccessLevel> access) {

        public AdapterConfig {
            args = List.copyOf(args);
            var levels = new LinkedHashMap<String, AccessLevel>();
            levels.put(DEFAULT_ROLE, AccessLevel.EDIT_FILES);
            levels.putAll(access);
            access = Map.copyOf(levels);
        }

        public static AdapterConfig defaults() {
            return new AdapterConfig(Optional.empty(), List.of(), Optional.empty(), Map.of());
        }

        /** The access level of a Run in {@code role}. */
        public AccessLevel access(String role) {
            return access.getOrDefault(role, access.get(DEFAULT_ROLE));
        }
    }

    /** The settings of the chosen adapter. */
    public AdapterConfig chosen() {
        return adapters.get(adapter);
    }

    /**
     * @param builtIn the names of the built-in adapters
     * @throws ToolException usage (exit 2) naming the key of a wrong value
     */
    public static RunnerConfig of(Config config, List<String> builtIn) {
        String adapter = config.getString(SECTION, "adapter").orElse(DEFAULT_ADAPTER);
        requireAdapter(adapter, "adapter", builtIn);
        var adapters = new LinkedHashMap<String, AdapterConfig>();
        builtIn.forEach(name -> adapters.put(name, AdapterConfig.defaults()));
        mapping(config.get(SECTION, "adapters").orElse(null), "adapters").forEach((name, settings) -> {
            requireAdapter(name, "adapters", builtIn);
            adapters.put(name, adapter(mapping(settings, "adapters." + name), "adapters." + name));
        });
        Object timeout = config.get(SECTION, "timeout").orElse(DEFAULT_TIMEOUT);
        return new RunnerConfig(adapter, Map.copyOf(adapters), Durations.parse(timeout).filter(d -> !d.isZero())
                .orElseThrow(() -> wrong("timeout", timeout, "must be a number of seconds, or like 30s, 10m, 1h, "
                        + "above 0")), limits(mapping(config.get(SECTION, "loop").orElse(null), "loop")));
    }

    private static LoopLimits limits(Map<String, Object> settings) {
        requireKeys(settings, LoopLimits.KEYS, "loop");
        return LoopLimits.of(settings, key -> "Configuration " + SECTION + ".loop." + key);
    }

    private static void requireKeys(Map<String, Object> settings, List<String> keys, String at) {
        for (var key : settings.keySet()) {
            if (!keys.contains(key)) {
                throw ToolException.usage(SECTION + "." + at + " has no key '" + key + "'; it takes "
                        + String.join(", ", keys.subList(0, keys.size() - 1)) + " and " + keys.getLast() + ".");
            }
        }
    }

    private static AdapterConfig adapter(Map<String, Object> settings, String at) {
        requireKeys(settings, ADAPTER_KEYS, at);
        var args = new ArrayList<String>();
        if (settings.get("args") != null) {
            if (!(settings.get("args") instanceof List<?> list)) {
                throw wrong(at + ".args", settings.get("args"), "must be a list");
            }
            list.forEach(arg -> args.add(String.valueOf(arg)));
        }
        var access = new LinkedHashMap<String, AccessLevel>();
        mapping(settings.get("access"), at + ".access").forEach((role, level) -> access.put(role,
                AccessLevel.parse(String.valueOf(level)).orElseThrow(() -> wrong(at + ".access." + role, level,
                        "must be one of " + String.join(", ", AccessLevel.keys())))));
        return new AdapterConfig(text(settings, "command", at), args, text(settings, "model", at), access);
    }

    private static Optional<String> text(Map<String, Object> settings, String key, String at) {
        Object value = settings.get(key);
        if (value == null) {
            return Optional.empty();
        }
        if (!(value instanceof String text) || text.isBlank()) {
            throw wrong(at + "." + key, value, "must be a text");
        }
        return Optional.of(text);
    }

    private static void requireAdapter(String name, String key, List<String> builtIn) {
        if (!builtIn.contains(name)) {
            throw wrong(key, name, "names no adapter; there are " + String.join(", ", builtIn));
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> mapping(Object value, String key) {
        if (value == null) {
            return Map.of();
        }
        if (!(value instanceof Map<?, ?> map)) {
            throw wrong(key, value, "must be a mapping");
        }
        return (Map<String, Object>) map;
    }

    private static ToolException wrong(String key, Object value, String rule) {
        return ToolException.usage("Configuration " + SECTION + "." + key + " '" + value + "' " + rule + ".");
    }
}
