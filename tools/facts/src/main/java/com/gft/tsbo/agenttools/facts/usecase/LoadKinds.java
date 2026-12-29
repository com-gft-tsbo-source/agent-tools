package com.gft.tsbo.agenttools.facts.usecase;

import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.Workspace;
import com.gft.tsbo.agenttools.common.domain.contract.Schema;
import com.gft.tsbo.agenttools.common.port.JsonCodec;
import com.gft.tsbo.agenttools.common.port.TextFiles;
import com.gft.tsbo.agenttools.facts.domain.Extractor;
import com.gft.tsbo.agenttools.facts.domain.KindRegistry;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;

/**
 * Loads the kind registry: the built-in Extractor and the declarations in {@code .agent-tools/extractors/}, all of
 * them checked (prompt-runner and source-inventory in P6 item 8).
 */
public final class LoadKinds {

    private static final String SUFFIX = ".json";

    private final TextFiles files;
    private final JsonCodec json;
    private final Extractor builtIn;
    private final Schema schema;

    /** @param schema the schema of a declaration */
    public LoadKinds(TextFiles files, JsonCodec json, Extractor builtIn, Schema schema) {
        this.files = files;
        this.json = json;
        this.builtIn = builtIn;
        this.schema = schema;
    }

    /**
     * @param workspace empty for the built-in kinds alone
     * @throws ToolException usage (exit 2) naming the declaration that is wrong
     */
    public KindRegistry load(Optional<Workspace> workspace) {
        var extractors = new LinkedHashMap<String, Extractor>();
        extractors.put("the built-in Extractor", builtIn);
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
            return new KindRegistry(extractors);
        } catch (IllegalArgumentException e) {
            throw ToolException.usage(e.getMessage());
        }
    }
}
