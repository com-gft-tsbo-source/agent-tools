---
id: TICKET-01MB50QZSHMMJYD7VR674Y7JMZ
handle: TICKET-0207
type: ticket
title: Stale-pin warnings on linked Review Reports
status: open
revision: 2
created: 2026-12-31T03:01:53.590504633Z
updated: 2027-01-01T22:41:22.067092818Z
author: agent:reviewer
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01MB33W8RHV7GGT5XGQSA0CR9H
    rel: derives-from
    handle: TICKET-0196
  - id: TICKET-01MB33W8RHV7GGT5XGQSA0CR9H
    rel: amends
    handle: TICKET-0196
kind: grilling
---
# Stale-pin warnings on linked Review Reports

## Question

Raised in the P7 review (T-0167). A Review Report an Agent wrote stays in review once at-task review submit has linked it to its Task (TICKET-0196 item 2), and its reviews Pin keeps the Task's revision at the review, while the link itself already raises that revision. So at-doc lint reports a stale-pin warning on every such report for good: 11 of them in this Workspace after the 10 Tasks of P7 that Agents reviewed, none before, one more for each Task worked without the human. They fail nothing, but a warning that matters gets lost among them. Should lint leave out the warning for a linked report, should the Pin be moved when the report is linked, or should a linked report get a closed status of its own? Blocks nothing.

## History

- 2026-12-31T03:01:53.526702899Z r1 agent:reviewer ticket create content — created
- 2027-01-01T22:41:22.063048476Z r2 agent:coder ticket update content {ref} — updated
