---
id: T-01M906Q3HWEZHBYWCKTNHA1QTW
handle: T-0090
type: task
title: Add and remove one input with refine and update
status: done
revision: 9
created: 2026-12-04T09:38:40.339936900Z
updated: 2026-12-09T13:30:20.372654800Z
author: agent:meta
refs:
  - id: T-01M906PZSA1QBF80ADPMESMTN8
    rel: depends-on
    handle: T-0089
  - id: TICKET-01M906V39HH12SPYGEXTP69KQV
    rel: input
    handle: TICKET-0139
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8XX5SS5AK7V3Q4X7XG958AT
    rel: input
    handle: TICKET-0133
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M906V39HH12SPYGEXTP69KQV
    rel: detailed-by
    handle: TICKET-0139
    pins:
      preflight:
        revision: 3
group: p4
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-4-tool-fixes-and-ticket-prompts.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0139-*.md
  - name: ticket
    glob: roadmap/ticket/TICKET-0133-*.md
outputs:
  - path: tools/task/src/main/resources/openapi.yaml
  - path: prompts/preflight-task.md
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v1
---
Build [Adding one input with refine](roadmap/ticket/TICKET-0133-adding-one-input-with-refine.md) (input `ticket`): a repeatable `--input <name>=<value>` on `at-task refine` and `at-task update` adds an input or replaces the one of the same name (a value with `*`, `?` or `/` is a glob, any other a Handle or Document ID); a repeatable `--remove-input <name>` removes one, an unknown name is refused (exit 5); `inputs` in `--body` still replaces the list, and the flags apply after it.

Settled in the Preflight:

- The value is split at the first `=`. A glob value writes `{name, glob}`; any other writes `{name, id}` with the value as given, like an `id` input in `--body`; no flag sets `min-status`.
- `--input` refuses an `id` value that names no Document (exit 5), naming the glob form for tickets (`roadmap/ticket/TICKET-NNNN-*.md`), since at-task resolves `id` inputs only through at-doc. An `id` input in `--body` stays unchecked.
- A name given to both `--input` and `--remove-input` is a usage error (exit 2). `--remove-input` is checked against the list after the body; it matches only a stored `name`, so an unnamed input is not removed by flag.
- Step 3 of `prompts/preflight-task.md` adds the Detail ticket with `--input <name>=roadmap/ticket/TICKET-NNNN-*.md` instead of the whole `inputs` list.

Tests: add, replace and remove on both commands; a Handle input resolved as `id`; an `id` value naming no Document; the unknown name; the same name in both flags; an unnamed input; body and flags together; `update` of an input still sends an `open` Task to `draft`.

## History

- 2026-12-04T09:38:40.291779700Z r1 agent:meta create content — created
- 2026-12-04T12:28:05.436453300Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-04T12:37:29.478987300Z r3 agent:coder refine content {description, outputs} — refined
- 2026-12-04T12:37:43.770747400Z agent:coder log lifecycle — Preflight Q1: a Handle value writes {name, id} as given; no min-status flag
- 2026-12-04T12:37:46.098736800Z agent:coder log lifecycle — Preflight Q2: --input refuses an id value naming no Document (exit 5), naming the glob form for tickets
- 2026-12-04T12:37:48.595501200Z agent:coder log lifecycle — Preflight Q3: a name in both --input and --remove-input is exit 2; removals checked after the body
- 2026-12-04T12:37:51.005273600Z agent:coder log lifecycle — Preflight Q4: --remove-input matches only a stored name; the value splits at the first =
- 2026-12-04T12:37:53.469821100Z agent:coder log lifecycle — Preflight Q5: step 3 of prompts/preflight-task.md uses --input; the prompt becomes an output
- 2026-12-04T12:37:57.560074700Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Preflight: settled Handle values, the existence check, flag conflicts and unnamed inputs; added prompts/preflight-task.md to the outputs.; waiting for approval
- 2026-12-04T12:41:50.988503600Z r5 human:tsbo [awaiting-approval → open] approve lifecycle — approved
- 2026-12-04T12:42:03.697403700Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-04T12:45:01.060000400Z agent:coder log lifecycle — Wrote InputFlagsCliTest; added --input/--remove-input to the contract of update and refine, usecase.InputFlags and Planning.withInputs; step 3 of prompts/preflight-task.md uses --input
- 2026-12-04T13:03:50.884532900Z agent:coder log lifecycle — InputFlagsCliTest green (35 tests on update and refine); md output and --help checked; at-template lint --dir prompts clean; mvn verify green
- 2026-12-04T13:03:54.033593700Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: refine and update take repeatable --input <name>=<glob|Handle> and --remove-input <name>, applied after the body by usecase.InputFlags (Planning.withInputs checks id values against at-doc); step 3 of prompts/preflight-task.md uses --input; tests in InputFlagsCliTest; beyond the outputs look at InputFlags, Planning.update/refine (refine now applies the flags after its state and revision checks) and the line added to tools/CLAUDE.md.; waiting for review
- 2026-12-04T13:05:22.372651400Z r8 human:tsbo [in-review → done] review submit lifecycle — approved in REVIEW-0088
- 2026-12-09T13:30:20.372342100Z r9 human:tsbo migrate lifecycle — moved the Preflight Pin into the refs
