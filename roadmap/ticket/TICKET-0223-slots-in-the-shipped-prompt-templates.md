---
id: TICKET-01MB7246W3309K714GMRS2VZ05
handle: TICKET-0223
type: ticket
title: Slots in the shipped Prompt Templates
status: open
revision: 2
created: 2026-12-31T22:04:31.495474710Z
updated: 2026-12-31T22:04:53.449693478Z
author: agent:wayfinder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY16XJ103FQMB73YMTH
    rel: amends
    handle: TICKET-0008
  - id: TICKET-01M8EGSPY11ZEHHR16ECMA4XZB
    rel: amends
    handle: TICKET-0009
kind: prototype
---
# Slots in the shipped Prompt Templates

## Question

What do slots in the shipped Prompt Templates look like, which a Workspace fills with what it knows about its project?

Settled with the human on 2026-12-31 (rounds 1 and 2 in the History of the Map) and not to be asked again:

- A slot is a named part of a shipped template, empty by default. The Workspace fills it, for example with the project's conventions, its tools and commands, and known traps.
- Replacing a whole shipped template or adding one stays possible but needs a stated reason.
- Shipped templates themselves stay free of project specifics.

To try out on a draft of one analyst template, unfilled and filled for a made-up codebase:

- Which slots are there, the same in every template or some per template?
- Are they partials found along the Template Search Path ([Template tool syntax and features](TICKET-0008-template-tool-syntax-and-features.md)) or something new? Can a Project Kind fill one as well as the Workspace?
- Does the Prompt read well with every slot empty?
- What do `at-template which` and `lint` show about filled, empty and misspelt slots, and where is the reason for a replaced template stated?

Amends [Template tool syntax and features](TICKET-0008-template-tool-syntax-and-features.md) and [Prompt inventory](TICKET-0009-prompt-inventory.md). Needed before P9 is detailed, since P9 writes the templates. Related: [Tailoring as the first step of a Transformation](TICKET-0219-tailoring-as-the-first-step-of-a-transfo.md).

## History

- 2026-12-31T22:04:31.439103889Z r1 agent:wayfinder ticket create content — created
- 2026-12-31T22:04:53.445040191Z r2 agent:wayfinder ticket update content {question, ref} — updated
