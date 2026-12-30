package com.gft.tsbo.agenttools.template.usecase;

import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.document.DocumentIssue;
import com.gft.tsbo.agenttools.common.domain.document.TypeRegistry;
import com.gft.tsbo.agenttools.common.domain.template.PromptTemplate;
import com.gft.tsbo.agenttools.common.domain.template.TemplateException;
import com.gft.tsbo.agenttools.common.domain.template.Templates;
import com.gft.tsbo.agenttools.common.port.TextFiles;
import com.gft.tsbo.agenttools.common.usecase.DocumentCodec;
import com.gft.tsbo.agenttools.common.usecase.TemplateSearchPath;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;
import java.util.regex.Pattern;

/** Finds, renders and checks Prompt Templates (Template tool syntax and features). */
public final class PromptTemplates {

    private static final Pattern COMMAND = Pattern.compile("\\b(at-[a-z][a-z0-9-]*)((?:[ \\t]+[a-z][a-z0-9.-]*)+)");
    /** What starts a hand-off to the human: a code span holding the session's command prefix (Human hand-offs). */
    private static final String HAND_OFF = "`! ";
    private static final Pattern PARTIAL = Pattern.compile("\\{\\{-?\\s*(?:template|block)\\s+\"([^\"]+)\"");

    /**
     * The data to render with, where each {@code vars} key came from, and the dotted paths {@code --set} overrode.
     */
    public record Input(Map<String, Object> data, Map<String, String> sources, Set<String> overridden) {
    }

    /** The name a template from stdin goes by. */
    public static final String STDIN = "-";

    private final TextFiles files;
    private final DocumentCodec codec;
    private final TemplateSearchPath searchPath;
    /** executable → operation words → is an Agent Command. */
    private final Map<String, Map<String, Boolean>> commands;

    public PromptTemplates(TextFiles files, DocumentCodec codec, TemplateSearchPath searchPath,
            Map<String, Map<String, Boolean>> commands) {
        this.files = files;
        this.codec = codec;
        this.searchPath = searchPath;
        this.commands = commands;
    }

    public Map<String, Object> which(String name, Map<String, String> fields) {
        var lookup = searchPath.find(name, fields);
        var tried = new ArrayList<Object>();
        for (var attempt : lookup.tried()) {
            var view = new LinkedHashMap<String, Object>();
            view.put("entry", attempt.entry());
            if (attempt.file() != null) {
                view.put("file", attempt.file());
            }
            view.put("found", attempt.found());
            if (attempt.skipped() != null) {
                view.put("skipped", attempt.skipped());
            }
            tried.add(view);
        }
        var result = new LinkedHashMap<String, Object>();
        result.put("template", name);
        result.put("placeholders", fields);
        result.put("search-path", searchPath.entries());
        result.put("tried", tried);
        result.put("found", lookup.found().map(Path::toString).orElse(null));
        return result;
    }

    private Path find(String name, Map<String, String> fields) {
        return searchPath.find(name, fields).found().orElseThrow(() -> new ToolException(Problem.notFound(
                "No template '" + name + "' along the search path " + searchPath.entries()
                        + "; run 'at-template which' to see where it was looked for.")));
    }

    private PromptTemplate read(Path file) {
        return PromptTemplate.of(codec.parse(files.read(file).orElse("")));
    }

    /** @throws ToolException usage (exit 2) for a missing variable or unmet {@code requires} */
    public Map<String, Object> render(String name, Map<String, String> fields, Input input) {
        var file = find(name, fields);
        return render(name, read(file), file.toString(), fields, input);
    }

    /**
     * Renders a template given as text, e.g. from stdin; it reports as {@link #STDIN}.
     *
     * @throws ToolException usage (exit 2) for a missing variable or unmet {@code requires}
     */
    public Map<String, Object> renderText(String text, Map<String, String> fields, Input input) {
        PromptTemplate template;
        try {
            template = PromptTemplate.of(codec.parse(text));
        } catch (IllegalArgumentException e) {
            throw ToolException.usage("The template from stdin has broken frontmatter: " + e.getMessage());
        }
        return render(STDIN, template, STDIN, fields, input);
    }

