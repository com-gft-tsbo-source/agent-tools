package com.gft.tsbo.agenttools.hello.usecase;

import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.hello.port.Ticks;

/** Counts from a number down to zero. */
public final class CountDown {

    public static final long MAX = 100;

    private final Ticks ticks;

    public CountDown(Ticks ticks) {
        this.ticks = ticks;
    }

    /** @throws ToolException (rejected) when {@code from} is outside 0 to {@value #MAX} */
    public void run(long from) {
        if (from < 0 || from > MAX) {
            throw new ToolException(Problem.rejected("A countdown starts between 0 and " + MAX + ", not at " + from + "."));
        }
        for (long n = from; n >= 0; n--) {
            ticks.tick(n);
        }
    }
}
