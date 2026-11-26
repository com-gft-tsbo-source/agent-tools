# Adaptations of setup-matt-pocock-skills

Adapted from `skills/engineering/setup-matt-pocock-skills` in mattpocock/skills, at the release named in agent-tools' `upstream/matt-pocock-skills/upstream.yaml`. Each entry says what this copy changes against upstream and why; the diff itself is `patches/setup-matt-pocock-skills.patch` (ticket 062, Adapted upstream skills).

The adaptation follows ticket 107 items 8 to 10 (Detailing the setup, wayfinder and prototype adaptation), on top of ticket 060 (A tracker doc for the wayfinder skill) and ticket 062 items 3 and 4.

## One tracker: the Workspace's roadmap store

- **`issue-tracker-agent-tools.md`** is new: a short header and "Wayfinding operations", mapping each of wayfinder's operations onto `at-roadmap` (Map, child ticket, blocking, frontier with its stops, claim and release, log, resolve, out of scope, withdrawing a ticket, the graph, refer by name, revisions, `--body @file.json`). Setup writes it into `docs/agents/issue-tracker.md`. Why: wayfinder finds its tracker through that section (ticket 060), and the roadmap store is where agent-tools keeps Maps and tickets.
- **Only the wayfinding section**: the sections for other skills ("publish to the issue tracker", "fetch the relevant ticket") are left out. Why: no skill of the adapted set uses them.
- **`issue-tracker-github.md`, `issue-tracker-gitlab.md` and `issue-tracker-local.md` are deleted**, and with them the choice of a tracker, the "PRs as a request surface" flag and the `gh`/`glab` repo wiring. Why: the adapted skills work in agent-tools Workspaces only (ticket 062 item 3).
- **`triage-labels.md` is deleted**, with the triage section, its block in `CLAUDE.md`/`AGENTS.md` and the label creation. Why: the adapted set has no `triage` skill, and the triage labels are removed (ticket 062 item 3).
- **No git**: `git remote -v`, `git mv`, `git init` and the `.scratch/` detection go. Why: the product never uses git for its own operation, and there is nothing left to decide from a remote.

## A Workspace where there is none

- **Section A "Workspace"** replaces the tracker choice: where `.agent-tools/` is missing, setup proposes creating it, empty, at the repo root, and creates it in step 4. Why: an empty `.agent-tools/` is the whole minimal Workspace (`config.yaml` is optional) until `at-workspace init` exists (ticket 062 item 3). Section B states the tracker; Section C (domain docs) is upstream's.

## `CONTEXT.md` is the glossary (ticket 062 item 4; ticket 104)

- **`SKILL.md`** explores `CONTEXT.md` and `CONTEXT-MAP.md` and no longer offers to rename them to `GLOSSARY.md`; the domain sections name them. Why: agent-tools Workspaces keep their glossary in `CONTEXT.md`, and the adapted `domain-modeling` writes it there.
- **`domain.md`** names `CONTEXT.md` and `CONTEXT-MAP.md`; it keeps all ADRs in the Workspace's one doc store (`docs/adr/`, written only through `at-doc`, a context-specific ADR naming its context); it names `/agent-tools-core:domain-modeling` instead of `/grill-with-docs` and `/improve-codebase-architecture`; and it shows ADR file names as `ADR-NNNN-…`. Why: it must agree with the adapted `domain-modeling` (ticket 104); the other two skills are not part of the adapted set.

## Unchanged

- **`disable-model-invocation: true`** stays, and wayfinder sends the user here instead of invoking setup. Why: setup edits `CLAUDE.md` or `AGENTS.md`, the human's choice (ticket 107 item 9).
- **`agents/openai.yaml`** stays unchanged, since its short description still fits.
