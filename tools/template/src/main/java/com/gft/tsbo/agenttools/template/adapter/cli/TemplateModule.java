package com.gft.tsbo.agenttools.template.adapter.cli;

import com.gft.tsbo.agenttools.common.adapter.json.GsonJsonCodec;
import com.gft.tsbo.agenttools.common.adapter.markdown.CommonmarkMarkdownParser;
import com.gft.tsbo.agenttools.common.adapter.yaml.SnakeYamlCodec;
import com.gft.tsbo.agenttools.common.domain.Config;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.document.DocumentIssue;
import com.gft.tsbo.agenttools.common.domain.document.TypeRegistry;
import com.gft.tsbo.agenttools.common.port.operation.InvocationContext;
import com.gft.tsbo.agenttools.common.port.operation.OperationHandler;
import com.gft.tsbo.agenttools.common.port.operation.OperationRequest;
import com.gft.tsbo.agenttools.common.port.operation.Result;
import com.gft.tsbo.agenttools.common.port.operation.TaskPrompts;
import com.gft.tsbo.agenttools.common.port.operation.ToolModule;
import com.gft.tsbo.agenttools.common.usecase.DocumentCodec;
import com.gft.tsbo.agenttools.common.usecase.LoadTypes;
import com.gft.tsbo.agenttools.common.usecase.TemplateSearchPath;
import com.gft.tsbo.agenttools.template.adapter.roadmap.AtRoadmapTickets;
import com.gft.tsbo.agenttools.template.domain.Overrides;
import com.gft.tsbo.agenttools.template.usecase.PromptTemplates;
import com.gft.tsbo.agenttools.template.usecase.PromptTemplates.Input;
import com.gft.tsbo.agenttools.template.usecase.TicketPrompts;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.ServiceLoader;

/** Composition root of {@code at-template}. */
public final class TemplateModule implements ToolModule {

    private final SnakeYamlCodec yaml = new SnakeYamlCodec();
    private final GsonJsonCodec json = new GsonJsonCodec();
    private final DocumentCodec codec = new DocumentCodec(yaml, new CommonmarkMarkdownParser());

    @Override
    public String name() {
        return "template";
    }

    @Override
    public Map<String, OperationHandler> handlers() {
        return Map.of(
                "render", this::render,
                "which", this::which,
                "lint", this::lint);
    }

    /**
     * The template name, the placeholder values and, with {@code --task}, the Task's data, with {@code --ticket} the
     * ticket's; for a Preflight Prompt also the Execute Prompt it includes as {@code execute}; for a Task awaiting
     * the human the Prompt of the Stage that consulted, which the Dialogue's Prompt includes as
     * {@code consulted.prompt}; for a Task whose review an Agent does the Task's own Prompt, which the review's Prompt
     * includes as {@code review.prompt}.
     */
    private record Call(String name, Map<String, String> fields, Input input, Included execute, Included consulted,
                        Included reviewed) {
    }

    /**
     * A template another Prompt includes, with its own placeholder values; the Prompt of a consulting Preflight with
     * the Execute Prompt it includes in turn.
     */
    private record Included(String name, Map<String, String> fields, Included execute) {
    }

