# Working on the Tools

## Build and run

- `mvn verify` from the repo root: compiles, runs all tests, enforces the Whitelist and assembles `dist/`.
- One module: `mvn -pl tools/<tool> -am test`.
- Run an executable after a build: `dist/bin/at-<name>` (sh) or `dist\bin\at-<name>.cmd`. In PowerShell 5.1 inline JSON loses its quotes; pass bodies as `--body @file.json`.
- A new library first goes into `WHITELIST.md` and the parent POM's enforcer `includes`, after the human agrees. The enforcer fails the build on anything else, transitive dependencies too.

## Adding a Tool

1. Module `tools/<tool>/` with a `pom.xml` like `tools/hello/pom.xml`. Add it to the root `<modules>`, to `dependencyManagement`, and as a dependency of `assembly/pom.xml` (that is what puts it into `dist/`).
2. Contract `src/main/resources/openapi.yaml`:
   - `info.x-tool` is the Tool name (= artifactId).
   - Each executable is a top-level `tags` entry named `at-<name>`. Every operation lists the executables that expose it in its `tags` (ADR 0005). Launchers are generated from these tags, so no list exists anywhere else.
   - The operationId gives the command words (`blocker.add` → `blocker add`). In an executable, a leading word equal to its name without `at-` is dropped (`spec.list` → `at-spec list`), so two executables can each have their own `list`. Commands must be unique within each executable.
   - Every operation has a `default` response with the Problem schema.
   - A command taking any number of positionals (`lint [<documents>...]`) marks one array query parameter `x-cli-rest: true`; it gets no flag ([Checking Documents](../architecture/roadmap/tickets/029-checking-documents.md)).
   - A parameter whose values the Tool knows only at runtime (Document Types, the fields of a filter) gets `x-cli-values: <name>`, a kebab-case name. `--help` then calls `ToolModule.values(name, context)` and prints its lines under "Values of --<flag>"; the context has the Workspace when one is found. Enum values come from the schema and need nothing.
   - An operation returning Tasks, Groups or Documents (a list or a single read) gets `x-cli-objects: true` ([Output fields and Print Templates](../architecture/roadmap/tickets/050-output-fields-and-print-templates.md)). Its handler returns `Result.ok(body, FieldObjects)`: the unchanged body plus one `FieldData` per object shown, in the body's order, and the `FilterType`s of the types in scope (for a single read, the object's own type). The dispatcher then serves `--format fields:<f>,…` (a Markdown table, names checked by `FieldSelection`) and `--format print:<template>|@<file>|-` (a Print Template per object over `FieldData.data(type)`, whose Virtual Fields are computed only when read); other operations refuse both formats.
   - The contract checks run at startup. A violation makes every command of the executable exit 1 and list the violations.
3. `adapter/cli/<Tool>Module implements ToolModule` is the composition root: one `OperationHandler` per operationId (a missing or extra handler is an internal error). Register it in `src/main/resources/META-INF/services/com.gft.tsbo.agenttools.common.port.operation.ToolModule`.
4. Handlers stay thin. They convert the `OperationRequest` into a use-case call and return `Result.ok(record)` or, when the operation streams, `Result.stopped(reason, data)`. Expected failures are thrown as `ToolException(Problem.…)`. Formatting and exit codes belong to the dispatcher. If a command seems to need CLI-specific code, the contract is wrong.
5. `--format md` is every Tool's readable output, derived from the response by `adapter.cli.Renderer`: a list of flat objects becomes a table, objects carrying lists become sections, multi-line text gets its own heading. `--format jsonl` prints the items of the response's list one per line (a grouped response is flattened one level). Shape responses so they read well that way, and check the md output of a new command.
6. A command returning Tasks, Groups or Documents filters them with one array query parameter `filter` holding Filter Expressions ([Filter Expressions](../architecture/roadmap/tickets/049-filter-expressions.md)), never with a flag per field: build a `common.domain.filter.FilterExpression` from the types in scope (`FilterType`: effective schema plus the Virtual Fields the Tool computes) and match a `FieldData` per object. Give the parameter `x-cli-values` with `FilterHelp.lines` behind it.
7. A command returning a list returns all of it unless limited ([Limiting list output](../architecture/roadmap/tickets/027-limiting-list-output.md)): give it `limit` and `offset` query parameters without defaults and pass `request.page()` (`common.domain.Page`) to the use case, which applies it to its full, ordered list and still reports totals of the whole.

