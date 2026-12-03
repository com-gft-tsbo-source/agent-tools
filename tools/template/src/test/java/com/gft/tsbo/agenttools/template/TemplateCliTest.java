package com.gft.tsbo.agenttools.template;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.testing.CliHarness;
import com.gft.tsbo.agenttools.common.testing.FakeEnvironment;
import com.gft.tsbo.agenttools.task.adapter.cli.TaskModule;
import com.gft.tsbo.agenttools.template.adapter.cli.TemplateModule;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** {@code at-template} end to end, with Tasks made by {@code at-task}, in a scratch Workspace. */
class TemplateCliTest {

    @TempDir
    Path dir;

    private Path ws;
    private CliHarness task;
    private CliHarness template;

    @BeforeEach
    void setUp() throws IOException {
        ws = Files.createDirectories(dir.resolve("ws"));
        Files.createDirectories(ws.resolve(".agent-tools"));
        Files.writeString(ws.resolve(".agent-tools/config.yaml"), """
                common:
                  author: human:tester
                  vars: {project: demo}
                template:
                  search-path: ["prompts/{group}/", "prompts/", "builtin:"]
                """);
        task = new CliHarness(new TaskModule(), ws, dir.resolve("home"));
        template = new CliHarness(new TemplateModule(), ws, dir.resolve("home"));
    }

