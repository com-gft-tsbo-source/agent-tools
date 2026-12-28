---
id: TICKET-01MAZ8VAAF34TSE3HJADSQMFP7
handle: TICKET-0171
type: ticket
title: Detailing at-workspace
status: resolved
revision: 3
created: 2026-12-28T21:28:04.691877096Z
updated: 2026-12-28T21:28:08.151002174Z
author: agent:coder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01MAZ8V3KQY7M03RZM96ZR2EZV
    rel: details
    handle: TICKET-0170
  - id: TICKET-01M8EGSPYGB912K4JQV3V1366W
    rel: details
    handle: TICKET-0068
kind: detail
tasks:
  - T-0130
  - T-0132
  - T-0135
gist: '`types/brief.body.md` comes with T-0130; T-0132 adds the Scan drift to `at-workspace
  status`; T-0135 updates the P9 phase file.'
resolved: 2026-12-28T21:28:08.140649765Z
---
# Detailing at-workspace

## Question

Which Task writes the body skeleton of the `brief` type, which P9 plans and `at-workspace init` needs, and which Task adds the drift of the current Scan to `at-workspace status`, since `at-source-inventory status` comes only with T-0132?

## Resolution

Settled with the human on 2026-12-28 in the Preflight of T-0130. Pins down [What at-workspace init seeds](TICKET-0170-what-at-workspace-init-seeds.md) and [The framework's Transformation Brief](TICKET-0068-the-framework-s-transformation-brief.md) item 4.

1. **The Brief's body skeleton** (T-0130): `types/brief.body.md` ships now, with the sections `## Purpose`, `## Target architecture`, `## Principles` and `## Out of scope`. P9 may refine it; T-0135 changes the P9 phase file accordingly, which still lists the skeleton, and notes there that `init` switches to `meta/detail-group`.
2. **Scan drift in `at-workspace status`** (T-0132): T-0130 builds `status` without it and its help does not mention it. T-0132 adds the drift of the current Scan, when there is one, through `at-source-inventory status`, with its test and the contract and README of `at-workspace`.

## History

- 2026-12-28T21:28:04.634430283Z r1 agent:coder ticket create content — created
- 2026-12-28T21:28:06.333370414Z r2 agent:coder [open → claimed] claim lifecycle — claimed
- 2026-12-28T21:28:08.143395462Z r3 agent:coder [claimed → resolved] ticket resolve content — resolved
