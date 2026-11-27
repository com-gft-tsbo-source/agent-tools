---
id: TICKET-01M8EGSPYNEZQYWBKRSCV12WPX
handle: TICKET-0107
type: ticket
title: Detailing the setup, wayfinder and prototype adaptation
status: resolved
revision: 1
created: 2026-11-27T12:48:31.701850900Z
updated: 2026-11-27T12:48:31.701850900Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPYFX2SFR0KW57AH75GE
    rel: depends-on
    handle: TICKET-0059
  - id: TICKET-01M8EGSPYFT9J2BDBPT2S64PNG
    rel: depends-on
    handle: TICKET-0060
  - id: TICKET-01M8EGSPYF70MR71NS0GKYFP4Q
    rel: depends-on
    handle: TICKET-0062
  - id: TICKET-01M8EGSPYGSQTGTDSNGR2RF2E3
    rel: depends-on
    handle: TICKET-0076
  - id: TICKET-01M8EGSPYG9EP6DK7V1NKADANG
    rel: depends-on
    handle: TICKET-0097
  - id: TICKET-01M8EGSPYGQ5GRX99VKD9YCDSX
    rel: depends-on
    handle: TICKET-0101
  - id: TICKET-01M8EGSPYG2BPKX44AJPXES68T
    rel: depends-on
    handle: TICKET-0104
  - id: TICKET-01M8EGSPYNPV5T2VP4EMJK9EPN
    rel: depends-on
    handle: TICKET-0106
  - id: TICKET-01M8EGSPYGSQTGTDSNGR2RF2E3
    rel: amends
    handle: TICKET-0076
kind: grilling
gist: 'T-0045: wayfinder reworded minimally, claiming without a Run and resolving
  with `ticket resolve`; charting grills before the Map unrecorded; parked points
  become tickets, fog or Out of scope lines; research subagents resolve their tickets
  and link the Research Note from the Resolution; prototypes stay in the Workspace
  or a scratch directory; setup always writes the agent-tools tracker doc, `CONTEXT.md`
  as the glossary, an empty `.agent-tools/` as minimal Workspace; wayfinder sends
  the user to setup; a dry run of the tracker doc.'
resolved: 2026-11-27T12:48:31.629924600Z
---
# Detailing the setup, wayfinder and prototype adaptation

## Question

Detailing T-0045, which adapts `setup-matt-pocock-skills` with the tracker doc of [A tracker doc for the wayfinder skill](TICKET-0060-a-tracker-doc-for-the-wayfinder-skill.md), `wayfinder`, and step 6 of `prototype`, as [Adapted upstream skills](TICKET-0062-adapted-upstream-skills.md) and [Detailing P2b](TICKET-0076-detailing-p2b.md) items 4, 5 and 7 decide. Open: how far wayfinder's wording changes; which command writes a ticket's Resolution (076 item 5 says `resolve`, [Detailing the roadmap claiming commands](TICKET-0097-detailing-the-roadmap-claiming-commands.md) item 7 made it `ticket resolve`); claiming without a Run; how charting grills before a Map exists; what becomes of the points grilling parks ([Detailing the grilling adaptation](TICKET-0106-detailing-the-grilling-adaptation.md) item 9); who claims and resolves research tickets and how a ticket points to its Research Note ([Detailing the Research Note](TICKET-0101-detailing-the-research-note.md)); where a prototype stays; how far setup changes beyond the tracker doc, given `CONTEXT.md` as the glossary ([Detailing the domain-modeling adaptation](TICKET-0104-detailing-the-domain-modeling-adaptation.md)); how wayfinder reaches setup, both carrying `disable-model-invocation: true`; what the tracker doc holds; who logs; the author; README's `plugins/` lines; the verification and the outputs.

## Resolution

