---
id: TICKET-01M8EGSPYNPV5T2VP4EMJK9EPN
handle: TICKET-0106
type: ticket
title: Detailing the grilling adaptation
status: resolved
revision: 1
created: 2026-11-27T12:48:31.701850900Z
updated: 2026-11-27T12:48:31.701850900Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPYF49SB59CX1QFG9WJP
    rel: depends-on
    handle: TICKET-0057
  - id: TICKET-01M8EGSPYFX2SFR0KW57AH75GE
    rel: depends-on
    handle: TICKET-0059
  - id: TICKET-01M8EGSPYF70MR71NS0GKYFP4Q
    rel: depends-on
    handle: TICKET-0062
  - id: TICKET-01M8EGSPYGSQTGTDSNGR2RF2E3
    rel: depends-on
    handle: TICKET-0076
  - id: TICKET-01M8EGSPYF70MR71NS0GKYFP4Q
    rel: amends
    handle: TICKET-0062
  - id: TICKET-01M8EGSPYGSQTGTDSNGR2RF2E3
    rel: amends
    handle: TICKET-0076
kind: grilling
gist: 'T-0044: the caller passes subject, purpose, Run and frame, and Agents invoke
  grilling for every HITL decision; tickets and Maps are recorded with `at-roadmap
  log`, one line per answered round plus a closing entry, and resumed from their History;
  Tasks, Groups and Sets are grilled unrecorded until P3; no claims; remarks outside
  the subject taken in, parked for the caller or dropped; the session''s author or
  `agent:griller`; this repository''s Detail step invokes grilling.'
resolved: 2026-11-27T12:48:31.629924600Z
---
# Detailing the grilling adaptation

## Question

Detailing T-0044, which adapts the `grilling` skill in its P2b part, as [Detailing P2b](TICKET-0076-detailing-p2b.md) item 4 and [Adapted upstream skills](TICKET-0062-adapted-upstream-skills.md) items 3, 4 and 8 decide: Workspace-only wording, `CONTEXT.md` as the glossary, calls fully qualified, and each round of a roadmap ticket recorded at once with `at-roadmap log`, which renews the Lease ([The roadmap contract](TICKET-0059-the-roadmap-contract.md) item 13). Upstream grilling names no tracker, no glossary and no other skill. Open: how the skill learns which ticket it works, which subjects besides tickets it records, what one entry holds (`log` turns a multi-line message into one line), how a broken-off session resumes, who claims and resolves, the Run, the author, what it does outside a Workspace, how a caller hands a HITL session over to it, what it does with remarks outside its subject, the verification and the outputs.

## Resolution

> Amended by [Detailing the test chart's follow-ups](TICKET-0109-detailing-the-test-chart-s-follow-ups.md): item 7: an author handed over by the caller comes first, then the session's, then `agent:griller`; wayfinder hands over its own.

Grilled with the human on 2026-11-26. Details [Adapted upstream skills](TICKET-0062-adapted-upstream-skills.md) item 4 and amends [Detailing P2b](TICKET-0076-detailing-p2b.md) item 4: Maps are recorded as well as tickets; grilling gets a handover contract and parks remarks outside its subject. No new term ("subject" is a word of the skill), no ADR.

1. **Subject and handover**: the caller always passes the subject's Handle (ticket, Map, Task, Group, Set), the purpose (detail, structure, build the roadmap, work the ticket), the Run if there is one, and the inputs that frame the session (phase file, tickets, ADRs); only a free-standing idea comes without a Handle. Grilling reads the subject and the frame before round 1 and takes what they decide as settled; when something essential is missing, it asks once, before round 1. `SKILL.md` gets a section "Starting a session".
2. **Agents invoke it for HITL**: the `description` is widened so that an Agent invokes grilling whenever it needs the human's decisions on a subject (a HITL ticket, a Map, detailing or structuring Tasks and Groups), not only on "grill"; it names the subject and `at-roadmap`.
3. **What is recorded**: tickets and Maps, through `at-roadmap log`. Tasks, Groups and Sets are grilled without recording, which grilling says at the start; a Task's dialogue is recorded with `at-task dialogue` in a `## Dialogue` section in P3 ([Planned dialogues with the human](TICKET-0057-planned-dialogues-with-the-human.md) item 5), not in its History through `at-task log`.
4. **The entries**: one single-line entry per round, written as soon as the human has answered: `Round N: Q1 <title> — <answer>; …`, with deferred questions marked as such and parked points as `Parked: …`; one closing entry when the human confirms the shared understanding, repeating the parked points. A round asked but not answered when a session breaks off is asked again.
5. **Resuming**: for a ticket or Map, grilling first reads its History (`at-roadmap ticket show`, `at-roadmap show`), takes the recorded decisions as settled and continues from the frontier they leave.
6. **No claims**: grilling never claims, resolves or releases; that is the caller's (wayfinder) or the human's. An open, unclaimed ticket is still logged (no Lease to renew); on a frozen ticket or a reached Map (exit 5) grilling says so and stops recording. `--run` is passed only when the caller names a Run.
7. **Author**: the session's `AGENT_TOOLS_COMMON_AUTHOR`, else `agent:griller`.
8. **Workspace**: without a Handle, grilling works anywhere. With a Handle but without a Workspace or the Tool that owns the subject (`at-roadmap`, `at-task`, from the `PATH` or the Workspace's `dist/bin`), it says so and stops.
9. **Remarks outside the subject**: grilling names a remark beyond the subject or its frame as such and the human chooses: *take it in* (a branch of the tree), *park it* (logged, listed in the closing entry and the final summary, handed to the caller, who turns it into an open ticket, fog on the Map or a Task) or *drop it*. A remark contradicting an approved decision (a closed ticket, an approved ADR) is named with that decision and parked; changing it goes through a new ticket. Grilling creates no ticket or Task itself.
10. **Nothing else changes**: upstream names no tracker, no glossary and no other skill, so the clauses "Workspace-only wording", "`CONTEXT.md` as the glossary" and "calls fully qualified" have nothing to change; `ADAPTATIONS.md` says so. No other wording changes; `agents/openai.yaml` stays unchanged. Codebase-agnostic.
11. **Callers**: this repository's `CLAUDE.md` step "Detail T-NNNN" invokes `agent-tools-core:grilling` with the Task as subject and purpose "detail" (part of T-0044); T-0045 makes wayfinder pass the subject to grilling for HITL tickets and for the Map.
12. **Verification**: `scripts/skills/check.sh`, and a dry run in a scratch Workspace outside the repository: a Map and a `grilling` ticket, claimed, two rounds with one parked point and a closing entry logged along the skill's steps, then the History and the renewed `lease-until` checked in `ticket show`; the scratch Workspace is deleted, the finish summary names the result.
13. **Outputs of T-0044**: the skill's `SKILL.md` and `ADAPTATIONS.md`, `patches/grilling.patch` and `CLAUDE.md`; T-0045 builds on `SKILL.md`.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/106-detailing-the-grilling-adaptation.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.629924600Z r1 agent:author — imported
