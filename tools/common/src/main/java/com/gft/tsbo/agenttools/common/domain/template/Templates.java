package com.gft.tsbo.agenttools.common.domain.template;

import com.gft.tsbo.agenttools.common.domain.template.Parser.Tree;
import com.gft.tsbo.agenttools.common.domain.template.TemplateException.Phase;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * A set of Go {@code text/template} templates (ADR 0004), with {@code missingkey=error} and no escaping.
 *
 * <p>Data is {@code null}, {@code Boolean}, {@code Long}/{@code Integer} (Go {@code int}), {@code Double} (Go
 * {@code float64}), {@code String}, {@code List} and {@code Map} with string keys, nested freely. Fields
 * ({@code .a.b}) look up map keys; a missing key is an error ({@code index} returns {@code nil} instead).
 * Templates can call only the registered functions ({@link Functions#standard()} by default).
 *
 * <p>Not thread-safe: the loader adds templates to the set while executing.
 */
public final class Templates {

    private static final Set<String> KEYWORDS = Set.of("block", "break", "continue", "define", "else", "end", "if",
            "nil", "range", "template", "with", "true", "false");

    private final String leftDelim;
    private final String rightDelim;
    private final Map<String, TemplateFunction> functions;
    private final TemplateLoader loader;
    private final Map<String, Tree> trees = new LinkedHashMap<>();

    private Templates(Builder builder) {
        this.leftDelim = builder.leftDelim;
        this.rightDelim = builder.rightDelim;
        this.functions = Collections.unmodifiableMap(new LinkedHashMap<>(builder.functions));
        this.loader = builder.loader;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {

        private String leftDelim = "{{";
        private String rightDelim = "}}";
        private final Map<String, TemplateFunction> functions = new LinkedHashMap<>(Functions.standard());
        private TemplateLoader loader = name -> Optional.empty();

        private Builder() {
        }

        /** Custom action delimiters, e.g. {@code [[ ]]}. Empty means the default. */
        public Builder delims(String left, String right) {
            this.leftDelim = left == null || left.isEmpty() ? "{{" : left;
            this.rightDelim = right == null || right.isEmpty() ? "}}" : right;
            return this;
        }

        /** Adds or replaces a function. */
        public Builder function(String name, TemplateFunction function) {
            if (!name.matches("[\\p{L}_][\\p{L}\\p{Nd}_]*") || KEYWORDS.contains(name)) {
                throw new IllegalArgumentException("not a valid function name: " + name);
            }
            functions.put(name, function);
            return this;
        }

        public Builder loader(TemplateLoader loader) {
            this.loader = loader;
            return this;
        }

        public Templates build() {
            return new Templates(this);
        }
    }

    /**
     * Parses {@code text} as template {@code name}, adding its {@code define}/{@code block} templates to the set.
     * A later definition replaces an earlier one unless it is empty.
     *
     * @throws TemplateException with phase {@code PARSE}
     */
    public Templates parse(String name, String text) {
        Parser.parse(name, text, leftDelim, rightDelim, functions.keySet()).forEach((n, tree) -> {
            Tree existing = trees.get(n);
            if (existing == null || !tree.isEmpty() || existing.isEmpty()) {
                trees.put(n, tree);
            }
        });
        return this;
    }

    public boolean isDefined(String name) {
        return trees.containsKey(name);
    }

    public Set<String> names() {
        return Collections.unmodifiableSet(trees.keySet());
    }

    /**
     * Executes template {@code name} over {@code data}.
     *
     * @throws TemplateException with phase {@code EXECUTE}, or {@code PARSE} when a loaded template is broken
     */
    public String execute(String name, Object data) {
        Tree tree = lookup(name);
        if (tree == null) {
            throw new TemplateException(Phase.EXECUTE, "template: no template \"" + name + "\" defined");
        }
        var out = new StringBuilder();
        try {
            Executor.execute(this, tree, data, out, 0);
        } catch (StackOverflowError e) {
            throw new TemplateException(Phase.EXECUTE, "template: " + name + ": nesting too deep", e);
        }
        return out.toString();
    }

    Tree lookup(String name) {
        Tree tree = trees.get(name);
        if (tree == null) {
            loader.load(name).ifPresent(text -> parse(name, text));
            tree = trees.get(name);
        }
        return tree;
    }

    TemplateFunction function(String name) {
        return functions.get(name);
    }
}
