---
id: TICKET-01M9CX02P4E3P1V86QBE014YGF
handle: TICKET-0148
type: ticket
title: Replacement characters from another clone
status: open
revision: 1
created: 2026-12-09T07:58:56.225616200Z
updated: 2026-12-09T07:58:56.225616200Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
kind: errand
driver: human
---
# Replacement characters from another clone

## Question

In tickets and Tasks written from another clone, a middle dot (·) or an em dash (—) became U+FFFD, among them the resolved decision texts of [Stages and Dialogues in the one value](TICKET-0142-stages-and-dialogues-in-the-one-value.md) item 4 and [Detailing the Quality-check Stage](TICKET-0145-detailing-the-quality-check-stage.md) item 3 ([P5 review](../../architecture/roadmap/reviews/phase-5-review.md) finding 16). The Tools store both characters correctly on this machine. Find out on that machine how they were lost (the terminal's or the launcher's encoding, the JVM's default charset, a body passed inline), and whether and how the damaged lines are repaired, given that a resolved ticket is frozen. Done by the human on that machine; expected before P6 is detailed.

## History

- 2026-12-09T07:58:56.152439300Z r1 agent:meta ticket create content — created
