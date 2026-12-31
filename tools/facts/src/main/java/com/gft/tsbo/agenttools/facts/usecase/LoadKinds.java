package com.gft.tsbo.agenttools.facts.usecase;

import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.Workspace;
import com.gft.tsbo.agenttools.common.domain.contract.Schema;
import com.gft.tsbo.agenttools.common.port.JsonCodec;
import com.gft.tsbo.agenttools.common.port.TextFiles;
import com.gft.tsbo.agenttools.facts.domain.Extractor;
import com.gft.tsbo.agenttools.facts.domain.FactsConfig;
import com.gft.tsbo.agenttools.facts.domain.KindRegistry;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;

/**
 * Loads the kind registry: the Extractors the Tool ships and the declarations in {@code .agent-tools/extractors/}, all of
 * them checked (prompt-runner and source-inventory in P6 item 8).
 */
public final class LoadKinds {

    private static final String SUFFIX = ".json";

    private final TextFiles files;
    private final JsonCodec json;
    private final List<Extractor> shipped;
    private final Schema schema;

    /**
     * @param shipped the Extractors of the Tool, the built-in one first
     * @param schema  the schema of a declaration
     */
    public LoadKinds(TextFiles files, JsonCodec json, List<Extractor> shipped, Schema schema) {
        this.files = files;
        this.json = json;
        this.shipped = List.copyOf(shipped);
        this.schema = schema;
    }

    /**
     * @param workspace empty for the shipped kinds alone
     * @param disabled  the shipped Extractors left out, whose names the Workspace may use
     * @throws ToolException usage (exit 2) naming the declaration that is wrong, or a disabled Extractor that is none
     */
    public KindRegistry load(Optional<Workspace> workspace, List<String> disabled) {
        // One without rules only declares kinds, which others share.
        var names = shipped.stream().filter(e -> !e.rules().isEmpty()).map(Extractor::name).toList();
        disabled.stream().filter(name -> !names.contains(name)).findFirst().ifPresent(name -> {
            throw ToolException.usage("Configuration " + FactsConfig.SECTION + "." + FactsConfig.DISABLED + " names '"
                    + name + "', which is none of the shipped Extractors " + names + ".");
        });
        var tools = new LinkedHashMap<String, Extractor>();
        tools.put("the built-in Extractor", shipped.getFirst());
        shipped.stream().skip(1).filter(e -> !disabled.contains(e.name())).forEach(e -> tools.put("the shipped Extractor '" + e.name() + "'", e));
        var extractors = new LinkedHashMap<String, Extractor>();
        for (var file : workspace.map(w -> files.list(w.marker().resolve("extractors"))).orElse(List.of())) {
            var fileName = file.getFileName().toString();
            if (!fileName.endsWith(SUFFIX)) {
                continue;
            }
            var path = workspace.orElseThrow().relativize(file);
            try {
                var extractor = Extractor.of(json.parse(files.read(file).orElseThrow()), schema);
                if (!fileName.equals(extractor.name() + SUFFIX)) {
                    throw new IllegalArgumentException("the file of the Extractor '" + extractor.name()
                            + "' must be called " + extractor.name() + SUFFIX + ".");
                }
                extractors.put(path, extractor);
            } catch (IllegalArgumentException e) {
                throw ToolException.usage(path + ": " + e.getMessage());
            }
        }
        try {
            return new KindRegistry(tools, extractors);
        } catch (IllegalArgumentException e) {
            throw ToolException.usage(e.getMessage());
        }
    }
}
