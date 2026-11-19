---
id: 066
title: Naming the Finding Kind's schema in Prompts
labels: [wayfinder:grilling]
status: closed
assignee: Thomas Brunko
blocked_by: [19, 29]
---

## Question

Detailing T-0014: Prompt Templates whose output is a Finding should tell the Agent to read its kind's schema with `at-doc schema finding --kind <kind>` and to check the Finding with `at-doc validate` before `finish`. Open or contradicting: `schema` is no Agent Command ([Checking Documents](029-checking-documents.md) item 3 made only `validate` one), so `at-template lint` refuses it in a Prompt Template; `finish` checks Findings with `at-doc lint`, not `validate` ([Handing at-task's Document reads to at-doc](035-handing-document-reads-to-at-doc.md)); outputs belong to Tasks, not templates, so where the instruction lives and when it renders; what an output `{type: finding}` without `kind` gets; how the Agent creates the Finding at all; whether the `checklists/finding` partial of [Structured Findings](019-structured-findings.md) comes along; and which tests.

## Resolution

Decided by the human while detailing P2 Task T-0014. Amends [Checking Documents](029-checking-documents.md), [Structured Findings](019-structured-findings.md) and [Spec/ADR tool and document store](023-spec-adr-tool-and-document-store.md). No new term, no ADR.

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
7. **Not now**: the body and `items` guidance of 019 item 7 (`checklists/finding`) goes into the same partial with P3's analyst templates. [A Finding Executable](055-a-finding-executable.md) and [Specialised Executables for Agents](056-specialised-executables-for-agents.md) may move these steps to another Executable later; they amend this ticket then.
8. **Tests**: render tests in `TemplateCliTest` for a Task with `{type: finding, kind: note}`, one with `{type: finding}` without kind, and one with only `path` outputs (no "## Findings"); a test that `at-doc schema` is an Agent Command; the existing lint of the shipped `prompts/` stays green.
9. **Building it**: T-0014, detailed with these items.
