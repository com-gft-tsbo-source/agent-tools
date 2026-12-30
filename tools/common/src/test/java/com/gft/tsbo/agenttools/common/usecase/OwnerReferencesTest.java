package com.gft.tsbo.agenttools.common.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.gft.tsbo.agenttools.common.domain.Config;
import com.gft.tsbo.agenttools.common.domain.Workspace;
import com.gft.tsbo.agenttools.common.domain.document.TypeRegistry;
import com.gft.tsbo.agenttools.common.domain.document.TypeRegistry.SchemaFile;
import com.gft.tsbo.agenttools.common.port.Environment;
import com.gft.tsbo.agenttools.common.port.References;
import com.gft.tsbo.agenttools.common.port.References.Resolution;
import com.gft.tsbo.agenttools.common.port.TextFiles;
import com.gft.tsbo.agenttools.common.port.operation.InvocationContext;
import com.gft.tsbo.agenttools.common.port.operation.Result;
import java.time.Clock;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;

class OwnerReferencesTest {

    private static final TypeRegistry TYPES = TypeRegistry.build(List.of(
            new SchemaFile("document.schema.json", true, Map.of("properties", Map.of("id", Map.of("type", "string")))),
            new SchemaFile("adr.schema.json", true, Map.of("x-prefix", "ADR", "x-owner", "at-doc")),
            new SchemaFile("spec.schema.json", true, Map.of("x-prefix", "SPEC", "x-owner", "at-doc")),
            new SchemaFile("task.schema.json", true, Map.of("x-prefix", "T", "x-owner", "at-task")),
            new SchemaFile("run.schema.json", true, Map.of("x-prefix", "RUN", "x-owner", "at-prompt-runner"))),
            Set.of("at-doc", "at-task", "at-prompt-runner"));

    /** What the context was asked: executable, operationId and the refs, per call. */
    private final List<String> calls = new ArrayList<>();
    private final List<List<String>> localCalls = new ArrayList<>();

    /** The doc store's own answers: ADR-0001 exists. */
    private final References local = refs -> {
        localCalls.add(List.copyOf(refs));
        var out = new LinkedHashMap<String, Resolution>();
        refs.forEach(r -> out.put(r, r.equals("ADR-0001")
                ? new Resolution(r, "ADR-01M7MR02CTYGYD04HCNCK2QAZX", "ADR-0001", "adr", "An ADR", "approved", 3L, 2L, false)
                : Resolution.missing(r)));
        return out;
    };

    private OwnerReferences references() {
        return new OwnerReferences(TYPES, Set.of("at-doc", "at-spec"), local, context());
    }

    @Test
    void ownRefsResolveLocallyAndOthersOncePerOwnerInTheOrderGiven() {
        var answers = references().resolve(List.of("T-0001", "ADR-0001", "RUN-0003", "T-0002", "SPEC-0009",
                "NOPE-0001", "not a ref"));

        assertEquals(List.of("at-task resolve [T-0001, T-0002]", "at-prompt-runner resolve [RUN-0003]"), calls);
        assertEquals(List.of(List.of("ADR-0001", "SPEC-0009")), localCalls);
        assertEquals(List.of("T-0001", "ADR-0001", "RUN-0003", "T-0002", "SPEC-0009", "NOPE-0001", "not a ref"),
                List.copyOf(answers.keySet()));
        assertEquals(new Resolution("T-0001", "T-01M7MR02CTYGYD04HCNCK2QAZX", "T-0001", "task", "A Task", "open",
                4L), answers.get("T-0001"));
        assertEquals(Resolution.missing("T-0002"), answers.get("T-0002"));
        assertEquals("ADR-0001", answers.get("ADR-0001").handle());
        assertEquals(Resolution.stub("RUN-0003", "run"), answers.get("RUN-0003"));
        assertEquals(Resolution.missing("SPEC-0009"), answers.get("SPEC-0009"));
        assertEquals(Resolution.missing("NOPE-0001"), answers.get("NOPE-0001"));
        assertEquals(Resolution.missing("not a ref"), answers.get("not a ref"));
    }

