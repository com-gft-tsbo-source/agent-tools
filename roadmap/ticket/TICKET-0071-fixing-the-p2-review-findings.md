---
id: TICKET-01M8EGSPYGG6D3ZD029S9VXY14
handle: TICKET-0071
type: ticket
title: Fixing the P2 review findings
status: resolved
revision: 1
created: 2026-11-27T12:48:31.696523900Z
updated: 2026-11-27T12:48:31.696523900Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY6C5RK4WT7VBPG1XJY
    rel: depends-on
    handle: TICKET-0023
  - id: TICKET-01M8EGSPYGYR7CQT38WEVJJ6WQ
    rel: depends-on
    handle: TICKET-0070
  - id: TICKET-01M8EGSPY6C5RK4WT7VBPG1XJY
    rel: amends
    handle: TICKET-0023
kind: grilling
gist: 'T-0030 fixes review findings 1, 2, 3, 4, 7, 8; jsonl flattens nested lists
  only where the contract says `x-cli-lines`; `submit`/`approve` lint the Document
  as it will be written, so a missing evidence hash is filled, not stale; `additionalProperties:
  false` in a contract body refuses unknown keys; `at-spec list --type` refuses in
  the 065 form; the Review Report gets a second skeleton for verdict `approved` ("All
  accepted.", "None."), `changes-requested` keeps the empty one.'
resolved: 2026-11-27T12:48:31.617150900Z
---
# Fixing the P2 review findings

## Question

Detailing T-0030: the human decided to fix findings 1, 2, 3, 4, 7 and 8 of the [P2 review](../../architecture/roadmap/reviews/phase-2-review.md) in P2, and added an amendment: `at-review create --verdict approved` should fill in the Review Report's body. Open: how each fix is shaped where the review names only the symptom (which responses jsonl flattens, how `submit` treats a missing hash, where unknown body keys are refused, how the `at-spec list --type` enum gives way to the refusal), whether the amendment breaks the rule that a skeleton gets only its title filled in, whether `--verdict changes-requested` gets text of its own, and the Task's scope and outputs.

## Resolution

> Amended while working on T-0030, decided by the human: item 5's help shows `--type <type> ...` and the line "Values of --type: adr, spec" (`x-cli-values: spec-types`), as `at-doc` does, not `--type <spec|adr>`: a parameter with `x-cli-values` has no such placeholder.

Decided by the human while detailing P2 Task T-0030. Amends [Spec/ADR tool and document store](TICKET-0023-spec-adr-tool-and-document-store.md) (item 6). Decides the Review Report's skeleton, which no ticket had decided (only T-0013's History). No new term, no ADR.

1. **One Task**: T-0030 fixes all six findings and the amendment, test-first, one commit per finding, on branch `p2/review-fixes`. The "Decision:" lines of the review file stay empty; T-0029 records the outcomes.
2. **jsonl flattening is declared in the contract** (finding 1): an operation that wants each item's nested list printed one element per line says so with `x-cli-lines: <key>` (for `at-task list`: `x-cli-lines: tasks`, as [Managing Groups](TICKET-0024-managing-groups.md) item 7 decides). `Operation` carries it beside `x-cli-text`, the contract checks validate it, and `Cli` passes it to the Renderer. Without the mark, `--format jsonl` only unwraps a top-level object holding one list and prints each element as it is; so `at-doc find --fields refs --format jsonl` prints one summary per Document. `common` holds no knowledge of Task Lists.
3. **A missing evidence hash is not stale** (finding 2): `submit` and `approve` lint the Document as it will be written: pending hand edits folded in and missing hashes filled in memory, as [Extensible frontmatter and references](TICKET-0016-extensible-frontmatter-and-references.md) item 4 and [Document lifecycle details](TICKET-0031-document-lifecycle-details.md) item 2 decide; a file that really changed is still refused. `lint` (read-only) reports nothing for an anchor without a hash: the next write fills it. A numeric `lines` (YAML `3`) is read by lint as the write path reads it, as the string `"3"`, not as the whole file. This holds for every caller of `submit` and `approve` (`at-review submit`, `at-task` approving through `at-doc`).
4. **Unknown body keys are refused by the contract** (finding 3): `Schema` keeps `additionalProperties`, and `SchemaValidation` refuses keys a schema with `additionalProperties: false` does not declare: `body has no [bogus]; it takes [type, title, ref, refs, evidence, fields].`, exit 2. `NewDocument` and `NewReview` in the doc contract declare it. `at-task create` keeps its own type-dependent check.
5. **`at-spec list --type` refuses like every other path** (finding 4): the `spec.list` `type` parameter loses its enum, so `Documents.types()` refuses a type outside the subset in the form of [Detailing the human Frontends](TICKET-0065-detailing-the-human-frontends.md) item 1 (exit 2). The help still shows `--type <spec|adr>` (e.g. through `x-cli-values` naming the Frontend's subset). The tests assert the full text for `brief` and `review-report`.
6. **Message defects** (finding 7): where violations ending in a period are joined and ". Nothing was written" appended (`Lifecycle.requireClean`, `supersede`, `Drafts.create`, `Imports`), the trailing period is dropped first; a test asserts no "..". `Scope.refusal` writes "an" before a type starting with a vowel ("ADR-0001 is an adr", "is an analysis"); the tests asserting "is a adr" and "is a analysis" change.
7. **x-merge** (finding 8): `BuiltInTypesTest` loads a Workspace Finding Kind declaring `"x-merge": "r"` and expects the load error. `FindingKinds.MERGE_RULES` becomes an ordered list, so the message names the rules in a stable order.
8. **Review Report skeletons by verdict** (the amendment): the Review Report has two static skeletons in `dist/types/`, overridable in `<ws>/.agent-tools/types/` like any other:
   - `review-report.body.md`: `# {{.title}}`, `## Summary`, `## Findings`, `## Requested changes`, all empty.
   - `review-report.approved.body.md`: the same headings, with "All accepted." under Summary and "None." under Findings and Requested changes.

   `at-review create --verdict approved` (and `at-doc create --type review-report` with `fields.verdict: approved`) takes the second; `--verdict changes-requested` takes the first, since only the reviewer knows what to request. Still only `{{.title}}` is substituted: the exception to item 6 of 023 is that the verdict picks the skeleton, not that text is generated. No lint rule checks the body.
9. **Outputs of T-0030**: `types/review-report.approved.body.md`, `Renderer.java`, the task contract (`x-cli-lines`), `Lifecycle.java`, `SchemaValidation.java`, the doc contract, `Scope.java` and `BuiltInTypesTest.java`, each by `path`.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/071-fixing-the-p2-review-findings.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.617150900Z r1 agent:author — imported
