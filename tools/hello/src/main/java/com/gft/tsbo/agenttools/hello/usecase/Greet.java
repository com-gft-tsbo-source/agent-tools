package com.gft.tsbo.agenttools.hello.usecase;

import com.gft.tsbo.agenttools.hello.domain.Greeting;

/** Greets someone, in the given language or the configured default. */
public final class Greet {

    private final Greeting.Language defaultLanguage;

    public Greet(Greeting.Language defaultLanguage) {
        this.defaultLanguage = defaultLanguage;
    }

    public Greeting greet(String name, Greeting.Language language, boolean shout) {
        return Greeting.of(name, language != null ? language : defaultLanguage, shout);
    }
}
