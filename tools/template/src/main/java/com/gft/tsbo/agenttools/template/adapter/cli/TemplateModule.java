package com.gft.tsbo.agenttools.template.adapter.cli;

import com.gft.tsbo.agenttools.common.adapter.json.GsonJsonCodec;
import com.gft.tsbo.agenttools.common.adapter.markdown.CommonmarkMarkdownParser;
import com.gft.tsbo.agenttools.common.adapter.yaml.SnakeYamlCodec;
import com.gft.tsbo.agenttools.common.domain.Config;
import com.gft.tsbo.agenttools.common.domain.Problem;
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
import com.gft.tsbo.agenttools.common.usecase.LoadContract;
import com.gft.tsbo.agenttools.common.usecase.LoadTypes;
import com.gft.tsbo.agenttools.common.usecase.TemplateSearchPath;
import com.gft.tsbo.agenttools.template.domain.Overrides;
import com.gft.tsbo.agenttools.template.usecase.PromptTemplates;
import com.gft.tsbo.agenttools.template.usecase.PromptTemplates.Input;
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

    /** The template name, the placeholder values and, with {@code --task}, the Task's data. */
    private record Call(String name, Map<String, String> fields, Input input) {
    }

    private Call call(OperationRequest request, InvocationContext context) {
        var fields = new HashMap<String, String>();
        String name = request.string("template").orElse(null);
        Map<String, Object> data = new LinkedHashMap<>();
        Map<String, String> sources = new LinkedHashMap<>();
        var tasks = ServiceLoader.load(TaskPrompts.class).findFirst();
        if (request.string("task").isPresent()) {
            var prompt = taskPrompts().promptData(context, request.string("task").get());
            data.putAll(prompt.data());
            sources.putAll(prompt.sources());
            fields.put("group", prompt.group());
            if (prompt.role() != null) {
                fields.put("role", prompt.role());
            }
            if (name == null) {
                name = prompt.template();
            }
        } else if (context.workspace().isPresent() && tasks.isPresent()) {
            var vars = tasks.get().workspaceVars(context);
            data.put("vars", vars.values());
            sources.putAll(vars.sources());
        } else {
            data.put("vars", configVars(context.config()));
            configVars(context.config()).keySet().forEach(k -> sources.put(k, "workspace config"));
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
        return new Call(name, fields, new Input(data, sources, overridden));
    }

    private static boolean fromStdin(OperationRequest request) {
        return request.string("template").filter(PromptTemplates.STDIN::equals).isPresent();
    }

    private Result render(OperationRequest request, InvocationContext context) {
        var call = call(request, context);
        var templates = templates(request, context);
        return Result.ok(fromStdin(request)
                ? templates.renderText(context.stdin(), call.fields(), call.input())
                : templates.render(call.name(), call.fields(), call.input()));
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
        issues.forEach(i -> views.add(Map.of("severity", i.severity().name().toLowerCase(Locale.ROOT),
                "template", i.handle(), "message", i.message())));
        if (issues.stream().anyMatch(i -> i.severity() == DocumentIssue.Severity.ERROR)) {
            throw new ToolException(Problem.rejected("The templates have errors.").with("issues", views));
        }
        return Result.ok(views);
    }

    private PromptTemplates templates(OperationRequest request, InvocationContext context) {
        var extra = request.string("template-path").map(List::of).orElse(List.of());
        var path = new TemplateSearchPath(context.files(), base(context), context.environment().installation(),
                TemplateSearchPath.configured(context.config()), extra);
        return new PromptTemplates(context.files(), codec, path, commands());
    }

    private static Path base(InvocationContext context) {
        return context.workspace().map(ws -> ws.root()).orElse(context.environment().workingDirectory());
    }

    private TypeRegistry types(InvocationContext context) {
        return new LoadTypes(context.files(), json).require(context.environment().installation(),
                context.workspace(), context.executables());
    }

    /** Every command of every Tool on the class path: executable → operation words → is an Agent Command. */
    private Map<String, Map<String, Boolean>> commands() {
        var commands = new HashMap<String, Map<String, Boolean>>();
        var loader = new LoadContract(yaml);
        for (var module : ServiceLoader.load(ToolModule.class)) {
            var contract = loader.load(module.contract(), module.contractLocation().toString());
            for (var executable : contract.executables()) {
                for (var op : contract.operationsOf(executable)) {
                    commands.computeIfAbsent(executable, k -> new HashMap<>())
                            .put(String.join(" ", op.words()), op.agent());
                }
            }
        }
        return commands;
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
