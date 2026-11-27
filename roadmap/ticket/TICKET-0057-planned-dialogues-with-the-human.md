---
id: TICKET-01M8EGSPYF49SB59CX1QFG9WJP
handle: TICKET-0057
type: ticket
title: Planned dialogues with the human
status: resolved
revision: 1
created: 2026-11-27T12:48:31.695019700Z
updated: 2026-11-27T12:48:31.695019700Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY9MJTFNGB1TJADWJX5
    rel: depends-on
    handle: TICKET-0033
  - id: TICKET-01M8EGSPYCM7X3ZG1F0SK0BCYF
    rel: depends-on
    handle: TICKET-0047
  - id: TICKET-01M8EGSPY9MJTFNGB1TJADWJX5
    rel: amends
    handle: TICKET-0033
kind: grilling
gist: 'status `awaiting-human` (`awaits: approval | dialogue`) replaces `awaiting-approval`;
  `consult`, `dialogue`, `resume`; grilling-style sessions over several rounds; Blockers
  only for real problems; stops the line only without Parallel Mode.'
resolved: 2026-11-27T12:48:31.615025600Z
---
# Planned dialogues with the human

## Question

[Preflight and Quality check](TICKET-0033-preflight-and-quality-check.md) lets a Preflight ask the human "through Blockers". But a Blocker stands for a real problem that warrants stopping the line ([ADR 0003](../../docs/adr/ADR-0003-a-single-open-blocker-stops-all-processi.md)), while a question while detailing a Task is part of the normal, even planned, flow. A Blocker also holds one question and one answer, whereas detailing often needs a grilling session over several rounds. Should a Task get a state of its own for a planned dialogue with the human, and how does it relate to Blockers, `awaiting-approval` and the Roadmap ([The Build Roadmap as Documents](TICKET-0047-the-build-roadmap-as-documents.md))?

## Resolution

> Amended by [Drafts and Consult Levels](TICKET-0080-drafts-and-consult-levels.md): Consult Levels per Stage (`forbidden`, `tentative`, `allowed`, `required`) decide when `consult` is allowed; `consult` takes `--questions`, `--progress` and `--condition` (item 3); a Dialogue entry ends with Decisions (item 5); `resume` returns to the Stage's entry status and needs the Decisions unless a human gives `--reason` (item 6); `awaiting-approval` stays its own status, no `awaits` (item 2); `awaiting-human` never stops the line (item 7).

> Amended by [Detailing P2b](TICKET-0076-detailing-p2b.md): built with the Preflight in P3, not in P2b (item 2); grilling's recording with `at-task dialogue` follows then.

Grilled with the human on 2026-11-19. Amends [Task model](TICKET-0007-task-model.md) (a status replacing `awaiting-approval`), [Preflight and Quality check](TICKET-0033-preflight-and-quality-check.md) (item 1: the Preflight asks through a dialogue, not through Blockers; item 3: `awaiting-approval` becomes `awaiting-human`) and [Prompt inventory](TICKET-0009-prompt-inventory.md) (template `dialogue/consult`). Term added to `CONTEXT.md`: Dialogue.

1. **Blocker and dialogue are different things**: a Blocker stays reserved for an unplanned, real problem and keeps stopping the line. A dialogue is a planned human step in the normal flow.
2. **Status `awaiting-human`** replaces `awaiting-approval`, with a field `awaits: approval | dialogue`. The Orchestrator, `list`, the stop logic and prompt-runner treat both the same: hand over to the human, then go on.
3. **Agent Command `at-task consult <task> --question …`**, allowed during a Preflight or Execute Run: ends the Run without counting an attempt and sets `awaiting-human` with `awaits: dialogue`.
4. **The session**: prompt-runner opens it with the Prompt Template `dialogue/consult`, built like the `grilling` skill: a design tree, rounds of numbered questions each with a recommended answer, waiting for the human's answers; the `consult` question is the starting point. The session ends when the frontier is empty and the human confirms the shared understanding. Until prompt-runner exists, the human runs it by hand in Claude Code with the grilling skill.
5. **Recording**: each round is appended at once with `at-task dialogue <task> --entry …` to a `## Dialogue` section of the Task (append-only, like the History); it is part of the next Prompt. A session may be broken off: the Task stays `awaiting-human` with the rounds so far, and the next session continues from them. No Lease and no `recover` apply while a Task is `awaiting-human`.
6. **Resuming**: `at-task resume <task>` (human, or prompt-runner on their behalf) returns the Task to `open` with its `stage` kept, so the Preflight runs again with the answers.
7. **What it stops**: without Parallel Mode, an `awaiting-human` Task stops the line like a Blocker (the dialogue simply comes next); in Parallel Mode only its dependents wait.
8. **Not for architecture**: a dialogue details a Task within its decided architecture. A question that touches a decision outside the Task goes to the Roadmap as a ticket, through the Blocker protocol (047, item 15).

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/057-planned-dialogues-with-the-human.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.615025600Z r1 agent:author — imported
