package com.gft.tsbo.agenttools.promptrunner.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.gft.tsbo.agenttools.common.adapter.markdown.CommonmarkMarkdownParser;
import com.gft.tsbo.agenttools.promptrunner.domain.PlannedGroups.Group;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The Groups of a Transformation Plan and the faults that keep it from being read. */
class PlannedGroupsTest {

    private static PlannedGroups read(String body) {
        return PlannedGroups.of(new CommonmarkMarkdownParser().outline(body));
    }

    private static void assertFaults(String body, String... faults) {
        assertEquals(List.of(faults), read(body).faults());
    }

    @Test
    void theGroupsAreTheHeadingsOfTheirSectionInOrder() {
        var read = read("""
                # Plan

                ## Before

                ### Not a Group

                ## Groups

                Text, `### also: none`.

                ### p2: P2 - First: the start

                #### Notes

                ### `p1`: Second

                ## Rolling wave

                ### Neither
                """);

        assertEquals(List.of(), read.faults());
        assertEquals(List.of(new Group("p2", "P2 - First: the start"), new Group("p1", "Second")), read.groups());
    }

    @Test
    void theSectionIsThereOnceAndHasGroups() {
        assertFaults("## Phases\n\n### p1: First\n", "it has no section '## Groups'");
        assertFaults("## Groups\n\n### p1: First\n\n## Groups\n\n### p2: Second\n",
                "it has more than one section '## Groups'");
        assertFaults("## Groups\n\nNone yet.\n\n## More\n\n### p1: First\n",
                "its section Groups has no heading '### <key>: <title>'");
    }

    @Test
    void everyHeadingHasAKeyWithoutSpacesAndATitle() {
        for (var heading : List.of("First", "p 1: First", "p1:", ": First", "p1 : First", "p1:First")) {
            assertFaults("## Groups\n\n### p0: Zero\n\n### " + heading + "\n",
                    "the heading '### " + heading + "' under Groups is not '### <key>: <title>'");
        }
    }

    @Test
    void aKeyOccursOnceAndEveryFaultIsNamed() {
        assertFaults("## Groups\n\n### p1: First\n\n### Other\n\n### p1: Again\n\n### p1: Once more\n",
                "the heading '### Other' under Groups is not '### <key>: <title>'",
                "the key 'p1' occurs more than once under Groups");
    }
}
