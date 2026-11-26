---
id: 102
title: Sources after create
labels: [wayfinder:grilling]
status: open
assignee: Thomas Brunko
blocked_by: [101]
---

## Question

Raised by the human while detailing T-0042 ([Detailing the Research Note](101-detailing-the-research-note.md) item 3): a research subagent should be able to create its Research Note before it knows a source, and record sources as it finds them. P2b refuses a Note without a source at `create` (`minItems: 1`), and a later source is added to the frontmatter by hand.

To settle:
- Is an empty `sources` allowed in a draft and refused only by `lint` and `submit`? Is that a rule of `research-note` alone, or a general mechanism (fields required from a status on)?
- Which commands add, remove and replace a source (`at-doc source add|remove|replace <Handle>`, or a generic list-field edit)? How is a source addressed (index, `url`/`path`)?
- How do the numbers in the body's `## Sources` and the claims' citations stay in step when a source is removed or replaced?
