package com.gft.tsbo.agenttools.common.domain.document;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class IdentityTest {

    @Nested
    class Ulids {

        @Test
        void encodeTheTimeFirstSoTheySortByTime() {
            var random = new Random(1);
            String earlier = Ulid.next(1_000L, random);
            String later = Ulid.next(2_000L, random);
            assertEquals(26, earlier.length());
            assertTrue(earlier.compareTo(later) < 0);
            assertTrue(Ulid.isValid(earlier));
            assertEquals("0000000000", Ulid.next(0L, random).substring(0, 10));
        }

        @Test
        void rejectCharactersOutsideCrockfordBase32() {
            assertFalse(Ulid.isValid("01JDXK3R5Q8MZ7T2V9W4C6B0NI"));
            assertFalse(Ulid.isValid("81JDXK3R5Q8MZ7T2V9W4C6B0NA"));
            assertFalse(Ulid.isValid("01JDXK"));
        }
    }

    @Nested
    class Ids {

        @Test
        void parseTypedUlids() {
            var id = DocumentId.parse("SPEC-01JDXK3R5Q8MZ7T2V9W4C6B0NA").orElseThrow();
            assertEquals("SPEC", id.prefix());
            assertEquals("SPEC-01JDXK3R5Q8MZ7T2V9W4C6B0NA", id.toString());
            assertEquals("REVIEW-REPORT", DocumentId.parse("REVIEW-REPORT-01JDXK3R5Q8MZ7T2V9W4C6B0NA")
                    .orElseThrow().prefix());
        }

        @Test
        void aHandleIsNoDocumentId() {
            assertEquals(Optional.empty(), DocumentId.parse("SPEC-0007"));
        }
    }

    @Nested
    class Handles {

        @Test
        void haveAtLeastFourDigits() {
            assertEquals("T-0012", new Handle("T", 12).toString());
            assertEquals("T-12345", new Handle("T", 12345).toString());
            assertEquals(new Handle("SPEC", 7), Handle.parse("SPEC-0007").orElseThrow());
            assertEquals(Optional.empty(), Handle.parse("SPEC-7"));
            assertEquals(Optional.empty(), Handle.parse("spec-0007"));
        }

        @Test
        void areAllocatedAboveTheHighestInUseAndNeverReused() {
            var index = DocumentIndex.empty();
            assertEquals(new Handle("T", 1), index.allocate("T"));
            index.put(entry("T", 5));
            assertEquals(new Handle("T", 6), index.allocate("T"));
            assertEquals(new Handle("G", 1), index.allocate("G"));
        }

        @Test
        void belongToOneDocument() {
            var index = DocumentIndex.empty();
            index.put(entry("T", 1));
            assertThrows(IllegalArgumentException.class, () -> index.put(entry("T", 1)));
        }
    }

    @Nested
    class Index {

        @Test
        void findsByIdOrHandleAndSurvivesItsJsonTree() {
            var index = DocumentIndex.empty();
            var a = entry("T", 2);
            var b = entry("T", 1);
            index.put(a);
            index.put(b);
            assertEquals(a, index.find(a.handle().toString()).orElseThrow());
            assertEquals(b, index.find(b.id().toString()).orElseThrow());
            var copy = DocumentIndex.fromTree(index.toTree());
            assertEquals(List.of(b, a), List.copyOf(copy.entries()));
        }
    }

    private static final Random RANDOM = new Random(7);

    static DocumentIndex.Entry entry(String prefix, int number) {
        var id = new DocumentId(prefix, Ulid.next(number, RANDOM));
        var handle = new Handle(prefix, number);
        return new DocumentIndex.Entry(id, handle, "task", "tasks/" + handle + "-x.md",
                Map.of("id", id.toString(), "handle", handle.toString()));
    }
}
