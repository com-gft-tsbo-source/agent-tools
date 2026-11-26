# Adaptations of wayfinder

Adapted from `skills/engineering/wayfinder` in mattpocock/skills, at the release named in agent-tools' `upstream/matt-pocock-skills/upstream.yaml`. Each entry says what this copy changes against upstream and why; the diff itself is `patches/wayfinder.patch` (ticket 062, Adapted upstream skills).

The adaptation follows ticket 107 (Detailing the setup, wayfinder and prototype adaptation), on top of ticket 060 (A tracker doc for the wayfinder skill) and ticket 076 items 4, 5 and 7 (Detailing P2b).

## Upstream's wording changes only where it would be wrong (ticket 107 item 1)

- **Minimal edits**: "issue", "child issue" and "close" stay; the tracker doc (`issue-tracker-agent-tools.md` of `setup-matt-pocock-skills`) maps them onto `at-roadmap`. Only sentences that would mislead on the roadmap store change. Why: `scripts/skills/update.sh` merges upstream changes three-way; a small patch keeps those merges free of conflicts.
- **Labels become the type**: the `wayfinder:map` label and the `wayfinder:<type>` labels go; a ticket "carries a type", stored as the tracker doc says; the triage-label remark goes. Why: the store keeps the type as the ticket's `kind` (`task` as `errand`), a Map is a Document Type of its own, and the adapted set has no triage.
- **The claim** is the tracker's claim, not an assignee. Why: `at-roadmap claim` holds a Lease, which an assignee cannot express.
- **Blocking** renders through the tracker's graph of the map (`at-roadmap graph`), not a tracker UI; the body-convention fallback goes. Why: the store's blocking is native `depends-on` refs, and the human's view of the frontier is the graph.
- **Out of scope**: a ticket beyond the destination is ruled out, not closed; where the tracker generates its Out of scope line, the reason is the line. Why: `at-roadmap rule-out` keeps the ticket out of Decisions so far and `show` writes the line.
- **Resolving** writes the answer as the ticket's resolution with its gist, which closes it; appending to Decisions so far is skipped where the tracker doc says it is generated. Why: `at-roadmap ticket resolve` freezes the ticket and `show` generates the index from the gists (ticket 107 item 2).
- **A map is named by Handle or link**, not by URL or number. Why: Handles are the store's ids.

## No tracker, no Workspace: setup, then stop (ticket 107 item 9)

- **The fallback to the local-markdown tracker goes**: without a tracker doc or an agent-tools Workspace, the skill tells the user to run `/agent-tools-core:setup-matt-pocock-skills` and stops. Why: the adapted skills work in Workspaces only (ticket 062 item 3), and setup keeps `disable-model-invocation: true` since it edits `CLAUDE.md` or `AGENTS.md`, the human's choice.

## Calls are fully qualified (ticket 062 item 4)

- Every Skill tool call names `agent-tools-core:<name>` (`grilling`, `domain-modeling`, `research`, `prototype`, `setup-matt-pocock-skills`), and skills the map's Notes name are called the same way. Why: the set must not depend on which other plugins are installed; `mattpocock-skills` may stay enabled beside it.

## Grilling with a subject (ticket 107 items 4, 5; ticket 106 items 1, 9, 11)

- **A section "In an agent-tools Workspace"** is appended after upstream's text, holding what has no place in it. Why: appended sections keep three-way merges free of conflicts.
- **Handing over to grilling**: for a HITL ticket and for the map, the skill passes the subject's Handle, the purpose and the frame, as grilling's "Starting a session" asks. Why: grilling then records each round on the subject, and a broken-off session resumes from its History.
- **Charting grills without a subject**: steps 1 and 2 run before the map exists; step 3 logs their outcome on the new map. If step 2 finds no fog, no map is created, as upstream. Why: a map created only to record on would be left active and empty, and only the human can reach it.
- **Parked points**: the skill proposes a place for each point grilling parked (an open ticket, fog, an Out of scope line, or an open ticket reopening a decision it contradicts) and the human confirms. Why: grilling creates no ticket itself and leaves the parked points to its caller.

## Research without git (ticket 107 item 6; ticket 076 item 5)

- **No branch**: research subagents push no `research/<name>` branch. Each claims its own ticket, writes a Research Note through `agent-tools-core:research`, and resolves the ticket with a short answer linking the Note in its text, and a gist. Why: the product never uses git for its own operation; the Note is a checked Document with sources, and the ticket's resolution is where wayfinder reads answers.
- **No ref from the ticket to the Note**: the Note's `derives-from` ref to the ticket carries the edge. Why: a ticket declares only `part-of` and `amends`, and `derives-from` would point the wrong way.
- **Approval**: the closing message names the Notes awaiting the human's approval. Why: approving a Document is the human's.

## Runs, author, logging (ticket 107 items 3, 11, 12)

- **No Run**: a session in Claude Code claims, logs and resolves without `--run`; a session that stops without resolving releases its claim. Why: Runs come with prompt-runner; until then an abandoned claim would block the ticket until its Lease expires.
- **Author**: the session's `AGENT_TOOLS_COMMON_AUTHOR`, else `agent:wayfinder`. Why: without an author set, the Tools would record the writes as a human's.
- **Logging**: grilling logs its own rounds; on prototype and task tickets wayfinder logs one line per round or step. Why: `log` renews the Lease, so a long HITL session keeps its claim.