## Package layout

`com.gft.tsbo.agenttools.<tool>.{domain, usecase, port, adapter.<kind>}`. The dependency rule points inward:

- `domain` imports only the JDK.
- `usecase` imports `domain` and `port`.
- Only adapters import Whitelist libraries.

In `common`:

- `domain.contract`: the contract model, the flag derivation (`Flag.of`) and `ContractChecks`.
- `usecase`: `LoadContract`, `DocumentCodec`, `DiscoverWorkspace`, `LoadConfig`, `LoadTypes`, `DocumentStore`.
- `domain.document`: Document IDs, Handles, the Type Registry (closed schemas, Type Extensions, `rel` registry), Evidence Anchors, generated link definitions, the rebuildable index. A Tool keeps its Documents through one `DocumentStore` (create, read, update with revision check, reindex, lint); never write Document files directly. The first index access of a store instance refreshes the index from the files (size and mtime), so files changed from outside (git, hand edits) are seen without `reindex`.
- Built-in type schemas live in `types/` at the repo root and are assembled into `dist/types/`. The launchers pass `dist/` as `-Dagent-tools.home` (`Environment.installation()`); in tests `FakeEnvironment` uses the repo root, which has the same `types/` and `prompts/`.
- `port.operation`: the adapter-neutral types a Tool implements and gets (`ToolModule`, `OperationHandler`, `OperationRequest`, `Result`, `InvocationContext`). CLI today, and later HTTP and MCP adapters, drive Tools only through these.
- `domain.contract.SchemaValidation` and `RequestCheck`: checking a request (parameters and body) against its operation, shared by all adapters.
- `domain.filter`: Filter Expressions. `FilterExpression` parses and checks them against `FilterType`s and matches a `Subject`; `FieldData` is one object's fields (frontmatter plus Virtual Fields, computed on demand; `data(type)` gives the map a Print Template reads, every declared field present); `FieldObjects` the objects an operation hands the dispatcher; `FieldSelection` the checked names of `--format fields:`; `FieldKind` compares by schema type (numbers, `format: date-time` timestamps and ages, enums in schema order); `FilterHelp` writes the `--help` lines; `FieldPath` and `Glob` walk dot paths and match globs.
- `domain.template`: the Go `text/template` engine (ADR 0004). `Templates` is the entry point; `TemplatesConformanceTest` holds one case per documented Go behaviour, so add a case there with every engine change.
- `adapter.cli`: the dispatcher (`Cli`) and the entry point (`Launcher`).
- `adapter.local.LocalCalls`: `InvocationContext.call`, one Tool calling another in the same JVM (see "One Tool calling another").

## The Tools so far

