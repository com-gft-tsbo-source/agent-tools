---
id: TICKET-01MB7245P520BY2SS5VRVNA02W
handle: TICKET-0222
type: ticket
title: Building Legacy Source on a copy
status: open
revision: 3
created: 2026-12-31T22:04:30.281391810Z
updated: 2026-12-31T22:24:52.715485519Z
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

- A real build needs the human's explicit consent per Workspace, also under the Interaction Mode `automatic`. Detecting tools needs none.
- A build works on a copy; Legacy Source stays unchanged.
- The program and its tests are never run.

Reopened by the Research Note [What a Legacy Toolchain reveals about the sources](../../docs/research-note/NOTE-0001-what-a-legacy-toolchain-reveals-about-th.md): that analysing without a build is allowed without consent. It does not separate safe from unsafe: `make -n`, a CMake configure and every Gradle command that loads the project run project code without building, while compiling one C file with checked options does not.

Open:

- **What needs consent**: proposed is every command that can run project code, instead of only a build. The Note sorts the commands into five classes; which of them need the consent, and who checks the options the third class depends on?
- **Consent**: how does the human give it, where is it recorded, what exactly does it cover, and how is it withdrawn?
- **The copy**: where is it, is it kept, and how do its paths lead back to those of Legacy Source?
- **Network and isolation**: may the build download dependencies, and what keeps it from reaching the rest of the machine? What is a rule for the Agent, and what does a Tool enforce?
- **Partial success**: legacy code often builds only in part. What is used then, and when does the Agent give up?

Related: [Tailoring as the first step of a Transformation](TICKET-0219-tailoring-as-the-first-step-of-a-transfo.md), [What a Legacy Toolchain reveals about the sources](TICKET-0220-what-a-legacy-toolchain-reveals-about-th.md), [Facts from the Legacy Toolchain](TICKET-0221-facts-from-the-legacy-toolchain.md).

## History

- 2026-12-31T22:04:30.220426368Z r1 agent:wayfinder ticket create content — created
- 2026-12-31T22:04:51.105922079Z r2 agent:wayfinder ticket update content {question} — updated
- 2026-12-31T22:24:52.711021517Z r3 agent:wayfinder ticket update content {question} — updated
