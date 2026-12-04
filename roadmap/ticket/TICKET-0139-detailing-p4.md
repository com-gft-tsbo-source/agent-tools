---
id: TICKET-01M906V39HH12SPYGEXTP69KQV
handle: TICKET-0139
type: ticket
title: Detailing P4
status: resolved
revision: 3
created: 2026-12-04T09:40:51.151265700Z
updated: 2026-12-04T09:40:56.868016100Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M906GFE3NZGBP5YR2H7QBKSP
    rel: details
    handle: TICKET-0138
  - id: TICKET-01M8RYNS45R8J9HE0V2YZCAA8K
    rel: details
    handle: TICKET-0119
  - id: TICKET-01M8XX5SS5AK7V3Q4X7XG958AT
    rel: details
    handle: TICKET-0133
  - id: TICKET-01M8XX5TRRK1G0XNH8A7847R5S
    rel: details
    handle: TICKET-0134
  - id: TICKET-01M902NHVQPGNPR7HS5NX0W1M2
    rel: details
    handle: TICKET-0137
  - id: TICKET-01M8EGSPYGVMVSNAJQ745XZ0J7
    rel: details
    handle: TICKET-0094
  - id: TICKET-01M8EGSPYF8PBAKM6BPHWPWM4Y
    rel: details
    handle: TICKET-0061
kind: detail
tasks:
  - T-0087
  - T-0088
  - T-0089
  - T-0090
  - T-0091
  - T-0092
  - T-0093
  - T-0094
  - T-0095
  - T-0096
  - T-0097
  - T-0098
  - T-0099
gist: 'Detailing P4: T-0087 to T-0099 in Group p4 (supersede of PLAN-0001 first, the
  ticket and review-finding fixes, render --ticket, then review, close and Detail
  P5); TICKET-0102 waited on by input glob; redirect stubs at the two linked old phase
  paths; T-0079 moves to p3 and Group p3b goes.'
resolved: 2026-12-04T09:40:56.854974600Z
---
# Detailing P4

## Question

How the Tasks of P4 (Tool fixes and ticket Prompts) are cut and ordered, and how the renumbering of TICKET-0138 is carried out in the phase files, the Groups and the Transformation Plan.

## Resolution

Grilled with the human on 2026-12-04 in T-0079 (Detail P3b, its History holds the rounds). Pins down the implementation of [Tools first: renumbering the phases after P3](TICKET-0138-tools-first-renumbering-the-phases-after.md) and of the tickets it names, without amending them.

1. **The Tasks of Group `p4` (G-0005), in this order**, each depending on the one before: T-0087 supersede of the Transformation Plan; T-0088 skipping hand-edited tickets when releasing expired Leases (TICKET-0119, P2b review finding 7); T-0089 `at-task lint` counts and the reason of a glob wait (P2b finding 9, P3 finding 18); T-0090 `--input` and `--remove-input` (TICKET-0133); T-0091 the Pin's Detail tickets and the Task's own Runs (TICKET-0134, 0137); T-0092 `--reopen-to` (P3 finding 6); T-0093 citations (TICKET-0138 item 6, P3 finding 23); T-0094 the Backlog lint (TICKET-0094); T-0095 sources after create (TICKET-0102); T-0096 `render --ticket` (TICKET-0061 item 7, the Tool side); T-0097 P4 review; T-0098 Close P4; T-0099 Detail P5. Roles: meta for T-0087, T-0098 and T-0099, reviewer for T-0097, coder for the rest; all `review: human`, the no-code Tasks labelled `no-code`. Branches `p4/<short-name>`.
2. **The supersede**: `supersede` is a human command, so T-0087 asks for it by Blocker, then revises the draft's Groups to `p2`, `p2b`, `p3`, `p4` … `p13` and submits it.
3. **TICKET-0102** stays open; T-0095 names it by input glob and so waits on it by itself; the human decides it on the ticket when `next` lists it in `waiting-for-human`, or earlier, and T-0095's Preflight then picks the decision up.
4. **Phase files**: the old P3b file is split into `phase-4-tool-fixes-and-ticket-prompts.md`, `phase-5-stages-and-dialogues.md`, `phase-6-the-new-tools.md` and `phase-9-prompts-and-running-agents.md`; the old P5 and P7 files into `phase-7-orchestration-tools.md` and `phase-11-orchestration-and-planning.md`, `phase-8-analysis-at-scale-tools.md` and `phase-12-analysis-at-scale.md`; the old P4 and P6 files become `phase-10-coding-and-review.md` and `phase-13-api-and-mcp.md`. Each says "Formerly …". `phase-3-analysis-and-authoring.md` and `phase-7-analysis-at-scale.md`, which resolved tickets link to, stay as one-line redirects. The P2b review's finding 12 goes to P9.
5. **The Groups**: a Group key cannot change, so the new Tasks go into the new Group `p4`. After the human's review of T-0079, the human moves it into Group `p3`, whose last Task it is (TICKET-0122 item 10), with `at-task update T-0079 --group p3`, and deletes the empty Group `p3b`.

## History

- 2026-12-04T09:40:51.085829600Z r1 agent:meta ticket create content — created
- 2026-12-04T09:40:56.025928600Z r2 agent:meta [open → claimed] claim lifecycle — claimed
- 2026-12-04T09:40:56.862167100Z r3 agent:meta [claimed → resolved] ticket resolve content — resolved
