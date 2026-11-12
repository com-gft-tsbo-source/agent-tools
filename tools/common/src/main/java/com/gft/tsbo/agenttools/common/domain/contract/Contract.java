package com.gft.tsbo.agenttools.common.domain.contract;

import java.util.List;
import java.util.Optional;

/**
 * A Tool's OpenAPI contract, reduced to what the adapters derive their interface from.
 *
 * @param tool        {@code info.x-tool}: the Tool name, equal to its Maven artifactId
 * @param executables the executables the Tool declares (top-level {@code tags})
 */
public record Contract(String tool, String title, String version, String description, List<String> executables,
                       List<Operation> operations) {

    public Contract {
        executables = List.copyOf(executables);
        operations = List.copyOf(operations);
    }

    /** The operations an executable exposes: those tagged with its name, with the words it gives them. */
    public List<Operation> operationsOf(String executable) {
        return operations.stream().filter(op -> op.tags().contains(executable)).map(op -> op.in(executable)).toList();
    }

    public Optional<Operation> operation(String id) {
        return operations.stream().filter(op -> op.id().equals(id)).findFirst();
    }
}
