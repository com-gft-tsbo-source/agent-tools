---
id: TICKET-01M8EGSPYGMFDSE91HB1QH1WZV
handle: TICKET-0102
type: ticket
title: Sources after create
status: open
revision: 1
created: 2026-11-27T12:48:31.696523900Z
updated: 2026-11-27T12:48:31.696523900Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPYGQ5GRX99VKD9YCDSX
    rel: depends-on
    handle: TICKET-0101
kind: grilling
---
# Sources after create

## Question

Raised by the human while detailing T-0042 ([Detailing the Research Note](TICKET-0101-detailing-the-research-note.md) item 3): a research subagent should be able to create its Research Note before it knows a source, and record sources as it finds them. P2b refuses a Note without a source at `create` (`minItems: 1`), and a later source is added to the frontmatter by hand.

To settle:
- Is an empty `sources` allowed in a draft and refused only by `lint` and `submit`? Is that a rule of `research-note` alone, or a general mechanism (fields required from a status on)?
- Which commands add, remove and replace a source (`at-doc source add|remove|replace <Handle>`, or a generic list-field edit)? How is a source addressed (index, `url`/`path`)?
- How do the numbers in the body's `## Sources` and the claims' citations stay in step when a source is removed or replaced?

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/102-sources-after-create.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.627411800Z r1 agent:author — imported
