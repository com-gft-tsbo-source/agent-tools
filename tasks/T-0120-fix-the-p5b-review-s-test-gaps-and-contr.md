---
id: T-01M9FGJ4XYH8N5WBRS8NNQBNKN
handle: T-0120
type: task
title: Fix the P5b review's test gaps and contract texts
status: draft
revision: 1
created: 2026-12-10T08:19:20.143302000Z
updated: 2026-12-10T08:19:20.143302000Z
author: agent:meta
refs:
  - id: T-01M9D45QFAV1M0FHKZFE62NH61
    rel: depends-on
    handle: T-0118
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
---
Fix findings 4, 5 and 6 of the P5b review (input `review`), decided by the human on 2026-12-09 in REVIEW-0115 as 'fix in P5b', in one Task. The behaviour is right today: this Task adds tests and corrects texts, it changes no behaviour. A test that fails against today's code is a defect: stop and ask the human by Blocker.

1. **Tests** (finding 5), each in the existing class named:
   - `PreflightPinCliTest$Writing#updateAndRefineRefuseThePin`: assert again that `refine` refuses `preflight-pin` (exit 2), beside its assertion for `preflight-validation`.
   - `PinsInRefsCliTest$ToolOwnedRels`: `create` refuses `refs` and `preflight-validation` in its body (exit 2, "A task has no [refs]").
   - `PinsInRefsCliTest$ToolOwnedRels`: an `input` ref removed by hand from a Task after its Preflight gives a `lint` error naming the ref, and `next` and `start` refuse the Task with exit 5.
   - `PreflightPinCliTest$InRefs`: an awaited ticket that vanishes after the Preflight makes the Task stale (`vanished`), as a vanished Detail ticket does today.
   - `migrate/PreflightPinsCliTest$Agreement`: add a vanished glob match, a change by the Task's own Run and a vanished target to the legacy fixture, each with old and new verdicts equal in the report and the exit of `start` after `--apply`.
2. **Texts** (finding 4):
   - `types/task.schema.json`, the description of `preflight-pin`: a legacy field that only `at-migrate` reads; `lint` reports a Task that keeps it as an error, and `next` and `start` refuse it (exit 5), as TICKET-0150 decides. Drop the sentences that read as today's behaviour.
   - `tools/doc/src/main/resources/openapi.yaml`, the `--ref` option: name that the tool-owned rels of a Task (`input`, `detailed-by`) are refused.
3. **U+FFFD in the source** (finding 6): `FileText.java` writes the replacement character as the escape `\uFFFD`, not as the raw character; `FileTextTest` stays green.

The Tasks' README rows, `CONTEXT.md` and the phase file are the closing T-0119's (findings 1 to 3 and 12), not this Task's. Work test-first where a test is added. Run `mvn verify`.

## History

- 2026-12-10T08:19:20.102706000Z r1 agent:meta create content — created
