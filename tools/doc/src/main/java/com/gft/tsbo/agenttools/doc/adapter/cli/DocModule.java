package com.gft.tsbo.agenttools.doc.adapter.cli;

import com.gft.tsbo.agenttools.common.adapter.json.GsonJsonCodec;
import com.gft.tsbo.agenttools.common.adapter.markdown.CommonmarkMarkdownParser;
import com.gft.tsbo.agenttools.common.adapter.yaml.SnakeYamlCodec;
import com.gft.tsbo.agenttools.common.domain.Workspace;
import com.gft.tsbo.agenttools.common.domain.document.DocumentType;
import com.gft.tsbo.agenttools.common.port.operation.InvocationContext;
import com.gft.tsbo.agenttools.common.port.operation.OperationHandler;
import com.gft.tsbo.agenttools.common.port.operation.OperationRequest;
import com.gft.tsbo.agenttools.common.port.operation.Result;
import com.gft.tsbo.agenttools.common.port.operation.ToolModule;
import com.gft.tsbo.agenttools.common.usecase.DocumentCodec;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore;
import com.gft.tsbo.agenttools.common.usecase.LoadTypes;
import com.gft.tsbo.agenttools.doc.domain.Scope;
import com.gft.tsbo.agenttools.doc.usecase.Documents;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;

/**
 * Composition root of the doc Tool ({@code at-doc}, {@code at-spec}): wires the Workspace's Document store, one
 * handler per operation. {@code spec.*} operations read within {@link Scope#SPEC}, the others the whole store.
 */
public final class DocModule implements ToolModule {

    /** The doc Tool's index: {@code .agent-tools/index/documents.json}. */
    public static final String INDEX = "documents";

    private final GsonJsonCodec json = new GsonJsonCodec();
    private final DocumentCodec codec = new DocumentCodec(new SnakeYamlCodec(), new CommonmarkMarkdownParser());

    @Override
    public String name() {
        return "doc";
    }

    @Override
    public Map<String, OperationHandler> handlers() {
        var h = new LinkedHashMap<String, OperationHandler>();
        h.put("find", ok((docs, r) -> docs.find(Scope.DOC, filters(r), r.page())));
        h.put("list", ok((docs, r) -> docs.find(Scope.DOC, filters(r), r.page())));
        h.put("show", ok((docs, r) -> docs.show(Scope.DOC, document(r))));
        h.put("reindex", ok((docs, r) -> docs.reindex()));
        h.put("spec.list", ok((docs, r) -> docs.find(Scope.SPEC, filters(r), r.page())));
        h.put("spec.show", ok((docs, r) -> docs.show(Scope.SPEC, document(r))));
        return h;
    }

    private OperationHandler ok(BiFunction<Documents, OperationRequest, Object> call) {
        return (request, context) -> Result.ok(call.apply(documents(context), request));
    }

    /** The Documents of the context's Workspace: every type's directory {@code docs/<type>/}. */
    private Documents documents(InvocationContext context) {
        var workspace = context.requireWorkspace();
        var types = new LoadTypes(context.files(), json).require(context.environment().installation(),
                context.workspace());
        var store = new DocumentStore(workspace, INDEX, directories(workspace, types.types().stream()
                .map(DocumentType::name).toList()), context.files(), codec, json, types, context.clock(),
                new SecureRandom());
        return new Documents(store);
    }

    private static List<Path> directories(Workspace workspace, List<String> types) {
        return types.stream().map(name -> workspace.root().resolve("docs").resolve(name)).toList();
    }

    private static Documents.Filters filters(OperationRequest r) {
        return new Documents.Filters(r.string("type").map(List::of).orElse(List.of()), strings(r, "status"),
                strings(r, "where"), r.string("ref-to").orElse(null), r.string("rel").orElse(null),
                r.string("ref-from").orElse(null), r.string("covers").orElse(null), r.string("grep").orElse(null),
                r.string("fields").map(f -> Arrays.stream(f.split(",")).map(String::strip)
                        .filter(s -> !s.isEmpty()).toList()).orElse(List.of()));
    }

    private static String document(OperationRequest r) {
        return r.string("document").orElseThrow();
    }

    private static List<String> strings(OperationRequest r, String name) {
        return r.parameter(name).map(raw -> raw instanceof List<?> l ? l.stream().map(String::valueOf).toList()
                : List.of(String.valueOf(raw))).orElse(List.of());
    }
}
