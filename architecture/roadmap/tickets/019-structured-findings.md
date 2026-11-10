---
id: 19
title: Structured Findings
labels: [wayfinder:grilling]
status: open
assignee:
blocked_by: [16]
---

## Question

[Sets and iteration](012-sets-and-iteration.md) introduced the `finding` Document Type: one Instance Task's result, approved automatically, used only as input for reduce Tasks. Reduce is done by an Agent reading all Findings. With thousands of Findings, as in a large legacy codebase, Agent-only reduce loses information and cannot be checked. Should Findings carry structured, machine-readable fields, so that they can be merged deterministically and Agents only name and summarise?

- **Schema per template**: may a Prompt Template declare a schema for the frontmatter of its `finding` outputs (e.g. in its `outputs:` frontmatter, which `at-template lint` and `at-task create` already check)? Where does the schema live, and how does it relate to the built-in `finding` type schema and to [Extensible frontmatter and references](016-extensible-frontmatter-and-references.md)?
- **Validation**: does `at-task finish` validate a Finding against that schema as part of its output checks, and is a violation a Failed Run?
- **Body vs fields**: which part stays prose, which part becomes fields (lists of items with evidence and confidence)?
- **Merging**: which Tool merges structured Findings later (e.g. an `at-doc` operation, or a Command Task with an external tool), and what must the format guarantee now so that merging needs no Agent? The merge operation itself may be decided later.

Affects P1 deliverable 5 (built-in `finding` schema) and the P3 analyst templates; P0 is unaffected.
