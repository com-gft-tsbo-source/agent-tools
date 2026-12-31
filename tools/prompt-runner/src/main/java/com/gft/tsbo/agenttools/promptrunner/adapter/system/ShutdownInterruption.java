package com.gft.tsbo.agenttools.promptrunner.adapter.system;

import com.gft.tsbo.agenttools.promptrunner.port.Interruption;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/** {@link Interruption} on a shutdown hook of the JVM, which Ctrl-C and SIGTERM start. */
public final class ShutdownInterruption implements Interruption {

    /** How long the hook waits for the work to end, so that a stuck release does not keep the JVM alive. */
    private static final Duration LIMIT = Duration.ofSeconds(60);

    private final List<Runnable> actions = new ArrayList<>();
    private boolean requested;
    private boolean guarding;

    @Override
    public <T> T guard(Supplier<T> work) {
        if (!enter()) {
            // Once the JVM is ending it takes no further hook, and the outer guard waits already.
            return work.get();
        }
        var done = new CountDownLatch(1);
        var hook = new Thread(() -> {
            request();
            await(done);
        }, "interruption");
        try {
            try {
                Runtime.getRuntime().addShutdownHook(hook);
            } catch (IllegalStateException shuttingDown) {
                // The signal came before the work began. Nobody waits for it any more, which it has to know.
                request();
            }
            return work.get();
        } finally {
            leave();
            done.countDown();
            try {
                Runtime.getRuntime().removeShutdownHook(hook);
            } catch (IllegalStateException shuttingDown) {
                // the hook is running or has run, or was never added
            }
        }
    }

    private synchronized boolean enter() {
        boolean outermost = !guarding;
        guarding = true;
        return outermost;
    }

    private synchronized void leave() {
        guarding = false;
    }

    private static void await(CountDownLatch done) {
        try {
            done.await(LIMIT.toSeconds(), TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * What the hook does. The actions run side by side: each may take seconds to end its process, and the JVM waits
     * only for a limited time.
     */
    @Override
    public void request() {
        List<Runnable> run;
        synchronized (this) {
            requested = true;
            run = List.copyOf(actions);
            actions.clear();
        }
        var threads = new ArrayList<Thread>();
        for (var action : run) {
            var thread = Thread.ofPlatform().name("ending").unstarted(action);
            try {
                thread.start();
                threads.add(thread);
            } catch (OutOfMemoryError noThreadLeft) {
                action.run();
            }
        }
        for (var thread : threads) {
            try {
                thread.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    @Override
    public synchronized boolean requested() {
        return requested;
    }

    @Override
    public Runnable onRequest(Runnable action) {
        synchronized (this) {
            if (!requested) {
                actions.add(action);
                return () -> withdraw(action);
            }
        }
        action.run();
        return () -> { };
    }

    private synchronized void withdraw(Runnable action) {
        actions.remove(action);
    }
}
