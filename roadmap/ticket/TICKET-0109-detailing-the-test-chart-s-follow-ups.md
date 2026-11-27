---
id: TICKET-01M8EGSPYNGVQQPBSPRJ2N3S2T
handle: TICKET-0109
type: ticket
title: Detailing the test chart's follow-ups
status: resolved
revision: 1
created: 2026-11-27T12:48:31.701850900Z
updated: 2026-11-27T12:48:31.701850900Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPYNPV5T2VP4EMJK9EPN
    rel: depends-on
    handle: TICKET-0106
  - id: TICKET-01M8EGSPYNEZQYWBKRSCV12WPX
    rel: depends-on
    handle: TICKET-0107
  - id: TICKET-01M8EGSPYN4A94R6JEHBCRYW99
    rel: depends-on
    handle: TICKET-0108
  - id: TICKET-01M8EGSPYNPV5T2VP4EMJK9EPN
    rel: amends
    handle: TICKET-0106
  - id: TICKET-01M8EGSPYNEZQYWBKRSCV12WPX
    rel: amends
    handle: TICKET-0107
  - id: TICKET-01M8EGSPYN4A94R6JEHBCRYW99
    rel: amends
    handle: TICKET-0108
kind: grilling
gist: 'every concrete follow-up of the test chart is fixed before the migration, in
  three Tasks: the false hand edit and `release --help` (T-0060), wayfinder''s three
  ways to be called (chart with an idea, work with a ticket or `next`, tend with a
  Map only; T-0061), the skills'' and tracker doc''s wording (T-0062); grilling takes
  the caller''s author; bodies link relative to their own file; the human approves
  a Note with `at-doc approve`; the plugin is installed through `/plugin` at local
  scope.'
resolved: 2026-11-27T12:48:31.631499800Z
---
# Detailing the test chart's follow-ups

## Question

The [P2b test chart](../../architecture/roadmap/reviews/p2b-test-chart.md) of T-0046 found 19 things that did not fit and proposed one follow-up for each. The human accepted all 19 proposals in REVIEW-0058. [Detailing the wayfinder test chart](TICKET-0108-detailing-the-wayfinder-test-chart.md) item 9 says the follow-ups to fix before the migration become new p2b Tasks that T-0047 depends on, and the rest go to the P2b review (T-0048). Still open: which follow-ups go where; how they are cut into Tasks; whose author grilling's rounds carry when wayfinder calls it (finding 7); how the human approves a Research Note (16); how a session works the Map itself (12); whether the tracker doc gets the lines of 18 and 19; how `agent-tools-core` gets installed (1); and what happens to the evidence of 17.

## Resolution

