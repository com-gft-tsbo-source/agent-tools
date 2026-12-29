package com.gft.tsbo.agenttools.common.testing;

import com.gft.tsbo.agenttools.common.adapter.system.ShellFinder;

import java.io.IOException;
import org.junit.jupiter.api.Assumptions;

/** The bash the Tools run, for tests that start one themselves: on Windows never WSL's. */
public final class Bash {

    private Bash() {
    }

    /** The program to start; the test is skipped where there is none. */
    public static String required() {
        var bash = ShellFinder.system().find("bash").filter(Bash::starts);
        Assumptions.assumeTrue(bash.isPresent(), "bash is needed");
        return bash.orElseThrow();
    }

    private static boolean starts(String bash) {
        try {
            return new ProcessBuilder(bash, "-c", "true").start().waitFor() == 0;
        } catch (IOException e) {
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }
}
