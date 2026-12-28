package com.gft.tsbo.agenttools.workspace.port;

import com.gft.tsbo.agenttools.workspace.domain.Created;
import com.gft.tsbo.agenttools.workspace.domain.TargetArchitecture;
import com.gft.tsbo.agenttools.workspace.domain.TransformationKind;
import java.util.List;

/** The Transformation Briefs of the Document store. */
public interface Briefs {

    record Brief(String handle, String title, String status) {
    }

    /** A draft with the body skeleton of its type. */
    Created create(String title, TransformationKind kind, TargetArchitecture target);

    /** Those in {@code draft} or {@code review}. */
    List<Brief> unapproved();
}
