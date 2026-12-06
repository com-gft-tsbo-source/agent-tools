package com.gft.tsbo.agenttools.common.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.adapter.json.GsonJsonCodec;
import com.gft.tsbo.agenttools.common.adapter.system.NioTextFiles;
import com.gft.tsbo.agenttools.common.domain.Workspace;
import com.gft.tsbo.agenttools.common.domain.document.DocumentType;
import com.gft.tsbo.agenttools.common.domain.document.TypeLoadException;
import com.gft.tsbo.agenttools.common.domain.document.TypeRegistry;
import com.gft.tsbo.agenttools.common.testing.FakeEnvironment;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The schemas shipped in {@code types/} load without conflicts, Finding Kinds included. */
class BuiltInTypesTest {

    /** The executables of the Tools that own the built-in types. */
    static final Set<String> OWNERS = Set.of("at-doc", "at-task", "at-prompt-runner", "at-roadmap");

    private static TypeRegistry load(Optional<Workspace> workspace) {
        return new LoadTypes(new NioTextFiles(), new GsonJsonCodec())
                .load(Optional.of(FakeEnvironment.repositoryRoot()), workspace, OWNERS);
    }

    @Test
    void theFifteenBuiltInTypesLoad() {
        var registry = load(Optional.empty());
        assertEquals(Set.of("brief", "analysis", "spec", "adr", "transformation-plan", "group", "task", "set",
                        "loop", "finding", "review-report", "run", "map", "ticket", "research-note"),
                registry.types().stream().map(DocumentType::name).collect(Collectors.toSet()));
        assertEquals("T", registry.type("task").orElseThrow().prefix());
        assertEquals(Set.of("note", "quality-check"), registry.findingKinds().names());
    }

    @Test
    void eachBuiltInTypeNamesTheExecutableOfItsStore() {
        var registry = load(Optional.empty());
        assertEquals(Map.ofEntries(Map.entry("brief", "at-doc"), Map.entry("analysis", "at-doc"),
                        Map.entry("spec", "at-doc"), Map.entry("adr", "at-doc"),
                        Map.entry("transformation-plan", "at-doc"), Map.entry("finding", "at-doc"),
                        Map.entry("review-report", "at-doc"), Map.entry("research-note", "at-doc"),
                        Map.entry("group", "at-task"),
                        Map.entry("task", "at-task"), Map.entry("set", "at-task"), Map.entry("map", "at-roadmap"),
                        Map.entry("ticket", "at-roadmap")),
                registry.types().stream().filter(t -> !Set.of("loop", "run").contains(t.name()))
                        .collect(Collectors.toMap(DocumentType::name, DocumentType::owner)));
        assertEquals(Optional.of("at-task"), registry.owner("loop"));
        assertEquals(Optional.of("at-prompt-runner"), registry.owner("run"));
    }

    @Test
    void aTicketDeclaresItsMapAndTheTicketsItAmends() {
        var ticket = load(Optional.empty()).type("ticket").orElseThrow();
        assertEquals("MAP", load(Optional.empty()).type("map").orElseThrow().prefix());
        assertEquals("TICKET", ticket.prefix());
        assertEquals(List.of("map"), ticket.rels().get("part-of").targets());
        assertEquals(List.of("ticket"), ticket.rels().get("amends").targets());
    }

    @Test
    void anUninstalledOwnerRefusesTheTypes() {
        var e = assertThrows(TypeLoadException.class, () -> new LoadTypes(new NioTextFiles(), new GsonJsonCodec())
                .load(Optional.of(FakeEnvironment.repositoryRoot()), Optional.empty(), Set.of("at-doc", "at-task",
                        "at-roadmap")));
        assertEquals(List.of("run.schema.json: x-owner 'at-prompt-runner' is not installed; no Tool declares that "
                + "executable."), e.violations());
    }

    @Test
    void aNoteFindingHasNoItems() {
        var kinds = load(Optional.empty()).findingKinds();
        assertEquals(List.of(), kinds.check(Map.of("kind", "note"), "note"));
        var violations = kinds.check(Map.of("kind", "note", "items",
                List.of(Map.of("key", "k", "confidence", "observed"))), "note");
        assertEquals(1, violations.size(), violations.toString());
    }

    @Test
    void aWorkspaceKindChecksKeysFieldsAndEvidenceNames(@TempDir Path dir) throws IOException {
        var workspace = new Workspace(dir);
        Files.createDirectories(workspace.types());
        Files.writeString(workspace.types().resolve("finding.kind-module.schema.json"), """
                {"x-key": {"pattern": "module:.+"},
                 "properties": {"responsibility": {"type": "string"}}, "required": ["responsibility"]}
                """);
        var kinds = load(Optional.of(workspace)).findingKinds();
        var good = Map.of("key", "module:a", "confidence", "observed", "responsibility", "r", "evidence", List.of("e"));
        var finding = Map.of("kind", "module", "evidence", List.of(Map.of("name", "e", "path", "a.c")),
                "items", List.of(good));
        assertEquals(List.of(), kinds.check(finding, "module"));

        var bad = Map.of("kind", "module", "items", List.of(
                Map.of("key", "x", "confidence", "observed", "responsibility", "r", "colour", "red"),
                Map.of("key", "x", "confidence", "sure", "evidence", List.of("nowhere"))));
        var violations = kinds.check(bad, "note");
        // wrong kind, bad key pattern (twice), unknown field, duplicate key, confidence enum,
        // missing responsibility, unknown evidence name
        assertEquals(8, violations.size(), String.join("\n", violations));
        assertTrue(violations.get(0).contains("expects 'note'"));

        var tree = kinds.kind("module").orElseThrow().itemTree();
        assertEquals(List.of("key", "confidence", "evidence", "responsibility"),
                List.copyOf(((Map<?, ?>) tree.get("properties")).keySet()));
        assertEquals(List.of("key", "confidence", "responsibility"), tree.get("required"));
        assertEquals(Map.of("pattern", "module:.+"), tree.get("x-key"));
        assertEquals(false, tree.get("additionalProperties"));
    }

    @Test
    void aWorkspaceKindWithAnUnknownMergeRuleDoesNotLoad(@TempDir Path dir) throws IOException {
        var workspace = new Workspace(dir);
        Files.createDirectories(workspace.types());
        Files.writeString(workspace.types().resolve("finding.kind-module.schema.json"), """
                {"properties": {"r": {"type": "string", "x-merge": "r"}}}
                """);

        var e = assertThrows(TypeLoadException.class, () -> load(Optional.of(workspace)));
        assertEquals(List.of("finding.kind-module.schema.json: x-merge of 'r' must be one of "
                + "[union, same, max, min, first]."), e.violations());
    }
}
