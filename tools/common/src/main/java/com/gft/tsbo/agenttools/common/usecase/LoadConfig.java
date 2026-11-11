package com.gft.tsbo.agenttools.common.usecase;

import com.gft.tsbo.agenttools.common.domain.Config;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.Workspace;
import com.gft.tsbo.agenttools.common.port.Environment;
import com.gft.tsbo.agenttools.common.port.TextFiles;
import com.gft.tsbo.agenttools.common.port.YamlCodec;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Builds the layered configuration, low to high: built-in defaults → {@code ~/.agent-tools/config.yaml}
 * → {@code <ws>/.agent-tools/config.yaml} → env {@code AGENT_TOOLS_<SECTION>_<KEY>} → {@code --config <file>}
 * → flags.
 *
 * <p>Env names map to keys by section: {@code AGENT_TOOLS_COMMON_FORMAT} → {@code common.format},
 * {@code AGENT_TOOLS_PROMPT_RUNNER_MAX_ITERATIONS} → {@code prompt-runner.max-iterations}; a double
 * underscore nests ({@code A__B} → {@code a.b}). Variables matching no section are ignored.
 */
public final class LoadConfig {

    public static final String ENV_PREFIX = "AGENT_TOOLS_";

    private final YamlCodec yaml;
    private final TextFiles files;
    private final Environment environment;

    public LoadConfig(YamlCodec yaml, TextFiles files, Environment environment) {
        this.yaml = yaml;
        this.files = files;
        this.environment = environment;
    }

    /**
     * @param tool       the Tool's section name
     * @param defaults   the built-in defaults, keyed by section
     * @param configFlag the {@code --config} value, if given; the file must exist
     * @param flags      values set by global flags, keyed by section
     */
    public Config load(String tool, Map<String, Object> defaults, Optional<Workspace> workspace,
                       Optional<String> configFlag, Map<String, Object> flags) {
        var layers = new ArrayList<Map<String, Object>>();
        layers.add(defaults);
        var userConfig = environment.userHome().resolve(Workspace.MARKER).resolve("config.yaml");
        files.read(userConfig).ifPresent(text -> layers.add(parse(text, userConfig)));
        workspace.flatMap(ws -> files.read(ws.config()).map(text -> parse(text, ws.config()))).ifPresent(layers::add);
        layers.add(fromEnvironment(List.of(Config.COMMON, tool)));
        if (configFlag.isPresent()) {
            var path = environment.workingDirectory().resolve(configFlag.get()).normalize();
            var text = files.read(path)
                    .orElseThrow(() -> ToolException.usage("--config names '" + path + "', which does not exist."));
            layers.add(parse(text, path));
        }
        layers.add(flags);
        return Config.layered(layers);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> parse(String text, Path source) {
        Object tree;
        try {
            tree = yaml.parse(text);
        } catch (IllegalArgumentException e) {
            throw ToolException.usage("Configuration file '" + source + "' is not valid YAML: " + e.getMessage());
        }
        if (tree == null) {
            return Map.of();
        }
        if (!(tree instanceof Map<?, ?> map)) {
            throw ToolException.usage("Configuration file '" + source + "' is not a mapping of sections.");
        }
        return (Map<String, Object>) map;
    }

    private Map<String, Object> fromEnvironment(List<String> sections) {
        var layer = new LinkedHashMap<String, Object>();
        environment.variables().forEach((name, value) -> {
            if (!name.startsWith(ENV_PREFIX)) {
                return;
            }
            var rest = name.substring(ENV_PREFIX.length());
            for (var section : sections) {
                var prefix = section.toUpperCase(Locale.ROOT).replace('-', '_') + "_";
                if (rest.startsWith(prefix) && rest.length() > prefix.length()) {
                    var key = rest.substring(prefix.length()).toLowerCase(Locale.ROOT).replace("__", ".").replace('_', '-');
                    put(layer, section, key, value);
                    return;
                }
            }
        });
        return layer;
    }

    @SuppressWarnings("unchecked")
    private static void put(Map<String, Object> layer, String section, String dottedKey, Object value) {
        var node = (Map<String, Object>) layer.computeIfAbsent(section, s -> new LinkedHashMap<String, Object>());
        var parts = dottedKey.split("\\.");
        for (int i = 0; i < parts.length - 1; i++) {
            node = (Map<String, Object>) node.computeIfAbsent(parts[i], s -> new LinkedHashMap<String, Object>());
        }
        node.put(parts[parts.length - 1], value);
    }
}
