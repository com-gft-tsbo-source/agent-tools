package com.gft.tsbo.agenttools.facts.adapter.manifest;

import com.gft.tsbo.agenttools.facts.domain.Paths;
import com.gft.tsbo.agenttools.facts.port.BuildSystem;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

/** {@code go.mod}: the module path and an edge for each {@code replace} by a directory. */
public final class GoModules implements BuildSystem {

    @Override
    public Map<String, Unit> read(Map<String, byte[]> manifests, BiConsumer<String, String> warnings) {
        return Units.parse(manifests, warnings, (path, content) -> unit(path, content, manifests));
    }

    private static Unit unit(String path, byte[] content, Map<String, byte[]> manifests) {
        var edges = new Units.Edges(path);
        String name = null;
        var block = "";
        int number = 0;
        for (var raw : new String(content, StandardCharsets.UTF_8).split("\n", -1)) {
            number++;
            int comment = raw.indexOf("//");
            var line = (comment < 0 ? raw : raw.substring(0, comment)).replace("\"", "").strip();
            if (line.equals(")")) {
                block = "";
            } else if (line.endsWith("(")) {
                block = line.substring(0, line.length() - 1).strip();
            } else {
                var words = (block + " " + line).strip().split("\\s+");
                if (words[0].equals("module") && words.length == 2) {
                    name = words[1];
                }
                int arrow = List.of(words).indexOf("=>");
                if (words[0].equals("replace") && arrow > 0 && arrow + 1 < words.length
                        && words[arrow + 1].startsWith(".")) {
                    edges.add(Paths.resolve(Paths.parent(path).orElseThrow(), words[arrow + 1] + "/go.mod")
                            .filter(manifests::containsKey).orElse(null), Via.REPLACE, number);
                }
            }
        }
        return new Unit(name, null, edges.list());
    }
}
