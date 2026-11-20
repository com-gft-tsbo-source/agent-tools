# P2 review

Review of [P2](../phase-2-specs-and-documents.md) by `agent:reviewer` in T-0010, as [Reviewing a phase](../tickets/070-reviewing-a-phase.md) decides. `mvn verify` was green at the start (exit 0, 2026-11-20). End-to-end runs used fresh scratch Workspaces; on the repo Workspace only read-only commands ran (`at-doc lint`: 37 Documents, 0 errors, 0 warnings). Test names are `Class#method` under `tools/*/src/test/java/com/gft/tsbo/agenttools/`.

## Done when

| # | Item | Verdict | Evidence |
|---|------|---------|----------|
| 1 | Three Executables of the `doc` Tool; startup contract checks; `at-doc` writes every type, the Frontends their subsets, without Agent Commands | met | `ReviewCliTest#theFrontendsHaveNoAgentCommands` (real contract through `LoadContract`), `LoadContractTest`, `ScopeTest` (7 methods), `LifecycleCliTest#aFrontendRefusesTypesOutsideItsSubsetAndAtDocOnlyOtherTools`, `ReviewCliTest#atReviewRefusesTheOtherTypesNamingTheirWriters`, `DocCliTest$Spec#hasNoCommandsBeyondItsOwn`. End to end: `at-doc create` wrote all seven store types; `at-doc create --type task` → "at-doc does not cover task. at-task writes it."; `--type run` → "… at-prompt-runner writes it."; `at-spec create --type brief` → exit 2, "Use at-doc create --type brief." Finding 10. |
| 2 | `find`, `show`, `list` as in Document queries; incremental index; `reindex` | partly | `DocCliTest$Find` (13 methods), `$ListAndShow`, `$ObjectFormats`, `$Index#isRefreshedOnEveryCallAndRebuiltByReindex`, `DocumentStoreTest#refreshRereadsOnlyFilesWhoseSizeOrTimeChanged`, `#reindexRebuildsTheIncrementallyMaintainedIndex`. End to end: an unchanged `list` leaves the index untouched; a hand-edited title is found at once; `reindex` → `{"documents": 8, "skipped": [...]}`. But `find --fields refs --format jsonl` prints the refs instead of one summary per Document: finding 1. |
| 3 | Write and lifecycle commands with `--revision` in every Executable; hand edits folded in; supersede flips only on approval | partly | `LifecycleCliTest$Lifecycle` (8), `$HandEdits` (4), `$Supersede` (5), `ReviewCliTest#atDocRunsEveryWriteOfAReviewReport`, `DocumentStoreTest#aHandEditIsToldApartAndNamesTheToolFieldsItChanged`. End to end: `revise` after a hand edit → revision 2, `changed: true`, ref normalised, hash filled, link definition generated; a second `revise` → `changed: false`; a hand-added ref is folded in by `submit`; FINDING-0001 stays `approved` until `approve FINDING-0002` prints `superseded: FINDING-0001`. But `submit` does not fill a missing evidence hash (finding 2), and `at-doc create` drops unknown body keys (finding 3). |
| 4 | `lint`, `validate`, `schema`, `reanchor`, incl. `stale-evidence` and Finding Kinds | met | `DocCliTest$Lint` (7), `$Validate` (4), `$Schema` (6), `$Reanchor` (3), `LifecycleCliTest#submitAndApproveAreRefusedOnStaleEvidence`, `TypeRegistryTest`, `BuiltInTypesTest#aWorkspaceKindChecksKeysFieldsAndEvidenceNames`. End to end: a stale anchor on a draft is an error (exit 5), after submit a warning; `reanchor` → revision 2 and a clean lint; a hand-broken Finding gives `kind-mismatch` errors. Finding 8. |
| 5 | `import` atomic, keeps Handles, revision 1 | met | `DocCliTest$Import` (7), `DocumentStoreTest#writesNoneWhenOneBreaksTheRulesAndReportsEachByHandle`, `#aTakenOrDoubledHandleIsAViolation`. End to end: a brief in an ADR source → exit 2, "refused as a whole … Nothing was written."; a taken SPEC-0001 is renumbered SPEC-0002; `revision: 1`; `created: 2026-11-11` → `2026-11-11T00:00:00.000000000Z`. Finding 9. |
| 6 | `at-task` reads and approves Documents only through `at-doc`; `review submit` refuses a report not in `review`/`approved` | met | Port `task/port/Documents.java`, sole adapter `AtDocDocuments` calling `context.call("at-doc", …)`; `DocumentStore` in `at-task` only for `tasks`. `TaskCliTest$Documents` (3), `$Findings` (5), `$ReviewSubmit` (6), `ReviewExecutableCliTest` (6), `LocalCallsTest` (9). End to end: a draft report → "REVIEW-0002 is a draft; submit it first: at-doc submit REVIEW-0002 --revision 1", exit 5, report unchanged. |
| 7 | ADRs in `docs/adr/`, written only through the doc Tool | met | `architecture/adr/` is gone; ADR-0001…0006 approved, revision 1; `git log -- docs/adr` holds only the import commit (T-0007); old links remain only in closed tickets and done Tasks, as [Moving the ADRs into docs/](../tickets/045-moving-the-adrs-into-docs.md) allows. |
| 8 | Brief and Transformation Plan approved in `docs/` | met | `at-doc list --filter 'type = brief or type = transformation-plan'` → BRIEF-0001 and PLAN-0001, both `approved` by `human:tsbo`; sections and refs as tickets 068 and 069 decide. |
| 9 | Nine fractional digits; old timestamps still read | met | Every written timestamp goes through `Timestamps.format` (Cli, Logging, DocumentStore, Lifecycle, Imports, TaskListContext, Transitions). `TimestampsTest` (5), `LifecycleCliTest$FixedWidthTimestamps`, `DocCliTest$TimestampsWrittenBefore`, `RecoveryCliTest#aLeaseWrittenBeforeFixedWidthTimestampsIsStillRead`. End to end: `created: 2026-11-20T12:03:22.636038900Z`, index `modified` and History lines alike. |
| 10 | Filter expressions, `--format fields:`/`print:`, both graphs, `at-review`, `at-template render` additions; old filter flags gone | partly | `FilterExpressionTest` (19), `GroupsCliTest#theOldFiltersAreGoneAndMistakesAreUsageErrors`, `DocCliTest#theOldFilterFlagsAreGone`, `CliTest` (11 format methods), `FieldSelectionTest`, `OutputFieldsCliTest`, `task.GraphCliTest` (12), `doc.GraphCliTest` (13), `ReviewCliTest` (31), `TemplateCliTest#aTemplateFromStdinRendersWithAndWithoutATask`, `#setOverridesAnyPathAfterTheTaskAndTheVars`. End to end: `--status`, `--group`, `--where` → "unknown flag", exit 2; graphs, styles, `at-review` flow and `render --template - --set …` work. But `at-spec list --type review-report` gives the generic enum message, not the refusal form of ticket 065 (finding 4). Findings 5–7. |
| 11 | `mvn verify` green; README's Tools table lists the `doc` Tool | met | `mvn verify` exit 0; `architecture/README.md` lines 68–70 list `at-doc`, `at-spec`, `at-review`, matching their `--help`. |