    private CliHarness.Run ok(CliHarness cli, String executable, String... args) {
        var run = cli.run(executable, withoutPreflight(executable, args));
        assertEquals(0, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run;
    }

    /**
     * These tests render the Execute Prompt, so their Tasks have no Preflight (Detailing T-0072 item 4); a
     * {@code create} of a Command Task stays as it is. {@link PreflightPromptCliTest} renders the Preflight Prompt.
     */
    private static String[] withoutPreflight(String executable, String... args) {
        if (!"at-task".equals(executable) || args.length == 0 || !args[0].equals("create")
                || List.of(args).stream().anyMatch(a -> a.contains("\"command\"") || a.equals("--command"))) {
            return args;
        }
        var out = new java.util.ArrayList<>(List.of(args));
        out.add("--no-preflight");
        return out.toArray(String[]::new);
    }

    @Test
    void rendersATasksPromptFromAGroupSpecificTemplateAsRawText() throws IOException {
        Files.createDirectories(ws.resolve("prompts/wave-1"));
        Files.writeString(ws.resolve("prompts/wave-1/work-on-task.md"), """
                ---
                requires: [task.handle]
                ---
                Wave 1 Prompt for {{ .task.handle }} on {{ .vars.table }} in {{ .vars.project }}.
                {{ template "_partials/at-task-commands" . }}""");
        ok(task, "at-task", "group", "create", "--body", "{\"key\": \"wave-1\", \"title\": \"Wave 1\", "
                + "\"vars\": {\"table\": \"orders\"}}");
        ok(task, "at-task", "create", "--title", "Analyse", "--group", "wave-1", "--template", "work-on-task");

        var text = ok(template, "at-template", "render", "--task", "T-0001", "--format", "text").stdout();
        assertTrue(text.startsWith("Wave 1 Prompt for T-0001 on orders in demo.\nReport only through"), text);
        assertTrue(text.contains("at-task finish T-0001"), text);

        var json = ok(template, "at-template", "render", "--task", "T-0001", "--var", "table=items").jsonObject();
        assertTrue(json.get("prompt").toString().contains("on items"), json.toString());
        assertTrue(json.get("template").toString().replace('\\', '/').endsWith("prompts/wave-1/work-on-task.md"));
        var used = (List<?>) json.get("variables-used");
        assertTrue(used.contains(Map.of("name", "vars.table", "source", "--var")), used.toString());
        assertTrue(used.contains(Map.of("name", "vars.project", "source", "workspace config")), used.toString());

        var which = ok(template, "at-template", "which", "--task", "T-0001").jsonObject();
        assertEquals(3, ((List<?>) which.get("search-path")).size());
        assertEquals(1, ((List<?>) which.get("tried")).size(), which.toString());
        assertEquals(Map.of("group", "wave-1"), which.get("placeholders"));
    }

    @Test
    void aTasksPromptSeesTheBriefsVarsAboveTheWorkspaceConfig() throws IOException {
        brief("{project: billing, domain: invoices}");
        Files.createDirectories(ws.resolve("prompts"));
        Files.writeString(ws.resolve("prompts/work-on-task.md"),
                "{{ .task.handle }} migrates {{ .vars.domain }} in {{ .vars.project }}.");
        ok(task, "at-task", "create", "--title", "Migrate", "--template", "work-on-task");

        var json = ok(template, "at-template", "render", "--task", "T-0001").jsonObject();

        assertEquals("T-0001 migrates invoices in billing.", json.get("prompt"));
        var used = (List<?>) json.get("variables-used");
        assertTrue(used.contains(Map.of("name", "vars.project", "source", "brief")), used.toString());
    }

    @Test
    void theBuiltInTemplateRendersForATaskOfTheDefaultGroup() {
        ok(task, "at-task", "create", "--title", "Summarise", "--template", "work-on-task", "--body",
                "{\"description\": \"Summarise the module.\", \"outputs\": [{\"type\": \"finding\", "
                        + "\"kind\": \"note\"}]}");
        var text = ok(template, "at-template", "render", "--task", "T-0001", "--format", "text").stdout();
        assertTrue(text.startsWith("# T-0001: Summarise\n"), text);
        assertTrue(text.contains("Summarise the module."), text);
        assertTrue(text.contains("- a finding Document with a derives-from reference to the Task"), text);
    }

    @Test
    void theBuiltInTemplateWalksTheAgentThroughAFindingOfItsKind() {
        ok(task, "at-task", "create", "--title", "Summarise", "--template", "work-on-task", "--body",
                "{\"outputs\": [{\"type\": \"finding\", \"kind\": \"note\"}, {\"path\": \"notes.md\"}]}");

        var text = ok(template, "at-template", "render", "--task", "T-0001", "--format", "text").stdout();

        assertTrue(text.contains("\n## Findings\n"), text);
        assertTrue(text.contains("`at-doc schema finding --kind note`"), text);
        assertTrue(text.contains("`at-doc create --type finding --title \"<title>\" --field kind=note "
                + "--ref derives-from=T-0001`"), text);
        assertTrue(text.contains("`at-doc lint <its Handle>`"), text);
        assertTrue(text.indexOf("## Outputs") < text.indexOf("## Findings")
                && text.indexOf("## Findings") < text.indexOf("Report only through"), text);
        assertFalse(text.contains("at-doc submit"), text);
    }

    @Test
    void aFindingWithoutKindHasTheAgentChooseOne() {
        ok(task, "at-task", "create", "--title", "Summarise", "--template", "work-on-task", "--body",
                "{\"outputs\": [{\"type\": \"finding\"}]}");

        var text = ok(template, "at-template", "render", "--task", "T-0001", "--format", "text").stdout();

        assertTrue(text.contains("`at-doc schema finding` lists the Finding Kinds"), text);
        assertTrue(text.contains("`at-doc schema finding --kind <kind>`"), text);
        assertTrue(text.contains("--field kind=<kind> --ref derives-from=T-0001`"), text);
        assertTrue(text.contains("`at-doc lint <its Handle>`"), text);
    }

    @Test
    void aTaskWithoutAFindingOutputGetsNoFindingSection() {
        ok(task, "at-task", "create", "--title", "Port", "--template", "work-on-task", "--body",
                "{\"outputs\": [{\"path\": \"src/port.c\"}]}");

        var text = ok(template, "at-template", "render", "--task", "T-0001", "--format", "text").stdout();

        assertFalse(text.contains("Findings"), text);
        assertFalse(text.contains("at-doc"), text);
        assertTrue(text.contains("- the file src/port.c\n\nReport only through"), text);
    }

    @Test
    void theBuiltInTemplateCarriesTheGroupsDescriptionAndHowToStartAndAsk() {
        ok(task, "at-task", "group", "create", "--body", "{\"key\": \"wave-2\", \"title\": \"Wave 2\", "
                + "\"description\": \"Build with make before you finish.\"}");
        ok(task, "at-task", "create", "--title", "Port", "--group", "wave-2", "--template", "work-on-task",
                "--body", "{\"description\": \"Port the module.\", \"inputs\": [{\"glob\": \"src/*.c\", "
                        + "\"name\": \"sources\"}]}");

        var text = ok(template, "at-template", "render", "--task", "T-0001", "--format", "text").stdout();

        assertTrue(text.contains("Port the module.\n\n## Working in this Group\n\n"
                + "Build with make before you finish.\n"), text);
        assertTrue(text.contains("decide nothing they leave open"), text);
        assertTrue(text.contains("`at-task start T-0001 --revision <n>`"), text);
    }

    @Test
    void theGroupsDescriptionIsRenderedAgainstTheTasksLabelsAndVars() {
        ok(task, "at-task", "group", "create", "--key", "wave-3", "--title", "Wave 3", "--var", "phase=P9",
                "--description", "Read the notes.\n{{ if not (has \"no-code\" .task.labels) }}"
                        + "Build {{ .vars.phase }} with make.\n{{ end }}Finish in {{ .group.title }}.");
        ok(task, "at-task", "create", "--title", "Plain", "--group", "wave-3", "--template", "work-on-task",
                "--description", "Port it.");
        ok(task, "at-task", "create", "--title", "Docs", "--group", "wave-3", "--template", "work-on-task",
                "--labels", "no-code", "--description", "Write it.");
        ok(task, "at-task", "create", "--title", "Other", "--group", "wave-3", "--template", "work-on-task",
                "--labels", "docs", "--description", "Check it.");

        var plain = ok(template, "at-template", "render", "--task", "T-0001", "--format", "text").stdout();
        assertTrue(plain.contains("## Working in this Group\n\nRead the notes.\nBuild P9 with make.\n"
                + "Finish in Wave 3.\n"), plain);
        var docs = ok(template, "at-template", "render", "--task", "T-0002", "--format", "text").stdout();
        assertTrue(docs.contains("## Working in this Group\n\nRead the notes.\nFinish in Wave 3.\n"), docs);
        assertFalse(docs.contains("make"), docs);
        var other = ok(template, "at-template", "render", "--task", "T-0003", "--format", "text").stdout();
        assertTrue(other.contains("Build P9 with make."), other);

        var md = ok(template, "at-template", "render", "--task", "T-0002", "--format", "md").stdout();
        assertTrue(md.contains("Read the notes.\nFinish in Wave 3."), md);
        assertFalse(md.contains("{{"), md);
    }

    @Test
    void aGroupDescriptionThatFailsToRenderIsAUsageErrorNamingTheGroup() {
        ok(task, "at-task", "group", "create", "--key", "wave-4", "--title", "Wave 4",
                "--description", "Use {{ .vars.nope }}.");
        ok(task, "at-task", "create", "--title", "Port", "--group", "wave-4", "--template", "work-on-task");

        var run = template.run("at-template", "render", "--task", "T-0001");
        assertEquals(2, run.exit(), run.stderr());
        var detail = run.problem().get("detail").toString();
        assertTrue(detail.contains("(Group wave-4) description"), detail);
        assertTrue(detail.contains("map has no entry for key \"nope\""), detail);
    }

    @Test
    void aMissingVariableIsAUsageError() throws IOException {
        Files.writeString(ws.resolve("broken.md"), "{{ .vars.nope }}");
        var run = template.run("at-template", "render", "--template", "path:broken.md");
        assertEquals(2, run.exit(), run.stderr());
        assertTrue(run.problem().get("detail").toString().contains("map has no entry for key \"nope\""));
    }

    private void brief(String vars) throws IOException {
        var brief = ws.resolve("docs/brief/BRIEF-0001.md");
        Files.createDirectories(brief.getParent());
        Files.writeString(brief, """
                ---
                id: BRIEF-01JDXK3R5Q8MZ7T2V9W4C6B0B1
                handle: BRIEF-0001
                type: brief
                title: Brief
                status: approved
                revision: 1
                created: '2026-11-10T09:00:00Z'
                updated: '2026-11-10T09:00:00Z'
                author: human:tester
                refs: []
                kind: migration
                target-architecture: given
                vars: %s
                ---
                The Brief.
                """.formatted(vars));
    }

    private CliHarness.Run fails(String stdin, String... args) {
        var run = template.stdin(stdin).run("at-template", args);
        assertEquals(2, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run;
    }

    @Test
    void aTemplateFromStdinRendersWithAndWithoutATask() throws IOException {
        Files.createDirectories(ws.resolve("prompts/_partials"));
        Files.writeString(ws.resolve("prompts/_partials/sign.md"), "-- {{ .vars.project }}");
        ok(task, "at-task", "create", "--title", "Analyse");

        var json = ok(template.stdin("""
                ---
                requires: [task.handle]
                ---
                {{ .task.handle }}: {{ .task.title }} {{ template "_partials/sign" . }}"""),
                "at-template", "render", "--template", "-", "--task", "T-0001").jsonObject();
        assertEquals("T-0001: Analyse -- demo", json.get("prompt"));
        assertEquals("-", json.get("template"));

        var text = ok(template.stdin("In {{ .vars.project }}."), "at-template", "render", "--template", "-",
                "--format", "text").stdout();
        assertEquals("In demo.", text.strip());

        var unmet = fails("---\nrequires: [task.handle]\n---\nx", "render", "--template", "-");
        assertTrue(unmet.problem().get("detail").toString().contains("requires [task.handle]"), unmet.stderr());
        fails("x", "which", "--template", "-");
    }

    @Test
    void setOverridesAnyPathAfterTheTaskAndTheVars() throws IOException {
        ok(task, "at-task", "create", "--title", "Analyse", "--labels", "a", "--labels", "b");
        var vars = Files.writeString(ws.resolve("vars.yaml"), "k: file\n");

        var json = ok(template.stdin("{{ .task.title }}|{{ .task.labels }}|{{ .vars.k }}|{{ .group.key }}"),
                "at-template", "render", "--template", "-", "--task", "T-0001", "--vars", vars.toString(),
                "--var", "k=var", "--set", "task.title=First", "--set", "task.title=New=Title",
                "--set", "task.labels=x", "--set", "vars.k=set", "--set", "group.key=g").jsonObject();

        assertEquals("New=Title|x|set|g", json.get("prompt"));
        var used = (List<?>) json.get("variables-used");
        assertTrue(used.contains(Map.of("name", "task.title", "source", "--set")), used.toString());
        assertTrue(used.contains(Map.of("name", "vars.k", "source", "--set")), used.toString());
    }

    @Test
    void setBuildsDataWithoutATaskAndBeforeRequiresIsChecked() {
        var json = ok(template.stdin("""
                ---
                requires: [task.title, inputs.spec.body]
                ---
                {{ .task.title }}: {{ .inputs.spec.body }}"""), "at-template", "render", "--template", "-",
                "--set", "task.title=Draft", "--set", "inputs.spec.body=The spec.").jsonObject();

        assertEquals("Draft: The spec.", json.get("prompt"));
        var used = (List<?>) json.get("variables-used");
        assertTrue(used.contains(Map.of("name", "inputs.spec.body", "source", "--set")), used.toString());
    }

    @Test
    void setChangesTheDataButNotWhichTemplateIsFound() throws IOException {
        Files.createDirectories(ws.resolve("prompts/default"));
        Files.writeString(ws.resolve("prompts/default/work.md"), "default {{ .task.template }} {{ .task.group }}");
        Files.writeString(ws.resolve("prompts/other.md"), "other");
        ok(task, "at-task", "create", "--title", "Analyse", "--template", "work");

        var json = ok(template, "at-template", "render", "--task", "T-0001", "--set", "task.template=other",
                "--set", "task.group=g").jsonObject();

        assertEquals("default other g", json.get("prompt"));
    }

    @Test
    void aSetPathThroughAListOrAScalarOrMalformedIsAUsageError() {
        ok(task, "at-task", "create", "--title", "Analyse", "--labels", "a");

        for (var set : List.of("task.labels.a=x", "task.title.x=y", "x", "=v", "a..b=v", ".a=v", "a.=v")) {
            var run = fails("x", "render", "--template", "-", "--task", "T-0001", "--set", set);
            assertTrue(run.problem().get("detail").toString().contains("--set"), run.stderr());
        }
    }

    @Test
    void withoutATaskTheVarsHoldTheBriefAboveTheWorkspaceConfig() throws IOException {
        brief("{domain: invoices}");

        var json = ok(template.stdin("{{ .vars.domain }} in {{ .vars.project }}"), "at-template", "render",
                "--template", "-").jsonObject();

        assertEquals("invoices in demo", json.get("prompt"));
        var used = (List<?>) json.get("variables-used");
        assertTrue(used.contains(Map.of("name", "vars.domain", "source", "brief")), used.toString());
        assertTrue(used.contains(Map.of("name", "vars.project", "source", "workspace config")), used.toString());
    }

    @Test
    void anUnknownTemplateOnATaskIsRejectedByCreate() {
        var run = task.run("at-task", "create", "--title", "X", "--template", "nowhere");
        assertEquals(5, run.exit(), run.stderr());
    }

    @Test
    void lintAcceptsTheShippedTemplatesAndRejectsHumanCommands() throws IOException {
        var shipped = FakeEnvironment.repositoryRoot().resolve("prompts").toString();
        assertEquals(List.of(), ok(template, "at-template", "lint", "--dir", shipped).json());

        Files.createDirectories(ws.resolve("prompts"));
        Files.writeString(ws.resolve("prompts/schema.md"), """
                ---
                agent-commands: [at-doc schema]
                ---
                Run `at-doc schema finding --kind note` first.""");
        assertEquals(List.of(), ok(template, "at-template", "lint", "--dir", "prompts").json());
        Files.delete(ws.resolve("prompts/schema.md"));

        Files.writeString(ws.resolve("prompts/bad.md"), """
                ---
                role: wizard
                outputs: [{type: finding, kind: essay}]
                ---
                Run `at-task create --title X` and `at-task next`.
                {{ template "_partials/missing" . }}""");
        var run = template.run("at-template", "lint", "--dir", "prompts");
        assertEquals(5, run.exit(), run.stderr());
        assertEquals("", run.stderr());
        var issues = (List<?>) run.json();
        // role, kind, missing partial, human command; plus a warning for the unlisted Agent Command
        assertEquals(5, issues.size(), run.stdout());
    }

    /** A human command the Agent asks the human to run (Human hand-offs in Prompt Templates). */
    @Test
    void lintAcceptsAHumanCommandOnlyAsAHandOff() throws IOException {
        Files.createDirectories(ws.resolve("prompts"));
        Files.writeString(ws.resolve("prompts/hand-off.md"), """
                ---
                agent-commands: [at-task finish]
                ---
                Run `at-task finish T-0001`, then ask the human to run `! at-task approve T-0001 --revision 3`.""");
        assertEquals(List.of(), ok(template, "at-template", "lint", "--dir", "prompts").json());

        Files.writeString(ws.resolve("prompts/hand-off.md"), """
                ---
                agent-commands: [at-task finish]
                ---
                Run `at-task finish T-0001`, then `at-task approve T-0001 --revision 3` and ! at-task approve T-0001.""");
        var run = template.run("at-template", "lint", "--dir", "prompts");
        assertEquals(5, run.exit(), run.stdout());
        var issues = (List<?>) run.json();
        assertEquals(1, issues.size(), run.stdout());
        assertTrue(issues.get(0).toString().contains("'at-task approve', which is a command for humans"),
                run.stdout());
    }

    /** Templates named on the command line (Listing and linting by name). */
    @Test
    void lintChecksTheTemplatesItIsGivenByNamePathOrStdin() throws IOException {
        Files.createDirectories(ws.resolve("prompts/_partials"));
        Files.writeString(ws.resolve("prompts/good.md"), """
                ---
                agent-commands: [at-doc schema]
                ---
                Run `at-doc schema finding --kind note` first.""");
        Files.writeString(ws.resolve("prompts/bad.md"), """
                ---
                role: wizard
                ---
                Bad.""");
        Files.writeString(ws.resolve("prompts/_partials/bit.md"), "Run `at-task next`.");

        assertEquals(List.of(), ok(template, "at-template", "lint", "good").json());
        assertEquals(List.of(), ok(template, "at-template", "lint", "_partials/bit").json());
        ok(template, "at-template", "lint", "good", "--format", "md");
        var bad = template.run("at-template", "lint", "good", "path:prompts/bad.md");
        assertEquals(5, bad.exit(), bad.stderr());
        assertTrue(bad.json().toString().contains("prompts/bad.md"), bad.stdout());
        var md = template.run("at-template", "lint", "path:prompts/bad.md", "--format", "md");
        assertEquals(5, md.exit(), md.stderr());
        assertEquals("", md.stderr());
        assertTrue(md.stdout().startsWith("| severity | template       | message"), md.stdout());
        assertTrue(md.stdout().contains("| error    | prompts/bad.md | "), md.stdout());

        template.stdin("---\nrole: wizard\n---\nFrom stdin.\n");
        var piped = template.run("at-template", "lint", "-");
        assertEquals(5, piped.exit(), piped.stderr());
        assertTrue(piped.json().toString().contains("template=-"), piped.stdout());
    }

    @Test
    void lintRefusesUnknownTemplatesTwoStdinsAndNamesWithDir() {
        assertEquals(3, template.run("at-template", "lint", "nowhere").exit());
        assertEquals(2, template.run("at-template", "lint", "-", "-").exit());
        assertEquals(2, template.run("at-template", "lint", "nowhere", "--dir", "prompts").exit());
    }
}
