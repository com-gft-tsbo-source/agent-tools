package com.gft.tsbo.agenttools.facts.domain;

/** An Extractor as a Scan names it: its name, unique in a Workspace, and its version. */
public record ExtractorId(String name, String version) {

    /** {@code <name>@<version>}, as its Facts name it. */
    public String text() {
        return name + "@" + version;
    }

    /** Whether {@code extractor}, the {@code <name>@<version>} of a Fact, is this one in any version. */
    public boolean madeFact(String extractor) {
        return extractor.startsWith(name + "@");
    }
}
