package com.gft.tsbo.agenttools.common.adapter.cli;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * A {@code --format} that shows the objects of an {@code x-cli-objects} operation rather than its body (Output
 * fields and Print Templates): accepted only on the command line.
 */
public sealed interface ObjectFormat {

    String FIELDS = "fields:";
    String PRINT = "print:";

    /** {@code fields:<f1>,<f2>,…}: a Markdown table of these fields. */
    record Fields(List<String> names) implements ObjectFormat {
    }

    /** {@code print:<template>}: a Print Template, inline, {@code @<file>} or {@code -} for stdin. */
    record Print(String source) implements ObjectFormat {
    }

    /** The object format {@code value} names; empty when it names none. */
    static Optional<ObjectFormat> parse(String value) {
        if (value.startsWith(FIELDS)) {
            var names = Arrays.stream(value.substring(FIELDS.length()).split(",")).map(String::strip)
                    .filter(s -> !s.isEmpty()).toList();
            return Optional.of(new Fields(names));
        }
        if (value.startsWith(PRINT)) {
            return Optional.of(new Print(value.substring(PRINT.length())));
        }
        return Optional.empty();
    }

    static boolean names(String value) {
        return value.startsWith(FIELDS) || value.startsWith(PRINT);
    }
}
