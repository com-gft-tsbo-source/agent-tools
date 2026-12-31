package com.gft.tsbo.agenttools.common.adapter.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.AccessDeniedException;
import java.nio.file.FileSystemException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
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
