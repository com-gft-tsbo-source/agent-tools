package com.gft.tsbo.agenttools.facts.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.gft.tsbo.agenttools.common.domain.contract.SchemaTrees;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class KindRegistryTest {

    private static final String HASH = "sha256:" + "0".repeat(64);
    private final KindRegistry kinds = new KindRegistry(Map.of("here", new Extractor("test", "1", List.of(
            new Kind("file", false, "", SchemaTrees.toSchema(Map.of("type", "object", "properties",
                    Map.of("size", Map.of("type", "integer")))), List.of(), List.of()),
            new Kind("directory", false, "", null, List.of(), List.of()),
            new Kind("contains", true, "", null, List.of("directory"), List.of("file"))))));

    @Test
    void factsThatKeepTheRulesPass() {
        assertEquals(List.of(), check(List.of(entity("file:a", "file", HASH), entity("directory:d", "directory",
                null)), List.of(relation("contains", "directory:d", "file:a"))));
    }

    @Test
    void everyBrokenRuleIsNamed() {
        var file = entity("file:a", "file", HASH);
        only("Entity 'table:t': 'table' is no declared entity kind.", entity("table:t", "table", HASH));
        only("Entity 'contains:c': 'contains' is no declared entity kind.", entity("contains:c", "contains", HASH));
        only("Entity 'a': the id must be 'file:<key>'.", entity("a", "file", HASH));
        only("Entity 'file:a' is given twice.", file, file);
        only("Entity 'file:a': hash must be 'sha256:<hex>', not 'null'.", entity("file:a", "file", null));
        only("Entity 'directory:d': a directory has no hash.", entity("directory:d", "directory", HASH));
        only("Entity 'file:a': lines '3-1' is no line range of a file.", new Entity("file:a", "file", "a",
                new Location("a", "3-1", HASH), "test@1", Map.of()));
        only("Entity 'file:a': attrs.size must be an integer, not the string \"big\".", new Entity("file:a", "file",
                "a", new Location("a", null, HASH), "test@1", Map.of("size", "big")));

        var at = "Relation 'contains' from 'file:a' to 'file:b': ";
        assertEquals(List.of(at + "'from' must be of kind directory, not file.",
                at + "the Scan has no entity 'file:b'."),
                check(List.of(file), List.of(relation("contains", "file:a", "file:b"))));
        assertEquals(List.of("Relation 'file' from 'file:a' to 'file:a': 'file' is no declared relation kind."),
                check(List.of(file), List.of(relation("file", "file:a", "file:a"))));
    }

    private List<String> check(List<Entity> entities, List<Relation> relations) {
        return kinds.check(entities, relations).stream().map(KindRegistry.Violation::message).toList();
    }

    private void only(String violation, Entity... entities) {
        assertEquals(List.of(violation), check(List.of(entities), List.of()));
    }

    private static Entity entity(String id, String kind, String hash) {
        return new Entity(id, kind, "a", new Location("a", null, hash), "test@1", Map.of());
    }

    private static Relation relation(String kind, String from, String to) {
        return new Relation(kind, from, to, null, "test@1", Map.of());
    }
}