> Amended by [Detailing the test chart's follow-ups](TICKET-0109-detailing-the-test-chart-s-follow-ups.md): items 3 and 4: wayfinder claims only when called with a ticket or `next`; called with a Map only, it tends the Map (claims nothing, hands grilling the Map); item 6: the closing message names `at-doc approve <NOTE> --revision n`; item 7: the prototype is linked relative to the ticket's file, not the Workspace root.

Grilled with the human on 2026-11-26. Details [Adapted upstream skills](TICKET-0062-adapted-upstream-skills.md) items 3 and 4 and [A tracker doc for the wayfinder skill](TICKET-0060-a-tracker-doc-for-the-wayfinder-skill.md); amends [Detailing P2b](TICKET-0076-detailing-p2b.md) item 4 (wayfinder does not call setup, it sends the user to it) and item 5 (`ticket resolve`; the Research Note is linked from the Resolution's text, not by a ref of the ticket). No new term, no ADR.

1. **Wayfinder's wording, minimal**: only the sentences that would be wrong on `at-roadmap` change: the claim by assignee, labels as the type, blocking rendered in the tracker's UI (the human's view is `at-roadmap graph`), the fallback to the local-markdown tracker, the git branches of research, the skill calls (fully qualified) and the grilling handover. "Issue", "child issue" and "close" stay; the tracker doc maps them. The patch stays small, so upstream changes still merge three-way.
2. **`ticket resolve`**: a ticket's Resolution is written by `at-roadmap ticket resolve <TICKET> --revision n --resolution … --gist …` (097 item 7); `resolve` is the batch leaf operation for refs. 076 item 5 and the description of T-0045 are corrected accordingly.
3. **Claiming without a Run**: in Work mode wayfinder claims the ticket the user named with `claim <TICKET> --revision n`, else takes the first one with `next --claim`; in Claude Code there is no Run (097 item 4), so no `--run`, neither for its own calls nor for grilling. A session that ends without resolving runs `release <TICKET> --outcome aborted --reason …`; expired Leases are released by the Tool anyway.
4. **Charting before a Map exists**: chart steps 1 (the Destination) and 2 (breadth-first) grill without a Handle, unrecorded. Step 3 creates the Map and logs one entry on it with the decisions on the Destination and the parked points. If step 2 finds no fog, no Map is created, as upstream. The handover with the Map as subject (106 item 11) applies in Work mode, when a session works the Map itself or graduates fog.
5. **Parked points**: wayfinder proposes a place for each point grilling hands back and the human confirms the list: a sharp question in scope becomes an open ticket (created, then wired); an in-scope point not yet sharp becomes fog in Not yet specified (`update --revision`); a point beyond the Destination becomes a hand-kept line in Out of scope; a point contradicting an approved decision becomes an open ticket.
6. **Research tickets**: each research subagent claims its own ticket, writes and submits the Research Note as `agent:researcher` (101 item 5), then runs `ticket resolve` with a short Resolution linking the Note in its text and a `gist`. The ticket gets no ref to the Note: a ticket declares only `part-of` and `amends`, `derives-from` would point the wrong way, and the Note's own `derives-from` ref to the ticket carries the edge `lint` checks. The human approves the Note afterwards; wayfinder's closing message lists the Notes waiting for approval. Charting itself still resolves nothing; research subagents push no branch.
7. **Prototype step 6**: no commit, no branch. The prototype stays where rule 1 puts it, in the Workspace and marked as a prototype, or in a scratch directory outside it when the human wants the Workspace untouched; the skill asks which. The verdict and the question it settled go into the ticket's Resolution with a link relative to the Workspace root, or into the final message without a ticket. "Fold any validated decision into the real code" is dropped: the decision lives in the Resolution. Deleting the prototype is the human's. Steps 1–5 and the rest of the skill stay for P3.
8. **Setup**: Section A (choosing a tracker) goes, the tracker is always agent-tools; Section B (triage labels) goes; so do `git remote`, `git mv`, the `gh`/`glab` wiring and the `.scratch/` and `triage` detection. `CONTEXT.md` and `CONTEXT-MAP.md` are the glossary: upstream's offer to rename `CONTEXT.md` to `GLOSSARY.md` is dropped, and the seed `domain.md` is adapted to them and to ADRs as `at-doc` Documents written through `agent-tools-core:domain-modeling` (104). The `## Agent skills` block stays, with Issue tracker and Domain docs. Where `.agent-tools/` is missing, setup creates it empty: that directory is the whole minimal Workspace, `config.yaml` is optional. `issue-tracker-github.md`, `issue-tracker-gitlab.md`, `issue-tracker-local.md` and `triage-labels.md` are deleted.
9. **Reaching setup**: setup and wayfinder keep `disable-model-invocation: true`, since setup edits `CLAUDE.md` or `AGENTS.md`, the human's choice. Without a tracker doc or a Workspace, wayfinder tells the user to run `/agent-tools-core:setup-matt-pocock-skills` and stops; the default to the local-markdown tracker is removed.
10. **The tracker doc** `issue-tracker-agent-tools.md`: a short header and "Wayfinding operations"; the sections for other skills ("publish to the issue tracker", "fetch the relevant ticket") go, no skill of the set uses them. It maps: Map (`create`, `show`, `update --revision`); Child ticket (`ticket create --map --kind --title --question`, `--driver` for `errand` only, `wayfinder:task` to `errand`); Blocking (`ticket update --blocked-by`, second pass); Frontier (`frontier`, with the stops 14 busy: wait, 10 waiting-for-human: the human decides on `reach` or fog graduates, 11 done); Claim and `release`; Resolve (`ticket resolve`; "append to Decisions so far" becomes "generated, skip"); Out of scope (`rule-out --reason`); deleting a ticket (`ticket withdraw --reason`); `log`; `graph` as the human's view of the frontier; refer by name (the title as a link around the Handle); exit 4 on a stale revision means read again; bodies through `--body @file.json`. `at-roadmap` is called from the `PATH` or the Workspace's `dist/bin`.
11. **Who logs**: grilling logs its own rounds on grilling tickets and Maps (106). Wayfinder logs one line per reaction round or step on prototype and errand tickets, which renews their Lease. Research subagents do not log.
12. **Author**: the session's `AGENT_TOOLS_COMMON_AUTHOR`, else `agent:wayfinder`; research subagents `agent:researcher`. Setup writes no Document.
13. **README** (P2 review finding 18): the `core/` line reads "agent-tools-core: skills/<name>/ adapted from upstream (source of truth), THIRD-PARTY-NOTICES.md (generated); no launchers until the release step, the skills call `at-roadmap` and `at-doc` from `dist/bin` or the `PATH`"; the `framework/` line reads "agent-tools-framework: plugin manifest only so far; Prompt Templates, Types, Agents and commands follow from P3".
14. **Verification**: `scripts/skills/refresh.sh` and `check.sh`; then a dry run of the tracker doc in a scratch Workspace outside the repository: a Map with three tickets (research, grilling, errand), wired; `frontier`; one ticket claimed, logged and resolved; one ruled out, one withdrawn; the stop codes and `show` with Decisions so far and Out of scope checked; the scratch Workspace deleted, the finish summary names the result. The wayfinder session with the human is T-0046.
15. **Inputs and outputs of T-0045**: inputs add 097, 101, 104, 106, this ticket, and the adapted `research` and `domain-modeling` `SKILL.md`. Outputs: `issue-tracker-agent-tools.md`, the three `SKILL.md`, setup's `domain.md`, the three `ADAPTATIONS.md`, the three patches and `architecture/README.md`; the deleted files are named in the description only.
16. **[A skill for Agents using the Tools](TICKET-0103-a-skill-for-agents-using-the-tools.md) stays open**: T-0045 writes the Tool steps into the skills, as research and domain-modeling do; replacing them with a pointer is for the Task 103 brings.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/107-detailing-the-setup-wayfinder-and-prototype-adaptation.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.629924600Z r1 agent:author — imported
