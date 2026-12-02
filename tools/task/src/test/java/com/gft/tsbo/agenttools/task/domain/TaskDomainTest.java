package com.gft.tsbo.agenttools.task.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.gft.tsbo.agenttools.common.domain.document.DocumentId;
import com.gft.tsbo.agenttools.common.domain.document.DocumentIndex;
import com.gft.tsbo.agenttools.common.domain.document.Handle;
import com.gft.tsbo.agenttools.common.domain.document.History;
import com.gft.tsbo.agenttools.common.domain.document.Ulid;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.Test;

class TaskDomainTest {

    private static final Random RANDOM = new Random(5);

    private static Entry entry(String type, String prefix, int number, Object... fields) {
        var fm = new LinkedHashMap<String, Object>();
        fm.put("revision", 1L);
        for (int i = 0; i < fields.length; i += 2) {
            fm.put((String) fields[i], fields[i + 1]);
        }
        var id = new DocumentId(prefix, Ulid.next(number, RANDOM));
        return new Entry(new DocumentIndex.Entry(id, new Handle(prefix, number), type, "tasks/x.md", fm));
    }

    private static List<String> handles(List<Entry> entries) {
        return entries.stream().map(e -> e.handle().toString()).toList();
    }

    @Test
    void plannedOrderIsGroupOrderThenDependenciesThenTaskOrder() {
        var early = entry("group", "G", 0, "key", "default");
        var late = entry("group", "G", 1, "key", "late", "order", -1.0);
        var t1 = entry("task", "T", 1, "group", "default");
        var t3 = entry("task", "T", 3, "group", "late");
        var t2 = entry("task", "T", 2, "group", "default",
                "refs", List.of(Map.of("id", t1.id(), "rel", "depends-on")), "order", 0.5);
        var order = new PlannedOrder(List.of(early, late, t1, t2, t3));
        assertEquals(List.of("G-0001", "G-0000"), handles(order.groups()));
        // late is moved first; within default, T-0002 (order 0.5) waits for its dependency T-0001
        assertEquals(List.of("T-0003", "T-0001", "T-0002"), handles(order.tasks()));
    }

    @Test
    void historyAppendsBelowTheDescriptionAndKeepsIt() {
        String body = History.append("Do it.\n", "2026-11-11T09:00:00Z", 1L, "human:a", null, Operations.CREATE,
                "created");
        body = History.append(body, "2026-11-11T10:00:00Z", null, "agent:coder", "RUN-0001", Operations.LOG,
                "halfway\nthere");
        assertEquals("Do it.\n\n## History\n\n- 2026-11-11T09:00:00Z r1 human:a create content — created\n"
                + "- 2026-11-11T10:00:00Z agent:coder run RUN-0001 log lifecycle — halfway there\n", body);
        assertEquals("Do it.\n", History.description(body));
        assertEquals(2, History.entries(body).size());
        assertEquals("## History\n\n- t a log lifecycle — x\n", History.append("", "t", null, "a", null,
                Operations.LOG, "x"));
    }
}
