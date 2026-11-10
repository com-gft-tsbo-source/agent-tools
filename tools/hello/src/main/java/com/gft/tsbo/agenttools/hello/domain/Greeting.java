package com.gft.tsbo.agenttools.hello.domain;

import java.util.Locale;

/** A greeting in one language. */
public record Greeting(String text, Language language) {

    public enum Language {
        EN("Hello"), DE("Hallo");

        private final String salutation;

        Language(String salutation) {
            this.salutation = salutation;
        }

        public static Language of(String code) {
            return valueOf(code.toUpperCase(Locale.ROOT));
        }
    }

    public static Greeting of(String name, Language language, boolean shout) {
        var text = language.salutation + ", " + name + "!";
        return new Greeting(shout ? text.toUpperCase(Locale.ROOT) : text, language);
    }
}
