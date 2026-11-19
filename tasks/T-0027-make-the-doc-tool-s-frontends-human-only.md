---
id: T-01M7SK4NQKRMNQ088M4F9TGZW7
handle: T-0027
type: task
title: Make the doc Tool's Frontends human-only over a generic at-doc
status: done
revision: 5
created: 2026-11-19T09:45:24.998662900Z
updated: 2026-11-19T16:09:17.584358500Z
author: agent:meta
refs:
  - id: T-01M7MWR38D51HJ8HJSTTEJ3Q77
    rel: depends-on
group: p2
role: coder
template: work-on-task
review: human
vars:
  project: agent-tools
  kind: creation
  phase: P2
rework: 0
attempts: 0
blockers: []
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/065-detailing-the-human-frontends.md
  - name: frontends
    glob: architecture/roadmap/tickets/054-expressive-executables-for-humans.md
  - name: review-executable
    glob: architecture/roadmap/tickets/053-the-review-executable.md
  - name: store
    glob: architecture/roadmap/tickets/023-spec-adr-tool-and-document-store.md
  - name: adrs-in-docs
    glob: architecture/roadmap/tickets/045-moving-the-adrs-into-docs.md
  - name: phase
    glob: architecture/roadmap/phase-2-specs-and-documents.md
  - name: tools-guide
    glob: tools/CLAUDE.md
  - name: planning-guide
    glob: architecture/CLAUDE.md
  - name: doc-contract
    glob: tools/doc/src/main/resources/openapi.yaml
  - name: scope
    glob: tools/doc/src/main/java/com/gft/tsbo/agenttools/doc/domain/Scope.java
  - name: doc-usecases
    glob: tools/doc/src/main/java/com/gft/tsbo/agenttools/doc/usecase/*.java
  - name: task-contract
    glob: tools/task/src/main/resources/openapi.yaml
  - name: transitions
    glob: tools/task/src/main/java/com/gft/tsbo/agenttools/task/usecase/Transitions.java
  - name: adr-executables
    id: ADR-0005
    min-status: approved
outputs:
  - path: tools/doc/src/main/resources/openapi.yaml
  - path: tools/doc/src/main/java/com/gft/tsbo/agenttools/doc/domain/Scope.java
  - path: tools/doc/src/main/java/com/gft/tsbo/agenttools/doc/usecase/Checks.java
  - path: tools/doc/src/test/java/com/gft/tsbo/agenttools/doc/ReviewCliTest.java
  - path: tools/doc/src/test/java/com/gft/tsbo/agenttools/doc/domain/ScopeTest.java
  - path: tools/doc/pom.xml
  - path: tools/task/src/main/java/com/gft/tsbo/agenttools/task/usecase/Transitions.java
  - path: tools/task/src/test/java/com/gft/tsbo/agenttools/task/ReviewExecutableCliTest.java
  - path: tools/CLAUDE.md
  - path: architecture/CLAUDE.md
---
Make `at-doc` the generic Executable of the `doc` Tool that writes every type of the store (`spec`, `adr` and `review-report` too), and `at-spec` and `at-review` Frontends for humans: no Agent Commands, and a type outside their subset refused in one wording that names the covering Frontend and `at-doc`. 'One open Review Report per Task' becomes a lint error, `at-task review submit` names `at-doc submit` again for a draft, and `architecture/CLAUDE.md` lets Agents write ADRs through `at-doc`. Every rule is in 'Detailing the human Frontends' (input decision) and 'Expressive Executables for humans' (input frontends); where an older ticket differs, they win. Read them first, together with 'The review Executable' (input review-executable) and phase-2 deliverable 10 (input phase). Build on `Scope` (today `owner`, `writes`, `includes`), whose refusals are worded in six places: `Writes.writable`, `Drafts` (create), `Imports`, `Documents` (show and `--type`) and `Checks` (lint); on `Checks.issues` next to `reviewedTask` for the lint rule, and `Lifecycle.requireClean` that turns lint errors into refusals of `submit` and `approve`; on `Reviews.create` (its open-report check stays); and on `Transitions` in tools/task for the hint.

## Scope

1. **`at-doc` writes the whole store** (frontends item 3): `Scope` stops naming an owner per stored type. Each Executable covers a set of types: `at-doc` every stored type, `at-spec` `spec` and `adr`, `at-review` `review-report`. The types other Tools own stay as they are (`task`, `group`, `set`, `loop` to `at-task`, `run` to `at-prompt-runner`) and are refused by every Executable of the `doc` Tool. `stored(type)` keeps its meaning. `at-doc` create, revise, submit, approve, rework, supersede, reanchor and import take specs, ADRs and Review Reports like any other type.
2. **One refusal form** (decision items 1, 2): one helper on `Scope` builds every refusal, used by all six places; exit 2 as today. A type covered by another Frontend: `SPEC-0001 is a spec, which at-review does not cover. Use at-spec submit SPEC-0001, or at-doc submit SPEC-0001.` (the command is the one refused: show, lint, revise, ...). A type no Frontend covers names `at-doc` alone: `... Use at-doc show DOC-0003.` Create: `at-review does not cover spec. Use at-spec create, or at-doc create --type spec.` Import: the source is still refused as a whole, each file naming `use at-spec import or at-doc import` (or `at-doc import` alone); `list --type` names the same alternatives. A type another Tool owns, from any Executable of the `doc` Tool: `T-0003 is a task, which at-spec does not cover. at-task writes it.` (no `at-doc`).
3. **`at-doc create --type review-report`** (decision item 3): generic, the house skeleton of the type, refs through `--ref reviews=<Task>`; no `--task`, no `--verdict`, no check that the Task is in review. `at-doc submit` of a Review Report moves it from draft to review only and does not call `at-task` (decision item 6).
4. **Lint error 'one open Review Report per Task'** (decision item 4, frontends item 4): of two Review Reports in `draft` or `review` with a `reviews` ref to the same Task (by id or Handle, as `Reviews.reviewed` reads it), the newer gets an error: the later `created`, on a tie the higher Handle number; the older stays clean; approved and superseded reports do not count. Message: `REVIEW-0023: T-0027 already has the open Review Report REVIEW-0021 (review); a Task has one open Review Report.` It refuses `submit` and `approve` through `requireClean`, on every Executable. `at-review create` keeps its exit-4 refusal; `at-doc create` does not check. Remove the leftover Javadoc above `reviewedTask`.
5. **No Agent Commands on the Frontends** (decision item 5, frontends item 2): drop `x-agent` from the eleven `spec.*` and `review.*` operations that carry it; `at-doc`'s eight stay. No new contract check.
6. **The hint** (frontends item 5): `at-task review submit` for a draft says `<R> is a draft; submit it first: at-doc submit <R> --revision <n>`; update the Javadoc in `Transitions` and the text of the operation in tools/task's openapi.yaml.
7. **Contract and docs** (decision item 8): in tools/doc's openapi.yaml reword `info.description` (at-doc writes the whole store; at-spec and at-review are Frontends for humans over the same use cases, covering specs and ADRs, and Review Reports) and every operation text that speaks of 'at-doc's types' or a hint to `at-spec`/`at-review`. In tools/CLAUDE.md fix the doc module notes (`Scope` is in `doc.domain`; coverage instead of an owner per stored type). Name `at-review` in the description of tools/doc/pom.xml. In architecture/CLAUDE.md (section 'ADRs and specs') drop the sentence 'Until T-0027 is built, ...'; the steps there already use `at-doc`.

## Tests

Test-first, end to end through CliHarness. Rewrite the tests that assert the old ownership instead of keeping them beside the new ones: `ScopeTest`; `LifecycleCliTest` `Create.eachExecutableRefusesTheOthersTypes` and `Lifecycle.eachExecutableRefusesTheOthersDocuments`; in `DocCliTest` the create, reanchor and import refusals and `Spec.refusesDocumentsOfAtDocsContext`; `ReviewCliTest.Ownership`; `ReviewExecutableCliTest.reviewSubmitNamesAtReviewForADraft` and the two hint assertions in `TaskCliTest`. Cover: `at-doc` takes a spec, an ADR and a Review Report through create, revise, submit and (as a human) approve, and imports an ADR; each Frontend refusing on a write command, create, import, show, `list --type` and lint in the new wording, for a type of the other Frontend, a type of `at-doc` alone and a Task; the lint rule (the newer report gets the error, the older is clean, a tie decided by Handle, an approved or superseded report not counting, the error refusing `submit` and `approve` on `at-doc` and `at-review`); `at-review create` still exiting 4 on a second open report; `at-doc create --type review-report` without a Task check; `at-spec` and `at-review` exposing no Agent Command (`Operation.agent` false for all their operations); the `at-task review submit` hint naming `at-doc submit`. `mvn verify` green, run from the Bash tool.

## History

- 2026-11-19T09:45:24.979572900Z agent:meta — created
- 2026-11-19T15:48:59.852738800Z agent:meta — updated description, inputs, outputs
- 2026-11-19T15:53:07.266587500Z agent:coder [open → in-progress] — started
- 2026-11-19T16:07:19.020625400Z agent:coder — Scope covers types (at-doc the whole store, Frontends their subset, other Tools via Scope.writers) and words every refusal (refusal, importRefusal), used by Writes, Drafts, Imports, Documents (show, list --type) and Checks (lint); lint rule 'one open Review Report per Task' in Checks.secondOpenReport (newer by created then Handle, a supersedes chain counts as one, decided by the human and noted in ticket 065); x-agent dropped from the 11 Frontend operations; at-task review submit hint names at-doc submit; contract texts, tools/CLAUDE.md, doc pom and architecture/CLAUDE.md updated; tests rewritten in ScopeTest, ReviewCliTest, LifecycleCliTest, DocCliTest, ReviewExecutableCliTest, TaskCliTest; mvn verify green.
- 2026-11-19T16:07:22.175394100Z agent:coder [in-progress → in-review] — finished: at-doc writes every type of the store and at-spec and at-review are Frontends without Agent Commands that refuse types outside their subset in one wording built on Scope; one open Review Report per Task is a lint error and at-task review submit names at-doc submit; reviewer: the supersedes-chain exception in the lint rule (amendment note in ticket 065), that the Task in a reviews ref is compared as written (a Handle and a Document ID of the same Task do not match), the import extension files[].executable now naming the first writer (the covering Frontend or at-doc), and that at-doc keeps reading other Tools' types it never stores.; waiting for review
- 2026-11-19T16:09:17.582843400Z human:tsbo [in-review → done] — approved in REVIEW-0025
