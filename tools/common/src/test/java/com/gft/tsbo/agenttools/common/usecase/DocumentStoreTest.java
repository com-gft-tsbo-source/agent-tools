package com.gft.tsbo.agenttools.common.usecase;

import java.util.function.Function;
import java.util.Set;
import com.gft.tsbo.agenttools.common.port.References.Resolution;
import com.gft.tsbo.agenttools.common.port.References;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.adapter.json.GsonJsonCodec;
import com.gft.tsbo.agenttools.common.adapter.markdown.CommonmarkMarkdownParser;
import com.gft.tsbo.agenttools.common.adapter.system.NioTextFiles;
import com.gft.tsbo.agenttools.common.adapter.yaml.SnakeYamlCodec;
import com.gft.tsbo.agenttools.common.domain.Document;
import com.gft.tsbo.agenttools.common.domain.ExitCode;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.Workspace;
import com.gft.tsbo.agenttools.common.domain.document.DocumentIssue;
import com.gft.tsbo.agenttools.common.domain.document.DocumentIssue.Severity;
import com.gft.tsbo.agenttools.common.domain.document.Handle;
import com.gft.tsbo.agenttools.common.domain.document.LinkDefinitions;
import com.gft.tsbo.agenttools.common.domain.document.Pins;
import com.gft.tsbo.agenttools.common.testing.FakeEnvironment;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore.NewDocument;
import java.io.IOException;
import java.nio.file.FileSystemException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DocumentStoreTest {

    private static final String NOTE_TYPE = """
            {"x-prefix": "NOTE", "x-owner": "at-notes", "properties": {"status": {"$ref": "#/$defs/lifecycle-status"},
             "summary": {"type": "string"}}}
            """;

    /** A type of another Tool's store, which the test's {@link #references} answer for. */
    private static final String MEMO_TYPE = """
            {"x-prefix": "MEMO", "x-owner": "at-memos"}
            """;

    @TempDir
    Path dir;

    private Workspace workspace;
    private Path installation;
    private NioTextFiles files = new NioTextFiles();
    private final DocumentCodec codec = new DocumentCodec(new SnakeYamlCodec(), new CommonmarkMarkdownParser());
    private final GsonJsonCodec json = new GsonJsonCodec();
    private final Clock clock = Clock.fixed(Instant.parse("2026-11-11T09:00:00Z"), ZoneOffset.UTC);
    /** The test Tool's policy: frozen once no longer a draft, no rules of its own. */
    private StorePolicy policy = new StorePolicy(StorePolicy.STORE_FIELDS,
            fm -> !"draft".equals(fm.get("status")), (stored, frozen) -> List.of(), Set.of("at-notes"));
    /** The store's own refs as it answers them; at-memos knows MEMO-0001 and echoes MEMO-0002 as a Stub Owner. */
    private final Function<References, References> references = own -> refs -> {
        var mine = own.resolve(refs.stream().filter(r -> !r.startsWith("MEMO")).toList());
        var out = new LinkedHashMap<String, Resolution>();
        for (var ref : refs) {
            out.put(ref, switch (ref) {
                case "MEMO-0001", "MEMO-01M7MR02CTYGYD04HCNCK2QAZX" -> new Resolution(ref,
                        "MEMO-01M7MR02CTYGYD04HCNCK2QAZX", "MEMO-0001", "memo", "A memo", "draft", 3L);
                case "MEMO-0002" -> Resolution.stub(ref, "memo");
                default -> mine.getOrDefault(ref, Resolution.missing(ref));
            });
        }
        return out;
    };

    @BeforeEach
    void setUp() throws IOException {
        workspace = new Workspace(Files.createDirectories(dir.resolve("ws")));
        Files.createDirectories(workspace.marker());
        installation = Files.createDirectories(dir.resolve("dist/types")).getParent();
        var repoTypes = FakeEnvironment.repositoryRoot().resolve("types");
        for (var name : List.of("document.schema.json", "defs.schema.json")) {
            Files.copy(repoTypes.resolve(name), installation.resolve("types").resolve(name));
        }
        Files.writeString(installation.resolve("types/note.schema.json"), NOTE_TYPE);
        Files.writeString(installation.resolve("types/memo.schema.json"), MEMO_TYPE);
        Files.writeString(workspace.root().resolve("legacy.c"), "int a;\nint b;\nint c;\n");
    }

    private DocumentStore store() {
        var types = new LoadTypes(files, json).load(Optional.of(installation), Optional.of(workspace),
                Set.of("at-notes", "at-memos"));
        return new DocumentStore(workspace, "notes", List.of(workspace.root().resolve("notes")), policy, files, codec,
                json, types, clock, new Random(3), references);
    }

    private static NewDocument note(String title, List<Map<String, Object>> refs, Map<String, Object> fields,
            String body, Path directory) {
        return new NewDocument("note", title, "draft", "human:tester", null, refs, fields, body, directory);
    }

    private DocumentStore.Stored createNote(DocumentStore store, String title) {
        return store.create(note(title, List.of(), Map.of(), "Body.\n", workspace.root().resolve("notes")));
    }

    @Nested
    class Creating {

        @Test
        void assignsIdentityRevisionTimestampsAndAFileName() throws IOException {
            var stored = createNote(store(), "First Note!");
            var fm = stored.document().frontmatter();
            assertEquals("NOTE-0001", fm.get("handle"));
            assertTrue(String.valueOf(fm.get("id")).matches("NOTE-[0-9A-Z]{26}"));
            assertEquals(1L, fm.get("revision"));
            assertEquals("2026-11-11T09:00:00.000000000Z", fm.get("created"));
            assertEquals("notes/NOTE-0001-first-note.md", stored.entry().path());
            var onDisk = codec.parse(Files.readString(workspace.root().resolve(stored.entry().path())));
            assertEquals(List.of("id", "handle", "type", "title", "status", "revision", "content-revision", "created",
                    "updated", "author", "refs"),List.copyOf(onDisk.frontmatter().keySet()));
        }

        @Test
        void normalisesHandlesInRefsAndGeneratesLinkDefinitions() {
            var store = store();
            var first = createNote(store, "First");
            var second = store.create(note("Second",
                    List.of(Map.of("id", "NOTE-0001", "rel", "derives-from", "name", "first")),
                    Map.of(), "Builds on [the first note][first].\n", workspace.root().resolve("notes")));
            var ref = ((List<?>) second.document().frontmatter().get("refs")).get(0);
            assertEquals(Map.of("id", first.entry().id().toString(), "rel", "derives-from", "handle", "NOTE-0001",
                    "name", "first", "revision", 1L), ref);
            assertEquals(List.of("id", "rel", "handle", "name", "revision"), List.copyOf(((Map<?, ?>) ref).keySet()));
            assertTrue(second.document().body().endsWith(LinkDefinitions.MARKER
                    + "\n[first]: <NOTE-0001-first.md> \"NOTE-0001\"\n"), second.document().body());
        }

        @Test
        void writesRefsIntoOtherStoresWithTheirHandleAndKeepsWhatDoesNotResolve() {
            var stored = store().create(note("Refs", List.of(
                            Map.of("id", "MEMO-01M7MR02CTYGYD04HCNCK2QAZX", "rel", "depends-on"),
                            Map.of("id", "MEMO-0001", "rel", "derives-from"),
                            Map.of("id", "MEMO-0002", "rel", "depends-on"),
                            Map.of("id", "MEMO-0009", "rel", "depends-on")),
                    Map.of(), "Body.\n", workspace.root().resolve("notes")));
            assertEquals(List.of(
                            Map.of("id", "MEMO-01M7MR02CTYGYD04HCNCK2QAZX", "rel", "depends-on", "handle", "MEMO-0001"),
                            Map.of("id", "MEMO-01M7MR02CTYGYD04HCNCK2QAZX", "rel", "derives-from", "handle", "MEMO-0001"),
                            Map.of("id", "MEMO-0002", "rel", "depends-on"),
                            Map.of("id", "MEMO-0009", "rel", "depends-on")),
                    stored.document().frontmatter().get("refs"));
        }

        @Test
        void keepsOnlyTheTypesItsToolOwns() {
            var e = assertThrows(ToolException.class, () -> store().create(new NewDocument("memo", "M", "draft",
                    "human:tester", null, List.of(), Map.of(), "", workspace.root().resolve("notes"))));
            assertEquals("A memo is kept by at-memos, not by this store.", e.problem().detail());
        }

        @Test
        void fillsEvidenceHashesAndLinksToTheLines() {
            var stored = store().create(note("Anchored", List.of(),
                    Map.of("evidence", List.of(Map.of("name", "b", "path", "legacy.c", "lines", 2))),
                    "See [b][b].\n", workspace.root().resolve("notes")));
            var anchor = (Map<?, ?>) ((List<?>) stored.document().frontmatter().get("evidence")).get(0);
            assertEquals("2", anchor.get("lines"));
            assertTrue(String.valueOf(anchor.get("hash")).startsWith("sha256:"));
            assertTrue(stored.document().body().contains("[b]: <../legacy.c#L2> \"legacy.c lines 2\""));
        }

        @Test
        void rejectsWhatBreaksTheTypeRules() {
            var e = assertThrows(ToolException.class, () -> store().create(note("Bad", List.of(),
                    Map.of("colour", "blue", "evidence", List.of(Map.of("path", "missing.c"))),
                    "Cites [nothing][nowhere].\n", workspace.root().resolve("notes"))));
            assertEquals(ExitCode.REJECTED, e.problem().exit());
            assertEquals(3, ((List<?>) e.problem().extensions().get("violations")).size(),
                    e.problem().extensions().toString());
        }
    }

    @Nested
    class Updating {

        @Test
        void raisesTheRevisionAndKeepsIdentity() {
            var store = store();
            var created = createNote(store, "Note");
            var updated = store.update("NOTE-0001", 1, doc -> withField(doc, "summary", "short"));
            assertEquals(2L, updated.document().frontmatter().get("revision"));
            assertEquals(created.entry().id(), updated.entry().id());
            assertEquals("short", store.read(created.entry().id().toString()).document().frontmatter()
                    .get("summary"));
        }

        @Test
        void aStaleRevisionIsAConflict() {
            var store = store();
            createNote(store, "Note");
            var e = assertThrows(ToolException.class, () -> store.update("NOTE-0001", 7, doc -> doc));
            assertEquals(ExitCode.CONFLICT, e.problem().exit());
            assertEquals(1L, e.problem().extensions().get("revision"));
        }

        private DocumentStore.Change summary(String handle, long revision, String field) {
            return new DocumentStore.Change(handle, revision, doc -> withField(doc, field, "short"));
        }

        @Test
        void severalAreWrittenAtOnce() {
            var store = store();
            createNote(store, "One");
            createNote(store, "Two");
            var updated = store.updateAll(List.of(summary("NOTE-0001", 1, "summary"),
                    summary("NOTE-0002", 1, "summary")));
            assertEquals(List.of(2L, 2L), updated.stream().map(DocumentStore.Stored::revision).toList());
            assertEquals("short", store.read("NOTE-0002").document().frontmatter().get("summary"));
            assertEquals(List.of(), store().updateAll(List.of()));
        }

        @Test
        void noneOfSeveralIsWrittenWhenOneIsRefused() {
            var store = store();
            createNote(store, "One");
            createNote(store, "Two");
            assertThrows(ToolException.class, () -> store.updateAll(List.of(summary("NOTE-0001", 1, "summary"),
                    summary("NOTE-0002", 7, "summary"))));
            assertThrows(ToolException.class, () -> store.updateAll(List.of(summary("NOTE-0001", 1, "summary"),
                    summary("NOTE-0002", 1, "colour"))));
            assertEquals(1L, store.read("NOTE-0001").revision());
        }

        @Test
        void anUnknownDocumentIsNotFound() {
            var e = assertThrows(ToolException.class, () -> store().read("NOTE-0009"));
            assertEquals(ExitCode.NOT_FOUND, e.problem().exit());
        }
    }

    @Nested
    class Deleting {

        @Test
        void removesFileAndEntryAndRetiresTheHandleForGood() throws IOException {
            var store = store();
            createNote(store, "One");
            var two = createNote(store, "Two");
            store.delete("NOTE-0002", "human:tester");
            assertFalse(Files.exists(workspace.root().resolve(two.entry().path())));
            assertTrue(store.index().find("NOTE-0002").isEmpty());
            assertEquals(List.of(new Handle("NOTE", 2)), store.retired());
            assertTrue(Files.readString(workspace.retired("notes")).contains("\"by\":\"human:tester\""));

            assertEquals("NOTE-0003", createNote(store, "Three").entry().handle().toString());
            store().reindex();
            assertEquals("NOTE-0004", createNote(store(), "Four").entry().handle().toString());
            assertThrows(IllegalArgumentException.class, () -> store().create(note("Reused", List.of(), Map.of(),
                    "", workspace.root().resolve("notes")), new Handle("NOTE", 2)));
        }
    }

    @Nested
    class CreatingSeveral {

        private DocumentStore.Creation creation(String title, String handle, List<Map<String, Object>> refs,
                Map<String, Object> fields) {
            var document = new NewDocument("note", title, "approved", "human:writer", null, refs, fields, "Body.\n",
                    workspace.root().resolve("notes"), "2026-11-10T00:00:00Z");
            return new DocumentStore.Creation(document, Handle.parse(handle).orElseThrow());
        }

        @Test
        void writesAllUnderTheirHandlesKeepingCreatedAndResolvingRefsAmongThem() throws IOException {
            var store = store();
            var written = store.createAll(List.of(
                    creation("Second", "NOTE-0007", List.of(Map.of("id", "NOTE-0003", "rel", "depends-on",
                            "name", "first")), Map.of()),
                    creation("First", "NOTE-0003", List.of(), Map.of())));
            assertEquals(List.of("NOTE-0007", "NOTE-0003"), written.stream()
                    .map(s -> s.entry().handle().toString()).toList());
            var second = written.get(0).document().frontmatter();
            assertEquals("2026-11-10T00:00:00Z", second.get("created"));
            assertEquals("2026-11-11T09:00:00.000000000Z", second.get("updated"));
            assertEquals("approved", second.get("status"));
            assertEquals(1L, second.get("revision"));
            var ref = (Map<?, ?>) ((List<?>) second.get("refs")).get(0);
            assertEquals(written.get(1).entry().id().toString(), ref.get("id"));
            assertTrue(written.get(0).document().body().contains("[first]: <NOTE-0003-first.md> \"NOTE-0003\""));
            assertTrue(Files.exists(workspace.root().resolve("notes/NOTE-0003-first.md")));
            assertEquals(2, store().reindex().index().entries().size());
        }

        @Test
        void writesNoneWhenOneBreaksTheRulesAndReportsEachByHandle() {
            var store = store();
            var creations = List.of(creation("Good", "NOTE-0001", List.of(), Map.of()),
                    creation("Bad", "NOTE-0002", List.of(), Map.of("colour", "blue")));
            var violations = store.check(creations);
            assertEquals(List.of(), violations.get(0));
            assertEquals(1, violations.get(1).size(), violations.toString());

            var e = assertThrows(ToolException.class, () -> store.createAll(creations));
            assertEquals(ExitCode.REJECTED, e.problem().exit());
            var documents = (List<?>) e.problem().extensions().get("documents");
            assertEquals(1, documents.size());
            assertEquals("NOTE-0002", ((Map<?, ?>) documents.get(0)).get("handle"));
            assertFalse(Files.exists(workspace.root().resolve("notes")));
            assertTrue(store.index().entries().isEmpty());
        }

        @Test
        void aTakenOrDoubledHandleIsAViolation() {
            var store = store();
            createNote(store, "One");
            var violations = store.check(List.of(creation("A", "NOTE-0001", List.of(), Map.of()),
                    creation("B", "NOTE-0002", List.of(), Map.of()), creation("C", "NOTE-0002", List.of(), Map.of())));
            assertTrue(violations.get(0).get(0).contains("NOTE-0001 is taken"), violations.toString());
            assertEquals(List.of(), violations.get(1));
            assertTrue(violations.get(2).get(0).contains("NOTE-0002 is taken"), violations.toString());
        }

        @Test
        void nextHandleSkipsIndexedRetiredAndClaimedHandles() {
            var store = store();
            createNote(store, "One");
            createNote(store, "Two");
            store.delete("NOTE-0002", "human:tester");
            assertEquals(new Handle("NOTE", 3), store.nextHandle("NOTE", List.of()));
            assertEquals(new Handle("NOTE", 6), store.nextHandle("NOTE", List.of(new Handle("NOTE", 5))));
        }
    }

    @Nested
    class Indexing {

        @Test
        void reindexRebuildsTheIncrementallyMaintainedIndex() throws IOException {
            var store = store();
            createNote(store, "One");
            createNote(store, "Two");
            store.update("NOTE-0001", 1, doc -> withField(doc, "summary", "s"));
            var incremental = store().index().entries().stream().map(e -> e.withWritten(null)).toList();
            Files.delete(workspace.index("notes"));
            var rebuilt = store().reindex();
            assertEquals(List.of(), rebuilt.skipped());
            assertEquals(incremental, List.copyOf(rebuilt.index().entries()));
        }

        @Test
        void everyWriteRecordsTheWrittenStateAndAReindexDropsIt() throws IOException {
            var store = store();
            var one = createNote(store, "One");
            assertEquals(Optional.of(new DocumentStore.HandEdit(false, Map.of())), store().handEdit(one));
            assertEquals(1L, store().index().entries().iterator().next().written().fields().get("revision"));

            store().reindex();

            assertEquals(Optional.empty(), store().handEdit(store().read("NOTE-0001")));
        }

        @Test
        void reindexFillsAMissingHandleIntoTheIndexOnly() throws IOException {
            var stored = createNote(store(), "Note");
            var path = workspace.root().resolve(stored.entry().path());
            Files.writeString(path, Files.readString(path).replace("refs: []", """
                    refs:
                    - {id: MEMO-01M7MR02CTYGYD04HCNCK2QAZX, rel: depends-on}
                    - {id: MEMO-0002, rel: depends-on}"""));
            var file = Files.readString(path);

            store().reindex();

            assertEquals(file, Files.readString(path));
            assertEquals(List.of(Map.of("id", "MEMO-01M7MR02CTYGYD04HCNCK2QAZX", "rel", "depends-on",
                            "handle", "MEMO-0001"), Map.of("id", "MEMO-0002", "rel", "depends-on")),
                    store().index().find("NOTE-0001").orElseThrow().frontmatter().get("refs"));
        }

        @Test
        void aFileOfATypeAnotherToolOwnsIsSkipped() throws IOException {
            var stored = createNote(store(), "Note");
            var path = workspace.root().resolve(stored.entry().path());
            Files.writeString(workspace.root().resolve("notes/MEMO-0003-stray.md"), Files.readString(path)
                    .replace(stored.entry().id().toString(), "MEMO-01JDXK3R5Q8MZ7T2V9W4C6B0Z9")
                    .replace("NOTE-0001", "MEMO-0003").replace("type: note", "type: memo"));

            var skipped = store().reindex().skippedFiles();

            assertEquals(List.of(new DocumentStore.Skipped("notes/MEMO-0003-stray.md",
                    "a memo, which at-memos keeps, not this store.")), skipped);
        }

        @Test
        void aHandEditIsToldApartAndNamesTheToolFieldsItChanged() throws IOException {
            createNote(store(), "One");
            var path = workspace.root().resolve("notes/NOTE-0001-one.md");
            Files.writeString(path, Files.readString(path).replace("title: One", "title: Uno"));
            var store = store();
            store.refresh();

            assertEquals(Optional.of(new DocumentStore.HandEdit(true, Map.of())), store.handEdit(store.read("NOTE-0001")));

            Files.writeString(path, Files.readString(path).replace("status: draft", "status: approved"));
            store.refresh();
            var edit = store.handEdit(store.read("NOTE-0001")).orElseThrow();
            assertEquals(Map.of("status", "draft"), edit.toolFields());
        }

        @Test
        void aFieldThePolicyNamesIsAToolFieldOfItsOwn() throws IOException {
            var fields = new ArrayList<>(StorePolicy.STORE_FIELDS);
            fields.add("summary");
            policy = new StorePolicy(fields, policy.frozen(), policy.lint(), policy.owners());
            store().create(note("One", List.of(), Map.of("summary", "short"), "Body.\n",
                    workspace.root().resolve("notes")));
            var path = workspace.root().resolve("notes/NOTE-0001-one.md");
            Files.writeString(path, Files.readString(path).replace("summary: short", "summary: long"));
            var store = store();
            store.refresh();

            var edit = store.handEdit(store.read("NOTE-0001")).orElseThrow();

            assertEquals(Map.of("summary", "short"), edit.toolFields());
        }

        @Test
        void refreshPicksUpHandEditsNewAndDeletedFiles() throws IOException {
            var store = store();
            createNote(store, "One");
            var two = createNote(store, "Two");
            var onePath = workspace.root().resolve("notes/NOTE-0001-one.md");
            Files.writeString(onePath, Files.readString(onePath).replace("title: One", "title: One edited"));
            var twoPath = workspace.root().resolve(two.entry().path());
            var copy = Files.readString(twoPath);
            Files.delete(twoPath);
            Files.writeString(workspace.root().resolve("notes/NOTE-0002-moved.md"), copy);
            Files.writeString(workspace.root().resolve("notes/stray.md"), "# no frontmatter\n");

            var fresh = store();
            var refreshed = fresh.refresh();

            assertEquals(1, refreshed.skipped().size());
            assertEquals("One edited", fresh.read("NOTE-0001").entry().frontmatter().get("title"));
            assertEquals("notes/NOTE-0002-moved.md", fresh.read("NOTE-0002").entry().path());
            assertTrue(Files.readString(workspace.index("notes")).contains("One edited"));
        }

        @Test
        void refreshRereadsOnlyFilesWhoseSizeOrTimeChanged() throws IOException {
            var store = store();
            createNote(store, "Abc");
            var path = workspace.root().resolve("notes/NOTE-0001-abc.md");
            var time = Files.getLastModifiedTime(path);
            Files.writeString(path, Files.readString(path).replace("title: Abc", "title: Xyz"));
            Files.setLastModifiedTime(path, time);

            var fresh = store();
            fresh.refresh();

            assertEquals("Abc", fresh.read("NOTE-0001").entry().frontmatter().get("title"));
            assertEquals(Files.size(path), fresh.read("NOTE-0001").entry().size());
        }

        @Test
        void theFirstAccessOfAStoreRefreshesItsIndex() throws IOException {
            var store = store();
            createNote(store, "One");
            var two = createNote(store, "Two");
            var onePath = workspace.root().resolve("notes/NOTE-0001-one.md");
            Files.writeString(onePath, Files.readString(onePath).replace("title: One", "title: One edited"));
            Files.delete(workspace.root().resolve(two.entry().path()));

            var fresh = store();

            assertEquals("One edited", fresh.index().find("NOTE-0001").orElseThrow().frontmatter().get("title"));
            assertTrue(fresh.index().find("NOTE-0002").isEmpty());
            assertFalse(Files.readString(workspace.index("notes")).contains("NOTE-0002"));
        }

        @Test
        void aHandleCarriedByAFileFromOutsideIsNotHandedOutAgain() throws IOException {
            var store = store();
            var one = createNote(store, "One");
            var path = workspace.root().resolve(one.entry().path());
            var copy = Files.readString(path).replace(one.entry().id().toString(), "NOTE-01M7AB6T1N7QVQ8BWNKK10AXM5")
                    .replace("NOTE-0001", "NOTE-0002").replace("title: One", "title: Pulled");
            Files.writeString(workspace.root().resolve("notes/NOTE-0002-pulled.md"), copy);

            var created = createNote(store(), "Three");

            assertEquals("NOTE-0003", created.entry().handle().toString());
        }

        @Test
        void filesWithoutIdentityAreSkippedByName() throws IOException {
            Files.createDirectories(workspace.root().resolve("notes"));
            Files.writeString(workspace.root().resolve("notes/stray.md"), "# no frontmatter\n");
            var rebuilt = store().reindex();
            assertEquals(1, rebuilt.skipped().size());
            assertTrue(rebuilt.skipped().get(0).startsWith("notes/stray.md"));
        }

        @Test
        void aSecondFileWithATakenHandleIsSkippedNamingTheFirst() throws IOException {
            var stored = createNote(store(), "One");
            var path = workspace.root().resolve(stored.entry().path());
            Files.writeString(workspace.root().resolve("notes/NOTE-0001-twin.md"), Files.readString(path)
                    .replace(stored.entry().id().toString(), "NOTE-01JDXK3R5Q8MZ7T2V9W4C6B0Z9"));

            var skipped = store().reindex().skippedFiles();

            assertEquals(List.of(new DocumentStore.Skipped("notes/NOTE-0001-twin.md",
                    "duplicate Handle NOTE-0001, also used by notes/NOTE-0001-one.md.")), skipped);
        }
    }

    /** The written state stays in step with the file however other processes and the file system interfere. */
    @Nested
    class KeepingTheWrittenRecord {

        private Optional<DocumentStore.HandEdit> handEditSeenAfresh() {
            var fresh = store();
            return fresh.handEdit(fresh.read("NOTE-0001"));
        }

        @Test
        void aMoveOfTheIndexRefusedForAMomentStillRecordsTheWrite() {
            createNote(store(), "One");
            var index = workspace.index("notes");
            var refusals = new AtomicInteger(2);
            files = new NioTextFiles((source, target) -> {
                if (target.equals(index) && refusals.getAndDecrement() > 0) {
                    throw new FileSystemException(target.toString(), null,
                            "The process cannot access the file because it is being used by another process");
                }
                Files.move(source, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            });

            store().update("NOTE-0001", 1, doc -> withField(doc, "summary", "s"));

            assertEquals(Optional.of(new DocumentStore.HandEdit(false, Map.of())), handEditSeenAfresh());
        }

        @Test
        void aRefreshOfAStoreOpenedBeforeAnotherWroteKeepsTheNewRecord() {
            createNote(store(), "One");
            var stale = store();
            stale.index();
            store().update("NOTE-0001", 1, doc -> withField(doc, "summary", "s"));

            stale.refresh();

            assertEquals(Optional.of(new DocumentStore.HandEdit(false, Map.of())), handEditSeenAfresh());
        }

        @Test
        void aWriteOfAStoreOpenedBeforeAnotherWroteKeepsTheOthersRecord() {
            var store = store();
            createNote(store, "One");
            createNote(store, "Two");
            var stale = store();
            stale.index();
            store().update("NOTE-0001", 1, doc -> withField(doc, "summary", "s"));

            stale.update("NOTE-0002", 1, doc -> withField(doc, "summary", "t"));

            assertEquals(Optional.of(new DocumentStore.HandEdit(false, Map.of())), handEditSeenAfresh());
            assertEquals(2L, store().read("NOTE-0001").revision());
        }

        @Test
        void aHandEditMadeMeanwhileIsStillToldApart() throws IOException {
            var store = store();
            createNote(store, "One");
            createNote(store, "Two");
            var stale = store();
            stale.index();
            var path = workspace.root().resolve("notes/NOTE-0001-one.md");
            Files.writeString(path, Files.readString(path).replace("revision: 1", "revision: 2"));

            stale.update("NOTE-0002", 1, doc -> withField(doc, "summary", "t"));

            assertEquals(Map.of("revision", 1L), handEditSeenAfresh().orElseThrow().toolFields());
        }
    }

    @Nested
    class Linting {

        @Test
        void aChangedAnchorIsAnErrorInADraft() throws IOException {
            var store = store();
            store.create(note("Anchored", List.of(), Map.of("evidence", List.of(Map.of("path", "legacy.c"))),
                    "Body.\n", workspace.root().resolve("notes")));
            Files.writeString(workspace.root().resolve("legacy.c"), "changed\n");
            var issues = store.lint(store.read("NOTE-0001"));
            assertEquals(1, issues.size(), issues.toString());
            assertEquals(Severity.ERROR, issues.get(0).severity());
            assertTrue(issues.get(0).message().startsWith("stale-evidence: legacy.c has changed"));
        }

        @Test
        void aChangedAnchorIsAWarningInADocumentThePolicyCallsFrozen() throws IOException {
            policy = new StorePolicy(StorePolicy.STORE_FIELDS, fm -> true, policy.lint(), policy.owners());
            var store = store();
            store.create(note("Anchored", List.of(), Map.of("evidence", List.of(Map.of("path", "legacy.c"))),
                    "Body.\n", workspace.root().resolve("notes")));
            Files.writeString(workspace.root().resolve("legacy.c"), "changed\n");

            var issues = store.lint(store.read("NOTE-0001"));

            assertEquals(1, issues.size(), issues.toString());
            assertEquals(Severity.WARNING, issues.get(0).severity());
        }

        @Test
        void thePolicysRulesRunAfterTheRefChecksAndBeforeTheAnchors() throws IOException {
            policy = new StorePolicy(StorePolicy.STORE_FIELDS, policy.frozen(), (stored, frozen) -> List.of(
                    DocumentIssue.error(stored.entry().handle().toString(), "rule: frozen=" + frozen)), policy.owners());
            var store = store();
            store.create(note("Anchored", List.of(), Map.of("evidence", List.of(Map.of("path", "legacy.c"))),
                    "Body.\n", workspace.root().resolve("notes")));
            Files.writeString(workspace.root().resolve("legacy.c"), "changed\n");
            var path = workspace.root().resolve("notes/NOTE-0001-anchored.md");
            Files.writeString(path, Files.readString(path).replace("refs: []",
                    "refs:\n- {id: NOPE-0001, rel: depends-on}"));

            var messages = store.lint(store.read("NOTE-0001")).stream().map(DocumentIssue::message).toList();

            assertEquals(3, messages.size(), messages.toString());
            assertTrue(messages.get(0).startsWith("refs names NOPE-0001"), messages.toString());
            assertEquals("rule: frozen=false", messages.get(1));
            assertTrue(messages.get(2).startsWith("stale-evidence: legacy.c"), messages.toString());
        }

        @Test
        void aHandleInIdLintsClean() throws IOException {
            var store = store();
            var stored = createNote(store, "Note");
            var path = workspace.root().resolve(stored.entry().path());
            Files.writeString(path, Files.readString(path).replace("refs: []",
                    "refs:\n- {id: NOTE-0001, rel: depends-on}\n- {id: MEMO-0001, rel: depends-on}"));
            assertEquals(List.of(), store.lint(store.read("NOTE-0001")));
        }

        @Test
        void refsAcrossStoresAreCheckedThroughTheirOwners() throws IOException {
            var store = store();
            var stored = createNote(store, "Note");
            var path = workspace.root().resolve(stored.entry().path());
            Files.writeString(path, Files.readString(path).replace("refs: []", """
                    refs:
                    - {id: NOTE-0009, rel: depends-on}
                    - {id: MEMO-0009, rel: depends-on}
                    - {id: MEMO-0001, rel: depends-on, handle: MEMO-0007}
                    - {id: MEMO-0002, rel: depends-on}"""));

            var issues = store.lint(store.read("NOTE-0001"));

            assertEquals(List.of(
                    DocumentIssue.error("NOTE-0001", "refs names NOTE-0009, which is no Document in the store."),
                    DocumentIssue.error("NOTE-0001", "refs names MEMO-0009, which is no Document in at-memos's store."),
                    DocumentIssue.warning("NOTE-0001", "refs names MEMO-0001 with the handle MEMO-0007, but its Handle "
                            + "is MEMO-0001."),
                    DocumentIssue.info("NOTE-0001", "refs names MEMO-0002, resolved by a Stub Owner (at-memos).")),
                    issues);
        }

        @Test
        void resolveAnswersFromTheIndexAloneInTheOrderGiven() {
            var store = store();
            var one = createNote(store, "One");
            String id = one.entry().id().toString();
            assertEquals(List.of(
                            new Resolution("NOTE-0001", id, "NOTE-0001", "note", "One", "draft", 1L, 1L, false),
                            Resolution.missing("MEMO-0001"), Resolution.missing("NOTE-0002"),
                            new Resolution(id, id, "NOTE-0001", "note", "One", "draft", 1L, 1L, false)),
                    store.resolve(List.of("NOTE-0001", "MEMO-0001", "NOTE-0002", id)));
        }

        @Test
        void aRefWithAnUnknownPrefixIsAnError() throws IOException {
            var store = store();
            var stored = createNote(store, "Note");
            var path = workspace.root().resolve(stored.entry().path());
            Files.writeString(path, Files.readString(path).replace("refs: []",
                    "refs:\n- {id: NOPE-0001, rel: depends-on}"));

            var issues = store.lint(store.read("NOTE-0001"));

            assertEquals(1, issues.size(), issues.toString());
            assertEquals(Severity.ERROR, issues.get(0).severity());
            assertEquals("refs names NOPE-0001, whose prefix is no Document Type's.", issues.get(0).message());
        }

        @Test
        void evidenceAtAnotherToolsDocumentIsAnError() throws IOException {
            var store = store();
            var other = createNote(store, "Other");
            Files.createDirectories(workspace.root().resolve("elsewhere"));
            Files.copy(workspace.root().resolve(other.entry().path()), workspace.root().resolve("elsewhere/x.md"));
            store.create(note("Anchored", List.of(), Map.of("evidence", List.of(Map.of("path", "elsewhere/x.md"))),
                    "Body.\n", workspace.root().resolve("notes")));

            var issues = store.lint(store.read("NOTE-0002"));

            assertEquals(1, issues.size(), issues.toString());
            assertTrue(issues.get(0).message().startsWith("evidence points at the Document elsewhere/x.md"));
        }
    }

    @Nested
    class Pinning {

        private DocumentStore.Stored noteWithRefs(DocumentStore store, String title, List<Map<String, Object>> refs) {
            return store.create(note(title, refs, Map.of(), "Body.\n", workspace.root().resolve("notes")));
        }

        private static Map<String, Object> ref(String id, String rel) {
            return Map.of("id", id, "rel", rel);
        }

        private static Map<String, Object> pinned(String id, String rel, long revision) {
            return Map.of("id", id, "rel", rel, "revision", revision);
        }

        @SuppressWarnings("unchecked")
        private static List<Map<String, Object>> refsOf(DocumentStore.Stored stored) {
            return (List<Map<String, Object>>) stored.document().frontmatter().get("refs");
        }

        private static Document withRefs(Document doc, List<Map<String, Object>> refs) {
            return withField(doc, "refs", refs);
        }

        private List<String> violations(Runnable write) {
            var e = assertThrows(ToolException.class, write::run);
            assertEquals(ExitCode.REJECTED, e.problem().exit());
            return ((List<?>) e.problem().extensions().get("violations")).stream().map(String::valueOf).toList();
        }

        @Test
        void aNewRefToADraftIsStampedAndOneToAnApprovedDocumentIsNot() {
            var store = store();
            createNote(store, "Draft");
            createNote(store, "Approved");
            store.update("NOTE-0002", 1, doc -> withField(doc, "status", "approved"));
            var refs = refsOf(noteWithRefs(store, "Refs", List.of(ref("NOTE-0001", "derives-from"),
                    ref("NOTE-0002", "derives-from"))));
            assertEquals(1L, refs.get(0).get("revision"));
            assertEquals(List.of("id", "rel", "handle", "revision"), List.copyOf(refs.get(0).keySet()));
            assertFalse(refs.get(1).containsKey("revision"));
        }

        @Test
        void aReviewsRefToATargetWithoutAContentRevisionIsStampedAndOtherRelsToItAreNot() {
            var refs = refsOf(noteWithRefs(store(), "Review", List.of(ref("MEMO-0001", "reviews"),
                    ref("MEMO-0001", "derives-from"))));
            assertEquals(3L, refs.get(0).get("revision"));
            assertFalse(refs.get(1).containsKey("revision"));
        }

        @Test
        void aTypeWithStatusesOfItsOwnHasNoContentRevisionEvenInADraftAndIsNotStamped() throws IOException {
            Files.writeString(installation.resolve("types/chore.schema.json"), """
                    {"x-prefix": "CHORE", "x-owner": "at-notes",
                     "properties": {"status": {"type": "string", "enum": ["draft", "open", "done"]}}}
                    """);
            var store = store();
            var chore = store.create(new NewDocument("chore", "Sweep", "draft", "human:tester", null, List.of(),
                    Map.of(), "Body.\n", workspace.root().resolve("notes")));
            assertFalse(chore.document().frontmatter().containsKey("content-revision"));
            assertEquals(null, store.resolve(List.of("CHORE-0001")).get(0).contentRevision());
            var refs = refsOf(noteWithRefs(store, "Plan", List.of(ref("CHORE-0001", "depends-on"))));
            assertFalse(refs.get(0).containsKey("revision"), refs.toString());
        }

        @Test
        void theContentRevisionRisesWithContentWritesAndNotWithTransitions() {
            var store = store();
            var created = createNote(store, "Note");
            assertEquals(1L, created.document().frontmatter().get("content-revision"));
            store.update("NOTE-0001", 1, doc -> withField(doc, "summary", "short"));
            var reviewed = store.update("NOTE-0001", 2, doc -> withField(doc, "status", "review"));
            assertEquals(3L, reviewed.document().frontmatter().get("revision"));
            assertEquals(2L, reviewed.document().frontmatter().get("content-revision"));
            var answer = store.resolve(List.of("NOTE-0001")).get(0);
            assertEquals(3L, answer.revision());
            assertEquals(2L, answer.contentRevision());
        }

        @Test
        void aDocumentWithoutAContentRevisionAnswersItsRevisionUntilItsNextWriteFillsItIn() {
            var store = store();
            createNote(store, "Old");
            store.amend("NOTE-0001", doc -> {
                var fm = new LinkedHashMap<>(doc.frontmatter());
                fm.remove("content-revision");
                return new Document(fm, doc.body());
            });
            assertEquals(1L, store.resolve(List.of("NOTE-0001")).get(0).contentRevision());
            var reviewed = store.update("NOTE-0001", 1, doc -> withField(doc, "status", "review"));
            assertEquals(1L, reviewed.document().frontmatter().get("content-revision"));
            assertEquals(List.of("id", "handle", "type", "title", "status", "revision", "content-revision"),
                    List.copyOf(reviewed.document().frontmatter().keySet()).subList(0, 7));
        }

        @Test
        void aWriteNeverRenewsAPinAndReportsItStale() {
            var store = store();
            createNote(store, "Source");
            noteWithRefs(store, "Derived", List.of(ref("NOTE-0001", "derives-from")));
            store.update("NOTE-0001", 1, doc -> withField(doc, "summary", "changed"));
            var derived = store.update("NOTE-0002", 1, doc -> withField(doc, "summary", "edited"));
            assertEquals(1L, refsOf(derived).get(0).get("revision"));
            assertEquals(List.of(new Pins.Stale("derives-from=NOTE-0001", 1, 2)), store.stalePins(derived));
        }

        @Test
        void aRefALaterWriteAddsIsStampedAndAnExplicitPinIsKept() {
            var store = store();
            createNote(store, "One");
            createNote(store, "Two");
            store.update("NOTE-0002", 1, doc -> withField(doc, "summary", "changed"));
            createNote(store, "Three");
            var updated = store.update("NOTE-0003", 1, doc -> withRefs(doc, List.of(ref("NOTE-0001", "derives-from"),
                    pinned("NOTE-0002", "derives-from", 1))));
            assertEquals(1L, refsOf(updated).get(0).get("revision"));
            assertEquals(1L, refsOf(updated).get(1).get("revision"));
            assertEquals(List.of(new Pins.Stale("derives-from=NOTE-0002", 1, 2)), store.stalePins(updated));
        }

        @Test
        void aRefWrittenBeforeTheIndexKnewItsRefsIsNotStampedLater() {
            var store = store();
            createNote(store, "Source");
            noteWithRefs(store, "Old", List.of(ref("NOTE-0001", "derives-from")));
            store.amend("NOTE-0002", doc -> withRefs(doc, List.of(ref("NOTE-0001", "derives-from"))));
            assertFalse(refsOf(store.read("NOTE-0002")).get(0).containsKey("revision"));
            var reindexed = store();
            reindexed.reindex();
            var updated = reindexed.update("NOTE-0002", 1, doc -> withRefs(doc, List.of(
                    ref("NOTE-0001", "derives-from"), ref("NOTE-0001", "implements"))));
            assertFalse(refsOf(updated).get(0).containsKey("revision"));
            assertFalse(refsOf(updated).get(1).containsKey("revision"));
        }

        @Test
        void aPinGivenWithTheHandleIsMovedIntoRevision() {
            var store = store();
            createNote(store, "Source");
            var refs = refsOf(noteWithRefs(store, "Pinned", List.of(ref("NOTE-0001@1", "derives-from"))));
            assertEquals("NOTE-0001", refs.get(0).get("handle"));
            assertEquals(1L, refs.get(0).get("revision"));
        }

        @Test
        void anInvalidPinRejectsTheWriteNamingTheRef() {
            var store = store();
            createNote(store, "Source");
            assertEquals(List.of("refs pins derives-from=NOTE-0001@5, above the target's revision 1."),
                    violations(() -> noteWithRefs(store, "Above", List.of(pinned("NOTE-0001", "derives-from", 5)))));
            assertEquals(List.of("refs pins derives-from=NOTE-0009@1, but its target is no Document."),
                    violations(() -> noteWithRefs(store, "Missing", List.of(pinned("NOTE-0009", "derives-from", 1)))));
            assertEquals(List.of("refs pins depends-on=MEMO-0002@1, but its target is answered by a Stub Owner, "
                    + "which keeps no revision."), violations(() -> noteWithRefs(store, "Stub",
                    List.of(pinned("MEMO-0002", "depends-on", 1)))));
            assertEquals(List.of("refs pins depends-on=MEMO-0001@1, but only a reviews ref pins a target without a "
                    + "content revision; drop the pin."), violations(() -> noteWithRefs(store, "Task",
                    List.of(pinned("MEMO-0001", "depends-on", 1)))));
            assertEquals(List.of("refs pins derives-from=NOTE-0001@0, but revisions start at 1."),
                    violations(() -> noteWithRefs(store, "Zero", List.of(pinned("NOTE-0001", "derives-from", 0)))));
            assertEquals(3L, refsOf(noteWithRefs(store, "Review", List.of(pinned("MEMO-0001", "reviews", 3))))
                    .get(0).get("revision"));
        }

        @Test
        void aCopyKeepsThePinsItCarriesAndGetsNoNewOnes() {
            var store = store();
            createNote(store, "One");
            createNote(store, "Two");
            var copy = store.createKeepingPins(note("Copy", List.of(pinned("NOTE-0001", "derives-from", 1),
                    ref("NOTE-0002", "derives-from")), Map.of(), "Body.\n", workspace.root().resolve("notes")));
            assertEquals(1L, refsOf(copy).get(0).get("revision"));
            assertFalse(refsOf(copy).get(1).containsKey("revision"));
        }

        @Test
        void severalDocumentsWrittenTogetherKeepOnlyExplicitPinsAndPinNoneOfThemselves() {
            var store = store();
            createNote(store, "Source");
            var refs = List.<Map<String, Object>>of(ref("NOTE-0001", "derives-from"),
                    pinned("NOTE-0001", "implements", 1));
            var written = store.createAll(List.of(new DocumentStore.Creation(note("Imported", refs, Map.of(),
                    "Body.\n", workspace.root().resolve("notes")), new Handle("NOTE", 5))));
            assertFalse(refsOf(written.get(0)).get(0).containsKey("revision"));
            assertEquals(1L, refsOf(written.get(0)).get(1).get("revision"));

            var batch = List.of(
                    new DocumentStore.Creation(note("A", List.of(pinned("NOTE-0008", "derives-from", 1)), Map.of(),
                            "Body.\n", workspace.root().resolve("notes")), new Handle("NOTE", 7)),
                    new DocumentStore.Creation(note("B", List.of(), Map.of(), "Body.\n",
                            workspace.root().resolve("notes")), new Handle("NOTE", 8)));
            assertEquals(List.of(List.of("refs pins derives-from=NOTE-0008@1, but the same import writes the "
                    + "target; nobody read it."), List.of()), store.check(batch));
        }

        @Test
        void lintWarnsAboutAStalePinOfAnOpenDocumentOnly() {
            var store = store();
            createNote(store, "Source");
            noteWithRefs(store, "Open", List.of(ref("NOTE-0001", "derives-from")));
            noteWithRefs(store, "Frozen", List.of(ref("NOTE-0001", "derives-from")));
            store.update("NOTE-0003", 1, doc -> withField(doc, "status", "approved"));
            store.update("NOTE-0001", 1, doc -> withField(doc, "summary", "changed"));
            assertEquals(List.of(DocumentIssue.warning("NOTE-0002", "stale-pin: derives-from=NOTE-0001 is pinned "
                    + "at 1, but its content revision is 2.")), store.lint(store.read("NOTE-0002")));
            assertEquals(List.of(), store.lint(store.read("NOTE-0003")));
        }

        @Test
        void theStoresOpenStatusesDecideWhoseStalePinsLintWarnsAbout() {
            policy = new StorePolicy(policy.toolFields(), policy.frozen(), policy.lint(), policy.owners(),
                    Set.of("approved"));
            var store = store();
            createNote(store, "Source");
            noteWithRefs(store, "Draft", List.of(ref("NOTE-0001", "derives-from")));
            noteWithRefs(store, "Approved", List.of(ref("NOTE-0001", "derives-from")));
            store.update("NOTE-0003", 1, doc -> withField(doc, "status", "approved"));
            store.update("NOTE-0001", 1, doc -> withField(doc, "summary", "changed"));
            assertEquals(List.of(), store.lint(store.read("NOTE-0002")));
            assertEquals(List.of(DocumentIssue.warning("NOTE-0003", "stale-pin: derives-from=NOTE-0001 is pinned "
                    + "at 1, but its content revision is 2.")), store.lint(store.read("NOTE-0003")));
        }

        @Test
        void theDefaultOpenStatusesAreDraftAndReview() {
            assertEquals(Pins.OPEN, policy.openStatuses());
        }

        @Test
        void aWriteResponseGetsStalePinsOnlyWhenAPinIsStale() {
            var store = store();
            createNote(store, "Source");
            var derived = noteWithRefs(store, "Derived", List.of(ref("NOTE-0001", "derives-from")));
            var fresh = new LinkedHashMap<String, Object>();
            store.putStalePins(derived, fresh);
            assertEquals(Map.of(), fresh);

            store.update("NOTE-0001", 1, doc -> withField(doc, "summary", "changed"));
            var stale = new LinkedHashMap<String, Object>(Map.of("handle", "NOTE-0002"));
            store.putStalePins(store.read("NOTE-0002"), stale);
            assertEquals(Map.of("handle", "NOTE-0002", "stale-pins", List.of(
                    new Pins.Stale("derives-from=NOTE-0001", 1, 2).toTree())), stale);
        }

        @Test
        void lintReportsAPinAboveTheTargetsRevisionAsAnError() throws IOException {
            var store = store();
            createNote(store, "Source");
            var open = noteWithRefs(store, "Open", List.of(ref("NOTE-0001", "derives-from")));
            var refs = new ArrayList<Map<String, Object>>();
            refsOf(open).forEach(r -> refs.add(new LinkedHashMap<>(r)));
            refs.get(0).put("revision", 4L);
            Files.writeString(workspace.root().resolve(open.entry().path()),
                    codec.format(withRefs(open.document(), refs)));
            var issues = store().lint(store().read("NOTE-0002"));
            assertEquals(1, issues.size());
            assertEquals(Severity.ERROR, issues.get(0).severity());
            assertTrue(issues.get(0).message().contains("above the target's revision 1"), issues.toString());
        }
    }

    /**
     * Pins of other Pin Contexts, tool-owned rels and one ref per {@code (rel, id)} (Reference-native Preflight
     * Pins). The type {@code chore} stands in for a Task.
     */
    @Nested
    class PinsInRefs {

        private static final String CHORE_TYPE = """
                {"x-prefix": "CHORE", "x-owner": "at-notes", "x-unique-refs": true,
                 "x-rels": {"input": {"description": "selected", "owners": ["at-memos"], "tool-owned": true,
                                      "via": true}},
                 "properties": {"status": {"type": "string", "enum": ["open", "done"]},
                                "summary": {"type": "string"}}}
                """;
        private static final String MEMO_ID = "MEMO-01M7MR02CTYGYD04HCNCK2QAZX";

        @BeforeEach
        void addChore() throws IOException {
            Files.writeString(installation.resolve("types/chore.schema.json"), CHORE_TYPE);
        }

        private static Map<String, Object> preflight(String id, String rel, long revision) {
            return Map.of("id", id, "rel", rel, "pins", Map.of("preflight", Map.of("revision", revision)));
        }

        private DocumentStore.Stored chore(DocumentStore store, List<Map<String, Object>> refs) {
            return store.create(new NewDocument("chore", "Sweep", "open", "human:tester", null, refs, Map.of(),
                    "Body.\n", workspace.root().resolve("notes")));
        }

        private DocumentStore.Stored noteWithRefs(DocumentStore store, List<Map<String, Object>> refs) {
            return store.create(note("Refs", refs, Map.of(), "Body.\n", workspace.root().resolve("notes")));
        }

        @SuppressWarnings("unchecked")
        private static List<Map<String, Object>> refsOf(DocumentStore.Stored stored) {
            return (List<Map<String, Object>>) stored.document().frontmatter().get("refs");
        }

        private static List<String> violations(Runnable write) {
            var e = assertThrows(ToolException.class, write::run);
            assertEquals(ExitCode.REJECTED, e.problem().exit());
            return ((List<?>) e.problem().extensions().get("violations")).stream().map(String::valueOf).toList();
        }

        private void handEdit(DocumentStore.Stored stored, List<Map<String, Object>> refs) throws IOException {
            Files.writeString(workspace.root().resolve(stored.entry().path()),
                    codec.format(withField(stored.document(), "refs", refs)));
        }

        @Test
        void aWriteKeepsAContextPinUnstampedAndUnreportedAndTheOrdinaryRuleDoesNotApply() {
            var store = store();
            var written = noteWithRefs(store, List.of(preflight("MEMO-0001", "derives-from", 2)));
            assertEquals(List.of(Map.of("id", MEMO_ID, "rel", "derives-from", "handle", "MEMO-0001",
                    "pins", Map.of("preflight", Map.of("revision", 2L)))), refsOf(written));
            var updated = store.update("NOTE-0001", 1, doc -> withField(doc, "summary", "edited"));
            assertEquals(refsOf(written), refsOf(updated));
            assertEquals(List.of(), store.stalePins(updated));
        }

        @Test
        void aContextPinOutsideOneToTheTargetsRevisionIsRefused() {
            var store = store();
            assertEquals(List.of("refs pins derives-from=MEMO-0001@4 in pins.preflight, above the target's "
                    + "revision 3."), violations(() -> noteWithRefs(store,
                    List.of(preflight("MEMO-0001", "derives-from", 4)))));
            assertEquals(List.of("refs pins derives-from=MEMO-0001@0 in pins.preflight, but revisions start at 1."),
                    violations(() -> noteWithRefs(store, List.of(preflight("MEMO-0001", "derives-from", 0)))));
        }

        @Test
        void aContextPinOnAMissingTargetOrAStubOwnersIsRefused() {
            var store = store();
            var found = violations(() -> noteWithRefs(store, List.of(preflight("NOTE-0009", "derives-from", 1),
                    preflight("MEMO-0002", "derives-from", 1))));
            assertTrue(found.contains("refs pins derives-from=NOTE-0009@1 in pins.preflight, but its target is no "
                    + "Document."), found.toString());
            assertTrue(found.contains("refs pins derives-from=MEMO-0002@1 in pins.preflight, but its target is "
                    + "answered by a Stub Owner, which keeps no revision."), found.toString());
        }

        @Test
        void anUnknownContextOrAMalformedPinBreaksTheSchema() {
            var store = store();
            var unknown = violations(() -> noteWithRefs(store, List.of(Map.of("id", "MEMO-0001",
                    "rel", "derives-from", "pins", Map.of("review", Map.of("revision", 1L))))));
            assertEquals(List.of("frontmatter.refs[0].pins has no [review]; it takes [preflight]."), unknown);
            var malformed = violations(() -> noteWithRefs(store, List.of(Map.of("id", "MEMO-0001",
                    "rel", "derives-from", "pins", Map.of("preflight", Map.of("revision", "two", "at", 1L))))));
            assertEquals(2, malformed.size(), malformed.toString());
        }

        @Test
        void aWriteKeepsAContextPinWhoseTargetVanishedSince() throws IOException {
            var store = store();
            var target = createNote(store, "Target");
            // approved, so the store stamps no ordinary Pin beside the context Pin
            store.update("NOTE-0001", 1, doc -> withField(doc, "status", "approved"));
            var written = noteWithRefs(store, List.of(preflight("NOTE-0001", "derives-from", 2)));
            Files.delete(workspace.root().resolve(target.entry().path()));

            var updated = store().update("NOTE-0002", 1, doc -> withField(doc, "summary", "edited"));

            assertEquals(Map.of("preflight", Map.of("revision", 2L)), refsOf(updated).get(0).get("pins"));
            assertEquals(refsOf(written).get(0).get("id"), refsOf(updated).get(0).get("id"));
        }

        @Test
        void lintReportsAContextPinAboveTheTargetsRevisionAsAnError() throws IOException {
            var store = store();
            var written = noteWithRefs(store, List.of(preflight("MEMO-0001", "derives-from", 1)));
            handEdit(written, List.of(preflight(MEMO_ID, "derives-from", 7)));
            var issues = store().lint(store().read("NOTE-0001"));
            assertEquals(1, issues.size(), issues.toString());
            assertEquals(Severity.ERROR, issues.get(0).severity());
            assertTrue(issues.get(0).message().contains("@7 in pins.preflight, above the target's revision 3"),
                    issues.toString());
        }

        @Test
        void viaAndPinsAreKeptOnAToolOwnedRefByEveryWrite() {
            var store = store();
            var input = new LinkedHashMap<String, Object>(preflight("MEMO-0001", "input", 3));
            input.put("via", List.of("id", "glob"));
            chore(store, List.of(input));
            store.amend("CHORE-0001", doc -> withField(doc, "summary", "amended"));
            var updated = store.update("CHORE-0001", 1, doc -> withField(doc, "summary", "updated"));
            assertEquals(List.of(Map.of("id", MEMO_ID, "rel", "input", "handle", "MEMO-0001",
                    "pins", Map.of("preflight", Map.of("revision", 3L)), "via", List.of("id", "glob"))),
                    refsOf(updated));
        }

        @Test
        void aNewToolOwnedRefToADraftIsNotStampedAManualRefToTheSameTargetIs() throws IOException {
            Files.writeString(installation.resolve("types/errand.schema.json"), """
                    {"x-prefix": "ERRAND", "x-owner": "at-notes",
                     "x-rels": {"input": {"description": "selected", "owners": ["at-notes"], "tool-owned": true}},
                     "properties": {"status": {"type": "string", "enum": ["open", "done"]}}}
                    """);
            var store = store();
            createNote(store, "Draft");
            var errand = store.create(new NewDocument("errand", "Run", "open", "human:tester", null,
                    List.of(preflight("NOTE-0001", "input", 1), Map.of("id", "NOTE-0001", "rel", "derives-from")),
                    Map.of(), "Body.\n", workspace.root().resolve("notes")));
            var refs = refsOf(errand);
            assertFalse(refs.get(0).containsKey("revision"), refs.toString());
            assertEquals(Map.of("preflight", Map.of("revision", 1L)), refs.get(0).get("pins"));
            assertEquals(1L, refs.get(1).get("revision"), refs.toString());
        }

        @Test
        void aSecondRefPerRelAndTargetIsRefusedOnceTheIdsAreCanonicalAndAnotherRelIsNot() {
            var store = store();
            var refused = violations(() -> chore(store, List.of(Map.of("id", "MEMO-0001", "rel", "depends-on"),
                    Map.of("id", MEMO_ID, "rel", "depends-on"))));
            assertEquals(1, refused.size(), refused.toString());
            assertTrue(refused.get(0).contains("repeats the ref depends-on=" + MEMO_ID), refused.toString());
            assertEquals(2, refsOf(chore(store, List.of(Map.of("id", "MEMO-0001", "rel", "depends-on"),
                    Map.of("id", "MEMO-0001", "rel", "input")))).size());
            assertEquals(2, refsOf(noteWithRefs(store, List.of(Map.of("id", "MEMO-0001", "rel", "depends-on"),
                    Map.of("id", MEMO_ID, "rel", "depends-on")))).size());
        }

        @Test
        void lintReportsARefNamedTwiceByHandleAndIdAsAnError() throws IOException {
            var store = store();
            var written = chore(store, List.of(Map.of("id", "MEMO-0001", "rel", "depends-on")));
            handEdit(written, List.of(Map.of("id", MEMO_ID, "rel", "depends-on"),
                    Map.of("id", "MEMO-0001", "rel", "depends-on")));
            var issues = store().lint(store().read("CHORE-0001"));
            assertEquals(List.of("refs names MEMO-0001 as depends-on again, already named as " + MEMO_ID
                    + "; a chore has at most one ref per rel and target."),
                    issues.stream().filter(i -> i.severity() == Severity.ERROR).map(DocumentIssue::message).toList());
        }

        @Test
        void aHandEditOfAToolOwnedRefRefusesTheNextWriteAndLintReportsIt() throws IOException {
            var store = store();
            var written = chore(store, List.of(preflight("MEMO-0001", "input", 3)));
            var changed = new LinkedHashMap<>(refsOf(written).get(0));
            changed.put("pins", Map.of("preflight", Map.of("revision", 1L)));
            handEdit(written, List.of(changed));

            var e = assertThrows(ToolException.class, () -> store().update("CHORE-0001", 1,
                    doc -> withField(doc, "summary", "x")));
            assertEquals(ExitCode.REJECTED, e.problem().exit());
            assertEquals(List.of("input=" + MEMO_ID), e.problem().extensions().get("refs"));
            assertTrue(e.problem().detail().contains("Only at-notes writes them; restore them in the file."),
                    e.problem().detail());
            assertThrows(ToolException.class, () -> store().amend("CHORE-0001", doc -> doc));
            var issues = store().lint(store().read("CHORE-0001"));
            assertEquals(1, issues.size(), issues.toString());
            assertTrue(issues.get(0).message().startsWith("refs of tool-owned rels were changed by hand: input="
                    + MEMO_ID), issues.toString());

            handEdit(written, List.of(Map.of("id", MEMO_ID, "rel", "input")));
            assertThrows(ToolException.class, () -> store().update("CHORE-0001", 1, doc -> doc));
            handEdit(written, List.of());
            assertThrows(ToolException.class, () -> store().update("CHORE-0001", 1, doc -> doc));
            handEdit(written, refsOf(written));
            assertEquals(2L, store().update("CHORE-0001", 1, doc -> doc).revision());
        }

        @Test
        void aHandEditBesideTheToolOwnedRefsIsFoldedIn() throws IOException {
            var store = store();
            var written = chore(store, List.of(preflight("MEMO-0001", "input", 3)));
            var refs = new ArrayList<>(refsOf(written));
            refs.add(Map.of("id", "MEMO-0001", "rel", "depends-on"));
            handEdit(written, refs);
            var updated = store().update("CHORE-0001", 1, doc -> doc);
            assertEquals(2, refsOf(updated).size());
            assertEquals(List.of(), store().lint(store().read("CHORE-0001")));
        }
    }

    private static Document withField(Document doc, String key, Object value) {
        var fm = new LinkedHashMap<>(doc.frontmatter());
        fm.put(key, value);
        return new Document(fm, doc.body());
    }
}
