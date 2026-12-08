package com.gft.tsbo.agenttools.common.adapter.json;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GsonJsonCodecTest {

    private final GsonJsonCodec json = new GsonJsonCodec();

    enum Status { IN_PROGRESS }

    record Item(String title, Status status, Optional<String> note, List<Long> sizes) {
    }

    @Test
    void parsesToPlainTrees() {
        assertEquals(Map.of("a", 1L, "b", 1.5, "c", List.of(true, "x"), "d", Map.of()),
                json.parse("{\"a\":1,\"b\":1.5,\"c\":[true,\"x\"],\"d\":{}}"));
    }

    @Test
    void parsingIsStrict() {
        assertThrows(IllegalArgumentException.class, () -> json.parse("{a:1}"));
        assertThrows(IllegalArgumentException.class, () -> json.parse("{\"a\":1} trailing"));
        assertThrows(IllegalArgumentException.class, () -> json.parse("// comment\n{}"));
    }

    @Test
    void writesRecordsEnumsOptionalsAndNulls() {
        var map = new java.util.LinkedHashMap<String, Object>();
        map.put("item", new Item("T <b>", Status.IN_PROGRESS, Optional.empty(), List.of(1L)));
        map.put("none", null);

        assertEquals("{\"item\":{\"title\":\"T <b>\",\"status\":\"in-progress\",\"note\":null,\"sizes\":[1]},\"none\":null}",
                json.write(map));
    }

    @Test
    void prettyIndentsByTwo() {
        assertEquals("{\n  \"a\": [\n    1\n  ]\n}", json.writePretty(Map.of("a", List.of(1))));
    }

    @Test
    void writesAngleBracketsAndAmpersandsPlainly() {
        var text = "agent:<role> & <next part>";

        assertEquals("{\"d\":\"" + text + "\"}", json.write(Map.of("d", text)));
        assertEquals("{\n  \"d\": \"" + text + "\"\n}", json.writePretty(Map.of("d", text)));
    }
}
