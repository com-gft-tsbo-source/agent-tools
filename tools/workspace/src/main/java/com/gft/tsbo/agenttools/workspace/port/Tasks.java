package com.gft.tsbo.agenttools.workspace.port;

import com.gft.tsbo.agenttools.workspace.domain.Created;
import java.util.List;

/** The Task List of the Workspace. */
public interface Tasks {

    Created createGroup(String key, String title, String description);

    /** @param brief the Handle of the Brief, the Task's input: it waits until the Brief is approved */
    Created createDetailTask(String group, String title, String description, String brief);

    /** The stored status of every entry, done and cancelled ones included. */
    List<String> statuses();
}
