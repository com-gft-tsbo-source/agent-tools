package com.gft.tsbo.agenttools.common.domain.filter;

import java.util.List;
import java.util.Optional;

/**
 * The Tasks, Groups or Documents an operation returns, as {@code --format fields:} and {@code print:} see them
 * (Output fields and Print Templates): their fields in the response's order, and the types in scope that field names
 * are checked against.
 */
public record FieldObjects(List<FilterType> types, List<FieldData> items) {

    public FieldObjects {
        types = List.copyOf(types);
        items = List.copyOf(items);
    }

    /** The type of {@code item} among {@link #types}. */
    public Optional<FilterType> typeOf(FieldData item) {
        return types.stream().filter(t -> t.name().equals(item.type())).findFirst();
    }
}
