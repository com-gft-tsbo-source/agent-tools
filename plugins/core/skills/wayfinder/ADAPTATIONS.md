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

## Three ways to be called (ticket 109 items 5, 6; ticket 111)

- **Three modes, told apart by the call**: a loose idea charts the map; a ticket or the word `next` works through it; a map alone, or no argument, tends it. Why: in the P2b test chart a session meant to maintain the map (create and withdraw a ticket) was sent by upstream's "without [a ticket], you pick the next decision" to claim a ticket and grill on it, and had to be stopped and released by hand (finding 12). The human wanted taking the next ticket to be asked for explicitly, with `next`.
- **Work through the map**: upstream's "A ticket is optional" and "Otherwise take the first frontier ticket in order" go. A ticket alone names its map; `next` claims through `at-roadmap next [<MAP>] --claim` before the map is loaded, since `next` alone names no map beforehand. When the tracker stops (14, 10, 11) the skill says what it means and stops, on 10 naming tending and `reach`. Why: a claim is taken only when the human asks for work on a ticket, and the stops are where tending or the human takes over (ticket 111 items 2 to 4).
- **Tend the map** (new): it chooses the map (named, else the one `next` points at, else the first active one), shows it with its frontier, claims and resolves nothing, and grills with the map as subject for every change, also one the human asks for directly; graduating fog confirms each new ticket's type, blockers and question with the human. It fires no research subagents. Why: fog was graduated into a ticket whose kind, blocker and question the skill chose alone, with nothing logged on the map (finding 10); every change on the map now carries its reason in the map's History (ticket 111 items 1, 5, 6).
- **Handing over to grilling** names "Tend the map" where upstream's adapted text said "works the map itself". "Never resolve more than one ticket per session" stays.

## Research without git (ticket 107 item 6; ticket 076 item 5)

- **No branch**: research subagents push no `research/<name>` branch. Each claims its own ticket, writes a Research Note through `agent-tools-core:research`, and resolves the ticket with a short answer linking the Note in its text, and a gist. Why: the product never uses git for its own operation; the Note is a checked Document with sources, and the ticket's resolution is where wayfinder reads answers.
- **No ref from the ticket to the Note**: the Note's `derives-from` ref to the ticket carries the edge. Why: a ticket declares only `part-of` and `amends`, and `derives-from` would point the wrong way.
- **Approval**: the closing message names the Notes awaiting the human's approval. Why: approving a Document is the human's.

## Runs, author, logging (ticket 107 items 3, 11, 12)

- **No Run**: a session in Claude Code claims, logs and resolves without `--run`; a session that stops without resolving releases its claim. Why: Runs come with prompt-runner; until then an abandoned claim would block the ticket until its Lease expires.
- **Author**: the session's `AGENT_TOOLS_COMMON_AUTHOR`, else `agent:wayfinder`. Why: without an author set, the Tools would record the writes as a human's.
- **Logging**: grilling logs its own rounds; on prototype and task tickets wayfinder logs one line per round or step. Why: `log` renews the Lease, so a long HITL session keeps its claim.

## Fixes from the P2b test chart (ticket 109 items 3, 4, 7, 10; ticket 112)

- **Charting step 3**: what steps 1 and 2 ruled beyond the destination becomes an Out of scope line (`update --out-of-scope`), not only an entry in the map's History. Why: the breadth round's "export/import — out of scope" stayed in the map's History, and Out of scope held only the line of the destination round (finding 4).
- **Research subagents act as `agent:researcher` and do not log**: the subagent's prompt names the ticket's Handle, says that it is the research agent, and sets `AGENT_TOOLS_COMMON_AUTHOR=agent:researcher` for every call, `at-roadmap` included; "In an agent-tools Workspace" names the exception. This replaces the entry "Author" above for research subagents. Why: the subagent's prompt set `agent:wayfinder` and asked it to log, against ticket 107 items 11 and 12 (finding 5); "you are the research agent" is also what tells the research skill not to start another agent (finding 6).
- **Handing over to grilling passes the author**: this skill's own, the session's or `agent:wayfinder`. Why: grilling counted wayfinder's own `agent:wayfinder` prefix as "the session's" author, which its wording did not decide; handing the author over makes the choice explicit (finding 7).
- **Assets are linked by a path relative to the ticket's file**: one clause in upstream's asset sentence. Why: Resolutions linked from the Workspace root and broke when the ticket's file was opened; the store's generated lines link relative to the file (finding 8).
- **A task's files**, like a prototype's, stay in the Workspace or in a scratch directory on the human's word, asked before building. Upstream's Ticket Types stays unchanged. Why: nothing said where an errand's output goes, and the errand session created a top-level directory without asking (finding 11).
- **The closing message** names each submitted Note with `at-doc approve <NOTE> --revision n`, and the research tickets whose subagent has not finished yet; charting's step 6 stops with it. This replaces the entry "Approval" above. Why: nothing named the command, and `at-spec`, the human's Frontend, refuses a `research-note` (finding 16, ticket 109 item 4).

## Fixes from the P2b review (ticket 118 item 4)

- **Work-through step 5** confirms graduated fog by pointing to Tend's rule (step 3), without repeating it; it adds no logging rule and leaves newly-surfaced tickets as they are. Why: fog graduated in a work-through session went unconfirmed; ticket 109 item 5 covered only Tend (review finding 6).

## What a ticket amends (T-0191; TICKET-0225 items 11 to 13)

- **A section "What a ticket amends"** under "In an agent-tools Workspace", with one pointer each in charting step 4, work-through steps 3 and 4 and Tend step 3. Why: appended text keeps three-way merges free of conflicts.
- **Declaring**: a grilling or prototype ticket names the tickets it amends or says that there are none; the section says how to find them and when a ticket counts as amended. Why: an open ticket that amended the inputs of four Tasks went unnoticed until the human asked; the Tools can hold such Tasks back only when the ticket names what it amends, and `at-roadmap ticket create` refuses one that does not.
- **Tickets that amend the same one** are the first question of the session, its answer logged. Why: two sessions could otherwise decide the same point twice, or against each other; the Tools list them but stop nothing.
- **Done Tasks**: `at-task affected` runs before the Resolution is written, and the Resolution names the follow-up Tasks. Why: nothing sends a done Task back, and a resolved ticket is frozen, so they could not be added afterwards.
