# Editing planning docs

## Wayfinder tracker (local markdown)

- The map is `roadmap/map.md`. Tickets are `roadmap/tickets/NNN-slug.md`, with frontmatter `id`, `title`, `labels: [wayfinder:<research|prototype|grilling|task>]`, `status: open|closed`, `assignee`, `blocked_by: [ids]`.
- A ticket's body holds the `## Question`. The answer goes into a `## Resolution` section when the ticket is closed.
- The map's "Decisions so far" lists each closed ticket as a one-line gist with a link. Refer to tickets by their title, not by number.
- A later decision that changes an older ticket adds a note at the top of that ticket's Resolution: `> Amended by [Title](file): …`. The original text stays.
- Resolving a ticket also updates the destination files in the same change: `VISION.md`, `README.md`, the affected `roadmap/phase-*.md`, and `../CONTEXT.md` for new terms.

## ADRs and specs

They are Documents in `../docs/adr/` and `../docs/spec/`, written only through the doc Tool ([Moving the ADRs into docs/](roadmap/tickets/045-moving-the-adrs-into-docs.md)); never write one by hand. Agents use `at-doc`; `at-spec` is the humans' Frontend for the same commands ([Expressive Executables for humans](roadmap/tickets/054-expressive-executables-for-humans.md)). Until T-0027 is built, `at-doc` still refuses specs and ADRs: use `at-spec` with the same commands.

1. An Agent runs `at-doc create --type adr --title "…"` (or `--type spec`, refs with `--ref <rel>=<Handle>`). The file gets the house body skeleton.
2. It edits the body in the file, then records the edit with `at-doc revise <Handle> --revision n`.
3. It runs `at-doc submit <Handle> --revision n` (draft to review).
4. The human runs `at-spec approve <Handle> --revision n`; `approve` is not an Agent Command.

An approved ADR is never edited. It is changed only through `supersede <Handle> --revision n` (a human command of `at-spec` and `at-doc`), which starts a new draft that replaces it once approved.

Docs are written in English.
