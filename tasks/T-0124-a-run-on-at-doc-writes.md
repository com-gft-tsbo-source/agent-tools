---
id: T-01M9TAM7PKZAP5463WR28S414X
handle: T-0124
type: task
title: A Run on at-doc writes
status: done
revision: 8
created: 2026-12-14T13:07:15.824306600Z
updated: 2026-12-24T10:28:41.378483002Z
author: agent:meta
refs:
  - id: T-01M9TAM1FXDZ9QB0WPPNYVN2X5
    rel: depends-on
    handle: T-0123
  - id: TICKET-01M9TAEXCDT3X9KXX0P9BZHCDQ
    rel: input
    handle: TICKET-0156
    via:
      - glob
    pins:
      preflight:
        revision: 4
  - id: TICKET-01M90K8ZRRQ2W5H2KCAWPWX59Q
    rel: input
    handle: TICKET-0141
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M902NHVQPGNPR7HS5NX0W1M2
    rel: input
    handle: TICKET-0137
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M9D0F32B1B71VQCPPBYDTHF9
    rel: input
    handle: TICKET-0149
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MAKQYMBFARZTQG5Y63M3FSK5
    rel: input
    handle: TICKET-0160
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M9TAEXCDT3X9KXX0P9BZHCDQ
    rel: detailed-by
    handle: TICKET-0156
    pins:
      preflight:
        revision: 4
group: p6
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-6-the-new-tools.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0156-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0141-*.md
  - name: own-writes
    glob: roadmap/ticket/TICKET-0137-*.md
  - name: pins
    glob: roadmap/ticket/TICKET-0149-*.md
  - name: history
    glob: roadmap/ticket/TICKET-0160-*.md
outputs:
  - path: tools/doc/src/main/resources/openapi.yaml
  - path: tools/task/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v1
---
Deliverable 4 of the phase file (input `phase`): a Task's own Run changing an input Document no longer makes its Preflight Pin stale, as [A Run on at-doc writes](roadmap/ticket/TICKET-0141-a-run-on-at-doc-writes.md) (input `decision`) decides, by the rules of [A Task's own writes and its Preflight Pin](roadmap/ticket/TICKET-0137-a-task-s-own-writes-and-its-preflight-pi.md) (input `own-writes`) on the Pin in refs of [Reference-native Preflight Pins](roadmap/ticket/TICKET-0149-reference-native-preflight-pins.md) (input `pins`), with the History of at-doc's Documents that [A History for at-doc's Documents](roadmap/ticket/TICKET-0160-a-history-for-at-doc-s-documents.md) (input `history`) adds and its policy `v2`.

Builds on `common`'s `History` and `DocumentStore`, `at-doc`'s use cases (`Drafts`, `Lifecycle`, `Items`, `Imports`, `Writes`, `Reviews`) and `at-task`'s `PreflightPins` with the port `Documents`.

- **at-doc's History** (TICKET-0160 items 1 to 3): every write of `at-doc`'s store, `at-spec`'s and `at-review`'s included, appends one History line to a `## History` section, the last of the body (after a generated `## Sources`); the class `content` when the write raises `content-revision`, else `lifecycle`; operations in a `domain.Operations` of `at-doc`. No backfill of existing Documents.
- **`--run`**: only `at-doc`'s own write operations (its Agent Commands) take `--run <RUN>`, unchecked, recorded in their History line, as `at-roadmap`'s writes do; `at-spec` and `at-review` keep their human commands and write their lines without a run; `at-task`'s in-process calls into `at-doc` (approving Findings in `finish`) pass none.
- **The Pin, policy `v2`** (TICKET-0160 items 4 and 5): a Preflight writes `policy: v2`. Under `v2` an input Document is changed when a revision after its Pin has no History line, or a `content` line since the Pin was written by none of the Task's own Runs (an unmarked line counts); a ticket as today. A `v1` record keeps the `v1` rules (content revision for Documents) until the next Preflight.
- **Advancing**: the Execute `finish` and the end of a Quality-check Run move the Pin of an input Document whose changes since the Pin all come from the Task's own Runs to its current revision, as they do for tickets (TICKET-0137 item 2), under `v2` only.
- **Out of scope**: a new glob match the Task's own Run creates still makes the Pin stale.
- **Tests**, test-first through CliHarness in a scratch Workspace: `at-doc`'s History lines and their classes per operation, `--run` on them and its absence on `at-spec`; for `at-task` a change only by the Task's own Run (Pin stays valid and is advanced by `finish`), a mixed change (stale), a change without `--run` (stale), a revision without a History line (stale), and a `v1` record still checked by content revision.
- Update `tools/CLAUDE.md` and `CONTEXT.md` (Preflight Pin, Preflight Validation Record) where they describe the History and the policy.

