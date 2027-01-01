---
id: TICKET-01MB72481NY6JC3EB25B2PJMP5
handle: TICKET-0224
type: ticket
title: The trial of a Tailoring
status: open
revision: 4
created: 2026-12-31T22:04:32.696973788Z
updated: 2027-01-01T22:41:28.710639078Z
author: agent:wayfinder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01MB724252V5S3BPV6FCMMG3ET
    rel: depends-on
    handle: TICKET-0219
  - id: TICKET-01MB7244GD8WHQQ9E7PBB5MA5Q
    rel: depends-on
    handle: TICKET-0221
  - id: TICKET-01MB7246W3309K714GMRS2VZ05
    rel: depends-on
    handle: TICKET-0223
kind: grilling
amends-none: true
---
# The trial of a Tailoring

## Question

How does a Tailoring show that it improves the analysis?

Settled with the human on 2026-12-31 (rounds 1 and 2 in the History of the Map) and not to be asked again:

- A trial on a small sample of the sources compares the shipped prompts and Extractors with the tailored ones, and the differences are checked against the code.
- The human approves the Tailoring on that evidence.

Open:

- **Sample**: who picks it, how large is it, and what makes it representative?
- **Comparison**: how are Facts compared, and how the texts of an analysis, whose wording differs from Run to Run?
- **Judgement**: who checks the differences against the code, and is that an Agent other than the one that did the Tailoring?
- **Outcome**: what is recorded, and what happens with a tailored part that brings nothing or makes things worse?
- **Points known only from documentation**: the Research Note [What a Legacy Toolchain reveals about the sources](../../docs/research-note/NOTE-0001-what-a-legacy-toolchain-reveals-about-th.md) ran no command. Which of its unverified points are tried out, where and when? Among them: whether an empty `-processorpath` with `-proc:none` stops self-starting `javac` plug-ins, and whether `gcc -fcallgraph-info` and the skipped ranges of libclang turn into JSON Lines as described.
- **Cost**: what may the trial cost, and is a smaller one enough for a later change?

Rests on [Tailoring as the first step of a Transformation](TICKET-0219-tailoring-as-the-first-step-of-a-transfo.md), [Facts from the Legacy Toolchain](TICKET-0221-facts-from-the-legacy-toolchain.md) and [Slots in the shipped Prompt Templates](TICKET-0223-slots-in-the-shipped-prompt-templates.md).

## History

- 2026-12-31T22:04:32.624929082Z r1 agent:wayfinder ticket create content — created
- 2026-12-31T22:04:55.769383252Z r2 agent:wayfinder ticket update content {question, blocked-by} — updated
- 2026-12-31T22:24:57.376925692Z r3 agent:wayfinder ticket update content {question} — updated
- 2027-01-01T22:41:28.705235529Z r4 agent:coder ticket update content {amends-none} — updated
