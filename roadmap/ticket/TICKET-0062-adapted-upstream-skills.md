---
id: TICKET-01M8EGSPYF70MR71NS0GKYFP4Q
handle: TICKET-0062
type: ticket
title: Adapted upstream skills
status: resolved
revision: 1
created: 2026-11-27T12:48:31.695019700Z
updated: 2026-11-27T12:48:31.695019700Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPYCM7X3ZG1F0SK0BCYF
    rel: depends-on
    handle: TICKET-0047
kind: grilling
gist: six skills of `mattpocock/skills` (grilling, wayfinder, domain-modeling, research,
  prototype, setup) kept pristine in `upstream/` and adapted in the `agent-tools-core`
  plugin, the adapted skill the source of truth, patches generated and checked by
  a pre-commit hook, updates by release tag with a three-way merge; Workspaces only,
  `CONTEXT.md` stays.
resolved: 2026-11-27T12:48:31.617150900Z
---
# Adapted upstream skills

## Question

The wayfinder skill and the skills it calls come from `mattpocock/skills`. They store their state in places agent-tools does not manage: wayfinder through a tracker doc that `setup-matt-pocock-skills` writes, domain-modeling as hand-written ADRs in `docs/adr/` next to the doc store's own. Should agent-tools carry copies of these skills, adapted to its Tools, and how are the originals and the adaptations kept apart, so that upstream changes can still be taken over?

## Resolution

> Amended by [Detailing P2b](TICKET-0076-detailing-p2b.md): no launchers in `plugins/core/` until the release step; skills call `at-roadmap` from `dist/bin` or the `PATH` (item 2). P2b adapts domain-modeling, grilling (first part), setup with the tracker doc, wayfinder, prototype's step 6 and research (to the Research Note); the rest of grilling and prototype follows in P3 (item 8).

> Amended by [Detailing the domain-modeling adaptation](TICKET-0104-detailing-the-domain-modeling-adaptation.md): item 4: the multi-context map is `CONTEXT-MAP.md`; `GLOSSARY-FORMAT.md` keeps its filename, so upstream changes to it still merge three-way.

> Amended by [Detailing the grilling adaptation](TICKET-0106-detailing-the-grilling-adaptation.md): item 4: grilling calls no other skill and names no glossary, so the fully qualified calls and `CONTEXT.md` change nothing in it.

Grilled with the human on 2026-11-19. Amends [A tracker doc for the wayfinder skill](TICKET-0060-a-tracker-doc-for-the-wayfinder-skill.md): the tracker doc becomes part of the adapted setup skill.

1. **Which skills**: six from `mattpocock/skills` — `grilling`, `wayfinder`, `domain-modeling`, `research`, `prototype` and `setup-matt-pocock-skills`, the last because it writes the per-repo configuration (`docs/agents/issue-tracker.md`, `docs/agents/domain.md`) the others read. The set is complete, so the plugin is self-contained.
2. **Plugins**: a marketplace `agent-tools` (`.claude-plugin/marketplace.json`) with two plugins: **`agent-tools-core`** (`plugins/core/`): the launchers of the Tools meant for outside use, `at-roadmap` among them, a skill explaining them, and the six adapted skills, usable on their own; **`agent-tools-framework`** (`plugins/framework/`): the migration framework with its Prompt Templates, Types, Agents and commands. Used in this repository through the local marketplace now; a release (CI copying `plugins/` and `marketplace.json` to a marketplace repository or branch) is a later step, not yet planned.
3. **Workspaces only**: the adapted skills work in agent-tools Workspaces; the GitHub, GitLab and local trackers and the triage labels are removed. Where `.agent-tools/` is missing, setup creates a minimal Workspace until `at-workspace init` (P3) exists, then calls it.
4. **Names**: each skill keeps its upstream name; calls between them are fully qualified (`agent-tools-core:grilling`), so the set does not depend on which other plugins are installed. The glossary stays `CONTEXT.md`; the adaptations replace `GLOSSARY.md`.
5. **Layout**: `upstream/matt-pocock-skills/` holds the pristine copies under their upstream paths, upstream's `LICENSE` and `upstream.yaml` (URL, tag, commit, paths); `plugins/core/skills/<name>/` holds the adapted skills, each with an `ADAPTATIONS.md` (what changes and why); `patches/<name>.patch`, one per skill; `plugins/core/THIRD-PARTY-NOTICES.md` carries the MIT notice, generated from `upstream.yaml`. `upstream/` and `patches/` never leave the repository.
6. **Source of truth**: the adapted skill. Scripts in `scripts/skills/`, built on `git` only: *refresh* regenerates the patches (`git diff --no-index`), *check* verifies original + patch = adapted (`git apply --check`), *update `[<tag>]`* clones the upstream URL at a release tag (default: the newest) into a temporary directory, merges each adapted skill three-way (`git merge-file`: base the old original, ours the adapted, theirs the new original), leaves conflicts marked in `plugins/core/skills/`, updates `upstream.yaml` and the copies, and deletes the clone. Upstream is pinned by release tag, not by commit on `main`.
7. **Hook**: `scripts/hooks/pre-commit` runs *check*; activated once with `git config core.hooksPath scripts/hooks`.
8. **Order**: the import first, done the same day: the pristine copies from `v1.3.2` (commit `d1478fc`) in `upstream/matt-pocock-skills/`, the adapted skills as unchanged copies with empty patches, the scripts, the hook, both plugin manifests and the marketplace. Then one adaptation at a time, each a reviewable diff waiting on its Tool: domain-modeling's ADR writes through `at-doc` now; wayfinder and setup after [The roadmap contract](TICKET-0059-the-roadmap-contract.md) and 060; grilling with [Planned dialogues with the human](TICKET-0057-planned-dialogues-with-the-human.md).

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/062-adapted-upstream-skills.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.617150900Z r1 agent:author — imported
