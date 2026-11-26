---
id: 103
title: A skill for Agents using the Tools
labels: [wayfinder:grilling]
status: open
assignee: Thomas Brunko
blocked_by: []
---

## Question

Raised by the human while detailing T-0042 ([Detailing the Research Note](101-detailing-the-research-note.md)): the wording that tells Agents how to use the Tools is spreading. The write cycle of a Document stands in `architecture/CLAUDE.md` ("ADRs and specs"), the Agent Commands in the `work-on-task` template, and each adapted skill (`domain-modeling`, `research`, later `grilling` and `wayfinder`) repeats the steps it needs. Should one skill in `agent-tools-core` describe how Agents use the Tools, which the others point to?

Its content would be only what `--help` (derived from the contract) does not say: the author variable, the revision discipline (read `revision`, pass it, exit 4 means read again), create → edit the body → `revise` → `submit` with approval left to the human, never writing a Document by hand, where the executables are found (`PATH`, `dist/bin`), what the exit codes mean to an Agent, `--format md` for reading.

To settle:
- One skill, or one per Tool or per store?
- Do Task Prompts (the `work-on-task` template) and `architecture/CLAUDE.md` point to it instead of repeating the steps?
- How does it relate to the launchers that `plugins/core/` does not ship yet ([Detailing P2b](076-detailing-p2b.md) item 7)?
- Which Task replaces the steps written into the adapted skills in P2b with a pointer to it, and when?
