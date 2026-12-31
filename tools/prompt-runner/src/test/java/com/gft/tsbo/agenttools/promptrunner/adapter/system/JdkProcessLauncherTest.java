package com.gft.tsbo.agenttools.promptrunner.adapter.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.promptrunner.domain.ProcessResult;
import com.gft.tsbo.agenttools.promptrunner.domain.ProcessResult.End;
import com.gft.tsbo.agenttools.promptrunner.port.Interruption;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class JdkProcessLauncherTest {

    /** The process under test: echoes stdin, names its directory and variable on stderr, exits with 3. */
    public static final class Echo {
        public static void main(String[] args) throws IOException {
            System.out.write(System.in.readAllBytes());
            System.out.flush();
            System.err.println(Path.of("").toAbsolutePath().getFileName() + " " + System.getenv("AT_TEST"));
            System.exit(3);
        }
    }

    /** Ends without reading its stdin. */
    public static final class Deaf {
        public static void main(String[] args) {
            System.exit(4);
        }
    }

    /** Starts a child that would outlive it, names it on stdout and hangs, its stdin unread. */
    public static final class Parent {
        public static void main(String[] args) throws Exception {
            var child = new ProcessBuilder(java(Hang.class)).inheritIO().start();
            System.out.println(child.pid());
            System.out.flush();
            Thread.sleep(60_000);
        }
    }

    public static final class Hang {
        public static void main(String[] args) throws InterruptedException {
            Thread.sleep(60_000);
        }
    }

    /** Guards some work once its JVM is ending, as after a Ctrl-C that came early. */
    public static final class GuardAtTheEnd {
        public static void main(String[] args) {
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                var interruption = new ShutdownInterruption();
                System.out.println(interruption.guard(interruption::requested) + " "
                        + interruption.guard(interruption::requested));
                System.out.flush();
            }));
        }
    }

    private static final Duration MINUTE = Duration.ofMinutes(1);

    @TempDir
    Path dir;

    private static JdkProcessLauncher launcher() {
        return new JdkProcessLauncher(Interruption.none());
    }

    private static void assertKilledWithItsChild(End end, ProcessResult result) {
        assertEquals(end, result.end());
        assertTrue(result.duration().toSeconds() < 30, result.duration().toString());
        long child = Long.parseLong(result.stdout().strip());
        assertFalse(ProcessHandle.of(child).filter(ProcessHandle::isAlive).isPresent(), "the child is killed too");
    }

    private static List<String> java(Class<?> main) {
        return List.of(Path.of(System.getProperty("java.home"), "bin", "java").toString(), "-cp",
                System.getProperty("java.class.path"), main.getName());
    }

    @Test
    void passesStdinDirectoryAndEnvironmentAndKeepsTheStreamsApart() {
        // Larger than the pipes, so that writing and reading must go on side by side.
        String prompt = "漢字 → ✓\n".repeat(20_000);

        var result = launcher().run(java(Echo.class), dir, Map.of("AT_TEST", "set"), prompt, MINUTE);

        assertEquals(3, result.exitCode());
        assertEquals(prompt, result.stdout());
        assertEquals(dir.getFileName() + " set", result.stderr().strip());
        assertTrue(result.duration().toNanos() > 0);
    }

    @Test
    void aProcessThatNeverReadsItsStdinEndsWithItsOwnExitCode() {
        var result = launcher().run(java(Deaf.class), dir, Map.of(), "x".repeat(1_000_000), MINUTE);

        assertEquals(4, result.exitCode());
    }

    @Test
    void aCommandThatCannotStartIsExit127() {
        var result = launcher().run(List.of("no-such-ai-cli"), dir, Map.of(), "", MINUTE);

        assertEquals(127, result.exitCode());
        assertEquals(End.NOT_STARTED, result.end());
        assertTrue(result.stderr().startsWith("Cannot start 'no-such-ai-cli'"), result.stderr());
    }

    @Test
    void atTheTimeoutTheProcessAndItsChildrenAreKilledAndTheirOutputIsKept() {
        // More stdin than the pipe holds: writing it must not hold up the timeout.
        var result = launcher().run(java(Parent.class), dir, Map.of(), "x".repeat(1_000_000), Duration.ofSeconds(4));

        assertKilledWithItsChild(End.TIMED_OUT, result);
    }

    @Test
    void anInterruptionKillsTheProcessAndItsChildren() throws Exception {
        var interruption = new ShutdownInterruption();
        var signal = new Thread(() -> {
            try {
                Thread.sleep(4_000);
            } catch (InterruptedException e) {
                return;
            }
            interruption.request();
        });
        signal.start();

        var result = new JdkProcessLauncher(interruption).run(java(Parent.class), dir, Map.of(), "", MINUTE);
        signal.join();

        assertKilledWithItsChild(End.INTERRUPTED, result);
        var next = new JdkProcessLauncher(interruption).run(java(Echo.class), dir, Map.of(), "", MINUTE);
        assertEquals(End.INTERRUPTED, next.end(), "nothing starts any more");
    }

    @Test
    void aGuardWithinAnotherRunsItsWorkAlsoOnceTheRunnerIsAskedToEnd() {
        var interruption = new ShutdownInterruption();

        String done = interruption.guard(() -> {
            interruption.request();
            return interruption.guard(() -> "inner") + interruption.requested();
        });

        assertEquals("innertrue", done);
    }

    /** The JVM takes no hook any more, so the work has to learn at once that nobody waits for it. */
    @Test
    void aGuardOnceTheJvmIsEndingDoesItsWorkAsInterrupted() {
        var result = launcher().run(java(GuardAtTheEnd.class), dir, Map.of(), "", MINUTE);

        assertEquals("true true", result.stdout().strip(), result.stderr());
        assertEquals("", result.stderr());
    }

    /** An Agent must not work on without its runner. */
    @Test
    void anErrorOfTheRunnerKillsTheProcess() throws Exception {
        var before = ProcessHandle.current().children().map(ProcessHandle::pid).toList();
        var started = new ArrayList<ProcessHandle>();
        var broken = new Interruption() {
            @Override
            public <T> T guard(Supplier<T> work) {
                return work.get();
            }

            @Override
            public boolean requested() {
                return false;
            }

            @Override
            public void request() {
            }

            @Override
            public Runnable onRequest(Runnable action) {
                ProcessHandle.current().children().filter(p -> !before.contains(p.pid())).forEach(started::add);
                throw new StackOverflowError("deep");
            }
        };

        assertThrows(StackOverflowError.class,
                () -> new JdkProcessLauncher(broken).run(java(Hang.class), dir, Map.of(), "", MINUTE));
        assertThrows(StackOverflowError.class,
                () -> new JdkProcessLauncher(broken).attach(java(Hang.class), dir, Map.of()));

        assertTrue(started.size() >= 2, started.toString());
        for (var process : started) {
            process.onExit().get(20, TimeUnit.SECONDS);
        }
    }

    /** Each action ends only once the other has begun, as two Agents that take their time to end. */
    @Test
    void theActionsRunSideBySide() {
        var interruption = new ShutdownInterruption();
        var together = new CyclicBarrier(2);
        var ran = new AtomicInteger();
        Runnable action = () -> {
            try {
                together.await(20, TimeUnit.SECONDS);
                ran.incrementAndGet();
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        };
        interruption.onRequest(action);
        interruption.onRequest(action);

        interruption.request();

        assertEquals(2, ran.get());
    }

    @Test
    void anActionTakenBackDoesNotRun() {
        var interruption = new ShutdownInterruption();
        var ran = java.util.Collections.synchronizedList(new java.util.ArrayList<String>());
        interruption.onRequest(() -> ran.add("first")).run();
        interruption.onRequest(() -> ran.add("second"));

        interruption.request();

        assertEquals(List.of("second"), ran);
    }

    @Test
    void attachesAProcessToItsOwnStreamsAndKeepsNoneOfThem() {
        var result = launcher().attach(java(Deaf.class), dir, Map.of());

        assertEquals(4, result.exitCode());
        assertEquals(End.EXITED, result.end());
        assertEquals("", result.stdout() + result.stderr());
        assertEquals(End.NOT_STARTED, launcher().attach(List.of("no-such-program"), dir, Map.of()).end());
    }
}
