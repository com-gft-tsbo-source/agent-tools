package com.gft.tsbo.agenttools.promptrunner.usecase;

import com.gft.tsbo.agenttools.common.domain.document.TypeRegistry;
import com.gft.tsbo.agenttools.common.port.References.Resolution;

import java.util.List;

/**
 * {@code resolve} of a Stub Owner: a ref to one of its types, in the form of a Handle or Document ID, is echoed
 * unchecked; anything else is missing. No Document is read.
 */
public final class StubResolve {

    private final TypeRegistry types;
    private final String executable;

    /** @param executable the Stub Owner, e.g. {@code at-prompt-runner} */
    public StubResolve(TypeRegistry types, String executable) {
        this.types = types;
        this.executable = executable;
    }

    public List<Resolution> resolve(List<String> refs) {
        return refs.stream().map(ref -> types.typeOf(ref).filter(t -> t.owner().equals(executable))
                .map(t -> Resolution.stub(ref, t.name())).orElseGet(() -> Resolution.missing(ref))).toList();
    }
}
