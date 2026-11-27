---
id: TICKET-01M8EGSPYGRB20BMRC9JPZA58T
handle: TICKET-0066
type: ticket
title: Naming the Finding Kind's schema in Prompts
status: resolved
revision: 1
created: 2026-11-27T12:48:31.696523900Z
updated: 2026-11-27T12:48:31.696523900Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY494CJE1VR8FC21Y8F
    rel: depends-on
    handle: TICKET-0019
  - id: TICKET-01M8EGSPY7249KFFQG432YJ9MK
    rel: depends-on
    handle: TICKET-0029
  - id: TICKET-01M8EGSPY494CJE1VR8FC21Y8F
    rel: amends
    handle: TICKET-0019
  - id: TICKET-01M8EGSPY6C5RK4WT7VBPG1XJY
    rel: amends
    handle: TICKET-0023
  - id: TICKET-01M8EGSPY7249KFFQG432YJ9MK
    rel: amends
    handle: TICKET-0029
kind: grilling
gist: '`at-doc schema` is an Agent Command; a partial `_partials/finding-output` in
  `work-on-task` names, for each `type: finding` output, the kind''s schema, `at-doc
  create` with the kind and the derives-from ref, leaving the draft to `finish`, and
  `at-doc lint` (the check `finish` runs, not `validate`) before `finish`; without
  a kind it lists the kinds.'
resolved: 2026-11-27T12:48:31.617150900Z
---
# Naming the Finding Kind's schema in Prompts

## Question

Detailing T-0014: Prompt Templates whose output is a Finding should tell the Agent to read its kind's schema with `at-doc schema finding --kind <kind>` and to check the Finding with `at-doc validate` before `finish`. Open or contradicting: `schema` is no Agent Command ([Checking Documents](TICKET-0029-checking-documents.md) item 3 made only `validate` one), so `at-template lint` refuses it in a Prompt Template; `finish` checks Findings with `at-doc lint`, not `validate` ([Handing at-task's Document reads to at-doc](TICKET-0035-handing-at-task-s-document-reads-to-at-d.md)); outputs belong to Tasks, not templates, so where the instruction lives and when it renders; what an output `{type: finding}` without `kind` gets; how the Agent creates the Finding at all; whether the `checklists/finding` partial of [Structured Findings](TICKET-0019-structured-findings.md) comes along; and which tests.

## Resolution

Decided by the human while detailing P2 Task T-0014. Amends [Checking Documents](TICKET-0029-checking-documents.md), [Structured Findings](TICKET-0019-structured-findings.md) and [Spec/ADR tool and document store](TICKET-0023-spec-adr-tool-and-document-store.md). No new term, no ADR.

1. **`schema` is an Agent Command**: `x-agent: true` on `schema` in the doc Tool's contract. It only reads, and it prints the schema `validate`, `lint` and `finish` check against (029 item 4); `create`'s own description already points Agents to it.
2. **The check before `finish` is `at-doc lint <Handle>`**, not `validate`: it is the check `finish` runs, so a clean lint means `finish` passes. `validate` stays an Agent Command.
3. **Where**: a partial `prompts/_partials/finding-output.md`, called once by `work-on-task` with the root context (`template "_partials/finding-output" .`), after "## Outputs" and before the Agent Commands. It ranges over `.task.outputs` and renders only for outputs with `type: finding`; without one it renders nothing. P3's analyst templates call it too.
4. **What it says**: the Finding's whole lifecycle, under a heading "## Findings". As a guide (the wording is the builder's; the tests check the commands), for an output with `kind: note` on T-0014:
   1. `at-doc schema finding --kind note` shows the fields and the items a note Finding must have.
   2. `at-doc create --type finding --title "<title>" --field kind=note --ref derives-from=T-0014` creates the draft and returns its path; write the Finding in that file.
   3. Leave it a draft: `finish` approves it, so do not submit it for review. (The text does not name `at-doc submit`, so it is no command the template uses.)
   4. Before `finish`, run `at-doc lint <its Handle>` and fix every error; `finish` runs the same check.
5. **An output without `kind`**: step 1 becomes "`at-doc schema finding` lists the Finding Kinds; choose one (`note` if none fits) and run `at-doc schema finding --kind <kind>` for its fields and items"; steps 2 to 4 name `<kind>`. Open, not part of T-0014: whether `at-task` should require `kind` on a `type: finding` output.
6. **`agent-commands`** of `work-on-task` gains `at-doc schema`, `at-doc create` and `at-doc lint`.
7. **Not now**: the body and `items` guidance of 019 item 7 (`checklists/finding`) goes into the same partial with P3's analyst templates. [A Finding Executable](TICKET-0055-a-finding-executable.md) and [Specialised Executables for Agents](TICKET-0056-specialised-executables-for-agents.md) may move these steps to another Executable later; they amend this ticket then.
8. **Tests**: render tests in `TemplateCliTest` for a Task with `{type: finding, kind: note}`, one with `{type: finding}` without kind, and one with only `path` outputs (no "## Findings"); a test that `at-doc schema` is an Agent Command; the existing lint of the shipped `prompts/` stays green.
9. **Building it**: T-0014, detailed with these items.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/066-naming-the-finding-kind-s-schema-in-prompts.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.617150900Z r1 agent:author — imported
