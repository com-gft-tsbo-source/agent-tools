---
id: T-01M96HAVVPKEJ6BD0WYCNH301W
handle: T-0107
type: task
title: Guard plain angle brackets in JSON output
status: draft
revision: 1
created: 2026-12-06T20:39:40.154885056Z
updated: 2026-12-06T20:39:40.154885056Z
author: agent:meta
refs:
  - id: T-01M96HASCEGN9S7Z4WCW8V7HPB
    rel: depends-on
    handle: T-0106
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
---
Deliverable 8 of the phase file (input `phase`), as [Angle brackets escaped as HTML entities in JSON output](roadmap/ticket/TICKET-0140-angle-brackets-escaped-as-html-entities.md) (input `ticket`) decides: nothing to fix, a regression test guards it. `GsonJsonCodecTest` gets a test that writes a string with `<`, `>` and `&` through `GsonJsonCodec`, compact and pretty, and finds it unchanged, neither as `\u003c` nor as `&lt;`. No change to main code; if the test fails, raise a Blocker.

## History

- 2026-12-06T20:39:40.116710287Z r1 agent:meta create content — created
