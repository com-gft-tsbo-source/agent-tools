---
id: T-01M7WEH8TXRPJJ7Q6YBJM0KBEJ
handle: T-0030
type: task
title: Fix the code findings of the P2 review
status: open
revision: 4
created: 2026-11-20T12:22:38.191667800Z
updated: 2026-11-20T13:07:47.592632800Z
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
    glob: architecture/roadmap/tickets/071-fixing-the-p2-review-findings.md
  - name: review
    glob: architecture/roadmap/reviews/phase-2-review.md
  - name: phase
    glob: architecture/roadmap/phase-2-specs-and-documents.md
  - name: evidence
    glob: architecture/roadmap/tickets/016-*.md
  - name: queries
    glob: architecture/roadmap/tickets/017-*.md
  - name: groups
    glob: architecture/roadmap/tickets/024-*.md
  - name: lifecycle
    glob: architecture/roadmap/tickets/031-*.md
  - name: frontends
    glob: architecture/roadmap/tickets/054-*.md
  - name: frontend-refusals
    glob: architecture/roadmap/tickets/065-*.md
  - name: tools-guide
    glob: tools/CLAUDE.md
rework: 0
attempts: 0
blockers: []
outputs:
  - path: types/review-report.approved.body.md
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/adapter/cli/Renderer.java
  - path: tools/task/src/main/resources/openapi.yaml
  - path: tools/doc/src/main/java/com/gft/tsbo/agenttools/doc/usecase/Lifecycle.java
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/domain/contract/SchemaValidation.java
  - path: tools/doc/src/main/resources/openapi.yaml
  - path: tools/doc/src/main/java/com/gft/tsbo/agenttools/doc/domain/Scope.java
  - path: tools/common/src/test/java/com/gft/tsbo/agenttools/common/usecase/BuiltInTypesTest.java
---
Fix findings 1, 2, 3, 4, 7 and 8 of the P2 review (`architecture/roadmap/reviews/phase-2-review.md`) and the human's amendment on Review Report skeletons, test-first, as [Fixing the P2 review findings](architecture/roadmap/tickets/071-fixing-the-p2-review-findings.md) decides. That ticket is the authority; this description says where to start. One commit per finding.

## Scope

