package com.gft.tsbo.agenttools.promptrunner.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.gft.tsbo.agenttools.promptrunner.domain.ProcessResult;
import com.gft.tsbo.agenttools.promptrunner.domain.ProcessResult.End;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class TurnTest {

    /** Each process ends only once all are on, while the work around them is done one at a time. */
    @Test
    void theProcessesAreOnTogetherAndTheWorkAroundThemIsNot() throws Exception {
        var turn = new Turn();
        var together = new CyclicBarrier(3);
        var launcher = turn.around((command, directory, environment, stdin, timeout) -> {
            try {
                together.await(20, TimeUnit.SECONDS);
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
            return new ProcessResult(0, "", "", Duration.ZERO, End.EXITED);
        });
        var working = new AtomicInteger();
        var most = new AtomicInteger();
        Runnable work = () -> {
            most.accumulateAndGet(working.incrementAndGet(), Math::max);
            Thread.yield();
            working.decrementAndGet();
        };

        var runs = Stream.generate(() -> CompletableFuture.supplyAsync(() -> turn.hold(() -> {
            work.run();
            var result = launcher.run(List.of("x"), Path.of("."), Map.of(), "", Duration.ofSeconds(1));
            work.run();
            return result.exitCode();
        }), task -> new Thread(task).start())).limit(3).toList();

        for (var run : runs) {
            assertEquals(0, run.get(30, TimeUnit.SECONDS));
        }
        assertEquals(1, most.get());
    }
}
