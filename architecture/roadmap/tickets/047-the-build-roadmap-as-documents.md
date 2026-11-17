---
id: 047
title: The Build Roadmap as Documents
labels: [wayfinder:grilling]
status: open
assignee: Thomas Brunko
blocked_by: [10, 16, 23, 45]
---

## Question

Should the Build Roadmap's decision tickets, its map and its phase files be managed with the framework's own Tools instead of as hand-kept Wayfinder Markdown in `architecture/roadmap/`?

Today `architecture/` holds no Documents by design (README). The tickets refer to each other and to ADRs by path, so a move breaks them: after [Moving the ADRs into docs/](045-moving-the-adrs-into-docs.md), the closed tickets point to ADR files that no longer exist. The map's "Decisions so far" is an index kept by hand. And the phase files overlap with the framework's Transformation Plan (Groups = P2–P6, [Self-hosting Workspace](010-self-hosting-workspace.md)), which T-0009 writes into `docs/`.

What the doc store offers: Handles, references by Handle that `lint` checks, `list`/`find` that could generate the map's index, a lifecycle. What it lacks:

- **A type for decisions**: no `decision` (or `ticket`) type with a Question/Resolution skeleton; open/closed would have to map onto draft/approved.
- **Amendments**: the reference relations are `derives-from`, `implements`, `supersedes`, `reviews`, `depends-on` ([Extensible frontmatter and references](016-extensible-frontmatter-and-references.md)). An amendment changes part of a decision that stays valid, which is not a supersede. And an approved Document is frozen, so the "Amended by" note at the top of a Resolution cannot be written; it would have to be computed from the references.
- **The phase files**: absorbed into the Transformation Plan, kept beside it, or generated from it.
- **The Wayfinder skill** reads and writes the Markdown files directly; it would have to change or give way to the Tools.
- **Migration**: the 47 existing tickets, their links and the map's history notes; when, and whether closed tickets move at all.

`VISION.md` and `README.md` stay hand-written narrative either way. Decide together with detailing T-0009, where the overlap of phase files and Transformation Plan comes to a head.
