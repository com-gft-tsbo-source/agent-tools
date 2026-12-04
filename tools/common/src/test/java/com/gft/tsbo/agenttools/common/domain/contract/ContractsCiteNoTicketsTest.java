package com.gft.tsbo.agenttools.common.domain.contract;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** The contracts of all Tools, which are their help texts, cite no ticket: they state the behaviour. */
class ContractsCiteNoTicketsTest {

    @Test
    void noContractContainsATicketHandle() throws IOException {
        var contracts = new ArrayList<Path>();
        try (Stream<Path> tools = Files.list(Path.of("..").toAbsolutePath().normalize())) {
            tools.map(t -> t.resolve("src/main/resources/openapi.yaml")).filter(Files::isRegularFile)
                    .forEach(contracts::add);
        }
        assertTrue(contracts.size() >= 7, "the contracts of the Tools are found: " + contracts);
        var offending = new ArrayList<String>();
        for (var contract : contracts) {
            List<String> lines = Files.readAllLines(contract, StandardCharsets.UTF_8);
            for (int i = 0; i < lines.size(); i++) {
                if (lines.get(i).contains("TICKET-")) {
                    offending.add(contract.getParent().getParent().getParent().getParent().getFileName() + ":" + (i + 1));
                }
            }
        }
        assertTrue(offending.isEmpty(), "contracts cite a ticket at " + offending);
    }
}