## Drift

| File | What it says | What the code or ticket says |
|------|--------------|------------------------------|
| `phase-2-specs-and-documents.md`, Deliverable 6 | "A render starts `at-doc` only when its template uses a `vars` key that only the Brief or the workspace config holds." | [Refinements to handing Document reads to at-doc](../tickets/039-at-doc-handover-refinements.md) items 1–2 and [Templates from stdin and overrides](../tickets/064-template-stdin-and-overrides.md) item 8: a render always fetches the Brief; lazy lookup is only `at-task`'s layered `vars`. Code: `LayeredVars.java`, `RenderTask.java`. |
| `phase-2-specs-and-documents.md`, Deliverable 10 | Filters and formats "in every command … that returns Tasks, Groups or Documents"; filter expressions "replace the filter flags" | [Filter Expressions](../tickets/049-filter-expressions.md) item 7: `show`, `next`, `ready` take no `--filter`; `--type`, `--ref-to`, `--ref-from`, `--rel`, `--covers`, `--grep`, `--fields` stay. [Output fields and Print Templates](../tickets/050-output-fields-and-print-templates.md) item 8: only list and show commands (`x-cli-objects`). |
| `phase-2-specs-and-documents.md`, Deliverables 2–5, Done when 3 | "`import` in each Executable"; lifecycle "in both Executables"; only `at-spec`'s `show`/`list`/`lint` named; no Review Report lint rules | [The review Executable](../tickets/053-the-review-executable.md) item 3: `at-review` has no `import` but its own `show`, `list`, `lint`; three Executables. Lint rules: exactly one `reviews` ref to a Task (053 item 6); one open Review Report per Task (054 item 4, 065 item 4). |
| `map.md`, lines 105, 113, 136 | `at-doc` refuses `review-report`; `at-review` has Agent Commands; ADRs written through `at-spec`; `at-spec` and `at-doc` refuse each other's writes | [Expressive Executables for humans](../tickets/054-expressive-executables-for-humans.md) amends all three; line 104 states the new rule. |
| `map.md`, lines 121, 124 | `at-doc` as a child `java` process; Brief looked up only when a template uses `vars` | [In-process calls between Tools](../tickets/040-in-process-calls-between-tools.md) item 8; 039 items 1–2. |
| `map.md`, line 142 | AND-ed `--where` filters | Filter Expressions replaces `--where` and `--status` with `--filter`. |
| `CONTEXT.md`, "Workspace" | "separate from the framework repository" | The repo root is the framework's own `creation` Workspace (`architecture/README.md` line 59, VISION "Self-hosting"); CONTEXT uses "Self-hosting Workspace" without an entry. |
| `architecture/README.md`, layout | `prompts/<role>/<name>.md`; `types/` without body skeletons | `prompts/work-on-task.md` is flat, partials in `prompts/_partials/`; `types/` holds `adr.body.md`, `spec.body.md`, `review-report.body.md`. |
| `architecture/README.md`, Tools table | No `roadmap` Tool | `phase-2b-roadmap.md` schedules `at-roadmap` for P2b. |
| `architecture/README.md`, layout | `plugins/core/` with launchers; `plugins/framework/` with Prompt Templates, Types, Agents, commands | Both hold only `.claude-plugin` (and `core` its `skills/`): the target state of [Adapted upstream skills](../tickets/062-adapted-upstream-skills.md). |
| `architecture/README.md` | Lists no `hello` Tool | `tools/hello` and `dist/bin/at-hello` exist (kept at the P0 review as the dispatcher's fixture). |
| `CONTEXT.md`, "Dialogue" | Asked with `consult` while the Task is `awaiting-human` | No `consult` command, no `awaiting-human` status yet ([Planned dialogues with the human](../tickets/057-planned-dialogues-with-the-human.md); P2b's "To add detail"). |
| `CONTEXT.md` | No entries "Snapshot", "effective schema" | Both used in `--help` (`at-task group delete`, `at-doc schema`). |
| Tickets 055, 056 (open) | — | No phase file assigns them; only the map mentions them. |
| Ticket 061 (open) | — | `phase-2b-roadmap.md` cites it only as a reason under "Not in P2b"; no phase says when it is resolved. |

## Findings

1. **`--format jsonl` with `--fields` naming a list of objects prints that list, not the Documents.** Source: Done when 2. `at-doc find --fields refs --format jsonl` prints `{"id":"ADR-01M7…","rel":"derives-from","name":"adr"}` and further refs, no summary; an empty field prints nothing. The grouped-response flattening in `common/adapter/cli/Renderer.java#lines` takes any object holding one list of objects for a section; `DocCliTest#jsonLinesGivesOneSummaryPerLine` uses no `--fields`. It breaks Set generators reading `at-doc find … --format jsonl` ([Document queries](../tickets/017-document-queries.md) items 7, 9), and sits in `common`. Proposed: **fix in P2**. Reason: silent wrong output on an Agent path, small fix.
   Decision:
2. **`submit`/`approve` do not fill a missing evidence hash before the lint check.** Source: Done when 3. A draft with a hand-added anchor without `hash`: `at-doc submit ANALYSIS-0001 --revision 1` → exit 5, "stale-evidence: src/x.c lines 1-2 has changed.. Nothing was written." `revise` fills it. [Extensible frontmatter and references](../tickets/016-extensible-frontmatter-and-references.md) item 4 (the Tool fills a missing hash on write) and [Document lifecycle details](../tickets/031-document-lifecycle-details.md) item 2 (every write folds hand edits in as `revise` does); "has changed" misleads for a hash that is only missing. No test. Proposed: **fix in P2**. Reason: contradicts two tickets and misleads Agents.
   Decision:
3. **`at-doc create` silently drops unknown body keys.** Source: Done when 3. `at-doc create --type spec --title Bx --body '{"bogus":1}'` → exit 0; a top-level `items` instead of `fields.items` is lost the same way. `at-task create --body '{"bogus":1}'` refuses: "A task has no [bogus].", exit 2. Proposed: **fix in P2**. Reason: an Agent loses content without an error, and the two Tools disagree.
   Decision:
4. **`at-spec list --type <type outside its subset>` gives the generic enum message.** Source: Done when 10. `at-spec list --type review-report` → "--type must be one of [spec, adr], not 'review-report'", exit 2. [Detailing the human Frontends](../tickets/065-detailing-the-human-frontends.md) item 1 wants the form of 054 item 3 on `list --type`, naming `at-review` and `at-doc`; `DocCliTest` (line ~1110) asserts only the exit code. Proposed: **fix in P2**. Reason: a decided rule, small.
   Decision:
5. **A Frontend given a Task Handle answers "No Document T-0001.", exit 3** (`at-spec show T-0001`, `at-spec lint T-0001`), not 065 item 2's "T-0003 is a task, which at-spec does not cover. at-task writes it.", which only `ScopeTest` reaches. Source: Done when 10. Proposed: **accept**. Reason: Tasks never enter the doc store, so "not found" is sound; create and import refuse as decided.
   Decision:
6. **`at-doc list --type task` returns an empty result, exit 0**, and `--help` lists `task`, `group`, `set`, `loop`, `run` among the `--type` values. Source: Done when 10. Proposed: **accept**. Reason: reading is store-wide; 054 item 3 refuses other Tools' types only for writes.
   Decision:
7. **Message defects**: a doubled period in rejection details ("has changed.. Nothing was written", "is required.. Nothing", "one open Review Report.. Nothing") and "is a adr", "is a analysis" (asserted that way in `ReviewCliTest#atReviewRefusesTheOtherTypesNamingTheirWriters`). Source: Done when 3, 10. Proposed: **fix in P2**, together with finding 4. Reason: Agents and humans read these; the fix is in one or two helpers.
   Decision:
8. **No test for an invalid `x-merge` in a Workspace Finding Kind.** Source: Done when 4. It works end to end ("x-merge of 'r' must be one of [first, max, same, union, min]", exit 1; `FindingKinds.java:81`). Proposed: **fix in P2**, together with findings 1–3. Reason: one test case.
   Decision:
9. **`import` is atomic in validation only**: `DocumentStore.createAll` writes file by file, so an I/O error midway leaves a partial import. Source: Done when 5. Proposed: **accept**. Reason: unlikely; no ticket asks for a rollback.
   Decision:
10. **No CLI test refuses `at-doc create --type run`.** Source: Done when 1. It works end to end and `ScopeTest` covers the rule. Proposed: **accept**. Reason: covered at the domain level.
    Decision:
11. **Phase file, Deliverable 6 states the superseded lazy-Brief rule for renders.** Source: Drift row 1. Proposed: **fix in P2**, in a docs Task before T-0029. Reason: the phase file is what the review and later readers check against.
    Decision:
12. **Phase file, Deliverable 10 claims filters and formats on every command and the removal of all filter flags.** Source: Drift row 2. Proposed: **fix in P2**, same docs Task. Reason: as 11.
    Decision:
13. **Phase file, Deliverables 2–5 and Done when 3 speak of two Executables and miss the Review Report lint rules.** Source: Drift row 3. Proposed: **fix in P2**, same docs Task. Reason: as 11.
    Decision:
14. **Map lines 105, 113, 121, 124, 136, 142 state decisions later amended.** Source: Drift rows 4–6. Proposed: **accept**. Reason: map lines are gists of the decision as taken; the "Amended by" notes live in the tickets (`architecture/CLAUDE.md`), and the newer decisions have lines of their own.
    Decision:
15. **`CONTEXT.md` defines a Workspace as separate from the framework repository.** Source: Drift row 7. Proposed: **fix in P2**, same docs Task: reword, add "Self-hosting Workspace". Reason: contradicts the repo as it is.
    Decision:
16. **`architecture/README.md` layout: `prompts/` and `types/` lines are stale.** Source: Drift row 8. Proposed: **fix in P2**, same docs Task. Reason: two lines.
    Decision:
17. **`architecture/README.md` Tools table has no `roadmap` Tool.** Source: Drift row 9. Proposed: **defer to P2b**. Reason: its contract ([The roadmap contract](../tickets/059-the-roadmap-contract.md)) is still open; detailing P2b adds the row.
    Decision:
18. **`architecture/README.md` describes the target content of `plugins/`.** Source: Drift row 10. Proposed: **defer to P2b**. Reason: P2b's scope builds it.
    Decision:
19. **`tools/hello` is not in `architecture/README.md`.** Source: Drift row 11. Proposed: **accept**. Reason: kept on purpose at the P0 review.
    Decision:
20. **`CONTEXT.md` "Dialogue" names `consult` and `awaiting-human`, which do not exist yet.** Source: Drift row 12. Proposed: **accept**. Reason: a decided term for a later phase (057; P2b's "To add detail").
    Decision:
21. **`CONTEXT.md` has no "Snapshot" and "effective schema".** Source: Drift row 13. Proposed: **defer to P2b**. Reason: gaps, not contradictions.
    Decision:
22. **Open tickets 055 (A Finding Executable) and 056 (Specialised Executables for Agents) belong to no phase.** Source: Drift row 14. Proposed: **fix in P2**, in T-0029: name each in a later phase file; the human picks the phase. Reason: an unassigned open decision gets lost.
    Decision:
23. **Open ticket 061 (Re-scoping P3 and P5 to the Roadmap) is never scheduled.** Source: Drift row 15. Proposed: **fix in P2**, in T-0029: put it in P2b's "To add detail" or in the P3 phase file. Reason: as 22.
    Decision:
