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

## Fixes from the P2b test chart (ticket 109 items 7, 8, 10; ticket 112 items 9, 10)

- **Step 2 asks one section per message, and step 3 writes nothing before the draft is accepted**. Why: setup asked two sections' questions in one prompt and wrote straight after it, without showing the drafts (finding 15).
- **Step 5 names only skills of `agent-tools-core`** (`/agent-tools-core:<name>`), without a list of names. Why: the closing message named upstream skills the adapted set does not have (finding 15); a list would go stale when a skill is added.
- **Tracker doc, "Refer by name"**: the link is the `path` made relative to the file the text is written into; the example links from a ticket to a ticket. Why: links from the Workspace root broke when a ticket's file was opened (finding 8).
- **Tracker doc, `--blocked-by`**: Blocking and "Update a ticket" say that it replaces the whole set, and when it is allowed. Why: rewiring a ticket after a resolution needed `--help`, which first showed that `--blocked-by` replaces the whole set (finding 9).
- **Tracker doc, Conventions**: `--body` files go by a path relative to the Workspace, and Maps and tickets are read through `show` and `ticket show`, not by reading their files. Why: an absolute path was rewritten by Git Bash and the call failed (finding 18); sessions read ticket files by hand and bypassed the Tool (finding 19).

## The kind `detail` (T-0068)

- **Tracker doc, Detail ticket and `graph --details`**: a Detail ticket is created with `--kind detail --tasks …`, points at its decision ticket with `details`, never amends, stays off the frontier and is listed under "Details" by `show`. Why: `at-roadmap` gained the kind (ticket 116 items 4 and 5), and the doc must agree with `docs/agents/issue-tracker.md`.

## Who decided (T-0142)

- **Tracker doc, `ticket resolve --session` and `--decided-by agent`**: a Detail ticket resolved with a session ends each numbered item of its Resolution in `[user]` or `[agent]`, and a ticket the Agent decided without the human is marked. Why: `at-roadmap` gained the marks (TICKET-0184 item 9, TICKET-0189), and the doc must agree with `docs/agents/issue-tracker.md`.

## Agreement with the installed copy (T-0149)

- **Tracker doc, a claimed ticket edited by hand; `reindex` after switching branches; what `ticket update` changes**: three points that `docs/agents/issue-tracker.md` has had since T-0086 and T-0088. Why: another Workspace that runs the setup got the old text (P6b review finding 9). The link to agent-tools' own ticket stays out, since that Workspace does not have it.

## What a ticket amends (T-0191)

- **Tracker doc, three entries**: declaring what a ticket amends (`--ref amends=…` or `--amends-none`), the tickets listed under `also-amending`, and `at-task affected` before resolving. Why: `at-roadmap ticket create` refuses a grilling or prototype ticket without a declaration (TICKET-0225 items 11 to 13), and the doc must agree with `docs/agents/issue-tracker.md`.
