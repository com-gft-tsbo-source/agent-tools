---
id: T-01M96HAVVPKEJ6BD0WYCNH301W
handle: T-0107
type: task
title: Guard plain angle brackets in JSON output
status: done
revision: 7
created: 2026-12-06T20:39:40.154885056Z
updated: 2026-12-09T13:30:20.767418200Z
author: agent:meta
refs:
  - id: T-01M96HASCEGN9S7Z4WCW8V7HPB
    rel: depends-on
    handle: T-0106
  - id: TICKET-01M96HBNKMK3Y6P5APHG0SE4K5
    rel: input
    handle: TICKET-0143
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M96H7PXKPS768QN82KAMNM8J
    rel: input
    handle: TICKET-0142
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M907P58DDFX8K9P7WMDC19VT
    rel: input
    handle: TICKET-0140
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
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-5-stages-and-dialogues.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0143-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0142-*.md
  - name: ticket
    glob: roadmap/ticket/TICKET-0140-*.md
outputs:
  - path: tools/common/src/test/java/com/gft/tsbo/agenttools/common/adapter/json/GsonJsonCodecTest.java
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 3
  policy: v1
---
Deliverable 8 of the phase file (input `phase`), as [Angle brackets escaped as HTML entities in JSON output](roadmap/ticket/TICKET-0140-angle-brackets-escaped-as-html-entities.md) (input `ticket`) decides: nothing to fix, a regression test guards it. `GsonJsonCodecTest` gets a test that writes a string with `<`, `>` and `&` through `GsonJsonCodec`, compact and pretty, and finds it unchanged, neither as `\u003c` nor as `&lt;`. No change to main code; if the test fails, raise a Blocker.

## History

- 2026-12-06T20:39:40.116710287Z r1 agent:meta create content — created
- 2026-12-08T09:16:11.202141600Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-08T09:16:13.238608200Z agent:coder log lifecycle — Preflight: nothing found; checked the description against TICKET-0140, TICKET-0143 (item 7 names only TICKET-0140 for T-0107, already an input), phase 5 deliverable 8, GsonJsonCodec (setHtmlSafe(false)) and GsonJsonCodecTest; no open ticket bears on it
- 2026-12-08T09:16:18.052150900Z r3 agent:coder [in-progress → open] finish lifecycle — finished the Preflight: Preflight found nothing to settle: the Task is complete as described.
- 2026-12-08T09:16:29.023294300Z r4 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-08T09:16:50.267884200Z agent:coder log lifecycle — Added GsonJsonCodecTest.writesAngleBracketsAndAmpersandsPlainly: '<', '>' and '&' written unchanged, compact and pretty
- 2026-12-08T09:22:15.941469300Z r5 agent:coder [in-progress → in-review] finish lifecycle — finished: GsonJsonCodecTest guards TICKET-0140: '<', '>' and '&' come out of GsonJsonCodec unchanged, compact and pretty; the test passed on first run, so no main code changed and mvn verify is green; nothing beyond the output to review.; waiting for review
- 2026-12-08T09:24:24.650513500Z r6 human:tsbo [in-review → done] review submit lifecycle — approved in REVIEW-0105
- 2026-12-09T13:30:20.767418200Z r7 human:tsbo migrate lifecycle — moved the Preflight Pin into the refs
