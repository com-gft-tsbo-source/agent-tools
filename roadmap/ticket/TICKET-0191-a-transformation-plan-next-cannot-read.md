---
id: TICKET-01MB1HG2KJK4K8KXH5B24P5YYV
handle: TICKET-0191
type: ticket
title: A Transformation Plan next cannot read
status: resolved
revision: 3
created: 2026-12-29T18:37:42.391513481Z
updated: 2026-12-29T18:37:45.052017168Z
author: agent:coder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01MB136VH736HVNZFVGG5B98CH
    rel: amends
    handle: TICKET-0184
  - id: TICKET-01M8EGSPYGZR8ATRJQ4XA389N4
    rel: amends
    handle: TICKET-0069
kind: grilling
gist: '`at-prompt-runner next` stops with exit 10 and an entry of kind `plan` when
  the approved Transformation Plan cannot be read (section Groups, heading form, duplicate
  key, two approved Plans); `### <key>: <title>` under `## Groups` is the form of
  every Plan.'
resolved: 2026-12-29T18:37:45.044602659Z
---
# A Transformation Plan next cannot read

## Question

[Interaction Modes in the Tools](TICKET-0184-interaction-modes-in-the-tools.md) item 12 has `at-prompt-runner next` show the first Group of the approved Transformation Plan that is not in the Task List, read from the headings `### <key>: <title>` under `## Groups`. It leaves open what `next` does with a Plan it cannot read, what counts as such, and where the form is binding: only [The framework's Transformation Plan](TICKET-0069-the-framework-s-transformation-plan.md) describes it, for this repository's own Plan. How are these settled?

## Resolution

Decided with the human on 2026-12-29 in the Preflight of T-0144. Amends [Interaction Modes in the Tools](TICKET-0184-interaction-modes-in-the-tools.md) item 12 and makes the form of [The framework's Transformation Plan](TICKET-0069-the-framework-s-transformation-plan.md) item 7 general. Built in T-0144.

1. **A Plan that cannot be read stops**: `at-prompt-runner next` exits 10; `waiting-for-human` holds one entry per Plan concerned, `{kind: plan, handle: PLAN-NNNN, title, driver: human, reason}`, the reason naming the fault. An approved Plan is frozen, so only the human can repair it, by superseding it. The kind `plan` occurs only in a stop. Rejected: exit 5, since the loop of P7 already knows how to stop for the human; skipping the step, since the frontier would hide the fault.
2. **What cannot be read**: no section `## Groups`, or more than one; a section without any `###` heading; a `###` heading in it that is not `<key>: <title>`, the key without spaces and neither part empty; a key that occurs twice; two or more approved Plans, each of them an entry. The whole section is checked, so a fault behind the first Group not yet created stops too. Headings of other levels and the text below the headings are not read.
3. **The form is a contract**: every Transformation Plan, of any Workspace, lists its Groups as `### <key>: <title>` under one `## Groups`, in Planned Order. The help text of `next` describes it; the Prompt `meta/transformation-plan` and the body skeleton of P9 have to produce it, which P9's phase file says. `at-doc lint` gets no rule for it.

## History

- 2026-12-29T18:37:42.330421324Z r1 agent:coder ticket create content — created
- 2026-12-29T18:37:43.704369348Z r2 agent:coder [open → claimed] claim lifecycle — claimed
- 2026-12-29T18:37:45.045203603Z r3 agent:coder [claimed → resolved] ticket resolve content — resolved
