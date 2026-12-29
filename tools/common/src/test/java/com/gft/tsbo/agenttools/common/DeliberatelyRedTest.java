package com.gft.tsbo.agenttools.common;

import static org.junit.jupiter.api.Assertions.fail;

import org.junit.jupiter.api.Test;

class DeliberatelyRedTest {
    @Test
    void ciShowsThisFailure() {
        fail("T-0151: shows that CI turns red; never merged");
    }
}
