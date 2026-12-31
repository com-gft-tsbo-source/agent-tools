---
id: TICKET-01MB6B2GFDAVHEREDW6PJ3STCX
handle: TICKET-0214
type: ticket
title: Detailing P8
status: resolved
revision: 4
created: 2026-12-31T15:21:38.545210907Z
updated: 2026-12-31T15:23:22.036037405Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01MB6B0E0SBSA9S3X6GXPQJHK7
    rel: details
    handle: TICKET-0210
  - id: TICKET-01MB6B0HCDCPWZCXXSXK4Q7X8T
    rel: details
    handle: TICKET-0211
  - id: TICKET-01MB6B0MPJQJWAXDDT96M5C2G4
    rel: details
    handle: TICKET-0212
  - id: TICKET-01MB6B0R4N074CNXCX3BP6J6N0
    rel: details
    handle: TICKET-0213
  - id: TICKET-01M8EGSPYCZ1QRHAWD0MGK22GX
    rel: details
    handle: TICKET-0055
  - id: TICKET-01M9TE992CVQ2N3D3VGFKPKZET
    rel: details
    handle: TICKET-0159
  - id: TICKET-01MB66JMK5897CKFS1KSHFK83Q
    rel: details
    handle: TICKET-0208
kind: detail
tasks:
  - T-0172
  - T-0173
  - T-0174
  - T-0175
  - T-0176
  - T-0177
  - T-0178
  - T-0179
  - T-0180
  - T-0181
  - T-0182
  - T-0183
  - T-0184
  - T-0185
  - T-0186
  - T-0187
  - T-0171
gist: 'Detailing P8: T-0172 to T-0187 in Group p8, one chain (Group review checks,
  Loop defaults, Extractors, chunks, at-facts, scope, Document Types, at-reflexion,
  merging, repeating Loops, token batching, review, close)'
resolved: 2026-12-31T15:23:22.030723557Z
session: grilling
---
# Detailing P8

## Question

How the Tasks of P8 (Analysis-at-scale Tools) are cut and ordered, what each reads, and how the points below the decisions are pinned down.

## Resolution

Grilled with the human on 2026-12-31 in T-0171 (Detail p8, its Clarifications C1 to C22 hold the questions). Pins down the implementation of [Extractors and chunks](TICKET-0210-extractors-and-chunks.md), [Models, mappings and reflexion](TICKET-0211-models-mappings-and-reflexion.md), [Merging Findings](TICKET-0212-merging-findings.md), [Repeating Loops, scope and token batching](TICKET-0213-repeating-loops-scope-and-token-batching.md), [A Finding Executable](TICKET-0055-a-finding-executable.md), [Instance Tasks and their Group's other defaults](TICKET-0159-instance-tasks-and-their-group-s-other-d.md) and items 7, 9 and 10 of [The review and the closing of a Group as special Tasks](TICKET-0208-the-review-and-the-closing-of-a-group-as.md), without amending them.

1. **The Tasks of Group `p8` (G-0011), in this order**: T-0172 The review and the closing of a Group in at-task; T-0173 Group defaults for a Loop's Instance Tasks; T-0174 Regex rules in Extractors; T-0175 Extractors for source languages; T-0176 Extractors for SQL, endpoints, configuration and entry points; T-0177 Chunks; T-0178 at-facts; T-0179 Scope on Documents and Groups; T-0180 Document Types for models and mappings; T-0181 at-reflexion: comparison and report; T-0182 at-reflexion: convergence, differences and diagram; T-0183 Merging Findings; T-0184 Loops that repeat until a condition holds; T-0185 Batching by tokens; T-0186 P8 review; T-0187 Close P8. [agent]
2. **Dependencies and roles**: one chain, each Task depending on the one before, T-0172 on T-0171; the closing depends on every Task of the Group. Roles: coder for T-0172 to T-0185, reviewer for T-0186, meta for T-0187; all `review: human`, which the Interaction Mode overrides; T-0186 and T-0187 labelled `no-code`, with the task types `group-review` and `group-close`. [agent]
3. **Working rules of the Group**: those of `p7`; test sources are small, made up for the purpose and never taken from the Test Project; one branch `p8/group` with one commit per Task. [agent]
4. **The tickets**: the decisions of the session go into four decision tickets by subject, so that each Task reads only its own; 0055 and 0159 are resolved with their own answers. [agent]
5. **Done when**: one item per Task T-0172 to T-0185, a Loop with `until` that repeats model, mapping and comparison until converged with the `stub` adapter in a scratch Workspace, a Scan of a generated codebase with 5000 files whose time and memory the review records, and a green `mvn verify` with matching documents. [agent]
6. **The Map and later phases**: "Analysis at scale" on the Map keeps only P12's part; P8b's phase file gets the link traversal, P12's the ranked and semantic search. [agent]

## History

- 2026-12-31T15:21:38.501960587Z r1 agent:meta ticket create content — created
- 2026-12-31T15:21:39.664747935Z r2 agent:meta [open → claimed] claim lifecycle — claimed
- 2026-12-31T15:23:20.888074604Z r3 agent:meta ticket update content {tasks} — updated
- 2026-12-31T15:23:22.031150984Z r4 agent:meta [claimed → resolved] ticket resolve content — resolved
