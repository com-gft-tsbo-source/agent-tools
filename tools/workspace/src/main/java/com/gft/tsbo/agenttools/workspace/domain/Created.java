package com.gft.tsbo.agenttools.workspace.domain;

/** A Document, Task or Group {@code init} created; {@code path} is relative to the Workspace root. */
public record Created(String handle, String type, String title, String path) {
}