> Amended by [Detailing the skills' wording fixes](TICKET-0112-detailing-the-skills-wording-fixes.md): items 3, 4, 7, 8 and 10: research subagents act as `agent:researcher` for every call and do not log, and research skips its background agent when started as the research agent; wayfinder states the link base in upstream's asset sentence and a task's files in its "Logging and prototypes" sentence; the closing message also names research tickets still running; `--blocked-by` replaces the set under Blocking too; README's install route follows the repository tree.

> Amended by [Detailing the wayfinder invocation](TICKET-0111-detailing-the-wayfinder-invocation.md): item 5: a call without argument tends the Map `next` returns, else the first active Map, and stops on 11; a ticket alone names its Map; `next` claims before the Map is loaded; on 10 wayfinder names tending and `reach`; tending always grills with the Map as subject and fires no research subagents.

> Amended by [Detailing the written-record fix](TICKET-0110-detailing-the-written-record-fix.md): items 2 and 11: the coder Task also makes `log` and `release` refuse hand edits; the fix locks each store's index in `common`; `reindex` is the repair; finding 13's "Why the Run ended." is `outcome`'s description.

Grilled with the human on 2026-11-27. This ticket details 108 item 9. It amends [Detailing the grilling adaptation](TICKET-0106-detailing-the-grilling-adaptation.md) item 7, [Detailing the setup, wayfinder and prototype adaptation](TICKET-0107-detailing-the-setup-wayfinder-and-protot.md) items 3, 4, 6 and 7, and 108 item 3. No new term, no ADR. The numbers below are the report's findings and proposals.

1. **Everything concrete is fixed before the migration.** After the migration, this repository's own sessions run the adapted skills every day. Every follow-up with a concrete change (1, 4–17, 18, 19) therefore becomes a p2b Task that T-0047 depends on. T-0048 only checks that they were made. Follow-up 2 needs no further change: 060's Question already carries 108's reading of "one wayfinder session" as one sitting of several sessions. Follow-up 3 needs no action. A later test chart, or the migration's sessions, plans the steering for the kinds that charting does not produce by itself.
2. **Three Tasks.**
   - **Coder, "Keep the written record in step with the file"**: findings 17 and 13.
   - **Author, "Wayfinder: tend the map and take the next ticket"**: findings 10 and 12, plus items 5 and 6 below.
   - **Author, "Fix the skills' wording from the test chart"**: findings 1, 4–9, 11, 14–16, 18 and 19.

   Each fits one session. The wording Task depends on the wayfinder Task, because both change `wayfinder/SKILL.md`, its `ADAPTATIONS.md` and its patch. The coder Task is independent. T-0047 depends on all three.
3. **Grilling's author (finding 7)**: grilling uses an author its caller hands over first, then the session's `AGENT_TOOLS_COMMON_AUTHOR`, then `agent:griller`. Wayfinder's handover passes its own author, `agent:wayfinder` unless the session set one, so a ticket's History reads as one actor. This amends 106 item 7.
4. **Approving a Research Note (finding 16)**: wayfinder's closing message names `at-doc approve <NOTE> --revision n` for each Note awaiting approval. `at-spec` stays the Frontend for ADRs and specs and does not learn `research-note`. This amends 107 item 6.
5. **Three ways to call wayfinder (findings 10, 12 and the human's remark)**:
   - **Chart the map**: called with a loose idea, unchanged.
   - **Work through the map**: called with a Map and a ticket (`/agent-tools-core:wayfinder MAP-0001 TICKET-0005`), or with `next`. `/agent-tools-core:wayfinder MAP-0001 next` takes the next ticket of that Map with `at-roadmap next <MAP> --claim`. `/agent-tools-core:wayfinder next` runs `at-roadmap next --claim` over all active Maps. When the Tool stops with 14, 10 or 11, wayfinder tells the human what that means, as the tracker doc puts it, and stops.
   - **Tend the map** (new): called with a Map only (`/agent-tools-core:wayfinder MAP-0001`). Wayfinder shows the Map and its frontier, claims nothing and asks the human what to do: create, wire or update tickets, graduate fog, withdraw, rule out, or change the hand-kept sections. It hands grilling the Map as subject, with the purpose "build the roadmap", and grilling logs on the Map. Graduating fog confirms the new ticket's kind, blockers and question with the human before creating it.

   This replaces upstream's "a ticket is optional: without one, you pick the next decision". `ADAPTATIONS.md` records why: a session meant to maintain the Map claimed a ticket and grilled on it (finding 12). The one-ticket-per-session rule stays: tending resolves nothing. This amends 107 items 3 and 4.
6. **Recorded with `ADAPTATIONS.md`**: wayfinder's adapted invocation section describes the three ways, with `next` as a word of the call.
7. **One link convention (finding 8)**: a body in the store links relative to its own file, as the generated Decisions so far and Out of scope lines and `common`'s `RelativeLinks` already do. The tracker doc's "Refer by name", prototype rule 6, and wayfinder's research and errand Resolutions follow it. This amends 107 item 7. The migration's import already rebases links relative to the new files (099 item 10); T-0047 checks that the result matches.
8. **The tracker doc (findings 9, 18, 19)**: "Update a ticket" names `--blocked-by` and says that it replaces the whole set. The Conventions gain two lines: `--body` files go by a path relative to the Workspace, and Maps and tickets are read through `show` and `ticket show`, not by reading the file.
9. **Installing `agent-tools-core` (finding 1)**: `architecture/README.md` documents the route that worked. Add the marketplace (this repository's directory) through `/plugin` → Add Marketplace, which is user-wide, then install `agent-tools-core` "just for this folder" (local scope, `.claude/settings.local.json`). `extraKnownMarketplaces` is no longer named, and project scope is not checked further. T-0047's gate (a) points at README. This amends 108 item 3, which the test proved wrong.
10. **The other wording fixes**, as the report proposes:
    - Wayfinder, charting step 3: out-of-scope answers of steps 1 and 2 become Out of scope lines (4).
    - Wayfinder, Research tickets: the subagent's prompt sets `agent:researcher` for every call and does not log, as 107 items 11 and 12 decide (5).
    - Research: run as the research agent itself, it skips "spin up a background agent" (6).
    - Wayfinder, Ticket Types: a `task`'s files go into the Workspace, or into a scratch directory on the human's word (11).
    - Grilling: facts come from the Workspace through a sub-agent; anything outside the Workspace only with the human's consent (14).
    - Setup: step 3's drafts and step 2's one section at a time are binding, and the closing message names only `agent-tools-core`'s skills (15).
11. **Finding 17, the evidence**: the scratch Workspace `C:\Users\tsbo\Projects\p2b-test-chart` stays until the coder Task is approved; the human deletes it afterwards. The coder Task reads its `.agent-tools/index/roadmap.json` and `roadmap/ticket/TICKET-0004-*.md` but neither copies nor changes them. It finds why the index's `written` record kept revision 1, fixes it with a reproduction test, and makes `lint` and further writes agree with the file again. `release --help` drops "Run" (13).
12. **How the changes are checked**: no second test chart. The skills Tasks run `scripts/skills/refresh.sh` and `check.sh`; the coder Task runs its tests and `mvn verify`. T-0047's gate (c) calls `/agent-tools-core:wayfinder <MAP>` with the Map only and checks that it tends the map without claiming.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/109-detailing-the-test-chart-follow-ups.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.631499800Z r1 agent:author — imported
