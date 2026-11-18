package com.gft.tsbo.agenttools.common.domain.filter;

import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.contract.Schema;
import com.gft.tsbo.agenttools.common.domain.template.TemplateException;
import com.gft.tsbo.agenttools.common.domain.template.Templates;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FieldSelectionTest {

    private static Schema object(Map<String, Schema> properties) {
        return new Schema("object", null, properties, List.of(), null, List.of(), null, null, false);
    }

    private static Schema arrayOf(Schema items) {
        return new Schema("array", null, Map.of(), List.of(), items, List.of(), null, null, false);
    }

    private static final Schema TASK = object(Map.of(
            "handle", Schema.ofType("string"),
            "title", Schema.ofType("string"),
            "status", Schema.ofType("string"),
            "lease-until", Schema.ofType("string"),
            "labels", arrayOf(Schema.ofType("string")),
            "refs", arrayOf(object(Map.of("id", Schema.ofType("string"), "rel", Schema.ofType("string")))),
            "vars", Schema.ofType("object")));

    private static final FilterType TASKS = new FilterType("task", TASK,
            Map.of(FieldData.DESCRIPTION, FieldKind.TEXT, FieldData.PATH, FieldKind.TEXT));

    private static FieldData task(Map<String, Object> frontmatter, Supplier<Object> description) {
        var virtuals = new LinkedHashMap<String, Supplier<Object>>();
        virtuals.put(FieldData.DESCRIPTION, description);
        virtuals.put(FieldData.PATH, () -> "tasks/T-0001.md");
        return new FieldData("task", frontmatter, virtuals);
    }

    @Nested
    class Fields {

        @Test
        void storedFieldsDotPathsAndVirtualFieldsAreAccepted() {
            var selection = FieldSelection.of(List.of("handle", "refs.rel", "vars.phase", "description"),
                    List.of(TASKS));

            assertEquals(List.of("handle", "refs.rel", "vars.phase", "description"), selection.names());
        }

        @Test
        void aRowHoldsEachFieldsValuesAndNullWhenAbsent() {
            var fm = Map.<String, Object>of("handle", "T-0001", "labels", List.of("a", "b"),
                    "refs", List.of(Map.of("id", "X", "rel", "uses"), Map.of("id", "Y", "rel", "covers")));
            var selection = FieldSelection.of(List.of("handle", "labels", "refs.rel", "status", "path"),
                    List.of(TASKS));

            var row = selection.row(task(fm, () -> null));

            assertEquals(List.of(List.of("T-0001"), List.of("a", "b"), List.of("uses", "covers")),
                    row.subList(0, 3));
            assertNull(row.get(3));
            assertEquals(List.of("tasks/T-0001.md"), row.get(4));
        }

        @Test
        void anUnknownFieldIsAUsageError() {
            var e = assertThrows(ToolException.class, () -> FieldSelection.of(List.of("titel"), List.of(TASKS)));

            assertEquals(2, e.problem().exit().code());
            assertTrue(e.getMessage().contains("titel"), e.getMessage());
        }

        @Test
        void anObjectFieldMustBeNamedByDotPath() {
            for (var field : List.of("refs", "vars")) {
                var e = assertThrows(ToolException.class, () -> FieldSelection.of(List.of(field), List.of(TASKS)));

                assertTrue(e.getMessage().contains("dot path"), e.getMessage());
            }
        }

        @Test
        void anEmptyListIsAUsageError() {
            assertThrows(ToolException.class, () -> FieldSelection.of(List.of(), List.of(TASKS)));
        }
    }

    @Nested
    class PrintData {

        private String print(String template, FieldData data) {
            return Templates.builder().build().parse("print", template).execute("print", data.data(TASKS));
        }

        @Test
        void aDeclaredButAbsentFieldIsNil() {
            var data = task(Map.of("handle", "T-0001"), () -> null);

            assertEquals("T-0001 <no value> <no value>", print("{{.handle}} {{.title}} {{.labels}}", data));
        }

        @Test
        void aHyphenatedFieldIsReadWithIndex() {
            var data = task(Map.of("lease-until", "2026-11-10T10:00:00.000000000Z"), () -> null);

            assertEquals("2026-11-10T10:00:00.000000000Z", print("{{index . \"lease-until\"}}", data));
        }

        @Test
        void anUndeclaredFieldFails() {
            var data = task(Map.of("handle", "T-0001"), () -> null);

            assertThrows(TemplateException.class, () -> print("{{.titel}}", data));
        }

        @Test
        void virtualFieldsAreComputedOnlyWhenRead() {
            var calls = new AtomicInteger();
            var data = task(Map.of("handle", "T-0001"), () -> {
                calls.incrementAndGet();
                return "Do it.";
            });

            assertEquals("T-0001", print("{{.handle}}", data));
            assertEquals(0, calls.get());
            assertEquals("Do it.", print("{{.description}}", data));
            assertEquals(1, calls.get());
        }
    }
}
