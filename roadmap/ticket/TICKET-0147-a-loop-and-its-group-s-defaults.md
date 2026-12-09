---
id: TICKET-01M9CX01CJY17FYG0VX54VHBFC
handle: TICKET-0147
type: ticket
title: A Loop and its Group's defaults
status: open
revision: 1
created: 2026-12-09T07:58:54.891923700Z
updated: 2026-12-09T07:58:54.891923700Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
kind: grilling
---
# A Loop and its Group's defaults

## Question

A Group's defaults set the Preflight, Quality-check and consult blocks of the Tasks created in it ([Preflight and Quality check](TICKET-0033-preflight-and-quality-check.md) item 2), but they reach neither a Loop nor its Instance Tasks: Planning applies defaults to type task only, and Loop expansion copies only the Loop's own blocks. A Group with preflight.always: true and a quality-check default gives a Loop's Instance Task always: false and no Quality check; so it has been for the Preflight since P3 ([P5 review](../../architecture/roadmap/reviews/phase-5-review.md) finding 6). Does a Loop take its Group's defaults, and do its Instance Tasks then inherit them, with the Loop's own block merged over them field by field? Or does a Loop stay outside them, and the docs say so? Expected in P6, the next phase to touch at-task.

## History

- 2026-12-09T07:58:54.822092600Z r1 agent:meta ticket create content — created
