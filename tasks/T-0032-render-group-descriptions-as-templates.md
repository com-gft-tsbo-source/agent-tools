---
id: T-01M7WNYKKBX7WA3CWQ0CHJRHSX
handle: T-0032
type: task
title: Render Group descriptions as templates
status: open
revision: 1
created: 2026-11-20T14:32:15.230175500Z
updated: 2026-11-20T14:32:15.230175500Z
author: agent:meta
refs:
  - id: T-01M75EDED889TJS6PYN1ATKPAT
    rel: depends-on
group: p2
role: coder
template: work-on-task
review: human
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/074-group-descriptions-as-templates.md
  - name: templated-tasks
    glob: architecture/roadmap/tickets/011-templated-task-definitions.md
  - name: templates
    glob: architecture/roadmap/tickets/012-sets-and-iteration.md
  - name: phase
    glob: architecture/roadmap/phase-2-specs-and-documents.md
  - name: template-adr
    id: ADR-0004
outputs:
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/domain/template/Functions.java
  - path: tools/task/src/main/java/com/gft/tsbo/agenttools/task/usecase/ReadModel.java
  - path: tasks/G-0001-p2-spec-adr-tool-doc-store.md
rework: 0
attempts: 0
blockers: []
---
Render a Group's description as a template when `at-template render --task` builds the Prompt, add the template helper `has`, and make Group `p2`'s code rules depend on the label `no-code`, as [Group descriptions as templates](architecture/roadmap/tickets/074-group-descriptions-as-templates.md) decides. That ticket (input `decision`) is the authority; this description says where to start.

## Scope

1. **`has <value> <list>`** (074 item 2): add it to `Functions.standard()` in `tools/common/src/main/java/com/gft/tsbo/agenttools/common/domain/template/Functions.java`, beside `hasPrefix` and `contains`, with Sprig's argument order. True when the list holds an element equal to the value (as `eq` compares); a nil list is false; any other non-list is an error in the form of `join`'s ("wrong type for value; expected list; got …").
2. **Rendering the Group description** (074 item 1): `ReadModel.promptData` (`tools/task/src/main/java/com/gft/tsbo/agenttools/task/usecase/ReadModel.java`) puts the Group's body into `group.description` as raw text. Render it with the shared template engine (as `RenderTask` renders a body) against the Prompt's data built in that method: `task` (with the rendered fields, so `task.labels`), `group` (key, title), `vars`, `inputs`. A render failure is a usage error (exit 2) naming "(Group <key>) description". `group show` and the Group's file stay raw; `RenderTask`'s scope stays unchanged.
3. **Parse check on Group writes** (074 item 3): `Planning.createGroup` and `updateGroup` (`tools/task/src/main/java/com/gft/tsbo/agenttools/task/usecase/Planning.java`) refuse a description that does not parse, exit 2, naming the Group. No `render`/`delims` for Groups.
4. **Group `p2`** (074 item 4), last, after `mvn verify` is green: with `dist/bin/at-task group update p2 --revision <n> --description …` put the three rules on `mvn verify`, "Work test-first … CliHarness" and "Check the `--format md` output" under the condition 074 item 4 gives verbatim, keeping every other line and the order of the list. Then render the Prompts of T-0029 (labelled `no-code`: no code rules) and of this Task (code rules shown) with `dist/bin/at-template render --task <Handle> --format text`, and quote the "Working in this Group" sections in a `log`.

## Tests

Test-first. Unit tests in `TemplatesTest` (`tools/common/src/test/java/com/gft/tsbo/agenttools/common/domain/template/`) for `has`: hit, miss, nil list, non-list error. End to end through CliHarness in a scratch Workspace: in `TemplateCliTest` (`tools/template/src/test/java/com/gft/tsbo/agenttools/template/`), next to `theBuiltInTemplateCarriesTheGroupsDescriptionAndHowToStartAndAsk`, a Group description with the condition renders its text for a Task without the label, omits it for a Task with it, works for a Task without any `labels`, sees `vars.*`, and a description that fails to render gives exit 2 naming the Group; in `GroupsCliTest` (`tools/task/src/test/java/com/gft/tsbo/agenttools/task/`), `group create` and `group update` with an unparsable description give exit 2 and write nothing, and `group show` prints the raw text.

Check the `--format md` output of `at-template render --task` and `at-task group show`. The finish summary names the files changed beyond the outputs (e.g. `Planning.java`, the tests).

## History

- 2026-11-20T14:32:15.200334400Z agent:meta — created
