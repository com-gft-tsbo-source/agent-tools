# Editing planning docs

## Roadmap

- The Roadmap is the Map `MAP-0001` with its tickets in `../roadmap/` (the roadmap store), written only through `at-roadmap`; never edit a Map or ticket file by hand. The one exception is an encoding repair: restoring the bytes a Tool was given (U+FFFD back to the character it replaced) where the text is unambiguous, recorded in the ticket that finds it, without a History line ([Replacement characters from another clone](../roadmap/ticket/TICKET-0148-replacement-characters-from-another-clon.md) item 5). How to read and write them is in the tracker doc, [`docs/agents/issue-tracker.md`](../docs/agents/issue-tracker.md). Sessions use `/agent-tools-core:wayfinder`.
- After switching branches, run `at-roadmap reindex`: the index (`.agent-tools/index/`) is local and gitignored, so a ticket file older than its record looks like a hand edit, and every write to it is refused.
- A later decision that changes an older ticket gets an `amends` ref to it (`--ref amends=TICKET-NNNN` on `ticket create` or `ticket resolve`); a new `grilling` or `prototype` ticket that amends none says so with `--amends-none`, and `ticket create` refuses one with neither ([Open tickets that amend a Task's inputs](../roadmap/ticket/TICKET-0225-open-tickets-that-amend-a-task-s-inputs.md) item 12). The older ticket's body stays untouched; `ticket show` computes its "Amended by" line.
- The Map's "Decisions so far" is generated from the gists; there is no hand-written map line.
- Resolving a ticket also updates the destination files in the same change: `VISION.md`, `README.md`, the affected `roadmap/phase-*.md`, and `../CONTEXT.md` for new terms.

## ADRs and specs

They are Documents in `../docs/adr/` and `../docs/spec/`, written only through the doc Tool ([Moving the ADRs into docs/](../roadmap/ticket/TICKET-0045-moving-the-adrs-into-docs.md)); never write one by hand. Agents use `at-doc`; `at-spec` is the humans' Frontend for the same commands ([Expressive Executables for humans](../roadmap/ticket/TICKET-0054-expressive-executables-for-humans.md)).

1. An Agent runs `at-doc create --type adr --title "…"` (or `--type spec`, refs with `--ref <rel>=<Handle>`). The file gets the house body skeleton.
2. It edits the body in the file, then records the edit with `at-doc revise <Handle> --revision n`.
3. It runs `at-doc submit <Handle> --revision n` (draft to review).
4. The human runs `at-spec approve <Handle> --revision n`; `approve` is not an Agent Command.

An approved ADR is never edited. It is changed only through `supersede <Handle> --revision n` (a human command of `at-spec` and `at-doc`), which starts a new draft that replaces it once approved.

Docs are written in English.
