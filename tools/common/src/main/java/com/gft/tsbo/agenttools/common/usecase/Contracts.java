package com.gft.tsbo.agenttools.common.usecase;

import com.gft.tsbo.agenttools.common.domain.contract.Contract;
import com.gft.tsbo.agenttools.common.domain.contract.InvalidContractException;
import com.gft.tsbo.agenttools.common.port.YamlCodec;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The contracts loaded so far, each found by its text and loaded once through {@link LoadContract} (TICKET-0195).
 * {@code Launcher.main} creates the one of the JVM; several threads may use it at once, and share what it returns.
 */
public final class Contracts {

    private final LoadContract loader;
    private final Map<String, Contract> loaded = new ConcurrentHashMap<>();

    public Contracts(YamlCodec yaml) {
        this.loader = new LoadContract(yaml);
    }

    /**
     * The contract {@code text} holds. An invalid one is not kept: every call checks and reports it.
     *
     * @param source names the contract in error messages, e.g. its resource URL
     * @throws InvalidContractException listing every problem found
     */
    public Contract load(String text, String source) {
        return loaded.computeIfAbsent(text, t -> loader.load(t, source));
    }
}
