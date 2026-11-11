package com.gft.tsbo.agenttools.hello.port;

/** Receives the countdown's numbers as they are reached. */
public interface Ticks {

    void tick(long remaining);
}
