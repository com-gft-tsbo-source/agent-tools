package com.gft.tsbo.agenttools.common.domain;

/** The text is not a well-formed Document (frontmatter not closed, or not a YAML mapping). */
public class DocumentFormatException extends IllegalArgumentException {

    public DocumentFormatException(String message) {
        super(message);
    }

    public DocumentFormatException(String message, Throwable cause) {
        super(message, cause);
    }
}