    @Test
    void anotherOwnersAnswerIsAskedOnceOwnRefsEveryTime() {
        var references = references();
        references.resolve(List.of("T-0001", "ADR-0001"));
        references.resolve(List.of("T-0001", "ADR-0001"));

        assertEquals(List.of("at-task resolve [T-0001]"), calls);
        assertEquals(2, localCalls.size());
    }

    @Test
    void anAnswerTreeReadsBackAsTheResolution() {
        var found = new Resolution("T-0001", "T-01M7MR02CTYGYD04HCNCK2QAZX", "T-0001", "task", "A Task", "open", 4L);
        assertEquals(Map.of("ref", "T-0001", "id", "T-01M7MR02CTYGYD04HCNCK2QAZX", "handle", "T-0001", "type", "task",
                "title", "A Task", "status", "open", "revision", 4L), found.toTree());
        assertEquals(Map.of("ref", "T-0009", "missing", true), Resolution.missing("T-0009").toTree());
        assertEquals(Map.of("ref", "RUN-0003", "id", "RUN-0003", "type", "run", "stub", true),
                Resolution.stub("RUN-0003", "run").toTree());
        var document = new Resolution("ADR-0001", "ADR-01M7MR02CTYGYD04HCNCK2QAZX", "ADR-0001", "adr", "An ADR",
                "approved", 3L, 2L, false);
        assertEquals(3L, document.toTree().get("revision"));
        assertEquals(2L, document.toTree().get("content-revision"));
        for (var resolution : List.of(found, document, Resolution.missing("T-0009"), Resolution.stub("RUN-0003", "run"))) {
            assertEquals(resolution, Resolution.fromTree(resolution.toTree()));
        }
    }

    /** A context answering {@code resolve} as at-task (T-0001 exists) and at-prompt-runner (a Stub Owner) would. */
    private InvocationContext context() {
        return new InvocationContext() {
            @Override
            public InvocationContext in(Workspace workspace) {
                throw new UnsupportedOperationException();
            }

            @Override
            public Result callOrStop(String executable, String operationId, Map<String, Object> parameters,
                    Object body) {
                throw new UnsupportedOperationException();
            }

            @Override
            public Object call(String executable, String operationId, Map<String, Object> parameters, Object body) {
                @SuppressWarnings("unchecked")
                var refs = (List<String>) parameters.get("refs");
                calls.add(executable + " " + operationId + " " + refs);
                var results = new ArrayList<Object>();
                for (var ref : refs) {
                    results.add(executable.equals("at-prompt-runner") ? Resolution.stub(ref, "run").toTree()
                            : ref.equals("T-0001") ? new Resolution(ref, "T-01M7MR02CTYGYD04HCNCK2QAZX", "T-0001",
                                    "task", "A Task", "open", 4L).toTree()
                            : Resolution.missing(ref).toTree());
                }
                return Map.of("results", results);
            }

            @Override
            public Config config() {
                throw new UnsupportedOperationException();
            }

            @Override
            public Optional<Workspace> workspace() {
                return Optional.empty();
            }

            @Override
            public Workspace requireWorkspace() {
                throw new UnsupportedOperationException();
            }

            @Override
            public Environment environment() {
                throw new UnsupportedOperationException();
            }

            @Override
            public Logger logger() {
                return Logger.getAnonymousLogger();
            }

            @Override
            public Clock clock() {
                return Clock.systemUTC();
            }

            @Override
            public TextFiles files() {
                throw new UnsupportedOperationException();
            }

            @Override
            public Map<String, String> graphClasses() {
                return Map.of();
            }

            @Override
            public Set<String> executables() {
                return Set.of("at-doc", "at-spec", "at-task", "at-prompt-runner");
            }

            @Override
            public List<com.gft.tsbo.agenttools.common.domain.contract.Contract> contracts() {
                return List.of();
            }

            @Override
            public String stdin() {
                throw new UnsupportedOperationException();
            }

            @Override
            public void emit(String event, Object data) {
                throw new UnsupportedOperationException();
            }
        };
    }
}