    private Map<String, Object> render(String name, PromptTemplate template, String reported,
            Map<String, String> fields, Input input) {
        var missing = template.requires().stream().filter(path -> resolve(input.data(), path).isEmpty()).toList();
        if (!missing.isEmpty()) {
            throw ToolException.usage("Template " + name + " requires " + missing + ", which the data lacks.");
        }
        var used = new LinkedHashSet<String>();
        var templates = Templates.builder()
                .loader(partial -> searchPath.find(partial, fields).found()
                        .map(p -> read(p).text()))
                .build();
        String prompt;
        try {
            prompt = templates.parse(name, template.text()).execute(name, Tracking.wrap(input.data(), "", used));
        } catch (TemplateException | IllegalArgumentException e) {
            // IllegalArgumentException: a partial's frontmatter is broken
            throw ToolException.usage("Template " + name + " does not render: " + e.getMessage());
        }
        var variables = new ArrayList<Object>();
        for (var path : used) {
            variables.add(Map.of("name", path, "source", source(path, input)));
        }
        var warnings = new ArrayList<String>();
        String kind = input.data().get("vars") instanceof Map<?, ?> v && v.get("kind") instanceof String k ? k : null;
        if (kind != null && !template.kinds().isEmpty() && !template.kinds().contains(kind)) {
            warnings.add("Template " + name + " supports the kinds " + template.kinds() + ", not '" + kind + "'.");
        }
        var result = new LinkedHashMap<String, Object>();
        result.put("prompt", prompt);
        result.put("template", reported);
        result.put("variables-used", variables);
        result.put("warnings", warnings);
        return result;
    }

    private static String source(String path, Input input) {
        // the path, or a path above it, that --set overrode
        for (var prefix = path; prefix != null; ) {
            if (input.overridden().contains(prefix)) {
                return "--set";
            }
            int dot = prefix.lastIndexOf('.');
            prefix = dot < 0 ? null : prefix.substring(0, dot);
        }
        String[] parts = path.split("\\.");
        if (parts.length > 1 && parts[0].equals("vars")) {
            return input.sources().getOrDefault(parts[1], "unknown");
        }
        return parts[0].equals("task") || parts[0].equals("inputs") || parts[0].equals("group")
                || parts[0].equals("execute") || parts[0].equals("embedded") || parts[0].equals("review")
                ? "task" : parts[0].equals(TicketPrompts.TICKET) ? "ticket" : "unknown";
    }

    private static Optional<Object> resolve(Map<String, Object> data, String path) {
        Object node = data;
        for (var part : path.split("\\.")) {
            if (!(node instanceof Map<?, ?> map) || !map.containsKey(part)) {
                return Optional.empty();
            }
            node = map.get(part);
        }
        return Optional.ofNullable(node);
    }

    // --- lint

    /** Checks every {@code *.md} under {@code dirs}; partials ({@code _partials/}) need no frontmatter. */
    public List<DocumentIssue> lint(List<Path> dirs, Path base, TypeRegistry types) {
        var issues = new ArrayList<DocumentIssue>();
        for (var dir : dirs) {
            for (var file : files.glob(dir, "**/*.md")) {
                lintFile(file, base, types, issues);
            }
        }
        return issues;
    }

    /**
     * Checks the templates {@code names} (Listing and linting by name): each a name along the search path,
     * {@code path:<file>}, or {@link #STDIN} for the text {@code stdin} gives, reported as {@code -} and checked as
     * a template, not a partial.
     *
     * @throws ToolException not found (exit 3) for a name no template answers, before anything is checked
     */
    public List<DocumentIssue> lint(List<String> names, Supplier<String> stdin, Path base, TypeRegistry types) {
        var found = new LinkedHashMap<String, Path>();
        names.stream().filter(n -> !n.equals(STDIN)).forEach(n -> found.put(n, find(n, Map.of())));
        var issues = new ArrayList<DocumentIssue>();
        for (var name : names) {
            if (name.equals(STDIN)) {
                lintText(stdin.get(), STDIN, false, types, issues);
            } else {
                lintFile(found.get(name), base, types, issues);
            }
        }
        return issues;
    }

    private void lintFile(Path file, Path base, TypeRegistry types, List<DocumentIssue> issues) {
        String where = base.relativize(file.toAbsolutePath().normalize()).toString().replace('\\', '/');
        lintText(files.read(file).orElse(""), where, isPartial(file), types, issues);
    }

