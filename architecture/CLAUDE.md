# Editing planning docs

## Wayfinder tracker (local markdown)

- The map is `roadmap/map.md`. Tickets are `roadmap/tickets/NNN-slug.md`, with frontmatter `id`, `title`, `labels: [wayfinder:<research|prototype|grilling|task>]`, `status: open|closed`, `assignee`, `blocked_by: [ids]`.
- A ticket's body holds the `## Question`. The answer goes into a `## Resolution` section when the ticket is closed.
- The map's "Decisions so far" lists each closed ticket as a one-line gist with a link. Refer to tickets by their title, not by number.
- A later decision that changes an older ticket adds a note at the top of that ticket's Resolution: `> Amended by [Title](file): …`. The original text stays.
- Resolving a ticket also updates the destination files in the same change: `VISION.md`, `README.md`, the affected `roadmap/phase-*.md`, and `../CONTEXT.md` for new terms.

## Hand-written ADRs and specs

They already use Document frontmatter, so `at-spec import` (P2) can take them over unchanged. `adr/0001-document-id-and-handle.md` is the reference example:

```yaml
---
handle: ADR-0005            # ADR-NNNN, matching the file name adr/0005-slug.md
type: adr                   # or spec
title: …
status: approved            # draft | review | approved | superseded
created: YYYY-MM-DD
author: human:<name>
refs: []                    # [{id: <Handle>, rel: derives-from|implements|supersedes|reviews|depends-on}]
---
```

`id` and `revision` are left out; the import assigns them. An approved ADR is never edited. A new ADR replaces it, with a `supersedes` reference.

Docs are written in English.