    private Call call(OperationRequest request, InvocationContext context) {
        var fields = new HashMap<String, String>();
        String name = request.string("template").orElse(null);
        Map<String, Object> data = new LinkedHashMap<>();
        Map<String, String> sources = new LinkedHashMap<>();
        var tasks = ServiceLoader.load(TaskPrompts.class).findFirst();
        Included execute = null;
        Included consulted = null;
        Included reviewed = null;
        if (request.string("stage").isPresent() && request.string("task").isEmpty()) {
            throw ToolException.usage("--stage chooses the Stage of a Task; give the Task with --task.");
        }
        if (request.string("ticket").isPresent() && request.string("task").isPresent()) {
            throw ToolException.usage("A Prompt is for a Task or for a ticket; give --task or --ticket, not both.");
        }
        if (request.string("task").isPresent()) {
            var prompt = taskPrompts().promptData(context, request.string("task").get(),
                    request.string("stage").orElse(null));
            data.putAll(prompt.data());
            sources.putAll(prompt.sources());
            fields.put("group", prompt.group());
            if (prompt.role() != null) {
                fields.put("role", prompt.role());
            }
            if (name == null) {
                name = prompt.template();
            }
            execute = included(prompt.execute(), fields);
            if (prompt.consulted() != null) {
                var stage = prompt.consulted();
                if (stage.template() == null) {
                    throw ToolException.usage("The Task has no template for the Prompt of its " + stage.stage()
                            + ", which the Prompt of its Dialogue includes.");
                }
                var stageFields = withRole(fields, stage.role());
                consulted = new Included(stage.template(), stageFields, included(stage.execute(), stageFields));
            }
            if (prompt.reviewed() != null && prompt.reviewed().template() != null) {
                reviewed = new Included(prompt.reviewed().template(), withRole(fields, prompt.reviewed().role()), null);
            }
        } else {
            if (request.string("ticket").isPresent()) {
                var prompt = ticketPrompt(request, context);
                data.put(TicketPrompts.TICKET, prompt.data());
                if (name == null) {
                    name = prompt.template();
                }
            }
            if (context.workspace().isPresent() && tasks.isPresent()) {
                var vars = tasks.get().workspaceVars(context);
                data.put("vars", vars.values());
                sources.putAll(vars.sources());
            } else {
                data.put("vars", configVars(context.config()));
                configVars(context.config()).keySet().forEach(k -> sources.put(k, "workspace config"));
            }
        }
        request.string("group").ifPresent(g -> fields.put("group", g));
        request.string("role").ifPresent(r -> fields.put("role", r));
        if (name == null) {
            throw ToolException.usage("Name a template with --template, or a Task that has one with --task.");
        }
        var vars = new LinkedHashMap<String, Object>(map(data.get("vars")));
        request.string("vars").ifPresent(file -> {
            var path = context.environment().workingDirectory().resolve(file);
            var text = context.files().read(path).orElseThrow(() -> ToolException.usage("No vars file " + file + "."));
            if (!(yaml.parse(text) instanceof Map<?, ?> fileVars)) {
                throw ToolException.usage("The vars file " + file + " is not a mapping.");
            }
            fileVars.forEach((k, v) -> {
                vars.put(String.valueOf(k), v);
                sources.put(String.valueOf(k), "--vars " + file);
            });
        });
        for (var pair : request.parameter("var").map(v -> (List<?>) v).orElse(List.of())) {
            String text = String.valueOf(pair);
            int eq = text.indexOf('=');
            if (eq <= 0) {
                throw ToolException.usage("--var takes key=value, not '" + text + "'.");
            }
            vars.put(text.substring(0, eq), text.substring(eq + 1));
            sources.put(text.substring(0, eq), "--var");
        }
        data.put("vars", vars);
        var overridden = new LinkedHashSet<String>();
        for (var assignment : request.parameter("set").map(v -> (List<?>) v).orElse(List.of())) {
            overridden.add(Overrides.set(data, String.valueOf(assignment)));
        }
        return new Call(name, fields, new Input(data, sources, overridden), execute, consulted, reviewed);
    }

    /** The Execute Prompt a Preflight Prompt includes, or {@code null} for any other Stage. */
    private static Included included(TaskPrompts.Execute execute, Map<String, String> fields) {
        if (execute == null) {
            return null;
        }
        if (execute.template() == null) {
            throw ToolException.usage("The Task has no template for its Execute Prompt, which its Preflight Prompt "
                    + "includes.");
        }
        return new Included(execute.template(), withRole(fields, execute.role()), null);
    }

    /** The placeholder values with the role replaced, or removed without one. */
    private static Map<String, String> withRole(Map<String, String> fields, String role) {
        var changed = new HashMap<String, String>(fields);
        changed.remove("role");
        if (role != null) {
            changed.put("role", role);
        }
        return changed;
    }

    private static boolean fromStdin(OperationRequest request) {
        return request.string("template").filter(PromptTemplates.STDIN::equals).isPresent();
    }

    private Result render(OperationRequest request, InvocationContext context) {
        var call = call(request, context);
        var templates = templates(request, context);
        var input = call.input();
        if (call.consulted() != null) {
            var stage = call.consulted();
            var stageInput = stage.execute() == null ? input : withExecute(input,
                    templates.render(stage.execute().name(), stage.execute().fields(), asExecute(input)).get("prompt"));
            input = withPrompt(input, "consulted", templates.render(stage.name(), stage.fields(),
                    embedded(stageInput)).get("prompt"));
        }
        if (call.reviewed() != null) {
            input = withPrompt(input, "review", templates.render(call.reviewed().name(), call.reviewed().fields(),
                    embedded(input)).get("prompt"));
        }
        if (call.execute() != null) {
            input = withExecute(input, templates.render(call.execute().name(), call.execute().fields(),
                    asExecute(input)).get("prompt"));
        }
        return Result.ok(fromStdin(request)
                ? templates.renderText(context.stdin(), call.fields(), input)
                : templates.render(call.name(), call.fields(), input));
    }

    /**
     * The data as the Execute Prompt sees it, embedded in a Preflight's: {@code task.stage} is {@code execute}, and
     * {@code task.human} follows the mode that applies, since its Run starts after the Preflight's (Interaction Modes
     * in the Tools item 4).
     */
    private static Input asExecute(Input input) {
        var data = new LinkedHashMap<String, Object>(embedded(input).data());
        var task = new LinkedHashMap<String, Object>(map(data.get("task")));
        task.put("stage", TaskPrompts.EXECUTE);
        if (map(task.get("interaction")).get("human") instanceof Boolean human
                && !input.overridden().contains("task.human")) {
            task.put("human", human);
        }
        data.put("task", task);
        return new Input(data, input.sources(), input.overridden());
    }

    /**
     * The data of a Prompt embedded in another: {@code embedded} is true, so that the answers of the human show only
     * in the outermost Prompt (Answered Blockers and Dialogue Decisions in the Task Prompts).
     */
    private static Input embedded(Input input) {
        var data = new LinkedHashMap<String, Object>(input.data());
        data.put("embedded", true);
        return new Input(data, input.sources(), input.overridden());
    }

