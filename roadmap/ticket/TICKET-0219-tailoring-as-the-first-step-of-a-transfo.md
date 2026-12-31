---
id: TICKET-01MB724252V5S3BPV6FCMMG3ET
handle: TICKET-0219
type: ticket
title: Tailoring as the first step of a Transformation
status: open
revision: 3
created: 2026-12-31T22:04:26.662247656Z
updated: 2026-12-31T22:46:07.916125030Z
author: agent:wayfinder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY11ZEHHR16ECMA4XZB
    rel: amends
    handle: TICKET-0009
  - id: TICKET-01MAZ8V3KQY7M03RZM96ZR2EZV
    rel: amends
    handle: TICKET-0170
kind: grilling
---
# Tailoring as the first step of a Transformation

## Question

How does Tailoring become the fixed first step of every Transformation with Legacy Source?

Settled with the human on 2026-12-31 (rounds 1 and 2 in the History of the Map) and not to be asked again:

- Tailoring comes before any analysis and yields a record of the usable tools of the Legacy Toolchain, the Extractors that use them, and the Workspace's own Prompt Templates. The human approves it, and only then are the analysis Tasks derived.
- Only Project Kinds with Legacy Source get it. The shipped prompts and the regex Extractors stay usable as they are, so a Transformation works when Tailoring finds nothing to improve.
- Project specifics are never in a shipped template; the Brief keeps goals and constraints. This amends [Prompt inventory](TICKET-0009-prompt-inventory.md).
- The framework ships guidance per language family, not finished Extractors for compilers. The Agent writes the project's Extractor commands from it.
- Tailoring installs nothing: it proposes a missing tool with its gain and cost, the human installs or declines, and the answer is recorded.
- It runs once. Later any Agent may propose a change, naming the analyses it affects; the human approves it, and nothing is redone automatically.
- Commands of the Legacy Toolchain run through a new Tool, `at-toolchain`, under the rules of [Building Legacy Source on a copy](TICKET-0222-building-legacy-source-on-a-copy.md), which P9b builds too.
- It is built in a new phase P9b between P9 and P10. P9 adds the slots to its templates; P12 relies on Tailoring.

Open:

- **Place**: a Group of its own before `analysis`, or the first Tasks of `analysis`? How do the Seed Files of `migration` and `documentation` name it, and what do they amend in [What at-workspace init seeds](TICKET-0170-what-at-workspace-init-seeds.md)?
- **Tasks**: which Tasks does it have, with which roles and templates, and what comes first?
- **Results**: which Document records the tools, their gain and those declined? An existing Document Type or a new one?
- **Changes**: through which existing means is a later change proposed and approved, and how are the affected analyses found?
- **Interaction Modes**: what does the human's approval mean under `automatic`?
- **Guidance**: where does the guidance per language family live, and how does a Workspace extend it?

Resolving it also writes the phase file for P9b and adjusts those of P9 and P12, `architecture/VISION.md` and the ticket's neighbours where they contradict it. The human supersedes the Transformation Plan for the new phase.

Related: [Facts from the Legacy Toolchain](TICKET-0221-facts-from-the-legacy-toolchain.md), [Building Legacy Source on a copy](TICKET-0222-building-legacy-source-on-a-copy.md), [Slots in the shipped Prompt Templates](TICKET-0223-slots-in-the-shipped-prompt-templates.md), [The trial of a Tailoring](TICKET-0224-the-trial-of-a-tailoring.md).

## History

- 2026-12-31T22:04:26.577946517Z r1 agent:wayfinder ticket create content — created
- 2026-12-31T22:04:44.154032453Z r2 agent:wayfinder ticket update content {question, ref} — updated
- 2026-12-31T22:46:07.911529153Z r3 agent:wayfinder ticket update content {question} — updated
