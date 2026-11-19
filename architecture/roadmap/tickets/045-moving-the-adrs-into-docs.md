---
id: 045
title: Moving the ADRs into docs/
labels: [wayfinder:grilling]
status: closed
assignee: Thomas Brunko
blocked_by: [23]
---

## Question

[Spec/ADR tool and document store](023-spec-adr-tool-and-document-store.md) (item 10) says the hand-written ADRs are **moved** with `at-spec import architecture/adr`, but `import` leaves its source where it is. The imported files get new names (`ADR-0005-a-tool-may-expose-several-executables-ea.md` instead of `0005-tool-with-several-executables.md`), so every link to an ADR changes, and the closed tickets that keep their links will point to files that no longer exist. Which files are updated, what replaces the hand-written ADR convention in `architecture/CLAUDE.md`, is "only through at-spec" enforced, and are there hand-written specs?

## Resolution

> Amended by [Expressive Executables for humans](054-expressive-executables-for-humans.md): Agents write ADRs through `at-doc` (`create --type adr`, `revise`, `submit`); `at-spec` is the humans' Frontend for specs and ADRs.

Proposed by the agent, decided by the human while detailing T-0007. Amends [Spec/ADR tool and document store](023-spec-adr-tool-and-document-store.md) (item 10). No new term, no ADR.

1. **The move**: `at-spec import architecture/adr`, and after a clean import the directory `architecture/adr/` is deleted as a whole. No stub stays behind: a stub would invite new hand-written ADRs there.
2. **No specs**: there are no hand-written specs; only the six ADRs are imported.
3. **Links in active files**: every active file that links to an ADR is updated in the same change: `architecture/VISION.md`, `architecture/README.md`, the phase files, `architecture/roadmap/map.md`, `CLAUDE.md`, `tools/CLAUDE.md` and `architecture/CLAUDE.md`. A Markdown link keeps its text (`ADR 0005`) and gets the new path as target; a path in code format becomes the new path. Statements in `map.md` that name the old location as a fact (the gist of [Repository layout](001-repository-layout.md)) say `docs/adr/` (since P2).
4. **Not updated**: closed tickets, done Task files and the Documents in `docs/` keep their links, which then point nowhere. The table below leads from an old file name to the imported ADR.
5. **Authoring convention**: `architecture/CLAUDE.md` replaces "Hand-written ADRs and specs" with the `at-spec` workflow: an Agent runs `at-spec create --type adr`, edits the body in the file, then `at-spec revise` and `at-spec submit`; the human runs `at-spec approve` (not an Agent Command). An approved ADR is changed only through `at-spec supersede`. The "Where truth lives" line in `CLAUDE.md` names `docs/adr/`, and README's layout tree shows `docs/adr/` instead of `architecture/adr/`.
6. **Convention, not a check**: "ADRs and specs are created only through `at-spec`" is written down, not enforced by a test or lint rule; such a check would be specific to this repository.
7. **Verification**: `at-spec lint` and `at-doc lint` report no issue, no active file links to `architecture/adr` any more, every relative link in the edited files resolves (checked with an ad-hoc script, not committed), and `mvn verify` is green. No Java changes, no new tests.

| Old file in `architecture/adr/` | Imported Document in `docs/adr/` |
| --- | --- |
| `0001-document-id-and-handle.md` | `ADR-0001-two-identities-per-document-internal-doc.md` |
| `0002-cli-derived-from-openapi.md` | `ADR-0002-tool-clis-are-derived-at-runtime-from-th.md` |
| `0003-stop-the-line.md` | `ADR-0003-a-single-open-blocker-stops-all-processi.md` |
| `0004-go-templates.md` | `ADR-0004-go-text-template-as-the-single-template.md` |
| `0005-tool-with-several-executables.md` | `ADR-0005-a-tool-may-expose-several-executables-ea.md` |
| `0006-tools-call-each-other-through-their-contract.md` | `ADR-0006-tools-call-each-other-in-process-through.md` |
