package com.gft.tsbo.agenttools.common.usecase;

import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.document.DocumentType;
import com.gft.tsbo.agenttools.common.domain.document.TypeRegistry;
import com.gft.tsbo.agenttools.common.port.References;
import com.gft.tsbo.agenttools.common.port.operation.InvocationContext;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * {@link References} grouped by owner: refs whose type the calling Tool owns resolve locally from its own index;
 * the others go to their owner's {@code resolve}, one call per owner through {@link InvocationContext#call}. The
 * answers of other owners are kept for the life of the instance, i.e. one invocation; the Tool's own are always
 * read anew, since its own writes change them.
 */
public final class OwnerReferences implements References {

    private final TypeRegistry types;
    private final Set<String> own;
    private final References local;
    private final InvocationContext context;
    private final Map<String, Resolution> called = new HashMap<>();

    /**
     * @param own   the executables of the calling Tool: their types resolve through {@code local}
     * @param local the Tool's own store answering for its types
     */
    public OwnerReferences(TypeRegistry types, Set<String> own, References local, InvocationContext context) {
        this.types = types;
        this.own = Set.copyOf(own);
        this.local = local;
        this.context = context;
    }

    @Override
    public Map<String, Resolution> resolve(Collection<String> refs) {
        var answers = new HashMap<String, Resolution>();
        var byOwner = new LinkedHashMap<String, List<String>>();
        for (var ref : new LinkedHashSet<>(refs)) {
            var owner = types.typeOf(ref).map(DocumentType::owner);
            if (owner.isEmpty()) {
                answers.put(ref, Resolution.missing(ref));
            } else if (called.containsKey(ref)) {
                answers.put(ref, called.get(ref));
            } else {
                byOwner.computeIfAbsent(owner.get(), o -> new ArrayList<>()).add(ref);
            }
        }
        byOwner.forEach((owner, asked) -> {
            if (own.contains(owner)) {
                answers.putAll(local.resolve(asked));
            } else {
                var answered = call(owner, asked);
                called.putAll(answered);
                answers.putAll(answered);
            }
        });
        var out = new LinkedHashMap<String, Resolution>();
        for (var ref : refs) {
            out.put(ref, answers.getOrDefault(ref, Resolution.missing(ref)));
        }
        return out;
    }

    private Map<String, Resolution> call(String owner, List<String> refs) {
        var answer = context.call(owner, RESOLVE, Map.of("refs", refs), null);
        if (!(answer instanceof Map<?, ?> tree) || !(tree.get("results") instanceof List<?> results)) {
            throw new ToolException(Problem.internal(owner + " " + RESOLVE + " answered without results."));
        }
        var out = new HashMap<String, Resolution>();
        for (var item : results) {
            if (item instanceof Map<?, ?> map) {
                var resolution = Resolution.fromTree(map);
                out.put(resolution.ref(), resolution);
            }
        }
        return out;
    }
}
