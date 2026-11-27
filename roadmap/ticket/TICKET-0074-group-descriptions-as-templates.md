---
id: TICKET-01M8EGSPYGMT22N542WNHW6R27
handle: TICKET-0074
type: ticket
title: Group descriptions as templates
status: resolved
revision: 1
created: 2026-11-27T12:48:31.696523900Z
updated: 2026-11-27T12:48:31.696523900Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY16638QHX4D1S9DXSH
    rel: depends-on
    handle: TICKET-0011
  - id: TICKET-01M8EGSPYGQRKESWS4SEEJ6HS0
    rel: depends-on
    handle: TICKET-0073
  - id: TICKET-01M8EGSPY16638QHX4D1S9DXSH
    rel: amends
    handle: TICKET-0011
  - id: TICKET-01M8EGSPYGQRKESWS4SEEJ6HS0
    rel: amends
    handle: TICKET-0073
kind: grilling
gist: '`at-template render --task` renders a Group''s description against the Prompt''s
  data incl. `task.labels`; a new helper `has <value> <list>`; no literal-brace switch,
  a parse check on Group writes; Group `p2`''s code rules apply unless a Task has
  the label `no-code`; built by T-0032 before T-0029.'
resolved: 2026-11-27T12:48:31.620319000Z
---
# Group descriptions as templates

## Question

Detailing T-0029: its Prompt shows the rules of Group `p2` on `mvn verify`, test-first work and `--format md` output, which do not apply to a Task without code; the Task's description can only contradict them. The Group description reaches the Prompt as raw text (`ReadModel.promptData`), not rendered as [Templated Task definitions](TICKET-0011-templated-task-definitions.md) renders a Task's body, so it cannot depend on the Task. And a Task's body sees only the structural `task.*` keys, not its `labels`. How does a Group state rules that hold only for some of its Tasks?

## Resolution

Decided by the human while detailing P2 Task T-0029. Amends [Templated Task definitions](TICKET-0011-templated-task-definitions.md) (item 2: the Group's description is rendered too) and [Closing P2](TICKET-0073-closing-p2.md) (items 4 and 8). No new term, no ADR.

1. **Rendered when the Prompt is built**: `at-template render --task` renders the Group's description against the Prompt's data (`ReadModel.promptData`): `task.*` with the rendered fields incl. `labels`, `group.*`, `vars.*`, `inputs.*`. The Group's file and `at-task group show` keep the raw text, as a Task's file does. The Task's own render scope (`RenderTask`) stays unchanged.
2. **A helper `has <value> <list>`** joins `common`'s template functions (`Functions.standard()`, beside `hasPrefix` and `contains`), with Sprig's argument order: true when the list holds an element equal to the value; a missing (nil) list is false; a value that is not a list is an error. A Group writes `{{ if not (has "no-code" .task.labels) }}…{{ end }}`.
3. **No switch for literal braces**: a Group has no `render` or `delims`; it writes `{{"{{"}}` if it needs a literal brace. `group create` and `group update` check that the description parses (exit 2, naming the Group). A description that fails when rendered makes `render --task` fail with exit 2, naming "(Group <key>) description".
4. **The label `no-code`**: in Group `p2`, the rules on `mvn verify`, "Work test-first … CliHarness" and "Check the `--format md` output" stand under `{{ if not (has "no-code" .task.labels) }}`; reading CLAUDE.md, the author variable, the branch, the finish summary and committing only when asked stay for every Task. T-0029 carries the label, and its description no longer says that the Group's rules do not apply; its checks (links resolve, `at-doc lint` clean) stay.
5. **Built by T-0032** in Group `p2` (`role: coder`, `review: human`, test-first), on which T-0029 depends. T-0032 changes Group `p2`'s description last, with `at-task group update`, since before the feature exists the condition would show raw in every Prompt.
6. **P2's Status line** names this as built before closing, with a link to this ticket.
7. **Outputs of T-0032**: `Functions.java`, `ReadModel.java` and the Group file `tasks/G-0001-p2-spec-adr-tool-doc-store.md`, each by `path`.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/074-group-descriptions-as-templates.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.620319000Z r1 agent:author — imported
