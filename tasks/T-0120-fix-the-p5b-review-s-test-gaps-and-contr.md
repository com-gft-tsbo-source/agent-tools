---
id: T-01M9FGJ4XYH8N5WBRS8NNQBNKN
handle: T-0120
type: task
title: Fix the P5b review's test gaps and contract texts
status: done
revision: 8
created: 2026-12-10T08:19:20.143302000Z
updated: 2026-12-10T09:10:34.053955600Z
author: agent:meta
refs:
  - id: T-01M9D45QFAV1M0FHKZFE62NH61
    rel: depends-on
    handle: T-0118
  - id: TICKET-01M9D471K4Q61CT1AFZA9CX5TH
    rel: input
    handle: TICKET-0151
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
  - id: TICKET-01M9D419A2X2DXR1RZ3E3ECY9J
    rel: input
    handle: TICKET-0150
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M9D5ESK7P7CB4G7RJFS6STWT
    rel: input
    handle: TICKET-0152
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M9D9808ZCFKPS68WB822EKAH
    rel: input
    handle: TICKET-0153
    via:
      - glob
    pins:
      preflight:
        revision: 3
group: p5b
role: coder
template: work-on-task
review: human
inputs:
  - name: review
    glob: architecture/roadmap/reviews/phase-5b-review.md
  - name: phase
    glob: architecture/roadmap/phase-5b-reference-native-preflight-pins.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0151-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-{0149,0150,0152,0153}-*.md
outputs:
  - path: tools/task/src/test/java/com/gft/tsbo/agenttools/task/PreflightPinCliTest.java
  - path: tools/task/src/test/java/com/gft/tsbo/agenttools/task/PinsInRefsCliTest.java
  - path: tools/migrate/src/test/java/com/gft/tsbo/agenttools/migrate/PreflightPinsCliTest.java
  - path: types/task.schema.json
  - path: tools/doc/src/main/resources/openapi.yaml
  - path: tools/migrate/src/main/java/com/gft/tsbo/agenttools/migrate/domain/FileText.java
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v1
---
Fix findings 4, 5 and 6 of the P5b review (input `review`), decided by the human on 2026-12-09 in REVIEW-0115 as 'fix in P5b', in one Task. The behaviour is right today: this Task adds tests and corrects texts, it changes no behaviour. A test that fails against today's code is a defect: stop and ask the human by Blocker.

1. **Tests** (finding 5), each in the existing class named:
   - `PreflightPinCliTest$Writing#updateAndRefineRefuseThePin`: assert again that `refine` refuses `preflight-pin` (exit 2), beside its assertion for `preflight-validation`.
   - `PinsInRefsCliTest$ToolOwnedRels`: `create` refuses `refs` and `preflight-validation` in its body (exit 2, "A task has no [refs]").
   - `PinsInRefsCliTest$ToolOwnedRels`: an `input` ref removed by hand from a Task after its Preflight gives a `lint` error naming the ref, and `next` and `start` refuse the Task with exit 5.
   - `PreflightPinCliTest$InRefs`: an awaited ticket that vanishes after the Preflight makes the Task stale (`vanished`), as a vanished Detail ticket does today.
   - `migrate/PreflightPinsCliTest$Agreement`: add three Tasks to the legacy fixture of `#theOldAndTheNewCheckAgreeOnALegacyFixtureAndSoDoTheTransitions`:
     - a pinned target (e.g. its input ticket) changed under the Task's own Run (`--run` of its `start`), as in `PreflightPinCliTest$OwnRuns`: valid before and after with equal report lines, and `start` after `--apply` exits 0. (The Task's own precondition change is covered already by `#aTaskStaleByItsOwnChangeStaysStaleThoughTheMigrationRaisesItsRevision`.)
     - a vanished glob match and a vanished target (a pinned ref whose Document is deleted before the migration): each is a conservative case (`X does not resolve`), so the report lines differ (`stale: vanished match X` or `stale: vanished X` before, `stale: no Pin` after). Assert that both verdicts are stale, the report lists the conservative case, no Preflight Validation Record is written, and `start` after `--apply` exits 4 and sends the Task to `draft`, as the old verdict implies.
2. **Texts** (finding 4):
   - `types/task.schema.json`, the description of `preflight-pin`: a legacy field that only `at-migrate` reads; `lint` reports a Task that keeps it as an error, and `next` and `start` refuse it (exit 5), as TICKET-0150 decides. Drop the sentences that read as today's behaviour.
   - `tools/doc/src/main/resources/openapi.yaml`, the `--ref` option: name that the tool-owned rels of a Task (`input`, `detailed-by`) are refused.
3. **U+FFFD in the source** (finding 6): `FileText.java` writes the replacement character as the escape `\uFFFD`, not as the raw character; `FileTextTest` stays green.

The Tasks' README rows, `CONTEXT.md` and the phase file are the closing T-0119's (findings 1 to 3 and 12), not this Task's. Work test-first where a test is added. Run `mvn verify`.

## History

- 2026-12-10T08:19:20.102706000Z r1 agent:meta create content — created
- 2026-12-10T08:26:45.238309200Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-10T08:30:27.823125300Z r3 agent:coder refine content {description} — refined
- 2026-12-10T08:30:31.188085000Z agent:coder log lifecycle — Preflight: the vanished glob match and vanished target in the $Agreement fixture are conservative cases; assert stale on both sides, conservative, no Validation Record, start exit 4 (human)
- 2026-12-10T08:30:34.792326200Z agent:coder log lifecycle — Preflight: the own-Run change in the $Agreement fixture is a pinned target changed under the Task's own Run: valid on both sides, equal report lines, start exit 0 (human)
- 2026-12-10T08:30:44.390541000Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Preflight: the $Agreement fixture's vanished cases are conservative and its own-Run change is a target changed under the Task's Run; description refined accordingly, rest checked against the code; waiting for approval
- 2026-12-10T08:31:16.163026600Z r5 human:tsbo [awaiting-approval → open] approve lifecycle — approved
- 2026-12-10T08:31:27.373673200Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-10T08:39:08.901260500Z agent:coder log lifecycle — Texts of finding 4 and the U+FFFD escape of finding 6 done; the four at-task tests of finding 5 added and green (the hand-removed input ref uses a glob input: with an id input next hands the Task out, only start refuses)
- 2026-12-10T08:50:25.210955500Z agent:coder log lifecycle — migrate $Agreement: own-Run change (valid, start 0), vanished glob match and vanished Detail ticket (conservative, stale before and after, no Validation Record, start 4); mvn verify green
- 2026-12-10T08:50:29.787245900Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: Findings 4 to 6 of the P5b review fixed: four at-task tests and three Tasks in the migrate $Agreement fixture added (all green against today's code), the schema's preflight-pin text and at-doc's --ref text corrected, FileText writes \uFFFD; for review: with an id input instead of a glob, next hands out a Task whose input ref was removed by hand (only start refuses), since the stale check does not miss an id input's ref; waiting for review
- 2026-12-10T09:10:34.053955600Z r8 human:tsbo [in-review → done] review submit lifecycle — approved in REVIEW-0116
