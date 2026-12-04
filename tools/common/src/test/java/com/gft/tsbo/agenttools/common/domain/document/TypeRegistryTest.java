package com.gft.tsbo.agenttools.common.domain.document;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.domain.document.TypeRegistry.SchemaFile;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class TypeRegistryTest {

    private static final Map<String, Object> COMMON = Map.of(
            "properties", Map.of(
                    "id", Map.of("type", "string"),
                    "type", Map.of("type", "string"),
                    "title", Map.of("type", "string"),
                    "refs", Map.of("type", "array", "items", Map.of("type", "object")),
                    "evidence", Map.of("type", "array")),
            "required", List.of("id", "type", "title"));

    private static final Map<String, Object> DEFS = Map.of(
            "$defs", Map.of("confidence", Map.of("type", "string", "enum", List.of("observed", "inferred"))));

    private static final Set<String> INSTALLED = Set.of("at-doc", "at-task");

    private static final Map<String, Object> NOTE = Map.of(
            "x-prefix", "NOTE",
            "x-owner", "at-doc",
            "properties", Map.of("confidence", Map.of("$ref", "#/$defs/confidence")),
            "x-rels", Map.of("explains", Map.of("description", "what it explains", "targets", List.of("spec"))));

    private static final Map<String, Object> SPEC = Map.of("x-prefix", "SPEC", "x-owner", "at-doc");

    private static List<SchemaFile> builtIns() {
        var files = new ArrayList<SchemaFile>();
        files.add(new SchemaFile("document.schema.json", true, COMMON));
        files.add(new SchemaFile("defs.schema.json", true, DEFS));
        files.add(new SchemaFile("note.schema.json", true, NOTE));
        files.add(new SchemaFile("spec.schema.json", true, SPEC));
        return files;
    }

    private static List<String> loadErrors(SchemaFile... extra) {
        var files = builtIns();
        files.addAll(List.of(extra));
        return assertThrows(TypeLoadException.class, () -> TypeRegistry.build(files, INSTALLED)).violations();
    }

    private static Map<String, Object> note(Object... pairs) {
        var fm = new LinkedHashMap<String, Object>();
        fm.put("id", "NOTE-01JDXK3R5Q8MZ7T2V9W4C6B0NA");
        fm.put("type", "note");
        fm.put("title", "t");
        for (int i = 0; i < pairs.length; i += 2) {
            fm.put((String) pairs[i], pairs[i + 1]);
        }
        return fm;
    }

    @Nested
    class Loading {

        @Test
        void mergesCommonFieldsTypeFieldsAndSharedDefinitions() {
            var note = TypeRegistry.build(builtIns(), INSTALLED).type("note").orElseThrow();
            assertEquals("NOTE", note.prefix());
            assertTrue(note.declares("title"));
            assertEquals(List.of("observed", "inferred"), note.schema().properties().get("confidence").enumValues());
            assertEquals(List.of("document.schema.json", "note.schema.json"), note.sources());
        }

        @Test
        void typeExtensionsAddOptionalFieldsAndRels() {
            var files = builtIns();
            files.add(new SchemaFile("note.ext-review.schema.json", false, Map.of(
                    "properties", Map.of("reviewer", Map.of("type", "string")),
                    "x-rels", Map.of("cites", Map.of("description", "cites")))));
            var note = TypeRegistry.build(files, INSTALLED).type("note").orElseThrow();
            assertTrue(note.declares("reviewer"));
            assertTrue(note.allowsRel("cites"));
            assertTrue(note.allowsRel("depends-on"));
        }

        @Test
        void aWorkspaceMayNotAlterABuiltInType() {
            var errors = loadErrors(new SchemaFile("note.schema.json", false, NOTE));
            assertTrue(errors.get(0).contains("may not alter a built-in type"), errors.toString());
        }

        @Test
        void anExtensionMayNotRedefineFieldsOrRequireThem() {
            var errors = loadErrors(new SchemaFile("note.ext-x.schema.json", false, Map.of(
                    "properties", Map.of("title", Map.of("type", "integer")), "required", List.of("title"))));
            assertEquals(2, errors.size(), errors.toString());
        }

        @Test
        void twoExtensionsMayNotDeclareTheSameField() {
            var field = Map.<String, Object>of("properties", Map.of("extra", Map.of("type", "string")));
            var errors = loadErrors(new SchemaFile("note.ext-a.schema.json", false, field),
                    new SchemaFile("note.ext-b.schema.json", false, field));
            assertTrue(errors.get(0).contains("also declared by note.ext-a.schema.json"), errors.toString());
        }

        @Test
        void aTypeNamesItsOwnerAndAnExtensionTakesIt() {
            var files = builtIns();
            files.add(new SchemaFile("task.schema.json", true, Map.of("x-prefix", "T", "x-owner", "at-task")));
            files.add(new SchemaFile("note.ext-review.schema.json", false, Map.of(
                    "properties", Map.of("reviewer", Map.of("type", "string")))));
            var registry = TypeRegistry.build(files, INSTALLED);
            assertEquals(Optional.of("at-task"), registry.owner("task"));
            assertEquals(Optional.of("at-doc"), registry.owner("note"));
            assertEquals(List.of("task"), registry.ownedBy("at-task").stream().map(DocumentType::name).toList());
        }

        @Test
        void aWorkspaceTypeWithoutOwnerBelongsToAtDoc() {
            var files = builtIns();
            files.add(new SchemaFile("memo.schema.json", false, Map.of("x-prefix", "MEMO")));
            assertEquals(Optional.of("at-doc"), TypeRegistry.build(files, INSTALLED).owner("memo"));
        }

        @Test
        void aBuiltInTypeMustNameItsOwner() {
            var errors = loadErrors(new SchemaFile("memo.schema.json", true, Map.of("x-prefix", "MEMO")));
            assertTrue(errors.get(0).contains("x-owner must name the executable"), errors.toString());
        }

        @Test
        void anOwnerThatIsNotInstalledIsRefused() {
            var errors = loadErrors(new SchemaFile("run.schema.json", true, Map.of("x-prefix", "RUN",
                    "x-owner", "at-prompt-runner")));
            assertEquals(List.of("run.schema.json: x-owner 'at-prompt-runner' is not installed; no Tool declares "
                    + "that executable."), errors);
        }

        @Test
        void aWorkspaceTypeMayNameOnlyAtDoc() {
            var errors = loadErrors(new SchemaFile("memo.schema.json", false, Map.of("x-prefix", "MEMO",
                    "x-owner", "at-task")));
            assertTrue(errors.get(0).contains("only at-doc stores Workspace types"), errors.toString());
        }

        @Test
        void anExtensionMayNotSetAnOwner() {
            var errors = loadErrors(new SchemaFile("note.ext-x.schema.json", false, Map.of("x-owner", "at-doc")));
            assertTrue(errors.get(0).contains("a Type Extension may not set x-owner"), errors.toString());
        }

        @Test
        void prefixesAreUniqueAndExtensionsNeedTheirType() {
            var errors = loadErrors(new SchemaFile("memo.schema.json", false, Map.of("x-prefix", "NOTE")),
                    new SchemaFile("nope.ext-x.schema.json", false, Map.of()));
            assertEquals(2, errors.size(), errors.toString());
        }

        private static SchemaFile memo(String requiredFrom, boolean withStatus) {
            var properties = new LinkedHashMap<String, Object>();
            if (withStatus) {
                properties.put("status", Map.of("type", "string", "enum", List.of("draft", "review")));
            }
            properties.put("sources", Map.of("type", "array", "x-required-from", requiredFrom));
            return new SchemaFile("memo.schema.json", false, Map.of("x-prefix", "MEMO", "properties", properties));
        }

        @Test
        void requiredFromNamesAStatusOfTheType() {
            var files = builtIns();
            files.add(memo("review", true));
            assertEquals("review", TypeRegistry.build(files, INSTALLED).type("memo").orElseThrow().schema()
                    .properties().get("sources").requiredFrom());
        }

        @Test
        void requiredFromOutsideTheStatusEnumIsRefused() {
            assertEquals(List.of("memo.schema.json: field 'sources' has x-required-from 'approved', which is not "
                    + "one of the statuses [draft, review]."), loadErrors(memo("approved", true)));
            assertEquals(List.of("memo.schema.json: field 'sources' has x-required-from 'review', but the type "
                    + "has no status enum."), loadErrors(memo("review", false)));
        }

        @Test
        void tellsTheCommonFieldsFromTheTypesOwn() {
            var registry = TypeRegistry.build(builtIns(), INSTALLED);
            assertTrue(registry.isCommonField("refs"));
            assertTrue(!registry.isCommonField("confidence"));
        }
    }

    @Nested
    class Checking {

        private final TypeRegistry registry = TypeRegistry.build(builtIns(), INSTALLED);

        @Test
        void aConformingFrontmatterPasses() {
            assertEquals(List.of(), registry.check(note("confidence", "observed")));
        }

        @Test
        void theSchemaIsClosed() {
            var violations = registry.check(note("colour", "blue"));
            assertEquals(1, violations.size());
            assertTrue(violations.get(0).startsWith("frontmatter.colour is not a field of type 'note'"));
        }

        @Test
        void typesEnumsAndRequiredFieldsAreChecked() {
            var fm = note("confidence", "guessed");
            fm.remove("title");
            assertEquals(2, registry.check(fm).size(), registry.check(fm).toString());
        }

        @Test
        void relsMustBeBuiltInOrDeclaredAndPointAtTheirTargets() {
            var refs = List.of(
                    Map.of("id", "SPEC-0001", "rel", "explains"),
                    Map.of("id", "NOTE-0002", "rel", "explains"),
                    Map.of("id", "NOTE-0003", "rel", "invents"),
                    Map.of("id", "NOTE-0004", "rel", "depends-on"));
            var violations = registry.check(note("refs", refs));
            assertEquals(2, violations.size(), violations.toString());
            assertTrue(violations.get(0).contains("may only point to [spec]"));
            assertTrue(violations.get(1).contains("'invents' is neither built in nor declared"));
        }

        @Test
        void namesAreUniqueAcrossRefsAndEvidence() {
            var violations = registry.check(note(
                    "refs", List.of(Map.of("id", "SPEC-0001", "rel", "depends-on", "name", "x")),
                    "evidence", List.of(Map.of("path", "a.c", "name", "x"))));
            assertEquals(1, violations.size(), violations.toString());
        }

        @Test
        void anUnknownTypeIsReported() {
            assertEquals(List.of("frontmatter.type 'memo' is not a known Document Type."),
                    registry.check(Map.of("type", "memo")));
        }
    }

    @Nested
    class Prefixes {

        private final TypeRegistry registry = TypeRegistry.build(builtIns(), INSTALLED);

        @Test
        void theTypePrefixOfADocumentIdOrAHandle() {
            assertEquals(Optional.of("NOTE"), TypeRegistry.prefixOf("NOTE-01JDXK3R5Q8MZ7T2V9W4C6B0NA"));
            assertEquals(Optional.of("SPEC"), TypeRegistry.prefixOf("SPEC-0007"));
            assertEquals(Optional.empty(), TypeRegistry.prefixOf("spec-0007"));
            assertEquals(Optional.empty(), TypeRegistry.prefixOf("no handle"));
        }

        @Test
        void theTypeAnIdOrHandleNamesByItsPrefix() {
            assertEquals("spec", registry.typeOf("SPEC-0007").map(DocumentType::name).orElseThrow());
            assertEquals("note", registry.typeOf("NOTE-01JDXK3R5Q8MZ7T2V9W4C6B0NA").map(DocumentType::name)
                    .orElseThrow());
            assertEquals(Optional.empty(), registry.typeOf("NOPE-0001"));
            assertEquals(Optional.empty(), registry.typeOf("no handle"));
        }
    }
}