    /** The data of a Preflight Prompt: the Execute Prompt's text as {@code execute}. */
    private static Input withExecute(Input input, Object prompt) {
        var data = new LinkedHashMap<String, Object>(input.data());
        data.put("execute", prompt);
        return new Input(data, input.sources(), input.overridden());
    }

    /**
     * The data of a Prompt that includes another one as {@code <key>.prompt}: a Dialogue's with the consulting Stage's
     * as {@code consulted.prompt}, a review's with the Task's own as {@code review.prompt}.
     */
    private static Input withPrompt(Input input, String key, Object prompt) {
        var data = new LinkedHashMap<String, Object>(input.data());
        var including = new LinkedHashMap<String, Object>(map(data.get(key)));
        including.put("prompt", prompt);
        data.put(key, including);
        return new Input(data, input.sources(), input.overridden());
    }

    private Result which(OperationRequest request, InvocationContext context) {
        if (fromStdin(request)) {
            throw ToolException.usage("A template from stdin is not looked up; 'which' takes a name.");
        }
        var call = call(request, context);
        return Result.ok(templates(request, context).which(call.name(), call.fields()));
    }

    private Result lint(OperationRequest request, InvocationContext context) {
        var base = base(context);
        var names = request.strings("templates");
        if (!names.isEmpty() && request.string("dir").isPresent()) {
            throw ToolException.usage("Name templates or give --dir, not both.");
        }
        if (request.string("ticket").isPresent()) {
            if (!names.isEmpty() || request.string("dir").isPresent()) {
                throw ToolException.usage("--ticket lints the one template of the ticket's Prompt; name no "
                        + "templates and give no --dir beside it.");
            }
            names = List.of(ticketPrompt(request, context).template());
        }
        if (names.stream().filter(PromptTemplates.STDIN::equals).count() > 1) {
            throw ToolException.usage("'-' reads stdin and may be given once.");
        }
        var types = types(context);
        List<DocumentIssue> issues;
        if (!names.isEmpty()) {
            issues = templates(request, context).lint(names, context::stdin, base, types);
        } else {
            var dirs = new ArrayList<Path>();
            request.string("dir").ifPresentOrElse(d -> dirs.add(context.environment().workingDirectory().resolve(d)),
                    () -> {
                        dirs.add(base.resolve("prompts"));
                        context.environment().installation().map(i -> i.resolve("prompts")).ifPresent(dirs::add);
                    });
            issues = templates(request, context).lint(dirs.stream().distinct().toList(), base, types);
        }
        var views = new ArrayList<Object>();
        for (var issue : issues) {
            var view = new LinkedHashMap<String, Object>();
            view.put("severity", issue.severity().name().toLowerCase(Locale.ROOT));
            view.put("template", issue.handle());
            view.put("message", issue.message());
            views.add(view);
        }
        return Result.report(views, issues.stream().anyMatch(i -> i.severity() == DocumentIssue.Severity.ERROR));
    }

    private PromptTemplates templates(OperationRequest request, InvocationContext context) {
        var extra = request.string("template-path").map(List::of).orElse(List.of());
        var path = new TemplateSearchPath(context.files(), base(context), context.environment().installation(),
                TemplateSearchPath.configured(context.config()), extra);
        return new PromptTemplates(context.files(), codec, path, commands(context));
    }

    private static Path base(InvocationContext context) {
        return context.workspace().map(ws -> ws.root()).orElse(context.environment().workingDirectory());
    }

    private TypeRegistry types(InvocationContext context) {
        return new LoadTypes(context.files(), json).require(context.environment().installation(),
                context.workspace(), context.executables());
    }

    /** Every command of every Tool on the class path: executable → operation words → is an Agent Command. */
    private Map<String, Map<String, Boolean>> commands(InvocationContext context) {
        var commands = new HashMap<String, Map<String, Boolean>>();
        for (var contract : context.contracts()) {
            for (var executable : contract.executables()) {
                for (var op : contract.operationsOf(executable)) {
                    commands.computeIfAbsent(executable, k -> new HashMap<>())
                            .put(String.join(" ", op.words()), op.agent());
                }
            }
        }
        return commands;
    }

    /** The ticket's Prompt, read through at-roadmap. */
    private static TicketPrompts.TicketPrompt ticketPrompt(OperationRequest request, InvocationContext context) {
        return new TicketPrompts(new AtRoadmapTickets(context)).prompt(request.string("ticket").orElseThrow());
    }

    /** The Tool owning the Task List, found on the class path (it is {@code at-task}). */
    private static TaskPrompts taskPrompts() {
        return ServiceLoader.load(TaskPrompts.class).findFirst()
                .orElseThrow(() -> ToolException.usage("Rendering for a Task needs at-task on the class path."));
    }

    private static Map<String, Object> configVars(Config config) {
        return config.get(Config.COMMON, "vars").map(TemplateModule::map).orElse(Map.of());
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> map(Object raw) {
        return raw instanceof Map<?, ?> m ? (Map<String, Object>) m : Map.of();
    }
}