## History

- 2026-12-14T13:07:15.721227300Z r1 agent:meta create content — created
- 2026-12-24T09:46:44.645284673Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-24T10:01:42.479118730Z r3 agent:coder refine content {description, outputs, inputs} — refined
- 2026-12-24T10:01:52.790850807Z agent:coder log lifecycle — Preflight finding: at-doc writes no History section today, so --run had no line to go into; settled with the human in decision ticket TICKET-0160 (amends TICKET-0141, TICKET-0149 item 10), added as input history
- 2026-12-24T10:01:55.476444122Z agent:coder log lifecycle — Decision [Task]: the Execute finish and the end of a Quality-check Run advance an input Document's Pin when all its changes since come from the Task's own Runs (TICKET-0137 item 2)
- 2026-12-24T10:01:58.118477329Z agent:coder log lifecycle — Decision [Task]: a new glob match created by the Task's own Run still makes the Pin stale; out of scope, parked
- 2026-12-24T10:02:00.826835651Z agent:coder log lifecycle — Decision [Task]: only at-doc's own write operations take --run, unchecked; at-spec and at-review write lines without a run; at-task's in-process at-doc calls pass none
- 2026-12-24T10:02:03.498728568Z agent:coder log lifecycle — Decision [Task]: outputs add tools/task/src/main/resources/openapi.yaml (policy v2); tests cover own-Run change, mixed change, change without --run, revision without a line, a v1 record
- 2026-12-24T10:02:06.163003603Z agent:coder log lifecycle — Decision [decision, TICKET-0160]: History for at-doc's Documents, class follows content-revision, last section without backfill, revision without a line counts, policy v2 with v1 records kept
- 2026-12-24T10:02:08.856787429Z agent:coder log lifecycle — Parked: LauncherArgumentsTest fails when mvn verify runs under LC_ALL=C (passes under LC_ALL=C.UTF-8)
- 2026-12-24T10:02:13.099790947Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Preflight found that at-doc writes no History, settled with the human in TICKET-0160 (History for Documents, policy v2), and refined the description, the input history and the output of at-task's contract.; waiting for approval
- 2026-12-24T10:03:04.730300453Z r5 human:brunko [awaiting-approval → open] approve lifecycle — approved
- 2026-12-24T10:03:15.984366303Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-24T10:13:32.634370924Z agent:coder log lifecycle — at-doc: every write appends a History line through DocumentStore.update(…, HistoryLine) (class from the store's content check) or Writes.created for new Documents; --run on the ten at-doc writes; Sources before History; supersede starts the successor's History anew; HistoryCliTest added, doc tests adjusted
- 2026-12-24T10:24:49.244700903Z agent:coder log lifecycle — at-task: PreflightPins writes policy v2 and reads an input Document's History under it (revision without its own line counts; fast path on content-revision), advances Document Pins at finish under v2, keeps v1 rules for v1 records; task.schema.json allows v2; OwnDocumentRuns tests; task openapi, CONTEXT.md and tools/CLAUDE.md updated; mvn verify green under LC_ALL=C.UTF-8
- 2026-12-24T10:24:53.403102334Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: at-doc writes a History line on every write with --run on its own writes and at-task's Pin reads Documents by History under policy v2; beyond the outputs, review DocumentStore.update(..., HistoryLine) in common (the class from the store's content check, so a transition over a hand edit is content), the successor's fresh History in supersede, Sources placed before History, and that the repo's own docs/ gain History sections on their next write; parked: LauncherArgumentsTest under LC_ALL=C, new glob matches from the Task's own Run.; waiting for review
- 2026-12-24T10:28:41.377850641Z r8 human:brunko [in-review → done] review submit lifecycle — approved in REVIEW-0122
