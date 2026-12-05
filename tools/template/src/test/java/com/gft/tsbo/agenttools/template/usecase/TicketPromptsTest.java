package com.gft.tsbo.agenttools.template.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** The Question of a ticket's body, as {@link TicketPrompts} hands it to a template. */
class TicketPromptsTest {

    @Test
    void takesTheQuestionUpToTheNextSectionKeepingAFencedHeading() {
        var body = """
                # Parser

                ## Question

                Which one?

                ```
                ## not a section
                ```

                ## Resolution

                LR.
                """;
        assertEquals("Which one?\n\n```\n## not a section\n```", TicketPrompts.question(body));
    }

    @Test
    void isEmptyWithoutAQuestion() {
        assertEquals("", TicketPrompts.question("# Parser\n\n## History\n"));
    }
}