1. **jsonl flattening** (ticket 071 item 2). `tools/common/src/main/java/com/gft/tsbo/agenttools/common/adapter/cli/Renderer.java#lines` flattens any response whose items each hold one list of objects, so `at-doc find --fields refs --format jsonl` prints the refs instead of one summary per Document. Add the contract extension `x-cli-lines: <key>` to `Operation` (beside `text`, `fence`, `objects`; parsed in `common/usecase/LoadContract.java`, checked in `common/domain/contract/ContractChecks.java` like `x-cli-text`: it must name a list property of the items), pass the operation to the Renderer from `Cli`, and flatten only under that mark. Mark `at-task list` with `x-cli-lines: tasks` in `tools/task/src/main/resources/openapi.yaml`. Without the mark, `lines` only unwraps a top-level object holding one list.
2. **Missing evidence hash** (item 3). `tools/doc/src/main/java/com/gft/tsbo/agenttools/doc/usecase/Lifecycle.java` `submit` and `approve` call `requireClean` (lint of the file as it is) before `store.update`, so an anchor without `hash` is reported as "has changed" and refused. Lint the Document as it will be written: hand edits folded in, missing hashes filled in memory (`DocumentStore.prepared`/`hashedEvidence`), then the lint, then the write. In `tools/common/src/main/java/com/gft/tsbo/agenttools/common/usecase/DocumentStore.java` the stale-evidence lint reports nothing for an anchor without a hash, and reads a numeric `lines` as the string the write path makes of it. `at-review submit` and `at-task`'s approve go through the same `Lifecycle` methods.
3. **Unknown body keys** (item 4). `DocModule.newDraft`/`newReview` read known keys and drop the rest; the common request check ignores unknown body keys. Make `common/domain/contract/Schema.java` keep `additionalProperties` (parsed in `LoadContract`) and `tools/common/src/main/java/com/gft/tsbo/agenttools/common/domain/contract/SchemaValidation.java` refuse undeclared keys where it is `false`: `body has no [bogus]; it takes [type, title, ref, refs, evidence, fields].`, exit 2. Declare `additionalProperties: false` on `NewDocument` and `NewReview` in `tools/doc/src/main/resources/openapi.yaml`. `at-task create` keeps its own check (`task/usecase/Planning.java`).
4. **`at-spec list --type`** (item 5). Drop the enum `[spec, adr]` of `spec.list`'s `type` parameter in the doc contract so `tools/doc/src/main/java/com/gft/tsbo/agenttools/doc/usecase/Documents.java#types` refuses in the form of ticket 065 item 1 (`at-spec does not cover review-report. Use at-review list, or at-doc list --type review-report.`, exit 2). The help still shows `--type <spec|adr>` (`DocCliTest` asserts it), e.g. through an `x-cli-values` naming the Frontend's subset. `DocCliTest$Spec#refusesDocumentsOfAtDocsContext` asserts the full text for `brief` and `review-report`, not only the exit code.
5. **Message defects** (item 6). Drop a trailing period before ". Nothing was written" is appended in `Lifecycle.requireClean`, `Lifecycle.supersede`, `Drafts.create` and `Imports` (`tools/doc/src/main/java/com/gft/tsbo/agenttools/doc/usecase/`); a test asserts no "..". `tools/doc/src/main/java/com/gft/tsbo/agenttools/doc/domain/Scope.java#refusal` writes "an" before a type starting with a vowel; update the tests asserting "is a adr" / "is a analysis" (`ScopeTest`, `LifecycleCliTest`, `ReviewCliTest`).
6. **x-merge** (item 7). A test in `tools/common/src/test/java/com/gft/tsbo/agenttools/common/usecase/BuiltInTypesTest.java` loads a Workspace Finding Kind with `"x-merge": "r"` and expects the load error (`tools/common/src/main/java/com/gft/tsbo/agenttools/common/domain/document/FindingKinds.java`). Make `MERGE_RULES` an ordered list so the message is stable, and assert it.
7. **Review Report skeleton by verdict** (item 8). Add `types/review-report.approved.body.md`: the headings of `types/review-report.body.md` with "All accepted." under `## Summary` and "None." under `## Findings` and `## Requested changes`. `Drafts.create` (`skeleton()`) picks it for a Review Report whose `fields.verdict` is `approved`, Workspace override first as for every skeleton; still only the title placeholder is substituted. `changes-requested` keeps the empty skeleton. Change `ReviewCliTest#writesADraftBoundToTheTaskWithItsSkeleton` and add a test per verdict, through `at-review create` and `at-doc create --type review-report`.

## Tests

Each finding gets a failing test first, end to end through CliHarness in a scratch Workspace where it concerns a command: `at-doc find --fields refs --format jsonl` (one summary per line) and `at-task list --format jsonl` (still one Task per line); `submit` and `approve` of a draft with a hand-added anchor without hash (succeed, hash filled), a really changed anchor (still refused), `lint` without hash (no issue), numeric `lines`; `at-doc create --body '{"bogus":1}'` and a top-level `items` (exit 2); `at-spec list --type review-report`/`brief`; no ".." in a rejection; "is an adr"; invalid `x-merge`; both Review Report skeletons. Unit tests for `Renderer`, `SchemaValidation` and the contract check of `x-cli-lines`.

Check the `--format md` output of `at-task list`, `at-doc find --fields refs` and `at-review create`. The finish summary names the files changed beyond the outputs (e.g. `Operation`, `LoadContract`, `ContractChecks`, `Cli`, `Schema`, `DocumentStore`, `Drafts`, `Imports`, `Documents`).

## History

- 2026-11-20T12:22:38.169806600Z agent:meta — created
- 2026-11-20T12:38:49.574053600Z agent:meta — updated description
- 2026-11-20T13:07:31.364073100Z agent:meta — updated description, inputs, outputs
- 2026-11-20T13:07:47.588900500Z agent:meta — updated description
