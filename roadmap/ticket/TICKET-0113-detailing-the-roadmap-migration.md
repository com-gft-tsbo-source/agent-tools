---
id: TICKET-01M8EGSPYNGDDD83A8MTRZKF04
handle: TICKET-0113
type: ticket
title: Detailing the roadmap migration
status: resolved
revision: 1
created: 2026-11-27T12:48:31.703366100Z
updated: 2026-11-27T12:48:31.703366100Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPYGSQTGTDSNGR2RF2E3
    rel: depends-on
    handle: TICKET-0076
  - id: TICKET-01M8EGSPYG0QDQJVQ94A5X21FE
    rel: depends-on
    handle: TICKET-0099
  - id: TICKET-01M8EGSPYNGVQQPBSPRJ2N3S2T
    rel: depends-on
    handle: TICKET-0109
  - id: TICKET-01M8EGSPYN0EJAAVXQD51JA21Y
    rel: depends-on
    handle: TICKET-0112
  - id: TICKET-01M8EGSPYGSQTGTDSNGR2RF2E3
    rel: amends
    handle: TICKET-0076
kind: grilling
gist: 'T-0047: the human installs the plugin, runs setup here and the check session
  in a fresh session while the Agent waits and then verifies; setup''s block is reconciled
  with the switched sections, which point to the tracker doc and record amendments
  as `amends` refs; links go to `roadmap/ticket/TICKET-0NNN-<slug>.md`, open Tasks''
  inputs by glob; `research/` and the Group descriptions count as active, reviews,
  `docs/` and done Tasks stay frozen.'
resolved: 2026-11-27T12:48:31.631499800Z
---
# Detailing the roadmap migration

## Question

T-0047 migrates this repository's Roadmap as [Detailing P2b](TICKET-0076-detailing-p2b.md) items 9 to 13, [Detailing the roadmap import](TICKET-0099-detailing-the-roadmap-import.md) and [Detailing the test chart's follow-ups](TICKET-0109-detailing-the-test-chart-s-follow-ups.md) decide. A `--dry-run` of its import on 2026-11-27 was clean: 111 tickets (103 resolved, 8 open), `MAP-0001`, no warnings, nothing renumbered. But `wayfinder` and `setup-matt-pocock-skills` carry `disable-model-invocation: true`, and without `docs/agents/issue-tracker.md` wayfinder sends the user to setup and stops ([Detailing the setup, wayfinder and prototype adaptation](TICKET-0107-detailing-the-setup-wayfinder-and-protot.md) item 9); this repository has no `docs/agents/`, so the gate's check session would fail. Still open: setup in this repository; who runs what in the gate and in which order; the form of the rewritten links, given that a Task input by `id` reaches only the doc store; which files count as active; what the switched conventions say; the Task's inputs and outputs.

## Resolution

Grilled with the human on 2026-11-27. This ticket details and amends 076 item 12. No new term, no ADR.

1. **Setup in this repository**: part of the gate. After installing `agent-tools-core`, the human runs `/agent-tools-core:setup-matt-pocock-skills` here and accepts its drafts; it writes `docs/agents/issue-tracker.md`, `docs/agents/domain.md` and the `## Agent skills` block in CLAUDE.md. The Agent then reconciles that block with its own switched sections, so nothing is said twice, and checks that `at-doc lint` stays clean with `docs/agents/` in the doc store's directory.
2. **Order of the gate**: the Agent imports, checks the result, proposes the Destination and writes the switch (076 item 12 (b)). Then it asks the human, in one request, to install the plugin as `architecture/README.md` describes, run setup, and run the check session `/agent-tools-core:wayfinder MAP-0001` in a fresh Claude Code session, since both skills are the human's to call; the Agent waits for the confirmation in its own session, without a Blocker. It then reconciles setup's block, runs `at-roadmap ticket show` on one ticket and verifies through `at-roadmap` that no ticket is claimed. Any failure raises a Blocker, and nothing is deleted.
3. **Form of the rewritten links**: active files link by relative Markdown path to `roadmap/ticket/TICKET-0NNN-<slug>.md`, the path the import reports, keeping the link text. Open Tasks' inputs become globs such as `roadmap/ticket/TICKET-0076-*.md`, since an input by `id` resolves only Documents of the doc store. Bare numbers in prose, such as "076 item 12", stay: `NNN` maps to `TICKET-0NNN` one to one.
4. **Active files**: those 076 item 12 names, plus `research/legacy-transformation-method.md` and the Group descriptions (G-0002 names "058, 059 and 076"; G-0001 if it links tickets). Frozen: `architecture/roadmap/reviews/*`, everything in `docs/`, done Tasks, T-0047's own description and inputs, and test code and fixtures, whose paths are synthetic.
5. **The switched conventions**: `architecture/CLAUDE.md`'s tracker section says that the Roadmap is `MAP-0001` in `roadmap/`, written only through `at-roadmap`, never by hand, and points to `docs/agents/issue-tracker.md` rather than restating it. A later decision records its amendment as an `amends` ref of the amending ticket; resolved bodies stay untouched and `show` computes the "Amended by" line (076 item 11); Decisions so far is generated, so there is no hand-written map line. "Resolving a ticket also updates the destination files" stays. In CLAUDE.md, "Changing a decision" opens `/agent-tools-core:wayfinder MAP-0001` to tend the map and add a ticket; step 3 of "Detail T-NNNN" creates a `grilling` ticket on MAP-0001 with `at-roadmap`, claims it and resolves it with its Resolution, `gist` and `amends` refs, and updates the phase file as before. The exact command spellings come from the tracker doc.
6. **Inputs and outputs of T-0047**: inputs add this ticket (`this`) and the tracker doc `plugins/core/skills/setup-matt-pocock-skills/issue-tracker-agent-tools.md` (`tracker-doc`). Outputs: `CLAUDE.md`, `architecture/CLAUDE.md`, `roadmap/map/MAP-0001-roadmap-of-agent-tools.md` (with the proposed Destination) and `docs/agents/issue-tracker.md`. The deletions and the links updated elsewhere are named in the description only.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/113-detailing-the-roadmap-migration.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.631499800Z r1 agent:author — imported
