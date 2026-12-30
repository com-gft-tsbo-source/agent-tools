---
id: TICKET-01MB46R1CSCJVAQSMBC2B4ZFAR
handle: TICKET-0198
type: ticket
title: Detailing P7
status: resolved
revision: 4
created: 2026-12-30T19:27:32.253840323Z
updated: 2026-12-30T19:29:28.329589756Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01MB46QXSGKM3SG4DRXRH6327M
    rel: details
    handle: TICKET-0197
  - id: TICKET-01M9TCHSJTNNFV7PTFMX3RV9XQ
    rel: details
    handle: TICKET-0157
  - id: TICKET-01M9TDSE2GY4W4H4HTEA4PHNHF
    rel: details
    handle: TICKET-0158
  - id: TICKET-01MAKSQVGSTN5QVAZKFEW2NC8P
    rel: details
    handle: TICKET-0161
  - id: TICKET-01MAKSQWN80NKN03170Z6MB2ZY
    rel: details
    handle: TICKET-0162
  - id: TICKET-01MB0FH93TA6ECR3C9RH7B41X9
    rel: details
    handle: TICKET-0176
  - id: TICKET-01MB0P7KQW8H9EVDHG0W5J0DY7
    rel: details
    handle: TICKET-0181
  - id: TICKET-01MB33W8RHV7GGT5XGQSA0CR9H
    rel: details
    handle: TICKET-0196
kind: detail
tasks:
  - T-0156
  - T-0157
  - T-0158
  - T-0159
  - T-0160
  - T-0161
  - T-0162
  - T-0163
  - T-0164
  - T-0165
  - T-0166
  - T-0167
  - T-0168
  - T-0136
gist: 'Detailing P7: T-0156 to T-0168 in Group p7, one chain (review reports, launchers,
  inputs at start, Set and Loop commands, claim of a review, review Run, loop, limits
  and Group, Stop Summary, ready, Parallel Mode, review, close); T-0156 is the first
  Task without the human.'
resolved: 2026-12-30T19:29:28.324126407Z
session: grilling
---
# Detailing P7

## Question

How the Tasks of P7 (Orchestration Tools) are cut and ordered, what each reads, and how the points below the decisions are pinned down.

## Resolution

Grilled with the human on 2026-12-30 in T-0136 (Detail P7, its Clarifications C1 to C28 hold the questions). Pins down the implementation of [The loop of at-prompt-runner](TICKET-0197-the-loop-of-at-prompt-runner.md) and of the open tickets the phase file gave to P7, each decided in the session, without amending them.

1. **The Tasks of Group `p7` (G-0010), in this order**: T-0156 The human's report after an Agent's approval; T-0157 The launchers; T-0158 Inputs recorded at start; T-0159 Commands of Sets and Loops in the History; T-0160 The claim of a review in at-task; T-0161 The review Run; T-0162 The loop of at-prompt-runner; T-0163 Limits and one Group in the loop; T-0164 The Stop Summary; T-0165 Approvals and reviews in at-task ready; T-0166 Parallel Mode in the loop; T-0167 P7 review; T-0168 Close P7. [agent]
2. **First use without the human**: T-0156 is worked with "Complete T-0156" before a Group keyword is used, being small, self-contained and easy to check; the human then reads its Clarifications and its Review Report. The human's check of the launchers on Windows takes place at the P7 review, so T-0157 does not stop for it. [agent]
3. **Dependencies and roles**: one chain, each Task depending on the one before, T-0156 on T-0136. Roles: coder for T-0156 to T-0166, reviewer for T-0167, meta for T-0168; all `review: human`, which the Interaction Mode overrides; T-0167 and T-0168 labelled `no-code`, with the task types `group-review` and `group-close`. [agent]
4. **Working rules of the Group**: those of `p6b` without its ban on the new modes; `at-prompt-runner` starts no real Agent, tests use the `stub` adapter, and the loop never runs on this repository's own Workspace in P7. [agent]
5. **`LauncherArgumentsTest`** passes its text through a UTF-8 script file ([LauncherArgumentsTest under a non-UTF-8 locale](TICKET-0162-launcherargumentstest-under-a-non-utf-8.md)); the launcher stays as it is there. [agent]
6. **Inputs**: every Task names the phase file, this ticket and the tickets it builds or builds on, by glob, as `t<number>`. [agent]
7. **The Map and other files**: the fog on the Orchestrator and on Parallel Mode leaves the Map; "Impact orchestration" and P8b no longer wait for [Do research and errand tickets become Tasks?](TICKET-0175-do-research-and-errand-tickets-become-ta.md); P9 notes that the loop stops at a Group to create until its Prompt exists; `CONTEXT.md` gets the review Run and a sharper Parallel Mode, VISION its P7 row. [agent]
8. **Done when**: the fifteen items of the phase file. [agent]

## History

- 2026-12-30T19:27:32.192887499Z r1 agent:meta ticket create content — created
- 2026-12-30T19:27:33.375072711Z r2 agent:meta [open → claimed] claim lifecycle — claimed
- 2026-12-30T19:29:27.188907783Z r3 agent:meta ticket update content {tasks} — updated
- 2026-12-30T19:29:28.324557242Z r4 agent:meta [claimed → resolved] ticket resolve content — resolved
