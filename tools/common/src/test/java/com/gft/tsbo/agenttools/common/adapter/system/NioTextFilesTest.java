package com.gft.tsbo.agenttools.common.adapter.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.AccessDeniedException;
import java.nio.file.FileSystemException;
import java.nio.file.FileVisitOption;
import java.nio.file.FileVisitResult;
import java.nio.file.FileVisitor;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class NioTextFilesTest {

    @TempDir
    Path dir;

    /** A mover that refuses the first {@code refusals} moves with {@code refusal}, then moves. */
    private static NioTextFiles.Mover refusing(AtomicInteger refusals, FileSystemException refusal) {
        return (source, target) -> {
            if (refusals.getAndDecrement() > 0) {
                throw refusal;
            }
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        };
    }

    /** As a build of another Agent does; what stays is found each time, whatever the search meets. */
    @Test
    void aSearchLeavesOutWhatIsDeletedMeanwhile() throws Exception {
        Files.writeString(Files.createDirectories(dir.resolve("docs")).resolve("kept.md"), "");
        var searched = new CountDownLatch(1);
        var deleting = CompletableFuture.runAsync(() -> {
            while (searched.getCount() > 0) {
                try {
                    var deep = Files.createDirectories(dir.resolve("target/a/b"));
                    for (int i = 0; i < 20; i++) {
                        Files.writeString(deep.resolve(i + ".txt"), "");
                    }
                    for (int i = 0; i < 20; i++) {
                        Files.deleteIfExists(deep.resolve(i + ".txt"));
                    }
                    Files.delete(deep);
                    Files.delete(deep.getParent());
                } catch (FileSystemException e) {
                    // Windows may refuse this while the search has a directory open; the next round begins anew.
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            }
        });

        try {
            for (int i = 0; i < 500; i++) {
                assertEquals(List.of(dir.resolve("docs/kept.md")), new NioTextFiles().glob(dir, "**/*.md"));
            }
        } finally {
            searched.countDown();
        }
        deleting.get(20, TimeUnit.SECONDS);
    }

    /** Windows refuses a path with a pending delete; what stays refused exists and must not be left out silently. */
    @Nested
    class SearchingBesideAPendingDelete {

        private final Refusals disk = new Refusals();
        private final NioTextFiles files = new NioTextFiles(NioTextFiles.ATOMIC, disk);

        /** The real disk, but for the answers a test plays; a pause changes the disk instead of waiting. */
        private static final class Refusals implements NioTextFiles.Disk {

            private final Map<Path, AtomicInteger> opening = new HashMap<>();
            private final Map<Path, AtomicInteger> listing = new HashMap<>();
            private final Map<Path, AtomicInteger> attributes = new HashMap<>();
            private final List<Long> pauses = new ArrayList<>();
            private Runnable whilePausing = () -> { };
            private final List<Path> opened = new ArrayList<>();
            private int directoriesOpen;

            private static boolean refuses(Map<Path, AtomicInteger> refusals, Path path) {
                var left = refusals.get(path);
                return left != null && left.getAndDecrement() > 0;
            }

            /** As FileTreeWalker does: a refused opening skips the directory, a refused listing ends it. */
            @Override
            public void walk(Path start, int depth, FileVisitor<Path> visitor) throws IOException {
                Files.walkFileTree(start, EnumSet.noneOf(FileVisitOption.class), depth, new FileVisitor<>() {
                    @Override
                    public FileVisitResult preVisitDirectory(Path path, BasicFileAttributes a) throws IOException {
                        if (refuses(opening, path)) {
                            var result = visitor.visitFileFailed(path, new AccessDeniedException(path.toString()));
                            return result == FileVisitResult.CONTINUE ? FileVisitResult.SKIP_SUBTREE : result;
                        }
                        directoriesOpen++;
                        opened.add(path);
                        return visitor.preVisitDirectory(path, a);
                    }

                    @Override
                    public FileVisitResult visitFile(Path path, BasicFileAttributes a) throws IOException {
                        return visitor.visitFile(path, a);
                    }

                    @Override
                    public FileVisitResult visitFileFailed(Path path, IOException e) throws IOException {
                        return visitor.visitFileFailed(path, e);
                    }

                    @Override
                    public FileVisitResult postVisitDirectory(Path path, IOException e) throws IOException {
                        directoriesOpen--;
                        return visitor.postVisitDirectory(path,
                                refuses(listing, path) ? new AccessDeniedException(path.toString()) : e);
                    }
                });
            }

            @Override
            public BasicFileAttributes attributes(Path path) throws IOException {
                if (refuses(attributes, path)) {
                    throw new AccessDeniedException(path.toString());
                }
                return Files.readAttributes(path, BasicFileAttributes.class);
            }

            @Override
            public void pause(long millis) throws InterruptedException {
                assertEquals(0, directoriesOpen, "an open directory keeps a delete pending");
                pauses.add(millis);
                whilePausing.run();
            }
        }

        private Path kept;
        private Path target;
        private Path built;

        @BeforeEach
        void files() throws IOException {
            kept = Files.writeString(Files.createDirectories(dir.resolve("docs")).resolve("kept.md"), "");
            target = Files.createDirectories(dir.resolve("target"));
            built = Files.writeString(Files.createDirectories(target.resolve("a")).resolve("built.md"), "");
        }

        private void deleteBuilt() {
            try {
                Files.deleteIfExists(built);
                Files.deleteIfExists(built.getParent());
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }

        private AtomicInteger times(int refusals) {
            return new AtomicInteger(refusals);
        }

        @Test
        void aSearchWithoutARefusalDoesNotPause() {
            assertEquals(List.of(kept, built), files.glob(dir, "**/*.md"));
            assertEquals(List.of(), disk.pauses);
        }

        @Test
        void aDirectoryThatIsGoneAtTheNextLookIsLeftOut() {
            disk.opening.put(target.resolve("a"), times(1));
            disk.whilePausing = this::deleteBuilt;

            assertEquals(List.of(kept), files.glob(dir, "**/*.md"));
            assertEquals(1, disk.pauses.size());
        }

        @Test
        void aDirectoryThatCanBeOpenedAgainIsSearched() {
            disk.opening.put(target.resolve("a"), times(3));

            assertEquals(List.of(kept, built), files.glob(dir, "**/*.md"));
            assertEquals(3, disk.pauses.size());
        }

        @Test
        void aDirectoryRefusedWhileItIsListedIsSearchedAgainAndNothingIsFoundTwice() {
            disk.listing.put(target, times(2));
            disk.listing.put(target.resolve("a"), times(1));

            assertEquals(List.of(kept, built), files.glob(dir, "**/*.md"));
        }

        @Test
        void aDirectoryRefusedWhileItIsListedAndGoneAtTheNextLookIsLeftOutWithItsFiles() {
            disk.listing.put(target.resolve("a"), times(1));
            disk.whilePausing = this::deleteBuilt;

            assertEquals(List.of(kept), files.glob(dir, "**/*.md"));
        }

        @Test
        void aDirectoryBelowARefusedOneMayBeRefusedInItsTurn() {
            disk.opening.put(target, times(1));
            disk.opening.put(target.resolve("a"), times(2));

            assertEquals(List.of(kept, built), files.glob(dir, "**/*.md"));
            assertEquals(3, disk.pauses.size());
        }

        @Test
        void aTightLoopOfDeletesIsRiddenOut() {
            disk.opening.put(target.resolve("a"), times(40));

            assertEquals(List.of(kept, built), files.glob(dir, "**/*.md"));
        }

        @Test
        void aFoundFileIsLookedAtAgain() {
            disk.attributes.put(built, times(2));

            assertEquals(List.of(kept, built), files.glob(dir, "**/*.md"));
            assertEquals(2, disk.pauses.size());
        }

        @Test
        void aFoundFileThatIsGoneAtTheNextLookIsLeftOut() {
            disk.attributes.put(built, times(1));
            disk.whilePausing = this::deleteBuilt;

            assertEquals(List.of(kept), files.glob(dir, "**/*.md"));
        }

        @Test
        void theRootIsLookedAtAgain() {
            disk.attributes.put(dir, times(1));
            disk.opening.put(dir, times(1));

            assertEquals(List.of(kept, built), files.glob(dir, "**/*.md"));
        }

        @Test
        void aRefusalThatLastsFailsTheSearchWhereverItArises() {
            for (var place : List.of(disk.opening, disk.listing, disk.attributes)) {
                for (var path : place == disk.attributes ? List.of(dir, built) : List.of(dir, target.resolve("a"))) {
                    disk.pauses.clear();
                    place.put(path, times(Integer.MAX_VALUE));

                    var e = assertThrows(UncheckedIOException.class, () -> files.glob(dir, "**/*.md"));

                    assertInstanceOf(AccessDeniedException.class, e.getCause());
                    assertEquals(path.toString(), ((AccessDeniedException) e.getCause()).getFile());
                    assertEquals(49, disk.pauses.size());
                    var total = disk.pauses.stream().mapToLong(Long::longValue).sum();
                    assertTrue(total > 2_000 && total < 10_000, () -> total + " ms");
                    place.clear();
                }
            }
        }

        @Test
        void aRefusedFileNobodyAskedForFailsNothing() throws IOException {
            var other = Files.writeString(target.resolve("held.class"), "");
            disk.attributes.put(other, times(Integer.MAX_VALUE));

            assertEquals(List.of(kept, built), files.glob(dir, "**/*.md"));
            assertEquals(List.of(), disk.pauses);
        }

        @Test
        void onlyTheDirectoriesAGlobCanReachAreOpened() {
            assertEquals(List.of(kept), files.glob(dir, "docs/*.md"));
            assertEquals(List.of(dir.resolve("docs")), disk.opened);

            disk.opened.clear();
            assertEquals(List.of(kept), files.glob(dir, "docs/kept.md"));
            assertEquals(List.of(), disk.opened);

            assertEquals(List.of(), files.glob(dir, "*.md"));
            assertEquals(List.of(dir), disk.opened);
        }

        @Test
        void aRefusedDirectoryOutsideTheGlobFailsNothing() {
            disk.opening.put(target, times(Integer.MAX_VALUE));

            assertEquals(List.of(kept), files.glob(dir, "docs/*.md"));
            assertEquals(List.of(), disk.pauses);
        }

        @Test
        void aRefusedDirectoryOfTheGlobIsLookedAtAgain() {
            disk.attributes.put(target, times(1));
            disk.opening.put(target.resolve("a"), times(2));

            assertEquals(List.of(built), files.glob(dir, "target/a/*.md"));
            assertEquals(3, disk.pauses.size());
        }

        @Test
        void aRefusedDirectoryIsSearchedAgainOnlyAsDeepAsTheGlobReaches() throws IOException {
            var deeper = Files.createDirectories(target.resolve("a/deeper"));
            disk.opening.put(target.resolve("a"), times(1));

            assertEquals(List.of(built), files.glob(dir, "target/*/*.md"));
            assertFalse(disk.opened.contains(deeper));
        }
    }

    /** What a glob matches, whatever part of the tree is searched for it. */
    @Nested
    class Matching {

        private final NioTextFiles files = new NioTextFiles();

        @BeforeEach
        void files() throws IOException {
            for (var file : List.of("top.md", "a/one.md", "a/b/two.md", "a/b/c/three.md", "d/four.md",
                    ".agent-tools/own.md")) {
                var path = dir.resolve(file);
                Files.createDirectories(path.getParent());
                Files.writeString(path, "");
            }
        }

        private List<String> found(Path root, String glob) {
            return files.glob(root, glob).stream().map(p -> root.relativize(p).toString().replace('\\', '/')).toList();
        }

        private void assertFound(List<String> expected, String glob) {
            assertEquals(expected, found(dir, glob), glob);
        }

        @Test
        void aGlobWithoutWildcardsIsOneFile() {
            assertFound(List.of("top.md"), "top.md");
            assertFound(List.of("a/b/two.md"), "a/b/two.md");
            assertFound(List.of(), "a/b");
            assertFound(List.of(), "a/missing.md");
        }

        @Test
        void aMissingDirectoryOrAFileInItsPlaceHasNoFiles() {
            assertFound(List.of(), "missing/*.md");
            assertFound(List.of(), "missing/deep/one.md");
            assertFound(List.of(), "top.md/*.md");
            assertFound(List.of(), "top.md/one.md");
        }

        @Test
        void oneStarStaysInItsDirectoryAndTwoGoBelow() {
            assertFound(List.of("a/one.md"), "a/*.md");
            assertFound(List.of("a/b/two.md"), "a/*/*.md");
            assertFound(List.of("a/b/c/three.md", "a/b/two.md", "a/one.md"), "a/**");
            assertFound(List.of("a/b/c/three.md", "a/b/two.md"), "a/b/**.md");
            assertFound(List.of("a/b/c/three.md", "a/b/two.md", "a/one.md", "d/four.md", "top.md"), "**/*.md");
        }

        @Test
        void alternativesMayReachDifferentlyDeep() {
            assertFound(List.of("a/b/two.md", "top.md"), "{top.md,a/b/two.md}");
            assertFound(List.of("a/b/c/three.md", "a/one.md"), "a/{one.md,b/c/three.md}");
        }

        @Test
        void aGlobNeverLeavesTheRoot() {
            for (var glob : List.of("../top.md", "../*.md", "../**", "./*.md", "b/../*.md", "/top.md", "b//two.md", "")) {
                assertEquals(List.of(), found(dir.resolve("a"), glob), glob);
            }
        }

        @Test
        void theToolsOwnDirectoryIsNeverSearched() {
            assertFound(List.of(), ".agent-tools/own.md");
            assertFound(List.of(), ".agent-tools/*.md");
            assertFound(List.of(), ".agent-tools/**");
        }

        @Test
        void aLinkedDirectoryIsNotFollowedAndALinkedFileIsFound() throws IOException {
            try {
                Files.createSymbolicLink(dir.resolve("linked"), dir.resolve("a"));
                Files.createSymbolicLink(dir.resolve("d/linked.md"), dir.resolve("top.md"));
            } catch (IOException | UnsupportedOperationException e) {
                assumeTrue(false, "this system creates no links: " + e);
            }

            assertFound(List.of(), "linked/*.md");
            assertFound(List.of(), "linked/one.md");
            assertFound(List.of(), "linked/b/*.md");
            assertFound(List.of("d/four.md", "d/linked.md"), "d/*.md");
            assertFound(List.of("d/linked.md"), "d/linked.md");
        }
    }

    @Nested
    class Writing {

        @Test
        void aSharingViolationForAMomentIsRiddenOut() throws Exception {
            var file = dir.resolve("index.json");
            var refusals = new AtomicInteger(3);
            var files = new NioTextFiles(refusing(refusals, new FileSystemException(file.toString(), null,
                    "The process cannot access the file because it is being used by another process")));

            files.write(file, "new\n");

            assertEquals("new\n", Files.readString(file));
        }

        @Test
        void deniedAccessForAMomentIsRiddenOut() throws Exception {
            var file = dir.resolve("index.json");
            var files = new NioTextFiles(refusing(new AtomicInteger(2), new AccessDeniedException(file.toString())));

            files.write(file, "new\n");

            assertEquals("new\n", Files.readString(file));
        }

        @Test
        void aRefusalThatLastsFailsTheWriteAndLeavesNoTemporaryFile() throws Exception {
            var file = dir.resolve("index.json");
            var files = new NioTextFiles(refusing(new AtomicInteger(Integer.MAX_VALUE),
                    new FileSystemException(file.toString(), null, "in use")));

            assertThrows(UncheckedIOException.class, () -> files.write(file, "new\n"));
            try (var left = Files.list(dir)) {
                assertEquals(0, left.count());
            }
        }

        @Test
        void aMissingFileIsNotRetried() {
            var file = dir.resolve("index.json");
            var refusals = new AtomicInteger(Integer.MAX_VALUE);
            var files = new NioTextFiles(refusing(refusals, new NoSuchFileException(file.toString())));

            assertThrows(UncheckedIOException.class, () -> files.write(file, "new\n"));
            assertEquals(Integer.MAX_VALUE - 1, refusals.get());
        }
    }

    @Nested
    class Locking {

        private final NioTextFiles files = new NioTextFiles();

        @Test
        void createsTheLockFileAndItsDirectories() {
            var file = dir.resolve("index/notes.lock");

            try (var lock = files.lock(file)) {
                assertTrue(Files.isRegularFile(file));
            }
        }

        @Test
        void theHoldingThreadTakesItAgainAndAnotherWaitsUntilEveryTakingIsClosed() throws Exception {
            var file = dir.resolve("notes.lock");
            var taken = new CountDownLatch(1);
            var other = new Thread(() -> {
                try (var lock = files.lock(file)) {
                    taken.countDown();
                }
            });
            try (var outer = files.lock(file)) {
                try (var inner = files.lock(file)) {
                    other.start();
                    assertFalse(taken.await(200, TimeUnit.MILLISECONDS));
                }
                assertFalse(taken.await(200, TimeUnit.MILLISECONDS));
            }
            assertTrue(taken.await(5, TimeUnit.SECONDS));
            other.join();
        }
    }
}
