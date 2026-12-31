package com.gft.tsbo.agenttools.promptrunner.usecase;

import com.gft.tsbo.agenttools.promptrunner.domain.RunSubject;

/** Told that a Run is held: its Task is started or its ticket claimed, and its Agent starts next. */
@FunctionalInterface
public interface RunStarted {

    RunStarted NOBODY = (run, subject) -> { };

    void started(String run, RunSubject subject);
}
