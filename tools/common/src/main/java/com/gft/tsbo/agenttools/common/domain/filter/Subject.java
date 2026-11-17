package com.gft.tsbo.agenttools.common.domain.filter;

import java.util.List;

/** An object a Filter Expression is evaluated against: a Task, Group or Document. */
public interface Subject {

    /** Its Document Type. */
    String type();

    /** Every value at the dot path, lists flattened; empty when the field is absent. */
    List<Object> values(String path);
}