    private void lintText(String text, String where, boolean isPartial, TypeRegistry types,
            List<DocumentIssue> issues) {
        PromptTemplate template;
        try {
            template = PromptTemplate.of(codec.parse(text));
        } catch (IllegalArgumentException e) {
            issues.add(DocumentIssue.error(where, e.getMessage()));
            return;
        }
        template.check().forEach(p -> issues.add(DocumentIssue.error(where, p)));
        for (var output : template.outputs()) {
            String type = String.valueOf(output.get("type"));
            if (types.type(type).isEmpty()) {
                issues.add(DocumentIssue.error(where, "output type '" + type + "' is not a Document Type."));
            }
            if (output.get("kind") instanceof String kind && types.findingKinds().kind(kind).isEmpty()) {
                issues.add(DocumentIssue.error(where, "output kind '" + kind + "' is not a Finding Kind."));
            }
        }
        try {
            Templates.builder().build().parse(where, template.text());
        } catch (TemplateException e) {
            issues.add(DocumentIssue.error(where, e.getMessage()));
        }
        var fields = template.role() == null ? Map.<String, String>of() : Map.of("role", template.role());
        var matcher = PARTIAL.matcher(template.text());
        while (matcher.find()) {
            String partial = matcher.group(1);
            boolean defined = template.text().contains("define \"" + partial + "\"");
            if (!defined && searchPath.find(partial, fields).found().isEmpty()) {
                issues.add(DocumentIssue.error(where, "partial '" + partial + "' is not found along the search path."));
            }
        }
        for (var declared : template.agentCommands()) {
            if (!isAgentCommand(declared)) {
                issues.add(DocumentIssue.error(where, "agent-commands lists '" + declared
                        + "', which is not an Agent Command."));
            }
        }
        var used = new LinkedHashSet<String>();
        var commandMatcher = COMMAND.matcher(template.text());
        while (commandMatcher.find()) {
            // A human command the Agent asks the human to run, `! at-task approve …`, is no use of it.
            if (!template.text().startsWith(HAND_OFF, commandMatcher.start() - HAND_OFF.length())) {
                command(commandMatcher.group(1), commandMatcher.group(2)).ifPresent(used::add);
            }
        }
        for (var command : used) {
            if (!isAgentCommand(command)) {
                issues.add(DocumentIssue.error(where, "uses '" + command + "', which is a command for humans; "
                        + "Prompt Templates may use only Agent Commands."));
            } else if (!template.agentCommands().contains(command) && !isPartial) {
                issues.add(DocumentIssue.warning(where, "uses '" + command + "' without listing it in "
                        + "agent-commands."));
            }
        }
    }

    private static boolean isPartial(Path file) {
        for (var segment : file) {
            if (segment.toString().equals("_partials")) {
                return true;
            }
        }
        return false;
    }

    /** The longest known command at the start of {@code words}, as {@code at-x words}. */
    private Optional<String> command(String executable, String words) {
        var operations = commands.get(executable);
        if (operations == null) {
            return Optional.empty();
        }
        var parts = words.trim().split("\\s+");
        for (int n = parts.length; n > 0; n--) {
            String candidate = String.join(" ", List.of(parts).subList(0, n)).toLowerCase(Locale.ROOT);
            if (operations.containsKey(candidate)) {
                return Optional.of(executable + " " + candidate);
            }
        }
        return Optional.empty();
    }

    private boolean isAgentCommand(String command) {
        int space = command.indexOf(' ');
        if (space < 0) {
            return false;
        }
        var operations = commands.get(command.substring(0, space));
        return operations != null && Boolean.TRUE.equals(operations.get(command.substring(space + 1)));
    }

    /** Records each data path a template reads ({@code vars.table}, {@code task.title}). */
    static final class Tracking extends LinkedHashMap<String, Object> {
        private static final long serialVersionUID = 1L;
        private final String prefix;
        private final transient Set<String> used;

        private Tracking(Map<?, ?> source, String prefix, Set<String> used) {
            this.prefix = prefix;
            this.used = used;
            source.forEach((k, v) -> super.put(String.valueOf(k), wrap(v, prefix + k + ".", used)));
        }

        static Map<String, Object> wrap(Map<String, Object> data, String prefix, Set<String> used) {
            return new Tracking(data, prefix, used);
        }

        private static Object wrap(Object value, String prefix, Set<String> used) {
            return value instanceof Map<?, ?> map ? new Tracking(map, prefix, used) : value;
        }

        @Override
        public Object get(Object key) {
            Object value = super.get(key);
            if (containsKey(key) && !(value instanceof Map)) {
                used.add(prefix + key);
            }
            return value;
        }
    }
}
