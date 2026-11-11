package com.gft.tsbo.agenttools.common.adapter.yaml;

import com.gft.tsbo.agenttools.common.port.YamlCodec;
import org.snakeyaml.engine.v2.api.Dump;
import org.snakeyaml.engine.v2.api.DumpSettings;
import org.snakeyaml.engine.v2.api.Load;
import org.snakeyaml.engine.v2.api.LoadSettings;
import org.snakeyaml.engine.v2.common.FlowStyle;
import org.snakeyaml.engine.v2.exceptions.YamlEngineException;
import org.snakeyaml.engine.v2.schema.CoreSchema;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** YAML 1.2 core schema via snakeyaml-engine; integers come out as {@code Long}. */
public final class SnakeYamlCodec implements YamlCodec {

    private final LoadSettings loadSettings = LoadSettings.builder()
            .setSchema(new CoreSchema())
            .setAllowDuplicateKeys(false)
            .build();
    private final DumpSettings dumpSettings = DumpSettings.builder()
            .setSchema(new CoreSchema())
            .setDefaultFlowStyle(FlowStyle.BLOCK)
            .setIndent(2)
            .setIndicatorIndent(2)
            .setIndentWithIndicator(true)
            .build();

    @Override
    public Object parse(String text) {
        try {
            return normalise(new Load(loadSettings).loadFromString(text));
        } catch (YamlEngineException e) {
            throw new IllegalArgumentException(e.getMessage(), e);
        }
    }

    @Override
    public String write(Object tree) {
        return new Dump(dumpSettings).dumpToString(tree);
    }

    private static Object normalise(Object node) {
        if (node instanceof Map<?, ?> map) {
            var out = new LinkedHashMap<String, Object>();
            map.forEach((k, v) -> out.put(String.valueOf(k), normalise(v)));
            return out;
        }
        if (node instanceof List<?> list) {
            var out = new ArrayList<>(list.size());
            list.forEach(v -> out.add(normalise(v)));
            return out;
        }
        if (node instanceof Integer i) {
            return i.longValue();
        }
        if (node instanceof BigInteger b && b.bitLength() < 64) {
            return b.longValue();
        }
        return node;
    }
}
