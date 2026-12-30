package com.gft.tsbo.agenttools.common.usecase;

import com.gft.tsbo.agenttools.common.adapter.yaml.SnakeYamlCodec;
import com.gft.tsbo.agenttools.common.domain.contract.Contract;
import com.gft.tsbo.agenttools.common.domain.contract.InvalidContractException;
import com.gft.tsbo.agenttools.common.port.YamlCodec;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ContractsTest {

    private final AtomicInteger parsed = new AtomicInteger();
    private final Contracts contracts = new Contracts(new YamlCodec() {
        private final YamlCodec yaml = new SnakeYamlCodec();

        @Override
        public Object parse(String text) {
            parsed.incrementAndGet();
            return yaml.parse(text);
        }

        @Override
        public String write(Object tree) {
            return yaml.write(tree);
        }
    });

    /** A contract of the Tool {@code j} with one operation, whose parameters and result have nested values. */
    private static String contract(String operationId) {
        return """
                openapi: 3.0.3
                info: {title: J, version: '1', x-tool: j}
                tags: [{name: at-j}]
                paths:
                  /x:
                    get:
                      operationId: %s
                      tags: [at-j]
                      parameters:
                        - {name: names, in: query, schema: {type: array, items: {type: string}, default: [a, b]}}
                      responses:
                        '200':
                          description: ok
                          content:
                            application/json:
                              schema:
                                type: object
                                required: [shape]
                                properties:
                                  shape:
                                    type: object
                                    default: {sizes: [1, {deep: [2]}], none: null}
                                    enum: [{sizes: [1]}, [3]]
                                  either: {anyOf: [{type: string}, {type: integer}]}
                        default: {description: problem}
                """.formatted(operationId);
    }

    @Test
    void theSameTextIsLoadedOnceAndGivesTheSameContract() {
        var first = contracts.load(contract("x.show"), "first.yaml");

        assertSame(first, contracts.load(new String(contract("x.show")), "second.yaml"));
        assertEquals(1, parsed.get());
    }

    @Test
    void twoTextsUnderTheSameToolNameGiveTwoContracts() {
        var show = contracts.load(contract("x.show"), "openapi.yaml");
        var list = contracts.load(contract("x.list"), "openapi.yaml");

        assertEquals(show.tool(), list.tool());
        assertEquals("x.show", show.operations().get(0).id());
        assertEquals("x.list", list.operations().get(0).id());
    }

    @Test
    void anInvalidContractIsCheckedAndReportedOnEveryCall() {
        var text = contract("Not_An_Id");

        var first = assertThrows(InvalidContractException.class, () -> contracts.load(text, "first.yaml"));
        var second = assertThrows(InvalidContractException.class, () -> contracts.load(text, "second.yaml"));

        assertEquals(first.violations(), second.violations());
        assertTrue(second.getMessage().contains("second.yaml"), second.getMessage());
        assertEquals(2, parsed.get());
    }

    @Test
    void noPartOfALoadedContractCanBeModified() throws ReflectiveOperationException {
        var contract = contracts.load(contract("x.show"), "openapi.yaml");

        var shape = contract.operations().get(0).result().properties().get("shape");
        assertEquals(List.of(1L, Map.of("deep", List.of(2L))), ((Map<?, ?>) shape.defaultValue()).get("sizes"));
        assertEquals(List.of("a", "b"), contract.operations().get(0).parameters().get(0).schema().defaultValue());
        assertUnmodifiable(contract, "contract");
    }

    /** Every record, list and map reachable from {@code value} refuses changes, and every leaf is immutable. */
    private static void assertUnmodifiable(Object value, String at) throws ReflectiveOperationException {
        if (value instanceof Record node) {
            for (var component : node.getClass().getRecordComponents()) {
                assertUnmodifiable(component.getAccessor().invoke(node), at + "." + component.getName());
            }
        } else if (value instanceof List<?> list) {
            assertThrows(UnsupportedOperationException.class, () -> list.add(null), at);
            assertThrows(UnsupportedOperationException.class, list::clear, at);
            for (int i = 0; i < list.size(); i++) {
                assertUnmodifiable(list.get(i), at + "[" + i + "]");
            }
        } else if (value instanceof Map<?, ?> map) {
            assertThrows(UnsupportedOperationException.class, () -> map.put(null, null), at);
            assertThrows(UnsupportedOperationException.class, map::clear, at);
            for (var entry : map.entrySet()) {
                assertUnmodifiable(entry.getValue(), at + "." + entry.getKey());
            }
        } else {
            assertTrue(value == null || value instanceof String || value instanceof Number
                    || value instanceof Boolean || value instanceof Enum<?>, () -> at + " is a " + value.getClass());
        }
    }

    @Test
    void severalThreadsLoadAtOnce() throws Exception {
        int threads = 8;
        int texts = 4;
        var start = new CyclicBarrier(threads);
        var pool = Executors.newFixedThreadPool(threads);
        try {
            var tasks = new ArrayList<Callable<List<Contract>>>();
            for (int t = 0; t < threads; t++) {
                tasks.add(() -> {
                    start.await();
                    var loaded = new ArrayList<Contract>();
                    for (int i = 0; i < texts; i++) {
                        loaded.add(contracts.load(contract("x.show" + i), "openapi.yaml"));
                    }
                    return loaded;
                });
            }
            List<Contract> first = null;
            for (var future : pool.invokeAll(tasks)) {
                var loaded = future.get();
                first = first == null ? loaded : first;
                for (int i = 0; i < texts; i++) {
                    assertNotNull(loaded.get(i));
                    assertSame(first.get(i), loaded.get(i));
                }
            }
        } finally {
            pool.shutdownNow();
        }
        assertEquals(texts, parsed.get());
    }
}
