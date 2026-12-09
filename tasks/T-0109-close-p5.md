---
id: T-01M96HB29Q1YN5GFGRHFXPMH88
handle: T-0109
type: task
title: Close P5
status: done
revision: 16
created: 2026-12-06T20:39:46.747580159Z
updated: 2026-12-09T13:30:20.815106000Z
author: agent:meta
refs:
  - id: T-01M96HAYQMS2YNEMNNKERDQFRS
    rel: depends-on
    handle: T-0108
  - id: T-01M9AHQCA7ZBHQM7FTZJKNT831
    rel: depends-on
    handle: T-0111
  - id: TICKET-01M8EGSPYGYR7CQT38WEVJJ6WQ
    rel: input
    handle: TICKET-0070
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01M8EGSPYGQRKESWS4SEEJ6HS0
    rel: input
    handle: TICKET-0073
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01M96HBNKMK3Y6P5APHG0SE4K5
    rel: input
    handle: TICKET-0143
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M96HBNKMK3Y6P5APHG0SE4K5
    rel: detailed-by
    handle: TICKET-0143
    pins:
      preflight:
        revision: 3
group: p5
role: meta
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: method
    glob: roadmap/ticket/TICKET-{0070,0073}-*.md
  - name: detail
    glob: roadmap/ticket/TICKET-0143-*.md
  - name: phase
    glob: architecture/roadmap/phase-5-stages-and-dialogues.md
  - name: review
    glob: architecture/roadmap/reviews/phase-5-review.md
  - name: next-phase
    glob: architecture/roadmap/phase-6-the-new-tools.md
  - name: readme
    glob: architecture/README.md
  - name: context
    glob: CONTEXT.md
  - name: claude
    glob: '{CLAUDE.md,tools/CLAUDE.md}'
  - name: contract
    glob: tools/template/src/main/resources/openapi.yaml
outputs:
  - path: architecture/roadmap/phase-5-stages-and-dialogues.md
  - path: architecture/roadmap/reviews/phase-5-review.md
  - path: architecture/roadmap/phase-6-the-new-tools.md
  - path: roadmap/ticket/TICKET-0146-answered-blockers-in-the-task-prompts.md
  - path: architecture/README.md
  - path: CONTEXT.md
  - path: CLAUDE.md
  - path: tools/CLAUDE.md
  - path: tools/template/src/main/resources/openapi.yaml
  - path: architecture/VISION.md
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 11
  policy: v1
---
Close P5 as [Reviewing a phase](roadmap/ticket/TICKET-0070-reviewing-a-phase.md) decides (input `method`), after the human's Review Report on the P5 review Task decided each finding of `architecture/roadmap/reviews/phase-5-review.md` (input `review`):

1. Carry out each finding decided 'fix in P5' that needs no code, or ask the human by Blocker for a Task where it does; finding 1, a defect of `at-task update`, was fixed in T-0111 (REVIEW-0107). The docs fixes are folded in here:
   - finding 3: the `--task` description of the template contract (`tools/template/src/main/resources/openapi.yaml`) names the `awaiting-human` case (`dialogue/consult`, `consulted`); README's `template` row names the Quality-check pick, `--stage` and `dialogue/consult` for an `awaiting-human` Task; `tools/CLAUDE.md`'s `tools/template` line names the Quality check and `awaiting-human` beside the Preflight and Execute;
   - finding 4: `CONTEXT.md`'s Ready Task covers an `in-review` or `done` Task with a pending manual Quality check, as `next --help` says;
   - finding 7: `CLAUDE.md` lists the Agent Commands `consult`, `dialogue` and `resume`, and says that "Work on T-NNNN" renders `dialogue/consult` for an `awaiting-human` Task and that `waiting-for-human` also lists such Tasks;
   - finding 8: README's layout line reads `prompts/[<dir>/]<name>.md`.
   Check every changed help text against `--help`; since the template contract changes, run `mvn verify`.
2. The deferred findings get their tickets, all scheduled in P6 (decided by the human in the Preflight on 2026-12-09):
   - findings 2, 5 and 13: widen TICKET-0146 (read it with `at-roadmap ticket show TICKET-0146`; it is no input, since an input matching an open ticket would hold this Task) with `at-roadmap ticket update` so its Question covers both answers of the human that reach only the Prompt data, the answered Blockers (`task.blockers`) and the Dialogue's Decisions (`task.dialogue`), in the same templates (`work-on-task`, `preflight-task`, `dialogue/consult`); its "Expected in P9" becomes P6, since P6's prompt-runner is the first to run a consulting Run headless (TICKET-0143 item 6). Name it under "To add detail" in the P6 phase file (input `next-phase`);
   - finding 6: open a decision ticket (kind `grilling`, open and undecided) on `MAP-0001` asking whether a Loop and its Instance Tasks take their Group's defaults (the Preflight and Quality-check blocks; TICKET-0033 item 2 does not say), and name it under "To add detail" in the P6 phase file;
   - finding 16: open an errand ticket (kind `errand`, open) on `MAP-0001` that finds out how a `·` or `—` became U+FFFD in tickets and Tasks written from another clone (the terminal's or the launcher's encoding) and whether the damaged lines of TICKET-0142 item 4 and TICKET-0145 item 3 are repaired; the human does it on that machine. Name it under "To add detail" in the P6 phase file.
