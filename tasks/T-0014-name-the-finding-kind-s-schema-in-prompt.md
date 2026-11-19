---
id: T-01M782ENH3H7RVJZPW4QG1ETRG
handle: T-0014
type: task
title: Name the Finding Kind's schema in Prompts
status: done
revision: 7
created: 2026-11-12T14:26:41.332120800Z
updated: 2026-11-19T16:39:49.704080200Z
author: agent:meta
refs:
  - id: T-01M75EDAYBT38V6RZFWDBQE0NS
    rel: depends-on
group: p2
role: coder
template: work-on-task
review: human
outputs:
  - path: prompts/work-on-task.md
  - path: prompts/_partials/finding-output.md
  - path: tools/doc/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/066-naming-the-finding-kind-s-schema-in-prompts.md
  - name: structured-findings
    glob: architecture/roadmap/tickets/019-structured-findings.md
  - name: checking-documents
    glob: architecture/roadmap/tickets/029-checking-documents.md
  - name: document-reads
    glob: architecture/roadmap/tickets/035-handing-document-reads-to-at-doc.md
  - name: outputs-contract
    glob: architecture/roadmap/tickets/041-outputs-as-a-contract.md
  - name: phase
    glob: architecture/roadmap/phase-2-specs-and-documents.md
  - name: tools-guide
    glob: tools/CLAUDE.md
  - name: prompts
    glob: prompts/**/*.md
  - name: doc-contract
    glob: tools/doc/src/main/resources/openapi.yaml
  - name: template-tests
    glob: tools/template/src/test/java/com/gft/tsbo/agenttools/template/TemplateCliTest.java
---
Tell an Agent whose Task outputs a Finding how to produce it: read its kind's schema, create it, leave it a draft and lint it before finish. The decision ticket 'Naming the Finding Kind's schema in Prompts' (input decision) settles every rule; follow its items.

Scope:

1. Make `at-doc schema` an Agent Command: `x-agent: true` on `schema` in tools/doc/src/main/resources/openapi.yaml (item 1). Leave every other operation as it is.
2. Write the partial prompts/_partials/finding-output.md (items 3 to 5). It receives the root context, ranges over the Task's outputs and renders a section "## Findings" only for outputs with `type: finding`; without one it renders nothing. Per Finding output it names, with the output's kind and the Task's Handle filled in: `at-doc schema finding --kind <kind>`; `at-doc create --type finding --title "<title>" --field kind=<kind> --ref derives-from=<Task>` and editing the returned file; leaving it a draft because finish approves it (do not write the words `at-doc submit`); `at-doc lint <its Handle>` before finish, fixing every error. For an output without kind, the first step lists the kinds with `at-doc schema finding`, says to choose one (note if none fits) and run `--kind <kind>`; the later steps say `<kind>`. Item 4 gives the wording as a guide, not as fixed text.
3. In prompts/work-on-task.md call the partial once with the root context after the Outputs section and before the Agent Commands partial, and add `at-doc schema`, `at-doc create` and `at-doc lint` to `agent-commands` (item 6).
4. Leave the body and items guidance of Structured Findings item 7 (checklists/finding) to P3 (item 7).
5. Keep dist/prompts in step with prompts/ the way the build assembles it, and run `at-template lint --dir prompts` afterwards; it must report no error and no warning.

Build on: the Outputs section of work-on-task.md (its output shapes, from 'Outputs as a contract'), the partial _partials/at-task-commands.md for how a partial is laid out, and TemplateCliTest for render and lint tests (the test that lints the shipped prompts/ directory).

Tests (item 8), test-first:

- TemplateCliTest: render work-on-task for a Task with the output `{type: finding, kind: note}`: the Prompt has "## Findings" with `at-doc schema finding --kind note`, `at-doc create --type finding` with `--field kind=note` and `--ref derives-from=<the Task's Handle>`, and `at-doc lint`.
- TemplateCliTest: a Task with `{type: finding}` without kind renders `at-doc schema finding` (listing the kinds) and `<kind>` in the later steps.
- TemplateCliTest: a Task with only path outputs renders no "## Findings".
- A test that `at-doc schema` is an Agent Command (e.g. `at-template lint` accepts a Prompt Template that lists and uses it, or the doc contract's agent operations include it).
- The existing lint of the shipped prompts/ stays green.

## History

- 2026-11-12T14:26:41.315505200Z agent:meta — created
- 2026-11-17T09:25:36.432855300Z agent:meta — updated outputs
- 2026-11-17T09:39:05.389344900Z agent:meta — updated outputs
- 2026-11-19T16:28:23.548078500Z agent:meta — updated description, inputs, outputs
- 2026-11-19T16:31:55.432470900Z agent:coder [open → in-progress] — started
- 2026-11-19T16:35:32.497303200Z agent:coder — Tests first in TemplateCliTest (Finding with kind, without kind, no Finding; lint accepts at-doc schema); x-agent on schema; partial _partials/finding-output called by work-on-task; mvn verify green; at-template lint --dir prompts clean; Prompt's create and lint steps tried in a scratch Workspace
- 2026-11-19T16:35:35.223622400Z agent:coder [in-progress → in-review] — finished: work-on-task now walks an Agent through each Finding output (kind schema, create, leave the draft, at-doc lint) through the new partial _partials/finding-output, and at-doc schema is an Agent Command; beyond the outputs, look at the new TemplateCliTest cases and the lint test's at-doc schema check.; waiting for review
- 2026-11-19T16:39:49.704080200Z human:tsbo [in-review → done] — approved in REVIEW-0026