- `tools/task` (`at-task`): `usecase.TaskList` is the facade over its package-private parts, which share a `TaskListContext` (stores, settings, lookup, rendering, the edit-with-History step): `ReadModel` (views, progress, lint, Prompt data), `Readiness` (incl. the output-overlap rule), `Planning` (create, update, Groups, reorder and their checks), `Transitions` (Agent Commands, stop rules, Runs, Blockers, Reviews, enrich outputs), `Iteration` (Set production, Loop expansion and Update Tasks, run by `next`/`ready` before they pick a Task), `Recovery` (release, Leases, recover) and `Redo`. Shell commands go through the `port.Shell` (`adapter.system.ProcessShell`; `task.shell`, default `bash`). Documents in `docs/` (inputs, outputs, Findings, Review Reports, the Brief) are `at-doc`'s: `at-task` reads, lints and approves them only through the `port.Documents` (`adapter.doc.AtDocDocuments`, calling `at-doc` in-process: one lazy `find` per invocation, `show`, `lint`, `approve`). `usecase.LayeredVars` merges `vars` so that the Brief is fetched only for a key no Group, Task or iteration value holds. Outputs are a contract ([Outputs as a contract](../architecture/roadmap/tickets/041-outputs-as-a-contract.md)): `domain.Outputs` gives their shapes (`{path}`, `{type, kind?}`, `{id, mode: enrich}`, no globs), `domain.Overlap` compares named files and Documents, and `finish` checks them for being produced since the first start until the first successful `finish`, afterwards only for existing. Both points come from the History: `TaskListContext.edited` marks every status change as `[from → to]` before the dash, and `domain.History.changes` reads the markers (lines without one count by their text only before the first marked line, a transitional rule). `usecase.RenderTask` renders Task definitions on read; `domain.PlannedOrder` and `domain.History` are pure. `TaskModule` also implements the port `common.port.operation.TaskPrompts`, registered in `META-INF/services`.
- `tools/template` (`at-template`): `usecase.PromptTemplates` (render, which, lint). `render/which --task` gets the Task's data through `TaskPrompts`, found with the `ServiceLoader`; `task` is only a test dependency, so neither Tool depends on the other at compile time. The Template Search Path itself is `common.usecase.TemplateSearchPath`, shared with `at-task create`.
- `tools/doc` (`at-doc`, `at-spec`): one store over `docs/<type>/` with the index `documents`, built anew per call and so refreshed on its first access. `usecase.Documents` holds `find`, `list`, `show`, `reindex`; `usecase.Checks` `lint`, `validate`, `schema` (per-Document rules come from `DocumentStore.lint`, ref resolution and unindexable files from `Checks`); `usecase.Drafts` writing drafts (`create` with the body skeletons `types/<type>.body.md`, `reanchor`), `usecase.Lifecycle` the transitions (`revise`, `submit`, `approve`, `rework`, `supersede` and its chains; the guards shared with `reanchor` and `lint` are in `Writes`, the written state behind them in `DocumentStore.handEdit`), `usecase.Imports` importing hand-written Documents all or none (`DocumentStore.check`/`createAll`, relative body links moved by `domain.RelativeLinks`), each per `Scope`, so `at-spec` wires the same calls. The pure query parts (`DocumentQuery`, `Coverage`) live in `domain`, the Filter Expression in `common.domain.filter`, and so does `Scope`, which gives the types each executable reads and, by `Scope.owner`, which Executable writes a type. `spec.*` operations are `at-spec`'s own and work within `Scope.SPEC`.
- Prompt Templates live in `prompts/` (assembled into `dist/prompts/`, reached as `builtin:`); partials in `prompts/_partials/`. Run `at-template lint --dir prompts` after changing them.

## One Tool calling another

A Tool never imports another Tool's code. It calls one of the other Tool's operations in the same JVM, through its contract ([ADR 0006](../docs/adr/ADR-0006-tools-call-each-other-in-process-through.md), [In-process calls between Tools](../architecture/roadmap/tickets/040-in-process-calls-between-tools.md)).

- Define a port in the calling Tool with domain methods and typed records (e.g. `task.port.Documents`); no operationId or parameter name of the other Tool reaches the use cases. Its adapter (e.g. `task.adapter.doc.AtDocDocuments`) calls and maps the result into the records.
- The adapter calls `context.call(executable, operationId, parameters, body)`: the executable exposing the operation (`at-doc`), the contract's operationId (`find`), typed values by the contract's parameter names (`List` for arrays, `Long` for integers), the body or `null`. The result is the response body as a plain JSON tree.
- `common.adapter.local.LocalCalls` finds the Tool with the `ServiceLoader`, checks the request with `RequestCheck`, and runs the handler with the callee's own configuration and logger (its lines go to the caller's log) and the caller's Workspace, environment, clock and `--config`. Contracts are loaded once per invocation.
- A failure of the callee keeps its exit code; its detail starts with the call (`at-doc approve: …`) and its problem is under `problem`. Catch it where an exit code is a result (e.g. `at-doc lint`'s exit 5 with `problem.issues`). Anything else is exit 1, and so is a call into an executable already in the chain of calls, or into a streaming operation.
- Tests: the calling Tool takes the other one's module as a test dependency, so `CliHarness` runs it for real.

## Tests

- JUnit 5. One test class per use case or adapter. Group behaviour with `@Nested`, and use `@TempDir` for anything touching files.
- CLI behaviour is tested in-process with `common`'s test-jar: `CliHarness` runs an executable through the real `Launcher`, with a fixed clock and a `FakeEnvironment` (variables, working directory, home), and captures stdout, stderr and the exit code. Depend on `common` with `<type>test-jar</type>` like `tools/hello` does.
- Each Tool tests its contract end to end through `CliHarness` with its real `ToolModule`, plus plain unit tests of its domain and use cases.