3. Rewrite each Decision line of the review file in the form of the P4 review, outcome and where it was settled, keeping the outcome the human accepted: e.g. `Decision: fix in P5, done in T-0111 (REVIEW-0107).` for finding 1, `Decision: fix in P5, done in T-0109.`, `Decision: defer to P6, through TICKET-NNNN; ticket opened in T-0109.` with a link to the ticket and the phase file, `Decision: accept.` Finding 17's line records that the human's `at-doc reindex` on 2026-12-08 left `at-doc lint` with 0 errors.
4. The phase file (input `phase`) gets its Status line: done and reviewed, with the date, the fixed findings, the findings deferred to P6 with their tickets, the accepted choices, and the Tasks and tickets added after the Detailing (TICKET-0144, TICKET-0145, and the fix Task T-0111).
5. `CLAUDE.md`'s State line and VISION's phase table say P5 is done.

## History

- 2026-12-06T20:39:46.700271891Z r1 agent:meta create content — created
- 2026-12-08T10:00:35.587000300Z r2 agent:reviewer update content {description, inputs, outputs} — updated
- 2026-12-08T10:03:41.172184500Z r3 agent:meta update content {description, inputs, outputs, depends-on} — updated
- 2026-12-09T07:35:46.308114800Z r4 agent:meta [draft → in-progress] start lifecycle — started
- 2026-12-09T07:42:13.515166000Z r5 agent:meta refine content {description, inputs, outputs} — refined
- 2026-12-09T07:42:27.970453700Z agent:meta log lifecycle — Preflight: TICKET-0143, the Detail ticket of P5, added as input detail; P9 input dropped, TICKET-0146 added as input blockers and as an output
- 2026-12-09T07:42:36.714920700Z agent:meta log lifecycle — Decision (human, 2026-12-09): findings 2, 5 and 13 widen TICKET-0146 to cover the Dialogue's Decisions beside answered Blockers, scheduled in P6 instead of P9
- 2026-12-09T07:42:44.945231700Z agent:meta log lifecycle — Decision (human, 2026-12-09): finding 6's 'in P5' means T-0109 opens the open decision ticket on a Loop and its Group's defaults now, scheduled in P6
- 2026-12-09T07:42:53.191307300Z agent:meta log lifecycle — Decision (human, 2026-12-09): T-0109 opens finding 16's errand ticket on U+FFFD from another clone, scheduled in P6
- 2026-12-09T07:43:01.405127300Z agent:meta log lifecycle — Decision (human, 2026-12-09): finding 1's line reads 'fix in P5, done in T-0111 (REVIEW-0107)'
- 2026-12-09T07:43:17.810907400Z r6 agent:meta [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Preflight added TICKET-0143 and TICKET-0146 as inputs and settled the deferred findings: TICKET-0146 widened to the Dialogue's Decisions and moved to P6, tickets for findings 6 and 16 opened in T-0109 and scheduled in P6.; waiting for approval
- 2026-12-09T07:49:47.273848700Z r7 human:tsbo [awaiting-approval → open] approve lifecycle — approved
- 2026-12-09T07:52:00.446672200Z r8 human:tsbo [open → draft] update content {description, inputs} — updated
- 2026-12-09T07:52:21.446549500Z r9 agent:meta [draft → in-progress] start lifecycle — started
- 2026-12-09T07:52:45.323434300Z r10 agent:meta refine content {description} — refined
- 2026-12-09T07:53:03.405393900Z agent:meta log lifecycle — Preflight 2: TICKET-0146 is no input (an input matching an open ticket held the Task), read via at-roadmap ticket show; restored the middle dot and em dash in finding 16's line, garbled by the human's update file
- 2026-12-09T07:53:18.153428700Z r11 agent:meta [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Second Preflight: TICKET-0146 named in the description instead of as an input, and the encoding damage in finding 16's line repaired.; waiting for approval
- 2026-12-09T07:56:39.612482500Z r12 human:tsbo [awaiting-approval → open] approve lifecycle — approved
- 2026-12-09T07:56:56.263473600Z r13 agent:meta [open → in-progress] start lifecycle — started
- 2026-12-09T07:58:13.917571200Z agent:meta log lifecycle — Docs fixes of findings 3, 4, 7, 8: template contract --task, README template row and layout line, tools/CLAUDE.md template line, CONTEXT.md Ready Task, CLAUDE.md State line, Agent Commands and awaiting-human; VISION P5 row
- 2026-12-09T08:10:38.579870200Z agent:meta log lifecycle — TICKET-0146 widened to the Dialogue's Decisions and moved to P6; TICKET-0147 (grilling, finding 6) and TICKET-0148 (errand, finding 16) opened; all three named in P6's To add detail; Decision lines rewritten; P5 Status line; mvn verify exit 0, at-roadmap lint clean, at-task lint 0 errors (the 5 old warnings)
- 2026-12-09T08:10:45.445605100Z r14 agent:meta [in-progress → in-review] finish lifecycle — finished: P5 closed: docs fixes of findings 3, 4, 7 and 8, TICKET-0146 widened and moved to P6 with the new TICKET-0147 and TICKET-0148, Decision lines and the P5 Status line written, P5 done in CLAUDE.md and VISION; beyond the outputs a reviewer should look at the new tickets TICKET-0147 and TICKET-0148 and the reworded Question of TICKET-0146.; waiting for review
- 2026-12-09T08:19:18.733703600Z r15 human:tsbo [in-review → done] review submit lifecycle — approved in REVIEW-0108
- 2026-12-09T13:30:20.815106000Z r16 human:tsbo migrate lifecycle — moved the Preflight Pin into the refs
