---
id: TICKET-01MB7245P520BY2SS5VRVNA02W
handle: TICKET-0222
type: ticket
title: Building Legacy Source on a copy
status: open
revision: 2
created: 2026-12-31T22:04:30.281391810Z
updated: 2026-12-31T22:04:51.110166551Z
author: agent:wayfinder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
kind: grilling
---
# Building Legacy Source on a copy

## Question

Under which rules may Tailoring build the Legacy Source to learn from the build's products?

Settled with the human on 2026-12-31 (rounds 1 and 2 in the History of the Map) and not to be asked again:

- Detecting tools and analysing with compilers without a build is allowed. A real build needs the human's explicit consent per Workspace, also under the Interaction Mode `automatic`.
- A build works on a copy; Legacy Source stays unchanged.
- The program and its tests are never run.

Open:

- **Consent**: how does the human give it, where is it recorded, what exactly does it cover, and how is it withdrawn?
- **Analysis that executes code**: annotation processors, macros and build tool plugins run code of the project without a full build. Do they need the consent too?
- **The copy**: where is it, is it kept, and how do its paths lead back to those of Legacy Source?
- **Network and isolation**: may the build download dependencies, and what keeps it from reaching the rest of the machine? What is a rule for the Agent, and what does a Tool enforce?
- **Partial success**: legacy code often builds only in part. What is used then, and when does the Agent give up?

Related: [Tailoring as the first step of a Transformation](TICKET-0219-tailoring-as-the-first-step-of-a-transfo.md), [What a Legacy Toolchain reveals about the sources](TICKET-0220-what-a-legacy-toolchain-reveals-about-th.md), [Facts from the Legacy Toolchain](TICKET-0221-facts-from-the-legacy-toolchain.md).

## History

- 2026-12-31T22:04:30.220426368Z r1 agent:wayfinder ticket create content — created
- 2026-12-31T22:04:51.105922079Z r2 agent:wayfinder ticket update content {question} — updated
