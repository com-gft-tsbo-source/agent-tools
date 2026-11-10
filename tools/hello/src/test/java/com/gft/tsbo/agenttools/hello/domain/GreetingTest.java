package com.gft.tsbo.agenttools.hello.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GreetingTest {

    @Test
    void greetsInTheLanguage() {
        assertEquals(new Greeting("Hallo, Ada!", Greeting.Language.DE), Greeting.of("Ada", Greeting.Language.DE, false));
    }

    @Test
    void shouts() {
        assertEquals("HELLO, ADA!", Greeting.of("Ada", Greeting.Language.EN, true).text());
    }
}
