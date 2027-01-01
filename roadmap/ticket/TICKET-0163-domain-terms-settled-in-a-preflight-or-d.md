---
id: TICKET-01MAKSX2R9B3VBH29V8J1R2F8C
handle: TICKET-0163
type: ticket
title: Domain terms settled in a Preflight or Dialogue
status: open
revision: 2
created: 2026-12-24T10:35:15.084991480Z
updated: 2027-01-01T22:41:19.490504863Z
author: agent:wayfinder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPYNPV5T2VP4EMJK9EPN
    rel: amends
    handle: TICKET-0106
kind: grilling
---
# Domain terms settled in a Preflight or Dialogue

## Question

Raised by the human on 2026-12-24 while comparing upstream's `grill-with-docs` with the adapted `grilling`. The Preflight Prompt (`prompts/preflight-task.md`, step 3) and the Dialogue Prompt (`prompts/dialogue/consult.md`) call only `agent-tools-core:grilling`; wayfinder calls it together with `agent-tools-core:domain-modeling`. A term the human settles in a Preflight or a Dialogue therefore reaches `CONTEXT.md` only if the agent remembers the standing rule "When a new term is settled, add it there", and no check catches the omission. [Detailing the grilling adaptation](TICKET-0106-detailing-the-grilling-adaptation.md) item 10 kept grilling free of any glossary, and [Detailing the domain-modeling adaptation](TICKET-0104-detailing-the-domain-modeling-adaptation.md) made `domain-modeling` the skill that writes `CONTEXT.md` and ADRs through `at-doc`. Where should a term settled in a Task's Preflight or Dialogue go, and who writes it? Options seen so far: (a) the Prompts call `domain-modeling` as well, but only when a term comes up, restricted to `CONTEXT.md` (no ADRs, which stay with decision tickets); (b) the grilling skill's Handing over gets a fourth group, terms, which the caller writes into `CONTEXT.md` (and a Preflight records as an output of the Task); (c) terms go into the decision ticket only and reach `CONTEXT.md` when it is resolved, as `architecture/CLAUDE.md` already asks for resolved tickets; (d) nothing changes, and the rule in `CLAUDE.md` is enough. Not a wrapper skill: upstream's `grill-with-docs` is a one-line composition, user-invoked only, and the impact-handling proposal (`architecture/impact-handling/I6-skills-and-remediation.md`, Skill architecture) already advises against adding it merely to rename existing behaviour. Framework prompts stay codebase-agnostic, so the answer must hold for any Workspace with a `CONTEXT.md`.

## History

- 2026-12-24T10:35:15.039078067Z r1 agent:wayfinder ticket create content — created
- 2027-01-01T22:41:19.486522781Z r2 agent:coder ticket update content {ref} — updated
