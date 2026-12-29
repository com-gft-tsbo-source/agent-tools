package com.gft.tsbo.agenttools.workspace.adapter.task;

import com.gft.tsbo.agenttools.common.port.operation.InvocationContext;
import com.gft.tsbo.agenttools.workspace.adapter.Trees;
import com.gft.tsbo.agenttools.workspace.domain.Created;
import com.gft.tsbo.agenttools.workspace.port.Tasks;
import java.util.List;
import java.util.Map;

/** {@link Tasks} on {@code at-task}, called in this JVM. */
public final class AtTaskTasks implements Tasks {

    private static final String AT_TASK = "at-task";

    private final InvocationContext context;

    public AtTaskTasks(InvocationContext context) {
        this.context = context;
    }

    @Override
    public Created createGroup(String key, String title, String description) {
        return Trees.created(context.call(AT_TASK, "group.create", Map.of(),
                Map.of("key", key, "title", title, "description", description)));
    }

    /** With {@code work-on-task} until the template {@code meta/detail-group} exists. */
    @Override
    public Created createDetailTask(String group, String title, String description, String brief) {
        return Trees.created(context.call(AT_TASK, "create", Map.of(), Map.of("title", title, "group", group,
                "role", "meta", "template", "work-on-task", "review", "human", "task-type", "group-detail", "description",
                description,
                "inputs", List.of(Map.of("name", "brief", "id", brief)))));
    }

    @Override
    public List<String> statuses() {
        var listed = (Map<?, ?>) context.call(AT_TASK, "list", Map.of("all", true), null);
        return Trees.maps(listed.get("groups")).stream().flatMap(g -> Trees.maps(g.get("tasks")).stream())
                .map(t -> Trees.text(t, "status")).toList();
    }
}
